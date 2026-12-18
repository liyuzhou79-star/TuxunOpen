package com.tuxunopen.android.ui

import android.content.Context
import com.tuxunopen.android.data.CatalogApp
import java.io.File

/**
 * UI-local persistence for v0.7.0 features that the data layer does not
 * carry yet: three-step font scale, catalog snapshots (newly-added log
 * + stats trend), offline package scanning, and plain-language
 * permission grouping. Everything here uses existing public APIs and
 * SharedPreferences patterns already present in the UI layer.
 */

/** Three-step accessibility font scale: 标准 / 大 / 特大. */
object FontScaleStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY = "fontScaleLevel"

    val labels = listOf("标准", "大", "特大")

    fun factor(level: Int): Float = when (level.coerceIn(0, 2)) {
        1 -> 1.18f
        2 -> 1.35f
        else -> 1f
    }

    /** First run migrates the old large-font switch to level 1. */
    fun load(context: Context, legacyLargeFont: Boolean): Int {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains(KEY)) return if (legacyLargeFont) 1 else 0
        return p.getInt(KEY, 0).coerceIn(0, 2)
    }

    fun save(context: Context, level: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY, level.coerceIn(0, 2))
            .apply()
    }
}

/** One catalog-size point for the stats trend chart. */
data class SnapshotPoint(
    val timeMillis: Long,
    val total: Int,
    val curated: Int,
    val auto: Int,
    val external: Int,
)

/** One newly-added catalog entry, newest first in the log. */
data class NewlyAddedEntry(
    val timeMillis: Long,
    val appId: String,
    val appName: String,
)

/**
 * Local catalog snapshots: remembers which app ids were known last
 * time so genuinely new arrivals can be logged, and records catalog
 * size points over time for the trend chart. The very first record
 * only sets the baseline — existing apps are never claimed as new.
 */
object CatalogSnapshotStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_IDS = "knownCatalogIds"
    private const val KEY_LOG = "newlyAddedLog"
    private const val KEY_POINTS = "catalogSnapshots"
    private const val ROW = "\u0002"
    private const val SEP = "\u0001"

    /**
     * Record the current catalog. Returns (newly-added log, trend
     * points) after recording, so the UI can refresh in one go.
     */
    fun record(
        context: Context,
        apps: List<CatalogApp>,
    ): Pair<List<NewlyAddedEntry>, List<SnapshotPoint>> {
        if (apps.isEmpty()) return log(context) to points(context)
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val knownRaw = p.getString(KEY_IDS, null)
        val known = knownRaw?.split("\n")?.filter { it.isNotBlank() }
            ?.toSet() ?: emptySet()
        val now = System.currentTimeMillis()
        val editor = p.edit()
        if (knownRaw != null && known.isNotEmpty()) {
            val fresh = apps.filter { it.id !in known }
            if (fresh.isNotEmpty()) {
                val entries = fresh.map {
                    NewlyAddedEntry(now, it.id, it.name)
                } + log(context)
                editor.putString(
                    KEY_LOG,
                    entries.take(80).joinToString(ROW) {
                        "${it.timeMillis}$SEP${it.appId}$SEP${it.appName}"
                    },
                )
            }
        }
        editor.putString(KEY_IDS, apps.joinToString("\n") { it.id })
        // Trend point: one per day, or sooner when the total changes.
        val point = SnapshotPoint(
            timeMillis = now,
            total = apps.size,
            curated = apps.count { it.origin == "curated" },
            auto = apps.count { it.origin == "auto" && !it.isExternal },
            external = apps.count { it.isExternal },
        )
        val existing = points(context)
        val last = existing.lastOrNull()
        val sameDay = last != null &&
            last.timeMillis / 86_400_000L == now / 86_400_000L
        val updated = when {
            last == null -> listOf(point)
            sameDay && last.total == point.total -> existing
            sameDay -> existing.dropLast(1) + point
            else -> existing + point
        }.takeLast(60)
        editor.putString(
            KEY_POINTS,
            updated.joinToString(ROW) {
                "${it.timeMillis},${it.total},${it.curated}," +
                    "${it.auto},${it.external}"
            },
        )
        editor.apply()
        return log(context) to updated
    }

    fun log(context: Context): List<NewlyAddedEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LOG, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(ROW).mapNotNull { row ->
            val parts = row.split(SEP)
            if (parts.size < 3) {
                null
            } else {
                NewlyAddedEntry(
                    parts[0].toLongOrNull() ?: return@mapNotNull null,
                    parts[1],
                    parts[2],
                )
            }
        }
    }

    fun points(context: Context): List<SnapshotPoint> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_POINTS, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(ROW).mapNotNull { row ->
            val n = row.split(",").mapNotNull { it.toLongOrNull() }
            if (n.size < 5) {
                null
            } else {
                SnapshotPoint(
                    n[0], n[1].toInt(), n[2].toInt(),
                    n[3].toInt(), n[4].toInt(),
                )
            }
        }
    }
}

/** One downloaded package sitting in the store cache. */
data class OfflinePackage(
    val file: File,
    val app: CatalogApp?,
    val versionLabel: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val partial: Boolean,
)

/**
 * Offline packages live in cacheDir/downloads, named
 * "<appId>-<version>.apk" (plus ".part" while downloading) by the
 * downloader. Scan that folder directly; no data-layer help needed.
 */
object OfflinePackages {
    fun dir(context: Context): File =
        File(context.cacheDir, "downloads").apply { mkdirs() }

