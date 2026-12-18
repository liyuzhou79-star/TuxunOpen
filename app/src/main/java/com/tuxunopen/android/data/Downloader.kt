package com.tuxunopen.android.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.tuxunopen.android.R
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Live state of one app's download, driven by the UI layer. */
sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(
        val percent: Int,
        val doneBytes: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long = 0L,
    ) : DownloadState

    data object Queued : DownloadState
    data object Verifying : DownloadState
    data class ReadyToInstall(val file: File) : DownloadState
    data class Failed(val reason: String) : DownloadState
}

data class DownloadRecord(
    val appId: String,
    val appName: String,
    val version: String,
    val timeMillis: Long,
    val ok: Boolean,
    val note: String,
)

object DownloadRecords {
    private const val PREFS = "tuxunopen-downloads"
    private const val KEY = "records"
    private const val SEP = "\u0001"
    private const val ROW = "\u0002"

    fun list(context: Context): List<DownloadRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(ROW).filter { it.isNotBlank() }.mapNotNull { row ->
            val p = row.split(SEP)
            if (p.size < 6) null else DownloadRecord(
                appId = p[0],
                appName = p[1],
                version = p[2],
                timeMillis = p[3].toLongOrNull() ?: 0L,
                ok = p[4] == "1",
                note = p[5],
            )
        }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().remove(KEY).apply()
    }

    fun add(context: Context, record: DownloadRecord) {
        val rows = (listOf(record) + list(context)).take(50)
        val raw = rows.joinToString(ROW) {
            listOf(
                it.appId, it.appName, it.version,
                it.timeMillis.toString(), if (it.ok) "1" else "0", it.note,
            ).joinToString(SEP)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY, raw).apply()
    }
}

object NetworkCheck {
    fun isOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun isWifi(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE)
            as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }
}

object StorageCleaner {
    fun cacheBytes(context: Context): Long =
        listOf(File(context.cacheDir, "downloads"), File(context.cacheDir, "icons"))
            .sumOf { dir -> dir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }

    fun clean(context: Context): Long {
        var freed = 0L
        for (name in listOf("downloads", "icons")) {
            val dir = File(context.cacheDir, name)
            dir.walkTopDown().filter { it.isFile }.forEach {
                freed += it.length(); it.delete()
            }
        }
        return freed
    }

    fun cleanIcons(context: Context): Long {
        var freed = 0L
        File(context.cacheDir, "icons").walkTopDown()
            .filter { it.isFile }.forEach { freed += it.length(); it.delete() }
        return freed
    }

    /** Drop downloaded APKs older than a week so cache never piles up. */
    fun cleanOldDownloads(context: Context) {
        val cutoff = System.currentTimeMillis() - 7L * 24 * 3600 * 1000
        File(context.cacheDir, "downloads").listFiles()
            ?.filter { it.isFile && it.lastModified() < cutoff }
            ?.forEach { it.delete() }
    }
}

object Downloader {
    private val cancelledIds =
        java.util.Collections.synchronizedSet(mutableSetOf<String>())

    fun cancel(appId: String) { cancelledIds.add(appId) }
    fun isCancelled(appId: String): Boolean = appId in cancelledIds

    private fun downloadDir(context: Context): File =
        File(context.cacheDir, "downloads").apply { mkdirs() }

    fun targetFile(context: Context, app: CatalogApp): File =
        File(downloadDir(context), "${app.id}-${app.version}.apk")

