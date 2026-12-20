@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedVisibility
import com.tuxunopen.android.data.alsoDirect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogRepository
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.StorageCleanResult
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatRetentionDays
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.offlineRetentionDayPresets
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.isBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.forEachDirect
import com.tuxunopen.android.data.sortWithDirect
import com.tuxunopen.android.data.emptySetDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.buildStringDirect

/**
 * v1.3.0 screens: catalog mirror source picker, storage usage
 * management, and the aggregated changelog. All numbers and
 * actions come from the data layer (CatalogRepository /
 * StorageManager); nothing here is a look-alike switch.
 */

/**
 * Mirror source picker for the settings page. Says plainly which
 * source is selected, which source actually served the catalog on
 * screen, and that a mirror only mirrors the catalog JSON — APK
 * downloads always stay on each app's official channel, and a
 * failed mirror falls back to the official source.
 */
@Composable
fun CatalogSourceCard(state: StoreState) {
    val selected = state.catalogSource
    val current = state.catalogState
    Column(
        modifier = SharedPaddingH18V10,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.CloudSync,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "目录镜像源",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "现在选的是「${selected.label}」。" +
                        if (current != null) {
                            "屏幕上这份目录来自「${current.sourceLabel}」" +
                                if (current.sourceFellBack) {
                                    "：你选的镜像没拉到，已自动切回官方源。"
                                } else {
                                    "。"
                                }
                        } else {
                            "目录还没加载完。"
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.refreshing) {
                androidx.compose.material3.LoadingIndicator(
                    modifier = SharedSize24,
                )
            }
        }
        Spacer(SharedHeight6)
        Text(
            "镜像只镜像目录文件本身，慢或拉不到时自动回退官方源；" +
                "安装包永远直连每个 App 的官方渠道，不走镜像。" +
                "选官方源时不会偷偷绕道第三方镜像。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(SharedHeight8)
        for (source in CatalogRepository.sourceOptions) {
            Row(
                modifier = SharedFillMaxWidth
                    .clickable(role = Role.RadioButton) {
                        state.updateCatalogSource(source)
                    }
                    .then(SharedPaddingVertical6),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    colors = appRadioButtonColors(),
                    selected = source == selected,
                    onClick = { state.updateCatalogSource(source) },
                )
                Spacer(SharedWidth8)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        source.label +
                            if (source == selected) "（当前选择）" else "",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (source == selected) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        },
                    )
                    Text(
                        source.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Text(
                        source.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
        }
        if (state.offlineMode) {
            Text(
                "离线模式开着：换源会先记下来，关掉离线模式刷新时才生效。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

/**
 * Auto-clean + retention rows, shared by Settings and the storage
 * page. Both are real data settings enforced by StorageManager.
 */
@Composable
fun StoragePolicyRows(state: StoreState) {
    SwitchRow(
        Icons.Filled.CleaningServices, "下载完成自动清理",
        "下完一个 App 后，删掉它旧版本的缓存包和过期的离线包；" +
            "刚下好的那个保留，等你安装",
        state.settings.autoCleanAfterDownload,
    ) { state.updateAutoCleanAfterDownload(it) }
    Column(
        modifier = SharedPaddingH18V10,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "离线包保留多久",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "现在选的是「" +
                        formatRetentionDays(
                            state.settings.offlineRetentionDays,
                        ) +
                        "」。超过这个天数的缓存安装包和没下完的" +
                        "半成品会被自动清掉；选一直保留就永不自动删。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight8)
        FlowRow(
            modifier = SharedFillMaxWidth,
            verticalArrangement = SpacedBy8,
        ) {
            for (days in offlineRetentionDayPresets) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = state.settings.offlineRetentionDays == days,
                    onClick = { state.updateOfflineRetentionDays(days) },
                    label = { Text(formatRetentionDays(days)) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, state.settings.offlineRetentionDays == days),
                    shapes = appFilterChipShapes(),
                )
            }
        }
    }
}

private data class StorageRowSpec(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val bytes: Long,
    val cleanLabel: String?,
)

/**
 * Storage usage management: itemized real bytes (cache / offline
 * packages / partials / catalog cache / log / records), per-item
 * cleaning, one-tap clean, and the retention policy. Records and
 * the catalog cache are only cleaned explicitly, with the
 * consequence said out loud first.
 */
@Composable
fun StorageScreen(state: StoreState, onBack: () -> Unit) {
    val context = LocalContext.current
    var tick by rememberZeroIntState()
    var feedback by rememberEmptyStringState()
    var confirm by rememberNullState<String>()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val usage = remember(tick) { StorageManager.usage(context) }

    fun report(result: StorageCleanResult, what: String) {
        feedback = if (result.isEmpty) {
            "$what 没有可清理的，已经是干净的。"
        } else {
            buildStringDirect {
                append(what)
                append("完成，释放 ")
                append(formatSize(result.freedBytes))
                if (result.offlinePackagesDeleted > 0) {
                    append(
                        "，删了 ${result.offlinePackagesDeleted} 个离线包",
                    )
                }
                if (result.partialsDeleted > 0) {
                    append("，删了 ${result.partialsDeleted} 个半成品")
                }
                if (result.downloadRecordsCleared > 0) {
                    append(
                        "，清了 ${result.downloadRecordsCleared} 条下载记录",
                    )
                }
                append("。")
            }
        }
        tick++
        Haptics.doubleClick()
    }

    // Perf (v10.32.0): the seven itemized rows
    // (specs, detail strings, formatted sizes in
    // the records row) rebuilt on every
    // recomposition; cached by the usage object
    // identity, a clean/refresh swaps it and the
    // rows rebuild once. Same rows, same text.
    val rows = remember(usage) {
        storageRowsCached(usage) ?: run {
    listOfDirect(
        StorageRowSpec(
            "icons", Icons.Filled.Refresh, "图标与截图缓存",
            "${usage.iconCacheCount} 个文件，删了下次打开重新加载",
            usage.iconCacheBytes, "清理",
        ),
        StorageRowSpec(
            "offline", Icons.Filled.Download, "离线安装包",
            "${usage.offlinePackageCount} 个下好的安装包，" +
                "删了需要时重新下载，已装的 App 不受影响",
            usage.offlinePackageBytes, "清理",
        ),
        StorageRowSpec(
            "partials", Icons.Filled.Download, "没下完的半成品",
            "${usage.partialCount} 个，删了就不能断点续传，下次从头下",
            usage.partialBytes, "清理",
        ),
        StorageRowSpec(
            "other", Icons.Filled.Storage, "其他缓存",
            "不属于上面几类的缓存文件",
            usage.otherCacheBytes, "清理",
        ),
        StorageRowSpec(
            "catalog", Icons.Filled.Description, "目录缓存",
            "上次拉到的目录。删了先用包内自带目录，刷新后恢复最新",
            usage.catalogCacheBytes, "清理",
        ),
        StorageRowSpec(
            "log", Icons.Filled.Description, "调试日志",
            "关于页能导出的那份日志",
            usage.logBytes, "清理",
        ),
        StorageRowSpec(
            "records", Icons.Filled.History, "本地记录",
            "设置、收藏、分组、保存的搜索等本地文件共 " +
                formatSize(usage.recordsBytes) +
                "，这里不一键删；下载记录 ${usage.downloadRecordCount} 条" +
                "和搜索/浏览记录可以单独清",
            usage.recordsBytes, "清历史记录",
        ),
    ).alsoDirect { storageRowsStore(usage, it) }
        }
    }

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("存储占用管理", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
            ) {
                Column(modifier = SharedPadding18) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Spacer(SharedWidth10)
                        Text(
                            "商店共占 " + formatSize(usage.totalBytes),
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                    }
                    Spacer(SharedHeight6)
                    Text(
                        "缓存 " + formatSize(usage.cacheBytes) +
                            " · 离线包 " +
                            formatSize(usage.offlineBytes) +
                            " · 记录 " +
                            formatSize(usage.recordsBytes) +
                            "。一键清理能释放约 " +
                            formatSize(usage.cleanableBytes) +
                            "（缓存、离线包、半成品和日志；" +
                            "目录缓存和历史记录不动）。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onPrimaryContainer,
                    )
                    Spacer(SharedHeight12)
                    Button(
                        colors = appButtonColors(),
                        onClick = { confirm = "all" },
                        enabled = usage.cleanableBytes > 0,
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.CleaningServices,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text(
                            "一键清理 " +
                                formatSize(usage.cleanableBytes),
                        )
                    }
                }
            }
            AnimatedVisibility(
visible = feedback.isNotEmptyDirect(),
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                Text(
                    feedback,
                    style = sharedTextStyle(1, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            SectionTitle("分项占用")
            GroupCard {
                for (row in rows) {
                    Column(
                        modifier = Modifier.then(SharedPaddingH18V10),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                row.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(SharedWidth14)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    row.title,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                )
                                Text(
                                    row.detail,
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Text(
                                formatSize(row.bytes),
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(SharedHeight6)
                        LinearProgressIndicator(
                            progress = {
                                if (usage.totalBytes > 0) {
                                    (row.bytes.toFloat() /
                                        usage.totalBytes.toFloat())
                                        .coerceInDirect(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                            modifier = SharedFillMaxWidth
                                .then(SharedHeight6),
                                color = appLinearProgressColor(),
                                trackColor = appLinearProgressTrackColor(),
                                strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                                gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
                        )
                        if (row.cleanLabel != null) {
                            Row(
                                modifier = SharedFillMaxWidth,
                                horizontalArrangement =
                                    Arrangement.End,
                            ) {
                                TextButton(
                                    colors = appTextButtonColors(),
                                    onClick = {
                                        when (row.key) {
                                            "icons" -> report(
                                                StorageManager
                                                    .cleanIcons(context),
                                                "图标缓存清理",
                                            )
                                            "offline" ->
                                                confirm = "offline"
                                            "partials" ->
                                                confirm = "partials"
                                            "other" -> report(
                                                StorageManager
                                                    .cleanOtherCache(
                                                        context,
                                                    ),
                                                "其他缓存清理",
                                            )
                                            "catalog" ->
                                                confirm = "catalog"
                                            "log" -> report(
                                                StorageManager
                                                    .cleanLog(context),
                                                "日志清理",
                                            )
                                            "records" ->
                                                confirm = "records"
                                        }
                                    },
                                    enabled = row.bytes > 0 ||
                                        row.key == "records",
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                        modifier = SharedSize16,
                                    )
                                    Spacer(SharedWidth4)
                                    Text(row.cleanLabel)
                                }
                            }
                        }
                    }
                }
            }
            SectionTitle("保留策略")
            GroupCard {
                StoragePolicyRows(state)
                MenuRow(
                    Icons.Filled.CleaningServices,
                    "现在按保留策略清理",
                    "立刻删掉超过「" +
                        formatRetentionDays(
                            state.settings.offlineRetentionDays,
                        ) +
                        "」的离线包和半成品",
                ) {
                    report(
                        StorageManager.applyRetentionPolicy(context),
                        "按保留策略清理",
                    )
                }
            }
            Text(
                "说明：这里只管 TuxunOpen 自己占的空间，不动你装好的" +
                    " App，也不删收藏、分组和保存的搜索。" +
                    "系统设置里清掉本应用数据会把这些一起删，慎用。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(SharedHeight24)
        }
    }

    val confirmKind = confirm
    if (confirmKind != null) {
        val (title, body, action) = when (confirmKind) {
            "all" -> Triple(
                "一键清理？",
                "会删掉图标缓存、其他缓存、离线安装包、" +
                    "没下完的半成品和日志，约释放 " +
                    formatSize(usage.cleanableBytes) +
                    "。目录缓存、历史记录、收藏分组不动；" +
                    "离线包删了需要时重新下载。",
                "清理",
            )
            "offline" -> Triple(
                "清理离线安装包？",
                "删掉 ${usage.offlinePackageCount} 个缓存安装包（" +
                    formatSize(usage.offlinePackageBytes) +
                    "）。已装的 App 不受影响，需要时重新下载。",
                "清理",
            )
            "partials" -> Triple(
                "清理没下完的半成品？",
                "删掉 ${usage.partialCount} 个半成品（" +
                    formatSize(usage.partialBytes) +
                    "），之后不能断点续传，下次从头下。",
                "清理",
            )
            "catalog" -> Triple(
                "清理目录缓存？",
                "删掉上次拉到的目录（" +
                    formatSize(usage.catalogCacheBytes) +
                    "）。商店会先用包内自带目录，刷新成功后" +
                    "恢复最新目录。",
                "清理",
            )
            else -> Triple(
                "清历史记录？",
                "清掉下载记录、搜索记录和最近看过。" +
                    "收藏、分组、保存的搜索和设置不动。",
                "清理",
            )
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(title) },
            text = {
                Text(
                    body,
                    modifier = Modifier.verticalScrollWithScrollbar(),
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        when (confirmKind) {
                            "all" -> report(
                                StorageManager.cleanAll(context),
                                "一键清理",
                            )
                            "offline" -> report(
                                StorageManager
                                    .cleanOfflinePackages(context),
                                "离线包清理",
                            )
                            "partials" -> report(
                                StorageManager.cleanPartials(context),
                                "半成品清理",
                            )
                            "catalog" -> {
                                report(
                                    StorageManager
                                        .cleanCatalogCache(context),
                                    "目录缓存清理",
                                )
                                state.reloadLocalCatalog()
                            }
                            else -> {
                                report(
                                    StorageManager
                                        .clearRecords(context),
                                    "历史记录清理",
                                )
                                state.clearRecentlyViewed()
                            }
                        }
                        confirm = null
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text(action) }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirm = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("取消")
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

/**
 * Aggregated changelog: every updatable app's release notes on
 * one page, expandable per app. Ignored updates stay visible but
 * marked, so nothing is hidden.
 */
@Composable
fun ChangelogScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v5.4.0): filter+sort used to re-run over the
    // whole catalog on every recomposition; cache it.
    // Perf (v10.12.0): central cache; entering the
    // updates page re-swept installed() over the
    // whole catalog every time. Same updates, same
    // order.
    val updates = state.updatesList()
    // Perf (v6.61.0): the active list and its byte
    // total were two passes; one pass builds both.
    val activePair = remember(updates, state.ignoredUpdates) {
        // Perf (v10.22.0): re-entry cache keyed
        // by both list identities; same active
        // list and byte total.
        changelogActiveCached(
            updates, state.ignoredUpdates,
        )
    }
    val active = activePair.first
    val activeBytes = activePair.second
    var expanded by rememberEmptyStringSetState()
    // Slim (v5.4.0): list defaults to first 15; expand-all /
    // collapse-all for the notes still cover every update.
    var showAllChangelog by rememberSaveableFalseState()

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("更新日志聚合", onBack)
        if (updates.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.CheckCircle,
                title = "没有可更新的 App",
                subtitle = "你装的目录 App 都是最新版。" +
                    "有新版时，它们的更新说明会在这里一页看完。",
                actionLabel = "重新检测",
                onAction = {
                    state.refreshInstalled()
                    state.refresh()
                },
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding,
                verticalArrangement = PageSpacedBy10,
            ) {
                item(key = "changelog-summary") {
                    Column {
                        Row(
                            modifier = SharedFillMaxWidth,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Newspaper,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(SharedWidth8)
                            Text(
                                "${active.size} 个 App 有新版" +
                                    if (updates.size > active.size) {
                                        "，另有 ${updates.size - active.size} 个被你忽略了"
                                    } else {
                                        ""
                                    } +
                                    "，共 " +
                                    formatSize(activeBytes),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            if (active.isNotEmptyDirect()) {
                                Button(
                                    colors = appButtonColors(),
                                    onClick = {
                                        active.forEachDirect {
                                            state.download(it)
                                        }
                                    },
                                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                                    contentPadding = SharedButtonContentPadding,
                                ) { Text("全部更新") }
                            }
                        }
                        Row(
                            horizontalArrangement =
                                SpacedBy8,
                        ) {
                            TextButton(colors = appTextButtonColors(), onClick = {
                                // Perf (v6.66.0): map +
                                // toSet copied twice;
                                // fill the set directly.
                                expanded = run {
                                    val out =
                                        LinkedHashSet<String>()
                                    for (app in updates) {
                                        out.add(app.id)
                                    }
                                    out
                                }
                                Haptics.tick()
                            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("全部展开") }
                            TextButton(colors = appTextButtonColors(), onClick = {
                                expanded = emptySetDirect()
                                Haptics.tick()
                            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("全部收起") }
                        }
                    }
                }
                val shownUpdates = if (showAllChangelog) {
                    updates
                } else {
                    updates.takeCachedDirect(15)
                }
                items(shownUpdates, key = { it.listKey }, contentType = { "app" }) { app ->
                    val info = state.installed(app)
                    val ignored = app.id in state.ignoredUpdates
                    val isExpanded = app.id in expanded
                    Column(modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec)) {
                        AppRow(
                            app = app,
                            favorite = app.id in state.favorites,
                            compareSelected = app.id in state.compareIds,
                            onToggleCompare = {
                                state.toggleCompare(app)
                            },
                            installed = info,
                            download = state.downloads[app.id]
                                ?: DownloadState.Idle,
                            onClick = { onApp(app) },
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
                        )
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(SharedPaddingStart8Top4),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "已装 ${info?.versionName ?: "未知版本"}" +
                                    " → 新版 ${app.versionName}" +
                                    " · 发布于 ${formatDate(app.publishedAt)}" +
                                    if (ignored) " · 已忽略" else "",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(colors = appTextButtonColors(), onClick = {
                                expanded = if (isExpanded) {
                                    expanded - app.id
                                } else {
                                    expanded + app.id
                                }
                                Haptics.tick()
                            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                                Icon(
                                    if (isExpanded) {
                                        Icons.Filled.ExpandLess
                                    } else {
                                        Icons.Filled.ExpandMore
                                    },
                                    contentDescription = null,
                                    modifier = SharedSize16,
                                )
                                Text(
                                    if (isExpanded) {
                                        "收起说明"
                                    } else {
                                        "看更新说明"
                                    },
                                )
                            }
                        }
                        AnimatedVisibility(
visible = isExpanded,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Card(
                                modifier = SharedFillMaxWidth
                                    .then(SharedPaddingTop4),
                                shape = MaterialTheme.shapes.large,
                                colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                            ) {
                                Column(
                                    modifier = SharedPadding16,
                                ) {
                                    Text(
                                        if (app.releaseNotes.isBlankDirect()) {
                                            "作者这次没有写更新说明。" +
                                                "点上面的卡片进详情，" +
                                                "能看版本历史和官方发布页。"
                                        } else {
                                            cleanReleaseNotes(
                                                app.releaseNotes,
                                            )
                                        },
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                    )
                                    Spacer(SharedHeight8)
                                    Row(
                                        horizontalArrangement =
                                            SpacedBy8,
                                    ) {
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = { onApp(app) },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) { Text("看详情") }
                                        TextButton(colors = appTextButtonColors(), onClick = {
                                            state.toggleIgnored(app)
                                        }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                                            Text(
                                                if (ignored) {
                                                    "恢复提醒"
                                                } else {
                                                    "这个先不更新"
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (updates.size > 15) {
                    item(key = "changelog-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllChangelog = !showAllChangelog
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllChangelog) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        updates.size + " 个"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

// Perf (v10.22.0): re-entry cache for the
// changelog page, keyed by the updates list
// and ignored set identities. Same active
// list and byte total. UI-thread only.
private var changelogUpdatesSource:
    List<CatalogApp>? = null
private var changelogIgnoredSource: Set<String>? = null
private var changelogActiveCache:
    Pair<List<CatalogApp>, Long>? = null

private fun changelogActiveCached(
    updates: List<CatalogApp>,
    ignored: Set<String>,
): Pair<List<CatalogApp>, Long> {
    val cached = changelogActiveCache
    if (cached != null &&
        changelogUpdatesSource === updates &&
        changelogIgnoredSource === ignored
    ) {
        return cached
    }
    val list = ArrayList<CatalogApp>(updates.size)
    var bytes = 0L
    for (app in updates) {
        if (app.id !in ignored) {
            list.add(app)
            bytes += app.apkSize
        }
    }
    val built = list to bytes
    changelogUpdatesSource = updates
    changelogIgnoredSource = ignored
    changelogActiveCache = built
    return built
}

// Perf (v10.32.0): re-entry cache for the
// storage itemized rows, keyed by the usage
// object identity. Same rows, same text.
// UI-thread callers only (composition).
private var storageUsageSource:
    com.tuxunopen.android.data.StorageUsage? = null
private var storageRowsCache: List<StorageRowSpec>? = null

private fun storageRowsCached(
    usage: com.tuxunopen.android.data.StorageUsage,
): List<StorageRowSpec>? {
    val cached = storageRowsCache
    return if (cached != null &&
        storageUsageSource === usage
    ) {
        cached
    } else {
        null
    }
}

private fun storageRowsStore(
    usage: com.tuxunopen.android.data.StorageUsage,
    rows: List<StorageRowSpec>,
) {
    storageUsageSource = usage
    storageRowsCache = rows
}
