@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.activity.result.ActivityResultLauncher
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.InboxEntry

import com.tuxunopen.android.data.cleanIconsStorageManagerEntry
import com.tuxunopen.android.data.countCachedIconsIconPreloaderEntry
import com.tuxunopen.android.data.iconCacheBytesStorageManagerEntry
import com.tuxunopen.android.data.policySummaryIconPreloaderEntry
import com.tuxunopen.android.data.pruneBatchSelectionStoreEntry
import com.tuxunopen.android.data.summarizeInstalledListExportEntry

import com.tuxunopen.android.data.hasUpdateEntry

import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.inboxToggleButtonText
import com.tuxunopen.android.data.inboxCapText
import com.tuxunopen.android.data.inboxUnreadKindsText
import com.tuxunopen.android.data.inboxMarkKindReadButtonText
import com.tuxunopen.android.data.inboxMarkKindReadFeedbackText
import com.tuxunopen.android.data.inboxToggleFeedbackText
import com.tuxunopen.android.data.inboxToggleFailedText
import com.tuxunopen.android.data.inboxUpdateButtonText
import com.tuxunopen.android.data.inboxUpdateFeedbackText
import com.tuxunopen.android.data.inboxInstallFeedbackText
import com.tuxunopen.android.data.inboxDownloadButtonText
import com.tuxunopen.android.data.inboxDownloadFeedbackText
import com.tuxunopen.android.data.inboxRowOpenHintText
import com.tuxunopen.android.data.batchFavoriteButtonText
import com.tuxunopen.android.data.batchFavoriteFeedbackText
import com.tuxunopen.android.data.batchSelectedSizeText
import com.tuxunopen.android.data.batchUnfavoriteButtonText
import com.tuxunopen.android.data.batchUnfavoriteConfirmTitleText
import com.tuxunopen.android.data.batchUnfavoriteConfirmText
import com.tuxunopen.android.data.batchUnfavoriteConfirmButtonText
import com.tuxunopen.android.data.batchUnfavoriteFeedbackText
import com.tuxunopen.android.data.batchGroupButtonText
import com.tuxunopen.android.data.batchGroupDialogText
import com.tuxunopen.android.data.batchGroupRowText
import com.tuxunopen.android.data.favoriteGroupCapText
import com.tuxunopen.android.data.batchGroupFeedbackText
import com.tuxunopen.android.data.batchTagButtonText
import com.tuxunopen.android.data.batchTagDialogText
import com.tuxunopen.android.data.batchTagRowText
import com.tuxunopen.android.data.batchTagFeedbackText
import com.tuxunopen.android.data.batchSubscribeButtonText
import com.tuxunopen.android.data.batchSubscribeFeedbackText
import com.tuxunopen.android.data.batchUnsubscribeButtonText
import com.tuxunopen.android.data.batchUnsubscribeConfirmTitleText
import com.tuxunopen.android.data.batchUnsubscribeConfirmText
import com.tuxunopen.android.data.batchUnsubscribeConfirmButtonText
import com.tuxunopen.android.data.batchUnsubscribeFeedbackText
import com.tuxunopen.android.data.batchIgnoreButtonText
import com.tuxunopen.android.data.batchIgnoreDialogText
import com.tuxunopen.android.data.batchIgnoreFeedbackText
import com.tuxunopen.android.data.batchUnignoreButtonText
import com.tuxunopen.android.data.batchUnignoreFeedbackText
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.linkedHashSetEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.hashSetEntry
import com.tuxunopen.android.data.illegalStateEntry
import com.tuxunopen.android.data.intentEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.SharedBatchItemStatusDone
import com.tuxunopen.android.data.SharedBatchItemStatusFailed
import com.tuxunopen.android.data.SharedBatchItemStatusRunning
import com.tuxunopen.android.data.SharedBatchItemStatusSkipped
import com.tuxunopen.android.data.SharedBatchOperationUpdate
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.mutableStateEntry

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.tuxunopen.android.data.BatchItemStatus
import com.tuxunopen.android.data.BatchOperation
import com.tuxunopen.android.data.BatchSelectionStore
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.dropEntry
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.IconPreloader
import com.tuxunopen.android.data.ImagePreloadPolicy
import com.tuxunopen.android.data.InboxKind
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.InstalledListExport
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.imagePreloadCountPresets
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry

/**
 * v1.5.0 screens: batch management for installed apps,
 * the unified notification inbox, and the image-preload
 * performance settings. (Slim v6.24.0: the detail-page
 * permission/version/size cards were long unmounted and
 * their whole chain is deleted.) Batch selection and
 * operation state, the inbox, the installed-list export and
 * the preload policy all live in the data layer
 * (BatchSelectionStore / BatchOperationStore /
 * NotificationInboxStore / InstalledListExport /
 * IconPreloader); this file only renders and wires them.
 * Every page scrolls to the bottom, long text wraps, and
 * every control acts on real state.
 */

// ---------------------------------------------------------------------
// Batch management: update / uninstall / export installed apps
// ---------------------------------------------------------------------

// Perf (v10.2.0): constant filter names hoisted
// out of composition; contents and order unchanged.
private val BATCH_FILTERS = listOfEntry(
    "全部", "有更新", "已最新"
)

