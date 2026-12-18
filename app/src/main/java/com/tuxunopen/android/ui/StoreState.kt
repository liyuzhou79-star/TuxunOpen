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
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.StoreSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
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

    /** First-launch onboarding gate (v1.0.0), UI-local pref. */
    var onboardingDone by mutableStateOf(
        UiPrefsStore.onboardingDone(context),
    )
        private set

    fun finishOnboarding() {
        onboardingDone = true
        UiPrefsStore.saveOnboardingDone(context, true)
        Haptics.doubleClick()
    }

    /** About page: replay the intro on demand. */
    fun reopenOnboarding() {
        onboardingDone = false
        UiPrefsStore.saveOnboardingDone(context, false)
        Haptics.tick()
    }

    fun markViewed(app: CatalogApp) {
        recentlyViewed =
            com.tuxunopen.android.data.RecentlyViewedStore.add(context, app.id)
    }

    var refreshNote by mutableStateOf<String?>(null)
        private set

    /** Three-step font scale level (0 标准 / 1 大 / 2 特大), UI-local
     *  pref; migrates the old large-font switch on first read. */
    var fontScaleLevel by mutableStateOf(
        FontScaleStore.load(context, settings.largeFont),
    )
        private set

    fun updateFontScaleLevel(level: Int) {
        val clamped = level.coerceIn(0, 2)
        fontScaleLevel = clamped
        FontScaleStore.save(context, clamped)
        // Keep the data-layer switch in sync so nothing disagrees.
        settings = settings.copy(largeFont = clamped > 0)
        SettingsStore.save(context, settings)
        Haptics.tick()
    }

    /** Download-finished auto-install (v0.8.0, UI-local pref until
     *  the data layer carries it). Default off: installing is the
     *  user's call unless they explicitly opt in. */
    var autoInstall by mutableStateOf(UiPrefsStore.autoInstall(context))
        private set

    fun updateAutoInstall(value: Boolean) {
        autoInstall = value
        UiPrefsStore.saveAutoInstall(context, value)
        Haptics.tick()
    }

    /** AMOLED pure-black dark (v0.8.0, UI-local pref). */
    var amoledDark by mutableStateOf(UiPrefsStore.amoledDark(context))
        private set

    fun updateAmoledDark(value: Boolean) {
        amoledDark = value
        UiPrefsStore.saveAmoledDark(context, value)
        Haptics.tick()
    }

    /** Update-available notification (v0.9.0, UI-local pref).
     *  Turning it off also forgets what was already notified, so
     *  turning it back on reports the current updates once. */
    var updateNotify by mutableStateOf(UiPrefsStore.updateNotify(context))
        private set

    fun updateUpdateNotify(value: Boolean) {
        updateNotify = value
        UiPrefsStore.saveUpdateNotify(context, value)
        if (!value) {
            UiPrefsStore.saveNotifiedUpdates(context, emptySet())
        }
        Haptics.tick()
    }

    /** Favorite tags by app id (v0.8.0, UI-local store). */
    var favoriteTags by mutableStateOf(FavoriteTagsStore.load(context))
        private set

    fun tagsOf(app: CatalogApp): List<String> =
        favoriteTags[app.id] ?: emptyList()

    fun setFavoriteTags(app: CatalogApp, tags: Collection<String>) {
        val cleaned = FavoriteTagsStore.clean(tags)
        favoriteTags = if (cleaned.isEmpty()) {
            favoriteTags - app.id
        } else {
            favoriteTags + (app.id to cleaned)
        }
        FavoriteTagsStore.save(context, favoriteTags)
        Haptics.tick()
    }

    /** Merge imported tags (backup restore); never wipes existing. */
    fun mergeFavoriteTags(incoming: Map<String, List<String>>) {
        if (incoming.isEmpty()) return
        val merged = favoriteTags.toMutableMap()
        for ((id, tags) in incoming) {
            val union = FavoriteTagsStore.clean(
                (merged[id] ?: emptyList()) + tags,
            )
            if (union.isEmpty()) merged.remove(id) else merged[id] = union
        }
        favoriteTags = merged
        FavoriteTagsStore.save(context, favoriteTags)
    }

    /** Newly-added catalog log + size trend, from local snapshots. */
    var newlyAddedLog by mutableStateOf(CatalogSnapshotStore.log(context))
        private set
    var snapshotPoints by mutableStateOf(
        CatalogSnapshotStore.points(context),
    )
        private set

    /** Record a catalog sighting (IO thread): updates the
     *  newly-added log and the trend points. */
    private fun recordCatalog(apps: List<CatalogApp>) {
        val (log, points) = CatalogSnapshotStore.record(context, apps)
        newlyAddedLog = log
        snapshotPoints = points
    }

    fun clearRecentlyViewed() {
        com.tuxunopen.android.data.RecentlyViewedStore.clear(context)
        recentlyViewed = emptyList()
    }

    fun setIgnored(ids: Set<String>) {
        ignoredUpdates = ids
        com.tuxunopen.android.data.IgnoredUpdatesStore.save(context, ids)
    }

    // Live download jobs + a per-app generation token. Cancelling a
    // QUEUED download must stop it from ever starting: the job is
    // cancelled while it waits for a gate slot, the token is bumped
    // so any late state callback is dropped, and the gate waiter
    // removes itself (or hands its granted slot on) on cancellation.
    // Last download token auto-installed per app (repeat-callback guard).
    private val autoInstalledTokens = mutableMapOf<String, Long>()
    private val downloadJobs = mutableMapOf<String, Job>()
    private val downloadTokens = mutableMapOf<String, Long>()
    private var nextDownloadToken = 0L

    /**
     * Paused-by-user downloads (v1.0.0 queue pause-all). The data
     * layer has no true pause: cancelling deletes the partial
     * file, so "pause" here honestly means cancel-and-remember,
     * and resume re-downloads from scratch. The queue UI says
     * exactly that before the user confirms.
     */
    var pausedDownloads by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Cancel every downloading/queued app and remember them.
     *  Verifying is left alone (it cannot be cancelled safely).
     *  Returns how many were paused. */
    fun pauseAllDownloads(): Int {
        val active = apps.filter { app ->
            val d = downloads[app.id]
            d is DownloadState.Downloading ||
                d == DownloadState.Queued
        }
        if (active.isEmpty()) return 0
        pausedDownloads = pausedDownloads + active.map { it.id }
        active.forEach { cancelDownload(it) }
        return active.size
    }

    /** Re-download everything remembered by pause-all. */
    fun resumePausedDownloads(): Int {
        val targets = apps.filter { it.id in pausedDownloads }
        pausedDownloads = emptySet()
        targets.forEach { download(it) }
        return targets.size
    }

    fun dismissPaused(app: CatalogApp) {
        if (app.id in pausedDownloads) {
            pausedDownloads = pausedDownloads - app.id
            Haptics.tick()
        }
    }

    fun cancelDownload(app: CatalogApp) {
        Downloader.cancel(app.id)
        downloadTokens[app.id] = ++nextDownloadToken
        downloadJobs.remove(app.id)?.cancel()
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

    /** Data-management reset: favorites and their tags together. */
    fun clearFavorites() {
        favorites = emptySet()
        FavoritesStore.save(context, favorites)
        favoriteTags = emptyMap()
        FavoriteTagsStore.save(context, favoriteTags)
        Haptics.tick()
    }

    /** Queue page: drop a finished (failed / ready) entry back to
     *  idle. A ready package file stays in the offline cache. */
    fun dismissDownload(app: CatalogApp) {
        val current = downloads[app.id]
        if (current is DownloadState.Failed ||
            current is DownloadState.ReadyToInstall
        ) {
            downloads[app.id] = DownloadState.Idle
            Haptics.tick()
        }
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
            if (local != null) recordCatalog(local.catalog.apps)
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
                recordCatalog(fresh.catalog.apps)
                notifyNewUpdates(fresh.catalog.apps)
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

    /**
     * After a successful refresh (IO thread): if the update-notify
     * switch is on and installed apps gained versions we have not
     * notified about yet, post one notification naming them.
     * Ignored updates never notify. The notified set is rewritten
     * to the current update set, so an update that disappears and
     * comes back notifies again, and repeats stay quiet.
     */
    private fun notifyNewUpdates(apps: List<CatalogApp>) {
        if (!updateNotify) return
        val updates = apps.filter { app ->
            if (app.id in ignoredUpdates) {
                false
            } else {
                val info = InstalledApps.info(context, app.packageName)
                info != null && hasUpdate(app, info)
            }
        }
        val keys = updates.map { it.id + "@" + it.version }.toSet()
        val already = UiPrefsStore.notifiedUpdates(context)
        UiPrefsStore.saveNotifiedUpdates(context, keys)
        val fresh = updates.filter {
            (it.id + "@" + it.version) !in already
        }
        if (fresh.isNotEmpty()) {
            UpdateNotifier.notifyUpdates(context, fresh)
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

    private class GateWaiter {
        val deferred = CompletableDeferred<Unit>()
        var granted = false
    }

    private val gateWaiters = ArrayDeque<GateWaiter>()

    private fun downloadLimit(): Int =
        settings.downloadConcurrency.coerceIn(1, 3)

    private suspend fun acquireDownloadSlot() {
        val waiter = gateMutex.withLock {
            if (activeDownloads < downloadLimit() && gateWaiters.isEmpty()) {
                activeDownloads++
                null
            } else {
                GateWaiter().also { gateWaiters.addLast(it) }
            }
        } ?: return
        // When woken, the slot was already counted for us by the waker.
        try {
            waiter.deferred.await()
        } catch (e: CancellationException) {
            // Cancelled while queued (or just as the slot was granted):
            // leave the queue, and if the slot was already counted for
            // us, hand it on so the queue never stalls or leaks.
            val wasGranted = withContext(NonCancellable) {
                gateMutex.withLock {
                    gateWaiters.remove(waiter)
                    waiter.granted
                }
            }
            if (wasGranted) {
                withContext(NonCancellable) { releaseDownloadSlot() }
            }
            throw e
        }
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
                next.granted = true
                next.deferred.complete(Unit)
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
                val next = gateWaiters.removeFirst()
                next.granted = true
                next.deferred.complete(Unit)
            }
        }
    }

    fun download(app: CatalogApp) {
        val current = downloads[app.id]
        if (current is DownloadState.Downloading ||
            current is DownloadState.Verifying ||
            current is DownloadState.Queued
        ) return
        if (app.id in pausedDownloads) {
            pausedDownloads = pausedDownloads - app.id
        }
        Haptics.click()
        downloads[app.id] = DownloadState.Queued
        val token = ++nextDownloadToken
        downloadTokens[app.id] = token
        val job = scope.launch(Dispatchers.IO) {
            // At most downloadConcurrency at once; the rest queue.
            // A cancel while queued cancels this job inside
            // acquireDownloadSlot, so the transfer never starts.
            acquireDownloadSlot()
            try {
                // Belt and braces: if we were cancelled (or superseded
                // by a fresh download of the same app) between the
                // slot grant and here, do not start the transfer.
                if (!currentCoroutineContext().isActive ||
                    downloadTokens[app.id] != token
                ) {
                    return@launch
                }
                Downloader.downloadAndVerify(context, app) { state ->
                    scope.launch(Dispatchers.Main) {
                        if (downloadTokens[app.id] == token) {
                            downloads[app.id] = state
                            // Auto-install opt-in: the moment a
                            // verified package is ready, hand it to
                            // the system installer exactly like the
                            // manual "待安装" tap does (install()
                            // re-checks the unknown-sources grant).
                            // Guarded per download token so a repeat
                            // Ready callback cannot relaunch it.
                            if (state is DownloadState.ReadyToInstall &&
                                autoInstall &&
                                autoInstalledTokens[app.id] != token
                            ) {
                                autoInstalledTokens[app.id] = token
                                install(app)
                            }
                        }
                    }
                }
            } finally {
                withContext(NonCancellable) { releaseDownloadSlot() }
                if (downloadJobs[app.id] === coroutineContext[Job]) {
                    downloadJobs.remove(app.id)
                }
            }
        }
        downloadJobs[app.id] = job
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
