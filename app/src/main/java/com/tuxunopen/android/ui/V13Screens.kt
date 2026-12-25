@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import com.tuxunopen.android.data.StorageUsage

import com.tuxunopen.android.data.formatRetentionDaysEntry

import com.tuxunopen.android.data.applyRetentionPolicyStorageManagerEntry
import com.tuxunopen.android.data.cleanAllStorageManagerEntry
import com.tuxunopen.android.data.cleanPartialsStorageManagerEntry
import com.tuxunopen.android.data.usageStorageManagerEntry

import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.storageUsageCopyText
import com.tuxunopen.android.data.storageHeaderBreakdownText
import com.tuxunopen.android.data.storageRowJumpButtonText
import com.tuxunopen.android.data.storageUsageCopyFeedbackText
import com.tuxunopen.android.data.storageUsageCopyFailedText
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.updatesAllButtonText
import com.tuxunopen.android.data.updatesAllConfirmText
import com.tuxunopen.android.data.updatesAllConfirmButtonText
import com.tuxunopen.android.data.updatesAllQueuedText
import com.tuxunopen.android.data.updatesUnknownSizeSuffixText
import com.tuxunopen.android.data.changelogNotesSplitText
import com.tuxunopen.android.data.changelogExpandNotedButtonText
import com.tuxunopen.android.data.changelogExpandNotedFeedbackText
import com.tuxunopen.android.data.changelogRowIgnoreButtonText
import com.tuxunopen.android.data.changelogRowIgnoreFeedbackText

import com.tuxunopen.android.data.linkedHashSetEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.toFloatEntry

import androidx.compose.runtime.Immutable
import com.tuxunopen.android.data.alsoEntry
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogRepository
import com.tuxunopen.android.data.StorageCleanResult
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.offlineRetentionDayPresets
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry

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
internal fun CatalogSourceCard(state: StoreState) {
    val selected = state.catalogSource
    val current = state.catalogState
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconCloudSync,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "目录镜像源"
                )
                AppBodyTextEntry(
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
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            if (state.refreshing) {
                LoadingIndicator(
                    modifier = SharedSize24
                )
            }
        }
        SpacerH6Entry()
        AppSmallTextEntry(
            "镜像只镜像目录文件本身，慢或拉不到时自动回退官方源；" +
                "安装包永远直连每个 App 的官方渠道，不走镜像。" +
                "选官方源时不会偷偷绕道第三方镜像。",
            color = appOnSurfaceVariantColorEntry()
        )
        SpacerH8Entry()
        for (source in CatalogRepository.sourceOptions) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .clickableEntry(role = SharedRoleRadioButton) {
                        state.updateCatalogSourceEntry(source)
                    }
                    .thenEntry(SharedPaddingVertical6),
            ) {
                AppRadioButton(
                    selected = source == selected,
                    onClick = { state.updateCatalogSourceEntry(source) }
                )
                SpacerW8Entry()
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppTextEntry(
                        source.label +
                            if (source == selected) "（当前选择）" else "",
                        style = appTitleSmallStyleEntry(),
                        fontWeight = if (source == selected) {
                            SharedFontWeightSemiBold
                        } else {
                            SharedFontWeightNormal
                        }
                    )
                    AppSmallTextEntry(
                        source.description,
                        color = appOnSurfaceVariantColorEntry()
                    )
                    AppSmallTextEntry(
                        source.url,
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
        }
        if (state.offlineMode) {
            AppSmallTextEntry(
                "离线模式开着：换源会先记下来，关掉离线模式刷新时才生效。",
                color = appErrorColorEntry()
            )
        }
    }
}

/**
 * Auto-clean + retention rows, shared by Settings and the storage
 * page. Both are real data settings enforced by StorageManager.
 */
