package com.tuxunopen.android.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tuxunopen.android.data.AppLog
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogOrigin
import com.tuxunopen.android.data.CatalogRepository
import com.tuxunopen.android.data.CatalogState
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.Downloader
import com.tuxunopen.android.data.FavoritesStore
import com.tuxunopen.android.data.InstalledApps
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.SettingsStore
import com.tuxunopen.android.data.StoreSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Single UI state holder for the whole store. */
class StoreState(private val context: Context, private val scope: CoroutineScope) {

    var catalogState by mutableStateOf<CatalogState?>(null)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var settings by mutableStateOf(SettingsStore.load(context))
        private set
    var installedTick by mutableStateOf(0)
        private set

    val downloads = mutableStateMapOf<String, DownloadState>()
    var favorites by mutableStateOf(FavoritesStore.load(context))
        private set
    var recentlyViewed by mutableStateOf(
        com.tuxunopen.android.data.RecentlyViewedStore.list(context),
    )
        private set
    var ignoredUpdates by mutableStateOf(
        com.tuxunopen.android.data.IgnoredUpdatesStore.list(context),
    )
        private set

    fun markViewed(app: CatalogApp) {
        recentlyViewed =
            com.tuxunopen.android.data.RecentlyViewedStore.add(context, app.id)
    }

    var refreshNote by mutableStateOf<String?>(null)
        private set

    fun clearRecentlyViewed() {
        com.tuxunopen.android.data.RecentlyViewedStore.clear(context)
        recentlyViewed = emptyList()
    }

    fun setIgnored(ids: Set<String>) {
        ignoredUpdates = ids
        com.tuxunopen.android.data.IgnoredUpdatesStore.save(context, ids)
    }

    fun cancelDownload(app: CatalogApp) {
        Downloader.cancel(app.id)
        downloads[app.id] = DownloadState.Idle
        Haptics.tick()
    }

    fun toggleIgnored(app: CatalogApp) {
        ignoredUpdates =
            com.tuxunopen.android.data.IgnoredUpdatesStore.toggle(context, app.id)
    }

    fun toggleFavorite(app: CatalogApp) {
        favorites = if (app.id in favorites) favorites - app.id
        else favorites + app.id
        FavoritesStore.save(context, favorites)
        Haptics.tick()
    }

    /**
     * Merge imported favorite ids into the current set (never replaces,
     * so importing can't wipe existing favorites). Returns how many
     * were newly added; ids already favorited don't count.
     */
    fun importFavorites(ids: Set<String>): Int {
        val added = ids - favorites
        if (added.isNotEmpty()) {
            favorites = favorites + added
            FavoritesStore.save(context, favorites)
            Haptics.doubleClick()
        }
        return added.size
    }
    private val installedCache = mutableMapOf<String, InstalledInfo?>()
    private var installedCacheTick = -1

    val apps: List<CatalogApp> get() = catalogState?.catalog?.apps ?: emptyList()

    fun start() {
        scope.launch(Dispatchers.IO) {
            com.tuxunopen.android.data.StorageCleaner.cleanOldDownloads(context)
            val local = CatalogRepository.loadLocal(context)
            withContext(Dispatchers.Main) { catalogState = local }
            if (settings.autoRefresh) refresh()
        }
    }

    private var lastRefreshMillis = 0L

    /** On resume: pull the newest catalog if auto-refresh is on and the
     *  last pull is over 5 minutes old, so newly crawled apps/versions
     *  appear without updating the store app itself. */
    fun refreshIfStale() {
        if (!settings.autoRefresh) return
        if (System.currentTimeMillis() - lastRefreshMillis < 5 * 60_000) return
        refresh()
    }

    fun refresh() {
        lastRefreshMillis = System.currentTimeMillis()
        if (refreshing) return
        refreshing = true
        scope.launch(Dispatchers.IO) {
            try {
                val oldIds = catalogState?.catalog?.apps
                    ?.map { it.id }?.toSet() ?: emptySet()
                val fresh = CatalogRepository.fetchRemote(context)
                val added = fresh.catalog.apps.count { it.id !in oldIds }
                withContext(Dispatchers.Main) {
                    catalogState = fresh
                    refreshNote = when {
                        oldIds.isEmpty() -> null
                        added > 0 -> "目录刚更新：新增 $added 个 App"
                        else -> "目录已是最新"
                    }
                }
            } catch (e: Exception) {
                AppLog.log(context, "目录刷新失败：${e.message}")
                withContext(Dispatchers.Main) {
                    val current = catalogState
                    if (current != null) {
                        catalogState = current.copy(
                            refreshError = if (!NetworkCheck.isOnline(context)) {
                                "现在没网，显示的是${originText(current.origin)}目录。"
                            } else {
                                "目录刷新失败：${e.message ?: "网络出错"}，显示的是旧目录。"
                            },
                        )
                    }
                }
            } finally {
                withContext(Dispatchers.Main) { refreshing = false }
            }
        }
    }