    /**
     * Download the APK inside the store, then verify before install:
     * package name must match the catalog, and when the catalog carries
     * a sha256 digest the file hash must match it. Any mismatch blocks
     * the install with a plain-language reason.
     */
    suspend fun downloadAndVerify(
        context: Context,
        app: CatalogApp,
        onState: (DownloadState) -> Unit,
    ): DownloadState {
        val settings = SettingsStore.load(context)
        if (!NetworkCheck.isOnline(context)) {
            return fail(context, app, "现在没网，连上网再下载。", onState)
        }
        if (settings.wifiOnly && !NetworkCheck.isWifi(context)) {
            return fail(
                context, app,
                "你开了「仅 Wi-Fi 下载」，现在不是 Wi-Fi。连上 Wi-Fi，或去设置里关掉这个开关。",
                onState,
            )
        }
        val target = targetFile(context, app)
        try {
            onState(DownloadState.Downloading(0, 0, app.apkSize))
            val startedAt = System.currentTimeMillis()
            cancelledIds.remove(app.id)
            downloadTo(app.downloadUrl, target) { done, total ->
                if (isCancelled(app.id)) {
                    throw java.util.concurrent.CancellationException("cancelled")
                }
                val percent = if (total > 0) (done * 100 / total).toInt() else 0
                val elapsed = (System.currentTimeMillis() - startedAt)
                    .coerceAtLeast(1L)
                val speed = done * 1000L / elapsed
                onState(
                    DownloadState.Downloading(percent, done, total, speed),
                )
            }
            onState(DownloadState.Verifying)
            val problem = verify(context, app, target)
            if (problem != null) {
                target.delete()
                return fail(context, app, problem, onState)
            }
            AppLog.log(context, "下载并校验通过：${app.name} ${app.version}")
            DownloadRecords.add(
                context,
                DownloadRecord(
                    app.id, app.name, app.version,
                    System.currentTimeMillis(), true, "已校验，待安装",
                ),
            )
            if (settings.notifyDone) notifyDone(context, app, target)
            val ready = DownloadState.ReadyToInstall(target)
            onState(ready)
            return ready
        } catch (e: java.util.concurrent.CancellationException) {
            File(target.parentFile, target.name + ".part").delete()
            target.delete()
            AppLog.log(context, "已取消下载：${app.name}")
            DownloadRecords.add(
                context,
                DownloadRecord(
                    app.id, app.name, app.version,
                    System.currentTimeMillis(), false, "你取消了下载",
                ),
            )
            onState(DownloadState.Idle)
            return DownloadState.Idle
        } catch (e: Exception) {
            AppLog.log(context, "下载失败 ${app.name}：${e.message}")
            return fail(
                context, app,
                "下载失败：${e.message ?: "网络出错"}。检查网络后点重试。",
                onState,
            )
        }
    }

    private fun fail(
        context: Context,
        app: CatalogApp,
        reason: String,
        onState: (DownloadState) -> Unit,
    ): DownloadState {
        DownloadRecords.add(
            context,
            DownloadRecord(
                app.id, app.name, app.version,
                System.currentTimeMillis(), false, reason,
            ),
        )
        val state = DownloadState.Failed(reason)
        onState(state)
        return state
    }

    private fun downloadTo(url: String, target: File, progress: (Long, Long) -> Unit) {
        var current = url
        var redirects = 0
        while (true) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "TuxunOpen/0.5.0 (Android)")
            }
            try {
                val code = conn.responseCode
                if (code in 300..399) {
                    val location = conn.getHeaderField("Location")
                        ?: throw IllegalStateException("下载地址跳转失败")
                    if (++redirects > 8) throw IllegalStateException("下载地址跳转太多")
                    current = URL(URL(current), location).toString()
                    continue
                }
                if (code !in 200..299) {
                    throw IllegalStateException("服务器返回 $code")
                }
                val total = conn.contentLengthLong
                val tmp = File(target.parentFile, target.name + ".part")
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var done = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            done += read
                            progress(done, total)
                        }
                    }
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    tmp.delete()
                }
                return
            } finally {
                conn.disconnect()
            }
        }
    }

    /** Returns a plain-language problem, or null when the APK checks out. */
    fun verify(context: Context, app: CatalogApp, file: File): String? {
        if (!file.exists() || file.length() == 0L) return "下载下来的文件是空的，已拦下。"
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return "这个文件不是能安装的 APK，已拦下不装。"
        if (archive.packageName != app.packageName) {
            return "包名对不上：目录里是 ${app.packageName}，下载下来的是 " +
                "${archive.packageName}。已拦下不装，可能是来源换了包。"
        }
        val expected = app.digest
        if (expected != null && expected.startsWith("sha256:")) {
            val actual = sha256(file)
            if (!actual.equals(expected.removePrefix("sha256:"), ignoreCase = true)) {
                return "文件校验值对不上，下载可能损坏或被换过。已拦下不装，点重试重新下。"
            }
        }
        // If this app is already installed, the new APK must carry the
        // same signing certificate or Android will refuse the overwrite;
        // say so plainly instead of letting the system fail silently.
        val installed = InstalledApps.info(context, app.packageName)
        val newCert = InstalledApps.signingCertSha256(archive)
        if (installed?.certSha256 != null && newCert != null &&
            installed.certSha256 != newCert
        ) {
            return "签名和你手机里已装的版本不一样，没法直接覆盖安装。" +
                "想换这个来源的版本，需要先卸载旧的再装（数据会清掉）。"
        }
        return null
    }

    fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file,
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun canInstall(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    private fun notifyDone(context: Context, app: CatalogApp, file: File) {
        try {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager
            val channelId = "downloads"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        channelId, "下载完成", NotificationManager.IMPORTANCE_DEFAULT,
                    ),
                )
            }
            val pending = PendingIntent.getActivity(
                context, app.id.hashCode(), installIntent(context, file),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("${app.name} 下载好了")
                .setContentText("点这里安装 ${app.version}")
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            manager.notify(app.id.hashCode(), notification)
        } catch (e: Exception) {
            AppLog.log(context, "下载完成提醒发送失败：${e.message}")
        }
    }
}