@Composable
internal fun BatchManageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val context = appContextEntry()
    val clipboard = androidx.compose.ui.platform
        .LocalClipboardManager.current
    var filter by rememberSaveableEntry { mutableStateEntry("全部") }
    var batchQuery by rememberSaveableEmptyStringStateEntry()
    var feedback by rememberNullState<String>()
    var showUpdateConfirm by rememberFalseStateEntry()
    var showUninstallConfirm by rememberFalseStateEntry()
    // batch-unfavorite (v10.329.0)
    var showUnfavoriteConfirm by rememberFalseStateEntry()
    // batch-ignore (v10.345.0)
    var showIgnoreConfirm by rememberFalseStateEntry()
    // batch-unsubscribe (v10.384.0)
    var showUnsubscribeConfirm by rememberFalseStateEntry()
    // batch-group-move (v10.331.0)
    var showGroupMove by rememberFalseStateEntry()
    var groupNameText by rememberSaveableEmptyStringStateEntry()
    var groupError by rememberNullState<String>()
    // batch-tag (v10.335.0)
    var showBatchTag by rememberFalseStateEntry()
    var batchTagText by rememberSaveableEmptyStringStateEntry()
    var batchTagError by rememberNullState<String>()
    var showExport by rememberFalseStateEntry()
    // Slim (v6.14.0): operation progress rows scanned the
    // whole catalog per id on every progress tick.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsByIdEntry()

    // Slim (v5.5.0): filter+sort re-ran over the whole
    // catalog on every recomposition; cache it. The list
    // defaults to first 15; select-all still covers all.
    var showAllBatch by rememberFalseStateEntry(filter)
    // Hardening (v6.41.0): the installed list and the
    // installed-info table used to be two separate
    // installed() sweeps, the second force-unwrapped
    // with !! — an uninstall/refresh between the two
    // crashed the batch page. One snapshot pass now:
    // installed() runs once per app, the lowercase sort
    // key is computed in the same pass (v6.12.0), and
    // both views derive from the same pairs. Order
    // unchanged.
    // Perf (v10.12.0): central cache; entering the
    // batch page re-swept installed() over the
    // whole catalog every time. Same pairs, same
    // order.
    val installedPairs = state.installedPairsEntry()
    val installedApps = rememberEntry(installedPairs) {
        // Perf (v10.25.0): re-entry caches keyed
        // by the installed-pairs identity (and
        // filter/selection below); same lists.
        batchInstalledAppsCached(installedPairs) ?: runEntry {
        // Perf (v6.65.0): map copied the apps;
        // collect directly. Same apps, same order.
        val out = arrayListEntry<CatalogApp>(
            installedPairs.sizeEntry()
        )
        for (pair in installedPairs) out.addEntry(pair.firstEntry())
        batchInstalledAppsStore(installedPairs, out)
        out
        }
    }
    val installedById = rememberEntry(installedPairs) {
        batchInstalledByIdCached(installedPairs) ?: runEntry {
        // Perf (v6.65.0): toMap lambda pass; fill the
        // table directly (later duplicate still wins).
        val out = LinkedHashMap<
            CatalogApp, InstalledInfo>()
        for (pair in installedPairs) {
            out[pair.firstEntry()] = pair.secondEntry()
        }
        batchInstalledByIdStore(installedPairs, out)
        out
        }
    }
    // Slim (v6.6.0): updatable() used to look installed()
    // up again on every call, and the visible / selected /
    // selected-updatable filters plus the summary count
    // re-ran uncached on every recomposition. One
    // remembered updatable id set (from the already-cached
    // installed table) and one remembered partition pass
    // now serve all of them; order and wording unchanged.
    val updatableIds = rememberEntry(installedById) {
        batchUpdatableCached(installedById) ?: runEntry {
        val ids = hashSetEntry<String>(installedById.sizeEntry() * 2)
        for ((app, info) in installedById) {
            if (!app.isExternal && hasUpdateEntry(app, info)) {
                ids.addEntry(app.id)
            }
        }
        batchUpdatableStore(installedById, ids)
        ids
        }
    }
    fun updatable(app: CatalogApp): Boolean =
        app.id in updatableIds
    val batchLists = rememberEntry(
        installedApps, updatableIds, filter,
        state.batchSelection,
    ) {
        batchListsCached(
            installedApps, updatableIds, filter,
            state.batchSelection,
        ) ?: runEntry {
        val visible = arrayListEntry<CatalogApp>(installedApps.sizeEntry())
        val selected = arrayListEntry<CatalogApp>(installedApps.sizeEntry())
        val selectedUpdatable =
            arrayListEntry<CatalogApp>(installedApps.sizeEntry())
        for (app in installedApps) {
            val canUpdate = app.id in updatableIds
            val shown = when (filter) {
                "有更新" -> canUpdate
                "已最新" -> !canUpdate
                else -> true
            }
            if (shown) visible.addEntry(app)
            if (app.id in state.batchSelection) {
                selected.addEntry(app)
                if (canUpdate) selectedUpdatable.addEntry(app)
            }
        }
        val builtLists =
            tripleEntry(visible, selected, selectedUpdatable)
        batchListsStore(
            installedApps, updatableIds, filter,
            state.batchSelection, builtLists
        )
        builtLists
        }
    }
    // batch-search (v10.290.0): the batch list can
    // be searched by name/author/package, stacked
    // on the all/update/latest filter; select-all
    // and invert act on this same visible list,
    // while selected counts stay on the full pick.
    val visible = rememberEntry(batchLists, batchQuery) {
        val q = batchQuery.trimEntry()
        if (q.isEmptyEntry()) {
            batchLists.firstEntry()
        } else {
            val out = arrayListEntry<CatalogApp>(
                batchLists.firstEntry().sizeEntry()
            )
            for (app in batchLists.firstEntry()) {
                if (app.name.containsEntry(q, ignoreCase = true) ||
                    app.author.containsEntry(q, ignoreCase = true) ||
                    app.packageName.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
    }
    val selected = batchLists.secondEntry()
    val selectedUpdatable = batchLists.third
    // batch-selected-size (v10.436.0):
    // picked base-APK total from the
    // same installedById snapshot the
    // rows read; no recorded size is
    // counted apart, never as zero.
    var selectedKnownBytes = 0L
    var selectedUnknownSizeCount = 0
    for (app in selected) {
        val bytes = installedById[app]?.apkBytes ?: 0L
        if (bytes > 0L) {
            selectedKnownBytes += bytes
        } else {
            selectedUnknownSizeCount++
        }
    }
    // batch-favorite (v10.322.0): picked apps not
    // favorited yet, from the same selected list;
    // already-favorited + this = picked total.
    var selectedNewFavoriteCount = 0
    for (app in selected) {
        if (app.id !in state.favorites) {
            selectedNewFavoriteCount++
        }
    }
    // batch-unfavorite (v10.329.0): picked
    // apps already favorited, same selected
    // list; this + not-favorited = picked.
    val selectedFavoriteCount =
        selected.sizeEntry() - selectedNewFavoriteCount
    // batch-subscribe (v10.340.0): picked
    // apps without update reminders yet,
    // same selected list; already-on +
    // this = picked total.
    var selectedNewSubscribeCount = 0
    for (app in selected) {
        if (app.id !in state.subscriptions) {
            selectedNewSubscribeCount++
        }
    }
    // batch-unsubscribe (v10.384.0): picked
    // apps with reminders on, same selected
    // list; on + not-on = picked total.
    val selectedOnSubscribeCount =
        selected.sizeEntry() -
            selectedNewSubscribeCount
    // batch-ignore (v10.345.0): picked apps
    // with an in-store update not yet
    // ignored, from the same
    // selectedUpdatable list; target +
    // already ignored + no in-store update
    // = picked total.
    var selectedIgnoreTargetCount = 0
    for (app in selectedUpdatable) {
        if (app.id !in state.ignoredUpdates) {
            selectedIgnoreTargetCount++
        }
    }
    val selectedAlreadyIgnoredCount =
        selectedUpdatable.sizeEntry() -
            selectedIgnoreTargetCount
    // batch-unignore (v10.451.0): picked
    // apps currently ignored, from the
    // same selected list the button acts
    // on; ignored + not ignored = picked
    // total, whatever their update state.
    var selectedIgnoredCount = 0
    for (app in selected) {
        if (app.id in state.ignoredUpdates) {
            selectedIgnoredCount++
        }
    }
    // batch-tag (v10.335.0): tag every picked
    // app with one tag. Buckets from the same
    // selected list: newly tagged + already
    // had it + already at the 12-tag cap =
    // picked total. Full picks are excluded
    // before the merge so the cap never
    // silently swallows the new tag or
    // squeezes an old one out. Picks that
    // get (or already have) the tag but were
    // not favorited auto-favorite, same road
    // as group move, so the tag is visible
    // in favorites right away.
    fun applyBatchTag(tag: String) {
        var addedCount = 0
        var alreadyCount = 0
        var fullCount = 0
        var newFavoriteCount = 0
        val incoming =
            linkedHashMapEntry<String, List<String>>(
                selected.sizeEntry() * 2 + 2
            )
        val toFavorite =
            linkedHashSetEntry<String>(
                selected.sizeEntry() * 2 + 2
            )
        for (app in selected) {
            val tags = state.tagsOfEntry(app)
            if (tag in tags) {
                alreadyCount++
                if (app.id !in state.favorites) {
                    newFavoriteCount++
                    toFavorite.addEntry(app.id)
                }
            } else if (tags.sizeEntry() >= 12) {
                fullCount++
            } else {
                addedCount++
                incoming[app.id] = listOfEntry(tag)
                if (app.id !in state.favorites) {
                    newFavoriteCount++
                    toFavorite.addEntry(app.id)
                }
            }
        }
        state.mergeFavoriteTags(incoming)
        if (toFavorite.isNotEmptyEntry()) {
            state.importFavoritesEntry(toFavorite)
        }
        feedback = batchTagFeedbackText(
            tag,
            addedCount,
            alreadyCount,
            fullCount,
            newFavoriteCount,
        )
        showBatchTag = false
        batchTagError = null
        hapticsTickEntry()
    }
    val operation = state.batchOperation

    // Drop stale picks (uninstalled / left the catalog) once,
    // so the persisted selection never points at ghosts.
    launchedEffectEntry(installedApps.sizeEntry()) {
        // Perf (v6.65.0): map + toSet copied twice;
        // fill the id set directly.
        val installedIds =
            linkedHashSetEntry<String>(installedApps.sizeEntry() * 2)
        for (app in installedApps) {
            installedIds.addEntry(app.id)
        }
        val pruned = BatchSelectionStore.pruneBatchSelectionStoreEntry(
            context, installedIds
        )
        if (pruned > 0) state.refreshBatchEntry()
    }

    // Batch uninstall queue: Android confirms one app at a
    // time; each return records done/skipped from reality
    // (still installed = the user cancelled that one) and
    // launches the next.
    var uninstallQueue by rememberEntry {
        mutableStateEntry<List<CatalogApp>>(emptyListEntry())
    }
    var uninstallLauncher:
        ActivityResultLauncher<Intent>? =
        null
    uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val finished = uninstallQueue.firstDirectOrNull()
        val rest = uninstallQueue.dropEntry(1)
        uninstallQueue = rest
        state.refreshInstalledEntry()
        if (finished != null) {
            val stillThere = state.installedEntry(finished) != null
            state.markBatchStatusEntry(
                finished.id,
                if (stillThere) {
                    SharedBatchItemStatusSkipped
                } else {
                    SharedBatchItemStatusDone
                }
            )
        }
        val next = rest.firstDirectOrNull()
        if (next != null) {
            state.markBatchStatusEntry(
                next.id, SharedBatchItemStatusRunning
            )
            try {
                val intent = uninstallIntentOrNullEntry(next.packageName)
                    ?: throw illegalStateEntry("bad package")
                uninstallLauncher?.launch(intent)
            } catch (_: Exception) {
                state.markBatchStatusEntry(
                    next.id, SharedBatchItemStatusFailed
                )
                uninstallQueue = emptyListEntry()
                feedback = "调不起系统卸载界面，批量卸载停下了。" +
                    "剩下的可以逐个在已装清单里卸。"
            }
        } else if (finished != null) {
            feedback = "批量卸载处理完了。结果记在上面的" +
                "操作记录里，跳过的就是你在系统界面取消的。"
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("批量管理", onBack)
        if (installedApps.isEmptyEntry()) {
            EmptyStateEntry(
                icon = IconApps,
                title = "还没装目录里的 App",
                subtitle = "装了之后能在这里批量更新、" +
                    "批量卸载，或者导出一份已装清单。"
            )
            return@AppColumnFillMaxSize
        }
        AppPageList16 {
            itemEntry(key = "batch-summary", contentType = "batch-summary") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            "已装 ${installedApps.sizeEntry()} 个，" +
                                "其中 ${updatableIds.sizeEntry()} 个有新版。" +
                                "已勾选 ${selected.sizeEntry()} 个" +
                                if (selectedUpdatable.isNotEmptyEntry()) {
                                    "，里面 ${selectedUpdatable.sizeEntry()} 个能更新。"
                                } else {
                                    "。"
                                }
                        )
                        if (selected.isNotEmptyEntry()) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                batchSelectedSizeText(
                                    selectedKnownBytes,
                                    selectedUnknownSizeCount,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerH10Entry()
                        AppFlowRowFillSpaced8 {
                            for (name in BATCH_FILTERS) {
                                AppFilterChipEntry(
                                    selected = filter == name,
                                    onClick = {
                                        filter = name
                                        hapticsTickEntry()
                                    },
                                    label = { AppPlainTextEntry(name) }, border = appFilterChipBorderEntry(true, filter == name)
                                )
                            }
                            AppFilterChipEntry(
                                selected = false,
                                onClick = {
                                    state.selectBatchAllEntry(
                                        // Perf (v6.66.0):
                                        // map copied; collect
                                        // ids directly.
                                        runEntry {
                                            val out =
                                                arrayListEntry<String>(
                                                    visible.sizeEntry()
                                                )
                                            for (app in visible) {
                                                out.addEntry(app.id)
                                            }
                                            out
                                        }
                                    )
                                    feedback = "已全选当前" +
                                        "列表的 ${visible.sizeEntry()} 个。"
                                },
                                label = { AppPlainTextEntry("全选当前列表") }, border = appFilterChipBorderEntry(true, false)
                            )
                            AppFilterChipEntry(
                                selected = false,
                                onClick = {
                                    state.invertBatchSelectionEntry(
                                        runEntry {
                                            val out =
                                                arrayListEntry<String>(
                                                    visible.sizeEntry()
                                                )
                                            for (app in visible) {
                                                out.addEntry(app.id)
                                            }
                                            out
                                        }
                                    )
                                    feedback = "已反选当前列表。"
                                },
                                label = { AppPlainTextEntry("反选") }, border = appFilterChipBorderEntry(true, false)
                            )
                            if (selected.isNotEmptyEntry()) {
                                AppFilterChipEntry(
                                    selected = false,
                                    onClick = {
                                        state.clearBatchSelectionEntry()
                                        feedback = "勾选已清空。"
                                    },
                                    label = { AppPlainTextEntry("清空勾选") }, border = appFilterChipBorderEntry(true, false)
                                )
                            }
                        }
                        SpacerH12Entry()
                        AppFlowRowFillSpaced8 {
                            AppButtonEntry(
                                onClick = {
                                    showUpdateConfirm = true
                                },
                                enabled =
                                    selectedUpdatable.isNotEmptyEntry(),
                            ) {
                                AppIconEntry(
                                    IconSystemUpdate
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    "批量更新（" +
                                        selectedUpdatable.sizeEntry() + "）"
                                )
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showUninstallConfirm = true
                                },
                                enabled = selected.isNotEmptyEntry(), borderEnabled = selected.isNotEmptyEntry(),
                            ) {
                                AppIconEntry(
                                    IconDelete
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    "批量卸载（" +
                                        selected.sizeEntry() + "）"
                                )
                            }
                            AppOutlinedButtonEntry(
                                onClick = { showExport = true },
                            ) {
                                AppIconEntry(
                                    IconShare
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry("导出清单")
                            }
                            // batch-favorite
                            // (v10.322.0): favorite
                            // every picked app that
                            // is not favorited yet;
                            // already-favorited
                            // picks stay untouched
                            // and the selection is
                            // kept for update/export.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    val pickedIds =
                                        linkedHashSetEntry<String>(
                                            selected.sizeEntry() * 2
                                        )
                                    for (app in selected) {
                                        pickedIds.addEntry(app.id)
                                    }
                                    val addedCount =
                                        state.importFavoritesEntry(
                                            pickedIds
                                        )
                                    feedback =
                                        batchFavoriteFeedbackText(
                                            addedCount,
                                            selected.sizeEntry() -
                                                addedCount,
                                        )
                                },
                                enabled =
                                    selectedNewFavoriteCount > 0,
                                borderEnabled =
                                    selectedNewFavoriteCount > 0,
                            ) {
                                AppIconEntry(
                                    IconFavorite
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchFavoriteButtonText(
                                        selected.sizeEntry(),
                                        selectedNewFavoriteCount,
                                    )
                                )
                            }
                            // batch-unfavorite
                            // (v10.329.0): un-favorite
                            // every picked app that
                            // is favorited, after a
                            // confirm with counts;
                            // not-favorited picks
                            // stay untouched and
                            // the selection is kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showUnfavoriteConfirm = true
                                },
                                enabled =
                                    selectedFavoriteCount > 0,
                                borderEnabled =
                                    selectedFavoriteCount > 0,
                            ) {
                                AppIconEntry(
                                    IconFavorite
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchUnfavoriteButtonText(
                                        selected.sizeEntry(),
                                        selectedFavoriteCount,
                                    )
                                )
                            }
                            // batch-group-move
                            // (v10.331.0): put every
                            // picked app into one
                            // favorite group (or a
                            // new group) in one go;
                            // not-favorited picks
                            // auto-favorite on move,
                            // selection is kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showGroupMove = true
                                },
                                enabled =
                                    selected.isNotEmptyEntry(),
                                borderEnabled =
                                    selected.isNotEmptyEntry(),
                            ) {
                                AppIconEntry(
                                    IconFolder
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchGroupButtonText(
                                        selected.sizeEntry(),
                                    )
                                )
                            }
                            // batch-tag
                            // (v10.335.0): tag
                            // every picked app
                            // with one tag in
                            // one go; not-
                            // favorited picks
                            // auto-favorite,
                            // selection is kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showBatchTag = true
                                },
                                enabled =
                                    selected.isNotEmptyEntry(),
                                borderEnabled =
                                    selected.isNotEmptyEntry(),
                            ) {
                                AppIconEntry(
                                    IconBookmark
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchTagButtonText(
                                        selected.sizeEntry(),
                                    )
                                )
                            }
                            // batch-subscribe
                            // (v10.340.0): turn
                            // update reminders on
                            // for every picked app
                            // that has none yet;
                            // already-on picks
                            // stay untouched and
                            // the selection is
                            // kept for update /
                            // export.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    val addedCount =
                                        state.subscribeApps(
                                            selected,
                                        )
                                    feedback =
                                        batchSubscribeFeedbackText(
                                            addedCount,
                                            selected.sizeEntry() -
                                                addedCount,
                                        )
                                    hapticsTickEntry()
                                },
                                enabled =
                                    selectedNewSubscribeCount > 0,
                                borderEnabled =
                                    selectedNewSubscribeCount > 0,
                            ) {
                                AppIconEntry(
                                    IconNotifications
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchSubscribeButtonText(
                                        selected.sizeEntry(),
                                        selectedNewSubscribeCount,
                                    )
                                )
                            }
                            // batch-unsubscribe
                            // (v10.384.0): turn
                            // update reminders off
                            // for every picked app
                            // that has one on,
                            // after a confirm with
                            // counts; not-on picks
                            // stay untouched and
                            // the selection is
                            // kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showUnsubscribeConfirm =
                                        true
                                    hapticsTickEntry()
                                },
                                enabled =
                                    selectedOnSubscribeCount > 0,
                                borderEnabled =
                                    selectedOnSubscribeCount > 0,
                            ) {
                                AppIconEntry(
                                    IconNotificationsOff
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchUnsubscribeButtonText(
                                        selected.sizeEntry(),
                                        selectedOnSubscribeCount,
                                    )
                                )
                            }
                            // batch-ignore
                            // (v10.345.0): make
                            // only the picked
                            // apps with an
                            // in-store update
                            // skip it; already
                            // ignored and
                            // no-update picks
                            // stay untouched,
                            // selection kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showIgnoreConfirm =
                                        true
                                    hapticsTickEntry()
                                },
                                enabled =
                                    selectedIgnoreTargetCount > 0,
                                borderEnabled =
                                    selectedIgnoreTargetCount > 0,
                            ) {
                                AppIconEntry(
                                    IconNotificationsOff
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchIgnoreButtonText(
                                        selected.sizeEntry(),
                                        selectedIgnoreTargetCount,
                                    )
                                )
                            }
                            // batch-unignore
                            // (v10.451.0): restore
                            // reminders for the
                            // picked apps that are
                            // currently ignored;
                            // restoring is turning
                            // a reminder back on,
                            // so like batch-
                            // subscribe it runs
                            // directly with a
                            // feedback line, and
                            // the selection is
                            // kept.
                            AppOutlinedButtonEntry(
                                onClick = {
                                    val restoredCount =
                                        state.unignoreApps(
                                            selected,
                                        )
                                    feedback =
                                        batchUnignoreFeedbackText(
                                            restoredCount,
                                            selected.sizeEntry() -
                                                selectedIgnoredCount,
                                        )
                                    hapticsTickEntry()
                                },
                                enabled =
                                    selectedIgnoredCount > 0,
                                borderEnabled =
                                    selectedIgnoredCount > 0,
                            ) {
                                AppIconEntry(
                                    IconNotifications
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    batchUnignoreButtonText(
                                        selected.sizeEntry(),
                                        selectedIgnoredCount,
                                    )
                                )
                            }
                        }
                        AppFadeVisibilityEntry(feedback != null) {
                            AppBodySemiBoldTextEntry(
                                feedback ?: "",
                                color = appPrimaryColorEntry(),
                                modifier = Modifier
                                    .thenEntry(SharedPaddingTop10)
                            )
                        }
                    }
                }
            }
            itemEntry(key = "batch-search", contentType = "batch-search") {
                AppOutlinedTextFieldEntry(
                    value = batchQuery,
                    onValueChange = {
                        batchQuery = it.takeEntry(100)
                    },
                    modifier = SharedFillMaxWidth,
                    placeholder = {
                        AppPlainTextEntry("在批量管理里搜名称、作者或包名")
                    },
                    leadingIcon = { AppIconEntry(IconSearch) },
                    trailingIcon = if (batchQuery.isNotEmptyEntry()) {
                        {
                            AppIconButtonEntry(
                                onClick = {
                                    batchQuery = ""
                                    hapticsTickEntry()
                                }
                            ) {
                                AppDescribedIconEntry(
                                    IconClose,
                                    contentDescription = "清空搜索"
                                )
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    shape = appExtraLargeShapeEntry()
                )
            }
            if (batchQuery.trimEntry().isNotEmptyEntry()) {
                itemEntry(key = "batch-found", contentType = "batch-found") {
                    AppBodyTextEntry(
                        "找到 " + visible.sizeEntry() + " 个",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            if (operation != null) {
                itemEntry(key = "batch-operation", contentType = "batch-operation") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppCenterRowEntry(
                            ) {
                                AppIconEntry(
                                    IconHistory,
                                    tint = appPrimaryColorEntry()
                                )
                                SpacerW8Entry()
                                AppTitleSemiBoldTextEntry(
                                    "最近一次批量操作",
                                    modifier = sharedWeightEntry(1f)
                                )
                                AppSmallTextEntry(
                                    formatDateTimeEntry(
                                        operation.startedAtMillis,
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            SpacerH6Entry()
                            AppTextEntry(
                                operation.summaryText(),
                                style = sharedTextStyleEntry(1, SharedFontWeightMedium)
                            )
                            SpacerH8Entry()
                            val progress by animateFloatEntry(
                                targetValue =
                                    operation.progressPercent /
                                        100f,
                                animationSpec = SharedFloatSpring,
                                label = "batch-progress"
                            )
                            AppLinearProgressEntry(
                                progress = { progress },
                                modifier = SharedFillMaxWidthHeight8
                                    .thenEntry(sharedClipModifierEntry(
                                        appExtraSmallShapeEntry()))
                            )
                            for (id in operation.appIds) {
                                val app = appsById[id]
                                SpacerH6Entry()
                                AppCenterRowEntry(
                                ) {
                                    AppBodyTextEntry(
                                        app?.name ?: id,
                                        modifier = sharedWeightEntry(1f)
                                    )
                                    AppBadgeEntry(
                                        containerColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                appSecondaryContainerColorEntry()
                                            BatchItemStatus.FAILED ->
                                                appErrorContainerColorEntry()
                                            BatchItemStatus.RUNNING ->
                                                appPrimaryContainerColorEntry()
                                            else -> appSurfaceContainerHighColorEntry()
                                        },
                                        contentColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                appOnSecondaryContainerColorEntry()
                                            BatchItemStatus.FAILED ->
                                                appOnErrorContainerColorEntry()
                                            BatchItemStatus.RUNNING ->
                                                appOnPrimaryContainerColorEntry()
                                            else -> appOnSurfaceVariantColorEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            operation.statusOf(id)
                                                .label
                                        )
                                    }
                                }
                            }
                            SpacerH10Entry()
                            AppFlowRowFillSpaced8 {
                                if (!operation.isFinished &&
                                    operation.operation ==
                                    SharedBatchOperationUpdate
                                ) {
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            // Perf (v6.65.0):
                                            // mapNotNull + filter
                                            // copied twice;
                                            // collect the
                                            // updatable remainder
                                            // directly (id index
                                            // from v6.16.0).
                                            val remaining = runEntry {
                                                val out =
                                                    ArrayList<
                                                        CatalogApp>()
                                                for (id in operation
                                                    .remainingIds) {
                                                    val app =
                                                        appsById[id]
                                                    if (app != null &&
                                                        updatable(app)
                                                    ) {
                                                        out.addEntry(app)
                                                    }
                                                }
                                                out
                                            }
                                            state
                                                .retryBatchUnfinished()
                                            for (app in remaining) {
                                                state.downloadEntry(app)
                                            }
                                            feedback = if (
                                                remaining.isEmptyEntry()
                                            ) {
                                                "剩下的都已经是" +
                                                    "最新版了，" +
                                                    "不用再下。"
                                            } else {
                                                "已重新排队 " +
                                                    remaining.sizeEntry() +
                                                    " 个更新，" +
                                                    "去下载队列看进度。"
                                            }
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconRefresh
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry("重试未完成的")
                                    }
                                }
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        state.clearBatchOperationEntry()
                                        feedback =
                                            "操作记录已清除。"
                                    },
                                ) { AppPlainTextEntry("清除记录") }
                            }
                        }
                    }
                }
            }
            if (visible.isEmptyEntry()) {
                itemEntry(key = "batch-empty", contentType = "batch-empty") {
                    if (batchQuery.trimEntry().isNotEmptyEntry()) {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = "没搜到已装的",
                            subtitle = "换个词试试，或者清空搜索看全部已装。",
                            actionLabel = "清空搜索",
                            onAction = { batchQuery = "" }
                        )
                    } else {
                        EmptyStateEntry(
                            icon = IconCheckCircle,
                            title = if (filter == "有更新") {
                                "没有可更新的已装 App"
                            } else {
                                "这个筛选下没有 App"
                            },
                            subtitle = "换个筛选看看，或者等目录" +
                                "刷新出新版再回来批量更新。"
                        )
                    }
                }
            }
            val shownBatch = if (showAllBatch) {
                visible
            } else {
                visible.takeCachedEntry(15)
            }
            itemsEntry(shownBatch, key = { it.listKey }, contentType = { "app" }) { app ->
                val info = installedById[app]
                val canUpdate = updatable(app)
                val checked = app.id in state.batchSelection
                AppCardEntry(
                    onClick = { state.toggleBatchSelectionEntry(app) },
                    modifier = sharedAnimateItem().thenEntry(SharedFillMaxWidth),
                    shape = appLargeShapeEntry(),
                    containerColor = if (checked) { appSecondaryContainerColorEntry() } else { appSurfaceContainerLowColorEntry() },
                ) {
                    AppCenterRowEntry(
                        modifier = SharedPaddingH14V12,
                    ) {
                        AppCheckboxEntry(
                            checked,
                            onCheckedChange = {
                                state.toggleBatchSelectionEntry(app)
                            }
                        )
                        AppIconEntry(app, size = 44)
                        SpacerW12Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSemiBoldTextEntry(
                                app.name
                            )
                            AppBodyTextEntry(
                                "已装 " +
                                    (info?.versionName ?: "未知版本") +
                                    " · 目录 ${app.versionName}" +
                                    " · " +
                                    formatSizeEntry(info?.apkBytes ?: 0L) +
                                    if (app.id in
                                        state.ignoredUpdates &&
                                        canUpdate
                                    ) {
                                        " · 已忽略更新"
                                    } else {
                                        ""
                                    },
                                color = appOnSurfaceVariantColorEntry()
                            )
                            val download =
                                state.downloads[app.id]
                            if (download != null &&
                                download !is DownloadState.Idle
                            ) {
                                AppSmallTextEntry(
                                    when (download) {
                                        DownloadState.Queued ->
                                            "排队等待下载…"
                                        is DownloadState
                                            .Downloading ->
                                            "下载中 " +
                                                download.percent + "%"
                                        DownloadState.Verifying ->
                                            "正在校验安装包…"
                                        is DownloadState
                                            .ReadyToInstall ->
                                            "已下好，点详情或" +
                                                "下载队列安装"
                                        is DownloadState.Failed ->
                                            "下载没成功：" +
                                                download.reason
                                        DownloadState.Idle -> ""
                                    },
                                    color = appPrimaryColorEntry()
                                )
                            }
                        }
                        if (canUpdate) {
                            AppBadgeEntry(
                                containerColor = appPrimaryContainerColorEntry(),
                                contentColor = appOnPrimaryContainerColorEntry(),
                            ) { AppPlainTextEntry("有新版") }
                        }
                        AppIconButtonEntry( onClick = { onApp(app) }) {
                            AppDescribedIconEntry(
                                IconInfo,
                                contentDescription =
                                    "查看 ${app.name}" + " 详情"
                            )
                        }
                    }
                }
            }
            if (visible.sizeEntry() > 15) {
                itemEntry(key = "batch-expand", contentType = "batch-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllBatch = !showAllBatch
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllBatch) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.sizeEntry() + " 个"
                            }
                        )
                    }
                }
            }
        }
    }

    if (showUpdateConfirm) {
        // Slim (v6.11.0): two passes on every recomposition
        // of the dialog; one remembered pass now.
        // Perf (v10.32.0): re-entry cache keyed by
        // both list/set identities; same total,
        // same ignored count, same names line.
        val batchConfirm = rememberEntry(
            selectedUpdatable, state.ignoredUpdates,
        ) {
            batchConfirmCached(
                selectedUpdatable, state.ignoredUpdates
            )
        }
        val totalBytes = batchConfirm.firstEntry()
        val ignoredCount = batchConfirm.secondEntry()
        AppAlertDialogEntry(
            onDismissRequest = { showUpdateConfirm = false },
            title = {
                AppPlainTextEntry(
                    "批量更新 ${selectedUpdatable.sizeEntry()} 个？"
                )
            },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        // Perf (v6.66.0): joinToString
                        // lambda pass; build directly.
                        batchConfirm.third +
                            "。\n安装包合计约 " +
                            formatSizeEntry(totalBytes) +
                            "，会进下载队列逐个下、校验好" +
                            "等你点安装，不会静默装。" +
                            if (ignoredCount > 0) {
                                "\n其中 $ignoredCount 个你之前" +
                                    "忽略了更新，这次勾选了" +
                                    "就照样更新。"
                            } else {
                                ""
                            }
                    )
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        showUpdateConfirm = false
                        state.startBatchEntry(
                            BatchOperation.UPDATE,
                            // Perf (v6.66.0): map copied;
                            // collect ids directly.
                            runEntry {
                                val out = arrayListEntry<String>(
                                    selectedUpdatable.sizeEntry()
                                )
                                for (app in selectedUpdatable) {
                                    out.addEntry(app.id)
                                }
                                out
                            }
                        )
                        for (app in selectedUpdatable) {
                            state.downloadEntry(app)
                        }
                        feedback = "已排队更新 " +
                            selectedUpdatable.sizeEntry() +
                            " 个，去「我的 → 下载队列」" +
                            "看进度，下好逐个点安装。"
                        hapticsDoubleClickEntry()
                    },
                ) { AppPlainTextEntry("开始更新") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { showUpdateConfirm = false },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    // batch-unfavorite (v10.329.0): confirm
    // counts before removing; only picks
    // still favorited at confirm time
    // toggle off (same road as row
    // un-favorite), tags/groups stay.
    if (showUnfavoriteConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showUnfavoriteConfirm = false
            },
            title = {
                AppPlainTextEntry(
                    batchUnfavoriteConfirmTitleText(
                        selectedFavoriteCount
                    )
                )
            },
            text = {
                AppPlainTextEntry(
                    batchUnfavoriteConfirmText(
                        selected.sizeEntry(),
                        selectedFavoriteCount,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        var removed = 0
                        for (app in selected) {
                            if (app.id in state.favorites) {
                                state.toggleFavoriteEntry(app)
                                removed++
                            }
                        }
                        feedback =
                            batchUnfavoriteFeedbackText(
                                removed,
                                selected.sizeEntry() -
                                    selectedFavoriteCount,
                            )
                        showUnfavoriteConfirm = false
                    },
                ) {
                    AppPlainTextEntry(
                        batchUnfavoriteConfirmButtonText(
                            selectedFavoriteCount
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showUnfavoriteConfirm = false
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }

    // batch-ignore (v10.345.0): confirm
    // counts before ignoring; only picks
    // still updatable and not yet ignored
    // at confirm time merge in (same road
    // as updates-tab row ignore), the
    // selection is kept.
    if (showIgnoreConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showIgnoreConfirm = false
            },
            title = {
                AppPlainTextEntry("勾选的先不更新？")
            },
            text = {
                AppPlainTextEntry(
                    batchIgnoreDialogText(
                        selectedIgnoreTargetCount,
                        selectedAlreadyIgnoredCount,
                        selected.sizeEntry() -
                            selectedUpdatable.sizeEntry(),
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val addedCount =
                            state.ignoreApps(
                                selectedUpdatable,
                            )
                        feedback =
                            batchIgnoreFeedbackText(
                                addedCount,
                                selectedAlreadyIgnoredCount,
                            )
                        showIgnoreConfirm = false
                    },
                ) {
                    AppPlainTextEntry("先不更新")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showIgnoreConfirm = false
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }

    // batch-unsubscribe (v10.384.0): confirm
    // counts before turning reminders off;
    // only picks still subscribed at confirm
    // time are removed in one persist, the
    // selection is kept.
    if (showUnsubscribeConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showUnsubscribeConfirm = false
            },
            title = {
                AppPlainTextEntry(
                    batchUnsubscribeConfirmTitleText(
                        selectedOnSubscribeCount
                    )
                )
            },
            text = {
                AppPlainTextEntry(
                    batchUnsubscribeConfirmText(
                        selected.sizeEntry(),
                        selectedOnSubscribeCount,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val removedCount =
                            state.unsubscribeApps(
                                selected,
                            )
                        feedback =
                            batchUnsubscribeFeedbackText(
                                removedCount,
                                selected.sizeEntry() -
                                    selectedOnSubscribeCount,
                            )
                        showUnsubscribeConfirm = false
                    },
                ) {
                    AppPlainTextEntry(
                        batchUnsubscribeConfirmButtonText(
                            selectedOnSubscribeCount
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showUnsubscribeConfirm = false
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }

    // batch-group-move (v10.331.0): tap a
    // group to move the whole pick into it
    // (moveApp auto-favorites and removes
    // from any other group, same road as
    // the favorites move-group dialog), or
    // create a new group inline; a bad
    // group name errors in place.
    if (showGroupMove) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showGroupMove = false
                groupError = null
            },
            title = {
                AppPlainTextEntry("把勾选的放进哪个组？")
            },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        batchGroupDialogText(
                            selected.sizeEntry(),
                            selectedNewFavoriteCount,
                            state.favoriteGroups.sizeEntry(),
                        )
                    )
                    SpacerH8Entry()
                    for (group in state.favoriteGroups) {
                        var pickedInGroup = 0
                        for (app in selected) {
                            if (app.id in group.appIds) {
                                pickedInGroup++
                            }
                        }
                        val alreadyInGroup = pickedInGroup
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleRadioButton) {
                                    var landedCount = 0
                                    var landedNewCount = 0
                                    for (app in selected) {
                                        val wasFav =
                                            app.id in state.favorites
                                        if (state
                                                .moveFavoriteToGroupEntry(
                                                    app, group.id
                                                )
                                        ) {
                                            landedCount++
                                            if (!wasFav) {
                                                landedNewCount++
                                            }
                                        }
                                    }
                                    feedback =
                                        batchGroupFeedbackText(
                                            group.name,
                                            selected.sizeEntry(),
                                            landedCount,
                                            landedNewCount,
                                            alreadyInGroup,
                                        )
                                    showGroupMove = false
                                    groupError = null
                                }
                                .thenEntry(SharedPaddingVertical6),
                        ) {
                            AppRadioButton(
                                selected =
                                    selected.isNotEmptyEntry() &&
                                        alreadyInGroup ==
                                            selected.sizeEntry(),
                                onClick = {
                                    var landedCount = 0
                                    var landedNewCount = 0
                                    for (app in selected) {
                                        val wasFav =
                                            app.id in state.favorites
                                        if (state
                                                .moveFavoriteToGroupEntry(
                                                    app, group.id
                                                )
                                        ) {
                                            landedCount++
                                            if (!wasFav) {
                                                landedNewCount++
                                            }
                                        }
                                    }
                                    feedback =
                                        batchGroupFeedbackText(
                                            group.name,
                                            selected.sizeEntry(),
                                            landedCount,
                                            landedNewCount,
                                            alreadyInGroup,
                                        )
                                    showGroupMove = false
                                    groupError = null
                                }
                            )
                            SpacerW8Entry()
                            AppIconEntry(
                                IconFolder,
                                tint = appPrimaryColorEntry(),
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                batchGroupRowText(
                                    group.name,
                                    group.appIds.sizeEntry(),
                                    alreadyInGroup,
                                )
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        favoriteGroupCapText(
                            state.favoriteGroups
                                .sizeEntry()
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH8Entry()
                    AppOutlinedTextFieldEntry(
                        value = groupNameText,
                        onValueChange = {
                            groupNameText = it.takeEntry(100)
                            groupError = null
                        },
                        placeholder = {
                            AppPlainTextEntry("新分组名字，比如：常用")
                        },
                        singleLine = true,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    AppFadeVisibilityEntry(groupError != null) {
                        AppBodyTextEntry(
                            groupError ?: "",
                            color = appErrorColorEntry(),
                            modifier = SharedPaddingTop8
                        )
                    }
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        try {
                            val created =
                                state.createFavoriteGroupEntry(
                                    groupNameText
                                )
                            var landedCount = 0
                            var landedNewCount = 0
                            for (app in selected) {
                                val wasFav =
                                    app.id in state.favorites
                                if (state
                                        .moveFavoriteToGroupEntry(
                                            app, created.id
                                        )
                                ) {
                                    landedCount++
                                    if (!wasFav) {
                                        landedNewCount++
                                    }
                                }
                            }
                            feedback =
                                batchGroupFeedbackText(
                                    created.name,
                                    selected.sizeEntry(),
                                    landedCount,
                                    landedNewCount,
                                    0,
                                )
                            groupNameText = ""
                            groupError = null
                            showGroupMove = false
                        } catch (e: IllegalArgumentException) {
                            groupError = e.messageEntry()
                        }
                    },
                    enabled =
                        groupNameText.trimEntry().isNotEmptyEntry(),
                ) {
                    AppPlainTextEntry("建组并放进去")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showGroupMove = false
                        groupError = null
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    if (showBatchTag) {
        // batch-tag (v10.335.0): existing tags
        // with total + picked-already counts,
        // tap a row to tag the whole pick, or
        // type a new tag below. One tag per
        // tap; nothing is removed or replaced.
        val tagCounts =
            linkedHashMapEntry<String, Int>(64)
        for (tags in state.favoriteTags.values) {
            for (tag in tags) {
                tagCounts[tag] =
                    (tagCounts[tag] ?: 0) + 1
            }
        }
        AppAlertDialogEntry(
            onDismissRequest = {
                showBatchTag = false
                batchTagError = null
            },
            title = {
                AppPlainTextEntry("给勾选的打哪个标签？")
            },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        batchTagDialogText(
                            selected.sizeEntry(),
                            selectedNewFavoriteCount,
                            tagCounts.sizeEntry(),
                        )
                    )
                    SpacerH8Entry()
                    for ((tag, totalCount) in tagCounts) {
                        var pickedAlready = 0
                        for (app in selected) {
                            if (tag in state.tagsOfEntry(app)) {
                                pickedAlready++
                            }
                        }
                        val alreadyWithTag = pickedAlready
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleRadioButton) {
                                    applyBatchTag(tag)
                                }
                                .thenEntry(SharedPaddingVertical6),
                        ) {
                            AppRadioButton(
                                selected =
                                    selected.isNotEmptyEntry() &&
                                        alreadyWithTag ==
                                            selected.sizeEntry(),
                                onClick = {
                                    applyBatchTag(tag)
                                }
                            )
                            SpacerW8Entry()
                            AppIconEntry(
                                IconBookmark,
                                tint = appPrimaryColorEntry(),
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                batchTagRowText(
                                    tag,
                                    totalCount,
                                    alreadyWithTag,
                                )
                            )
                        }
                    }
                    SpacerH8Entry()
                    AppOutlinedTextFieldEntry(
                        value = batchTagText,
                        onValueChange = {
                            batchTagText = it.takeEntry(20)
                            batchTagError = null
                        },
                        placeholder = {
                            AppPlainTextEntry("新标签名字，比如：待试")
                        },
                        singleLine = true,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    AppFadeVisibilityEntry(batchTagError != null) {
                        AppBodyTextEntry(
                            batchTagError ?: "",
                            color = appErrorColorEntry(),
                            modifier = SharedPaddingTop8
                        )
                    }
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val tag = batchTagText.trimEntry()
                        var badChar = false
                        for (ch in tag) {
                            if (ch == '，' || ch == ',' ||
                                ch == '、' || ch == ' '
                            ) {
                                badChar = true
                                break
                            }
                        }
                        if (badChar) {
                            batchTagError =
                                "一次打一个标签，" +
                                    "名字里别带逗号和空格。"
                        } else {
                            applyBatchTag(tag)
                            batchTagText = ""
                        }
                    },
                    enabled =
                        batchTagText.trimEntry().isNotEmptyEntry(),
                ) {
                    AppPlainTextEntry("打上这个标签")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showBatchTag = false
                        batchTagError = null
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    if (showUninstallConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = { showUninstallConfirm = false },
            title = { AppPlainTextEntry("批量卸载 ${selected.sizeEntry()} 个？") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        // Perf (v6.66.0): joinToString
                        // lambda pass; build directly.
                        buildString {
                            var first = true
                            for (app in selected) {
                                if (!first) appendEntry('、')
                                first = false
                                appendEntry(app.name)
                            }
                        } +
                            "。\n" +
                            batchSelectedSizeText(
                                selectedKnownBytes,
                                selectedUnknownSizeCount,
                            ) +
                            "\n系统会逐个弹卸载确认，每个" +
                            "都要你点一次；中途取消某个，" +
                            "后面的还会继续问，取消的会记成" +
                            "「已跳过」。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。"
                    )
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        showUninstallConfirm = false
                        state.startBatchEntry(
                            BatchOperation.UNINSTALL,
                            runEntry {
                                val out = arrayListEntry<String>(
                                    selected.sizeEntry()
                                )
                                for (app in selected) {
                                    out.addEntry(app.id)
                                }
                                out
                            }
                        )
                        uninstallQueue = selected
                        val first = selected.firstDirectOrNull()
                        if (first != null) {
                            state.markBatchStatusEntry(
                                first.id,
                                BatchItemStatus.RUNNING
                            )
                            try {
                                val intent = uninstallIntentOrNullEntry(
                                    first.packageName,
                                ) ?: throw illegalStateEntry(
                                    "bad package"
                                )
                                uninstallLauncher?.launch(intent)
                            } catch (_: Exception) {
                                state.markBatchStatusEntry(
                                    first.id,
                                    BatchItemStatus.FAILED
                                )
                                uninstallQueue = emptyListEntry()
                                feedback =
                                    "调不起系统卸载界面，" +
                                        "批量卸载没开始。"
                            }
                        }
                    },
                ) { AppPlainTextEntry("开始卸载") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { showUninstallConfirm = false },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    if (showExport) {
        val exportApps = if (selected.isNotEmptyEntry()) {
            selected
        } else {
            installedApps
        }
        // Perf (v6.53.0): as in the health check,
        // fill the installed map directly instead
        // of mapNotNull pairs + toMap.
        val installedById = LinkedHashMap<String,
            InstalledInfo>()
        for (app in exportApps) {
            val info = state.installedEntry(app) ?: continue
            installedById[app.id] = info
        }
        val entries = InstalledListExport.build(
            exportApps,
            installedById
        )
        val summary = InstalledListExport.summarizeInstalledListExportEntry(entries)
        AppAlertDialogEntry(
            onDismissRequest = { showExport = false },
            title = { AppPlainTextEntry("导出已装清单") },
            text = {
                AppColumnSpaced8(modifier = Modifier.verticalScrollWithScrollbarEntry()) {
                    AppBodyTextEntry(
                        (if (selected.isNotEmptyEntry()) {
                            "导出勾选的 ${entries.sizeEntry()} 个。"
                        } else {
                            "没勾选，导出全部已装的 " +
                                "${entries.sizeEntry()} 个。"
                        }) + summary.summaryText() +
                            "。文本版适合发给人看，JSON 版" +
                            "适合存档或换手机对照。"
                    )
                    AppButtonEntry(
                        onClick = {
                            val text = InstalledListExport
                                .exportText(entries)
                            state.startBatchEntry(
                                BatchOperation.EXPORT,
                                // Perf (v6.66.0): map
                                // copied; collect directly.
                                runEntry {
                                    val out =
                                        arrayListEntry<String>(
                                            entries.sizeEntry()
                                        )
                                    for (entry in entries) {
                                        out.addEntry(entry.appId)
                                    }
                                    out
                                }
                            )
                            for (entry in entries) {
                                state.markBatchStatusEntry(
                                    entry.appId,
                                    BatchItemStatus.DONE
                                )
                            }
                            try {
                                context.safeStartActivityEntry(
                                    createChooserEntry(
                                        intentEntry(
                                            SharedIntentActionSend,
                                        ).applyEntry {
                                            type = "text/plain"
                                            putExtra(
                                                SharedIntentExtraText,
                                                text
                                            )
                                        },
                                        "分享已装清单",
                                    )
                                )
                                feedback =
                                    "清单已打开分享，选个地方发出去。"
                            } catch (_: Exception) {
                                feedback =
                                    "没打开分享，可以改用复制。"
                            }
                            showExport = false
                        },
                        modifier = SharedFillMaxWidth,
                    ) { AppPlainTextEntry("分享文本清单") }
                    AppOutlinedButtonEntry(
                        onClick = {
                            feedback = if (tryCopyTextEntry(
                                    clipboard,
                                    InstalledListExport
                                        .exportText(entries)
                                )
                            ) {
                                "文本清单已复制，粘贴到哪都行。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            showExport = false
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) { AppPlainTextEntry("复制文本清单") }
                    AppOutlinedButtonEntry(
                        onClick = {
                            feedback = if (tryCopyTextEntry(
                                    clipboard,
                                    InstalledListExport
                                        .exportJson(entries)
                                )
                            ) {
                                "JSON 清单已复制，存成文件" +
                                    "以后能对照。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            showExport = false
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) { AppPlainTextEntry("复制 JSON 清单") }
                }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { showExport = false }) {
                    AppPlainTextEntry("关闭")
                }
            }
        )
    }
}

// ---------------------------------------------------------------------
// Notification center: updates + downloads + catalog changes
// ---------------------------------------------------------------------

@Composable
internal fun NotificationCenterScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
    // inbox-changes-open (v10.446.0):
    // a whole-catalog change notice
    // opens the changes center, same
    // road as the My-page entry.
    onOpenChanges: () -> Unit = {},
) {
    var unreadOnly by rememberSaveableFalseStateEntry()
    var feedback by rememberNullState<String>()
    var showClearConfirm by rememberFalseStateEntry()
    // inbox-clear-read-confirm (v10.302.0)
    var showClearReadConfirm by rememberFalseStateEntry()

    launchedEffectEntry(Unit) { state.refreshInboxEntry() }

    val all = state.inbox
    // Slim (v6.14.0): each inbox row scanned the whole
    // catalog by id; one remembered index serves them.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsByIdEntry()
    // Slim (v5.5.0, cap 500 since v10.505.0): inbox keeps up to 500 entries and all
    // were listed; default to first 15, mark-all-read and
    // clear still cover everything.
    var showAllInbox by rememberSaveableFalseStateEntry(unreadOnly)
    // Slim (v6.21.0): per-kind filter chips deleted; only
    // the unread toggle remains.
    // Perf (v10.22.0): re-entry cache keyed by
    // the inbox list identity; leaving and
    // returning no longer re-filters/re-counts.
    // Marking read swaps the list and it
    // rebuilds once. Same rows, same number.
    val inboxPair = rememberEntry(all, unreadOnly) {
        inboxCached(all, unreadOnly)
    }
    val visible = inboxPair.firstEntry()
    val unread = inboxPair.secondEntry()
    // inbox-clear-read-confirm (v10.302.0): read
    // count from the same all/unread variables
    // the summary line shows; button, confirm
    // dialog and clearReadInbox all agree.
    val readCount = all.sizeEntry() - unread
    // inbox-mark-kind-read (v10.411.0):
    // per-kind unread from the same all
    // list the header total came from;
    // kinds are exclusive, sum = unread.
    var unreadUpdate = 0
    var unreadDownload = 0
    var unreadCatalog = 0
    for (entry in all) {
        if (!entry.read) {
            when (entry.kind) {
                InboxKind.UPDATE -> unreadUpdate++
                InboxKind.DOWNLOAD_DONE ->
                    unreadDownload++
                InboxKind.CATALOG_CHANGE ->
                    unreadCatalog++
            }
        }
    }
    var unreadKinds = 0
    if (unreadUpdate > 0) unreadKinds++
    if (unreadDownload > 0) unreadKinds++
    if (unreadCatalog > 0) unreadKinds++
    // inbox-search (v10.278.0): filter the same
    // newest-first inbox (already unread-filtered)
    // by title / body / linked app name.
    var inboxQuery by rememberSaveableEmptyStringStateEntry()
    val filteredInbox = rememberEntry(
        visible, inboxQuery, appsById,
    ) {
        val q = inboxQuery.trimEntry()
        if (q.isEmptyEntry()) {
            visible
        } else {
            val out = arrayListEntry<InboxEntry>(
                visible.sizeEntry()
            )
            for (entry in visible) {
                val app = entry.appId?.letEntry { id ->
                    appsById[id]
                }
                if (entry.title.containsEntry(q, ignoreCase = true) ||
                    entry.body.containsEntry(q, ignoreCase = true) ||
                    (app != null &&
                        app.name.containsEntry(q, ignoreCase = true))
                ) {
                    out.addEntry(entry)
                }
            }
            out
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("通知中心", onBack)
        AppPageList16 {
            itemEntry(key = "inbox-summary", contentType = "inbox-summary") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            if (all.isEmptyEntry()) {
                                "暂时没有通知"
                            } else if (unread > 0) {
                                "有 $unread 条未读，共 ${all.sizeEntry()} 条"
                            } else {
                                "全部读完了，共 ${all.sizeEntry()} 条"
                            }
                        )
                        // inbox-cap-500 (v10.505.0):
                        // state the cap under the
                        // summary title; empty inbox
                        // keeps its empty state only.
                        if (all.isNotEmptyEntry()) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                inboxCapText(),
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                        }
                        val unreadKindsText =
                            inboxUnreadKindsText(
                                unreadUpdate,
                                unreadDownload,
                                unreadCatalog,
                            )
                        if (unreadKindsText != null) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                unreadKindsText,
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerH10Entry()
                        AppFlowRowFillSpaced8 {
                            AppFilterChipEntry(
                                selected = unreadOnly,
                                onClick = {
                                    unreadOnly = !unreadOnly
                                    hapticsTickEntry()
                                },
                                label = { AppPlainTextEntry("只看未读") }, border = appFilterChipBorderEntry(true, unreadOnly)
                            )
                        }
                        if (all.isNotEmptyEntry()) {
                            SpacerH10Entry()
                            AppFlowRowFillSpaced8 {
                                if (unread > 0) {
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            val flipped = state
                                                .markAllInboxRead(null)
                                            feedback =
                                                "已标已读 $flipped 条。"
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconCheckCircle
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "全部标已读"
                                        )
                                    }
                                }
                                // inbox-mark-kind-read
                                // (v10.411.0): only
                                // when at least two
                                // kinds have unread;
                                // one kind is already
                                // covered by mark-all.
                                if (unreadKinds >= 2) {
                                    if (unreadUpdate > 0) {
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                val flipped = state
                                                    .markAllInboxRead(
                                                        InboxKind.UPDATE
                                                    )
                                                feedback =
                                                    inboxMarkKindReadFeedbackText(
                                                        InboxKind.UPDATE.label,
                                                        flipped,
                                                    )
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconCheckCircle
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                inboxMarkKindReadButtonText(
                                                    InboxKind.UPDATE.label,
                                                    unreadUpdate,
                                                )
                                            )
                                        }
                                    }
                                    if (unreadDownload > 0) {
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                val flipped = state
                                                    .markAllInboxRead(
                                                        InboxKind.DOWNLOAD_DONE
                                                    )
                                                feedback =
                                                    inboxMarkKindReadFeedbackText(
                                                        InboxKind.DOWNLOAD_DONE.label,
                                                        flipped,
                                                    )
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconCheckCircle
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                inboxMarkKindReadButtonText(
                                                    InboxKind.DOWNLOAD_DONE.label,
                                                    unreadDownload,
                                                )
                                            )
                                        }
                                    }
                                    if (unreadCatalog > 0) {
                                        AppOutlinedButtonFullEntry(
                                            onClick = {
                                                val flipped = state
                                                    .markAllInboxRead(
                                                        InboxKind.CATALOG_CHANGE
                                                    )
                                                feedback =
                                                    inboxMarkKindReadFeedbackText(
                                                        InboxKind.CATALOG_CHANGE.label,
                                                        flipped,
                                                    )
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconCheckCircle
                                            )
                                            SpacerW6Entry()
                                            AppPlainTextEntry(
                                                inboxMarkKindReadButtonText(
                                                    InboxKind.CATALOG_CHANGE.label,
                                                    unreadCatalog,
                                                )
                                            )
                                        }
                                    }
                                }
                                // Perf (v6.66.0): any{}
                                // lambda pass; scan
                                // directly to the hit.
                                var anyRead = false
                                for (item in all) {
                                    if (item.read) {
                                        anyRead = true
                                        break
                                    }
                                }
                                if (anyRead) {
                                    // inbox-clear-read-confirm
                                    // (v10.302.0)
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            showClearReadConfirm =
                                                true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDeleteSweep
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "清掉已读（" +
                                                readCount + "）"
                                        )
                                    }
                                }
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        showClearConfirm = true
                                    },
                                ) {
                                    AppIconEntry(
                                        IconDelete
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("清空全部")
                                }
                            }
                        }
                        AppFadeVisibilityEntry(feedback != null) {
                            AppBodySemiBoldTextEntry(
                                feedback ?: "",
                                color = appPrimaryColorEntry(),
                                modifier = Modifier
                                    .thenEntry(SharedPaddingTop10)
                            )
                        }
                    }
                }
            }
            if (all.isNotEmptyEntry()) {
                itemEntry(key = "inbox-search", contentType = "inbox-search") {
                    AppOutlinedTextFieldEntry(
                        value = inboxQuery,
                        onValueChange = {
                            inboxQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在通知里搜标题或 App 名")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (inboxQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = {
                                        inboxQuery = ""
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
            }
            if (inboxQuery.trimEntry().isNotEmptyEntry()) {
                itemEntry(key = "inbox-found", contentType = "inbox-found") {
                    AppBodyTextEntry(
                        "找到 " + filteredInbox.sizeEntry() + " 条",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            if (filteredInbox.isEmptyEntry()) {
                itemEntry(key = "inbox-empty", contentType = "inbox-empty") {
                    if (inboxQuery.trimEntry().isNotEmptyEntry()) {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = "没搜到通知",
                            subtitle = "换个词试试，或者清空搜索看全部通知。",
                            actionLabel = "清空搜索",
                            onAction = { inboxQuery = "" }
                        )
                    } else {
                        EmptyStateEntry(
                            icon = IconNotifications,
                            title = when {
                                all.isEmptyEntry() -> "还没有通知"
                                unreadOnly -> "没有未读通知"
                                else -> "这类通知还没有"
                            },
                            subtitle = "已装 App 出新版、下载完成、" +
                                "目录新增或下架时，会记到这里。"
                        )
                    }
                }
            }
            val shownInbox = if (showAllInbox) {
                filteredInbox
            } else {
                filteredInbox.takeCachedEntry(15)
            }
            itemsIndexedEntry(shownInbox, key = { index, entry -> "inbox-${entry.id}" + "-$index" }, contentType = { _, _ -> "app" }) { _, entry ->
                val app = entry.appId?.letEntry { id ->
                    appsById[id]
                }
                AppCardEntry(
                    onClick = {
                        state.markInboxReadEntry(entry)
                        if (app != null) {
                            onApp(app)
                        } else if (entry.appId == null &&
                            entry.kind ==
                                InboxKind.CATALOG_CHANGE
                        ) {
                            // inbox-changes-open
                            // (v10.446.0): no
                            // single app behind
                            // this notice; the
                            // changes center is
                            // its detail page.
                            onOpenChanges()
                        } else {
                            feedback = if (entry.appId != null) {
                                "这个 App 已经不在目录里了，" +
                                    "通知已标已读。"
                            } else {
                                "这条通知没有对应的 App，" +
                                    "已标已读。"
                            }
                        }
                        hapticsTickEntry()
                    },
                    modifier = sharedAnimateItem().thenEntry(SharedFillMaxWidth),
                    shape = appLargeShapeEntry(),
                    containerColor = if (entry.read) { appSurfaceContainerLowColorEntry() } else { appPrimaryContainerColorEntry() },
                ) {
                    AppRowTop(modifier = SharedPaddingH16V14) {
                        AppIconEntry(
                            when (entry.kind) {
                                InboxKind.UPDATE ->
                                    IconSystemUpdate
                                InboxKind.DOWNLOAD_DONE ->
                                    IconDownload
                                InboxKind.CATALOG_CHANGE ->
                                    IconNewReleases
                            },
                            tint = appPrimaryColorEntry(),
                            modifier = SharedSize24
                        )
                        SpacerW12Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppCenterRowEntry(
                            ) {
                                AppTitleTextEntry(
                                    entry.title,
                                    fontWeight = if (entry.read) {
                                        SharedFontWeightMedium
                                    } else {
                                        SharedFontWeightBold
                                    },
                                    modifier = sharedWeightEntry(1f)
                                )
                                if (!entry.read) {
                                    AppBadgeEntry(
                                        containerColor =
                                            appErrorColorEntry(),
                                        contentColor =
                                            appOnErrorColor(),
                                    ) { AppPlainTextEntry("未读") }
                                }
                            }
                            if (entry.body.isNotBlankEntry()) {
                                AppBodyTextEntry(
                                    entry.body,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppSmallTextEntry(
                                entry.kind.label + " · " +
                                    formatDateTimeEntry(
                                        entry.timeMillis,
                                    ) +
                                    inboxRowOpenHintText(
                                        app?.name,
                                        entry.kind ==
                                            InboxKind.CATALOG_CHANGE,
                                        entry.appId != null &&
                                            app == null,
                                    ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            // inbox-row-toggle-read
                            // (v10.319.0): flip this
                            // row read/unread without
                            // opening it; feedback on
                            // the page-top line. Text
                            // built in V20Data.
                            // inbox-update-now
                            // (v10.349.0): update
                            // straight from the
                            // notification row.
                            var inboxUpdateCode = -1
                            if (app != null &&
                                entry.kind ==
                                    InboxKind.UPDATE &&
                                !app.isExternal &&
                                app.id !in
                                    state.ignoredUpdates
                            ) {
                                val inboxInstalled =
                                    state.installedEntry(app)
                                if (inboxInstalled != null &&
                                    hasUpdateEntry(
                                        app, inboxInstalled
                                    )
                                ) {
                                    inboxUpdateCode =
                                        when (state.downloads[app.id]) {
                                            is DownloadState.ReadyToInstall -> 2
                                            DownloadState.Queued -> 1
                                            DownloadState.Verifying -> 1
                                            is DownloadState.Downloading -> 1
                                            else -> 0
                                        }
                                }
                            }
                            // inbox-download-now
                            // (v10.351.0): act on
                            // the download row by
                            // the app's real state
                            // now, not the title.
                            var inboxDownloadCode = -1
                            if (app != null &&
                                entry.kind ==
                                    InboxKind.DOWNLOAD_DONE
                            ) {
                                val inboxDlState =
                                    state.downloads[app.id]
                                val inboxDlInstalled =
                                    state.installedEntry(app)
                                inboxDownloadCode =
                                    when {
                                        inboxDlState is
                                            DownloadState.ReadyToInstall -> 2
                                        inboxDlState ==
                                            DownloadState.Queued -> 1
                                        inboxDlState ==
                                            DownloadState.Verifying -> 1
                                        inboxDlState is
                                            DownloadState.Downloading -> 1
                                        inboxDlInstalled != null &&
                                            !hasUpdateEntry(
                                                app,
                                                inboxDlInstalled
                                            ) -> 3
                                        !app.isExternal -> 0
                                        else -> -1
                                    }
                            }
                            SpacerH8Entry()
                            AppFlowRowFillSpaced8 {
                            if (inboxUpdateCode >= 0) {
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        if (app != null) {
                                            state.markInboxReadEntry(entry)
                                            if (inboxUpdateCode == 2) {
                                                state.installEntry(app)
                                                feedback =
                                                    inboxInstallFeedbackText(app.name)
                                            } else if (inboxUpdateCode == 0) {
                                                state.downloadEntry(app)
                                                feedback =
                                                    inboxUpdateFeedbackText(
                                                        app.name,
                                                        app.versionName,
                                                    )
                                            }
                                        }
                                        hapticsTickEntry()
                                    },
                                    enabled = inboxUpdateCode != 1,
                                    borderEnabled = inboxUpdateCode != 1,
                                ) {
                                    AppIconEntry(IconSystemUpdate)
                                    SpacerW8Entry()
                                    AppPlainTextEntry(
                                        inboxUpdateButtonText(
                                            inboxUpdateCode,
                                            app?.versionName ?: "",
                                        )
                                    )
                                }
                            }
                            if (inboxDownloadCode >= 0) {
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        if (app != null) {
                                            state.markInboxReadEntry(entry)
                                            if (inboxDownloadCode == 2) {
                                                state.installEntry(app)
                                            } else if (inboxDownloadCode == 3) {
                                                state.openEntry(app)
                                            } else if (inboxDownloadCode == 0) {
                                                state.downloadEntry(app)
                                            }
                                            feedback =
                                                inboxDownloadFeedbackText(
                                                    inboxDownloadCode,
                                                    app.name,
                                                )
                                        }
                                        hapticsTickEntry()
                                    },
                                    enabled = inboxDownloadCode != 1,
                                    borderEnabled = inboxDownloadCode != 1,
                                ) {
                                    AppIconEntry(IconDownload)
                                    SpacerW8Entry()
                                    AppPlainTextEntry(
                                        inboxDownloadButtonText(
                                            inboxDownloadCode
                                        )
                                    )
                                }
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    feedback = if (
                                        state.toggleInboxReadEntry(
                                            entry
                                        )
                                    ) {
                                        inboxToggleFeedbackText(
                                            !entry.read,
                                            entry.title,
                                        )
                                    } else {
                                        inboxToggleFailedText()
                                    }
                                },
                            ) {
                                AppIconEntry(
                                    if (entry.read) {
                                        IconNotifications
                                    } else {
                                        IconCheckCircle
                                    }
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    inboxToggleButtonText(
                                        entry.read
                                    )
                                )
                            }
                            }
                        }
                        AppIconButtonEntry(
                            onClick = {
                                state.deleteInboxEntry(entry)
                                feedback = "已删掉这条通知。"
                            },
                        ) {
                            AppDescribedIconEntry(
                                IconClose,
                                contentDescription =
                                    "删掉通知：${entry.title}"
                            )
                        }
                    }
                }
            }
            if (filteredInbox.sizeEntry() > 15) {
                itemEntry(key = "inbox-expand", contentType = "inbox-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllInbox = !showAllInbox
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllInbox) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    filteredInbox.sizeEntry() + " 个"
                            }
                        )
                    }
                }
            }
        }
    }

    // inbox-clear-read-confirm (v10.302.0)
    if (showClearReadConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = {
                showClearReadConfirm = false
            },
            title = { AppPlainTextEntry("清掉已读通知？") },
            text = {
                AppPlainTextEntry(
                    "清掉 $readCount 条已读通知，" +
                        "未读的 $unread 条不动。" +
                        "删了不能恢复，但新的更新、" +
                        "下载和目录变化还会继续记进来。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val removed = state.clearReadInbox()
                        feedback =
                            "已清掉 $removed 条已读通知。"
                        showClearReadConfirm = false
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("清掉已读") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        showClearReadConfirm = false
                    },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    if (showClearConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = { showClearConfirm = false },
            title = { AppPlainTextEntry("清空全部通知？") },
            text = {
                AppPlainTextEntry(
                    "共 ${all.sizeEntry()} 条都会删掉，包括未读的。" +
                        "删了找不回来，但新的更新、下载和" +
                        "目录变化还会继续记进来。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val removed = state.clearInboxEntry()
                        feedback = "已清空 $removed 条通知。"
                        showClearConfirm = false
                    },
                ) { AppPlainTextEntry("清空") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { showClearConfirm = false },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }
}

// ---------------------------------------------------------------------
// Performance: image preload settings (settings page card)
// ---------------------------------------------------------------------

@Composable
internal fun PreloadSettingsCard(state: StoreState) {
    val context = appContextEntry()
    val settings = state.settings
    val policy = settings.imagePreloadPolicyOption
    var cacheTick by rememberZeroIntStateEntry()
    // Slim (v6.7.0): the cached count scanned the catalog
    // and the total count re-ran uncached on every
    // recomposition; one remembered pass counts both,
    // numbers unchanged.
    val iconCounts = rememberEntry(state.apps, cacheTick) {
        // Perf (v10.14.0): central total; entering
        // settings rescanned the catalog to count
        // icon-bearing apps. Same total.
        val total = state.iconUrlTotalEntry()
        // Perf (v10.7.0): one directory listing
        // instead of a stat per catalog app; the
        // cached/total numbers are unchanged.
        val cached = IconPreloader.countCachedIconsIconPreloaderEntry(
            context, state.apps, countBlankUrls = true
        )
        cached to total
    }
    val cachedIcons = iconCounts.firstEntry()
    val totalIcons = iconCounts.secondEntry()
    val iconCacheBytes = rememberEntry(cacheTick, state.apps) {
        // Perf (v10.10.0): icons dir only, not the
        // whole storage usage walk. Same bytes.
        StorageManager.iconCacheBytesStorageManagerEntry(context)
    }
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconSpeed,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "图片预加载"
                )
                AppBodyTextEntry(
                    IconPreloader.policySummaryIconPreloaderEntry(
                        policy,
                        settings.imagePreloadCount,
                        settings.preloadScreenshots,
                    ) +
                        "提前拉好图标，滑列表时不用等图片" +
                        "一张张出来；关掉最省流量。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH8Entry()
        AppFlowRowFillSpaced8 {
            for (option in ImagePreloadPolicy.entries) {
                AppFilterChipEntry(
                    selected = policy == option,
                    onClick = {
                        state.updateImagePreloadPolicyEntry(option)
                    },
                    label = { AppPlainTextEntry(option.label) }, border = appFilterChipBorderEntry(true, policy == option)
                )
            }
        }
        AppSmallTextEntry(
            policy.description + "。离线模式开着时，" +
                "不管这里选什么都不预加载。",
            color = appOnSurfaceVariantColorEntry(),
            modifier = SharedPaddingTop4
        )
        SpacerH10Entry()
        AppTitleSmallSemiBoldTextEntry("每轮最多预加载几张")
        SpacerH6Entry()
        AppFlowRowFillSpaced8 {
            for (count in imagePreloadCountPresets) {
                AppFilterChipEntry(
                    selected = settings.imagePreloadCount == count,
                    onClick = {
                        state.updateImagePreloadCountEntry(count)
                    },
                    label = {
                        AppPlainTextEntry(
                            if (count == 0) {
                                "不拉"
                            } else {
                                "$count 张"
                            }
                        )
                    }, border = appFilterChipBorderEntry(true, settings.imagePreloadCount == count)
                )
            }
        }
        SpacerH6Entry()
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth
                .semanticsEntry(mergeDescendants = true) {
                    contentDescription =
                        "连截图一起预加载。" +
                            if (settings.preloadScreenshots) {
                                "已开启"
                            } else {
                                "已关闭"
                            }
                }
                .clickableEntry(role = SharedRoleSwitch) {
                    state.updatePreloadScreenshotsEntry(
                        !settings.preloadScreenshots
                    )
                }
                .thenEntry(SharedPaddingVertical6),
        ) {
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppLargeTextEntry(
                    "连截图一起预加载"
                )
                AppBodyTextEntry(
                    "详情页的截图也提前拉好。截图比图标大，" +
                        "流量贵时别开。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            AppSwitchEntry(
                checked = settings.preloadScreenshots,
                onCheckedChange = {
                    state.updatePreloadScreenshotsEntry(it)
                }
            )
        }
        SpacerH8Entry()
        AppBodyTextEntry(
            "图标缓存：目录里 $totalIcons 个 App 有图标，" +
                "已缓存 $cachedIcons 个，缓存共占 " +
                formatSizeEntry(iconCacheBytes) +
                "。启动时先用上次缓存的目录立刻显示，" +
                "再在后台拉最新目录，所以打开商店不用干等。",
            color = appOnSurfaceVariantColorEntry()
        )
        if (totalIcons > 0) {
            SpacerH6Entry()
            val share by animateFloatEntry(
                targetValue = cachedIcons.toFloatEntry() / totalIcons,
                animationSpec = SharedFloatSpring,
                                label = "preload-cache-share"
            )
            AppLinearProgressEntry(
                progress = { share },
                modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
            )
        }
        SpacerH10Entry()
        AppFlowRowFillSpaced8 {
            AppButtonEntry(
                onClick = { state.runPreloadNowEntry() },
                enabled = !state.preloadRunning,
            ) {
                if (state.preloadRunning) {
                    AppLoading20Entry()
                } else {
                    AppIconEntry(
                        IconWifi
                    )
                }
                SpacerW6Entry()
                AppPlainTextEntry(
                    if (state.preloadRunning) {
                        "预加载中…"
                    } else {
                        "立即预加载"
                    }
                )
            }
            AppOutlinedButtonEntry(
                onClick = {
                    val result =
                        StorageManager.cleanIconsStorageManagerEntry(context)
                    cacheTick++
                    hapticsTickEntry()
                    state.updatePreloadNoteEntry(
                        "图标缓存已清掉，释放 " +
                            formatSizeEntry(result.freedBytes) +
                            "。之后滑到哪会重新拉到哪。"
                    )
                },
            ) {
                AppIconEntry(
                    IconDeleteSweep
                )
                SpacerW6Entry()
                AppPlainTextEntry("清图标缓存")
            }
        }
        AppFadeVisibilityEntry(state.preloadNote != null) {
            AppBodySemiBoldTextEntry(
                state.preloadNote ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingTop8
            )
        }
    }
}

