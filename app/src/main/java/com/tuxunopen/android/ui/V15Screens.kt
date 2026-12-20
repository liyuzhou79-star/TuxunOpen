@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.sortByDirect
import com.tuxunopen.android.data.lowercaseDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.buildStringDirect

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
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform
        .LocalClipboardManager.current
    var filter by rememberSaveable { mutableStateOf("全部") }
    var feedback by rememberNullState<String>()
    var showUpdateConfirm by rememberFalseState()
    var showUninstallConfirm by rememberFalseState()
    var showExport by rememberFalseState()
    // Slim (v6.14.0): operation progress rows scanned the
    // whole catalog per id on every progress tick.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsById()

    // Slim (v5.5.0): filter+sort re-ran over the whole
    // catalog on every recomposition; cache it. The list
    // defaults to first 15; select-all still covers all.
    var showAllBatch by remember(filter) {
        mutableStateOf(false)
    }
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
    val installedPairs = state.installedPairs()
    val installedApps = remember(installedPairs) {
        // Perf (v10.25.0): re-entry caches keyed
        // by the installed-pairs identity (and
        // filter/selection below); same lists.
        batchInstalledAppsCached(installedPairs) ?: run {
        // Perf (v6.65.0): map copied the apps;
        // collect directly. Same apps, same order.
        val out = ArrayList<CatalogApp>(
            installedPairs.size,
        )
        for (pair in installedPairs) out.add(pair.first)
        batchInstalledAppsStore(installedPairs, out)
        out
        }
    }
    val installedById = remember(installedPairs) {
        batchInstalledByIdCached(installedPairs) ?: run {
        // Perf (v6.65.0): toMap lambda pass; fill the
        // table directly (later duplicate still wins).
        val out = LinkedHashMap<
            CatalogApp, InstalledInfo>()
        for (pair in installedPairs) {
            out[pair.first] = pair.second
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
    val updatableIds = remember(installedById) {
        batchUpdatableCached(installedById) ?: run {
        val ids = HashSet<String>(installedById.size * 2)
        for ((app, info) in installedById) {
            if (!app.isExternal && hasUpdate(app, info)) {
                ids.add(app.id)
            }
        }
        batchUpdatableStore(installedById, ids)
        ids
        }
    }
    fun updatable(app: CatalogApp): Boolean =
        app.id in updatableIds
    val batchLists = remember(
        installedApps, updatableIds, filter,
        state.batchSelection,
    ) {
        batchListsCached(
            installedApps, updatableIds, filter,
            state.batchSelection,
        ) ?: run {
        val visible = ArrayList<CatalogApp>(installedApps.size)
        val selected = ArrayList<CatalogApp>(installedApps.size)
        val selectedUpdatable =
            ArrayList<CatalogApp>(installedApps.size)
        for (app in installedApps) {
            val canUpdate = app.id in updatableIds
            val shown = when (filter) {
                "有更新" -> canUpdate
                "已最新" -> !canUpdate
                else -> true
            }
            if (shown) visible.add(app)
            if (app.id in state.batchSelection) {
                selected.add(app)
                if (canUpdate) selectedUpdatable.add(app)
            }
        }
        val builtLists =
            Triple(visible, selected, selectedUpdatable)
        batchListsStore(
            installedApps, updatableIds, filter,
            state.batchSelection, builtLists,
        )
        builtLists
        }
    }
    val visible = batchLists.first
    val selected = batchLists.second
    val selectedUpdatable = batchLists.third
    val operation = state.batchOperation

    // Drop stale picks (uninstalled / left the catalog) once,
    // so the persisted selection never points at ghosts.
    LaunchedEffect(installedApps.size) {
        // Perf (v6.65.0): map + toSet copied twice;
        // fill the id set directly.
        val installedIds =
            LinkedHashSet<String>(installedApps.size * 2)
        for (app in installedApps) {
            installedIds.add(app.id)
        }
        val pruned = BatchSelectionStore.prune(
            context, installedIds,
        )
        if (pruned > 0) state.refreshBatch()
    }

    // Batch uninstall queue: Android confirms one app at a
    // time; each return records done/skipped from reality
    // (still installed = the user cancelled that one) and
    // launches the next.
    var uninstallQueue by remember {
        mutableStateOf<List<CatalogApp>>(emptyListDirect())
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
        state.refreshInstalled()
        if (finished != null) {
            val stillThere = state.installed(finished) != null
            state.markBatchStatus(
                finished.id,
                if (stillThere) {
                    BatchItemStatus.SKIPPED
                } else {
                    BatchItemStatus.DONE
                },
            )
        }
        val next = rest.firstDirectOrNull()
        if (next != null) {
            state.markBatchStatus(
                next.id, BatchItemStatus.RUNNING,
            )
            try {
                val intent = uninstallIntentOrNull(next.packageName)
                    ?: throw IllegalStateException("bad package")
                uninstallLauncher?.launch(intent)
            } catch (_: Exception) {
                state.markBatchStatus(
                    next.id, BatchItemStatus.FAILED,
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

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("批量管理", onBack)
        if (installedApps.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.Apps,
                title = "还没装目录里的 App",
                subtitle = "装了之后能在这里批量更新、" +
                    "批量卸载，或者导出一份已装清单。",
            )
            return@Column
        }
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding16,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "batch-summary") {
                GroupCard {
                    Column(modifier = SharedPadding18) {
                        Text(
                            "已装 ${installedApps.size} 个，" +
                                "其中 ${updatableIds.size} 个有新版。" +
                                "已勾选 ${selected.size} 个" +
                                if (selectedUpdatable.isNotEmptyDirect()) {
                                    "，里面 ${selectedUpdatable.size} 个能更新。"
                                } else {
                                    "。"
                                },
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(SharedHeight10)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            modifier = SharedFillMaxWidth,
                            verticalArrangement = SpacedBy8,
                        ) {
                            for (name in BATCH_FILTERS) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected = filter == name,
                                    onClick = {
                                        filter = name
                                        Haptics.tick()
                                    },
                                    label = { Text(name) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, filter == name),
                                    shapes = appFilterChipShapes(),
                                )
                            }
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected = false,
                                onClick = {
                                    state.selectBatchAll(
                                        // Perf (v6.66.0):
                                        // map copied; collect
                                        // ids directly.
                                        run {
                                            val out =
                                                ArrayList<String>(
                                                    visible.size,
                                                )
                                            for (app in visible) {
                                                out.add(app.id)
                                            }
                                            out
                                        },
                                    )
                                    feedback = "已全选当前" +
                                        "列表的 ${visible.size} 个。"
                                },
                                label = { Text("全选当前列表") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                                shapes = appFilterChipShapes(),
                            )
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected = false,
                                onClick = {
                                    state.invertBatchSelection(
                                        run {
                                            val out =
                                                ArrayList<String>(
                                                    visible.size,
                                                )
                                            for (app in visible) {
                                                out.add(app.id)
                                            }
                                            out
                                        },
                                    )
                                    feedback = "已反选当前列表。"
                                },
                                label = { Text("反选") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                                shapes = appFilterChipShapes(),
                            )
                            if (selected.isNotEmptyDirect()) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected = false,
                                    onClick = {
                                        state.clearBatchSelection()
                                        feedback = "勾选已清空。"
                                    },
                                    label = { Text("清空勾选") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                                    shapes = appFilterChipShapes(),
                                )
                            }
                        }
                        Spacer(SharedHeight12)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            modifier = SharedFillMaxWidth,
                            verticalArrangement = SpacedBy8,
                        ) {
                            Button(
                                colors = appButtonColors(),
                                onClick = {
                                    showUpdateConfirm = true
                                },
                                enabled =
                                    selectedUpdatable.isNotEmptyDirect(),
                                shapes = appButtonShapes(), elevation = appButtonElevation(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.SystemUpdate,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth6)
                                Text(
                                    "批量更新（" +
                                        selectedUpdatable.size + "）",
                                )
                            }
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = {
                                    showUninstallConfirm = true
                                },
                                enabled = selected.isNotEmptyDirect(),
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(selected.isNotEmptyDirect()),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth6)
                                Text(
                                    "批量卸载（" +
                                        selected.size + "）",
                                )
                            }
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = { showExport = true },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth6)
                                Text("导出清单")
                            }
                        }
                        AnimatedVisibility(

                            visible = feedback != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Text(
                                feedback ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = Modifier
                                    .then(SharedPaddingTop10),
                            )
                        }
                    }
                }
            }
            if (operation != null) {
                item(key = "batch-operation") {
                    GroupCard {
                        Column(modifier = SharedPadding18) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .primary,
                                )
                                Spacer(SharedWidth8)
                                Text(
                                    "最近一次批量操作",
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    formatDateTime(
                                        operation.startedAtMillis,
                                    ),
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(SharedHeight6)
                            Text(
                                operation.summaryText(),
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(SharedHeight8)
                            val progress by animateFloatAsState(
                                targetValue =
                                    operation.progressPercent /
                                        100f,
                                animationSpec = SharedFloatSpring,
                                label = "batch-progress",
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = SharedFillMaxWidth
                                    .then(SharedHeight8)
                                    .then(sharedClipModifier(
                                        MaterialTheme.shapes
                                            .extraSmall)),
                                            color = appLinearProgressColor(),
                                            trackColor = appLinearProgressTrackColor(),
                                            strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                                            gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
                            )
                            for (id in operation.appIds) {
                                val app = appsById[id]
                                Spacer(SharedHeight6)
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    Text(
                                        app?.name ?: id,
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Badge(
                                        containerColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .secondaryContainer
                                            BatchItemStatus.FAILED ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .errorContainer
                                            BatchItemStatus.RUNNING ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .primaryContainer
                                            else -> MaterialTheme
                                                .colorScheme
                                                .surfaceContainerHigh
                                        },
                                        contentColor = when (
                                            operation.statusOf(id)
                                        ) {
                                            BatchItemStatus.DONE ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onSecondaryContainer
                                            BatchItemStatus.FAILED ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onErrorContainer
                                            BatchItemStatus.RUNNING ->
                                                MaterialTheme
                                                    .colorScheme
                                                    .onPrimaryContainer
                                            else -> MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant
                                        },
                                    ) {
                                        Text(
                                            operation.statusOf(id)
                                                .label,
                                        )
                                    }
                                }
                            }
                            Spacer(SharedHeight10)
                            FlowRow(
                                horizontalArrangement =
                                    SpacedBy8,
                                modifier = SharedFillMaxWidth,
                                verticalArrangement = SpacedBy8,
                            ) {
                                if (!operation.isFinished &&
                                    operation.operation ==
                                    BatchOperation.UPDATE
                                ) {
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            // Perf (v6.65.0):
                                            // mapNotNull + filter
                                            // copied twice;
                                            // collect the
                                            // updatable remainder
                                            // directly (id index
                                            // from v6.16.0).
                                            val remaining = run {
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
                                                        out.add(app)
                                                    }
                                                }
                                                out
                                            }
                                            state
                                                .retryBatchUnfinished()
                                            for (app in remaining) {
                                                state.download(app)
                                            }
                                            feedback = if (
                                                remaining.isEmptyDirect()
                                            ) {
                                                "剩下的都已经是" +
                                                    "最新版了，" +
                                                    "不用再下。"
                                            } else {
                                                "已重新排队 " +
                                                    remaining.size +
                                                    " 个更新，" +
                                                    "去下载队列看进度。"
                                            }
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = null,
                                        )
                                        Spacer(SharedWidth6)
                                        Text("重试未完成的")
                                    }
                                }
                                OutlinedButton(
                                    colors = appOutlinedButtonColors(),
                                    onClick = {
                                        state.clearBatchOperation()
                                        feedback =
                                            "操作记录已清除。"
                                    },
                                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                    contentPadding = SharedButtonContentPadding,
                                ) { Text("清除记录") }
                            }
                        }
                    }
                }
            }
            if (visible.isEmptyDirect()) {
                item(key = "batch-empty") {
                    EmptyState(
                        icon = Icons.Filled.CheckCircle,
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
            items(shownBatch, key = { it.listKey }, contentType = { "app" }) { app ->
                val info = installedById[app]
                val canUpdate = updatable(app)
                val checked = app.id in state.batchSelection
                Card(
                    onClick = { state.toggleBatchSelection(app) },
                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec).then(SharedFillMaxWidth),
                    shape = MaterialTheme.shapes.large,
                    colors = appCardColors(if (checked) {
                            MaterialTheme.colorScheme
                                .secondaryContainer
                        } else {
                            MaterialTheme.colorScheme
                                .surfaceContainerLow
                        }), elevation = appCardElevation(),
                ) {
                    Row(
                        modifier = Modifier.then(SharedPaddingH14V12),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            colors = appCheckboxColors(),
                            checked = checked,
                            onCheckedChange = {
                                state.toggleBatchSelection(app)
                            },
                        )
                        AppIcon(app, size = 44)
                        Spacer(SharedWidth12)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "已装 " +
                                    (info?.versionName ?: "未知版本") +
                                    " · 目录 " + app.versionName +
                                    " · " +
                                    formatSize(info?.apkBytes ?: 0L) +
                                    if (app.id in
                                        state.ignoredUpdates &&
                                        canUpdate
                                    ) {
                                        " · 已忽略更新"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            val download =
                                state.downloads[app.id]
                            if (download != null &&
                                download !is DownloadState.Idle
                            ) {
                                Text(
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
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                )
                            }
                        }
                        if (canUpdate) {
                            Badge(
                                containerColor = MaterialTheme
                                    .colorScheme.primaryContainer,
                                contentColor = MaterialTheme
                                    .colorScheme.onPrimaryContainer,
                            ) { Text("有新版") }
                        }
                        IconButton(colors = appIconButtonColors(), onClick = { onApp(app) }, shapes = appIconButtonShapes()) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription =
                                    "查看 " + app.name + " 详情",
                            )
                        }
                    }
                }
            }
            if (visible.size > 15) {
                item(key = "batch-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllBatch = !showAllBatch
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllBatch) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.size + " 个"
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
        val batchConfirm = remember(
            selectedUpdatable, state.ignoredUpdates,
        ) {
            batchConfirmCached(
                selectedUpdatable, state.ignoredUpdates,
            )
        }
        val totalBytes = batchConfirm.first
        val ignoredCount = batchConfirm.second
        AlertDialog(
            onDismissRequest = { showUpdateConfirm = false },
            title = {
                Text(
                    "批量更新 ${selectedUpdatable.size} 个？",
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        // Perf (v6.66.0): joinToString
                        // lambda pass; build directly.
                        batchConfirm.third +
                            "。\n安装包合计约 " +
                            formatSize(totalBytes) +
                            "，会进下载队列逐个下、校验好" +
                            "等你点安装，不会静默装。" +
                            if (ignoredCount > 0) {
                                "\n其中 $ignoredCount 个你之前" +
                                    "忽略了更新，这次勾选了" +
                                    "就照样更新。"
                            } else {
                                ""
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        showUpdateConfirm = false
                        state.startBatch(
                            BatchOperation.UPDATE,
                            // Perf (v6.66.0): map copied;
                            // collect ids directly.
                            run {
                                val out = ArrayList<String>(
                                    selectedUpdatable.size,
                                )
                                for (app in selectedUpdatable) {
                                    out.add(app.id)
                                }
                                out
                            },
                        )
                        for (app in selectedUpdatable) {
                            state.download(app)
                        }
                        feedback = "已排队更新 " +
                            selectedUpdatable.size +
                            " 个，去「我的 → 下载队列」" +
                            "看进度，下好逐个点安装。"
                        Haptics.doubleClick()
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("开始更新") }
            },
            dismissButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { showUpdateConfirm = false },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("取消") }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
        )
    }

    if (showUninstallConfirm) {
        AlertDialog(
            onDismissRequest = { showUninstallConfirm = false },
            title = { Text("批量卸载 ${selected.size} 个？") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        // Perf (v6.66.0): joinToString
                        // lambda pass; build directly.
                        buildStringDirect {
                            var first = true
                            for (app in selected) {
                                if (!first) append("、")
                                first = false
                                append(app.name)
                            }
                        } +
                            "。\n系统会逐个弹卸载确认，每个" +
                            "都要你点一次；中途取消某个，" +
                            "后面的还会继续问，取消的会记成" +
                            "「已跳过」。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        showUninstallConfirm = false
                        state.startBatch(
                            BatchOperation.UNINSTALL,
                            run {
                                val out = ArrayList<String>(
                                    selected.size,
                                )
                                for (app in selected) {
                                    out.add(app.id)
                                }
                                out
                            },
                        )
                        uninstallQueue = selected
                        val first = selected.firstDirectOrNull()
                        if (first != null) {
                            state.markBatchStatus(
                                first.id,
                                BatchItemStatus.RUNNING,
                            )
                            try {
                                val intent = uninstallIntentOrNull(
                                    first.packageName,
                                ) ?: throw IllegalStateException(
                                    "bad package",
                                )
                                uninstallLauncher?.launch(intent)
                            } catch (_: Exception) {
                                state.markBatchStatus(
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
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("开始卸载") }
            },
            dismissButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { showUninstallConfirm = false },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("取消") }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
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
            val info = state.installed(app) ?: continue
            installedById[app.id] = info
        }
        val entries = InstalledListExport.build(
            exportApps,
            installedById,
        )
        val summary = InstalledListExport.summarize(entries)
        AlertDialog(
            onDismissRequest = { showExport = false },
            title = { Text("导出已装清单") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                    verticalArrangement =
                        SpacedBy8,
                ) {
                    Text(
                        (if (selected.isNotEmptyDirect()) {
                            "导出勾选的 ${entries.size} 个。"
                        } else {
                            "没勾选，导出全部已装的 " +
                                "${entries.size} 个。"
                        }) + summary.summaryText() +
                            "。文本版适合发给人看，JSON 版" +
                            "适合存档或换手机对照。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            val text = InstalledListExport
                                .exportText(entries)
                            state.startBatch(
                                BatchOperation.EXPORT,
                                // Perf (v6.66.0): map
                                // copied; collect directly.
                                run {
                                    val out =
                                        ArrayList<String>(
                                            entries.size,
                                        )
                                    for (entry in entries) {
                                        out.add(entry.appId)
                                    }
                                    out
                                },
                            )
                            for (entry in entries) {
                                state.markBatchStatus(
                                    entry.appId,
                                    BatchItemStatus.DONE,
                                )
                            }
                            try {
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        Intent(
                                            Intent.ACTION_SEND,
                                        ).applyDirect {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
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
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("分享文本清单") }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            feedback = if (tryCopyText(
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
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("复制文本清单") }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            feedback = if (tryCopyText(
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
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("复制 JSON 清单") }
                }
            },
            confirmButton = {
                TextButton(colors = appTextButtonColors(), onClick = { showExport = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("关闭")
                }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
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
    var unreadOnly by rememberSaveableFalseState()
    var feedback by rememberNullState<String>()
    var showClearConfirm by rememberFalseState()

    LaunchedEffect(Unit) { state.refreshInbox() }

    val all = state.inbox
    // Slim (v6.14.0): each inbox row scanned the whole
    // catalog by id; one remembered index serves them.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsById()
    // Slim (v5.5.0): inbox keeps up to 100 entries and all
    // were listed; default to first 15, mark-all-read and
    // clear still cover everything.
    var showAllInbox by rememberSaveable(unreadOnly) {
        mutableStateOf(false)
    }
    // Slim (v6.21.0): per-kind filter chips deleted; only
    // the unread toggle remains.
    // Perf (v10.22.0): re-entry cache keyed by
    // the inbox list identity; leaving and
    // returning no longer re-filters/re-counts.
    // Marking read swaps the list and it
    // rebuilds once. Same rows, same number.
    val inboxPair = remember(all, unreadOnly) {
        inboxCached(all, unreadOnly)
    }
    val visible = inboxPair.first
    val unread = inboxPair.second

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("通知中心", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding16,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "inbox-summary") {
                GroupCard {
                    Column(modifier = SharedPadding18) {
                        Text(
                            if (all.isEmptyDirect()) {
                                "暂时没有通知"
                            } else if (unread > 0) {
                                "有 $unread 条未读，共 ${all.size} 条"
                            } else {
                                "全部读完了，共 ${all.size} 条"
                            },
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(SharedHeight10)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            modifier = SharedFillMaxWidth,
                            verticalArrangement = SpacedBy8,
                        ) {
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected = unreadOnly,
                                onClick = {
                                    unreadOnly = !unreadOnly
                                    Haptics.tick()
                                },
                                label = { Text("只看未读") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, unreadOnly),
                                shapes = appFilterChipShapes(),
                            )
                        }
                        if (all.isNotEmptyDirect()) {
                            Spacer(SharedHeight10)
                            FlowRow(
                                horizontalArrangement =
                                    SpacedBy8,
                                modifier = SharedFillMaxWidth,
                                verticalArrangement = SpacedBy8,
                            ) {
                                if (unread > 0) {
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            val flipped = state
                                                .markAllInboxRead(null)
                                            feedback =
                                                "已标已读 $flipped 条。"
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Icon(
                                            Icons.Filled
                                                .CheckCircle,
                                            contentDescription = null,
                                        )
                                        Spacer(SharedWidth6)
                                        Text(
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
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            val removed = state
                                                .clearReadInbox()
                                            feedback =
                                                "已清掉 $removed 条" +
                                                    "已读通知。"
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Icon(
                                            Icons.Filled
                                                .DeleteSweep,
                                            contentDescription = null,
                                        )
                                        Spacer(SharedWidth6)
                                        Text("清掉已读")
                                    }
                                }
                                OutlinedButton(
                                    colors = appOutlinedButtonColors(),
                                    onClick = {
                                        showClearConfirm = true
                                    },
                                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                    )
                                    Spacer(SharedWidth6)
                                    Text("清空全部")
                                }
                            }
                        }
                        AnimatedVisibility(

                            visible = feedback != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Text(
                                feedback ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = Modifier
                                    .then(SharedPaddingTop10),
                            )
                        }
                    }
                }
            }
            if (visible.isEmptyDirect()) {
                item(key = "inbox-empty") {
                    EmptyState(
                        icon = Icons.Filled.Notifications,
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
            itemsIndexed(shownInbox, key = { index, entry -> "inbox-" + entry.id + "-" + index }, contentType = { _, _ -> "app" }) { _, entry ->
                val app = entry.appId?.letDirect { id ->
                    appsById[id]
                }
                Card(
                    onClick = {
                        state.markInboxRead(entry)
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
                        Haptics.tick()
                    },
                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec).then(SharedFillMaxWidth),
                    shape = MaterialTheme.shapes.large,
                    colors = appCardColors(if (entry.read) {
                            MaterialTheme.colorScheme
                                .surfaceContainerLow
                        } else {
                            MaterialTheme.colorScheme
                                .primaryContainer
                        }), elevation = appCardElevation(),
                ) {
                    Row(
                        modifier = Modifier.then(SharedPaddingH16V14),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            when (entry.kind) {
                                InboxKind.UPDATE ->
                                    Icons.Filled.SystemUpdate
                                InboxKind.DOWNLOAD_DONE ->
                                    Icons.Filled.Download
                                InboxKind.CATALOG_CHANGE ->
                                    Icons.Filled.NewReleases
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = SharedSize24,
                        )
                        Spacer(SharedWidth12)
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = if (entry.read) {
                                        FontWeight.Medium
                                    } else {
                                        FontWeight.Bold
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                                if (!entry.read) {
                                    Badge(
                                        containerColor =
                                            MaterialTheme.colorScheme
                                                .error,
                                        contentColor =
                                            MaterialTheme.colorScheme
                                                .onError,
                                    ) { Text("未读") }
                                }
                            }
                            if (entry.body.isNotBlankDirect()) {
                                Text(
                                    entry.body,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Text(
                                entry.kind.label + " · " +
                                    formatDateTime(
                                        entry.timeMillis,
                                    ) +
                                    if (app != null) {
                                        " · 点开看 " + app.name
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        IconButton(
                            colors = appIconButtonColors(),
                            onClick = {
                                state.deleteInbox(entry)
                                feedback = "已删掉这条通知。"
                            },
                            shapes = appIconButtonShapes(),
                        ) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription =
                                    "删掉通知：" + entry.title,
                            )
                        }
                    }
                }
            }
            if (visible.size > 15) {
                item(key = "inbox-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllInbox = !showAllInbox
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllInbox) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    visible.size + " 个"
                            },
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("清空全部通知？") },
            text = {
                Text(
                    "共 ${all.size} 条都会删掉，包括未读的。" +
                        "删了找不回来，但新的更新、下载和" +
                        "目录变化还会继续记进来。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        val removed = state.clearInbox()
                        feedback = "已清空 $removed 条通知。"
                        showClearConfirm = false
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { showClearConfirm = false },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("取消") }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
        )
    }
}

// ---------------------------------------------------------------------
// Performance: image preload settings (settings page card)
// ---------------------------------------------------------------------

@Composable
fun PreloadSettingsCard(state: StoreState) {
    val context = LocalContext.current
    val settings = state.settings
    val policy = settings.imagePreloadPolicyOption
    var cacheTick by rememberZeroIntState()
    // Slim (v6.7.0): the cached count scanned the catalog
    // and the total count re-ran uncached on every
    // recomposition; one remembered pass counts both,
    // numbers unchanged.
    val iconCounts = remember(state.apps, cacheTick) {
        // Perf (v10.14.0): central total; entering
        // settings rescanned the catalog to count
        // icon-bearing apps. Same total.
        val total = state.iconUrlTotal()
        // Perf (v10.7.0): one directory listing
        // instead of a stat per catalog app; the
        // cached/total numbers are unchanged.
        val cached = IconPreloader.countCachedIcons(
            context, state.apps, countBlankUrls = true,
        )
        cached to total
    }
    val cachedIcons = iconCounts.first
    val totalIcons = iconCounts.second
    val iconCacheBytes = remember(cacheTick, state.apps) {
        // Perf (v10.10.0): icons dir only, not the
        // whole storage usage walk. Same bytes.
        StorageManager.iconCacheBytes(context)
    }
    Column(
        modifier = Modifier.then(SharedPaddingH18V10),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Speed,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "图片预加载",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    IconPreloader.policySummary(
                        policy,
                        settings.imagePreloadCount,
                        settings.preloadScreenshots,
                    ) +
                        "提前拉好图标，滑列表时不用等图片" +
                        "一张张出来；关掉最省流量。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight8)
        FlowRow(
            horizontalArrangement = SpacedBy8,
            modifier = SharedFillMaxWidth,
            verticalArrangement = SpacedBy8,
        ) {
            for (option in ImagePreloadPolicy.entries) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = policy == option,
                    onClick = {
                        state.updateImagePreloadPolicy(option)
                    },
                    label = { Text(option.label) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, policy == option),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        Text(
            policy.description + "。离线模式开着时，" +
                "不管这里选什么都不预加载。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.then(SharedPaddingTop4),
        )
        Spacer(SharedHeight10)
        Text(
            "每轮最多预加载几张",
            style = sharedTextStyle(4, FontWeight.SemiBold),
        )
        Spacer(SharedHeight6)
        FlowRow(
            horizontalArrangement = SpacedBy8,
            modifier = SharedFillMaxWidth,
            verticalArrangement = SpacedBy8,
        ) {
            for (count in imagePreloadCountPresets) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = settings.imagePreloadCount == count,
                    onClick = {
                        state.updateImagePreloadCount(count)
                    },
                    label = {
                        Text(
                            if (count == 0) {
                                "不拉"
                            } else {
                                "$count 张"
                            },
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, settings.imagePreloadCount == count),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        Spacer(SharedHeight6)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = SharedFillMaxWidth
                .semantics(mergeDescendants = true) {
                    contentDescription =
                        "连截图一起预加载。" +
                            if (settings.preloadScreenshots) {
                                "已开启"
                            } else {
                                "已关闭"
                            }
                }
                .clickable(role = Role.Switch) {
                    state.updatePreloadScreenshots(
                        !settings.preloadScreenshots,
                    )
                }
                .then(SharedPaddingVertical6),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "连截图一起预加载",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "详情页的截图也提前拉好。截图比图标大，" +
                        "流量贵时别开。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                )
            }
            androidx.compose.material3.Switch(
                checked = settings.preloadScreenshots,
                onCheckedChange = {
                    state.updatePreloadScreenshots(it)
                },
                colors = appSwitchColors(),
            )
        }
        Spacer(SharedHeight8)
        Text(
            "图标缓存：目录里 $totalIcons 个 App 有图标，" +
                "已缓存 $cachedIcons 个，缓存共占 " +
                formatSize(iconCacheBytes) +
                "。启动时先用上次缓存的目录立刻显示，" +
                "再在后台拉最新目录，所以打开商店不用干等。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (totalIcons > 0) {
            Spacer(SharedHeight6)
            val share by animateFloatAsState(
                targetValue = cachedIcons.toFloat() / totalIcons,
                animationSpec = SharedFloatSpring,
                                label = "preload-cache-share",
            )
            LinearProgressIndicator(
                progress = { share },
                modifier = SharedFillMaxWidth
                    .then(SharedHeight8)
                    .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
                    color = appLinearProgressColor(),
                    trackColor = appLinearProgressTrackColor(),
                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                    gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
            )
        }
        Spacer(SharedHeight10)
        FlowRow(
            horizontalArrangement = SpacedBy8,
            modifier = SharedFillMaxWidth,
            verticalArrangement = SpacedBy8,
        ) {
            Button(
                colors = appButtonColors(),
                onClick = { state.runPreloadNow() },
                enabled = !state.preloadRunning,
                shapes = appButtonShapes(), elevation = appButtonElevation(),
                contentPadding = SharedButtonContentPadding,
            ) {
                if (state.preloadRunning) {
                    LoadingIndicator(
                        modifier = SharedSize20,
                    )
                } else {
                    Icon(
                        Icons.Filled.Wifi,
                        contentDescription = null,
                    )
                }
                Spacer(SharedWidth6)
                Text(
                    if (state.preloadRunning) {
                        "预加载中…"
                    } else {
                        "立即预加载"
                    },
                )
            }
            OutlinedButton(
                colors = appOutlinedButtonColors(),
                onClick = {
                    val result =
                        StorageManager.cleanIcons(context)
                    cacheTick++
                    Haptics.tick()
                    state.updatePreloadNote(
                        "图标缓存已清掉，释放 " +
                            formatSize(result.freedBytes) +
                            "。之后滑到哪会重新拉到哪。",
                    )
                },
                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                contentPadding = SharedButtonContentPadding,
            ) {
                Icon(
                    Icons.Filled.DeleteSweep,
                    contentDescription = null,
                )
                Spacer(SharedWidth6)
                Text("清图标缓存")
            }
        }
        AnimatedVisibility(
visible = state.preloadNote != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
            Text(
                state.preloadNote ?: "",
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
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
                out.add(entry)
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
            if (!first) append("、")
            first = false
            append(app.name)
            append(" ")
            append(app.versionName)
        }
    }
    val built = Triple(bytes, ignored, names)
    batchConfirmSource = selectedUpdatable
    batchConfirmIgnored = ignoredUpdates
    batchConfirmCache = built
    return built
}