@Composable
internal fun StoragePolicyRows(state: StoreState) {
    SwitchRowEntry(
        IconCleaningServices, "下载完成自动清理",
        "下完一个 App 后，删掉它旧版本的缓存包和过期的离线包；" +
            "刚下好的那个保留，等你安装",
        state.settings.autoCleanAfterDownload,
    ) { state.updateAutoCleanAfterDownloadEntry(it) }
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconHistory,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "离线包保留多久"
                )
                AppBodyTextEntry(
                    "现在选的是「" +
                        formatRetentionDaysEntry(
                            state.settings.offlineRetentionDays,
                        ) +
                        "」。超过这个天数的缓存安装包和没下完的" +
                        "半成品会被自动清掉；选一直保留就永不自动删。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH8Entry()
        AppFlowRowEntry(
            modifier = SharedFillMaxWidth,
            verticalArrangement = SpacedBy8,
        ) {
            for (days in offlineRetentionDayPresets) {
                AppFilterChipEntry(
                    selected = state.settings.offlineRetentionDays == days,
                    onClick = { state.updateOfflineRetentionDaysEntry(days) },
                    label = { AppPlainTextEntry(formatRetentionDaysEntry(days)) }, border = appFilterChipBorderEntry(true, state.settings.offlineRetentionDays == days)
                )
            }
        }
    }
}

@Immutable
private data class StorageRowSpec(
    val key: String,
    val icon: ImageVector,
    val title: String,
    val detail: String,
    val bytes: Long,
    val cleanLabel: String?
)

/**
 * Storage usage management: itemized real bytes (cache / offline
 * packages / partials / catalog cache / log / records), per-item
 * cleaning, one-tap clean, and the retention policy. Records and
 * the catalog cache are only cleaned explicitly, with the
 * consequence said out loud first.
 */
