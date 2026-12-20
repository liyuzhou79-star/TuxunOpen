@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import com.tuxunopen.android.data.cleanIconsStorageManagerEntry
import com.tuxunopen.android.data.countCachedIconsIconPreloaderEntry
import com.tuxunopen.android.data.iconCacheBytesStorageManagerEntry
import com.tuxunopen.android.data.policySummaryIconPreloaderEntry
import com.tuxunopen.android.data.pruneBatchSelectionStoreEntry
import com.tuxunopen.android.data.summarizeInstalledListExportEntry

import com.tuxunopen.android.data.hasUpdateDirect

import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.linkedHashSetDirect

import com.tuxunopen.android.data.arrayListDirect
import com.tuxunopen.android.data.hashSetDirect
import com.tuxunopen.android.data.illegalStateDirect
import com.tuxunopen.android.data.intentDirect
import com.tuxunopen.android.data.tripleDirect

import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.secondDirect
import com.tuxunopen.android.data.appendDirect
import com.tuxunopen.android.data.sizeDirect

import com.tuxunopen.android.data.SharedBatchItemStatusDone
import com.tuxunopen.android.data.SharedBatchItemStatusFailed
import com.tuxunopen.android.data.SharedBatchItemStatusRunning
import com.tuxunopen.android.data.SharedBatchItemStatusSkipped
import com.tuxunopen.android.data.SharedBatchOperationUpdate
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.createChooserDirect
import com.tuxunopen.android.data.addDirect
import com.tuxunopen.android.data.toFloatDirect

import com.tuxunopen.android.data.mutableStateDirect

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.tuxunopen.android.data.BatchItemStatus
import com.tuxunopen.android.data.BatchOperation
import com.tuxunopen.android.data.BatchSelectionStore
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.dropDirect
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.IconPreloader
import com.tuxunopen.android.data.ImagePreloadPolicy
import com.tuxunopen.android.data.InboxKind
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.InstalledListExport
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.imagePreloadCountPresets
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.buildStringDirect
import com.tuxunopen.android.data.runDirect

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
private val BATCH_FILTERS = listOfDirect(
    "全部", "有更新", "已最新",
)