// Perf (v10.22.0): re-entry cache for the
// notification centre, keyed by the inbox
// list identity plus the unread-only flag
// (marking read swaps the list). Same rows,
// same unread number. UI-thread only.
private var inboxSource:
    List<InboxEntry>? = null
private var inboxUnreadOnly = false
private var inboxCache: Pair<
    List<InboxEntry>,
    Int,
    >? = null

private inline fun inboxCached(
    all: List<InboxEntry>,
    unreadOnly: Boolean,
): Pair<
    List<InboxEntry>,
    Int,
    > {
    val cached = inboxCache
    if (cached != null && inboxSource === all &&
        inboxUnreadOnly == unreadOnly
    ) {
        return cached
    }
    var unread = 0
    val visible = if (unreadOnly) {
        val out = ArrayList<
            InboxEntry>()
        for (entry in all) {
            if (!entry.read) {
                out.addEntry(entry)
                unread++
            }
        }
        out
    } else {
        for (entry in all) {
            if (!entry.read) unread++
        }
        all
    }
    val built = visible to unread
    inboxSource = all
    inboxUnreadOnly = unreadOnly
    inboxCache = built
    return built
}

// Perf (v10.25.0): re-entry caches for the
// batch page, keyed by source identities
// (install/selection changes swap them).
// Same lists, order and numbers. UI-thread
// callers only (composition).
private var batchPairsSource:
    List<Pair<CatalogApp, InstalledInfo>>? = null
