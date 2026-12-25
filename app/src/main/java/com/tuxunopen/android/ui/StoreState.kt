package com.tuxunopen.android.ui

import android.os.SystemClock
import com.tuxunopen.android.BuildConfig
import com.tuxunopen.android.StoreWidgetProvider
import com.tuxunopen.android.data.AutoUpdatePolicy
import com.tuxunopen.android.data.Catalog
import com.tuxunopen.android.data.CatalogChangeEntry
import com.tuxunopen.android.data.CatalogCountSnapshot
import com.tuxunopen.android.data.HomeSection
import com.tuxunopen.android.data.HomeSectionsStore
import com.tuxunopen.android.data.IgnoredUpdatesStore
import com.tuxunopen.android.data.PersonalAppNote
import com.tuxunopen.android.data.PersonalNotesStore
import com.tuxunopen.android.data.RecentlyViewedStore
import com.tuxunopen.android.data.StorageCleaner
import java.util.concurrent.atomic.AtomicBoolean

import com.tuxunopen.android.data.addCatalogChangeNotificationInboxStoreEntry
import com.tuxunopen.android.data.addUpdateNotificationInboxStoreEntry
import com.tuxunopen.android.data.canInstallDownloaderEntry
import com.tuxunopen.android.data.cancelDownloaderEntry
import com.tuxunopen.android.data.clearBatchOperationStoreEntry
import com.tuxunopen.android.data.clearBatchSelectionStoreEntry
import com.tuxunopen.android.data.clearCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.pruneUpdateSubscriptionStoreEntry
import com.tuxunopen.android.data.unsubscribeCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.clearFavoriteGroupsEntry
import com.tuxunopen.android.data.clearNotificationInboxStoreEntry
import com.tuxunopen.android.data.clearReadNotificationInboxStoreEntry
import com.tuxunopen.android.data.createFavoriteGroupsEntry
import com.tuxunopen.android.data.deleteFavoriteGroupsEntry
import com.tuxunopen.android.data.deleteNotificationInboxStoreEntry
import com.tuxunopen.android.data.deleteSavedSearchesEntry
import com.tuxunopen.android.data.detectCatalogSubscriptionAlertsEntry
import com.tuxunopen.android.data.downloadAndVerifyDownloaderEntry
import com.tuxunopen.android.data.fetchRemoteCatalogRepositoryEntry
import com.tuxunopen.android.data.infoInstalledAppsEntry
import com.tuxunopen.android.data.installIntentDownloaderEntry
import com.tuxunopen.android.data.invertBatchSelectionStoreEntry
import com.tuxunopen.android.data.isOnlineNetworkCheckEntry
import com.tuxunopen.android.data.isWifiNetworkCheckEntry
import com.tuxunopen.android.data.launchIntentInstalledAppsEntry
import com.tuxunopen.android.data.listCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.listFavoriteGroupsEntry
import com.tuxunopen.android.data.listNotificationInboxStoreEntry
import com.tuxunopen.android.data.listSavedSearchesEntry
import com.tuxunopen.android.data.listUpdateSubscriptionStoreEntry
import com.tuxunopen.android.data.loadBatchOperationStoreEntry
import com.tuxunopen.android.data.loadBatchSelectionStoreEntry
import com.tuxunopen.android.data.loadFavoritesStoreEntry
import com.tuxunopen.android.data.loadLocalCatalogRepositoryEntry
import com.tuxunopen.android.data.loadSettingsStoreEntry
import com.tuxunopen.android.data.logAppLogEntry
import com.tuxunopen.android.data.markAllReadNotificationInboxStoreEntry
import com.tuxunopen.android.data.markReadNotificationInboxStoreEntry
import com.tuxunopen.android.data.setReadNotificationInboxStoreEntry
import com.tuxunopen.android.data.markUsedSavedSearchesEntry
import com.tuxunopen.android.data.renameSavedSearchesEntry
import com.tuxunopen.android.data.mergeUpdateSubscriptionStoreEntry
import com.tuxunopen.android.data.moveAppFavoriteGroupsEntry
import com.tuxunopen.android.data.pauseAllDownloaderEntry
import com.tuxunopen.android.data.preloadCatalogImagesIconPreloaderEntry
import com.tuxunopen.android.data.preloadIconPreloaderEntry
import com.tuxunopen.android.data.preloadUrlsIconPreloaderEntry
import com.tuxunopen.android.data.readAppLogEntry
import com.tuxunopen.android.data.recordAlertsCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.renameFavoriteGroupsEntry
import com.tuxunopen.android.data.resumeAllDownloaderEntry
import com.tuxunopen.android.data.retryUnfinishedBatchOperationStoreEntry
import com.tuxunopen.android.data.saveFavoritesStoreEntry
import com.tuxunopen.android.data.saveSavedSearchesEntry
import com.tuxunopen.android.data.saveSettingsStoreEntry
import com.tuxunopen.android.data.selectAllBatchSelectionStoreEntry
import com.tuxunopen.android.data.setNotifyUpdatesCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.setStatusBatchOperationStoreEntry
import com.tuxunopen.android.data.startBatchOperationStoreEntry
import com.tuxunopen.android.data.toggleBatchSelectionStoreEntry
import com.tuxunopen.android.data.toggleCatalogSubscriptionStoreEntry
import com.tuxunopen.android.data.togglePinSavedSearchesEntry
import com.tuxunopen.android.data.toggleUpdateSubscriptionStoreEntry
import com.tuxunopen.android.data.clearVersionSnapshotInstalledAppsEntry
import com.tuxunopen.android.data.versionInfoInstalledAppsEntry

import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.sharedCalendarEntry

import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.delayEntry
import com.tuxunopen.android.data.mutexEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued
import com.tuxunopen.android.data.downloadFailedEntry

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.keysEntry
import com.tuxunopen.android.data.valuesEntry
import com.tuxunopen.android.data.lastIndexEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.hashSetEntry
import com.tuxunopen.android.data.intentEntry

import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.synchronizedEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedBatchItemStatusPending
import com.tuxunopen.android.data.SharedBatchOperationUpdate
import com.tuxunopen.android.data.SharedImagePreloadPolicyOff
import com.tuxunopen.android.data.SharedPerfEventKindCatalogLocalLoad
import com.tuxunopen.android.data.SharedPerfEventKindCatalogNetworkFetch
import com.tuxunopen.android.data.elapsedRealtimeEntry
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.SharedCalendarHourOfDay
import com.tuxunopen.android.data.writeTextEntry
import com.tuxunopen.android.data.addFlagsEntry
import com.tuxunopen.android.data.showEntry
import com.tuxunopen.android.data.cancelEntry
import com.tuxunopen.android.data.startActivityEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.removeEntry

import com.tuxunopen.android.data.fileEntry
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchEntry
import com.tuxunopen.android.data.launchIoEntry
import com.tuxunopen.android.data.launchMainEntry
import com.tuxunopen.android.data.withMainEntry
import com.tuxunopen.android.data.withNonCancellableEntry

import com.tuxunopen.android.data.nowMillisEntry

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.tuxunopen.android.data.AppLog
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogSearchFilter
import com.tuxunopen.android.data.CatalogSource
import com.tuxunopen.android.data.FavoriteGroup
import com.tuxunopen.android.data.FavoriteGroups
import com.tuxunopen.android.data.SavedSearch
import com.tuxunopen.android.data.SavedSearches
import com.tuxunopen.android.data.CatalogOrigin
import com.tuxunopen.android.data.CatalogRepository
import com.tuxunopen.android.data.CatalogState
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.Downloader
import com.tuxunopen.android.data.FavoritesStore
import com.tuxunopen.android.data.InstalledApps
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.NonCatalogInstalledApp
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.SettingsStore
import com.tuxunopen.android.data.StoreSettings
import com.tuxunopen.android.data.UpdateSubscriptionStore
import com.tuxunopen.android.data.CatalogSubscription
import com.tuxunopen.android.data.CatalogSubscriptionAlerts
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.CatalogSubscriptionStore
import com.tuxunopen.android.data.PerfAuditStore
import com.tuxunopen.android.data.BatchItemStatus
import com.tuxunopen.android.data.BatchOperation
import com.tuxunopen.android.data.BatchOperationState
import com.tuxunopen.android.data.BatchOperationStore
import com.tuxunopen.android.data.BatchSelectionStore
import com.tuxunopen.android.data.IconPreloader
import com.tuxunopen.android.data.ImagePreloadPolicy
import com.tuxunopen.android.data.InboxEntry
import com.tuxunopen.android.data.InboxKind
import com.tuxunopen.android.data.NotificationInboxStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock
import java.io.File
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.equalsIgnoreCaseEntry
import com.tuxunopen.android.data.ifBlankOrNullDirect
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.takeIfEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.alsoEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.emptyMapEntry
import com.tuxunopen.android.data.mutableMapOfEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.replaceEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.removeAtEntry
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.sortWithEntry
import com.tuxunopen.android.data.runEntry
import com.tuxunopen.android.data.coerceAtMostEntry

/** Single UI state holder for the whole store. */
internal class StoreState(private val context: Context, private val scope: CoroutineScope) {

    // Safe mode (v10.184.0): first launch after an
    // update or after a crash shows the local catalog
    // only; auto refresh, preload, badge and widget
    // work wait for a stable launch.
    val safeMode: Boolean =
        com.tuxunopen.android.data.StartupGuard.safeMode

    var catalogState by mutableStateEntry<CatalogState?>(null)
        private set
    var refreshing by mutableStateEntry(false)
        private set
    // Fix (v6.92.0): in-flight guard separate from the
    // spinner flag; silent auto-refresh never set
    // refreshing, so manual+silent ran concurrently.
    private val refreshInFlight =
        AtomicBoolean(false)
    var settings by mutableStateEntry(SettingsStore.loadSettingsStoreEntry(context))
        private set
    var installedTick by mutableIntStateOf(0)
        private set

    val downloads = mutableStateMapOf<String, DownloadState>()
    var favorites by mutableStateEntry(FavoritesStore.loadFavoritesStoreEntry(context))
        private set
    var recentlyViewed by mutableStateEntry(
        RecentlyViewedStore.list(context)
    )
        private set
    // Slim (v6.22.0): read in the background backfill
    // below, not synchronously before the first frame.
    var ignoredUpdates by mutableStateEntry<Set<String>>(emptySetEntry())
        private set

    /** First-launch onboarding gate (v1.0.0), UI-local pref. */
    var onboardingDone by mutableStateEntry(
        UiPrefsStore.onboardingDoneUiPrefsStoreEntry(context)
    )
        private set

    internal fun finishOnboarding() {
        onboardingDone = true
        UiPrefsStore.saveOnboardingDoneUiPrefsStoreEntry(context, true)
        // whats-new (v10.552.0): finishing the
        // intro records the current version as
        // seen, so a fresh install never gets
        // the upgrade note on top of it. A
        // replay from the About page records
        // the same code again, which changes
        // nothing.
        showWhatsNew = false
        UiPrefsStore.saveLastSeenVersionCode(
            context,
            BuildConfig.VERSION_CODE,
        )
        hapticsDoubleClickEntry()
    }

    // whats-new (v10.552.0): true only when
    // the intro is done and the recorded
    // seen version is older than this build
    // (zero included: users from before the
    // record existed). Same version, a
    // downgrade, or a fresh install never
    // shows it. Dismissing records this
    // build, so it shows once per version.
    var showWhatsNew by mutableStateEntry(
        onboardingDone &&
            UiPrefsStore.lastSeenVersionCode(context) <
            BuildConfig.VERSION_CODE
    )
        private set

    internal fun dismissWhatsNew() {
        showWhatsNew = false
        UiPrefsStore.saveLastSeenVersionCode(
            context,
            BuildConfig.VERSION_CODE,
        )
        hapticsTickEntry()
    }

    /** About page: replay the intro on demand. */
    internal fun reopenOnboarding() {
        onboardingDone = false
        UiPrefsStore.saveOnboardingDoneUiPrefsStoreEntry(context, false)
        hapticsTickEntry()
    }

    // record-history (v10.467.0):
    // off pauses new search-word
    // and recently-viewed writes;
    // old records are untouched.
    var recordHistory by mutableStateEntry(
        V12Prefs.recordHistory(context)
    )
        private set

    internal fun updateRecordHistory(value: Boolean) {
        recordHistory = value
        V12Prefs.saveRecordHistory(context, value)
        hapticsTickEntry()
    }

    // start-tab (v10.468.0): the
    // page a plain launch lands
    // on; changing it never jumps
    // the page being looked at.
    var startTab by mutableStateEntry(
        V12Prefs.startTab(context)
    )
        private set

    internal fun updateStartTab(value: String) {
        startTab = value
        V12Prefs.saveStartTab(context, value)
        hapticsTickEntry()
    }

    // keep-awake-while-downloading
    // (v10.469.0): keep the screen
    // on while a download runs.
    // Default off; the verdict
    // below reads the same download
    // table and pause marks the
    // queue page shows.
    var keepAwakeWhileDownloading by
        mutableStateEntry(
            V12Prefs.keepAwakeWhileDownloading(
                context
            )
        )
        private set

    internal fun updateKeepAwakeWhileDownloading(
        value: Boolean,
    ) {
        keepAwakeWhileDownloading = value
        V12Prefs.saveKeepAwakeWhileDownloading(
            context, value
        )
        hapticsTickEntry()
    }

    // update-badge (v10.472.0):
    // show the updatable-count
    // badge on the bottom-bar
    // updates icon. Default on;
    // the count itself and every
    // other surface keep working
    // either way.
    var showUpdateBadge by mutableStateEntry(
        V12Prefs.showUpdateBadge(context)
    )
        private set

    internal fun updateShowUpdateBadge(
        value: Boolean,
    ) {
        showUpdateBadge = value
        V12Prefs.saveShowUpdateBadge(
            context, value
        )
        hapticsTickEntry()
    }

    // row-stars (v10.473.0):
    // show the star count on
    // the standard list row.
    // Default on; detail,
    // compare, featured cards
    // and star sorting keep
    // working either way.
    var showRowStars by mutableStateEntry(
        V12Prefs.showRowStars(context)
    )
        private set

    internal fun updateShowRowStars(
        value: Boolean,
    ) {
        showRowStars = value
        V12Prefs.saveShowRowStars(
            context, value
        )
        hapticsTickEntry()
    }

    // True only while the switch is
    // on and at least one download
    // is really moving: queued or
    // downloading and not held by
    // pause-all or its own pause,
    // or verifying (that check
    // finishes even while paused).
    // Done, failed, ready to
    // install and fully paused
    // downloads never keep the
    // screen on.
    internal fun keepScreenAwakeNow(): Boolean {
        if (!keepAwakeWhileDownloading) {
            return false
        }
        for ((id, d) in downloads) {
            if (d is DownloadState.Verifying) {
                return true
            }
            if (pausedAll) {
                continue
            }
            if (id in pausedDownloadIds) {
                continue
            }
            if (d is DownloadState.Downloading ||
                d == SharedDownloadQueued
            ) {
                return true
            }
        }
        return false
    }

    internal fun markViewed(app: CatalogApp) {
        if (!recordHistory) {
            return
        }
        recentlyViewed =
            RecentlyViewedStore.add(context, app.id)
    }

    var refreshNote by mutableStateEntry<String?>(null)
        private set

    // catalog-freshness-fix (v10.343.0): a manual
    // refresh tap that lands while a silent one is
    // already running still gets a real result
    // note when that refresh finishes.
    private var manualRefreshWanted = false

    /** Diff banner close button. */
    internal fun dismissRefreshNote() {
        refreshNote = null
        hapticsTickEntry()
    }

    /** Five-step font scale level (0 标准 … 4 巨无霸, v1.4.0),
     *  UI-local pref; migrates the old large-font switch. */
    var fontScaleLevel by mutableIntStateOf(
        FontScaleStore.loadFontScaleStoreEntry(context, settings.largeFont)
    )
        private set

    internal fun updateFontScaleLevel(level: Int) {
        val clamped = level.coerceInEntry(0, 4)
        fontScaleLevel = clamped
        FontScaleStore.saveFontScaleStoreEntry(context, clamped)
        // Keep the data-layer switch in sync so nothing disagrees.
        settings = settings.copy(largeFont = clamped > 0)
        SettingsStore.saveSettingsStoreEntry(context, settings)
        hapticsTickEntry()
    }

    /** Download-finished auto-install (v0.8.0, UI-local pref until
     *  the data layer carries it). Default off: installing is the
     *  user's call unless they explicitly opt in. */
    var autoInstall by mutableStateEntry(UiPrefsStore.autoInstallUiPrefsStoreEntry(context))
        private set

    internal fun updateAutoInstall(value: Boolean) {
        autoInstall = value
        UiPrefsStore.saveAutoInstallUiPrefsStoreEntry(context, value)
        hapticsTickEntry()
    }

    /** AMOLED pure-black dark (v0.8.0, UI-local pref). */
    var amoledDark by mutableStateEntry(UiPrefsStore.amoledDarkUiPrefsStoreEntry(context))
        private set

    internal fun updateAmoledDark(value: Boolean) {
        amoledDark = value
        UiPrefsStore.saveAmoledDarkUiPrefsStoreEntry(context, value)
        hapticsTickEntry()
    }

    /** Update-available notification (v0.9.0, UI-local pref).
     *  Turning it off also forgets what was already notified, so
     *  turning it back on reports the current updates once. */
    var updateNotify by mutableStateEntry(UiPrefsStore.updateNotifyUiPrefsStoreEntry(context))
        private set

    internal fun updateUpdateNotify(value: Boolean) {
        updateNotify = value
        UiPrefsStore.saveUpdateNotifyUiPrefsStoreEntry(context, value)
        // Keep the data-layer switch in sync: shouldNotifyUpdate
        // reads settings.notifyUpdates, this UI pref is older.
        if (settings.notifyUpdates != value) {
            settings = settings.copy(notifyUpdates = value)
            SettingsStore.saveSettingsStoreEntry(context, settings)
        }
        if (!value) {
            UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(context, emptySetEntry())
        }
        hapticsTickEntry()
    }

    /** Compare selection (v1.2.0): at most two app ids, in pick
     *  order, persisted so the tray survives a restart. Adding a
     *  third app replaces the earliest pick (the tray shows the
     *  swap, nothing changes silently off-screen). */
    var compareIds by mutableStateEntry<List<String>>(emptyListEntry())
        private set