@Composable
internal fun StorageScreen(
    state: StoreState,
    onBack: () -> Unit,
    // storage-row-jump (v10.445.0):
    // rows with their own management
    // page jump straight there, same
    // road as the My-page entries.
    onOpenOffline: () -> Unit = {},
    onOpenRecords: () -> Unit = {},
) {
    val context = appContextEntry()
    // storage-copy-usage (v10.326.0)
    val clipboard = appClipboardManagerEntry()
    var tick by rememberZeroIntStateEntry()
    var feedback by rememberEmptyStringStateEntry()
    var confirm by rememberNullState<String>()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val usage = rememberEntry(tick) { StorageManager.usageStorageManagerEntry(context) }

    fun report(result: StorageCleanResult, what: String) {
        feedback = if (result.isEmpty) {
            "$what 没有可清理的，已经是干净的。"
        } else {
            buildString {
                appendEntry(what)
                appendEntry("完成，释放 ")
                appendEntry(formatSizeEntry(result.freedBytes))
                if (result.offlinePackagesDeleted > 0) {
                    appendEntry(
                        "，删了 ${result.offlinePackagesDeleted} 个离线包"
                    )
                }
                if (result.partialsDeleted > 0) {
                    appendEntry("，删了 ${result.partialsDeleted} 个半成品")
                }
                if (result.downloadRecordsCleared > 0) {
                    appendEntry(
                        "，清了 ${result.downloadRecordsCleared} 条下载记录"
                    )
                }
                appendEntry('。')
            }
        }
        tick++
        hapticsDoubleClickEntry()
    }

    // Perf (v10.32.0): the seven itemized rows
    // (specs, detail strings, formatted sizes in
    // the records row) rebuilt on every
    // recomposition; cached by the usage object
    // identity, a clean/refresh swaps it and the
    // rows rebuild once. Same rows, same text.
    val rows = rememberEntry(usage) {
        storageRowsCached(usage) ?: runEntry {
    listOfEntry(
        storageRowSpecEntry(
            "icons", IconRefresh, "图标与截图缓存",
            "${usage.iconCacheCount} 个文件，删了下次打开重新加载",
            usage.iconCacheBytes, "清理",
        ),
        storageRowSpecEntry(
            "offline", IconDownload, "离线安装包",
            "${usage.offlinePackageCount} 个下好的安装包，" +
                "删了需要时重新下载，已装的 App 不受影响",
            usage.offlinePackageBytes, "清理",
        ),
        storageRowSpecEntry(
            "partials", IconDownload, "没下完的半成品",
            "${usage.partialCount} 个，删了就不能断点续传，下次从头下",
            usage.partialBytes, "清理",
        ),
        storageRowSpecEntry(
            "other", IconStorage, "其他缓存",
            "不属于上面几类的缓存文件",
            usage.otherCacheBytes, "清理",
        ),
        storageRowSpecEntry(
            "catalog", IconDescription, "目录缓存",
            "上次拉到的目录。删了先用包内自带目录，刷新后恢复最新",
            usage.catalogCacheBytes, "清理",
        ),
        storageRowSpecEntry(
            "log", IconDescription, "调试日志",
            "关于页能导出的那份日志",
            usage.logBytes, "清理",
        ),
        storageRowSpecEntry(
            "records", IconHistory, "本地记录",
            "设置、收藏、分组、保存的搜索等本地文件共 " +
                formatSizeEntry(usage.recordsBytes) +
                "，这里不一键删；下载记录 ${usage.downloadRecordCount} 条" +
                "和搜索/浏览记录可以单独清",
            usage.recordsBytes, "清历史记录",
        ),
    ).alsoEntry { storageRowsStore(usage, it) }
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("存储占用管理", onBack)
        AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                .verticalScrollWithScrollbarEntry()
                .thenEntry(SharedPaddingH16V12)) {
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appPrimaryContainerColorEntry(),
            ) {
                AppColumnPadding18 {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconStorage,
                            tint = appOnPrimaryContainerColorEntry()
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            "商店共占 ${formatSizeEntry(usage.totalBytes)}",
                            color = appOnPrimaryContainerColorEntry()
                        )
                    }
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        storageHeaderBreakdownText(
                            usage.cacheBytes,
                            usage.offlinePackageBytes,
                            usage.partialBytes,
                            usage.catalogCacheBytes,
                            usage.logBytes,
                            usage.recordsBytes,
                            usage.cleanableBytes,
                        ),
                        color = appOnPrimaryContainerColorEntry()
                    )
                    SpacerH12Entry()
                    AppButtonEntry(
                        onClick = { confirm = "all" },
                        enabled = usage.cleanableBytes > 0,
                    ) {
                        AppIconEntry(
                            IconCleaningServices
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            "一键清理 " +
                                formatSizeEntry(usage.cleanableBytes)
                        )
                    }
                    SpacerH8Entry()
                    // storage-copy-usage (v10.326.0):
                    // take the seven-row breakdown
                    // away as text; same usage and
                    // formatSize口径 as this page,
                    // rows sum to the total above.
                    AppOutlinedButtonEntry(
                        onClick = {
                            feedback = if (tryCopyTextEntry(
                                    clipboard,
                                    storageUsageCopyText(usage),
                                )
                            ) {
                                storageUsageCopyFeedbackText()
                            } else {
                                storageUsageCopyFailedText()
                            }
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconContentCopy,
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry("复制占用清单")
                    }
                }
            }
            AppFadeVisibilityEntry(feedback.isNotEmptyEntry()) {
                AppBodySemiBoldTextEntry(
                    feedback,
                    color = appPrimaryColorEntry()
                )
            }
            SectionTitleEntry("分项占用")
            GroupCard {
                for (row in rows) {
                    AppColumnPaddingH18V10 {
                        AppCenterRowEntry() {
                            AppIconEntry(
                                row.icon,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW14Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleTextEntry(
                                    row.title
                                )
                                AppSmallTextEntry(
                                    row.detail,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppTitleSmallSemiBoldTextEntry(formatSizeEntry(row.bytes))
                        }
                        SpacerH6Entry()
                        AppLinearProgressEntry(
                            progress = {
                                if (usage.totalBytes > 0) {
                                    (row.bytes.toFloatEntry() /
                                        usage.totalBytes.toFloatEntry())
                                        .coerceInEntry(0f, 1f)
                                } else {
                                    0f
                                }
                            },
                            modifier = SharedFillMaxWidthHeight6
                        )
                        if (row.cleanLabel != null) {
                            AppRowSpaceBetween(modifier = SharedFillMaxWidth) {
                                // storage-row-jump
                                // (v10.445.0): left
                                // button only on rows
                                // with a page; other
                                // rows keep the clean
                                // button at the end.
                                val jumpLabel =
                                    storageRowJumpButtonText(
                                        row.key
                                    )
                                if (jumpLabel != null) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            if (row.key ==
                                                "records"
                                            ) {
                                                onOpenRecords()
                                            } else {
                                                onOpenOffline()
                                            }
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            jumpLabel
                                        )
                                    }
                                } else {
                                    AppSpacer(
                                        sharedWeightEntry(1f)
                                    )
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        when (row.key) {
                                            "icons" -> report(
                                                StorageManager
                                                    .cleanIcons(context),
                                                "图标缓存清理"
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
                                                "其他缓存清理"
                                            )
                                            "catalog" ->
                                                confirm = "catalog"
                                            "log" -> report(
                                                StorageManager
                                                    .cleanLog(context),
                                                "日志清理"
                                            )
                                            "records" ->
                                                confirm = "records"
                                        }
                                    },
                                    enabled = row.bytes > 0 ||
                                        row.key == "records",
                                ) {
                                    AppIconEntry(
                                        IconDelete,
                                        modifier = SharedSize16
                                    )
                                    SpacerW4Entry()
                                    AppPlainTextEntry(row.cleanLabel)
                                }
                            }
                        }
                    }
                }
            }
            SectionTitleEntry("保留策略")
            GroupCard {
                StoragePolicyRows(state)
                MenuRowEntry(
                    IconCleaningServices,
                    "现在按保留策略清理",
                    "立刻删掉超过「" +
                        formatRetentionDaysEntry(
                            state.settings.offlineRetentionDays,
                        ) +
                        "」的离线包和半成品",
                ) {
                    report(
                        StorageManager.applyRetentionPolicyStorageManagerEntry(context),
                        "按保留策略清理"
                    )
                }
            }
            AppSmallTextEntry(
                "说明：这里只管 TuxunOpen 自己占的空间，不动你装好的" +
                    " App，也不删收藏、分组和保存的搜索。" +
                    "系统设置里清掉本应用数据会把这些一起删，慎用。",
                color = appOnSurfaceVariantColorEntry()
            )
            SpacerH24Entry()
        }
    }

    val confirmKind = confirm
    if (confirmKind != null) {
        val (title, body, action) = when (confirmKind) {
            "all" -> tripleEntry(
                "一键清理？",
                "会删掉图标缓存、其他缓存、离线安装包、" +
                    "没下完的半成品和日志，约释放 " +
                    formatSizeEntry(usage.cleanableBytes) +
                    "。目录缓存、历史记录、收藏分组不动；" +
                    "离线包删了需要时重新下载。",
                "清理"
            )
            "offline" -> tripleEntry(
                "清理离线安装包？",
                "删掉 ${usage.offlinePackageCount} 个缓存安装包（" +
                    formatSizeEntry(usage.offlinePackageBytes) +
                    "）。已装的 App 不受影响，需要时重新下载。",
                "清理"
            )
            "partials" -> tripleEntry(
                "清理没下完的半成品？",
                "删掉 ${usage.partialCount} 个半成品（" +
                    formatSizeEntry(usage.partialBytes) +
                    "），之后不能断点续传，下次从头下。",
                "清理"
            )
            "catalog" -> tripleEntry(
                "清理目录缓存？",
                "删掉上次拉到的目录（" +
                    formatSizeEntry(usage.catalogCacheBytes) +
                    "）。商店会先用包内自带目录，刷新成功后" +
                    "恢复最新目录。",
                "清理"
            )
            else -> tripleEntry(
                "清历史记录？",
                "清掉下载记录、搜索记录和最近看过。" +
                    "收藏、分组、保存的搜索和设置不动。",
                "清理"
            )
        }
        AppAlertDialogEntry(
            onDismissRequest = { confirm = null },
            title = { AppPlainTextEntry(title) },
            text = {
                AppTextEntry(
                    body,
                    modifier = Modifier.verticalScrollWithScrollbarEntry()
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        when (confirmKind) {
                            "all" -> report(
                                StorageManager.cleanAllStorageManagerEntry(context),
                                "一键清理"
                            )
                            "offline" -> report(
                                StorageManager
                                    .cleanOfflinePackages(context),
                                "离线包清理"
                            )
                            "partials" -> report(
                                StorageManager.cleanPartialsStorageManagerEntry(context),
                                "半成品清理"
                            )
                            "catalog" -> {
                                report(
                                    StorageManager
                                        .cleanCatalogCache(context),
                                    "目录缓存清理"
                                )
                                state.reloadLocalCatalogEntry()
                            }
                            else -> {
                                report(
                                    StorageManager
                                        .clearRecords(context),
                                    "历史记录清理"
                                )
                                state.clearRecentlyViewedEntry()
                            }
                        }
                        confirm = null
                    },
                ) { AppPlainTextEntry(action) }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirm = null }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
}