private var batchAppsCache: List<CatalogApp>? = null
private var batchByIdPairsSource:
    List<Pair<CatalogApp, InstalledInfo>>? = null
private var batchByIdCache:
    Map<CatalogApp, InstalledInfo>? = null
private var batchUpdatableSource:
    Map<CatalogApp, InstalledInfo>? = null
private var batchUpdatableCache: Set<String>? = null
private var batchListsApps: List<CatalogApp>? = null
private var batchListsUpdatable: Set<String>? = null
private var batchListsFilter: String? = null
private var batchListsSelection: Set<String>? = null
private var batchListsCache: Triple<
    List<CatalogApp>, List<CatalogApp>,
    List<CatalogApp>,
    >? = null

private inline fun batchInstalledAppsCached(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
): List<CatalogApp>? {
    val cached = batchAppsCache
    return if (cached != null &&
        batchPairsSource === pairs
    ) {
        cached
    } else {
        null
    }
}

private inline fun batchInstalledAppsStore(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
    built: List<CatalogApp>,
) {
    batchPairsSource = pairs
    batchAppsCache = built
}

private inline fun batchInstalledByIdCached(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
): Map<CatalogApp, InstalledInfo>? {
    val cached = batchByIdCache
    return if (cached != null &&
        batchByIdPairsSource === pairs
    ) {
        cached
    } else {
        null
    }
}