    internal fun toggleCompare(app: CatalogApp) {
        compareIds = when {
            app.id in compareIds -> compareIds - app.id
            compareIds.sizeEntry() < 2 -> compareIds + app.id
            else -> listOfEntry(compareIds[1], app.id)
        }
        V12Prefs.saveCompareIdsV12PrefsEntry(context, compareIds)
        hapticsTickEntry()
    }

    internal fun clearCompare() {
        if (compareIds.isEmptyEntry()) return
        compareIds = emptyListEntry()
        V12Prefs.saveCompareIdsV12PrefsEntry(context, compareIds)
        hapticsTickEntry()
    }

    // recommend-hide (v10.372.0): apps the
    // user said 不感兴趣 to. One set feeds
    // the home strip and the recommend page
    // through the engine signals; hiding
    // never touches favorites, ratings or
    // the taste profile. Stored on-device
    // only (V12Prefs), backfilled below.
    var hiddenRecommendIds by mutableStateEntry<Set<String>>(
        emptySetEntry()
    )
        private set

    internal fun hideRecommend(app: CatalogApp) {
        if (app.id in hiddenRecommendIds) return
        hiddenRecommendIds = hiddenRecommendIds + app.id
        V12Prefs.saveHiddenRecommendIds(
            context, hiddenRecommendIds
        )
        hapticsTickEntry()
    }

    internal fun unhideRecommend(appId: String) {
        if (appId !in hiddenRecommendIds) return
        hiddenRecommendIds = hiddenRecommendIds - appId
        V12Prefs.saveHiddenRecommendIds(
            context, hiddenRecommendIds
        )
        hapticsTickEntry()
    }

    internal fun restoreAllRecommend() {
        if (hiddenRecommendIds.isEmptyEntry()) return
        hiddenRecommendIds = emptySetEntry()
        V12Prefs.saveHiddenRecommendIds(
            context, hiddenRecommendIds
        )
        hapticsTickEntry()
    }

    // subscription-hit-remove (v10.463.0):
    // ids dismissed from the recent
    // subscription hits. Dismissing
    // never touches the subscriptions
    // themselves, favorites or
    // downloads. Stored on-device only
    // (V12Prefs), backfilled below.
    var dismissedHitIds by mutableStateEntry<Set<String>>(
        emptySetEntry()
    )
        private set

    internal fun dismissSubscriptionHit(
        app: CatalogApp,
    ): Boolean {
        if (app.id in dismissedHitIds) return false
        dismissedHitIds = dismissedHitIds + app.id
        V12Prefs.saveDismissedHitIds(
            context, dismissedHitIds
        )
        hapticsTickEntry()
        return true
    }

    // favorites-pin-row (v10.464.0):
    // pinned favorite ids, newest pin
    // first. Only the favorites page
    // default order reads this; the
    // favorites set, groups, tags and
    // export order stay untouched.
    // Stored on-device only (V12Prefs),
    // backfilled below. Unfavoriting
    // keeps the pin record, same as
    // tags and groups.
    var pinnedFavoriteIds by
        mutableStateEntry<List<String>>(
            emptyListEntry()
        )
        private set

    internal fun togglePinnedFavorite(
        app: CatalogApp,
    ): Boolean {
        val nowPinned = app.id !in pinnedFavoriteIds
        val out = arrayListEntry<String>(
            pinnedFavoriteIds.sizeEntry() + 1
        )
        if (nowPinned) {
            out.addEntry(app.id)
        }
        for (id in pinnedFavoriteIds) {
            if (id != app.id) {
                out.addEntry(id)
            }
        }
        pinnedFavoriteIds = out
        V12Prefs.savePinnedFavoriteIds(
            context, pinnedFavoriteIds
        )
        hapticsTickEntry()
        return nowPinned
    }

    // compare-history (v10.465.0):
    // saved compare pairs as
    // [idA, idB, nameA, nameB] in
    // saved left/right order, newest
    // first, at most 100 since
    // v10.515.0 (was 20). Saving or
    // removing a pair never touches
    // the current picks, favorites
    // or downloads. Stored on-device
    // only (V12Prefs), backfilled
    // below.
    var compareHistory by
        mutableStateEntry<List<List<String>>>(
            emptyListEntry()
        )
        private set

    // Returns true when the oldest
    // saved pair was squeezed out.
    internal fun saveCompareHistoryPair(
        a: CatalogApp,
        b: CatalogApp,
    ): Boolean {
        val nameA = a.name
            .replaceEntry("\t", " ")
            .replaceEntry("\n", " ")
            .replaceEntry("\r", " ")
            .takeEntry(80)
        val nameB = b.name
            .replaceEntry("\t", " ")
            .replaceEntry("\n", " ")
            .replaceEntry("\r", " ")
            .takeEntry(80)
        val out =
            arrayListEntry<List<String>>(100)
        out.addEntry(
            listOfEntry(a.id, b.id, nameA, nameB)
        )
        for (entry in compareHistory) {
            if (entry.sizeEntry() >= 2 &&
                entry[0] == a.id &&
                entry[1] == b.id
            ) {
                continue
            }
            out.addEntry(entry)
        }
        var droppedOldest = false
        while (out.sizeEntry() > 100) {
            out.removeAtEntry(out.sizeEntry() - 1)
            droppedOldest = true
        }
        compareHistory = out
        V12Prefs.saveCompareHistory(
            context, compareHistory
        )
        hapticsTickEntry()
        return droppedOldest
    }

    internal fun removeCompareHistoryPair(
        idA: String,
        idB: String,
    ): Boolean {
        var removed = false
        val out =
            arrayListEntry<List<String>>(100)
        for (entry in compareHistory) {
            if (entry.sizeEntry() >= 2 &&
                entry[0] == idA &&
                entry[1] == idB
            ) {
                removed = true
                continue
            }
            out.addEntry(entry)
        }
        if (!removed) return false
        compareHistory = out
        V12Prefs.saveCompareHistory(
            context, compareHistory
        )
        hapticsTickEntry()
        return true
    }

    internal fun restoreCompareHistoryPair(
        idA: String,
        idB: String,
    ) {
        compareIds = listOfEntry(idA, idB)
        V12Prefs.saveCompareIdsV12PrefsEntry(
            context, compareIds
        )
        hapticsTickEntry()
    }

    /** Download speed limit in KB/s, 0 = unlimited (v1.2.0).
     *  Lives in data settings; Downloader's pacing gate reads
     *  it live, so changing it also caps running downloads. */
    val speedLimitKbps
        get() = settings.downloadSpeedLimitKbps

    internal fun updateSpeedLimitKbps(kbps: Int) {
        updateSettings(
            settings.copy(
                downloadSpeedLimitKbps =
                    kbps.coerceInEntry(0, 1_000_000),
            )
        )
    }

    /** Offline mode (v1.2.0, data setting): catalog refresh
     *  and new downloads are blocked (data layer enforces both,
     *  UI guards here give the plain-language note), uncached
     *  icons/screenshots are not fetched. Downloads already
     *  running are NOT cut off mid-transfer. */
    val offlineMode
        get() = settings.offlineMode

    internal fun updateOfflineMode(value: Boolean) {
        updateSettings(settings.copy(offlineMode = value))
        refreshNote = if (value) {
            "离线模式已开：目录不刷新、新下载会被拦下，" +
                "正在下的不会被掐断。"
        } else {
            "离线模式已关，可以刷新目录和下载了。"
        }
    }

    /** Per-app update subscriptions (v1.2.0, data store):
     *  a subscribed app notifies when it is installed and has
     *  an update, even with the global reminder off; an
     *  ignored update still wins. See shouldNotifyUpdate. */
    var subscriptions by mutableStateEntry<Set<String>>(emptySetEntry())
        private set