@Composable
fun BatchManageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val context = appContextEntry()
    val clipboard = androidx.compose.ui.platform
        .LocalClipboardManager.current
    var filter by rememberSaveableDirect { mutableStateDirect("全部") }
    var feedback by rememberNullState<String>()
    var showUpdateConfirm by rememberFalseStateEntry()
    var showUninstallConfirm by rememberFalseStateEntry()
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
    val installedApps = rememberDirect(installedPairs) {
        // Perf (v10.25.0): re-entry caches keyed
        // by the installed-pairs identity (and
        // filter/selection below); same lists.
        batchInstalledAppsCached(installedPairs) ?: runDirect {
        // Perf (v6.65.0): map copied the apps;
        // collect directly. Same apps, same order.
        val out = arrayListDirect<CatalogApp>(
            installedPairs.sizeDirect(),
        )
        for (pair in installedPairs) out.addDirect(pair.firstDirect())
        batchInstalledAppsStore(installedPairs, out)
        out
        }
    }
    val installedById = rememberDirect(installedPairs) {
        batchInstalledByIdCached(installedPairs) ?: runDirect {
        // Perf (v6.65.0): toMap lambda pass; fill the
        // table directly (later duplicate still wins).
        val out = LinkedHashMap<
            CatalogApp, InstalledInfo>()
        for (pair in installedPairs) {
            out[pair.firstDirect()] = pair.secondDirect()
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
    val updatableIds = rememberDirect(installedById) {
        batchUpdatableCached(installedById) ?: runDirect {
        val ids = hashSetDirect<String>(installedById.sizeDirect() * 2)
        for ((app, info) in installedById) {
            if (!app.isExternal && hasUpdateDirect(app, info)) {
                ids.addDirect(app.id)
            }
        }
        batchUpdatableStore(installedById, ids)
        ids
        }
    }
    fun updatable(app: CatalogApp): Boolean =
        app.id in updatableIds
    val batchLists = rememberDirect(
        installedApps, updatableIds, filter,
        state.batchSelection,
    ) {
        batchListsCached(
            installedApps, updatableIds, filter,
            state.batchSelection,
        ) ?: runDirect {
        val visible = arrayListDirect<CatalogApp>(installedApps.sizeDirect())
        val selected = arrayListDirect<CatalogApp>(installedApps.sizeDirect())
        val selectedUpdatable =
            arrayListDirect<CatalogApp>(installedApps.sizeDirect())
        for (app in installedApps) {
            val canUpdate = app.id in updatableIds
            val shown = when (filter) {
                "有更新" -> canUpdate
                "已最新" -> !canUpdate
                else -> true
            }
            if (shown) visible.addDirect(app)
            if (app.id in state.batchSelection) {
                selected.addDirect(app)
                if (canUpdate) selectedUpdatable.addDirect(app)
            }
        }
        val builtLists =
            tripleDirect(visible, selected, selectedUpdatable)
        batchListsStore(
            installedApps, updatableIds, filter,
            state.batchSelection, builtLists,
        )
        builtLists
        }
    }
    val visible = batchLists.firstDirect()
    val selected = batchLists.secondDirect()
    val selectedUpdatable = batchLists.third
    val operation = state.batchOperation

    // Drop stale picks (uninstalled / left the catalog) once,
    // so the persisted selection never points at ghosts.
    launchedEffectDirect(installedApps.sizeDirect()) {
        // Perf (v6.65.0): map + toSet copied twice;
        // fill the id set directly.
        val installedIds =
            linkedHashSetDirect<String>(installedApps.sizeDirect() * 2)
        for (app in installedApps) {
            installedIds.addDirect(app.id)
        }
        val pruned = BatchSelectionStore.pruneBatchSelectionStoreEntry(
            context, installedIds,
        )
        if (pruned > 0) state.refreshBatchEntry()
    }

    // Batch uninstall queue: Android confirms one app at a
    // time; each return records done/skipped from reality
    // (still installed = the user cancelled that one) and
    // launches the next.
    var uninstallQueue by rememberDirect {
        mutableStateDirect<List<CatalogApp>>(emptyListDirect())
    }
    var uninstallLauncher:
        androidx.activity.result.ActivityResultLauncher<Intent>? =
        null
    uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val finished = uninstallQueue.firstDirectOrNull()
        val rest = uninstallQueue.dropDirect(1)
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
                },
            )
        }
        val next = rest.firstDirectOrNull()
        if (next != null) {
            state.markBatchStatusEntry(
                next.id, SharedBatchItemStatusRunning,
            )
            try {
                val intent = uninstallIntentOrNullEntry(next.packageName)
                    ?: throw illegalStateDirect("bad package")
                uninstallLauncher?.launch(intent)
            } catch (_: Exception) {
                state.markBatchStatusEntry(
                    next.id, SharedBatchItemStatusFailed,
                )
                uninstallQueue = emptyListDirect()
                feedback = "调不起系统卸载界面，批量卸载停下了。" +
                    "剩下的可以逐个在已装清单里卸。"
            }
        } else if (finished != null) {
            feedback = "批量卸载处理完了。结果记在上面的" +
                "操作记录里，跳过的就是你在系统界面取消的。"
        }
    }

    AppColumnFillMaxSize {
        SubTopBarDirect("批量管理", onBack)
        if (installedApps.isEmptyDirect()) {
            EmptyStateDirect(
                icon = IconApps,
                title = "还没装目录里的 App",
                subtitle = "装了之后能在这里批量更新、" +
                    "批量卸载，或者导出一份已装清单。",
            )
            return@AppColumnFillMaxSize
        }
        AppPageList16 {
            itemDirect(key = "batch-summary", contentType = "batch-summary") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            "已装 ${installedApps.sizeDirect()} 个，" +
                                "其中 ${updatableIds.sizeDirect()} 个有新版。" +
                                "已勾选 ${selected.sizeDirect()} 个" +
                                if (selectedUpdatable.isNotEmptyDirect()) {
                                    "，里面 ${selectedUpdatable.sizeDirect()} 个能更新。"
                                } else {
                                    "。"
                                },
                        )
                        SpacerH10Entry()
                        AppFlowRowFillSpaced8 {
                            for (name in BATCH_FILTERS) {
                                AppFilterChipEntry(
                                    selected = filter == name,
                                    onClick = {
                                        filter = name
                                        hapticsTickDirect()
                                    },
                                    label = { AppPlainTextEntry(name) }, border = appFilterChipBorderEntry(true, filter == name),
                                )
                            }
                            AppFilterChipEntry(
                                selected = false,
                                onClick = {
                                    state.selectBatchAllEntry(
                                        // Perf (v6.66.0):
                                        // map copied; collect
                                        // ids directly.
                                        runDirect {
                                            val out =
                                                arrayListDirect<String>(
                                                    visible.sizeDirect(),
                                                )
                                            for (app in visible) {
                                                out.addDirect(app.id)
                                            }
                                            out
                                        },
                                    )
                                    feedback = "已全选当前" +
                                        "列表的 ${visible.sizeDirect()} 个。"
                                },
                                label = { AppPlainTextEntry("全选当前列表") }, border = appFilterChipBorderEntry(true, false),
                            )
                            AppFilterChipEntry(
                                selected = false,
                                onClick = {
                                    state.invertBatchSelectionEntry(
                                        runDirect {
                                            val out =
                                                arrayListDirect<String>(
                                                    visible.sizeDirect(),
                                                )
                                            for (app in visible) {
                                                out.addDirect(app.id)
                                            }
                                            out
                                        },
                                    )
                                    feedback = "已反选当前列表。"
                                },
                                label = { AppPlainTextEntry("反选") }, border = appFilterChipBorderEntry(true, false),
                            )
                            if (selected.isNotEmptyDirect()) {
                                AppFilterChipEntry(
                                    selected = false,
                                    onClick = {
                                        state.clearBatchSelectionEntry()
                                        feedback = "勾选已清空。"
                                    },
                                    label = { AppPlainTextEntry("清空勾选") }, border = appFilterChipBorderEntry(true, false),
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
                                    selectedUpdatable.isNotEmptyDirect(),
                            ) {
                                AppIconEntry(
                                    IconSystemUpdate,
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    "批量更新（" +
                                        selectedUpdatable.sizeDirect() + "）",
                                )
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    showUninstallConfirm = true
                                },
                                enabled = selected.isNotEmptyDirect(), borderEnabled = selected.isNotEmptyDirect(),
                            ) {
                                AppIconEntry(
                                    IconDelete,
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    "批量卸载（" +
                                        selected.sizeDirect() + "）",
                                )
                            }
                            AppOutlinedButtonEntry(
                                onClick = { showExport = true },
                            ) {
                                AppIconEntry(
                                    IconShare,
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry("导出清单")
                            }
                        }
                        AppFadeVisibilityEntry(feedback != null) {
                            AppBodySemiBoldTextEntry(
                                feedback ?: "",
                                color = appPrimaryColorEntry(),
                                modifier = Modifier
                                    .thenDirect(SharedPaddingTop10),
                            )
                        }
                    }
                }
            }
            if (operation != null) {
                itemDirect(key = "batch-operation", contentType = "batch-operation") {
                    GroupCard {
                        AppColumnPadding18 {
                            AppCenterRowEntry(
                            ) {
                                AppIconEntry(
                                    IconHistory,
                                    tint = appPrimaryColorEntry(),
                                )
                                SpacerW8Entry()
                                AppTitleSemiBoldTextEntry(
                                    "最近一次批量操作",
                                    modifier = sharedWeightEntry(1f),
                                )
                                AppSmallTextEntry(
                                    formatDateTimeEntry(
                                        operation.startedAtMillis,
                                    ),
                                    color = appOnSurfaceVariantColorEntry(),
                                )
                            }
                            SpacerH6Entry()
                            AppTextDirect(
                                operation.summaryText(),
                                style = sharedTextStyleEntry(1, SharedFontWeightMedium),
                            )
                            SpacerH8Entry()
                            val progress by animateFloatDirect(
                                targetValue =
                                    operation.progressPercent /
                                        100f,
                                animationSpec = SharedFloatSpring,
                                label = "batch-progress",
                            )
                            AppLinearProgressEntry(
                                progress = { progress },
                                modifier = SharedFillMaxWidthHeight8
                                    .thenDirect(sharedClipModifierEntry(
                                        appExtraSmallShapeEntry())),
                            )
                            for (id in operation.appIds) {
                                val app = appsById[id]
                                SpacerH6Entry()
                                AppCenterRowEntry(
                                ) {
                                    AppBodyTextEntry(
                                        app?.name ?: id,
                                        modifier = sharedWeightEntry(1f),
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
                                                .label,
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
                                            val remaining = runDirect {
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
                                                        out.addDirect(app)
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
                                                remaining.isEmptyDirect()
                                            ) {
                                                "剩下的都已经是" +
                                                    "最新版了，" +
                                                    "不用再下。"
                                            } else {
                                                "已重新排队 " +
                                                    remaining.sizeDirect() +
                                                    " 个更新，" +
                                                    "去下载队列看进度。"
                                            }
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconRefresh,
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
            if (visible.isEmptyDirect()) {
                itemDirect(key = "batch-empty", contentType = "batch-empty") {
                    EmptyStateDirect(
                        icon = IconCheckCircle,
                        title = if (filter == "有更新") {
                            "没有可更新的已装 App"
                        } else {
                            "这个筛选下没有 App"
                        },
                        subtitle = "换个筛选看看，或者等目录" +
                            "刷新出新版再回来批量更新。",
                    )
                }
            }
            val shownBatch = if (showAllBatch) {
                visible
            } else {
                visible.takeCachedDirect(15)
            }
            itemsDirect(shownBatch, key = { it.listKey }, contentType = { "app" }) { app ->
                val info = installedById[app]
                val canUpdate = updatable(app)
                val checked = app.id in state.batchSelection
                AppCardEntry(
                    onClick = { state.toggleBatchSelectionEntry(app) },
                    modifier = sharedAnimateItem().thenDirect(SharedFillMaxWidth),
                    shape = appLargeShapeEntry(),
                    containerColor = if (checked) { appSecondaryContainerColorEntry() } else { appSurfaceContainerLowColorEntry() },
                ) {
                    AppCenterRowEntry(
                        modifier = SharedPaddingH14V12,
                    ) {
                        AppCheckboxEntry(
                            checked = checked,
                            onCheckedChange = {
                                state.toggleBatchSelectionEntry(app)
                            },
                        )
                        AppIconEntry(app, size = 44)
                        SpacerW12Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSemiBoldTextEntry(
                                app.name,
                            )
                            AppBodyTextEntry(
                                "已装 " +
                                    (info?.versionName ?: "未知版本") +
                                    " · 目录 " + app.versionName +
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
                                color = appOnSurfaceVariantColorEntry(),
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
                                    color = appPrimaryColorEntry(),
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
                                    "查看 " + app.name + " 详情",
                            )
                        }
                    }
                }
            }
            if (visible.sizeDirect() > 15) {
                itemDirect(key = "batch-expand", contentType = "batch-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllBatch = !showAllBatch
                            hapticsTickDirect()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllBatch) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.sizeDirect() + " 个"
                            },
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
        val batchConfirm = rememberDirect(
            selectedUpdatable, state.ignoredUpdates,
        ) {
            batchConfirmCached(
                selectedUpdatable, state.ignoredUpdates,
            )
        }
        val totalBytes = batchConfirm.firstDirect()
        val ignoredCount = batchConfirm.secondDirect()
        AppAlertDialogEntry(
            onDismissRequest = { showUpdateConfirm = false },
            title = {
                AppPlainTextEntry(
                    "批量更新 ${selectedUpdatable.sizeDirect()} 个？",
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
                            },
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
                            runDirect {
                                val out = arrayListDirect<String>(
                                    selectedUpdatable.sizeDirect(),
                                )
                                for (app in selectedUpdatable) {
                                    out.addDirect(app.id)
                                }
                                out
                            },
                        )
                        for (app in selectedUpdatable) {
                            state.downloadEntry(app)
                        }
                        feedback = "已排队更新 " +
                            selectedUpdatable.sizeDirect() +
                            " 个，去「我的 → 下载队列」" +
                            "看进度，下好逐个点安装。"
                        hapticsDoubleClickDirect()
                    },
                ) { AppPlainTextEntry("开始更新") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { showUpdateConfirm = false },
                ) { AppPlainTextEntry("取消") }
            },
        )
    }

    if (showUninstallConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = { showUninstallConfirm = false },
            title = { AppPlainTextEntry("批量卸载 ${selected.sizeDirect()} 个？") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        // Perf (v6.66.0): joinToString
                        // lambda pass; build directly.
                        buildStringDirect {
                            var first = true
                            for (app in selected) {
                                if (!first) appendDirect("、")
                                first = false
                                appendDirect(app.name)
                            }
                        } +
                            "。\n系统会逐个弹卸载确认，每个" +
                            "都要你点一次；中途取消某个，" +
                            "后面的还会继续问，取消的会记成" +
                            "「已跳过」。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。",
                    )
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        showUninstallConfirm = false
                        state.startBatchEntry(
                            BatchOperation.UNINSTALL,
                            runDirect {
                                val out = arrayListDirect<String>(
                                    selected.sizeDirect(),
                                )
                                for (app in selected) {
                                    out.addDirect(app.id)
                                }
                                out
                            },
                        )
                        uninstallQueue = selected
                        val first = selected.firstDirectOrNull()
                        if (first != null) {
                            state.markBatchStatusEntry(
                                first.id,
                                BatchItemStatus.RUNNING,
                            )
                            try {
                                val intent = uninstallIntentOrNullEntry(
                                    first.packageName,
                                ) ?: throw illegalStateDirect(
                                    "bad package",
                                )
                                uninstallLauncher?.launch(intent)
                            } catch (_: Exception) {
                                state.markBatchStatusEntry(
                                    first.id,
                                    BatchItemStatus.FAILED,
                                )
                                uninstallQueue = emptyListDirect()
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
            },
        )
    }

    if (showExport) {
        val exportApps = if (selected.isNotEmptyDirect()) {
            selected
        } else {
            installedApps
        }
        // Perf (v6.53.0): as in the health check,
        // fill the installed map directly instead
        // of mapNotNull pairs + toMap.
        val installedById = LinkedHashMap<String,
            com.tuxunopen.android.data.InstalledInfo>()
        for (app in exportApps) {
            val info = state.installedEntry(app) ?: continue
            installedById[app.id] = info
        }
        val entries = InstalledListExport.build(
            exportApps,
            installedById,
        )
        val summary = InstalledListExport.summarizeInstalledListExportEntry(entries)
        AppAlertDialogEntry(
            onDismissRequest = { showExport = false },
            title = { AppPlainTextEntry("导出已装清单") },
            text = {
                AppColumnSpaced8(modifier = Modifier.verticalScrollWithScrollbarEntry()) {
                    AppBodyTextEntry(
                        (if (selected.isNotEmptyDirect()) {
                            "导出勾选的 ${entries.sizeDirect()} 个。"
                        } else {
                            "没勾选，导出全部已装的 " +
                                "${entries.sizeDirect()} 个。"
                        }) + summary.summaryText() +
                            "。文本版适合发给人看，JSON 版" +
                            "适合存档或换手机对照。",
                    )
                    AppButtonEntry(
                        onClick = {
                            val text = InstalledListExport
                                .exportText(entries)
                            state.startBatchEntry(
                                BatchOperation.EXPORT,
                                // Perf (v6.66.0): map
                                // copied; collect directly.
                                runDirect {
                                    val out =
                                        arrayListDirect<String>(
                                            entries.sizeDirect(),
                                        )
                                    for (entry in entries) {
                                        out.addDirect(entry.appId)
                                    }
                                    out
                                },
                            )
                            for (entry in entries) {
                                state.markBatchStatusEntry(
                                    entry.appId,
                                    BatchItemStatus.DONE,
                                )
                            }
                            try {
                                context.safeStartActivityEntry(
                                    createChooserDirect(
                                        intentDirect(
                                            SharedIntentActionSend,
                                        ).applyDirect {
                                            type = "text/plain"
                                            putExtra(
                                                SharedIntentExtraText,
                                                text,
                                            )
                                        },
                                        "分享已装清单",
                                    ),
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
                                        .exportText(entries),
                                )
                            ) {
                                "文本清单已复制，粘贴到哪都行。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            showExport = false
                            hapticsTickDirect()
                        },
                        modifier = SharedFillMaxWidth,
                    ) { AppPlainTextEntry("复制文本清单") }
                    AppOutlinedButtonEntry(
                        onClick = {
                            feedback = if (tryCopyTextEntry(
                                    clipboard,
                                    InstalledListExport
                                        .exportJson(entries),
                                )
                            ) {
                                "JSON 清单已复制，存成文件" +
                                    "以后能对照。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            showExport = false
                            hapticsTickDirect()
                        },
                        modifier = SharedFillMaxWidth,
                    ) { AppPlainTextEntry("复制 JSON 清单") }
                }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { showExport = false }) {
                    AppPlainTextEntry("关闭")
                }
            },
        )
    }
}

// ---------------------------------------------------------------------
// Notification center: updates + downloads + catalog changes
// ---------------------------------------------------------------------

@Composable
fun NotificationCenterScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    var unreadOnly by rememberSaveableFalseStateEntry()
    var feedback by rememberNullState<String>()
    var showClearConfirm by rememberFalseStateEntry()

    launchedEffectDirect(Unit) { state.refreshInboxEntry() }

    val all = state.inbox
    // Slim (v6.14.0): each inbox row scanned the whole
    // catalog by id; one remembered index serves them.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsByIdEntry()
    // Slim (v5.5.0): inbox keeps up to 100 entries and all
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
    val inboxPair = rememberDirect(all, unreadOnly) {
        inboxCached(all, unreadOnly)
    }
    val visible = inboxPair.firstDirect()
    val unread = inboxPair.secondDirect()

    AppColumnFillMaxSize {
        SubTopBarDirect("通知中心", onBack)
        AppPageList16 {
            itemDirect(key = "inbox-summary", contentType = "inbox-summary") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            if (all.isEmptyDirect()) {
                                "暂时没有通知"
                            } else if (unread > 0) {
                                "有 $unread 条未读，共 ${all.sizeDirect()} 条"
                            } else {
                                "全部读完了，共 ${all.sizeDirect()} 条"
                            },
                        )
                        SpacerH10Entry()
                        AppFlowRowFillSpaced8 {
                            AppFilterChipEntry(
                                selected = unreadOnly,
                                onClick = {
                                    unreadOnly = !unreadOnly
                                    hapticsTickDirect()
                                },
                                label = { AppPlainTextEntry("只看未读") }, border = appFilterChipBorderEntry(true, unreadOnly),
                            )
                        }
                        if (all.isNotEmptyDirect()) {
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
                                            IconCheckCircle,
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry(
                                            "全部标已读",
                                        )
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
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            val removed = state
                                                .clearReadInbox()
                                            feedback =
                                                "已清掉 $removed 条" +
                                                    "已读通知。"
                                        },
                                    ) {
                                        AppIconEntry(
                                            IconDeleteSweep,
                                        )
                                        SpacerW6Entry()
                                        AppPlainTextEntry("清掉已读")
                                    }
                                }
                                AppOutlinedButtonEntry(
                                    onClick = {
                                        showClearConfirm = true
                                    },
                                ) {
                                    AppIconEntry(
                                        IconDelete,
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
                                    .thenDirect(SharedPaddingTop10),
                            )
                        }
                    }
                }
            }
            if (visible.isEmptyDirect()) {
                itemDirect(key = "inbox-empty", contentType = "inbox-empty") {
                    EmptyStateDirect(
                        icon = IconNotifications,
                        title = when {
                            all.isEmptyDirect() -> "还没有通知"
                            unreadOnly -> "没有未读通知"
                            else -> "这类通知还没有"
                        },
                        subtitle = "已装 App 出新版、下载完成、" +
                            "目录新增或下架时，会记到这里。",
                    )
                }
            }
            val shownInbox = if (showAllInbox) {
                visible
            } else {
                visible.takeCachedDirect(15)
            }
            itemsIndexedDirect(shownInbox, key = { index, entry -> "inbox-" + entry.id + "-" + index }, contentType = { _, _ -> "app" }) { _, entry ->
                val app = entry.appId?.letDirect { id ->
                    appsById[id]
                }
                AppCardEntry(
                    onClick = {
                        state.markInboxReadEntry(entry)
                        if (app != null) {
                            onApp(app)
                        } else {
                            feedback = if (entry.appId != null) {
                                "这个 App 已经不在目录里了，" +
                                    "通知已标已读。"
                            } else {
                                "这条是目录整体变化，" +
                                    "去「我的 → 目录变更中心」" +
                                    "看细节。已标已读。"
                            }
                        }
                        hapticsTickDirect()
                    },
                    modifier = sharedAnimateItem().thenDirect(SharedFillMaxWidth),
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
                            modifier = SharedSize24,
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
                                    modifier = sharedWeightEntry(1f),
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
                            if (entry.body.isNotBlankDirect()) {
                                AppBodyTextEntry(
                                    entry.body,
                                    color = appOnSurfaceVariantColorEntry(),
                                )
                            }
                            AppSmallTextEntry(
                                entry.kind.label + " · " +
                                    formatDateTimeEntry(
                                        entry.timeMillis,
                                    ) +
                                    if (app != null) {
                                        " · 点开看 " + app.name
                                    } else {
                                        ""
                                    },
                                color = appOnSurfaceVariantColorEntry(),
                            )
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
                                    "删掉通知：" + entry.title,
                            )
                        }
                    }
                }
            }
            if (visible.sizeDirect() > 15) {
                itemDirect(key = "inbox-expand", contentType = "inbox-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllInbox = !showAllInbox
                            hapticsTickDirect()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllInbox) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.sizeDirect() + " 个"
                            },
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AppAlertDialogEntry(
            onDismissRequest = { showClearConfirm = false },
            title = { AppPlainTextEntry("清空全部通知？") },
            text = {
                AppPlainTextEntry(
                    "共 ${all.sizeDirect()} 条都会删掉，包括未读的。" +
                        "删了找不回来，但新的更新、下载和" +
                        "目录变化还会继续记进来。",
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
            },
        )
    }
}