/**
 * Aggregated changelog: every updatable app's release notes on
 * one page, expandable per app. Ignored updates stay visible but
 * marked, so nothing is hidden.
 */
@Composable
internal fun ChangelogScreen(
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
    val updates = state.updatesListEntry()
    // Perf (v6.61.0): the active list and its byte
    // total were two passes; one pass builds both.
    val activePair = rememberEntry(updates, state.ignoredUpdates) {
        // Perf (v10.22.0): re-entry cache keyed
        // by both list identities; same active
        // list and byte total.
        changelogActiveCached(
            updates, state.ignoredUpdates
        )
    }
    val active = activePair.firstEntry()
    val activeBytes = activePair.secondEntry()
    // changelog-instore-update (v10.284.0): official
    // external entries jump to the official page and
    // must never be queued for in-store download;
    // partition once so the summary count, the byte
    // total and the batch button all share one list.
    val activeSplit = rememberEntry(active) {
        val inStore =
            arrayListEntry<CatalogApp>(active.sizeEntry())
        var externalCount = 0
        for (app in active) {
            if (app.isExternal) {
                externalCount += 1
            } else {
                inStore.addEntry(app)
            }
        }
        inStore to externalCount
    }
    val inStoreActive = activeSplit.firstEntry()
    val externalActiveCount = activeSplit.secondEntry()
    // changelog-all-confirm (v10.369.0):
    // one pass splits in-store updates
    // into target (idle/none/failed,
    // same pending test as 363) and
    // active (queued/downloading/
    // verifying/ready). Button count,
    // confirm words and the queue loop
    // share the same target set;
    // external and ignored never enter.
    val changelogAllBuckets = rememberEntry(
        inStoreActive, state.downloads,
    ) {
        val target =
            arrayListEntry<CatalogApp>(
                inStoreActive.sizeEntry()
            )
        var activeCount = 0
        var targetBytes = 0L
        for (app in inStoreActive) {
            val dl = state.downloads[app.id]
            if (dl == null ||
                dl == SharedDownloadIdle ||
                dl is DownloadState.Failed
            ) {
                target.addEntry(app)
                targetBytes += app.apkSize
            } else {
                activeCount++
            }
        }
        tripleEntry(target, activeCount, targetBytes)
    }
    val changelogAllTarget =
        changelogAllBuckets.firstEntry()
    val changelogAllActive =
        changelogAllBuckets.secondEntry()
    // updates-unknown-size (v10.520.0):
    // unknown-size counts from the same
    // lists the totals sum.
    var changelogTargetUnknownSize = 0
    for (app in changelogAllTarget) {
        if (app.apkSize <= 0L) {
            changelogTargetUnknownSize++
        }
    }
    var changelogInStoreUnknownSize = 0
    for (app in inStoreActive) {
        if (app.apkSize <= 0L) {
            changelogInStoreUnknownSize++
        }
    }
    var confirmChangelogAll by
        rememberFalseStateEntry()
    var changelogQueuedFeedback by
        rememberNullState<String>()
    // changelog-row-ignore (v10.455.0):
    // last row skip / restore result,
    // shown under the summary so it
    // survives the row staying put.
    var changelogIgnoreFeedback by
        rememberNullState<String>()
    var expanded by rememberEmptyStringSetStateEntry()
    // changelog-notes-split (v10.412.0):
    // ids whose new version carries
    // release notes, counted from the
    // same updates list (ignored ones
    // included, they are on the page);
    // blank notes count as not written,
    // same test as the row placeholder.
    val notedIds = rememberEntry(updates) {
        val out =
            linkedHashSetEntry<String>(
                updates.sizeEntry() * 2
            )
        for (app in updates) {
            if (!app.releaseNotes
                    .isBlankEntry()
            ) {
                out.addEntry(app.id)
            }
        }
        out
    }
    var expandNotedFeedback by
        rememberNullState<String>()
    // Slim (v5.4.0): list defaults to first 15; expand-all /
    // collapse-all for the notes still cover every update.
    var showAllChangelog by rememberSaveableFalseStateEntry()

    AppColumnFillMaxSize {
        SubTopBarEntry("更新日志聚合", onBack)
        if (updates.isEmptyEntry()) {
            EmptyStateEntry(
                icon = IconCheckCircle,
                title = "没有可更新的 App",
                subtitle = "你装的目录 App 都是最新版。" +
                    "有新版时，它们的更新说明会在这里一页看完。",
                actionLabel = "重新检测",
                onAction = {
                    state.refreshInstalledEntry()
                    state.refreshEntry()
                }
            )
        } else {
            AppPageList {
                itemEntry(key = "changelog-summary", contentType = "changelog-summary") {
                    Column {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth,
                        ) {
                            AppIconEntry(
                                IconNewspaper,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW8Entry()
                            AppTitleSemiBoldTextEntry(
                                "${active.sizeEntry()} 个 App 有新版" +
                                    if (updates.sizeEntry() > active.sizeEntry()) {
                                        "，另有 ${updates.sizeEntry() - active.sizeEntry()} 个被你忽略了"
                                    } else {
                                        ""
                                    } +
                                    if (inStoreActive.isNotEmptyEntry()) {
                                        "，店内可直接更新 " +
                                            inStoreActive.sizeEntry() +
                                            " 个共 " +
                                            formatSizeEntry(activeBytes) +
                                            updatesUnknownSizeSuffixText(
                                                changelogInStoreUnknownSize
                                            )
                                    } else {
                                        ""
                                    } +
                                    if (externalActiveCount > 0) {
                                        "；官方外链 " +
                                            externalActiveCount +
                                            " 个要去官方页下"
                                    } else {
                                        ""
                                    },
                                modifier = sharedWeightEntry(1f)
                            )
                            if (inStoreActive.isNotEmptyEntry()) {
                                AppButtonEntry(
                                    onClick = {
                                        confirmChangelogAll =
                                            true
                                        hapticsTickEntry()
                                    },
                                    enabled =
                                        changelogAllTarget
                                            .isNotEmptyEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        updatesAllButtonText(
                                            changelogAllTarget
                                                .sizeEntry(),
                                            changelogAllActive,
                                        )
                                    )
                                }
                            }
                        }
                        AppBodyTextEntry(
                            changelogNotesSplitText(
                                updates.sizeEntry(),
                                notedIds.sizeEntry(),
                            ),
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                        AppRowSpaced8 {
                            AppTextButtonEntry( onClick = {
                                // Perf (v6.66.0): map +
                                // toSet copied twice;
                                // fill the set directly.
                                expanded = runEntry {
                                    val out =
                                        linkedHashSetEntry<String>(updates.sizeEntry() * 2)
                                    for (app in updates) {
                                        out.addEntry(app.id)
                                    }
                                    out
                                }
                                expandNotedFeedback = null
                                hapticsTickEntry()
                            }) { AppPlainTextEntry("全部展开") }
                            // changelog-notes-split
                            // (v10.412.0): only
                            // when some wrote notes
                            // and some did not;
                            // all-or-none is already
                            // covered by expand-all.
                            if (notedIds.isNotEmptyEntry() &&
                                notedIds.sizeEntry() <
                                updates.sizeEntry()
                            ) {
                                AppTextButtonEntry(
                                    onClick = {
                                        expanded = notedIds
                                        expandNotedFeedback =
                                            changelogExpandNotedFeedbackText(
                                                notedIds
                                                    .sizeEntry(),
                                                updates
                                                    .sizeEntry() -
                                                    notedIds
                                                        .sizeEntry(),
                                            )
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppPlainTextEntry(
                                        changelogExpandNotedButtonText(
                                            notedIds.sizeEntry()
                                        )
                                    )
                                }
                            }
                            AppTextButtonEntry( onClick = {
                                expanded = emptySetEntry()
                                expandNotedFeedback = null
                                hapticsTickEntry()
                            }) { AppPlainTextEntry("全部收起") }
                        }
                        val notedFeedback =
                            expandNotedFeedback
                        if (notedFeedback != null) {
                            AppBodySemiBoldTextEntry(
                                notedFeedback,
                                color = appPrimaryColorEntry()
                            )
                        }
                        val queuedFeedback =
                            changelogQueuedFeedback
                        if (queuedFeedback != null) {
                            AppBodySemiBoldTextEntry(
                                queuedFeedback,
                                color = appPrimaryColorEntry()
                            )
                        }
                        // changelog-row-ignore
                        // (v10.455.0)
                        val ignoreFeedback =
                            changelogIgnoreFeedback
                        if (ignoreFeedback != null) {
                            AppBodySemiBoldTextEntry(
                                ignoreFeedback,
                                color = appPrimaryColorEntry()
                            )
                        }
                        if (confirmChangelogAll) {
                            AppAlertDialogEntry(
                                onDismissRequest = {
                                    confirmChangelogAll =
                                        false
                                },
                                title = {
                                    AppPlainTextEntry(
                                        "全部更新？"
                                    )
                                },
                                text = {
                                    AppPlainTextEntry(
                                        updatesAllConfirmText(
                                            false,
                                            changelogAllTarget
                                                .sizeEntry(),
                                            formatSizeEntry(
                                                changelogAllBuckets
                                                    .third
                                            ),
                                            changelogAllActive,
                                            externalActiveCount,
                                            updates.sizeEntry() -
                                                active.sizeEntry(),
                                            changelogTargetUnknownSize,
                                        )
                                    )
                                },
                                confirmButton = {
                                    AppButtonEntry(
                                        onClick = {
                                            for (app in
                                                changelogAllTarget) {
                                                state
                                                    .downloadEntry(app)
                                            }
                                            changelogQueuedFeedback =
                                                updatesAllQueuedText(
                                                    changelogAllTarget
                                                        .sizeEntry(),
                                                    changelogAllActive,
                                                )
                                            confirmChangelogAll =
                                                false
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            updatesAllConfirmButtonText(
                                                changelogAllTarget
                                                    .sizeEntry()
                                            )
                                        )
                                    }
                                },
                                dismissButton = {
                                    AppTextButtonEntry(
                                        onClick = {
                                            confirmChangelogAll =
                                                false
                                        },
                                    ) {
                                        AppPlainTextEntry("先不")
                                    }
                                }
                            )
                        }
                    }
                }
                val shownUpdates = if (showAllChangelog) {
                    updates
                } else {
                    updates.takeCachedEntry(15)
                }
                itemsEntry(shownUpdates, key = { it.listKey }, contentType = { "app" }) { app ->
                    val info = state.installedEntry(app)
                    val ignored = app.id in state.ignoredUpdates
                    val isExpanded = app.id in expanded
                    AppColumnEntry(modifier = sharedAnimateItem()) {
                        AppRowEntry(
                            app = app,
                            favorite = app.id in state.favorites,
                            compareSelected = app.id in state.compareIds,
                            onToggleCompare = {
                                state.toggleCompareEntry(app)
                            },
                            // row-favorite-rest
                            // (v10.517.0)
                            onToggleFavorite = {
                                state.toggleFavoriteEntry(app)
                            },
                            installed = info,
                            download = state.downloads[app.id]
                                ?: SharedDownloadIdle,
                            onClick = { onApp(app) },
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) }
                        )
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidthPaddingStart8Top4,
                        ) {
                            AppSmallTextEntry(
                                "已装 ${info?.versionName ?: "未知版本"}" +
                                    " → 新版 ${app.versionName}" +
                                    " · 发布于 ${formatDateEntry(app.publishedAt)}" +
                                    if (ignored) " · 已忽略" else "",
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = sharedWeightEntry(1f)
                            )
                            AppTextButtonEntry( onClick = {
                                expanded = if (isExpanded) {
                                    expanded - app.id
                                } else {
                                    expanded + app.id
                                }
                                hapticsTickEntry()
                            }) {
                                AppIconEntry(
                                    if (isExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    modifier = SharedSize16
                                )
                                AppPlainTextEntry(
                                    if (isExpanded) {
                                        "收起说明"
                                    } else {
                                        "看更新说明"
                                    }
                                )
                            }
                        }
                        // changelog-row-ignore
                        // (v10.455.0): skip or
                        // restore this one update
                        // right on the row, no
                        // need to expand the
                        // notes first. The row
                        // stays in place; only
                        // the reminder mark, the
                        // summary counts and the
                        // update-all scope move,
                        // all from the same
                        // active list. Download
                        // state is untouched.
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidthPaddingStart8Top4,
                        ) {
                            AppTextButtonEntry( onClick = {
                                val nowIgnored =
                                    !ignored
                                val remaining =
                                    if (nowIgnored) {
                                        active.sizeEntry() - 1
                                    } else {
                                        active.sizeEntry() + 1
                                    }
                                state.toggleIgnoredEntry(app)
                                changelogIgnoreFeedback =
                                    changelogRowIgnoreFeedbackText(
                                        app.name,
                                        nowIgnored,
                                        remaining,
                                    )
                                hapticsTickEntry()
                            }) {
                                AppPlainTextEntry(
                                    changelogRowIgnoreButtonText(
                                        ignored
                                    )
                                )
                            }
                        }
                        AppFadeVisibilityEntry(isExpanded) {
                            AppCardEntry(
                                modifier = SharedFillMaxWidthPaddingTop4,
                                shape = appLargeShapeEntry(),
                                containerColor = appSurfaceContainerLowColorEntry(),
                            ) {
                                AppColumnPadding16 {
                                    AppSelectableTextEntry {
                                        if (app.releaseNotes.isBlankEntry()) {
                                            AppBodyTextEntry(
                                                "作者这次没有写更新说明。" +
                                                    "点上面的卡片进详情，" +
                                                    "能看版本历史和官方发布页。"
                                            )
                                        } else {
                                            // release-notes-
                                            // styled
                                            // (v10.553.0):
                                            // same styled
                                            // notes as the
                                            // detail page.
                                            AppBodyTextEntry(
                                                rememberStyledReleaseNotesEntry(
                                                    app.releaseNotes
                                                )
                                            )
                                        }
                                    }
                                    SpacerH8Entry()
                                    // changelog-row-
                                    // ignore (v10.455.0):
                                    // skip / restore
                                    // lives on the row
                                    // now; the expanded
                                    // card keeps only
                                    // the detail jump.
                                    AppOutlinedButtonFullEntry(
                                        onClick = { onApp(app) },
                                    ) { AppPlainTextEntry("看详情") }
                                }
                            }
                        }
                    }
                }
                if (updates.sizeEntry() > 15) {
                    itemEntry(key = "changelog-expand", contentType = "changelog-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllChangelog = !showAllChangelog
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllChangelog) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        updates.sizeEntry() + " 个"
                                }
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

private inline fun changelogActiveCached(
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
    val list = arrayListEntry<CatalogApp>(updates.sizeEntry())
    var bytes = 0L
    for (app in updates) {
        if (app.id !in ignored) {
            list.addEntry(app)
            if (!app.isExternal) {
                bytes += app.apkSize
            }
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
    StorageUsage? = null
private var storageRowsCache: List<StorageRowSpec>? = null

private inline fun storageRowsCached(
    usage: StorageUsage,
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

private inline fun storageRowsStore(
    usage: StorageUsage,
    rows: List<StorageRowSpec>,
) {
    storageUsageSource = usage
    storageRowsCache = rows
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun storageRowSpecDirect(
    key: String,
    icon: ImageVector,
    title: String,
    detail: String,
    bytes: Long,
    cleanLabel: String?,
): StorageRowSpec = StorageRowSpec(key, icon, title, detail, bytes, cleanLabel)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun storageRowSpecEntry(
    key: String,
    icon: ImageVector,
    title: String,
    detail: String,
    bytes: Long,
    cleanLabel: String?,
): StorageRowSpec =
    storageRowSpecDirect(key, icon, title, detail, bytes, cleanLabel)