    fun list(context: Context, apps: List<CatalogApp>): List<OfflinePackage> {
        val files = dir(context).listFiles()
            ?.filter {
                it.isFile && (it.name.endsWith(".apk") ||
                    it.name.endsWith(".apk.part"))
            }
            ?: return emptyList()
        return files.map { file ->
            val partial = file.name.endsWith(".part")
            val base = file.name.removeSuffix(".part").removeSuffix(".apk")
            val app = apps.firstOrNull { base.startsWith(it.id + "-") }
            val version = if (app != null) {
                base.removePrefix(app.id + "-")
            } else {
                base.substringAfterLast("-", "")
            }
            OfflinePackage(
                file = file,
                app = app,
                versionLabel = version,
                sizeBytes = file.length(),
                modifiedMillis = file.lastModified(),
                partial = partial,
            )
        }.sortedByDescending { it.modifiedMillis }
    }
}

/** Plain-language permission group for the detail page. */
data class PermissionGroup(
    val title: String,
    val explanation: String,
    val items: List<String>,
)

/**
 * Group raw permission names (already stripped of the
 * "android.permission." prefix by the data layer) into plain-language
 * buckets. Unknown permissions keep their raw name under 其他 so
 * nothing is hidden.
 */
fun groupPermissions(raw: List<String>): List<PermissionGroup> {
    val plain = mapOf(
        "INTERNET" to "上网",
        "ACCESS_NETWORK_STATE" to "看网络状态",
        "ACCESS_WIFI_STATE" to "看 Wi-Fi 状态",
        "CHANGE_WIFI_STATE" to "开关 Wi-Fi",
        "CHANGE_NETWORK_STATE" to "切换网络",
        "READ_EXTERNAL_STORAGE" to "读文件",
        "WRITE_EXTERNAL_STORAGE" to "写文件",
        "READ_MEDIA_IMAGES" to "读相册图片",
        "READ_MEDIA_VIDEO" to "读相册视频",
        "READ_MEDIA_AUDIO" to "读音乐文件",
        "MANAGE_EXTERNAL_STORAGE" to "管理全部文件",
        "CAMERA" to "用相机",
        "RECORD_AUDIO" to "用麦克风录音",
        "ACCESS_FINE_LOCATION" to "精确位置",
        "ACCESS_COARSE_LOCATION" to "大概位置",
        "ACCESS_BACKGROUND_LOCATION" to "后台位置",
        "POST_NOTIFICATIONS" to "发通知",
        "VIBRATE" to "震动",
        "WAKE_LOCK" to "保持唤醒",
        "FOREGROUND_SERVICE" to "前台服务",
        "RECEIVE_BOOT_COMPLETED" to "开机自启",
        "REQUEST_INSTALL_PACKAGES" to "安装应用",
        "QUERY_ALL_PACKAGES" to "查看已装应用",
        "READ_CONTACTS" to "读通讯录",
        "WRITE_CONTACTS" to "改通讯录",
        "READ_CALENDAR" to "读日历",
        "WRITE_CALENDAR" to "改日历",
        "READ_SMS" to "读短信",
        "SEND_SMS" to "发短信",
        "CALL_PHONE" to "打电话",
        "READ_PHONE_STATE" to "看电话状态",
        "BLUETOOTH" to "蓝牙",
        "BLUETOOTH_CONNECT" to "连接蓝牙设备",
        "BLUETOOTH_SCAN" to "扫描蓝牙设备",
        "NFC" to "NFC 近场通信",
        "USE_BIOMETRIC" to "指纹/人脸解锁",
        "USE_FINGERPRINT" to "指纹解锁",
        "SCHEDULE_EXACT_ALARM" to "精确闹钟",
        "USE_EXACT_ALARM" to "精确闹钟",
        "SYSTEM_ALERT_WINDOW" to "悬浮窗",
        "FLASHLIGHT" to "手电筒",
        "BODY_SENSORS" to "身体传感器",
        "ACTIVITY_RECOGNITION" to "识别运动状态",
    )
    fun bucket(name: String): String = when (name) {
        "INTERNET", "ACCESS_NETWORK_STATE", "ACCESS_WIFI_STATE",
        "CHANGE_WIFI_STATE", "CHANGE_NETWORK_STATE" -> "网络"
        "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE",
        "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO",
        "MANAGE_EXTERNAL_STORAGE" -> "存储"
        "CAMERA", "RECORD_AUDIO" -> "相机麦克风"
        "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION",
        "ACCESS_BACKGROUND_LOCATION" -> "位置"
        "POST_NOTIFICATIONS" -> "通知"
        else -> "其他"
    }
    val explanations = mapOf(
        "网络" to "能上网、能看当前连的是 Wi-Fi 还是流量。" +
            "绝大多数 App 都需要这一组；没有它就没法联网更新内容。",
        "存储" to "能读或写手机里的文件，比如相册、下载目录。" +
            "管文件、看图、听歌类 App 常见；如果一个小工具要读全部文件，" +
            "可以多留个心眼。",
        "相机麦克风" to "能打开相机或麦克风。扫码、拍照、语音类功能需要；" +
            "系统会在真正使用时再问你一次，可以拒绝。",
        "位置" to "能知道你在哪。精确位置能定位到街道，" +
            "大概位置只能知道城市范围；后台位置是关掉 App 也能定位，" +
            "最值得留意。",
        "通知" to "能给你发通知。关掉它不影响 App 本身使用，" +
            "只是收不到提醒。",
        "其他" to "上面几组之外的权限。震动、保持唤醒这类很常见；" +
            "读通讯录、读短信、安装应用这类比较敏感，" +
            "想想这个 App 的功能到底需不需要。",
    )
    val order = listOf("网络", "存储", "相机麦克风", "位置", "通知", "其他")
    val grouped = raw.distinct().groupBy { bucket(it) }
    return order.mapNotNull { title ->
        val names = grouped[title] ?: return@mapNotNull null
        PermissionGroup(
            title = title,
            explanation = explanations.getValue(title),
            items = names.map { plain[it] ?: it }.sorted(),
        )
    }
}