    fun originText(origin: CatalogOrigin): String = when (origin) {
        CatalogOrigin.NETWORK -> "最新"
        CatalogOrigin.CACHE -> "上次缓存的"
        CatalogOrigin.BUNDLED -> "包内自带的"
    }

    fun installed(app: CatalogApp): InstalledInfo? {
        if (installedCacheTick != installedTick) {
            installedCache.clear()
            installedCacheTick = installedTick
        }
        return installedCache.getOrPut(app.packageName) {
            InstalledApps.info(context, app.packageName)
        }
    }

    /** Re-read installed state (after returning from the system installer). */
    fun refreshInstalled() {
        installedTick++
    }

    // Download concurrency gate: at most settings.downloadConcurrency
    // (1..3) transfers at once, the rest queue. A plain Semaphore can't
    // change its permit count when the user edits the setting, so slots
    // are handed over explicitly; raising the limit wakes queued jobs.
    private val gateMutex = Mutex()
    private var activeDownloads = 0
    private val gateWaiters = ArrayDeque<CompletableDeferred<Unit>>()

    private fun downloadLimit(): Int =
        settings.downloadConcurrency.coerceIn(1, 3)

    private suspend fun acquireDownloadSlot() {
        val waiter = gateMutex.withLock {
            if (activeDownloads < downloadLimit() && gateWaiters.isEmpty()) {
                activeDownloads++
                null
            } else {
                CompletableDeferred<Unit>().also { gateWaiters.addLast(it) }
            }
        }
        // When woken, the slot was already counted for us by the waker.
        waiter?.await()
    }

    private suspend fun releaseDownloadSlot() {
        gateMutex.withLock {
            // Hand the slot over only if that stays within the current
            // limit; after the user lowers it, the queue drains down
            // to the new limit instead of staying at the old one.
            val next = if (activeDownloads <= downloadLimit()) {
                gateWaiters.removeFirstOrNull()
            } else {
                null
            }
            if (next != null) {
                next.complete(Unit)
            } else {
                activeDownloads = (activeDownloads - 1).coerceAtLeast(0)
            }
        }
    }

    private suspend fun wakeDownloadQueue() {
        gateMutex.withLock {
            while (activeDownloads < downloadLimit() &&
                gateWaiters.isNotEmpty()
            ) {
                activeDownloads++
                gateWaiters.removeFirst().complete(Unit)
            }
        }
    }

    fun download(app: CatalogApp) {
        val current = downloads[app.id]
        if (current is DownloadState.Downloading ||
            current is DownloadState.Verifying ||
            current is DownloadState.Queued
        ) return
        Haptics.click()
        downloads[app.id] = DownloadState.Queued
        scope.launch(Dispatchers.IO) {
            // At most downloadConcurrency at once; the rest queue.
            acquireDownloadSlot()
            try {
                Downloader.downloadAndVerify(context, app) { state ->
                    scope.launch(Dispatchers.Main) { downloads[app.id] = state }
                }
            } finally {
                releaseDownloadSlot()
            }
        }
    }

    fun install(app: CatalogApp) {
        val state = downloads[app.id] as? DownloadState.ReadyToInstall ?: return
        if (!Downloader.canInstall(context)) {
            // Send the user to the system toggle, plainly.
            try {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            } catch (e: Exception) {
                AppLog.log(context, "打开安装权限设置失败：${e.message}")
            }
            downloads[app.id] = DownloadState.Failed(
                "还没允许 TuxunOpen 安装应用。已打开系统设置，允许后回来点「待安装」。",
            )
            return
        }
        Haptics.doubleClick()
        try {
            context.startActivity(Downloader.installIntent(context, state.file))
        } catch (e: Exception) {
            downloads[app.id] = DownloadState.Failed("调起安装失败：${e.message}")
        }
    }

    fun open(app: CatalogApp) {
        val intent = InstalledApps.launchIntent(context, app.packageName)
        if (intent != null) {
            Haptics.click()
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun updateSettings(next: StoreSettings) {
        settings = next
        SettingsStore.save(context, next)
        Haptics.enabled = next.haptics
        Haptics.tick()
        // A raised concurrency limit lets queued downloads start now.
        scope.launch { wakeDownloadQueue() }
    }

    fun exportLogFile(): File {
        val dir = File(context.cacheDir, "downloads").apply { mkdirs() }
        val file = File(dir, "tuxunopen-log.txt")
        file.writeText(AppLog.read(context))
        return file
    }
}