// ---------------------------------------------------------------------
// Performance: image preload settings (settings page card)
// ---------------------------------------------------------------------

@Composable
fun PreloadSettingsCard(state: StoreState) {
    val context = appContextEntry()
    val settings = state.settings
    val policy = settings.imagePreloadPolicyOption
    var cacheTick by rememberZeroIntStateEntry()
    // Slim (v6.7.0): the cached count scanned the catalog
    // and the total count re-ran uncached on every
    // recomposition; one remembered pass counts both,
    // numbers unchanged.
    val iconCounts = rememberDirect(state.apps, cacheTick) {
        // Perf (v10.14.0): central total; entering
        // settings rescanned the catalog to count
        // icon-bearing apps. Same total.
        val total = state.iconUrlTotalEntry()
        // Perf (v10.7.0): one directory listing
        // instead of a stat per catalog app; the
        // cached/total numbers are unchanged.
        val cached = IconPreloader.countCachedIconsIconPreloaderEntry(
            context, state.apps, countBlankUrls = true,
        )
        cached to total
    }
    val cachedIcons = iconCounts.firstDirect()
    val totalIcons = iconCounts.secondDirect()
    val iconCacheBytes = rememberDirect(cacheTick, state.apps) {
        // Perf (v10.10.0): icons dir only, not the
        // whole storage usage walk. Same bytes.
        StorageManager.iconCacheBytesStorageManagerEntry(context)
    }
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconSpeed,
                tint = appPrimaryColorEntry(),
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "图片预加载",
                )
                AppBodyTextEntry(
                    IconPreloader.policySummaryIconPreloaderEntry(
                        policy,
                        settings.imagePreloadCount,
                        settings.preloadScreenshots,
                    ) +
                        "提前拉好图标，滑列表时不用等图片" +
                        "一张张出来；关掉最省流量。",
                    color = appOnSurfaceVariantColorEntry(),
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
                    label = { AppPlainTextEntry(option.label) }, border = appFilterChipBorderEntry(true, policy == option),
                )
            }
        }
        AppSmallTextEntry(
            policy.description + "。离线模式开着时，" +
                "不管这里选什么都不预加载。",
            color = appOnSurfaceVariantColorEntry(),
            modifier = SharedPaddingTop4,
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
                            },
                        )
                    }, border = appFilterChipBorderEntry(true, settings.imagePreloadCount == count),
                )
            }
        }
        SpacerH6Entry()
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth
                .semanticsDirect(mergeDescendants = true) {
                    contentDescription =
                        "连截图一起预加载。" +
                            if (settings.preloadScreenshots) {
                                "已开启"
                            } else {
                                "已关闭"
                            }
                }
                .clickableDirect(role = SharedRoleSwitch) {
                    state.updatePreloadScreenshotsEntry(
                        !settings.preloadScreenshots,
                    )
                }
                .thenDirect(SharedPaddingVertical6),
        ) {
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppLargeTextEntry(
                    "连截图一起预加载",
                )
                AppBodyTextEntry(
                    "详情页的截图也提前拉好。截图比图标大，" +
                        "流量贵时别开。",
                    color = appOnSurfaceVariantColorEntry(),
                )
            }
            AppSwitchEntry(
                checked = settings.preloadScreenshots,
                onCheckedChange = {
                    state.updatePreloadScreenshotsEntry(it)
                },
            )
        }
        SpacerH8Entry()
        AppBodyTextEntry(
            "图标缓存：目录里 $totalIcons 个 App 有图标，" +
                "已缓存 $cachedIcons 个，缓存共占 " +
                formatSizeEntry(iconCacheBytes) +
                "。启动时先用上次缓存的目录立刻显示，" +
                "再在后台拉最新目录，所以打开商店不用干等。",
            color = appOnSurfaceVariantColorEntry(),
        )
        if (totalIcons > 0) {
            SpacerH6Entry()
            val share by animateFloatDirect(
                targetValue = cachedIcons.toFloatDirect() / totalIcons,
                animationSpec = SharedFloatSpring,
                                label = "preload-cache-share",
            )
            AppLinearProgressEntry(
                progress = { share },
                modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry()),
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
                        IconWifi,
                    )
                }
                SpacerW6Entry()
                AppPlainTextEntry(
                    if (state.preloadRunning) {
                        "预加载中…"
                    } else {
                        "立即预加载"
                    },
                )
            }
            AppOutlinedButtonEntry(
                onClick = {
                    val result =
                        StorageManager.cleanIconsStorageManagerEntry(context)
                    cacheTick++
                    hapticsTickDirect()
                    state.updatePreloadNoteEntry(
                        "图标缓存已清掉，释放 " +
                            formatSizeEntry(result.freedBytes) +
                            "。之后滑到哪会重新拉到哪。",
                    )
                },
            ) {
                AppIconEntry(
                    IconDeleteSweep,
                )
                SpacerW6Entry()
                AppPlainTextEntry("清图标缓存")
            }
        }
        AppFadeVisibilityEntry(state.preloadNote != null) {
            AppBodySemiBoldTextEntry(
                state.preloadNote ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingTop8,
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
    List<com.tuxunopen.android.data.InboxEntry>? = null
private var inboxUnreadOnly = false
private var inboxCache: Pair<
    List<com.tuxunopen.android.data.InboxEntry>,
    Int,
    >? = null

private fun inboxCached(
    all: List<com.tuxunopen.android.data.InboxEntry>,
    unreadOnly: Boolean,
): Pair<
    List<com.tuxunopen.android.data.InboxEntry>,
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
            com.tuxunopen.android.data.InboxEntry>()
        for (entry in all) {
            if (!entry.read) {
                out.addDirect(entry)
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

private fun batchInstalledAppsCached(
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

private fun batchInstalledAppsStore(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
    built: List<CatalogApp>,
) {
    batchPairsSource = pairs
    batchAppsCache = built
}

private fun batchInstalledByIdCached(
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

private fun batchInstalledByIdStore(
    pairs: List<Pair<CatalogApp, InstalledInfo>>,
    built: Map<CatalogApp, InstalledInfo>,
) {
    batchByIdPairsSource = pairs
    batchByIdCache = built
}

private fun batchUpdatableCached(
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

private fun batchUpdatableStore(
    byId: Map<CatalogApp, InstalledInfo>,
    built: Set<String>,
) {
    batchUpdatableSource = byId
    batchUpdatableCache = built
}

private fun batchListsCached(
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

private fun batchListsStore(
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
    List<com.tuxunopen.android.data.CatalogApp>? = null
private var batchConfirmIgnored: Set<String>? = null
private var batchConfirmCache:
    Triple<Long, Int, String>? = null

private fun batchConfirmCached(
    selectedUpdatable:
        List<com.tuxunopen.android.data.CatalogApp>,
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
        bytes += app.apkSize.coerceAtLeastDirect(0L)
        if (app.id in ignoredUpdates) ignored++
    }
    // Perf (v6.66.0): joinToString lambda pass;
    // build directly.
    val names = buildStringDirect {
        var first = true
        for (app in selectedUpdatable) {
            if (!first) appendDirect("、")
            first = false
            appendDirect(app.name)
            appendDirect(" ")
            appendDirect(app.versionName)
        }
    }
    val built = tripleDirect(bytes, ignored, names)
    batchConfirmSource = selectedUpdatable
    batchConfirmIgnored = ignoredUpdates
    batchConfirmCache = built
    return built
}