private inline fun batchInstalledByIdStore(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
    built: Map<CatalogApp, InstalledInfo>,
) {
    batchByIdPairsSource = pairs
    batchByIdCache = built
}

private inline fun batchUpdatableCached(
    byId: Map<CatalogApp, InstalledInfo>,
): Set<String>? {
    val cached = batchUpdatableCache
    return if (cached != null &&
        batchUpdatableSource === byId
    ) {
        cached
    } else {
        null
    }
}

private inline fun batchUpdatableStore(
    byId: Map<CatalogApp, InstalledInfo>,
    built: Set<String>,
) {
    batchUpdatableSource = byId
    batchUpdatableCache = built
}

private inline fun batchListsCached(
    apps: List<CatalogApp>,
    updatable: Set<String>,
    filter: String,
    selection: Set<String>,
): Triple<
    List<CatalogApp>, List<CatalogApp>,
    List<CatalogApp>,
    >? {
    val cached = batchListsCache
    return if (cached != null &&
        batchListsApps === apps &&
        batchListsUpdatable === updatable &&
        batchListsFilter == filter &&
        batchListsSelection === selection
    ) {
        cached
    } else {
        null
    }
}

private inline fun batchListsStore(
    apps: List<CatalogApp>,
    updatable: Set<String>,
    filter: String,
    selection: Set<String>,
    built: Triple<
        List<CatalogApp>, List<CatalogApp>,
        List<CatalogApp>,
        >,
) {
    batchListsApps = apps
    batchListsUpdatable = updatable
    batchListsFilter = filter
    batchListsSelection = selection
    batchListsCache = built
}