    internal fun toggleSubscription(app: CatalogApp) {
        val nowSubscribed =
            UpdateSubscriptionStore.toggleUpdateSubscriptionStoreEntry(context, app.id)
        if (nowSubscribed) {
            // Seed the notified set with the current version so
            // subscribing never fires a reminder for the version
            // already on screen; only the NEXT one notifies.
            val notified = UiPrefsStore.notifiedUpdatesUiPrefsStoreEntry(context) +
                (app.id + "@${app.version}")
            UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(context, notified)
        }
        subscriptions = UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context)
        hapticsTickEntry()
    }

    /** Merge imported subscriptions (backup restore); never wipes. */
    internal fun mergeSubscriptions(ids: Collection<String>): Int {
        val added = UpdateSubscriptionStore.mergeUpdateSubscriptionStoreEntry(context, ids)
        if (added > 0) {
            subscriptions = UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context)
        }
        return added
    }

    /**
     * batch-subscribe (v10.340.0): turn update
     * reminders on for a picked batch in one go.
     * Merge-only: already-subscribed apps stay
     * on and are never toggled off or double
     * counted. Newly subscribed apps get their
     * current version seeded into the notified
     * set, same as the detail-page toggle, so
     * only the NEXT version reminds. Returns the
     * real newly-subscribed count.
     */
    internal fun subscribeApps(
        apps: List<CatalogApp>,
    ): Int {
        val fresh = arrayListEntry<CatalogApp>(apps.sizeEntry())
        val freshIds = linkedHashSetEntry<String>(
            apps.sizeEntry() * 2 + 2
        )
        for (app in apps) {
            if (app.id !in subscriptions) {
                fresh.addEntry(app)
                freshIds.addEntry(app.id)
            }
        }
        if (fresh.isEmptyEntry()) return 0
        val added = mergeSubscriptions(freshIds)
        if (added > 0) {
            var notified = UiPrefsStore
                .notifiedUpdatesUiPrefsStoreEntry(context)
            for (app in fresh) {
                notified = notified + (app.id + "@" + app.version)
            }
            UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(
                context, notified
            )
        }
        return added
    }

    /**
     * batch-unsubscribe (v10.384.0): turn update
     * reminders off for every picked app that
     * has one on, in one persist; picks without
     * a subscription stay untouched. Returns
     * the real removed count.
     */
    internal fun unsubscribeApps(
        apps: List<CatalogApp>,
    ): Int {
        val ids = linkedHashSetEntry<String>(
            apps.sizeEntry() * 2 + 2
        )
        for (app in apps) {
            if (app.id in subscriptions) {
                ids.addEntry(app.id)
            }
        }
        if (ids.isEmptyEntry()) return 0
        val removed = UpdateSubscriptionStore
            .removeMany(context, ids)
        if (removed > 0) {
            subscriptions = UpdateSubscriptionStore
                .listUpdateSubscriptionStoreEntry(context)
        }
        return removed
    }

    /**
     * single-sub-clear (v10.452.0): cancel
     * every single-app update subscription
     * in one persist, including ids no
     * longer in the catalog; category and
     * author subscriptions stay untouched.
     * Returns the real removed count.
     */
    internal fun clearSingleSubscriptions(): Int {
        if (subscriptions.isEmptyEntry()) return 0
        val removed = UpdateSubscriptionStore
            .removeMany(context, subscriptions)
        if (removed > 0) {
            subscriptions = UpdateSubscriptionStore
                .listUpdateSubscriptionStoreEntry(context)
        }
        return removed
    }

    /**
     * orphan-subscriptions (v10.342.0):
     * drop single-app subscriptions whose id
     * is not in [validSingleIds] and author
     * subscriptions named in [orphanAuthors].
     * Category subscriptions and everything
     * still in the catalog stay untouched.
     * Callers must only pass a loaded
     * catalog, never an empty one. Returns
     * the real removed counts (single,
     * author), measured before/after.
     */
    internal fun pruneOrphanSubscriptions(
        validSingleIds: Set<String>,
        orphanAuthors: List<String>,
    ): Pair<Int, Int> {
        val beforeSingle = subscriptions.sizeEntry()
        val kept = UpdateSubscriptionStore
            .pruneUpdateSubscriptionStoreEntry(
                context, validSingleIds,
            )
        subscriptions = kept
        var removedAuthors = 0
        for (author in orphanAuthors) {
            if (CatalogSubscriptionStore
                    .unsubscribeCatalogSubscriptionStoreEntry(
                        context,
                        CatalogSubscriptionKind.AUTHOR,
                        author,
                    )
            ) {
                removedAuthors++
            }
        }
        refreshCatalogSubscriptions()
        hapticsTickEntry()
        return (beforeSingle - kept.sizeEntry()) to
            removedAuthors
    }

    /**
     * batch-ignore (v10.345.0): make the
     * picked apps skip this update in one
     * go. Merge-only: already-ignored apps
     * stay ignored and are never toggled
     * back or double counted; unpicked
     * pending updates are untouched.
     * Callers pass only in-store apps with
     * an update waiting. Returns the real
     * newly-ignored count.
     */
    internal fun ignoreApps(
        apps: List<CatalogApp>,
    ): Int {
        val freshIds = linkedHashSetEntry<String>(
            apps.sizeEntry() * 2 + 2
        )
        for (app in apps) {
            if (app.id !in ignoredUpdates) {
                freshIds.addEntry(app.id)
            }
        }
        if (freshIds.isEmptyEntry()) return 0
        val before = ignoredUpdates.sizeEntry()
        setIgnored(ignoredUpdates + freshIds)
        hapticsTickEntry()
        return ignoredUpdates.sizeEntry() - before
    }

    /**
     * batch-unignore (v10.451.0): restore
     * update reminders for every picked app
     * currently ignored, in one persist;
     * picks that were never ignored and
     * unpicked ignored apps stay untouched.
     * Returns the real restored count.
     */
    internal fun unignoreApps(
        apps: List<CatalogApp>,
    ): Int {
        val ids = linkedHashSetEntry<String>(
            apps.sizeEntry() * 2 + 2
        )
        for (app in apps) {
            if (app.id in ignoredUpdates) {
                ids.addEntry(app.id)
            }
        }
        if (ids.isEmptyEntry()) return 0
        val before = ignoredUpdates.sizeEntry()
        setIgnored(ignoredUpdates - ids)
        hapticsTickEntry()
        return before - ignoredUpdates.sizeEntry()
    }

    /** Category/author subscriptions (v1.9.0, data store):
     *  "tell me when a new app lands in this category / from
     *  this author". Alerts are detected after each catalog
     *  refresh against the stored change history; see
     *  [checkCatalogSubscriptionAlerts]. */
    var catalogSubscriptions by mutableStateEntry<
        List<CatalogSubscription>>(emptyListEntry())
        private set

    internal fun refreshCatalogSubscriptions() {
        catalogSubscriptions = CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context)
    }

    /** Flip one category/author subscription; returns new state. */
    internal fun toggleCatalogSubscription(
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean {
        val nowOn = CatalogSubscriptionStore.toggleCatalogSubscriptionStoreEntry(
            context, kind, value
        )
        refreshCatalogSubscriptions()
        hapticsTickEntry()
        return nowOn
    }

    internal fun setCatalogSubscriptionNotifyUpdates(
        sub: CatalogSubscription,
        value: Boolean,
    ) {
        CatalogSubscriptionStore.setNotifyUpdatesCatalogSubscriptionStoreEntry(
            context, sub.kind, sub.value, value
        )
        refreshCatalogSubscriptions()
        hapticsTickEntry()
    }

    internal fun clearCatalogSubscriptions() {
        CatalogSubscriptionStore.clearCatalogSubscriptionStoreEntry(context)
        refreshCatalogSubscriptions()
        hapticsTickEntry()
    }

    internal fun isCatalogSubscribed(
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean {
        // Perf (v6.66.0): any{} lambda pass; scan
        // directly to the hit. Same answer.
        for (sub in catalogSubscriptions) {
            if (sub.kind == kind &&
                sub.value.equalsIgnoreCaseEntry(value, ignoreCase = true)
            ) {
                return true
            }
        }
        return false
    }

    /**
     * After a catalog lands (IO thread): replay the newest
     * stored change entry through the data detector and alert
     * on subscription hits. Guards keep it honest and quiet:
     * entries from before a subscription existed never alert,
     * and an entry already alerted for a subscription (its
     * lastAlertAtMillis is past the entry) never alerts twice.
     * The notifyCatalogChanges switch gates the whole thing,
     * same as the catalog-change inbox entries.
     */
    private inline fun checkCatalogSubscriptionAlerts(
        apps: List<CatalogApp>,
    ) {
        if (!settings.notifyCatalogChanges) return
        val subs = CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context)
        if (subs.isEmptyEntry()) return
        val entry = changeHistory.firstDirectOrNull() ?: return
        // Perf (v6.62.0): filter copied the eligible
        // subscriptions; collect directly. Same list.
        // Perf (v10.34.0): presized to the
        // subscription list; same eligible list.
        val eligible = arrayListEntry<CatalogSubscription>(
            subs.sizeEntry()
        )
        for (sub in subs) {
            if (entry.timeMillis > sub.createdAtMillis &&
                entry.timeMillis > sub.lastAlertAtMillis
            ) {
                eligible.addEntry(sub)
            }
        }
        if (eligible.isEmptyEntry()) return
        val alerts = CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
            eligible, apps, entry
        )
        if (alerts.isEmptyEntry()) return
        CatalogSubscriptionStore.recordAlertsCatalogSubscriptionStoreEntry(context, alerts)
        SubscriptionNotifier.notifyAlertsSubscriptionNotifierEntry(context, alerts)
        // Slim (v6.18.0): read both lists here on IO; the
        // main thread only assigns.
        val freshSubs = CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context)
        val freshInbox = NotificationInboxStore.listNotificationInboxStoreEntry(context)
        scope.launchMainEntry {
            catalogSubscriptions = freshSubs
            inbox = freshInbox
        }
    }

    /** Catalog source (v1.3.0, data setting): official or a
     *  public mirror for the catalog JSON only. Picking one
     *  refreshes right away so the settings page can say which
     *  source actually served the catalog (mirror failure falls
     *  back to official in the data layer, never silently). */
    val catalogSource
        get() = settings.catalogSourceOption

    internal fun updateCatalogSource(source: CatalogSource) {
        if (source == catalogSource) {
            refresh()
            return
        }
        updateSettings(settings.copy(catalogSource = source.id))
        refreshNote = if (source.isMirror) {
            "目录源已切到${source.label}，正在刷新。" +
                "镜像只镜像目录文件，安装包还是直连官方渠道；" +
                "拉不到会自动切回官方源并告诉你。"
        } else {
            "目录源已切回官方源，正在刷新。"
        }
        refresh()
    }

    /** Download-finished auto-clean + offline retention (v1.3.0,
     *  data settings enforced by StorageManager). */
    internal inline fun updateAutoCleanAfterDownload(value: Boolean) {
        updateSettings(settings.copy(autoCleanAfterDownload = value))
    }

    internal fun updateOfflineRetentionDays(days: Int) {
        updateSettings(
            settings.copy(offlineRetentionDays = days.coerceAtLeastEntry(0))
        )
    }

    /** Favorite groups/folders (v1.3.0, data store): one group
     *  per app, deleting a group never unfavorites its apps. */
    var favoriteGroups by mutableStateEntry<List<FavoriteGroup>>(emptyListEntry())
        private set

    internal fun refreshFavoriteGroups() {
        favoriteGroups = FavoriteGroups.listFavoriteGroupsEntry(context)
        favorites = FavoritesStore.loadFavoritesStoreEntry(context)
    }

    /** Group holding [app], counting only live favorites. */
    internal fun groupOf(app: CatalogApp): FavoriteGroup? =
        if (app.id !in favorites) {
            null
        } else {
            // Perf (v6.66.0): firstOrNull lambda
            // pass; scan directly to the hit.
            runEntry {
                var found: FavoriteGroup? = null
                for (group in favoriteGroups) {
                    if (app.id in group.appIds) {
                        found = group
                        break
                    }
                }
                found
            }
        }

    /** Create a group; returns it, throws plain words on error. */
    internal fun createFavoriteGroup(name: String): FavoriteGroup {
        val group = FavoriteGroups.createFavoriteGroupsEntry(context, name)
        refreshFavoriteGroups()
        hapticsDoubleClickEntry()
        return group
    }

    internal fun renameFavoriteGroup(groupId: String, name: String) {
        FavoriteGroups.renameFavoriteGroupsEntry(context, groupId, name)
        refreshFavoriteGroups()
        hapticsTickEntry()
    }

    internal fun deleteFavoriteGroup(groupId: String) {
        FavoriteGroups.deleteFavoriteGroupsEntry(context, groupId)
        refreshFavoriteGroups()
        hapticsTickEntry()
    }

    // favorite-group-move (v10.450.0):
    // one step in display order; false at
    // either end or when the group is gone,
    // and then nothing is refreshed.
    internal fun moveFavoriteGroup(
        groupId: String,
        delta: Int,
    ): Boolean {
        val moved = FavoriteGroups.moveGroup(
            context, groupId, delta
        )
        if (moved) {
            refreshFavoriteGroups()
            hapticsTickEntry()
        }
        return moved
    }

    // favorites-group-merge (v10.462.0):
    // whole group into another group in
    // one persist; the return code is
    // FavoriteGroups.mergeGroup's own
    // (added count, -1 gone, -2 full),
    // and only a real merge refreshes.
    internal fun mergeFavoriteGroup(
        sourceId: String,
        targetId: String,
    ): Int {
        val code = FavoriteGroups.mergeGroup(
            context, sourceId, targetId
        )
        if (code >= 0) {
            refreshFavoriteGroups()
            hapticsTickEntry()
        }
        return code
    }

    /**
     * Move a favorite into a group (null =
     * ungrouped). False when the target group
     * is full and the app did not land (then
     * nothing changed: old group, favorite
     * state and order all stay).
     */
    internal fun moveFavoriteToGroup(
        app: CatalogApp,
        groupId: String?,
    ): Boolean {
        val landed =
            FavoriteGroups.moveAppFavoriteGroupsEntry(
                context, app.id, groupId
            )
        if (groupId != null && landed == null) {
            return false
        }
        refreshFavoriteGroups()
        hapticsTickEntry()
        return true
    }

    // favorites-ungrouped-move-all (v10.381.0):
    // one pass, returns how many really landed
    // (member cap may leave some ungrouped).
    internal fun moveUngroupedFavorites(
        ids: List<String>,
        groupId: String,
    ): Int {
        val moved = FavoriteGroups.moveUngrouped(
            context, ids, groupId
        )
        if (moved > 0) {
            refreshFavoriteGroups()
            hapticsTickEntry()
        }
        return moved
    }

    /** Saved search conditions (v1.3.0, data store), pinned first. */
    var savedSearches by mutableStateEntry<List<SavedSearch>>(emptyListEntry())
        private set

    internal fun refreshSavedSearches() {
        savedSearches = SavedSearches.listSavedSearchesEntry(context)
    }

    internal fun saveSearchCondition(
        name: String,
        query: String,
        filter: CatalogSearchFilter,
        favoritesOnly: Boolean,
        category: String?,
        sort: String?,
        pinned: Boolean,
    ): SavedSearch {
        val saved = SavedSearches.saveSavedSearchesEntry(
            context,
            name = name,
            query = query,
            filter = filter,
            favoritesOnly = favoritesOnly,
            category = category,
            sort = sort,
            pinned = pinned
        )
        refreshSavedSearches()
        hapticsDoubleClickEntry()
        return saved
    }

    internal fun toggleSavedSearchPin(id: String) {
        SavedSearches.togglePinSavedSearchesEntry(context, id)
        refreshSavedSearches()
        hapticsTickEntry()
    }

    // saved-search-rename (v10.336.0): only
    // the name changes; the store copy keeps
    // condition, pin, use count and order.
    // Null when the entry is already gone,
    // plain words thrown on a blank name.
    internal fun renameSavedSearch(
        id: String,
        name: String,
    ): SavedSearch? {
        val renamed =
            SavedSearches.renameSavedSearchesEntry(
                context, id, name
            )
        refreshSavedSearches()
        hapticsTickEntry()
        return renamed
    }

    internal fun deleteSavedSearch(id: String) {
        SavedSearches.deleteSavedSearchesEntry(context, id)
        refreshSavedSearches()
        hapticsTickEntry()
    }

    internal fun markSavedSearchUsed(id: String) {
        SavedSearches.markUsedSavedSearchesEntry(context, id)
        refreshSavedSearches()
    }

    /** After the catalog cache is cleaned on the storage page:
     *  reload whatever is left locally (bundled fallback) so the
     *  screen never claims a cache that is gone. */
    internal fun reloadLocalCatalog() {
        scope.launchIoEntry {
            val local = CatalogRepository.loadLocalCatalogRepositoryEntry(context)
            withMainEntry { catalogState = local }
        }
    }

    /** Favorite tags by app id (v0.8.0, UI-local store). */
    var favoriteTags by mutableStateEntry<
        Map<String, List<String>>>(emptyMapEntry())
        private set

    internal fun tagsOf(app: CatalogApp): List<String> =
        favoriteTags[app.id] ?: emptyListEntry()

    internal fun setFavoriteTags(app: CatalogApp, tags: Collection<String>) {
        val cleaned = FavoriteTagsStore.cleanFavoriteTagsStoreEntry(tags)
        favoriteTags = if (cleaned.isEmptyEntry()) {
            favoriteTags - app.id
        } else {
            favoriteTags + (app.id to cleaned)
        }
        FavoriteTagsStore.save(context, favoriteTags)
        hapticsTickEntry()
    }

    // favorite-tag-rename (v10.338.0):
    // rewrite the old tag on every entry
    // carrying it in one pass. Renaming
    // onto an existing tag merges the two
    // batches; clean() dedupes per app and
    // keeps the 12-tag / 20-char caps, tag
    // order otherwise untouched. Returns
    // how many apps really changed; blank
    // or unchanged names change nothing.
    internal fun renameFavoriteTag(
        oldTag: String,
        newTag: String,
    ): Int {
        val cleanedNew =
            FavoriteTagsStore.cleanFavoriteTagsStoreEntry(
                listOfEntry(newTag)
            )
        if (cleanedNew.isEmptyEntry()) return 0
        val target = cleanedNew[0]
        if (target == oldTag) return 0
        var changed = 0
        val updated =
            linkedHashMapEntry<String, List<String>>()
        for ((id, tags) in favoriteTags) {
            var hasOld = false
            for (tag in tags) {
                if (tag == oldTag) {
                    hasOld = true
                    break
                }
            }
            if (!hasOld) {
                updated[id] = tags
                continue
            }
            val mapped =
                arrayListEntry<String>(tags.sizeEntry())
            for (tag in tags) {
                mapped.addEntry(
                    if (tag == oldTag) target else tag
                )
            }
            val cleaned =
                FavoriteTagsStore.cleanFavoriteTagsStoreEntry(
                    mapped
                )
            if (cleaned.isNotEmptyEntry()) {
                updated[id] = cleaned
            }
            changed++
        }
        if (changed == 0) return 0
        favoriteTags = updated
        FavoriteTagsStore.save(context, favoriteTags)
        hapticsTickEntry()
        return changed
    }

    // favorite-tag-delete (v10.379.0):
    // strip this one tag from every entry
    // carrying it in one pass; favorites,
    // groups and other tags stay untouched,
    // entries left with no tag drop out
    // (same口径 as setFavoriteTags).
    // Returns how many apps really lost
    // the tag.
    internal fun deleteFavoriteTag(
        tag: String,
    ): Int {
        var changed = 0
        val updated =
            linkedHashMapEntry<String, List<String>>()
        for ((id, tags) in favoriteTags) {
            var hasTag = false
            for (t in tags) {
                if (t == tag) {
                    hasTag = true
                    break
                }
            }
            if (!hasTag) {
                updated[id] = tags
                continue
            }
            val kept =
                arrayListEntry<String>(tags.sizeEntry())
            for (t in tags) {
                if (t != tag) {
                    kept.addEntry(t)
                }
            }
            if (kept.isNotEmptyEntry()) {
                updated[id] = kept
            }
            changed++
        }
        if (changed == 0) return 0
        favoriteTags = updated
        FavoriteTagsStore.save(context, favoriteTags)
        hapticsTickEntry()
        return changed
    }

    /** Merge imported tags (backup restore); never wipes existing. */
    internal fun mergeFavoriteTags(incoming: Map<String, List<String>>) {
        if (incoming.isEmptyEntry()) return
        val merged = LinkedHashMap<
            String, List<String>>(
            (favoriteTags.sizeEntry() * 2)
                .coerceAtMostEntry(512)
        )
        merged.putAll(favoriteTags)
        for ((id, tags) in incoming) {
            val union = FavoriteTagsStore.cleanFavoriteTagsStoreEntry(
                (merged[id] ?: emptyListEntry()) + tags
            )
            if (union.isEmptyEntry()) merged.removeEntry(id) else merged[id] = union
        }
        favoriteTags = merged
        FavoriteTagsStore.save(context, favoriteTags)
    }

    /** Personal rating notes (v1.4.0, data store): stars 1-5
     *  plus a free-text note per app, only on this phone. */
    var ratingNotes by mutableStateEntry<
        List<PersonalAppNote>>(
        emptyListEntry()
    )
        private set

    internal fun ratingNoteOf(
        app: CatalogApp,
    ): PersonalAppNote? =
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        runEntry {
            var found:
                PersonalAppNote? =
                null
            for (note in ratingNotes) {
                if (note.appId == app.id) {
                    found = note
                    break
                }
            }
            found
        }

    internal fun refreshRatingNotes() {
        ratingNotes =
            PersonalNotesStore.list(context)
    }

    /** Save stars+note together; both empty removes the entry.
     *  Returns a plain-language error, or null on success. */
    internal fun saveRatingNote(
        app: CatalogApp,
        stars: Int,
        note: String,
    ): String? = try {
        PersonalNotesStore.save(
            context, app.id, stars, note
        )
        refreshRatingNotes()
        hapticsDoubleClickEntry()
        null
    } catch (e: Exception) {
        e.messageEntry() ?: "评分没存上，再试一次。"
    }

    internal fun clearRatingNote(appId: String) {
        PersonalNotesStore
            .remove(context, appId)
        refreshRatingNotes()
        hapticsTickEntry()
    }

    // ratings-stale-cleanup (v10.377.0):
    // drop exactly these ids' ratings and
    // notes, same口径 as the per-row
    // delete; favorites, tags and groups
    // stay untouched.
    internal fun removeRatingNoteIds(
        ids: List<String>,
    ): Int {
        val wanted =
            linkedHashSetEntry<String>(ids.sizeEntry() * 2 + 2)
        for (id in ids) {
            wanted.addEntry(id)
        }
        var removed = 0
        for (note in ratingNotes) {
            if (note.appId in wanted) {
                PersonalNotesStore
                    .remove(context, note.appId)
                removed++
            }
        }
        if (removed > 0) {
            refreshRatingNotes()
            hapticsTickEntry()
        }
        return removed
    }

    // rating-clear-one (v10.321.0): clear only the
    // stars (note kept) or only the note (stars
    // kept), judged on the newest stored entry;
    // false when the entry is gone or that field
    // is already empty, never a fake success.
    // Storage format unchanged: save() already
    // keeps an entry with one field empty and
    // preserves createdAt.
    internal fun clearRatingOrNote(
        appId: String,
        clearRating: Boolean,
    ): Boolean {
        var current: PersonalAppNote? = null
        for (note in ratingNotes) {
            if (note.appId == appId) {
                current = note
                break
            }
        }
        val entry = current ?: return false
        if (clearRating && !entry.hasRating) {
            return false
        }
        if (!clearRating && !entry.hasNote) {
            return false
        }
        return try {
            PersonalNotesStore.save(
                context,
                appId,
                if (clearRating) 0 else entry.rating,
                if (clearRating) entry.note else "",
            )
            refreshRatingNotes()
            hapticsTickEntry()
            true
        } catch (e: Exception) {
            false
        }
    }

    // ratings-note-edit-row
    // (v10.459.0): replace only the
    // note of one stored entry, judged
    // on the newest stored entry so a
    // star tapped just before is never
    // overwritten by a stale rating.
    // Works by id, so rows no longer
    // in the catalog can be edited
    // too. Result: 1 saved, 2 the
    // record is gone (note cleared on
    // a note-only row), 0 the entry
    // was already gone, -1 failed.
    internal fun saveNoteOnly(
        appId: String,
        note: String,
    ): Int {
        var current: PersonalAppNote? = null
        for (entry in ratingNotes) {
            if (entry.appId == appId) {
                current = entry
                break
            }
        }
        val stored = current ?: return 0
        return try {
            PersonalNotesStore.save(
                context,
                appId,
                stored.rating,
                note,
            )
            refreshRatingNotes()
            hapticsDoubleClickEntry()
            var stillThere = false
            for (entry in ratingNotes) {
                if (entry.appId == appId) {
                    stillThere = true
                    break
                }
            }
            if (stillThere) 1 else 2
        } catch (e: Exception) {
            -1
        }
    }

    /** Download plan (v1.4.0, UI-local store): big packages
     *  only on Wi-Fi, optionally only in a daily window.
     *  Enforced at the top of download(); the data layer's
     *  wifiOnly switch is separate and also re-checked by
     *  Downloader before every retry. */
    var downloadPlan by mutableStateEntry(DownloadPlanStore.loadDownloadPlanStoreEntry(context))
        private set

    internal fun updateDownloadPlan(plan: DownloadPlan) {
        // Clamp (v10.0.0): in-memory plan matches what
        // save/load keep, so display and enforcement
        // never disagree on an extreme value.
        val clamped = plan.copy(
            thresholdMb =
                plan.thresholdMb.coerceInEntry(0, 10_000),
            startHour = plan.startHour.coerceInEntry(0, 23),
            endHour = plan.endHour.coerceInEntry(0, 23)
        )
        downloadPlan = clamped
        DownloadPlanStore.saveDownloadPlanStoreEntry(context, clamped)
        hapticsTickEntry()
    }

    /** Update policy (v1.7.0, data layer): automatic-update
     *  combination in StoreSettings, judged by AutoUpdatePolicy.
     *  Manual update taps are never gated by it; only the
     *  auto pass after a catalog refresh consults it. */
    internal inline fun setAutoUpdateEnabled(value: Boolean) {
        updateSettings(settings.copy(autoUpdateEnabled = value))
    }

    internal inline fun setAutoUpdateWifiOnly(value: Boolean) {
        updateSettings(settings.copy(autoUpdateWifiOnly = value))
    }

    internal inline fun setAutoUpdateChargingOnly(value: Boolean) {
        updateSettings(settings.copy(autoUpdateChargingOnly = value))
    }

    internal fun setAutoUpdateWindow(startHour: Int, endHour: Int) {
        updateSettings(
            settings.copy(
                autoUpdateWindowStartHour = startHour.coerceInEntry(0, 23),
                autoUpdateWindowEndHour = endHour.coerceInEntry(0, 23),
            )
        )
    }

    /** Installed apps with a catalog update waiting, ignored
     *  and external entries excluded (those never download
     *  in-store). Same rule as the updates tab badge. */
    // Perf (v10.15.0): every call asked the system
    // for the installed version of all ~3000 catalog
    // packages (update-policy entry, manual update
    // all, the auto-update pass after a refresh).
    // One cache keyed by catalog / installed tick /
    // ignored-set identity -- the same key the
    // updates list and badge already use -- serves
    // them all; install returns and ignored changes
    // rebuild once. A single volatile holder swapped
    // whole keeps the IO auto-update pass and UI
    // readers from tearing the key fields. Same
    // list, catalog order.
    private class PendingCache(
        val apps: List<CatalogApp>,
        val tick: Int,
        val ignored: Set<String>,
        val list: List<CatalogApp>
    )

    @Volatile
    private var pendingCache: PendingCache? = null

    internal fun pendingUpdateApps(): List<CatalogApp> {
        val current = apps
        val tick = installedTick
        val ignored = ignoredUpdates
        val cached = pendingCache
        if (cached != null &&
            cached.apps === current &&
            cached.tick == tick &&
            cached.ignored === ignored
        ) {
            return cached.list
        }
        // Slim (v6.18.0): version-only lookup; the heavy
        // installed() info (permissions/cert/size) is only
        // for detail surfaces, and filling its cache for the
        // whole catalog here was pure waste.
        // Perf (v6.62.0): filter copied the pending list;
        // collect directly, same short-circuit order.
        // Perf (v10.34.0): pending updates are a
        // handful; presized, same list.
        val out = arrayListEntry<CatalogApp>(16)
        for (app in current) {
            if (!app.isExternal &&
                app.id !in ignored &&
                InstalledApps.versionInfoInstalledAppsEntry(
                    context, app.packageName,
                )?.letEntry { hasUpdateEntry(app, it) } == true
            ) {
                out.addEntry(app)
            }
        }
        pendingCache = PendingCache(
            current, tick, ignored, out
        )
        return out
    }

    // policy-manual-update-honest
    // (v10.487.0): queuePendingUpdates
    // and its stale lastPolicyNote are
    // gone; the policy page confirms
    // first and queues only the
    // not-yet-active batch itself, so
    // no helper can claim already
    // active or blocked updates were
    // newly queued.

    /**
     * Auto-update pass after a successful catalog refresh
     * (main thread): queues pending updates only when
     * AutoUpdatePolicy says every condition holds right now
     * (enabled + window + charging/Wi-Fi as set + online).
     */
    private fun maybeAutoDownloadUpdates() {
        if (offlineMode) return
        // Slim (v6.18.0): with auto-update off (the default),
        // evaluateNow still sampled the sticky battery intent
        // and the network on every refresh just to say no.
        // The settings preview still evaluates on demand.
        if (!settings.autoUpdateEnabled) return
        val decision = AutoUpdatePolicy
            .evaluateNow(context, settings)
        if (!decision.allowed) return
        // Slim (v6.18.0): the pending scan asks the system
        // about every catalog package; that ran on the main
        // thread right after a refresh published. Scan on
        // IO, queue back on Main; same apps, same order.
        scope.launchIoEntry {
            val pending = pendingUpdateApps()
            withMainEntry {
                pending.forEachEntry { app ->
                    val current = downloads[app.id]
                    if (current !is DownloadState.Downloading &&
                        current !is DownloadState.Verifying &&
                        current != SharedDownloadQueued &&
                        current !is DownloadState.ReadyToInstall
                    ) {
                        download(app)
                    }
                }
            }
        }
    }

    /** Download retry policy (v1.4.0, data settings enforced
     *  by Downloader; applies to the next retry decision). */
    internal fun updateDownloadRetry(count: Int, backoffSeconds: Int) {
        updateSettings(
            settings.copy(
                downloadRetryCount = count.coerceInEntry(0, 5),
                downloadRetryBackoffSeconds =
                    backoffSeconds.coerceInEntry(1, 30),
            )
        )
    }

    /** Home section layout (v1.4.0, data store): complete
     *  ordered layout, hidden sections included. */
    var homeLayout by mutableStateEntry(
        HomeSectionsStore.loadHomeSectionsStoreEntry(context)
    )
        private set

    // Slim (v6.24.0): every read rebuilt this list with
    // filter+map; derivedStateOf recomputes only when the
    // layout itself changes. Same sections, same order.
    val visibleHomeSections:
        List<HomeSection>
        by derivedStateOf {
            // Perf (v6.62.0): filter + map was two
            // passes; collect visible sections in one.
            val out = ArrayList<
                HomeSection,
            >()
            for (entry in homeLayout) {
                if (entry.visible) out.addEntry(entry.section)
            }
            out
        }

    internal fun refreshHomeLayout() {
        homeLayout =
            HomeSectionsStore.loadHomeSectionsStoreEntry(context)
    }

    internal fun moveHomeSection(
        section: HomeSection,
        delta: Int,
    ) {
        homeLayout = HomeSectionsStore
            .move(context, section, delta)
        hapticsTickEntry()
    }

    /**
     * home-section-edge (v10.385.0): pin one
     * home section to the very top or bottom
     * in one persist (move clamps at the
     * ends); the rest keep their relative
     * order and visibility.
     */
    internal fun moveHomeSectionToEdge(
        section: HomeSection,
        toTop: Boolean,
    ) {
        homeLayout = HomeSectionsStore.move(
            context, section,
            if (toTop) -1000 else 1000,
        )
        hapticsDoubleClickEntry()
    }

    internal fun toggleHomeSection(
        section: HomeSection,
    ) {
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        var visible = true
        for (entry in homeLayout) {
            if (entry.section == section) {
                visible = entry.visible
                break
            }
        }
        homeLayout = HomeSectionsStore
            .setVisible(context, section, !visible)
        hapticsTickEntry()
    }

    internal fun resetHomeLayout() {
        HomeSectionsStore.reset(context)
        refreshHomeLayout()
        hapticsDoubleClickEntry()
    }

    // home-show-all (v10.296.0): show every hidden
    // home section again without touching the order
    // the user arranged; reset stays the full reset.
    internal fun showAllHomeSections() {
        val current = homeLayout
        for (entry in current) {
            if (!entry.visible) {
                homeLayout = HomeSectionsStore
                    .setVisible(context, entry.section, true)
            }
        }
        hapticsDoubleClickEntry()
    }

    // home-hide-all (v10.426.0): hide every
    // visible home section again without
    // touching the order the user arranged;
    // the mirror of showAllHomeSections on
    // the same setVisible road, so
    // show-all brings them all back.
    internal fun hideAllHomeSections() {
        val current = homeLayout
        for (entry in current) {
            if (entry.visible) {
                homeLayout = HomeSectionsStore
                    .setVisible(context, entry.section, false)
            }
        }
        hapticsDoubleClickEntry()
    }

    /** Catalog change history (v1.4.0, data store): local
     *  observation history recorded by CatalogRepository on
     *  every successful fetch, newest first. */
    var changeHistory by mutableStateEntry<
        List<CatalogChangeEntry>>(
        emptyListEntry()
    )
        private set

    /** Catalog-size trend points from the data store. */
    var catalogCountSnapshots by mutableStateEntry<
        List<CatalogCountSnapshot>>(
        emptyListEntry()
    )
        private set

    /** Most recent batch of newly added ids (data store). */
    var dataNewlyAddedIds by mutableStateEntry<List<String>>(emptyListEntry())
        private set

    internal fun refreshChangeHistory() {
        val store = com.tuxunopen.android.data.CatalogSnapshotStore
        changeHistory = store.history(context)
        catalogCountSnapshots = store.countSnapshots(context)
        dataNewlyAddedIds = store.lastNewlyAddedIds(context)
    }

    internal fun clearChangeHistory() {
        com.tuxunopen.android.data.CatalogSnapshotStore
            .clearHistory(context)
        refreshChangeHistory()
        hapticsTickEntry()
    }

    /** Notification inbox (v1.5.0, data store): updates,
     *  download results and catalog changes in one list.
     *  Writers below gate on the settings switches; the
     *  store itself records whatever it is handed. */
    var inbox by mutableStateEntry<List<InboxEntry>>(emptyListEntry())
        private set

    // Slim (v6.23.0): the badge and My-page rows read this
    // several times per composition and each read recounted
    // the whole inbox; derivedStateOf recounts only when
    // the inbox list itself changes. Same number.
    val inboxUnread: Int by derivedStateOf {
        // Perf (v6.65.0): count{} lambda pass; count
        // directly. Same number.
        var count = 0
        for (entry in inbox) {
            if (!entry.read) count++
        }
        count
    }

    internal fun refreshInbox() {
        inbox = NotificationInboxStore.listNotificationInboxStoreEntry(context)
    }

    internal fun markInboxRead(entry: InboxEntry) {
        if (entry.read) return
        NotificationInboxStore.markReadNotificationInboxStoreEntry(context, entry.id)
        refreshInbox()
    }

    // inbox-row-toggle-read (v10.319.0): flip
    // one entry read/unread in place; false
    // when it is already gone, so the row can
    // say so instead of pretending success.
    internal fun toggleInboxRead(entry: InboxEntry): Boolean {
        val ok = NotificationInboxStore
            .setReadNotificationInboxStoreEntry(
                context, entry.id, !entry.read
            )
        if (ok) refreshInbox()
        hapticsTickEntry()
        return ok
    }

    internal fun markAllInboxRead(kind: InboxKind? = null): Int {
        val flipped =
            NotificationInboxStore.markAllReadNotificationInboxStoreEntry(context, kind)
        if (flipped > 0) refreshInbox()
        hapticsTickEntry()
        return flipped
    }

    internal fun deleteInbox(entry: InboxEntry) {
        NotificationInboxStore.deleteNotificationInboxStoreEntry(context, entry.id)
        refreshInbox()
        hapticsTickEntry()
    }

    internal fun clearInbox(kind: InboxKind? = null): Int {
        val removed = NotificationInboxStore.clearNotificationInboxStoreEntry(context, kind)
        if (removed > 0) refreshInbox()
        hapticsTickEntry()
        return removed
    }

    internal fun clearReadInbox(): Int {
        val removed = NotificationInboxStore.clearReadNotificationInboxStoreEntry(context)
        if (removed > 0) refreshInbox()
        hapticsTickEntry()
        return removed
    }

    /** Batch management (v1.5.0, data stores): the ticked
     *  selection and the one running/last operation, both
     *  persisted so leaving the page loses nothing. */
    var batchSelection by mutableStateEntry<Set<String>>(emptySetEntry())
        private set

    var batchOperation by mutableStateEntry<BatchOperationState?>(
        null
    )
        private set

    internal fun refreshBatch() {
        batchSelection = BatchSelectionStore.loadBatchSelectionStoreEntry(context)
        batchOperation = BatchOperationStore.loadBatchOperationStoreEntry(context)
    }

    internal fun toggleBatchSelection(app: CatalogApp) {
        batchSelection =
            BatchSelectionStore.toggleBatchSelectionStoreEntry(context, app.id)
        hapticsTickEntry()
    }

    internal fun selectBatchAll(ids: Collection<String>) {
        batchSelection =
            BatchSelectionStore.selectAllBatchSelectionStoreEntry(context, ids)
        hapticsTickEntry()
    }

    internal fun invertBatchSelection(ids: Collection<String>) {
        batchSelection = BatchSelectionStore.invertBatchSelectionStoreEntry(context, ids)
        hapticsTickEntry()
    }

    internal fun clearBatchSelection() {
        BatchSelectionStore.clearBatchSelectionStoreEntry(context)
        batchSelection = emptySetEntry()
        hapticsTickEntry()
    }

    internal fun startBatch(
        operation: BatchOperation,
        appIds: List<String>,
    ): BatchOperationState {
        val started = BatchOperationStore.startBatchOperationStoreEntry(
            context, operation, appIds
        )
        batchOperation = started
        return started
    }

    internal fun markBatchStatus(appId: String, status: BatchItemStatus) {
        batchOperation = BatchOperationStore.setStatusBatchOperationStoreEntry(
            context, appId, status,
        ) ?: batchOperation
    }

    internal fun retryBatchUnfinished() {
        batchOperation =
            BatchOperationStore.retryUnfinishedBatchOperationStoreEntry(context)
        hapticsTickEntry()
    }

    internal fun clearBatchOperation() {
        BatchOperationStore.clearBatchOperationStoreEntry(context)
        batchOperation = null
        hapticsTickEntry()
    }

    /** Image preload (v1.5.0): policy/count/screenshots live
     *  in data settings, IconPreloader enforces them. The
     *  automatic pass runs after a catalog lands; the manual
     *  button forces one pass (offline mode still blocks). */
    var preloadRunning by mutableStateEntry(false)
        private set

    var preloadNote by mutableStateEntry<String?>(null)
        private set

    internal fun updatePreloadNote(note: String?) {
        preloadNote = note
    }

    internal fun updateImagePreloadPolicy(policy: ImagePreloadPolicy) {
        updateSettings(
            settings.copy(imagePreloadPolicy = policy.id)
        )
        if (policy != SharedImagePreloadPolicyOff) autoPreload()
    }

    internal fun updateImagePreloadCount(count: Int) {
        updateSettings(
            settings.copy(
                imagePreloadCount = count.coerceInEntry(0, 1000),
            )
        )
    }

    internal inline fun updatePreloadScreenshots(value: Boolean) {
        updateSettings(settings.copy(preloadScreenshots = value))
    }

    /** Automatic pass, policy-gated inside IconPreloader. */
    private fun autoPreload() {
        val current = apps
        if (current.isEmptyEntry() || preloadRunning) return
        scope.launchIoEntry {
            IconPreloader.preloadCatalogImagesIconPreloaderEntry(context, current)
        }
    }

    /** Explicit "立即预加载" tap: one forced pass over the
     *  not-yet-cached icons (and screenshots when switched
     *  on), reporting honestly how many were fetched. */
    internal fun runPreloadNow() {
        if (preloadRunning) return
        if (offlineMode) {
            preloadNote = "离线模式开着，没有预加载。" +
                "关掉离线模式再点。"
            hapticsTickEntry()
            return
        }
        val current = apps
        if (current.isEmptyEntry()) {
            preloadNote = "目录还没加载好，等目录出来再预加载。"
            return
        }
        preloadRunning = true
        preloadNote = "正在预加载图片…"
        scope.launchIoEntry {
            val urls = IconPreloader.preloadUrlsIconPreloaderEntry(
                context, current,
                includeScreenshots = settings.preloadScreenshots,
                limit = settings.imagePreloadCount
                    .takeIfEntry { it > 0 } ?: 300
            )
            val fetched = if (urls.isEmptyEntry()) {
                0
            } else {
                IconPreloader.preloadIconPreloaderEntry(
                    context, urls,
                    maxCount = urls.sizeEntry(), force = true
                )
            }
            withMainEntry {
                preloadRunning = false
                preloadNote = when {
                    urls.isEmptyEntry() ->
                        "该预加载的图片都已经在缓存里了，" +
                            "不用再拉。"
                    fetched > 0 ->
                        "预加载完成：新拉了 $fetched 张图片，" +
                            "之后滑列表会直接显示。"
                    else ->
                        "这次没拉到图片，可能是网络不通。" +
                            "滑到时还会自动加载，不影响使用。"
                }
            }
        }
    }

    /** Newly-added catalog log + size trend, from local snapshots. */
    var newlyAddedLog by mutableStateEntry<List<NewlyAddedEntry>>(emptyListEntry())
        private set
    var snapshotPoints by mutableStateEntry<List<SnapshotPoint>>(emptyListEntry())
        private set

    /** Record a catalog sighting (IO thread): updates the
     *  newly-added log, the trend points and the change
     *  history (embedded changelog, deduped). */
    // Slim (v6.18.0): startup bookkeeping and post-refresh
    // bookkeeping both record on IO and could interleave
    // snapshot/history writes; serialize the whole record.
    private val recordCatalogLock = Any()

    private fun recordCatalog(
        catalog: Catalog,
        recordDataSnapshot: Boolean = false,
    ) = synchronizedEntry(recordCatalogLock) {
        // Perf (v6.17.0): the data snapshot write used to run
        // inside fetchRemote, before the fresh catalog could
        // publish. It now runs here, in the post-publish
        // background bookkeeping; history/trend still update.
        if (recordDataSnapshot) {
            try {
                com.tuxunopen.android.data.CatalogSnapshotStore
                    .record(context, catalog)
            } catch (e: Exception) {
                AppLog.logAppLogEntry(
                    context, "目录变更记录失败：${e.messageEntry()}"
                )
            }
        }
        val (log, points) =
            CatalogSnapshotStore.record(context, catalog.apps)
        newlyAddedLog = log
        snapshotPoints = points
        refreshChangeHistory()
    }

    internal fun clearRecentlyViewed() {
        RecentlyViewedStore.clear(context)
        recentlyViewed = emptyListEntry()
    }

    // newly-remove-one (v10.456.0):
    // drop one newly-added log row;
    // returns how many rows remain.
    // The known-id baseline is not
    // touched, so the app does not
    // count as newly added again.
    internal fun removeNewlyAddedEntry(
        entry: NewlyAddedEntry,
    ): Int {
        newlyAddedLog =
            CatalogSnapshotStore.removeLogEntry(
                context, entry.timeMillis,
                entry.appId,
            )
        hapticsTickEntry()
        return newlyAddedLog.sizeEntry()
    }

    // recent-remove-one (v10.274.0)
    internal fun removeRecentlyViewed(app: CatalogApp) {
        recentlyViewed =
            RecentlyViewedStore.remove(context, app.id)
        hapticsTickEntry()
    }

    internal fun setIgnored(ids: Set<String>) {
        ignoredUpdates = ids
        IgnoredUpdatesStore.save(context, ids)
    }

    // Live download jobs + a per-app generation token. Cancelling a
    // QUEUED download must stop it from ever starting: the job is
    // cancelled while it waits for a gate slot, the token is bumped
    // so any late state callback is dropped, and the gate waiter
    // removes itself (or hands its granted slot on) on cancellation.
    // Last download token auto-installed per app (repeat-callback guard).
    private val autoInstalledTokens = mutableMapOfEntry<String, Long>()
    private val inboxNotedTokens = mutableMapOfEntry<String, Long>()
    private val downloadJobs = mutableMapOfEntry<String, Job>()
    private val downloadTokens = mutableMapOfEntry<String, Long>()
    private var nextDownloadToken = 0L

    /**
     * True pause-all (v1.1.0): the data layer gate
     * (Downloader.pauseAll/resumeAll) blocks in-flight transfers
     * in place and holds new attempts before they connect, so
     * partial files and progress survive. No cancel, no restart
     * from scratch. Mirrored into Compose state from the
     * Downloader StateFlow so every surface agrees.
     */
    var pausedAll by mutableStateEntry(Downloader.isPausedAll)
        private set

    // queue-pause-one (v10.461.0):
    // downloads paused on their own,
    // mirrored from the Downloader flow
    // so the queue rows agree with the
    // gate.
    var pausedDownloadIds by
        mutableStateEntry<Set<String>>(
            Downloader.pausedIds.value
        )
        private set

    init {
        // One-time sync: the update-reminder switch lived in a
        // UI pref before v1.2.0; the data layer now reads
        // settings.notifyUpdates, so write the user's existing
        // choice through instead of falling back to its default.
        if (settings.notifyUpdates != updateNotify) {
            settings = settings.copy(notifyUpdates = updateNotify)
            SettingsStore.saveSettingsStoreEntry(context, settings)
        }
        scope.launchEntry {
            Downloader.pausedAll.collect { pausedAll = it }
        }
        scope.launchEntry {
            Downloader.pausedIds.collect {
                pausedDownloadIds = it
            }
        }
        // Slim (v6.20.0): these 15 stores used to be read
        // synchronously on the main thread while StoreState
        // was constructed, before the first frame. None of
        // them gates the home screen (settings/favorites/
        // recently-viewed/home layout stay synchronous), so
        // they start empty and backfill from IO right away;
        // a value the user already changed in that first
        // moment is never overwritten.
        scope.launchIoEntry {
          try {
            val loadedCompare = V12Prefs.compareIdsV12PrefsEntry(context)
            val loadedHidden =
                V12Prefs.hiddenRecommendIds(context)
            val loadedDismissedHits =
                V12Prefs.dismissedHitIds(context)
            val loadedPinned =
                V12Prefs.pinnedFavoriteIds(context)
            val loadedCompareHistory =
                V12Prefs.compareHistory(context)
            val loadedSubs = UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context)
            val loadedCatalogSubs =
                CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context)
            val loadedGroups = FavoriteGroups.listFavoriteGroupsEntry(context)
            val loadedSaved = SavedSearches.listSavedSearchesEntry(context)
            val loadedTags = FavoriteTagsStore.loadFavoriteTagsStoreEntry(context)
            val loadedNotes = com.tuxunopen.android.data
                .PersonalNotesStore.list(context)
            val snap = com.tuxunopen.android.data
                .CatalogSnapshotStore
            val loadedHistory = snap.history(context)
            val loadedCounts = snap.countSnapshots(context)
            val loadedNewIds = snap.lastNewlyAddedIds(context)
            val loadedInbox = NotificationInboxStore.listNotificationInboxStoreEntry(context)
            val loadedBatchSel = BatchSelectionStore.loadBatchSelectionStoreEntry(context)
            val loadedBatchOp = BatchOperationStore.loadBatchOperationStoreEntry(context)
            val loadedLog = CatalogSnapshotStore.log(context)
            val loadedPoints = CatalogSnapshotStore.points(context)
            val loadedIgnored = com.tuxunopen.android.data
                .IgnoredUpdatesStore.list(context)
            withMainEntry {
                if (compareIds.isEmptyEntry()) compareIds = loadedCompare
                // recommend-hide (v10.372.0):
                // union, so a hide tapped
                // before backfill survives.
                if (loadedHidden.isNotEmptyEntry()) {
                    hiddenRecommendIds =
                        loadedHidden + hiddenRecommendIds
                }
                // subscription-hit-remove
                // (v10.463.0): union, so a
                // dismiss tapped before
                // backfill survives.
                if (loadedDismissedHits.isNotEmptyEntry()) {
                    dismissedHitIds =
                        loadedDismissedHits + dismissedHitIds
                }
                // favorites-pin-row
                // (v10.464.0): loaded order
                // first, a pin tapped before
                // backfill stays after it.
                if (loadedPinned.isNotEmptyEntry()) {
                    val merged = arrayListEntry<String>(
                        loadedPinned.sizeEntry() +
                            pinnedFavoriteIds.sizeEntry()
                    )
                    for (id in loadedPinned) {
                        merged.addEntry(id)
                    }
                    for (id in pinnedFavoriteIds) {
                        if (id !in merged) {
                            merged.addEntry(id)
                        }
                    }
                    pinnedFavoriteIds = merged
                }
                // compare-history
                // (v10.465.0): loaded order
                // first, a pair saved
                // before backfill stays
                // after it, capped at 100
                // since v10.515.0.
                if (loadedCompareHistory
                        .isNotEmptyEntry()
                ) {
                    val mergedHistory =
                        arrayListEntry<List<String>>(
                            100
                        )
                    for (entry in
                        loadedCompareHistory) {
                        mergedHistory.addEntry(entry)
                    }
                    for (entry in compareHistory) {
                        var seen = false
                        for (kept in mergedHistory) {
                            if (kept.sizeEntry() >= 2 &&
                                entry.sizeEntry() >= 2 &&
                                kept[0] == entry[0] &&
                                kept[1] == entry[1]
                            ) {
                                seen = true
                                break
                            }
                        }
                        if (!seen) {
                            mergedHistory.addEntry(
                                entry
                            )
                        }
                    }
                    while (mergedHistory
                            .sizeEntry() > 100
                    ) {
                        mergedHistory.removeAtEntry(
                            mergedHistory.sizeEntry() - 1
                        )
                    }
                    compareHistory = mergedHistory
                }
                if (subscriptions.isEmptyEntry()) {
                    subscriptions = loadedSubs
                }
                if (catalogSubscriptions.isEmptyEntry()) {
                    catalogSubscriptions = loadedCatalogSubs
                }
                if (favoriteGroups.isEmptyEntry()) {
                    favoriteGroups = loadedGroups
                }
                if (savedSearches.isEmptyEntry()) {
                    savedSearches = loadedSaved
                }
                if (favoriteTags.isEmptyEntry()) favoriteTags = loadedTags
                if (ratingNotes.isEmptyEntry()) ratingNotes = loadedNotes
                if (changeHistory.isEmptyEntry()) {
                    changeHistory = loadedHistory
                }
                if (catalogCountSnapshots.isEmptyEntry()) {
                    catalogCountSnapshots = loadedCounts
                }
                if (dataNewlyAddedIds.isEmptyEntry()) {
                    dataNewlyAddedIds = loadedNewIds
                }
                if (inbox.isEmptyEntry()) inbox = loadedInbox
                if (batchSelection.isEmptyEntry()) {
                    batchSelection = loadedBatchSel
                }
                if (batchOperation == null) {
                    batchOperation = loadedBatchOp
                }
                if (newlyAddedLog.isEmptyEntry()) {
                    newlyAddedLog = loadedLog
                }
                if (snapshotPoints.isEmptyEntry()) {
                    snapshotPoints = loadedPoints
                }
                if (ignoredUpdates.isEmptyEntry()) {
                    ignoredUpdates = loadedIgnored
                }
            }
          } catch (e: Throwable) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            try {
                AppLog.log(context, "启动回填失败：${e.messageEntry()}")
            } catch (_: Throwable) {
            }
          }
        }
    }

    private inline fun pausableCount(): Int {
        // Perf (v6.49.0): this scanned all 342 catalog
        // apps to look each one up in the downloads
        // table, which only holds apps actually
        // downloaded (keys are catalog ids, same basis
        // as the home badge count). Count the table.
        var count = 0
        for (d in downloads.valuesEntry()) {
            if (d is DownloadState.Downloading ||
                d == SharedDownloadQueued
            ) {
                count++
            }
        }
        return count
    }

    /** Pause every downloading/queued app in place.
     *  Verifying is left alone (it finishes its check).
     *  Returns how many were paused. */
    internal fun pauseAllDownloads(): Int {
        val count = pausableCount()
        if (count == 0) return 0
        Downloader.pauseAllDownloaderEntry()
        pausedAll = true
        hapticsTickEntry()
        return count
    }

    /** Release the gate; paused transfers continue where they
     *  stopped. Returns how many were waiting. */
    internal fun resumePausedDownloads(): Int {
        val count = pausableCount()
        Downloader.resumeAllDownloaderEntry()
        pausedAll = false
        hapticsTickEntry()
        return count
    }

    // queue-pause-one (v10.461.0):
    // pause just this download in
    // place; the others keep going and
    // the partial file stays. Only a
    // download actually in flight can
    // be paused this way; queued rows
    // have not started. Returns whether
    // it really paused.
    internal fun pauseOneDownload(app: CatalogApp): Boolean {
        if (downloads[app.id] !is DownloadState.Downloading) {
            return false
        }
        Downloader.pauseOne(app.id)
        pausedDownloadIds = Downloader.pausedIds.value
        hapticsTickEntry()
        return true
    }

    // queue-pause-one (v10.461.0):
    // release just this download. The
    // global gate, if shut, still holds
    // it; the feedback says so.
    internal fun resumeOneDownload(app: CatalogApp): Boolean {
        if (app.id !in Downloader.pausedIds.value) {
            return false
        }
        Downloader.resumeOne(app.id)
        pausedDownloadIds = Downloader.pausedIds.value
        hapticsTickEntry()
        return true
    }

    internal fun cancelDownload(app: CatalogApp) {
        // Cancelling the last active download while paused must
        // not leave the gate shut for the next download.
        if (pausedAll) {
            // Perf (v6.49.0): scan the downloads table
            // (see pausableCount), not the whole catalog.
            // Perf (v6.66.0): any{} lambda pass;
            // scan directly to the hit.
            var othersActive = false
            for ((id, d) in downloads) {
                if (id != app.id &&
                    (d is DownloadState.Downloading ||
                        d == SharedDownloadQueued)
                ) {
                    othersActive = true
                    break
                }
            }
            if (!othersActive) {
                Downloader.resumeAllDownloaderEntry()
                pausedAll = false
            }
        }
        Downloader.cancelDownloaderEntry(app.id)
        downloadTokens[app.id] = ++nextDownloadToken
        downloadJobs.removeEntry(app.id)?.cancelEntry()
        downloads[app.id] = SharedDownloadIdle
        hapticsTickEntry()
    }

    internal fun toggleIgnored(app: CatalogApp) {
        ignoredUpdates =
            IgnoredUpdatesStore.toggle(context, app.id)
    }

    internal fun toggleFavorite(app: CatalogApp) {
        favorites = if (app.id in favorites) favorites - app.id
        else favorites + app.id
        FavoritesStore.saveFavoritesStoreEntry(context, favorites)
        hapticsTickEntry()
    }

    /** Data-management reset: favorites, tags and groups together. */
    internal fun clearFavorites() {
        favorites = emptySetEntry()
        FavoritesStore.saveFavoritesStoreEntry(context, favorites)
        favoriteTags = emptyMapEntry()
        FavoriteTagsStore.save(context, favoriteTags)
        FavoriteGroups.clearFavoriteGroupsEntry(context)
        favoriteGroups = emptyListEntry()
        // favorites-pin-row (v10.464.0):
        // pins clear with tags and groups.
        pinnedFavoriteIds = emptyListEntry()
        V12Prefs.savePinnedFavoriteIds(
            context, pinnedFavoriteIds
        )
        hapticsTickEntry()
    }

    /** Queue page: drop a finished (failed / ready) entry back to
     *  idle. A ready package file stays in the offline cache. */
    internal fun dismissDownload(app: CatalogApp) {
        val current = downloads[app.id]
        if (current is DownloadState.Failed ||
            current is DownloadState.ReadyToInstall
        ) {
            downloads[app.id] = SharedDownloadIdle
            hapticsTickEntry()
        }
    }

    /**
     * Merge imported favorite ids into the current set (never replaces,
     * so importing can't wipe existing favorites). Returns how many
     * were newly added; ids already favorited don't count.
     */
    internal fun importFavorites(ids: Set<String>): Int {
        val added = ids - favorites
        if (added.isNotEmptyEntry()) {
            favorites = favorites + added
            FavoritesStore.saveFavoritesStoreEntry(context, favorites)
            hapticsDoubleClickEntry()
        }
        refreshFavoriteGroups()
        return added.sizeEntry()
    }

    // favorites-stale-cleanup (v10.376.0):
    // drop exactly these ids from the
    // favorites set, same口径 as the
    // per-row unfavorite; tags and group
    // records stay for a later re-favorite.
    internal fun removeFavoriteIds(
        ids: List<String>,
    ): Int {
        val removed =
            linkedHashSetEntry<String>(ids.sizeEntry() * 2 + 2)
        for (id in ids) {
            if (id in favorites) {
                removed.addEntry(id)
            }
        }
        if (removed.isNotEmptyEntry()) {
            favorites = favorites - removed
            FavoritesStore
                .saveFavoritesStoreEntry(context, favorites)
            hapticsTickEntry()
        }
        return removed.sizeEntry()
    }

    /** Re-read favorites + groups after a data-layer import
     *  (replace mode writes the stores directly). */
    internal fun refreshFavorites() {
        favorites = FavoritesStore.loadFavoritesStoreEntry(context)
        refreshFavoriteGroups()
        rebuildWidget()
    }

    // Perf (v6.87.0): presized; cleared per tick
    // as before, lookup results unchanged.
    private val installedCache =
        linkedHashMapEntry<String, InstalledInfo?>(4096)
    private var installedCacheTick = -1

    val apps: List<CatalogApp> get() = catalogState?.catalog?.apps ?: emptyListEntry()

    // Perf (v10.10.0): nine screens each built their
    // own remembered id index over the whole catalog
    // (ratings, catalog changes, batch, inbox,
    // favorites share, traffic/widget, my updates,
    // download records), so hopping between pages
    // rebuilt a ~3000-entry map every time. One
    // central cache keyed by the catalog list's
    // identity serves them all; a catalog refresh
    // swaps the list and the index rebuilds once.
    // Later duplicate ids still win, exactly like
    // the per-screen builds. UI-thread callers only
    // (composition), same as the remembers it
    // replaces.
    private var appsByIdSource: List<CatalogApp>? = null
    private var appsByIdCache: Map<String, CatalogApp>? =
        null

    internal fun appsById(): Map<String, CatalogApp> {
        val current = apps
        val cached = appsByIdCache
        if (cached != null && appsByIdSource === current) {
            return cached
        }
        val byId = linkedHashMapEntry<String, CatalogApp>(
            current.sizeEntry() * 2
        )
        for (app in current) byId[app.id] = app
        appsByIdSource = current
        appsByIdCache = byId
        return byId
    }

    // Perf (v10.15.0): catalog position per id, the
    // companion of appsById. Surfaces that collect a
    // few apps out of a small table (the download
    // queue) used to scan the whole catalog just to
    // keep catalog order; they can now sort the few
    // hits by this index. Catalog ids are deduped at
    // parse, so one position per id. UI-thread
    // callers only (composition).
    private var appsIndexSource: List<CatalogApp>? =
        null
    private var appsIndexCache: Map<String, Int>? =
        null

    internal fun appsIndex(): Map<String, Int> {
        val current = apps
        val cached = appsIndexCache
        if (cached != null &&
            appsIndexSource === current
        ) {
            return cached
        }
        val index = hashMapEntry<String, Int>(
            current.sizeEntry() * 2
        )
        for (i in current.indicesEntry()) {
            index[current[i].id] = i
        }
        appsIndexSource = current
        appsIndexCache = index
        return index
    }

    // Perf (v10.12.0): the same re-entry rebuild the
    // id index had, one level up. The traffic page
    // rebuilt a name index, the licenses page
    // recounted licenses, the search page rescanned
    // for its popular top five, the category page
    // rebuilt (and for 全部 re-sorted) every
    // category list on each chip switch back, and
    // the batch/updates pages re-swept installed()
    // over the whole catalog on every entry.
    // Central caches keyed by the catalog list's
    // identity (plus installed tick / ignored set
    // where they matter) serve every reader; a
    // catalog refresh swaps the list and each
    // rebuilds once. Same lists, order and numbers.
    // UI-thread callers only (composition).
    private var appsByNameSource: List<CatalogApp>? = null
    private var appsByNameCache: Map<String, CatalogApp>? =
        null

    internal fun appsByName(): Map<String, CatalogApp> {
        val current = apps
        val cached = appsByNameCache
        if (cached != null &&
            appsByNameSource === current
        ) {
            return cached
        }
        // Later duplicate name still wins, exactly
        // like the per-screen build.
        val byName = linkedHashMapEntry<String, CatalogApp>(
            current.sizeEntry() * 2
        )
        for (app in current) byName[app.name] = app
        appsByNameSource = current
        appsByNameCache = byName
        return byName
    }

    // Perf (v10.19.0): pasting a favorites import
    // rebuilt an id table and a package table over
    // the whole catalog on every import tap. The id
    // half already reads appsById; this is the
    // package half, one central cache keyed by the
    // catalog list's identity. Later duplicate
    // package still wins, exactly like the import's
    // own build. UI-thread callers only
    // (composition).
    private var appsByPackageSource:
        List<CatalogApp>? = null
    private var appsByPackageCache:
        Map<String, CatalogApp>? = null

    internal fun appsByPackage(): Map<String, CatalogApp> {
        val current = apps
        val cached = appsByPackageCache
        if (cached != null &&
            appsByPackageSource === current
        ) {
            return cached
        }
        val byPackage =
            linkedHashMapEntry<String, CatalogApp>(
                current.sizeEntry() * 2
            )
        for (app in current) {
            byPackage[app.packageName] = app
        }
        appsByPackageSource = current
        appsByPackageCache = byPackage
        return byPackage
    }

    private var licenseCountsSource: List<CatalogApp>? =
        null
    private var licenseCountsCache: Map<String, Int>? =
        null

    internal fun licenseCounts(): Map<String, Int> {
        val current = apps
        val cached = licenseCountsCache
        if (cached != null &&
            licenseCountsSource === current
        ) {
            return cached
        }
        // Perf (v10.34.0): dozens of licenses;
        // presized so the table never rehashes
        // over the whole catalog. Same counts.
        val map = hashMapEntry<String, Int>(64)
        for (app in current) {
            map[app.license] =
                (map[app.license] ?: 0) + 1
        }
        licenseCountsSource = current
        licenseCountsCache = map
        return map
    }

    private var popularSource: List<CatalogApp>? = null
    private var popularCache: List<CatalogApp>? = null

    internal fun popularApps(): List<CatalogApp> {
        val current = apps
        val cached = popularCache
        if (cached != null && popularSource === current) {
            return cached
        }
        // Bounded top five in one pass; no-star apps
        // stay out, ties keep catalog order, exactly
        // like the search page's own scan.
        val top = arrayListEntry<CatalogApp>(5)
        for (app in current) {
            val stars = app.stars ?: continue
            var pos = top.sizeEntry()
            while (pos > 0 &&
                (top[pos - 1].stars ?: 0L) < stars
            ) {
                pos--
            }
            if (pos < 5) {
                top.addEntry(pos, app)
                if (top.sizeEntry() > 5) {
                    top.removeAtEntry(top.lastIndexEntry())
                }
            }
        }
        popularSource = current
        popularCache = top
        return top
    }

    private var categoryGroupSource: List<CatalogApp>? =
        null
    private val categoryGroupCache =
        hashMapEntry<String, List<CatalogApp>>()
    private val categoryFeaturedCache =
        hashMapEntry<String, List<CatalogApp>>()

    internal fun categoryGroup(
        category: String,
    ): List<CatalogApp> {
        val current = apps
        if (categoryGroupSource !== current) {
            categoryGroupSource = current
            categoryGroupCache.clearEntry()
            categoryFeaturedCache.clearEntry()
        }
        val cached = categoryGroupCache[category]
        if (cached != null) return cached
        val group = pinCuratedFirst(current, category)
        categoryGroupCache[category] = group
        return group
    }

    internal fun categoryFeaturedApps(
        category: String,
    ): List<CatalogApp> {
        val group = categoryGroup(category)
        val cached = categoryFeaturedCache[category]
        if (cached != null) return cached
        val featured = categoryFeatured(group)
        categoryFeaturedCache[category] = featured
        return featured
    }

    private var installedPairsApps: List<CatalogApp>? =
        null
    private var installedPairsTick = -1
    private var installedPairsCache:
        List<Pair<CatalogApp, InstalledInfo>>? = null

    internal fun installedPairs():
        List<Pair<CatalogApp, InstalledInfo>> {
        val current = apps
        val tick = installedTick
        val cached = installedPairsCache
        if (cached != null &&
            installedPairsApps === current &&
            installedPairsTick == tick
        ) {
            return cached
        }
        // One snapshot pass: installed() once per
        // app, lowercase sort key in the same pass,
        // exactly like the batch page's own build.
        val keyed = ArrayList<
            Pair<String, Pair<CatalogApp, InstalledInfo>>,
        >()
        for (app in current) {
            val info = installed(app) ?: continue
            keyed.addEntry(
                app.name.lowercaseEntry() to (app to info)
            )
        }
        keyed.sortByEntry { it.firstEntry() }
        val pairs =
            arrayListEntry<Pair<CatalogApp, InstalledInfo>>(
                keyed.sizeEntry()
            )
        for (entry in keyed) pairs.addEntry(entry.secondEntry())
        installedPairsApps = current
        installedPairsTick = tick
        installedPairsCache = pairs
        return pairs
    }

    private var updatesApps: List<CatalogApp>? = null
    private var updatesTick = -1
    private var updatesIgnored: Set<String>? = null
    private var updatesCache: List<CatalogApp>? = null

    internal fun updatesList(): List<CatalogApp> {
        val current = apps
        val tick = installedTick
        val ignored = ignoredUpdates
        val cached = updatesCache
        if (cached != null &&
            updatesApps === current &&
            updatesTick == tick &&
            updatesIgnored === ignored
        ) {
            return cached
        }
        // Collect once, sort in place (stable):
        // ignored last, then newest first, exactly
        // like the updates page's own build.
        val list = arrayListEntry<CatalogApp>(64)
        for (app in current) {
            val info = installedVersion(app)
            if (info != null && hasUpdateEntry(app, info)) {
                list.addEntry(app)
            }
        }
        list.sortWithEntry(
            updatesComparator(ignored)
        )
        updatesApps = current
        updatesTick = tick
        updatesIgnored = ignored
        updatesCache = list
        return list
    }

    // Perf (v10.14.0): the updates tab's four lists
    // (installed / updates / ignored / up-to-date)
    // were re-partitioned over the whole catalog on
    // every tab entry, installed() looked up per
    // app. One central cache keyed by catalog /
    // installed tick / ignored-set identity serves
    // re-entry; install returns and ignored changes
    // rebuild once. Same four lists, catalog order.
    // UI-thread callers only (composition).
    private var partitionApps: List<CatalogApp>? = null
    private var partitionTick = -1
    private var partitionIgnored: Set<String>? = null
    private var partitionCache:
        List<List<CatalogApp>>? = null

    internal fun updatesPartition(): List<List<CatalogApp>> {
        val current = apps
        val tick = installedTick
        val ignoredSet = ignoredUpdates
        val cached = partitionCache
        if (cached != null &&
            partitionApps === current &&
            partitionTick == tick &&
            partitionIgnored === ignoredSet
        ) {
            return cached
        }
        // Perf (v10.34.0): presized partitions;
        // installed/up-to-date hold most rows,
        // updates/ignored a handful. Same lists.
        val installedApps = arrayListEntry<CatalogApp>(64)
        val updates = arrayListEntry<CatalogApp>(16)
        val ignored = arrayListEntry<CatalogApp>(16)
        val upToDate = arrayListEntry<CatalogApp>(64)
        for (app in current) {
            val info = installedVersion(app) ?: continue
            installedApps.addEntry(app)
            if (hasUpdateEntry(app, info)) {
                if (app.id in ignoredSet) {
                    ignored.addEntry(app)
                } else {
                    updates.addEntry(app)
                }
            } else {
                upToDate.addEntry(app)
            }
        }
        val built = listOfEntry(
            installedApps, updates, ignored, upToDate
        )
        partitionApps = current
        partitionTick = tick
        partitionIgnored = ignoredSet
        partitionCache = built
        return built
    }

    // Perf (v10.14.0): the preload card recounted
    // icon-bearing apps over the whole catalog on
    // every settings entry. Catalog-identity cache;
    // same total.
    private var iconTotalApps: List<CatalogApp>? = null
    private var iconTotalCache = -1

    internal fun iconUrlTotal(): Int {
        val current = apps
        if (iconTotalApps === current &&
            iconTotalCache >= 0
        ) {
            return iconTotalCache
        }
        var total = 0
        for (app in current) {
            if (app.iconUrl != null) total++
        }
        iconTotalApps = current
        iconTotalCache = total
        return total
    }

    // Perf (v10.17.0): with a category chip picked,
    // the search page re-sliced that category out
    // of the whole catalog on every keystroke
    // before searching it. One catalog-order slice
    // per category, keyed by the catalog list's
    // identity (not categoryGroup, which pins
    // curated apps first for the category page);
    // a refresh swaps the list and slices rebuild
    // once. Same slice, catalog order. UI-thread
    // callers only (composition).
    private var categorySliceSource:
        List<CatalogApp>? = null
    private val categorySliceCache =
        hashMapEntry<String, List<CatalogApp>>()

    internal fun categorySlice(
        category: String,
    ): List<CatalogApp> {
        val current = apps
        if (categorySliceSource !== current) {
            categorySliceSource = current
            categorySliceCache.clearEntry()
        }
        val cached = categorySliceCache[category]
        if (cached != null) return cached
        val out = arrayListEntry<CatalogApp>(256)
        for (app in current) {
            if (app.category == category) {
                out.addEntry(app)
            }
        }
        categorySliceCache[category] = out
        return out
    }

    // Perf (v10.16.0): the home healthy-picks shelf
    // rescanned the whole catalog (with an installed
    // lookup per qualifying app) every time the home
    // tab recomposed after a tab/detail return. One
    // central cache keyed by catalog / installed
    // tick / visible-sections identity serves it;
    // a hidden shelf still never scans. Same five
    // apps, same order (quality desc, catalog order
    // on ties, exactly the old bounded insertion).
    private var healthyApps: List<CatalogApp>? = null
    private var healthyTick = -1
    private var healthyVisible:
        List<HomeSection>? =
        null
    private var healthyCache:
        Pair<List<CatalogApp>, Int>? = null

    // home-shelf-total (v10.492.0):
    // rows plus how many qualified
    // (health/quality/not installed)
    // in the same scan, so the shelf
    // title can state shown vs total.
    internal fun healthyPicks(
        visible: List<
            HomeSection>,
    ): Pair<List<CatalogApp>, Int> {
        val current = apps
        val tick = installedTick
        val cached = healthyCache
        if (cached != null &&
            healthyApps === current &&
            healthyTick == tick &&
            healthyVisible === visible
        ) {
            return cached
        }
        val top = if (
            HomeSection
                .HEALTHY_PICKS !in visible
        ) {
            emptyListEntry<CatalogApp>() to 0
        } else {
            val picks = arrayListEntry<CatalogApp>(5)
            var qualified = 0
            for (app in current) {
                if (app.healthScore < 90 ||
                    app.quality < 70 ||
                    installed(app) != null
                ) {
                    continue
                }
                qualified++
                var pos = picks.sizeEntry()
                while (pos > 0 &&
                    picks[pos - 1].quality < app.quality
                ) {
                    pos--
                }
                if (pos < 5) {
                    picks.addEntry(pos, app)
                    if (picks.sizeEntry() > 5) {
                        picks.removeAtEntry(
                            picks.lastIndexEntry()
                        )
                    }
                }
            }
            picks to qualified
        }
        healthyApps = current
        healthyTick = tick
        healthyVisible = visible
        healthyCache = top
        return top
    }

    fun start() {
        scope.launchIoEntry {
            // Top-level guard (v2.7.0): a startup IO failure
            // must log, never kill the store.
            try {
                startInner()
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                try {
                    AppLog.log(
                        context, "启动加载失败：${e.messageEntry()}"
                    )
                } catch (_: Throwable) {
                }
            }
        }
    }

    private suspend fun startInner() {
            var localOrigin = ""
            var localCount = -1
            val local = PerfAuditStore.measure(
                context = context,
                kind = SharedPerfEventKindCatalogLocalLoad,
                detail = { localOrigin },
                appCount = { localCount },
            ) {
                CatalogRepository.loadLocalCatalogRepositoryEntry(context).alsoEntry { loaded ->
                    localOrigin = when (loaded?.origin) {
                        CatalogOrigin.CACHE -> "本地缓存"
                        CatalogOrigin.BUNDLED -> "包内兜底"
                        CatalogOrigin.NETWORK -> "网络目录"
                        null -> "无本地目录"
                    }
                    localCount = loaded?.catalog?.apps?.sizeEntry() ?: -1
                }
            }
            // Perf (v6.15.0): publish the cached catalog
            // first so the home renders immediately; snapshot
            // and subscription bookkeeping run after, on IO.
            withMainEntry { catalogState = local }
            // Perf (v6.17.0): old-download cleanup and the
            // snapshot/subscription bookkeeping used to run
            // before the cached catalog published (cleanup)
            // and before the refresh could start (bookkeeping).
            // Both are background work now; neither gates the
            // first screen or the catalog pull.
            scope.launchIoEntry {
                if (safeMode) return@launchIoEntry
                try {
                    StorageCleaner
                        .cleanOldDownloads(context)
                    if (local != null) {
                        recordCatalog(local.catalog)
                        checkCatalogSubscriptionAlerts(
                            local.catalog.apps
                        )
                    }
                } catch (e: Throwable) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                }
            }
            // Warm list images from the cached catalog right
            // away (policy-gated); refresh below re-runs it
            // for anything the new catalog added.
            if (local != null && !safeMode) {
                // v6.11.0: defer image warm-up so first frame
                // and catalog refresh are not competing with
                // dozens of icon downloads on entry.
                scope.launchIoEntry {
                    // Hotfix (v10.179.0): 2s landed in the
                    // middle of startup heavy work; wait
                    // until the store is idle, and never
                    // let preload kill the process.
                    delayEntry(15_000)
                    try {
                        IconPreloader.preloadCatalogImagesIconPreloaderEntry(
                            context, local.catalog.apps
                        )
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                    }
                }
            }
            if (safeMode) {
                refreshNote = "安全模式：先显示本地目录，" +
                    "确认没问题后下次启动恢复自动刷新；" +
                    "也可以下拉手动刷新。"
            } else if (settings.autoRefresh && !offlineMode) {
                refresh(silent = true)
            }
    }

    // Monotonic (v10.31.0): the 30-minute
    // auto-refresh quiet period used the wall
    // clock, so moving the system time back
    // could suppress refreshes for hours (or
    // forward, refresh every resume). -1 =
    // never refreshed this process, so a
    // just-booted phone still refreshes.
    private var lastRefreshElapsed = -1L

    /** On resume: pull the newest catalog if auto-refresh is on and the
     *  last pull is over 30 minutes old, so newly crawled apps/versions
     *  appear without updating the store app itself. */
    internal fun refreshIfStale() {
        if (safeMode) return
        if (!settings.autoRefresh || offlineMode) return
        if (lastRefreshElapsed >= 0 &&
            elapsedRealtimeEntry() -
            lastRefreshElapsed < 30 * 60_000
        ) return
        refresh(silent = true)
    }

    fun refresh(silent: Boolean = false) {
        if (offlineMode) {
            // Honest no-op: say why nothing happened instead of
            // spinning and failing like a network error.
            refreshNote = "离线模式开着，目录没有刷新。" +
                "关掉离线模式（设置里）就能拉最新目录。"
            return
        }
        if (!silent) manualRefreshWanted = true
        if (!refreshInFlight.compareAndSet(false, true)) {
            // Refresh race (v7.9.0): a manual tap
            // during a silent background refresh used
            // to do nothing visible; show the spinner
            // for the refresh already running instead
            // of starting a second one.
            if (!silent) refreshing = true
            return
        }
        // Fix (v9.0.0): lastRefreshMillis used to be
        // stamped here, before the fetch, so a FAILED
        // refresh still counted as refreshed and
        // refreshIfStale skipped auto-retry for 30
        // minutes on resume. It is stamped on success
        // below instead; failure retries next resume.
        // v6.11.0: auto refresh is silent background work;
        // only a manual pull/button shows the spinner, so
        // entering the store never covers content with a
        // long-loading indicator while cache renders first.
        if (!silent) refreshing = true
        scope.launchIoEntry {
            try {
                val oldCatalog = catalogState?.catalog
                var freshSource = ""
                var freshCount = -1
                val fresh = PerfAuditStore.measure(
                    context = context,
                    kind = SharedPerfEventKindCatalogNetworkFetch,
                    detail = { freshSource },
                    appCount = { freshCount },
                ) {
                    CatalogRepository.fetchRemoteCatalogRepositoryEntry(context)
                        .alsoEntry { loaded ->
                            freshSource = loaded.sourceLabel +
                                if (loaded.sourceFellBack) {
                                    "（镜像失败切回）"
                                } else {
                                    ""
                                }
                            freshCount = loaded.catalog.apps.sizeEntry()
                        }
                }
                // Success stamp (v9.0.0): only a fetch
                // that actually landed starts the
                // 30-minute auto-refresh quiet period.
                lastRefreshElapsed =
                    SystemClock
                        .elapsedRealtime()
                val unchanged = oldCatalog != null &&
                    oldCatalog.generatedAt.isNotBlankEntry() &&
                    oldCatalog.generatedAt ==
                        fresh.catalog.generatedAt &&
                    oldCatalog.apps.sizeEntry() ==
                        fresh.catalog.apps.sizeEntry()
                // Diff banner (v1.1.0): 新增 X / 更新 Y / 下架 Z,
                // counted against the catalog on screen before
                // this refresh, version string compared per id.
                // Slim (v6.17.0): an unchanged catalog skips the
                // old-version map, the diff pass and the inbox
                // write entirely; counts stay zero, as before.
                var added = 0
                var updated = 0
                var removed = 0
                var inboxWrote = false
                val oldEmpty = oldCatalog == null ||
                    oldCatalog.apps.isEmptyEntry()
                if (!unchanged) {
                    // Perf (v6.65.0): associate lambda
                    // pass; fill the version table
                    // directly (later duplicate still
                    // wins).
                    val oldVersions = runEntry {
                        val oldApps = oldCatalog?.apps
                        val out =
                            linkedHashMapEntry<String, String>(
                                (oldApps?.sizeEntry() ?: 0) * 2
                            )
                        if (oldApps != null) {
                            for (app in oldApps) {
                                out[app.id] = app.version
                            }
                        }
                        out
                    }
                    val freshIds = hashSetEntry<String>(
                        fresh.catalog.apps.sizeEntry() * 2
                    )
                    for (app in fresh.catalog.apps) {
                        freshIds.addEntry(app.id)
                        val old = oldVersions[app.id]
                        if (old == null) {
                            added++
                        } else if (old != app.version) {
                            updated++
                        }
                    }
                    // Perf (v6.65.0): count{} lambda
                    // pass; count directly.
                    var removedCount = 0
                    for (id in oldVersions.keysEntry()) {
                        if (id !in freshIds) removedCount++
                    }
                    removed = removedCount
                    // Notification inbox (v1.5.0): one entry
                    // per catalog change, deduped by the
                    // store, gated by its own switch.
                    if (settings.notifyCatalogChanges &&
                        (added > 0 || updated > 0 ||
                            removed > 0) &&
                        oldVersions.isNotEmptyEntry()
                    ) {
                        NotificationInboxStore.addCatalogChangeNotificationInboxStoreEntry(
                            context, added, updated, removed,
                            fresh.catalog.apps.sizeEntry(),
                            generatedAt =
                                fresh.catalog.generatedAt
                        )
                        inboxWrote = true
                    }
                }
                // Slim (v6.18.0): the inbox re-read used to
                // hit disk on the main thread inside the
                // publish block, on every refresh. Read it
                // here on IO, and only when this refresh
                // actually wrote an entry.
                val freshInbox = if (inboxWrote) {
                    NotificationInboxStore.listNotificationInboxStoreEntry(context)
                } else {
                    null
                }
                withMainEntry {
                    // Perf (v6.16.0): unchanged catalog keeps
                    // the on-screen instance, so home lists
                    // and icons do not recompute for nothing.
                    if (!unchanged) {
                        catalogState = fresh
                    } else if (catalogState?.refreshError != null) {
                        // Fix (v6.92.0): unchanged success kept
                        // the old instance WITH its error
                        // banner ("显示旧目录" over a fresh
                        // 2168 catalog). Clear it on success.
                        catalogState = catalogState?.copy(
                            refreshError = null
                        )
                    }
                    if (freshInbox != null) inbox = freshInbox
                    // Update policy auto-download (v1.7.0):
                    // no-op unless enabled + conditions hold.
                    maybeAutoDownloadUpdates()
                    val sourceNote = when {
                        fresh.sourceFellBack &&
                            fresh.source?.isMirror == true ->
                            "（官方源没拉到，已自动换" +
                                "${fresh.sourceLabel}）"
                        fresh.sourceFellBack ->
                            "（${catalogSource.label}没拉到，" +
                                "已自动切回官方源）"
                        fresh.source?.isMirror == true ->
                            "（目录来自${fresh.sourceLabel}）"
                        else -> ""
                    }
                    val manualDone = manualRefreshWanted
                    manualRefreshWanted = false
                    refreshNote = when {
                        manualDone &&
                            added == 0 && updated == 0 &&
                            removed == 0 ->
                            "目录刷新成功：共 " +
                                "${fresh.catalog.apps.sizeEntry()} 个 App" +
                                "（${fresh.sourceLabel}），已是最新。" +
                                sourceNote
                        manualDone ->
                            "目录刷新成功：共 " +
                                "${fresh.catalog.apps.sizeEntry()} 个 App" +
                                "（${fresh.sourceLabel}）。" +
                                sourceNote
                        oldEmpty ->
                            sourceNote.ifBlankOrNullDirect()
                        added == 0 && updated == 0 && removed == 0 ->
                            sourceNote.ifBlankOrNullDirect()
                        else -> buildString {
                            appendEntry("目录刚更新：")
                            val parts = arrayListEntry<String>(3)
                            if (added > 0) parts += "新增 $added 个"
                            if (updated > 0) parts += "更新 $updated 个"
                            if (removed > 0) parts += "下架 $removed 个"
                            appendEntry(parts.joinEntry(" · "))
                            appendEntry(sourceNote)
                        }
                    }
                }
                // Perf (v6.15.0): icon preload used to block
                // publishing the fresh catalog and clearing
                // the loading indicator. It now runs after
                // the catalog is on screen, in background.
                scope.launchIoEntry {
                    // Crash fix (v10.184.0): this chain
                    // ran unguarded right after a refresh
                    // published (~5s after entry); any
                    // Throwable here killed the process.
                    // Each step is isolated now, preload
                    // waits for idle, safe mode skips it.
                    if (safeMode) return@launchIoEntry
                    try {
                        recordCatalog(
                            fresh.catalog,
                            recordDataSnapshot = true
                        )
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                        try {
                            AppLog.log(context, "目录快照记录失败：${e.messageEntry()}")
                        } catch (_: Throwable) {
                        }
                    }
                    try {
                        checkCatalogSubscriptionAlerts(
                            fresh.catalog.apps
                        )
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                    }
                    try {
                        StoreWidgetProvider
                            .rebuildAndRefresh(context)
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                    }
                    try {
                        notifyNewUpdates(fresh.catalog.apps)
                    } catch (e: Throwable) {
                        if (e is kotlinx.coroutines.CancellationException) throw e
                    }
                    if (!unchanged) {
                        delayEntry(15_000)
                        try {
                            IconPreloader.preloadCatalogImagesIconPreloaderEntry(
                                context, fresh.catalog.apps
                            )
                        } catch (e: Throwable) {
                            if (e is kotlinx.coroutines.CancellationException) throw e
                        }
                    }
                }
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                try {
                    AppLog.logAppLogEntry(context, "目录刷新失败：${e.messageEntry()}")
                } catch (_: Throwable) {
                }
                withMainEntry {
                    val current = catalogState
                    val failText =
                        if (!NetworkCheck.isOnlineNetworkCheckEntry(context) &&
                            current != null) {
                            "现在没网，显示的是" +
                                "${originText(current.origin)}目录。"
                        } else if (!NetworkCheck.isOnlineNetworkCheckEntry(context)) {
                            "现在没网，目录还没拉到。"
                        } else {
                            "目录刷新失败：" +
                                plainRefreshReason(e as? Exception ?: Exception(e.message)) +
                                "，显示的是旧目录。"
                        }
                    if (current != null) {
                        catalogState = current.copy(
                            refreshError = failText
                        )
                    }
                    // catalog-freshness-fix (v10.343.0):
                    // manual refresh failure is said
                    // out loud, never swallowed by
                    // the safe-mode banner.
                    if (manualRefreshWanted) {
                        refreshNote = failText
                    }
                    manualRefreshWanted = false
                }
            } finally {
                refreshInFlight.set(false)
                withMainEntry { refreshing = false }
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
    /** Plain reason, never a raw path/exception dump. */
    private inline fun plainRefreshReason(e: Exception): String {
        val msg = e.messageEntry() ?: return "网络出错"
        if (msg.containsEntry("Failed to allocate") ||
            msg.containsEntry("OutOfMemory")
        ) {
            return "目录太大、手机内存不够。" +
                "关掉几个应用后再刷新"
        }
        return if (msg.containsEntry('/') ||
            msg.containsEntry(".tmp") ||
            msg.containsEntry("catalog-cache") ||
            msg.containsEntry("Exception")
        ) {
            "本地缓存写入撞车或网络中断，再刷新一次就好"
        } else {
            msg
        }
    }

    private inline fun notifyNewUpdates(apps: List<CatalogApp>) {
        if (!updateNotify && subscriptions.isEmptyEntry()) return
        // Filter: ignored wins over everything, a subscription
        // notifies even with the global switch off, otherwise
        // the global switch decides. Either way the app must
        // be installed with an update available.
        // Slim (v6.18.0): shouldNotifyUpdate re-read the
        // ignored list, the subscription list and the whole
        // settings store from disk for EVERY app, and info()
        // fetched permissions/certs just to compare versions.
        // The in-memory state already holds all three lists;
        // capture them once and ask version-only. The info
        // is kept so the inbox write below does not query
        // the same package a second time.
        val ignored = ignoredUpdates
        val subbed = subscriptions
        val globalNotify = settings.notifyUpdates
        val updates = arrayListEntry<Pair<CatalogApp, InstalledInfo>>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            if (app.id in ignored) continue
            if (app.id !in subbed && !globalNotify) continue
            val info = InstalledApps.versionInfoInstalledAppsEntry(
                context, app.packageName,
            ) ?: continue
            if (hasUpdateEntry(app, info)) updates.addEntry(app to info)
        }
        // Perf (v6.57.0): keys map + toSet, then fresh
        // filter rebuilt every key again. One pass
        // computes each key once, fills the set and
        // picks the fresh updates. Same notifications.
        val already = UiPrefsStore.notifiedUpdatesUiPrefsStoreEntry(context)
        val keys = linkedHashSetEntry<String>(updates.sizeEntry() * 2)
        val fresh = arrayListEntry<Pair<CatalogApp, InstalledInfo>>(
            updates.sizeEntry()
        )
        for (update in updates) {
            val key = update.firstEntry().id + "@${update.firstEntry().version}"
            keys.addEntry(key)
            if (key !in already) fresh.addEntry(update)
        }
        UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(context, keys)
        if (fresh.isNotEmptyEntry()) {
            // Perf (v6.65.0): map copied the apps;
            // collect directly. Same apps, same order.
            val freshApps =
                arrayListEntry<CatalogApp>(fresh.sizeEntry())
            for (pair in fresh) freshApps.addEntry(pair.firstEntry())
            UpdateNotifier.notifyUpdatesUpdateNotifierEntry(
                context, freshApps
            )
            // Same events into the inbox (v1.5.0), deduped
            // per app+version by the store.
            for ((app, info) in fresh) {
                NotificationInboxStore.addUpdateNotificationInboxStoreEntry(
                    context, app,
                    installedVersion = info.versionName
                )
            }
            val freshInbox =
                NotificationInboxStore.listNotificationInboxStoreEntry(context)
            scope.launchMainEntry {
                inbox = freshInbox
            }
        }
    }

    // Perf (v10.11.0): the update count was scanned
    // over the whole catalog twice per change, once
    // for the bottom-nav badge and once for the home
    // quick entry; the category counts were scanned
    // once per page (category, search, category
    // overview). Central caches keyed by the catalog
    // list's identity (plus installed tick and the
    // ignored set for updates) serve every reader;
    // a catalog refresh swaps the list and each
    // rebuilds once. Same numbers everywhere.
    // UI-thread callers only (composition).
    private var updateCountApps: List<CatalogApp>? = null
    private var updateCountTick = -1
    private var updateCountIgnored: Set<String>? = null
    private var updateCountValue = 0

    internal fun updateCount(): Int {
        if (safeMode) return 0
        val current = apps
        val ignored = ignoredUpdates
        if (updateCountApps === current &&
            updateCountTick == installedTick &&
            updateCountIgnored === ignored
        ) {
            return updateCountValue
        }
        var count = 0
        for (app in current) {
            val info = installedVersion(app)
            if (info != null && hasUpdateEntry(app, info) &&
                app.id !in ignored
            ) {
                count++
            }
        }
        updateCountApps = current
        updateCountTick = installedTick
        updateCountIgnored = ignored
        updateCountValue = count
        return count
    }

    private var categoryCountsApps: List<CatalogApp>? =
        null
    private var categoryCountsValue: Map<String, Int>? =
        null

    internal fun categoryCounts(): Map<String, Int> {
        val current = apps
        val cached = categoryCountsValue
        if (cached != null &&
            categoryCountsApps === current
        ) {
            return cached
        }
        val counts = countCategories(current)
        categoryCountsApps = current
        categoryCountsValue = counts
        return counts
    }

    private inline fun originText(origin: CatalogOrigin): String = when (origin) {
        CatalogOrigin.NETWORK -> "最新"
        CatalogOrigin.CACHE -> "上次缓存的"
        CatalogOrigin.BUNDLED -> "包内自带的"
    }

    // Perf (v10.29.0): update count/list/partition
    // only compare versions, but installed() paid
    // the heavy query (permissions + signing cert
    // hash + APK stat) for every catalog app and
    // filled the heavy cache with ~3000 entries
    // nobody read. Reuse a warm heavy entry when
    // present, otherwise ask version-only; the
    // light result is NEVER stored in the heavy
    // cache, so detail surfaces still get full
    // permissions/cert/size from installed().
    // Same verdicts, same lists, same count.
    private inline fun installedVersion(
        app: CatalogApp,
    ): InstalledInfo? {
        if (!app.packageName.isNotBlankEntry()) {
            return null
        }
        if (installedCacheTick != installedTick) {
            installedCache.clearEntry()
            installedCacheTick = installedTick
        }
        if (app.packageName in installedCache) {
            return installedCache[app.packageName]
        }
        return InstalledApps.versionInfoInstalledAppsEntry(
            context, app.packageName
        )
    }

    fun installed(app: CatalogApp): InstalledInfo? {
        // Perf (v10.10.0): no package name can never
        // be installed; answer directly instead of a
        // PackageManager query (and exception) whose
        // null result then sat in the cache.
        if (!app.packageName.isNotBlankEntry()) {
            return null
        }
        if (installedCacheTick != installedTick) {
            installedCache.clearEntry()
            installedCacheTick = installedTick
        }
        // Perf (v10.5.0): getOrPutDirect treats a
        // cached null as a miss, so every
        // not-installed app (most of the catalog)
        // re-ran the full PackageManager query
        // (permissions + signing certificates,
        // plus a NameNotFoundException) on every
        // row recomposition. Cache the negative
        // result too; refreshInstalled() still
        // clears the whole table per tick, so a
        // fresh install is picked up exactly as
        // before.
        if (app.packageName in installedCache) {
            return installedCache[app.packageName]
        }
        val info = InstalledApps.infoInstalledAppsEntry(
            context, app.packageName
        )
        installedCache[app.packageName] = info
        return info
    }

    /** Re-read installed state (after returning from the system installer). */
    internal fun refreshInstalled() {
        InstalledApps.clearVersionSnapshotInstalledAppsEntry()
        installedTick++
        rebuildWidget()
    }

    /**
     * Home-screen widget snapshot (v1.8.0): rebuild from the
     * local catalog on IO and re-render placed widgets. Called
     * after catalog refresh, returning from the installer, and
     * favorites changes; never touches the network.
     */
    private fun rebuildWidget() {
        scope.launchIoEntry {
            try {
                StoreWidgetProvider
                    .rebuildAndRefresh(context)
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }
    }

    // Download concurrency gate: at most settings.downloadConcurrency
    // (1..3) transfers at once, the rest queue. A plain Semaphore can't
    // change its permit count when the user edits the setting, so slots
    // are handed over explicitly; raising the limit wakes queued jobs.
    private val gateMutex = mutexEntry()
    private var activeDownloads = 0

    // queue-prioritize-next (v10.368.0):
    // waiters carry their app id so the
    // queue screen can show the real
    // waiting position and move one
    // waiter to the head. The deque order
    // stays the single source of truth;
    // downloadQueueOrder is its snapshot,
    // refreshed on every gate change.
    private class GateWaiter(val appId: String) {
        val deferred = CompletableDeferred<Unit>()
        var granted = false
    }

    private val gateWaiters = ArrayDeque<GateWaiter>()

    var downloadQueueOrder by
        mutableStateEntry<List<String>>(emptyListEntry())
        private set

    private fun refreshQueueOrderLocked() {
        val ids = ArrayList<String>(gateWaiters.size)
        for (waiter in gateWaiters) {
            ids.add(waiter.appId)
        }
        downloadQueueOrder = ids
    }

    /**
     * queue-prioritize-next (v10.368.0):
     * move one queued download to the head
     * of the waiters; everyone else keeps
     * their relative order, transfers in
     * flight and the concurrency limit are
     * untouched, no new task is queued.
     * Result: 0 moved, 1 already head,
     * 2 no longer waiting.
     */
    internal fun prioritizeQueuedDownload(
        app: CatalogApp,
        onResult: (Int) -> Unit,
    ) {
        scope.launchIoEntry {
            val result = gateMutex.withLock {
                var index = -1
                var pos = 0
                for (waiter in gateWaiters) {
                    if (waiter.appId == app.id) {
                        index = pos
                        break
                    }
                    pos++
                }
                when {
                    index < 0 -> 2
                    index == 0 -> 1
                    else -> {
                        val waiter =
                            gateWaiters.removeAt(index)
                        gateWaiters.addFirst(waiter)
                        refreshQueueOrderLocked()
                        0
                    }
                }
            }
            scope.launchMainEntry { onResult(result) }
        }
    }

    private inline fun downloadLimit(): Int =
        settings.downloadConcurrency.coerceInEntry(1, 3)

    private suspend fun acquireDownloadSlot(appId: String) {
        val waiter = gateMutex.withLock {
            if (activeDownloads < downloadLimit() && gateWaiters.isEmptyEntry()) {
                activeDownloads++
                null
            } else {
                GateWaiter(appId).alsoEntry {
                    gateWaiters.addLast(it)
                    refreshQueueOrderLocked()
                }
            }
        } ?: return
        // When woken, the slot was already counted for us by the waker.
        try {
            waiter.deferred.await()
        } catch (e: CancellationException) {
            // Cancelled while queued (or just as the slot was granted):
            // leave the queue, and if the slot was already counted for
            // us, hand it on so the queue never stalls or leaks.
            val wasGranted = withNonCancellableEntry {
                gateMutex.withLock {
                    gateWaiters.removeEntry(waiter)
                    refreshQueueOrderLocked()
                    waiter.granted
                }
            }
            if (wasGranted) {
                withNonCancellableEntry { releaseDownloadSlot() }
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
                refreshQueueOrderLocked()
                next.deferred.complete(Unit)
            } else {
                activeDownloads = (activeDownloads - 1).coerceAtLeastEntry(0)
            }
        }
    }

    private suspend fun wakeDownloadQueue() {
        gateMutex.withLock {
            while (activeDownloads < downloadLimit() &&
                gateWaiters.isNotEmptyEntry()
            ) {
                activeDownloads++
                val next = gateWaiters.removeFirst()
                next.granted = true
                next.deferred.complete(Unit)
            }
            refreshQueueOrderLocked()
        }
    }

    fun download(app: CatalogApp) {
        if (offlineMode) {
            downloads[app.id] = downloadFailedEntry(
                "离线模式开着，没有开始下载。" +
                    "去「我的 → 设置」关掉离线模式再下。"
            )
            hapticsTickEntry()
            return
        }
        // Download plan gate (v1.4.0): big packages wait for
        // Wi-Fi / the chosen window. External entries never
        // reach here (they jump to the official page instead).
        val planReason = downloadPlan.blockReason(
            apkSizeBytes = app.apkSize,
            isWifi = NetworkCheck.isWifiNetworkCheckEntry(context),
            hourOfDay = sharedCalendarEntry().applyEntry {
                timeInMillis = nowMillisEntry()
            }.get(SharedCalendarHourOfDay)
        )
        if (planReason != null && !app.isExternal) {
            downloads[app.id] = downloadFailedEntry(planReason)
            hapticsTickEntry()
            return
        }
        val current = downloads[app.id]
        if (current is DownloadState.Downloading ||
            current is DownloadState.Verifying ||
            current is DownloadState.Queued
        ) return
        Haptics.clickHapticsEntry()
        downloads[app.id] = SharedDownloadQueued
        val token = ++nextDownloadToken
        downloadTokens[app.id] = token
        val job = scope.launchIoEntry {
            // At most downloadConcurrency at once; the rest queue.
            // A cancel while queued cancels this job inside
            // acquireDownloadSlot, so the transfer never starts.
            acquireDownloadSlot(app.id)
            try {
                // Belt and braces: if we were cancelled (or superseded
                // by a fresh download of the same app) between the
                // slot grant and here, do not start the transfer.
                if (!currentCoroutineContext().isActive ||
                    downloadTokens[app.id] != token
                ) {
                    return@launchIoEntry
                }
                // Perf (v10.2.0): progress arrives per
                // 64KB chunk; at fast speeds that was
                // 100+ main-thread launches and row
                // recompositions a second. Same percent,
                // same attempt and no note within 250ms
                // is dropped here; percent changes,
                // retry/pause notes and every terminal
                // state still go through at once, and
                // pause/cancel checks stay per chunk
                // inside the downloader. Percent and
                // speed formulas are unchanged.
                var lastProgressAt = 0L
                // Perf (v10.45.0): the coalesce key
                // was a fresh "percent/attempt"
                // string per chunk; two ints carry
                // the same verdict. (The downloader
                // now coalesces at the source too;
                // this stays as the second belt for
                // note/terminal interleavings.)
                var lastProgressPercent = -1
                var lastProgressAttempt = -1
                Downloader.downloadAndVerifyDownloaderEntry(context, app) { state ->
                    if (state is DownloadState.Downloading &&
                        state.note == null
                    ) {
                        val now = nowMillisEntry()
                        if (state.percent ==
                            lastProgressPercent &&
                            state.attempt ==
                            lastProgressAttempt &&
                            now - lastProgressAt < 250L
                        ) {
                            return@downloadAndVerifyDownloaderEntry
                        }
                        lastProgressPercent = state.percent
                        lastProgressAttempt = state.attempt
                        lastProgressAt = now
                    }
                    scope.launchMainEntry {
                        if (downloadTokens[app.id] == token) {
                            downloads[app.id] = state
                            // Batch + inbox bookkeeping (v1.5.0):
                            // a batch update tracks each app's
                            // real download outcome, and finished
                            // / failed downloads land in the
                            // inbox once per token.
                            val batch = batchOperation
                            if (batch != null &&
                                batch.operation ==
                                SharedBatchOperationUpdate &&
                                app.id in batch.appIds
                            ) {
                                when (state) {
                                    is DownloadState
                                        .ReadyToInstall ->
                                        markBatchStatus(
                                            app.id,
                                            BatchItemStatus.DONE
                                        )
                                    is DownloadState.Failed ->
                                        markBatchStatus(
                                            app.id,
                                            BatchItemStatus.FAILED
                                        )
                                    DownloadState.Queued,
                                    is DownloadState.Downloading,
                                    DownloadState.Verifying ->
                                        if (batch.statusOf(app.id) ==
                                            SharedBatchItemStatusPending
                                        ) {
                                            markBatchStatus(
                                                app.id,
                                                BatchItemStatus
                                                    .RUNNING
                                            )
                                        }
                                    DownloadState.Idle -> Unit
                                }
                            }
                            if (settings.notifyDone &&
                                inboxNotedTokens[app.id] != token &&
                                (state is DownloadState
                                    .ReadyToInstall ||
                                    state is DownloadState.Failed)
                            ) {
                                inboxNotedTokens[app.id] = token
                                val ok = state is DownloadState
                                    .ReadyToInstall
                                val failNote = if (ok) {
                                    ""
                                } else {
                                    (state as DownloadState
                                        .Failed).reason
                                }
                                // Slim (v6.18.0): inbox write
                                // and re-read move off the
                                // main-thread callback.
                                scope.launchIoEntry {
                                    NotificationInboxStore
                                        .addDownloadDone(
                                            context, app.id,
                                            app.name, app.version,
                                            ok = ok, note = failNote
                                        )
                                    val freshInbox =
                                        NotificationInboxStore
                                            .list(context)
                                    withMainEntry { inbox = freshInbox }
                                }
                            }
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
                withNonCancellableEntry { releaseDownloadSlot() }
                if (downloadJobs[app.id] === coroutineContext[Job]) {
                    downloadJobs.removeEntry(app.id)
                }
            }
        }
        downloadJobs[app.id] = job
    }

    fun install(app: CatalogApp) {
        val state = downloads[app.id] as? DownloadState.ReadyToInstall ?: return
        if (!Downloader.canInstallDownloaderEntry(context)) {
            // Send the user to the system toggle, plainly; the
            // wording follows what actually happened (v3.0.0
            // external-jump audit: never claim 已打开 when the
            // jump failed).
            var opened = false
            try {
                context.startActivityEntry(
                    intentEntry(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        uriParseEntry("package:${context.packageName}"),
                    ).addFlagsEntry(SharedIntentFlagNewTask)
                )
                opened = true
            } catch (e: Exception) {
                AppLog.logAppLogEntry(context, "打开安装权限设置失败：${e.messageEntry()}")
            }
            downloads[app.id] = downloadFailedEntry(
                if (opened) {
                    "还没允许 TuxunOpen 安装应用。已打开系统设置，允许后回来点「待安装」。"
                } else {
                    "还没允许 TuxunOpen 安装应用，系统设置也没打开。请到系统设置里允许 TuxunOpen 安装应用，再回来点「待安装」。"
                }
            )
            return
        }
        hapticsDoubleClickEntry()
        // External-jump audit (v3.2.0): installer jump goes
        // through the guarded starter; a missing installer
        // shows plain words instead of exiting the store,
        // and the entry is marked failed so it can retry.
        try {
            context.startActivityEntry(Downloader.installIntentDownloaderEntry(context, state.file))
        } catch (e: Exception) {
            AppLog.logAppLogEntry(context, "调起安装失败：${e.messageEntry()}")
            downloads[app.id] = downloadFailedEntry(
                "调起安装失败：系统安装器没打开。" +
                    "可以再点一次「待安装」，还不行就重启手机再试。"
            )
        }
    }

    fun open(app: CatalogApp) {
        val intent = InstalledApps.launchIntentInstalledAppsEntry(context, app.packageName)
        if (intent != null) {
            Haptics.clickHapticsEntry()
            try {
                context.startActivityEntry(intent.addFlagsEntry(SharedIntentFlagNewTask))
            } catch (e: Exception) {
                AppLog.logAppLogEntry(context, "打开已装应用失败：${e.messageEntry()}")
                try {
                    toastMakeTextEntry(
                        context,
                        "打不开这个 App，可能已被卸载或停用",
                        SharedToastLengthShort,
                    ).showEntry()
                } catch (_: Exception) {
                }
            }
        } else {
            try {
                toastMakeTextEntry(
                    context,
                    "打不开这个 App，可能已被卸载或停用",
                    SharedToastLengthShort,
                ).showEntry()
            } catch (_: Exception) {
            }
        }
    }

    // non-catalog-installed (v10.378.0):
    // installed but not in the catalog;
    // an empty catalog (not loaded yet)
    // never reports everything as missing.
    fun nonCatalogInstalledApps(
    ): List<NonCatalogInstalledApp> {
        if (apps.isEmptyEntry()) {
            return emptyListEntry()
        }
        val packages =
            linkedHashSetEntry<String>(
                apps.sizeEntry() * 2
            )
        for (app in apps) {
            packages.addEntry(app.packageName)
        }
        return InstalledApps.nonCatalogInstalled(
            context, packages
        )
    }

    // non-catalog-installed (v10.378.0):
    // open by package name with the same
    // plain failure words as open(app).
    fun openPackage(packageName: String): Boolean {
        val intent = InstalledApps
            .launchIntentInstalledAppsEntry(
                context, packageName
            )
        if (intent == null) {
            return false
        }
        Haptics.clickHapticsEntry()
        return try {
            context.startActivityEntry(
                intent.addFlagsEntry(
                    SharedIntentFlagNewTask
                )
            )
            true
        } catch (e: Exception) {
            AppLog.logAppLogEntry(
                context,
                "打开已装应用失败：${e.messageEntry()}"
            )
            false
        }
    }

    fun updateSettings(next: StoreSettings) {
        settings = next
        SettingsStore.saveSettingsStoreEntry(context, next)
        Haptics.enabled = next.haptics
        hapticsTickEntry()
        // A raised concurrency limit lets queued downloads start now.
        scope.launchEntry { wakeDownloadQueue() }
    }

    internal fun exportLogFile(): File {
        val dir = fileEntry(context.cacheDir, "downloads")
            .applyEntry { if (!exists()) mkdirs() }
        val file = fileEntry(dir, "tuxunopen-log.txt")
        file.writeTextEntry(AppLog.readAppLogEntry(context))
        return file
    }
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun StoreState.appsByIdEntry(): Map<String, CatalogApp> =
    appsById()

internal inline fun StoreState.appsByNameEntry(): Map<String, CatalogApp> =
    appsByName()

internal inline fun StoreState.appsByPackageEntry(): Map<String, CatalogApp> =
    appsByPackage()

internal inline fun StoreState.appsIndexEntry(): Map<String, Int> =
    appsIndex()

internal inline fun StoreState.cancelDownloadEntry(app: CatalogApp) =
    cancelDownload(app)

internal inline fun StoreState.categoryCountsEntry(): Map<String, Int> =
    categoryCounts()

internal inline fun StoreState.categoryFeaturedAppsEntry(
        category: String,
    ): List<CatalogApp> =
    categoryFeaturedApps(category)

internal inline fun StoreState.categoryGroupEntry(
        category: String,
    ): List<CatalogApp> =
    categoryGroup(category)

internal inline fun StoreState.categorySliceEntry(
        category: String,
    ): List<CatalogApp> =
    categorySlice(category)

internal inline fun StoreState.clearBatchOperationEntry() =
    clearBatchOperation()

internal inline fun StoreState.clearBatchSelectionEntry() =
    clearBatchSelection()

internal inline fun StoreState.clearCatalogSubscriptionsEntry() =
    clearCatalogSubscriptions()

internal inline fun StoreState.clearChangeHistoryEntry() =
    clearChangeHistory()

internal inline fun StoreState.clearCompareEntry() =
    clearCompare()

internal inline fun StoreState.clearFavoritesEntry() =
    clearFavorites()

internal inline fun StoreState.clearInboxEntry(kind: InboxKind? = null): Int =
    clearInbox(kind)

internal inline fun StoreState.clearRatingNoteEntry(appId: String) =
    clearRatingNote(appId)

internal inline fun StoreState.clearRecentlyViewedEntry() =
    clearRecentlyViewed()

internal inline fun StoreState.createFavoriteGroupEntry(name: String): FavoriteGroup =
    createFavoriteGroup(name)

internal inline fun StoreState.deleteFavoriteGroupEntry(groupId: String) =
    deleteFavoriteGroup(groupId)

internal inline fun StoreState.deleteInboxEntry(entry: InboxEntry) =
    deleteInbox(entry)

internal inline fun StoreState.deleteSavedSearchEntry(id: String) =
    deleteSavedSearch(id)

// saved-search-rename (v10.336.0): plain
// (non-inline) entry, zero new inline.
internal fun StoreState.renameSavedSearchEntry(
    id: String,
    name: String,
): SavedSearch? = renameSavedSearch(id, name)

// queue-prioritize-next (v10.368.0): plain
// (non-inline) entry, zero new inline.
internal fun StoreState.prioritizeQueuedDownloadEntry(
    app: CatalogApp,
    onResult: (Int) -> Unit,
) = prioritizeQueuedDownload(app, onResult)

internal inline fun StoreState.dismissDownloadEntry(app: CatalogApp) =
    dismissDownload(app)

internal inline fun StoreState.dismissRefreshNoteEntry() =
    dismissRefreshNote()

internal inline fun StoreState.downloadEntry(app: CatalogApp) =
    download(app)

internal inline fun StoreState.exportLogFileEntry(): File =
    exportLogFile()

internal inline fun StoreState.finishOnboardingEntry() =
    finishOnboarding()

internal inline fun StoreState.groupOfEntry(app: CatalogApp): FavoriteGroup? =
    groupOf(app = app)

internal inline fun StoreState.healthyPicksEntry(
        visible: List<
            HomeSection>,
    ): Pair<List<CatalogApp>, Int> =
    healthyPicks(visible)

internal inline fun StoreState.iconUrlTotalEntry(): Int =
    iconUrlTotal()

internal inline fun StoreState.importFavoritesEntry(ids: Set<String>): Int =
    importFavorites(ids)

internal inline fun StoreState.installEntry(app: CatalogApp) =
    install(app)

internal inline fun StoreState.installedEntry(app: CatalogApp): InstalledInfo? =
    installed(app)

internal inline fun StoreState.installedPairsEntry(): List<Pair<CatalogApp, InstalledInfo>> =
    installedPairs()

internal inline fun StoreState.invertBatchSelectionEntry(ids: Collection<String>) =
    invertBatchSelection(ids)

internal inline fun StoreState.isCatalogSubscribedEntry(
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean =
    isCatalogSubscribed(kind, value)

internal inline fun StoreState.licenseCountsEntry(): Map<String, Int> =
    licenseCounts()

internal inline fun StoreState.markBatchStatusEntry(appId: String, status: BatchItemStatus) =
    markBatchStatus(appId, status)

internal inline fun StoreState.markInboxReadEntry(entry: InboxEntry) =
    markInboxRead(entry)

// inbox-row-toggle-read (v10.319.0): plain
// (non-inline) entry, zero new inline.
internal fun StoreState.toggleInboxReadEntry(
    entry: InboxEntry,
): Boolean = toggleInboxRead(entry)

internal inline fun StoreState.markSavedSearchUsedEntry(id: String) =
    markSavedSearchUsed(id)

internal inline fun StoreState.markViewedEntry(app: CatalogApp) =
    markViewed(app)

internal inline fun StoreState.mergeSubscriptionsEntry(ids: Collection<String>): Int =
    mergeSubscriptions(ids)

internal inline fun StoreState.moveFavoriteToGroupEntry(app: CatalogApp, groupId: String?) =
    moveFavoriteToGroup(app, groupId)

internal inline fun StoreState.moveHomeSectionEntry(
        section: HomeSection,
        delta: Int,
    ) =
    moveHomeSection(section, delta)

internal inline fun StoreState.openEntry(app: CatalogApp) =
    open(app)

internal inline fun StoreState.pauseAllDownloadsEntry(): Int =
    pauseAllDownloads()

internal inline fun StoreState.pendingUpdateAppsEntry(): List<CatalogApp> =
    pendingUpdateApps()

internal inline fun StoreState.popularAppsEntry(): List<CatalogApp> =
    popularApps()

internal inline fun StoreState.ratingNoteOfEntry(
        app: CatalogApp,
    ): PersonalAppNote? =
    ratingNoteOf(app)

internal inline fun StoreState.refreshEntry(silent: Boolean = false) =
    refresh(silent)

internal inline fun StoreState.refreshBatchEntry() =
    refreshBatch()

internal inline fun StoreState.refreshCatalogSubscriptionsEntry() =
    refreshCatalogSubscriptions()

internal inline fun StoreState.refreshChangeHistoryEntry() =
    refreshChangeHistory()

internal inline fun StoreState.refreshFavoriteGroupsEntry() =
    refreshFavoriteGroups()

internal inline fun StoreState.refreshFavoritesEntry() =
    refreshFavorites()

internal inline fun StoreState.refreshHomeLayoutEntry() =
    refreshHomeLayout()

internal inline fun StoreState.refreshIfStaleEntry() =
    refreshIfStale()

internal inline fun StoreState.refreshInboxEntry() =
    refreshInbox()

internal inline fun StoreState.refreshInstalledEntry() =
    refreshInstalled()

internal inline fun StoreState.refreshRatingNotesEntry() =
    refreshRatingNotes()

internal inline fun StoreState.refreshSavedSearchesEntry() =
    refreshSavedSearches()

internal inline fun StoreState.reloadLocalCatalogEntry() =
    reloadLocalCatalog()

internal inline fun StoreState.renameFavoriteGroupEntry(groupId: String, name: String) =
    renameFavoriteGroup(groupId, name)

internal inline fun StoreState.reopenOnboardingEntry() =
    reopenOnboarding()

internal inline fun StoreState.resetHomeLayoutEntry() =
    resetHomeLayout()

internal inline fun StoreState.resumePausedDownloadsEntry(): Int =
    resumePausedDownloads()

internal inline fun StoreState.runPreloadNowEntry() =
    runPreloadNow()

internal inline fun StoreState.saveRatingNoteEntry(
        app: CatalogApp,
        stars: Int,
        note: String,
    ): String? =
    saveRatingNote(app, stars, note)

internal inline fun StoreState.saveSearchConditionEntry(
        name: String,
        query: String,
        filter: CatalogSearchFilter,
        favoritesOnly: Boolean,
        category: String?,
        sort: String?,
        pinned: Boolean,
    ): SavedSearch =
    saveSearchCondition(name, query, filter, favoritesOnly, category, sort, pinned)

internal inline fun StoreState.selectBatchAllEntry(ids: Collection<String>) =
    selectBatchAll(ids)

internal inline fun StoreState.setAutoUpdateChargingOnlyEntry(value: Boolean) =
    setAutoUpdateChargingOnly(value)

internal inline fun StoreState.setAutoUpdateEnabledEntry(value: Boolean) =
    setAutoUpdateEnabled(value)

internal inline fun StoreState.setAutoUpdateWifiOnlyEntry(value: Boolean) =
    setAutoUpdateWifiOnly(value)

internal inline fun StoreState.setAutoUpdateWindowEntry(startHour: Int, endHour: Int) =
    setAutoUpdateWindow(startHour, endHour)

internal inline fun StoreState.setCatalogSubscriptionNotifyUpdatesEntry(
        sub: CatalogSubscription,
        value: Boolean,
    ) =
    setCatalogSubscriptionNotifyUpdates(sub, value)

internal inline fun StoreState.setFavoriteTagsEntry(app: CatalogApp, tags: Collection<String>) =
    setFavoriteTags(app, tags)

// favorite-tag-rename (v10.338.0): plain
// (non-inline) entry, zero new inline.
internal fun StoreState.renameFavoriteTagEntry(
    oldTag: String,
    newTag: String,
): Int = renameFavoriteTag(oldTag, newTag)

// favorite-tag-delete (v10.379.0): plain
// (non-inline) entry, zero new inline.
internal fun StoreState.deleteFavoriteTagEntry(
    tag: String,
): Int = deleteFavoriteTag(tag)

// favorites-ungrouped-move-all (v10.381.0):
// plain (non-inline) entry, zero new inline.
internal fun StoreState.moveUngroupedFavoritesEntry(
    ids: List<String>,
    groupId: String,
): Int = moveUngroupedFavorites(ids, groupId)

internal inline fun StoreState.setIgnoredEntry(ids: Set<String>) =
    setIgnored(ids)

internal inline fun StoreState.startEntry() =
    start()

internal inline fun StoreState.startBatchEntry(
        operation: BatchOperation,
        appIds: List<String>,
    ): BatchOperationState =
    startBatch(operation, appIds)

internal inline fun StoreState.tagsOfEntry(app: CatalogApp): List<String> =
    tagsOf(app)

internal inline fun StoreState.toggleBatchSelectionEntry(app: CatalogApp) =
    toggleBatchSelection(app)

internal inline fun StoreState.toggleCatalogSubscriptionEntry(
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean =
    toggleCatalogSubscription(kind, value)

internal inline fun StoreState.toggleCompareEntry(app: CatalogApp) =
    toggleCompare(app)

internal inline fun StoreState.toggleFavoriteEntry(app: CatalogApp) =
    toggleFavorite(app)

internal inline fun StoreState.toggleHomeSectionEntry(
        section: HomeSection,
    ) =
    toggleHomeSection(section)

internal inline fun StoreState.toggleIgnoredEntry(app: CatalogApp) =
    toggleIgnored(app)

internal inline fun StoreState.toggleSavedSearchPinEntry(id: String) =
    toggleSavedSearchPin(id)

internal inline fun StoreState.toggleSubscriptionEntry(app: CatalogApp) =
    toggleSubscription(app)

internal inline fun StoreState.updateAmoledDarkEntry(value: Boolean) =
    updateAmoledDark(value)

internal inline fun StoreState.updateAutoCleanAfterDownloadEntry(value: Boolean) =
    updateAutoCleanAfterDownload(value)

internal inline fun StoreState.updateAutoInstallEntry(value: Boolean) =
    updateAutoInstall(value)

internal fun StoreState.updateCatalogSourceEntry(source: CatalogSource) =
    updateCatalogSource(source)

internal inline fun StoreState.updateCountEntry(): Int =
    updateCount()

internal inline fun StoreState.updateDownloadPlanEntry(plan: DownloadPlan) =
    updateDownloadPlan(plan)

internal inline fun StoreState.updateDownloadRetryEntry(count: Int, backoffSeconds: Int) =
    updateDownloadRetry(count, backoffSeconds)

internal inline fun StoreState.updateFontScaleLevelEntry(level: Int) =
    updateFontScaleLevel(level)

internal inline fun StoreState.updateImagePreloadCountEntry(count: Int) =
    updateImagePreloadCount(count)

internal inline fun StoreState.updateImagePreloadPolicyEntry(policy: ImagePreloadPolicy) =
    updateImagePreloadPolicy(policy)

internal inline fun StoreState.updateOfflineModeEntry(value: Boolean) =
    updateOfflineMode(value)

internal inline fun StoreState.updateOfflineRetentionDaysEntry(days: Int) =
    updateOfflineRetentionDays(days)

internal inline fun StoreState.updatePreloadNoteEntry(note: String?) =
    updatePreloadNote(note)

internal inline fun StoreState.updatePreloadScreenshotsEntry(value: Boolean) =
    updatePreloadScreenshots(value)

internal inline fun StoreState.updateSettingsEntry(next: StoreSettings) =
    updateSettings(next)

internal inline fun StoreState.updateSpeedLimitKbpsEntry(kbps: Int) =
    updateSpeedLimitKbps(kbps)

internal inline fun StoreState.updateUpdateNotifyEntry(value: Boolean) =
    updateUpdateNotify(value)

internal inline fun StoreState.updatesListEntry(): List<CatalogApp> =
    updatesList()

internal inline fun StoreState.updatesPartitionEntry(): List<List<CatalogApp>> =
    updatesPartition()