// Perf (v10.32.0): re-entry cache for the
// batch-update confirm summary (total bytes,
// ignored count, names line), keyed by the
// selected list + ignored set identity. Same
// numbers, same text. UI-thread callers only.
private var batchConfirmSource:
    List<CatalogApp>? = null
private var batchConfirmIgnored: Set<String>? = null
private var batchConfirmCache:
    Triple<Long, Int, String>? = null

private inline fun batchConfirmCached(
    selectedUpdatable:
        List<CatalogApp>,
    ignoredUpdates: Set<String>,
): Triple<Long, Int, String> {
    val cached = batchConfirmCache
    if (cached != null &&
        batchConfirmSource === selectedUpdatable &&
        batchConfirmIgnored === ignoredUpdates
    ) {
        return cached
    }
    var bytes = 0L
    var ignored = 0
    for (app in selectedUpdatable) {
        bytes += app.apkSize.coerceAtLeastEntry(0L)
        if (app.id in ignoredUpdates) ignored++
    }
    // Perf (v6.66.0): joinToString lambda pass;
    // build directly.
    val names = buildString {
        var first = true
        for (app in selectedUpdatable) {
            if (!first) appendEntry('、')
            first = false
            appendEntry(app.name)
            appendEntry(' ')
            appendEntry(app.versionName)
        }
    }
    val built = tripleEntry(bytes, ignored, names)
    batchConfirmSource = selectedUpdatable
    batchConfirmIgnored = ignoredUpdates
    batchConfirmCache = built
    return built
}
