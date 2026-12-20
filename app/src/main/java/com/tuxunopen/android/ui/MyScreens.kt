@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import com.tuxunopen.android.BuildConfig
import com.tuxunopen.android.R
import com.tuxunopen.android.data.AppLog
import com.tuxunopen.android.data.GitHubAuth
import com.tuxunopen.android.data.USER_AGENT
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.dropDirect
import com.tuxunopen.android.data.DownloadRecords
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatMonthDay
import com.tuxunopen.android.data.compareVersions
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.maxOfDirect
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.sortByIntDescendingDirect
import com.tuxunopen.android.data.sortByIntDirect
import com.tuxunopen.android.data.sortByLongDescendingDirect
import com.tuxunopen.android.data.lastDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.uppercaseDirect
import com.tuxunopen.android.data.splitTagDirect
import com.tuxunopen.android.data.splitImportDirect
import com.tuxunopen.android.data.importIdsDirect
import com.tuxunopen.android.data.isBlankDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isNullOrBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.randomAvoidingDirect
import com.tuxunopen.android.data.isNullOrEmptyDirect
import com.tuxunopen.android.data.startsWithDirect
import com.tuxunopen.android.data.removePrefixDirect
import com.tuxunopen.android.data.indexOfDirect
import com.tuxunopen.android.data.lastIndexOfDirect
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.trimCharsDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.takeIfDirect
import com.tuxunopen.android.data.forEachDirect
import com.tuxunopen.android.data.substringDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.alsoDirect
import com.tuxunopen.android.data.sortDirect
import com.tuxunopen.android.data.sortWithDirect
import com.tuxunopen.android.data.clearRangeDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.emptySetDirect
import com.tuxunopen.android.data.mutableListOfDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.buildStringDirect


/**
 * One-pass group summary for the stats rankings
 * (v6.41.0): count, star total and the first three
 * representative names, accumulated without building
 * a full list per group.
 */
// Perf (v10.2.0): constant chip lists hoisted out
// of composition; contents and order unchanged.
private val THEME_MODES = listOfDirect(
    0 to "跟随系统", 1 to "浅色", 2 to "深色",
)
private val TAG_PRESETS = listOfDirect(
    "常用", "待试", "工具", "影音", "游戏",
)
private val KNOWN_SPDX = listOfDirect(
    "MIT", "Apache-2.0", "GPL-2.0", "GPL-3.0", "LGPL-2.1",
    "LGPL-3.0", "AGPL-3.0", "MPL-2.0", "BSD-2-Clause",
    "BSD-3-Clause", "EPL-1.0", "EPL-2.0", "EUPL-1.2",
    "ISC", "Zlib", "Unlicense", "CC0-1.0",
)

private data class GroupSummary(
    val label: String,
    val count: Int,
    val stars: Long,
    val representatives: String,
)

enum class MyPage {
    ROOT, QUEUE, RECORDS, INSTALLED, FAVORITES, OFFLINE, NEWLY,
    STATS, HEALTH, LICENSES, SETTINGS, ABOUT, STORAGE, CHANGELOG,
    RATINGS, CHANGES, HOME_LAYOUT, BATCH, INBOX,
    APP_HEALTH, TRAFFIC, RECOMMEND,
    FAV_SHARE, UPDATE_POLICY, CATALOG_VIZ, MONTHLY, WIDGET,
    SUBSCRIPTIONS, PERFORMANCE,
    HELP, COVERAGE, FEATURES, GITHUB,
}

// Perf (v6.60.0): the four stat spreads (top apps,
// failure notes, source/category) each ran groupingBy
// + eachCount + entries + sortedByDescending, building
// several lists. Count in one pass into a linked map
// (first-seen order kept), sort entries in place
// (stable, ties keep first-seen order) and trim to the
// limit. A null key skips the item, as the old filter
// did. Same labels, counts and order.
private fun <T> countDesc(
    items: List<T>,
    limit: Int,
    key: (T) -> String?,
): List<Map.Entry<String, Int>> {
    val counts = LinkedHashMap<String, Int>(64)
    for (item in items) {
        val label = key(item) ?: continue
        counts[label] = (counts[label] ?: 0) + 1
    }
    val out = ArrayList(counts.entries)
    out.sortByIntDescendingDirect { it.value }
    if (limit in 1 until out.size) {
        out.clearRangeDirect(limit, out.size)
    }
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyScreen(
    state: StoreState,
    page: MyPage,
    onPage: (MyPage) -> Unit,
    onApp: (CatalogApp) -> Unit,
    onCompare: () -> Unit = {},
    onCategoryDepth: () -> Unit = {},
    onOpenTab: (String) -> Unit = {},
) {
    when (page) {
        MyPage.ROOT -> MyRoot(state, onPage, onCompare, onCategoryDepth, onApp)
        MyPage.QUEUE -> DownloadQueueScreen(state, onApp) { onPage(MyPage.ROOT) }
        MyPage.RECORDS -> RecordsScreen(state, onApp, onBack = { onPage(MyPage.ROOT) })
        MyPage.INSTALLED -> InstalledScreen(state, onApp) { onPage(MyPage.ROOT) }
        MyPage.FAVORITES -> FavoritesScreen(state, onApp) { onPage(MyPage.ROOT) }
        MyPage.OFFLINE -> OfflineScreen(state, onApp) { onPage(MyPage.ROOT) }
        MyPage.NEWLY -> NewlyScreen(state, onApp) { onPage(MyPage.ROOT) }
        MyPage.STATS -> StatsScreen(state) { onPage(MyPage.ROOT) }
        MyPage.HEALTH -> CatalogHealthScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.LICENSES -> LicensesScreen(state) { onPage(MyPage.ROOT) }
        MyPage.SETTINGS -> SettingsScreen(
            state,
            onBack = { onPage(MyPage.ROOT) },
            onOpenStorage = { onPage(MyPage.STORAGE) },
            onOpenInbox = { onPage(MyPage.INBOX) },
            onOpenUpdatePolicy = { onPage(MyPage.UPDATE_POLICY) },
        )
        MyPage.BATCH -> BatchManageScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.INBOX -> NotificationCenterScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.ABOUT -> AboutScreen(state, onPage) {
            onPage(MyPage.ROOT)
        }
        MyPage.STORAGE -> StorageScreen(state) { onPage(MyPage.ROOT) }
        MyPage.CHANGELOG -> ChangelogScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.RATINGS -> RatingsScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.CHANGES -> CatalogChangesScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.HOME_LAYOUT -> HomeLayoutScreen(state) {
            onPage(MyPage.ROOT)
        }
        MyPage.APP_HEALTH -> AppHealthScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.TRAFFIC -> TrafficStatsScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.RECOMMEND -> SmartRecommendScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.FAV_SHARE -> FavoritesShareScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.UPDATE_POLICY -> UpdatePolicyScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.CATALOG_VIZ -> CatalogVizScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.MONTHLY -> MonthlyReportScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.WIDGET -> WidgetScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.SUBSCRIPTIONS -> SubscriptionManageScreen(
            state, onApp,
        ) { onPage(MyPage.ROOT) }
        MyPage.PERFORMANCE -> PerformanceScreen(state) {
            onPage(MyPage.ROOT)
        }
        MyPage.HELP -> HelpCenterScreen(
            state, onPage, onOpenTab, onCompare, onCategoryDepth,
        ) { onPage(MyPage.ROOT) }
        MyPage.COVERAGE -> CatalogCoverageScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
        MyPage.FEATURES -> FeatureListScreen(
            state, onPage, onOpenTab, onCompare, onCategoryDepth,
        ) { onPage(MyPage.ROOT) }
        MyPage.GITHUB -> GitHubScreen(state, onApp) {
            onPage(MyPage.ROOT)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyRoot(
    state: StoreState,
    onPage: (MyPage) -> Unit,
    onCompare: () -> Unit = {},
    onCategoryDepth: () -> Unit = {},
    onApp: (CatalogApp) -> Unit = {},
) {
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(colors = appTopAppBarColors(), title = { Text("我的", fontWeight = FontWeight.Bold) }, windowInsets = appTopAppBarWindowInsets())
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            CatalogFreshness(state)
            // 大换新第一波 (v6.88.0): overview hero with
            // real counts, official M3E tokens only.
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = appCardColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer), elevation = appCardElevation(),
            ) {
                Column(
                    modifier = SharedPadding20,
                    verticalArrangement = SpacedBy12,
                ) {
                    Text(
                        "我的开源商店",
                        style = sharedTextStyle(3, FontWeight.Bold),
                    )
                    // Simpler (v7.8.0): counts live on
                    // their own rows below (收藏/通知/
                    // 记录) and in the freshness card;
                    // hero no longer repeats them.
                    Text(
                        "收藏、下载、记录和设置都在这里。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            Text(
                "常用",
                style = sharedTextStyle(0, FontWeight.Bold),
                modifier = SharedPaddingStart4Top4,
            )
            GroupCard {
                // Slim (v6.7.0): this built a filtered list
                // just for its size, then counted it again,
                // on every recomposition (each progress
                // tick). One loop counts both; wording
                // unchanged.
                var queueTotal = 0
                var queueActive = 0
                for (download in state.downloads.values) {
                    if (download is DownloadState.Idle) continue
                    queueTotal++
                    if (download is DownloadState.Downloading ||
                        download is DownloadState.Verifying ||
                        download == DownloadState.Queued
                    ) {
                        queueActive++
                    }
                }
                MenuRow(
                    Icons.Filled.Queue,
                    "下载队列",
                    when {
                        queueTotal == 0 ->
                            "排队、下载、待安装的 App 都在这里管"
                        queueActive > 0 ->
                            "正在处理 $queueActive 个，共 $queueTotal 个"
                        else -> "有 $queueTotal 个等你处理"
                    },
                ) {
                    onPage(MyPage.QUEUE)
                }
                // History count (v7.2.0): real record
                // count on the row, cheap count() scan.
                val recordsContext = LocalContext.current
                val recordsCount = remember {
                    DownloadRecords.count(recordsContext)
                }
                MenuRow(
                    Icons.Filled.History,
                    "下载记录",
                    if (recordsCount == 0) {
                        "还没下载过，下过的 App 记在这里"
                    } else {
                        "一共下载过 $recordsCount 次，点开看成没成"
                    },
                ) {
                    onPage(MyPage.RECORDS)
                }
                MenuRow(Icons.Filled.Apps, "已装清单", "目录里你装了哪些") {
                    onPage(MyPage.INSTALLED)
                }
                MenuRow(
                    Icons.Filled.Notifications,
                    "通知中心",
                    when {
                        state.inbox.isEmptyDirect() ->
                            "更新、下载完成、目录变更都记在这里"
                        state.inboxUnread > 0 ->
                            "有 ${state.inboxUnread} 条未读，" +
                                "共 ${state.inbox.size} 条"
                        else ->
                            "共 ${state.inbox.size} 条，都读完了"
                    },
                ) {
                    onPage(MyPage.INBOX)
                }
                MenuRow(
                    Icons.Filled.Queue,
                    "批量管理",
                    if (state.batchSelection.isEmptyDirect()) {
                        "已装 App 批量更新、卸载、导出清单"
                    } else {
                        "已勾选 ${state.batchSelection.size} 个，" +
                            "点进去批量更新、卸载或导出"
                    },
                ) {
                    onPage(MyPage.BATCH)
                }
                MenuRow(
                    Icons.Filled.Favorite,
                    "我的收藏",
                    "收藏了 ${state.favorites.size} 个 App",
                ) {
                    onPage(MyPage.FAVORITES)
                }
                val ghContext = LocalContext.current
                val ghUser = remember {
                    GitHubAuth.cachedUser(ghContext)
                }
                val ghSignedIn = remember {
                    GitHubAuth.token(ghContext) != null
                }
                MenuRow(
                    Icons.Filled.Star,
                    "GitHub 账号",
                    when {
                        ghSignedIn && ghUser != null ->
                            "已登录 @${ghUser.login}，看我星标的"
                        ghSignedIn -> "已登录，看我星标的"
                        else -> "登录后能给 App 点星标"
                    },
                ) {
                    onPage(MyPage.GITHUB)
                }
                var lastMyRandomId by rememberSaveable {
                    mutableStateOf<String?>(null)
                }
                MenuRow(
                    Icons.Filled.AutoAwesome,
                    "随机 App",
                    "从 " + state.apps.size +
                        " 个里随机抽一个，不连着重复",
                ) {
                    val picked = state.apps
                        .randomAvoidingDirect(
                            lastMyRandomId,
                        ) { it.id }
                    if (picked != null) {
                        lastMyRandomId = picked.id
                        onApp(picked)
                    }
                }
                MenuRow(Icons.Filled.Settings, "设置", "刷新、下载、提醒") {
                    onPage(MyPage.SETTINGS)
                }
                MenuRow(Icons.Filled.Info, "关于", "版本、源码、日志") {
                    onPage(MyPage.ABOUT)
                }
            }
            var moreTools by rememberSaveableFalseState()
            GroupCard {
                MenuRow(
                    if (moreTools) Icons.Filled.ExpandLess
                    else Icons.Filled.ExpandMore,
                    "更多工具",
                    if (moreTools) "收起不常用的入口"
                    else "对比、统计、报告、分享等都在这里",
                ) {
                    moreTools = !moreTools
                    Haptics.tick()
                }
            }
            AnimatedVisibility(
                visible = moreTools,
                enter = SharedExpandFadeEnter,
                exit = SharedShrinkFadeExit,
            ) {
                Column(verticalArrangement = PageSpacedBy10) {
            GroupCard {
                MenuRow(
                    Icons.Filled.Share,
                    "收藏夹分享",
                    if (state.favorites.isEmptyDirect()) {
                        "把收藏夹分享给朋友，或粘贴导入别人的"
                    } else {
                        "分享 ${state.favorites.size} 个收藏，" +
                            "导入前先预览勾选"
                    },
                ) {
                    onPage(MyPage.FAV_SHARE)
                }
                MenuRow(
                    Icons.Filled.Star,
                    "我的评分",
                    if (state.ratingNotes.isEmptyDirect()) {
                        "给 App 打星、写笔记，只存在这台手机上"
                    } else {
                        "已记录 ${state.ratingNotes.size} 个，星高的排前面"
                    },
                ) {
                    onPage(MyPage.RATINGS)
                }
                MenuRow(
                    Icons.Filled.CompareArrows,
                    "应用对比",
                    if (state.compareIds.isEmptyDirect()) {
                        "选两个 App 并排比体积、星标、权限"
                    } else {
                        "已选 ${state.compareIds.size} 个，" +
                            if (state.compareIds.size >= 2) {
                                "点进去看对比表"
                            } else {
                                "再选一个就能比"
                            }
                    },
                ) {
                    onCompare()
                }
                val offlineContext = LocalContext.current
                // Perf (v10.15.0): this row shows only
                // the count and total size; totals()
                // skips the whole-catalog prefix table,
                // owner matching and sort list() does.
                // Same two numbers.
                val offlineTotals = remember(state.apps) {
                    OfflinePackages.totals(offlineContext)
                }
                MenuRow(
                    Icons.Filled.Download,
                    "离线安装包",
                    if (offlineTotals.first == 0) {
                        "缓存里还没有下好的安装包"
                    } else {
                        "缓存了 ${offlineTotals.first} 个安装包，共 " +
                            com.tuxunopen.android.data.formatSize(
                                offlineTotals.second,
                            )
                    },
                ) {
                    onPage(MyPage.OFFLINE)
                }
                MenuRow(
                    Icons.Filled.Newspaper,
                    "更新日志聚合",
                    "所有可更新 App 的更新说明，一页看完",
                ) {
                    onPage(MyPage.CHANGELOG)
                }
                MenuRow(
                    Icons.Filled.History,
                    "目录变更中心",
                    if (state.changeHistory.isEmptyDirect()) {
                        "目录新增、更新、下架了什么，一页看清"
                    } else {
                        "最近一次：" +
                            state.changeHistory.firstDirect().summary() +
                            "，共记了 ${state.changeHistory.size} 次"
                    },
                ) {
                    onPage(MyPage.CHANGES)
                }
                MenuRow(
                    Icons.Filled.Tune,
                    "首页区块",
                    "首页显示哪些区块、按什么顺序，自己排",
                ) {
                    onPage(MyPage.HOME_LAYOUT)
                }
                MenuRow(
                    Icons.Filled.NewReleases,
                    "新收录日志",
                    if (state.newlyAddedLog.isEmptyDirect()) {
                        "目录新增 App 时会记在这里"
                    } else {
                        "最近新收录了 ${state.newlyAddedLog.size} 个 App"
                    },
                ) {
                    onPage(MyPage.NEWLY)
                }
            }
            GroupCard {
                MenuRow(
                    Icons.Filled.Info, "帮助中心",
                    "常见问题分组搜索，答案下直达对应页面",
                ) {
                    onPage(MyPage.HELP)
                }
                MenuRow(
                    Icons.Filled.Description, "全功能清单",
                    "商店所有功能一页看完，点条目直达",
                ) {
                    onPage(MyPage.FEATURES)
                }
                MenuRow(
                    Icons.Filled.BarChart, "目录覆盖报告",
                    "已收录 ${state.apps.size} 个 App，" +
                        "规模、资料覆盖与缺口一页看清",
                ) {
                    onPage(MyPage.COVERAGE)
                }
            }
            GroupCard {
                val cleanContext = LocalContext.current
                val storageUsage = remember(state.apps) {
                    com.tuxunopen.android.data.StorageManager
                        .usage(cleanContext)
                }
                MenuRow(
                    Icons.Filled.Storage,
                    "存储占用管理",
                    "商店共占 " +
                        com.tuxunopen.android.data.formatSize(
                            storageUsage.totalBytes,
                        ) +
                        "，缓存、离线包、记录分项看和清",
                ) {
                    onPage(MyPage.STORAGE)
                }
                MenuRow(Icons.Filled.Gavel, "许可证说明", "开源许可证都是啥意思") {
                    onPage(MyPage.LICENSES)
                }
                MenuRow(Icons.Filled.Share, "分享我的清单", "收藏和已装的 App 一键分享") {
                    // Slim (v6.11.0): two catalog scans (the
                    // second with an installed lookup each);
                    // one pass now, lists unchanged.
                    // Perf (v10.16.0): favorites resolve
                    // through the central id index and
                    // installed apps come from the
                    // central pairs, both sorted back
                    // into catalog order; the shared
                    // text is byte-for-byte the same.
                    val shareById = state.appsById()
                    val shareIndex = state.appsIndex()
                    val favs = mutableListOfDirect<CatalogApp>()
                    for (id in state.favorites) {
                        val app = shareById[id]
                        if (app != null) favs += app
                    }
                    favs.sortWithDirect(
                        compareBy {
                            shareIndex[it.id]
                                ?: Int.MAX_VALUE
                        },
                    )
                    val installed = mutableListOfDirect<CatalogApp>()
                    for (pair in state.installedPairs()) {
                        installed += pair.first
                    }
                    installed.sortWithDirect(
                        compareBy {
                            shareIndex[it.id]
                                ?: Int.MAX_VALUE
                        },
                    )
                    val text = buildStringDirect {
                        appendLine("我在 TuxunOpen 的开源 App 清单")
                        if (favs.isNotEmptyDirect()) {
                            appendLine("收藏：")
                            favs.forEachDirect {
                                appendLine("· ${it.name} ${it.intro}")
                            }
                        }
                        if (installed.isNotEmptyDirect()) {
                            appendLine("已装：")
                            installed.forEachDirect {
                                appendLine("· ${it.name} ${it.versionName}")
                            }
                        }
                        appendLine(
                            "商店不托管安装包，全部直连作者官方渠道。",
                        )
                    }
                    cleanContext.safeStartActivity(
                        android.content.Intent.createChooser(
                            android.content.Intent(
                                android.content.Intent.ACTION_SEND,
                            ).applyDirect {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT, text,
                                )
                            },
                            "分享我的清单",
                        ),
                    )
                }
                MenuRow(Icons.Filled.BarChart, "商店统计", "收录了多少、都从哪来") {
                    onPage(MyPage.STATS)
                }
                MenuRow(
                    Icons.Filled.VerifiedUser,
                    "目录健康度",
                    "图标、截图、权限齐不齐，缺口在哪",
                ) {
                    onPage(MyPage.HEALTH)
                }
                MenuRow(
                    Icons.Filled.HealthAndSafety,
                    "应用健康体检",
                    "已装 App 过期、停更、权限、体积一页查清",
                ) {
                    onPage(MyPage.APP_HEALTH)
                }
                MenuRow(
                    Icons.Filled.AutoAwesome,
                    "为你推荐",
                    "按收藏、评分、已装在本机算，不联网",
                ) {
                    onPage(MyPage.RECOMMEND)
                }
                MenuRow(
                    Icons.Filled.DataUsage,
                    "流量统计",
                    "下载用了多少流量，历史可导出",
                ) {
                    onPage(MyPage.TRAFFIC)
                }
                MenuRow(
                    Icons.Filled.CalendarMonth,
                    "存储与流量月报",
                    "按月看下载流量和商店占用，可导出",
                ) {
                    onPage(MyPage.MONTHLY)
                }
                MenuRow(
                    Icons.Filled.Widgets,
                    "桌面小部件",
                    "更新数和推荐放桌面，预览、刷新、添加",
                ) {
                    onPage(MyPage.WIDGET)
                }
                MenuRow(
                    Icons.Filled.NotificationsActive,
                    "订阅管理",
                    if (state.catalogSubscriptions.isEmptyDirect() &&
                        state.subscriptions.isEmptyDirect()
                    ) {
                        "订阅分类或作者，有新 App 收录就提醒"
                    } else {
                        "已订阅 " +
                            state.catalogSubscriptions.size +
                            " 个分类/作者、" +
                            state.subscriptions.size +
                            " 个单应用更新"
                    },
                ) {
                    onPage(MyPage.SUBSCRIPTIONS)
                }
                MenuRow(
                    Icons.Filled.Speed,
                    "性能与内存",
                    "启动和目录耗时、内存缓存、预加载档位",
                ) {
                    onPage(MyPage.PERFORMANCE)
                }
                MenuRow(
                    Icons.Filled.Insights,
                    "分类深度",
                    "每个分类的趋势、活跃榜、质量榜",
                ) {
                    onCategoryDepth()
                }
                MenuRow(
                    Icons.Filled.PieChart,
                    "目录分布",
                    "许可证、来源、分类、体积、质量、活跃度分布图",
                ) {
                    onPage(MyPage.CATALOG_VIZ)
                }
                MenuRow(
                    Icons.Filled.SystemUpdate,
                    "更新策略",
                    com.tuxunopen.android.data.AutoUpdatePolicy
                        .summary(state.settings),
                ) {
                    onPage(MyPage.UPDATE_POLICY)
                }
            }
                }
            }
            Spacer(SharedHeight24)
        }
    }
}

@Composable
fun GroupCard(content: @Composable () -> Unit) {
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPaddingVertical6) { content() }
    }
}

@Composable
fun MenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = SharedFillMaxWidth
            .semantics(mergeDescendants = true) {
                contentDescription = title + "。" + subtitle
            }
            .clickable(role = Role.Button) { onClick() }
            .then(SharedPaddingH18V14),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = SharedSize44
                .then(sharedClipModifier(MaterialTheme.shapes.large))
                .then(sharedBackgroundModifier(
                    MaterialTheme.colorScheme.secondaryContainer)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme
                    .onSecondaryContainer,
            )
        }
        Spacer(SharedWidth16)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        colors = appTopAppBarColors(),
        title = { Text(title, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(colors = appIconButtonColors(), onClick = onBack, shapes = appIconButtonShapes()) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
            }
        },
        windowInsets = appTopAppBarWindowInsets(),
    )
}

/**
 * Offline packages: APKs already downloaded into the store cache.
 * List / size / install / delete / clean-all, all on real files.
 */
@Composable
private fun OfflineScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var tick by rememberZeroIntState()
    var confirmClean by rememberFalseState()
    var note by rememberNullState<String>()
    @Suppress("UNUSED_EXPRESSION")
    tick
    // Slim (v5.1.0): the cache-dir scan used to re-run on
    // every recomposition (each download-progress tick);
    // cache it and only rescan after delete/clean, a
    // catalog change, or a newly finished download.
    // Default to fifteen packages with an expand toggle;
    // clean-all still clears every package, not just shown.
    var offlineExpanded by rememberSaveableFalseState()
    // Slim (v6.7.0): the ready count and the active-id set
    // below were two uncached passes over the downloads on
    // every progress tick; one loop gathers both.
    var readyCount = 0
    val activeIdSet = HashSet<String>(state.downloads.size * 2)
    for ((id, download) in state.downloads) {
        when (download) {
            is DownloadState.ReadyToInstall -> readyCount++
            is DownloadState.Downloading,
            DownloadState.Queued,
            DownloadState.Verifying,
            -> activeIdSet.add(id)
            else -> Unit
        }
    }
    val packages = remember(tick, state.apps, readyCount) {
        OfflinePackages.list(context, state.apps)
    }
    val shownPackages = if (offlineExpanded) {
        packages
    } else {
        packages.takeCachedDirect(15)
    }
    val activeIds: Set<String> = activeIdSet
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("离线安装包", onBack)
        if (packages.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.Download,
                title = "缓存里还没有安装包",
                subtitle = "在商店里下载过的 App 安装包会留在这里，" +
                    "没网时也能直接装。去首页逛逛吧。",
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding,
                verticalArrangement = PageSpacedBy10,
            ) {
                item(key = "offline-summary") {
                    val packagesBytes = remember(packages) {
                        // Perf (v6.65.0): sumOf lambda
                        // pass; add directly.
                        var total = 0L
                        for (pkg in packages) {
                            total += pkg.sizeBytes
                        }
                        total
                    }
                    GroupCard {
                        Column(modifier = SharedPadding18) {
                            Text(
                                "共 ${packages.size} 个安装包，占 " +
                                    com.tuxunopen.android.data
                                        .formatSize(
                                            // Slim (v6.11.0):
                                            // remembered below
                                            // via packagesBytes.
                                            packagesBytes,
                                        ),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (note != null) {
                                Spacer(SharedHeight6)
                                Text(
                                    note ?: "",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Spacer(SharedHeight10)
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = { confirmClean = true },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("全部清理")
                            }
                        }
                    }
                }
                items(shownPackages, key = { it.file.absolutePath }, contentType = { "app" }) { pkg ->
                    val isActive = pkg.app?.id in activeIds
                    Card(
                        modifier = SharedFillMaxWidth
                            .animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                        shape = MaterialTheme.shapes.large,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding16) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                if (pkg.app != null) {
                                    AppIcon(pkg.app, size = 48)
                                } else {
                                    Icon(
                                        Icons.Filled.Apps,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme
                                            .primary,
                                        modifier = SharedSize48,
                                    )
                                }
                                Spacer(SharedWidth14)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pkg.app?.name
                                            ?: pkg.file.name,
                                        style = MaterialTheme.typography
                                            .titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = listOfDirect(
                                            pkg.versionLabel
                                                .ifBlankDirect { "版本未知" },
                                            com.tuxunopen.android.data
                                                .formatSize(
                                                    pkg.sizeBytes,
                                                ),
                                            com.tuxunopen.android.data
                                                .formatDateTime(
                                                    pkg.modifiedMillis,
                                                ),
                                        ).joinDirect(" · ") +
                                            if (pkg.partial) {
                                                " · 没下完"
                                            } else {
                                                ""
                                            } +
                                            if (isActive) {
                                                " · 正在下载"
                                            } else {
                                                ""
                                            },
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Spacer(SharedHeight10)
                            // FlowRow (v2.8.0 squeeze audit):
                            // three buttons wrap instead of
                            // squeezing each other on narrow
                            // screens / large fonts.
                            FlowRow(
                                horizontalArrangement =
                                    SpacedBy8,
                                verticalArrangement =
                                    SpacedBy8,
                            ) {
                                if (!pkg.partial) {
                                    Button(
                                        colors = appButtonColors(),
                                        onClick = {
                                            if (!com.tuxunopen.android
                                                    .data.Downloader
                                                    .canInstall(context)
                                            ) {
                                                note = "还没允许 " +
                                                    "TuxunOpen 安装应用，" +
                                                    "去系统设置里允许后" +
                                                    "再回来装。"
                                                try {
                                                    context.safeStartActivity(
                                                        Intent(
                                                            android.provider
                                                                .Settings
                                                                .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                                            Uri.parse(
                                                                "package:" +
                                                                    context
                                                                        .packageName,
                                                            ),
                                                        ).addFlags(
                                                            Intent
                                                                .FLAG_ACTIVITY_NEW_TASK,
                                                        ),
                                                    )
                                                } catch (_: Exception) {
                                                    // v3.1.0 external
                                                    // audit: never
                                                    // stay silent
                                                    // when the
                                                    // settings jump
                                                    // failed.
                                                    note = "还没允许 " +
                                                        "TuxunOpen 安装" +
                                                        "应用，系统设置" +
                                                        "也没打开。请到" +
                                                        "系统设置里允许" +
                                                        " TuxunOpen " +
                                                        "安装应用，再回" +
                                                        "来装。"
                                                }
                                            } else {
                                                try {
                                                    context.safeStartActivity(
                                                        com.tuxunopen
                                                            .android.data
                                                            .Downloader
                                                            .installIntent(
                                                                context,
                                                                pkg.file,
                                                            ),
                                                    )
                                                } catch (e: Exception) {
                                                    note = "调起安装失败：" +
                                                        (e.message ?: "")
                                                }
                                            }
                                        },
                                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                                        contentPadding = SharedButtonContentPadding,
                                    ) { Text("安装这个包") }
                                }
                                if (pkg.app != null) {
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = { onApp(pkg.app) },
                                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                        contentPadding = SharedButtonContentPadding,
                                    ) { Text("看详情") }
                                }
                                OutlinedButton(
                                    colors = appOutlinedButtonColors(),
                                    onClick = {
                                        pkg.file.delete()
                                        note = "已删除 " +
                                            (pkg.app?.name
                                                ?: pkg.file.name)
                                        tick++
                                        Haptics.tick()
                                    },
                                    enabled = !isActive,
                                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(!isActive),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                    )
                                    Spacer(SharedWidth6)
                                    Text("删除")
                                }
                            }
                        }
                    }
                }
                if (packages.size > 15) {
                    item(key = "offline-toggle") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                offlineExpanded = !offlineExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                if (offlineExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                                modifier = SharedSize18,
                            )
                            Spacer(SharedWidth6)
                            Text(
                                if (offlineExpanded) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 ${packages.size} 个"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    if (confirmClean) {
        AlertDialog(
            onDismissRequest = { confirmClean = false },
            title = { Text("全部清理？") },
            text = {
                Text(
                    "会删掉缓存里的 ${packages.size} 个安装包" +
                        "（正在下载的不会动）。已经装好的 App 不受影响，" +
                        "以后想装要重新下载。",
                )
            },
            confirmButton = {
                TextButton(colors = appTextButtonColors(), onClick = {
                    var freed = 0L
                    var kept = 0
                    for (pkg in packages) {
                        if (pkg.app?.id in activeIds) {
                            kept++
                        } else {
                            freed += pkg.sizeBytes
                            pkg.file.delete()
                        }
                    }
                    note = "已清理 " +
                        com.tuxunopen.android.data.formatSize(freed) +
                        if (kept > 0) {
                            "，正在下载的 $kept 个没动"
                        } else {
                            ""
                        }
                    confirmClean = false
                    tick++
                    Haptics.doubleClick()
                }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("清理") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirmClean = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("先不")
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

/** Newly-added catalog log, from local snapshot comparison. */
@Composable
private fun NewlyScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // Slim (v5.1.0): the log only grows as the crawler
    // finds new apps; default to the newest fifteen with
    // an expand toggle, app lookup via an id index.
    var newlyExpanded by rememberSaveableFalseState()
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    val shownNewly = if (newlyExpanded) {
        state.newlyAddedLog
    } else {
        state.newlyAddedLog.takeCachedDirect(15)
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("新收录日志", onBack)
        if (state.newlyAddedLog.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.NewReleases,
                title = "还没有新收录记录",
                subtitle = "目录下次新增 App 时会记在这里。" +
                    "第一次打开只记下现有目录，不把老 App 算成新收录。",
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding,
                verticalArrangement = PageSpacedBy10,
            ) {
                // v6.27.0: same app logged twice at the same
                // millisecond (restore/re-add) would collide;
                // index joins the key.
                itemsIndexed(
                    shownNewly,
                    key = { index, entry ->
                        entry.timeMillis.toString() + "-" +
                            entry.appId + "-" + index
                    },
                    contentType = { _, _ -> "app" },
                ) { _, entry ->
                    val app = appById[entry.appId]
                    if (app != null) {
                        Column(modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec)) {
                            AppRow(
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(app) },
                                installed = state.installed(app),
                                download = state.downloads[app.id]
                                    ?: DownloadState.Idle,
                                onClick = { onApp(app) },
                                onDownload = { state.download(app) },
                                onInstall = { state.install(app) },
                                onOpen = { state.open(app) },
                                onCancel = {
                                    state.cancelDownload(app)
                                },
                            )
                            Text(
                                text = "新收录于 " + formatDateTime(
                                    entry.timeMillis,
                                ),
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = SharedPaddingStart8Top4,
                            )
                        }
                    } else {
                        GroupCard {
                            Column(
                                modifier = SharedPadding18,
                            ) {
                                Text(
                                    entry.appName,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "新收录于 " + formatDateTime(
                                        entry.timeMillis,
                                    ) + "，现在目录里已经没有它了。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                if (state.newlyAddedLog.size > 15) {
                    item(key = "newly-toggle") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                newlyExpanded = !newlyExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                if (newlyExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                                modifier = SharedSize18,
                            )
                            Spacer(SharedWidth6)
                            Text(
                                if (newlyExpanded) {
                                    "收起，只看最近十五条"
                                } else {
                                    "展开全部 " +
                                        state.newlyAddedLog.size +
                                        " 条"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Queue order: active first, then ready, then failed. */
private fun queueRank(download: DownloadState): Int = when (download) {
    is DownloadState.Downloading -> 0
    DownloadState.Verifying -> 1
    DownloadState.Queued -> 2
    is DownloadState.ReadyToInstall -> 3
    is DownloadState.Failed -> 4
    DownloadState.Idle -> 5
}

private fun queueStatusText(download: DownloadState): String =
    when (download) {
        is DownloadState.Downloading -> buildStringDirect {
            append("下载中 " + download.percent + "%")
            if (download.totalBytes > 0) {
                append(
                    " · " + com.tuxunopen.android.data
                        .formatSize(download.doneBytes) + " / " +
                        com.tuxunopen.android.data
                            .formatSize(download.totalBytes),
                )
            }
            if (download.bytesPerSecond > 0) {
                append(
                    " · " + com.tuxunopen.android.data
                        .formatSize(download.bytesPerSecond) + "/s",
                )
            }
            val note = download.note ?: if (download.attempt > 1) {
                "网络中断，正在重试（第 ${download.attempt} 次）…"
            } else {
                null
            }
            if (note != null) append("\n" + note)
        }
        DownloadState.Queued -> "排队中，等前面的下完"
        DownloadState.Verifying -> "校验中，核对包名和校验值"
        is DownloadState.ReadyToInstall -> "下好了，点安装就能装"
        is DownloadState.Failed -> download.reason
        DownloadState.Idle -> ""
    }

/**
 * Download queue (v0.9.0): every non-idle download in one place —
 * queued / downloading / verifying / ready / failed — with
 * cancel, retry, install and clear-finished actions wired to the
 * same StoreState calls the lists use.
 */
@Composable
private fun DownloadQueueScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // Slim (v6.12.0): filter+sort reran on every
    // recomposition (progress ticks are frequent);
    // remembered on the catalog and download table.
    val entries = remember(state.apps, state.downloads) {
        // Perf (v10.25.0): re-entry cache keyed by
        // catalog + downloads table identity; any
        // progress tick swaps the table and it
        // rebuilds once. Same rows, same order.
        queueEntriesCached(state) ?: run {
        // Perf (v10.15.0): progress ticks recompose
        // this screen constantly, and each tick used
        // to scan the whole ~3000-app catalog looking
        // for the few non-idle downloads. Walk the
        // downloads table instead, resolve each hit
        // through the central id index, and sort by
        // queue rank then catalog position -- exactly
        // the old catalog-order-then-stable-rank
        // result. Catalog ids are deduped at parse.
        val byId = state.appsById()
        val index = state.appsIndex()
        val rows = ArrayList<
            Pair<CatalogApp, DownloadState>,
        >()
        for ((id, download) in state.downloads) {
            if (download is DownloadState.Idle) continue
            val app = byId[id] ?: continue
            rows.add(app to download)
        }
        rows.sortWithDirect(
            compareBy<
                Pair<CatalogApp, DownloadState>,
                > {
                queueRank(it.second)
            }.thenBy { index[it.first.id] ?: Int.MAX_VALUE },
        )
        queueEntriesStore(state, rows)
        rows
        }
    }
    // Slim (v5.4.0): queue defaults to first 15; pause-all
    // and clear-finished still cover the whole queue.
    var showAllQueue by rememberSaveable {
        mutableStateOf(false)
    }
    // State restore (v7.1.0): queue scroll survives
    // rotation/process death like the other tabs.
    val queueListState = rememberSaveableLazyListState("queue-scroll")
    // Slim (v6.0.0): one pass over the queue instead of two
    // filters plus six separate counts; progress ticks
    // recompose this screen constantly.
    val active = mutableListOfDirect<Pair<CatalogApp, DownloadState>>()
    val finished = mutableListOfDirect<Pair<CatalogApp, DownloadState>>()
    var pausable = 0
    var downloadingCount = 0
    var queuedCount = 0
    var verifyingCount = 0
    var readyCount = 0
    var failedCount = 0
    for (entry in entries) {
        when (entry.second) {
            is DownloadState.Downloading -> {
                active.add(entry); pausable++; downloadingCount++
            }
            is DownloadState.Verifying -> {
                active.add(entry); verifyingCount++
            }
            DownloadState.Queued -> {
                active.add(entry); pausable++; queuedCount++
            }
            is DownloadState.ReadyToInstall -> {
                finished.add(entry); readyCount++
            }
            is DownloadState.Failed -> {
                finished.add(entry); failedCount++
            }
            else -> Unit
        }
    }
    // True pause-all (v1.1.0): gate in the data layer, entries
    // stay in the queue with progress kept.
    val pausedAll = state.pausedAll
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("下载队列", onBack)
        if (entries.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.Queue,
                title = "队列是空的",
                subtitle = "开始下载后，排队、进度和待安装的 App " +
                    "都会统一列在这里。",
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                state = queueListState,
                contentPadding = PageContentPadding16,
                verticalArrangement = PageSpacedBy10,
            ) {
                item(key = "queue-summary") {
                    GroupCard {
                        Column(modifier = SharedPadding18) {
                            Text(
                                "共 ${entries.size} 个" +
                                    if (active.isNotEmptyDirect()) {
                                        "，正在处理 ${active.size} 个"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "下载中 " + downloadingCount +
                                    " · 排队 " + queuedCount +
                                    " · 校验中 " + verifyingCount +
                                    " · 待安装 " + readyCount +
                                    " · 没下成 " + failedCount,
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            if (pausedAll && pausable > 0) {
                                Text(
                                    "已全部暂停 $pausable 个，" +
                                        "进度都保留着，" +
                                        "点「继续全部」接着下，" +
                                        "不用从头来。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (active.isNotEmptyDirect() ||
                                finished.isNotEmptyDirect()
                            ) {
                                Spacer(SharedHeight10)
                                FlowRow(
                                    horizontalArrangement =
                                        SpacedBy8,
                                    modifier = SharedFillMaxWidth,
                                    verticalArrangement = SpacedBy8,
                                ) {
                                    if (pausable > 0 && !pausedAll) {
                                        Button(
                                            colors = appButtonColors(),
                                            onClick = {
                                                state.pauseAllDownloads()
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), elevation = appButtonElevation(),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Icon(
                                                Icons.Filled.Pause,
                                                contentDescription = null,
                                            )
                                            Spacer(SharedWidth6)
                                            Text("全部暂停")
                                        }
                                    }
                                    if (pausedAll && pausable > 0) {
                                        Button(
                                            colors = appButtonColors(),
                                            onClick = {
                                                state
                                                    .resumePausedDownloads()
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), elevation = appButtonElevation(),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Icon(
                                                Icons.Filled.PlayArrow,
                                                contentDescription = null,
                                            )
                                            Spacer(SharedWidth6)
                                            Text(
                                                "继续全部（" +
                                                    pausable +
                                                    "）",
                                            )
                                        }
                                    }
                                    if (active.isNotEmptyDirect()) {
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {
                                                active.forEachDirect {
                                                    state.cancelDownload(
                                                        it.first,
                                                    )
                                                }
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Icon(
                                                Icons.Filled.Close,
                                                contentDescription = null,
                                            )
                                            Spacer(SharedWidth6)
                                            Text("全部取消")
                                        }
                                    }
                                    if (finished.isNotEmptyDirect()) {
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {
                                                finished.forEachDirect {
                                                    state.dismissDownload(
                                                        it.first,
                                                    )
                                                }
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteSweep,
                                                contentDescription = null,
                                            )
                                            Spacer(SharedWidth6)
                                            Text("清除已结束")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                val shownEntries = if (showAllQueue) {
                    entries
                } else {
                    entries.takeCachedDirect(15)
                }
                items(shownEntries, key = { it.first.listKey }, contentType = { "app" }) { (app, download) ->
                    Card(
                        onClick = { onApp(app) },
                        modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec).then(SharedFillMaxWidth),
                        shape = MaterialTheme.shapes
                            .extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding16) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                AppIcon(app, size = 56)
                                Spacer(SharedWidth12)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        app.name,
                                        style = MaterialTheme
                                            .typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow =
                                            TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        app.versionName + " · " +
                                            com.tuxunopen.android.data
                                                .formatSize(app.apkSize),
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                                if (download is
                                    DownloadState.Downloading ||
                                    download == DownloadState.Queued ||
                                    download == DownloadState.Verifying
                                ) {
                                    LoadingIndicator(
                                        modifier = SharedSize24,
                                    )
                                }
                            }
                            Spacer(SharedHeight10)
                            Text(
                                if (pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        DownloadState.Queued)
                                ) {
                                    "已暂停 · " +
                                        queueStatusText(download)
                                } else {
                                    queueStatusText(download)
                                },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = if (download is
                                    DownloadState.Failed
                                ) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                },
                            )
                            when (download) {
                                is DownloadState.Downloading -> {
                                    Spacer(SharedHeight8)
                                    LinearProgressIndicator(
                                        progress = {
                                            download.percent / 100f
                                        },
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
                                }
                                DownloadState.Queued,
                                DownloadState.Verifying -> {
                                    Spacer(SharedHeight8)
                                    LinearProgressIndicator(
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
                                }
                                else -> Unit
                            }
                            Spacer(SharedHeight12)
                            FlowRow(
                                horizontalArrangement =
                                    SpacedBy8,
                                modifier = SharedFillMaxWidth,
                                verticalArrangement = SpacedBy8,
                            ) {
                                when (download) {
                                    is DownloadState.Downloading,
                                    DownloadState.Queued -> {
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {
                                                state.cancelDownload(app)
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Text("取消下载")
                                        }
                                    }
                                    DownloadState.Verifying -> {
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {},
                                            enabled = false,
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(false),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Text("校验中，不能取消")
                                        }
                                    }
                                    is DownloadState.ReadyToInstall -> {
                                        Button(
                                            colors = appButtonColors(),
                                            onClick = {
                                                state.install(app)
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), elevation = appButtonElevation(),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Text("安装")
                                        }
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {
                                                state.dismissDownload(app)
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Text("先放着")
                                        }
                                    }
                                    is DownloadState.Failed -> {
                                        Button(
                                            colors = appButtonColors(),
                                            onClick = {
                                                state.download(app)
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), elevation = appButtonElevation(),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Icon(
                                                Icons.Filled.Refresh,
                                                contentDescription = null,
                                            )
                                            Spacer(SharedWidth6)
                                            Text("重试")
                                        }
                                        OutlinedButton(
                                            colors = appOutlinedButtonColors(),
                                            onClick = {
                                                state.dismissDownload(app)
                                            },
                                            shapes = ButtonDefaults
                                                .shapes(), border = appOutlinedButtonBorder(true),
                                                contentPadding = SharedButtonContentPadding,
                                        ) {
                                            Text("清除")
                                        }
                                    }
                                    DownloadState.Idle -> Unit
                                }
                            }
                        }
                    }
                }
                if (entries.size > 15) {
                    item(key = "queue-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllQueue = !showAllQueue
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllQueue) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        entries.size + " 个"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordsScreen(state: StoreState, onApp: (CatalogApp) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var recordsTick by rememberZeroIntState()
    val records = remember(recordsTick) { DownloadRecords.list(context) }
    // Slim (v4.7.0): up to 50 record cards fully expanded made
    // recent downloads hard to reach; show the newest 15 first.
    var recordsExpanded by rememberSaveableFalseState()
    val okCount = remember(records) {
        // Perf (v10.33.0): re-entry cache keyed by
        // the records identity; same number.
        recordsOkCached(records) ?: run {
        // Perf (v6.65.0): count{} lambda pass; count
        // directly. Same number.
        var count = 0
        for (record in records) {
            if (record.ok) count++
        }
        recordsOkStore(records, count)
        count
        }
    }
    // Slim (v6.13.0): id index remembered; each record row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("下载记录", onBack)
        val recordsContext = LocalContext.current
        Row(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V2),
            horizontalArrangement = Arrangement.End,
        ) {
            androidx.compose.material3.TextButton(onClick = {
                com.tuxunopen.android.data.DownloadRecords
                    .clear(recordsContext)
                recordsTick++
            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding, colors = appTextButtonColors()) { Text("清空记录") }
        }
        if (records.isNotEmptyDirect()) {
            Text(
                "一共下载过 ${records.size} 次，成功 " +
                    "$okCount 次，没下成 " +
                    "${records.size - okCount} 次",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = SharedPaddingH16V2,
            )
        }
        AnimatedContent(
            targetState = records.isEmptyDirect(),
            label = "records",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            EmptyState(
                icon = Icons.Filled.Download,
                title = "还没下载过",
                subtitle = "在商店里下的 App 会记在这里。",
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding16,
                verticalArrangement = PageSpacedBy10,
            ) {
                itemsIndexed(
                    if (recordsExpanded) records else records.takeCachedDirect(15),
                    key = { index, record -> record.appId + record.timeMillis + index },
                    contentType = { _, _ -> "record" },
                ) { _, record ->
                    val recordApp = appById[record.appId]
                    Card(
                        onClick = { recordApp?.letDirect(onApp) },
                        modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec).then(SharedFillMaxWidth),
                        shape = MaterialTheme.shapes.large,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding16) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${record.appName} ${record.version}",
                                    style = sharedTextStyle(0, FontWeight.SemiBold),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(colors = appIconButtonColors(), onClick = {
                                    if (DownloadRecords.delete(context, record)) {
                                        recordsTick++
                                        Haptics.tick()
                                    }
                                }, shapes = appIconButtonShapes()) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "删除 " + record.appName + " 的下载记录",
                                        tint = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                formatDateTime(record.timeMillis) +
                                    if (record.ok) " · 已校验" else " · 没下成",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                record.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (record.ok) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                    }
                }
                if (records.size > 15) {
                    item(key = "records-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                recordsExpanded = !recordsExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (recordsExpanded) {
                                    "收起，只看最近 15 条"
                                } else {
                                    "展开全部 ${records.size} 条记录"
                                },
                            )
                            Icon(
                                if (recordsExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

/**
 * Installed list with size ranking (v0.9.0): biggest first, each
 * row shows rank, base-APK size and share of the total, plus an
 * uninstall entry that hands off to the system uninstaller.
 * Sizes are the installed base APK only — app data is not counted,
 * and the header says so.
 */
@Composable
private fun InstalledScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val context = LocalContext.current
    var uninstallTarget by rememberNullState<CatalogApp>()
    // Batch uninstall multi-select (v1.0.0). Android only ever
    // uninstalls one app per system confirmation, so the batch
    // is a queue: each system screen returning launches the next.
    var selecting by rememberFalseState()
    var selectedIds by rememberEmptyStringSetState()
    var showBatchConfirm by rememberFalseState()
    // Slim (v5.7.0): the size-ranked installed list was
    // shown in full; default to first 15. Select-all and
    // batch uninstall still cover everything.
    var showAllInstalled by rememberSaveableFalseState()
    var uninstallQueue by remember {
        mutableStateOf<List<CatalogApp>>(emptyListDirect())
    }
    var uninstallLauncher:
        androidx.activity.result.ActivityResultLauncher<Intent>? = null
    uninstallLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        val rest = uninstallQueue.dropDirect(1)
        uninstallQueue = rest
        state.refreshInstalled()
        val next = rest.firstDirectOrNull()
        if (next != null) {
            val intent = uninstallIntentOrNull(next.packageName)
            if (intent == null) {
                uninstallQueue = emptyListDirect()
            } else {
                try {
                    uninstallLauncher?.launch(intent)
                } catch (_: Exception) {
                    uninstallQueue = emptyListDirect()
                }
            }
        }
    }
    // Slim (v5.1.0): filter/sort/total/update-count used
    // to re-query every app's install info several times
    // per recomposition; compute once and cache on the
    // catalog, installed tick and ignored set. The list
    // itself stays full (batch uninstall needs it).
    val (installed, total, updateCount) = remember(
        state.apps, state.installedTick, state.ignoredUpdates,
    ) {
        // Perf (v10.25.0): re-entry cache keyed by
        // the central installed-pairs identity plus
        // the ignored set; install/uninstall swaps
        // the pairs and it rebuilds once. Same
        // list, total and update count.
        installedTripleCached(state) ?: run {
        // Perf (v6.52.0): mapNotNull + sorted copy,
        // then map + sumOf + count was five passes;
        // collect once, sort in place (stable), then
        // one pass for list, total and update count.
        // Same order and numbers.
        // Perf (v10.16.0): derive from the central
        // installed pairs instead of asking the system
        // about all ~3000 catalog apps on every page
        // entry. Size descending with catalog position
        // breaking ties reproduces the old stable sort
        // over catalog order exactly.
        val rows = ArrayList(state.installedPairs())
        val catalogIndex = state.appsIndex()
        rows.sortWithDirect(
            Comparator { a, b ->
                if (a.second.apkBytes != b.second.apkBytes) {
                    if (a.second.apkBytes >
                        b.second.apkBytes
                    ) {
                        -1
                    } else {
                        1
                    }
                } else {
                    (catalogIndex[a.first.id]
                        ?: Int.MAX_VALUE)
                        .compareTo(
                            catalogIndex[b.first.id]
                                ?: Int.MAX_VALUE,
                        )
                }
            },
        )
        val installedApps = ArrayList<CatalogApp>(rows.size)
        var totalBytes = 0L
        var updates = 0
        for ((app, info) in rows) {
            installedApps.add(app)
            totalBytes += info.apkBytes
            if (hasUpdate(app, info) &&
                app.id !in state.ignoredUpdates
            ) {
                updates++
            }
        }
        val builtTriple =
            Triple(installedApps, totalBytes, updates)
        installedTripleStore(state, builtTriple)
        builtTriple
        }
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("已装清单", onBack)
        if (installed.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.Apps,
                title = "还没装目录里的 App",
                subtitle = "装了之后会列在这里，更新页也会盯着新版。",
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding16,
                verticalArrangement = PageSpacedBy10,
            ) {
                item(key = "installed-summary") {
                    GroupCard {
                        Column(modifier = SharedPadding18) {
                            Text(
                                "共 ${installed.size} 个，安装包共占 " +
                                    com.tuxunopen.android.data
                                        .formatSize(total),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (updateCount > 0) {
                                        "其中 $updateCount 个有新版。"
                                    } else {
                                        "暂时都没有新版。"
                                    },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            Spacer(SharedHeight10)
                            FlowRow(
                                horizontalArrangement =
                                    SpacedBy8,
                                modifier = SharedFillMaxWidth,
                                verticalArrangement = SpacedBy8,
                            ) {
                                if (!selecting) {
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            selecting = true
                                            selectedIds = emptySetDirect()
                                            Haptics.tick()
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Icon(
                                            Icons.Filled.Delete,
                                            contentDescription = null,
                                        )
                                        Spacer(SharedWidth6)
                                        Text("批量卸载")
                                    }
                                } else {
                                    Button(
                                        colors = appButtonColors(),
                                        onClick = {
                                            if (selectedIds
                                                    .isNotEmptyDirect()
                                            ) {
                                                showBatchConfirm = true
                                            }
                                        },
                                        enabled =
                                            selectedIds.isNotEmptyDirect(),
                                        shapes = ButtonDefaults
                                            .shapes(), elevation = appButtonElevation(),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Text(
                                            "卸载所选（" +
                                                selectedIds.size + "）",
                                        )
                                    }
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            selectedIds =
                                                if (selectedIds.size ==
                                                    installed.size
                                                ) {
                                                    emptySetDirect()
                                                } else {
                                                    // Perf
                                                    // (v6.66.0):
                                                    // map + toSet
                                                    // copied twice;
                                                    // fill directly.
                                                    run {
                                                        val out =
                                                            LinkedHashSet<String>()
                                                        for (app in installed) {
                                                            out.add(
                                                                app.id,
                                                            )
                                                        }
                                                        out
                                                    }
                                                }
                                            Haptics.tick()
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Text(
                                            if (selectedIds.size ==
                                                installed.size
                                            ) {
                                                "取消全选"
                                            } else {
                                                "全选"
                                            },
                                        )
                                    }
                                    OutlinedButton(
                                        colors = appOutlinedButtonColors(),
                                        onClick = {
                                            selecting = false
                                            selectedIds = emptySetDirect()
                                            Haptics.tick()
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(), border = appOutlinedButtonBorder(true),
                                            contentPadding = SharedButtonContentPadding,
                                    ) { Text("退出多选") }
                                }
                            }
                            if (selecting) {
                                Spacer(SharedHeight6)
                                Text(
                                    "点卡片勾选要卸载的 App。" +
                                        "系统会逐个弹确认，" +
                                        "不是一次全删。",
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                val shownInstalled = if (showAllInstalled) {
                    installed
                } else {
                    installed.takeCachedDirect(15)
                }
                itemsIndexed(
                    shownInstalled,
                    key = { _, app -> app.listKey },
                    contentType = { _, _ -> "installed" },
                ) { index, app ->
                    val info = state.installed(app)
                    val bytes = info?.apkBytes ?: 0L
                    val share = if (total > 0) {
                        bytes.toFloat() / total
                    } else {
                        0f
                    }
                    val animatedShare by animateFloatAsState(
                        targetValue = share,
                        animationSpec = SharedFloatSpring,
                        label = remember(app.id) {
                            "installed-share-" + app.id
                        },
                    )
                    Card(
                        onClick = {
                            if (selecting) {
                                selectedIds =
                                    if (app.id in selectedIds) {
                                        selectedIds - app.id
                                    } else {
                                        selectedIds + app.id
                                    }
                                Haptics.tick()
                            } else {
                                onApp(app)
                            }
                        },
                        modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec).then(SharedFillMaxWidth),
                        shape = MaterialTheme.shapes.large,
                        colors = appCardColors(if (selecting &&
                                app.id in selectedIds
                            ) {
                                MaterialTheme.colorScheme
                                    .secondaryContainer
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainerLow
                            }), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding16) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                if (selecting) {
                                    Checkbox(
                                        colors = appCheckboxColors(),
                                        checked =
                                            app.id in selectedIds,
                                        onCheckedChange = { checked ->
                                            selectedIds = if (checked) {
                                                selectedIds + app.id
                                            } else {
                                                selectedIds - app.id
                                            }
                                            Haptics.tick()
                                        },
                                    )
                                }
                                Text(
                                    (index + 1).toString(),
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                    modifier = SharedWidth28,
                                )
                                AppIcon(app, size = 48)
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
                                            " · 目录 " + app.versionName,
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                                Column(
                                    horizontalAlignment =
                                        Alignment.End,
                                ) {
                                    Text(
                                        com.tuxunopen.android.data
                                            .formatSize(bytes),
                                        style = MaterialTheme.typography
                                            .titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        "占 " +
                                            (share * 100).toInt() + "%",
                                        style = MaterialTheme.typography
                                            .bodySmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(SharedHeight10)
                            LinearProgressIndicator(
                                progress = { animatedShare },
                                modifier = SharedFillMaxWidth
                                    .then(SharedHeight8)
                                    .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
                                    color = appLinearProgressColor(),
                                    trackColor = appLinearProgressTrackColor(),
                                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                                    gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
                            )
                            if (!selecting) {
                            Spacer(SharedHeight12)
                            Column(
                                verticalArrangement =
                                    SpacedBy8,
                            ) {
                                InstallButton(
                                    app = app,
                                    installed = info,
                                    download = state.downloads[app.id]
                                        ?: DownloadState.Idle,
                                    onDownload = { state.download(app) },
                                    onInstall = { state.install(app) },
                                    onOpen = { state.open(app) },
                                    onCancel = {
                                        state.cancelDownload(app)
                                    },
                                    modifier = SharedFillMaxWidth,
                                )
                                OutlinedButton(
                                    colors = appOutlinedButtonColors(),
                                    modifier = SharedFillMaxWidth,
                                    onClick = {
                                        uninstallTarget = app
                                        Haptics.tick()
                                    },
                                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = null,
                                    )
                                    Spacer(SharedWidth6)
                                    Text("卸载")
                                }
                            }
                            }
                        }
                    }
                }
                if (installed.size > 15) {
                    item(key = "installed-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllInstalled = !showAllInstalled
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllInstalled) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        installed.size + " 个"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    if (showBatchConfirm) {
        // Slim (v6.11.0): remembered on its real inputs.
        val targets = remember(installed, selectedIds) {
            // Perf (v10.33.0): dialog re-entry cache;
            // same targets, same order.
            batchTargetsCached(installed, selectedIds)
                ?: run {
            // Perf (v6.63.0): filter copied; collect direct.
            val out = ArrayList<CatalogApp>(selectedIds.size)
            for (app in installed) {
                if (app.id in selectedIds) out.add(app)
            }
            batchTargetsStore(installed, selectedIds, out)
            out
                }
        }
        AlertDialog(
            onDismissRequest = { showBatchConfirm = false },
            title = { Text("卸载所选 ${targets.size} 个？") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                                            // Perf (v6.66.0):
                                            // joinToString lambda
                                            // pass; build directly.
                                            buildStringDirect {
                                                var first = true
                                                for (app in targets) {
                                                    if (!first) {
                                                        append("、")
                                                    }
                                                    first = false
                                                    append(app.name)
                                                }
                                            } +
                        "。\n系统会逐个弹卸载确认，" +
                        "每个都要你点一次；中途取消某个，" +
                        "后面的还会继续问。数据会一起删掉，" +
                            "想装回来随时能在商店里重新下载。",
                    )
                }
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        showBatchConfirm = false
                        selecting = false
                        selectedIds = emptySetDirect()
                        uninstallQueue = targets
                        val first = targets.firstDirectOrNull()
                        if (first != null) {
                            val intent = uninstallIntentOrNull(
                                first.packageName,
                            )
                            if (intent == null) {
                                uninstallQueue = emptyListDirect()
                            } else {
                                try {
                                    uninstallLauncher?.launch(intent)
                                } catch (_: Exception) {
                                    uninstallQueue = emptyListDirect()
                                }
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
                    onClick = { showBatchConfirm = false },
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
    uninstallTarget?.letDirect { app ->
        AlertDialog(
            onDismissRequest = { uninstallTarget = null },
            title = { Text("卸载 " + app.name + "？") },
            text = {
                Text(
                    "会打开系统卸载界面，确认后这个 App " +
                        "和它的数据都会被删掉。" +
                        "想装回来随时能在商店里重新下载。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        uninstallTarget = null
                        val intent = uninstallIntentOrNull(
                            app.packageName,
                        )
                        if (intent == null) {
                            android.widget.Toast.makeText(
                                context,
                                "这个 App 记录的包名不对，" +
                                    "调不起卸载，可以去系统" +
                                    "设置里手动卸。",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            context.safeStartActivity(
                                intent,
                                "调不起系统卸载界面，" +
                                    "可以去系统设置里手动卸。",
                            )
                        }
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("去卸载") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { uninstallTarget = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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

@Composable
fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    // Whole row toggles (v1.8.0 audit): tapping the label used
    // to do nothing, only the switch itself worked.
    Row(
        modifier = SharedFillMaxWidth
            .toggleable(
                value = checked,
                role = Role.Switch,
            ) { onCheckedChange(it) }
            .then(SharedPaddingH18V12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = SharedSize44
                .then(sharedClipModifier(MaterialTheme.shapes.large))
                .then(sharedBackgroundModifier(
                    MaterialTheme.colorScheme.secondaryContainer)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme
                    .onSecondaryContainer,
            )
        }
        Spacer(SharedWidth16)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            colors = appSwitchColors(),
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.semantics {
                contentDescription = title
            },
        )
    }
}

@Composable
private fun SettingsScreen(
    state: StoreState,
    onBack: () -> Unit,
    onOpenStorage: () -> Unit = {},
    onOpenInbox: () -> Unit = {},
    onOpenUpdatePolicy: () -> Unit = {},
) {
    val s = state.settings
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("设置", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            SectionTitle("下载与目录")
            GroupCard {
                SwitchRow(
                    Icons.Filled.Refresh, "目录自动刷新",
                    "打开商店时自动拉最新目录",
                    s.autoRefresh,
                ) { state.updateSettings(s.copy(autoRefresh = it)) }
                CatalogSourceCard(state)
                SwitchRow(
                    Icons.Filled.Wifi, "仅 Wi-Fi 下载",
                    "没连 Wi-Fi 时不下载，省流量",
                    s.wifiOnly,
                ) { state.updateSettings(s.copy(wifiOnly = it)) }
                DownloadPlanCard(state)
                MenuRow(
                    Icons.Filled.SystemUpdate,
                    "更新策略",
                    com.tuxunopen.android.data.AutoUpdatePolicy.summary(state.settings),
                ) {
                    onOpenUpdatePolicy()
                }
                DownloadRetryCard(state)
                PreloadSettingsCard(state)
                SwitchRow(
                    Icons.Filled.SystemUpdate, "下载完成自动安装",
                    "下完校验通过就直接打开系统安装界面，不用再点待安装",
                    state.autoInstall,
                ) { state.updateAutoInstall(it) }
                Column(
                    modifier = SharedPaddingH18V10,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(SharedWidth16)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "同时下载几个",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                "一次最多同时下几个 App，其余排队。" +
                                    "网速慢或流量贵时选 1。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(SharedHeight8)
                    Row(horizontalArrangement = SpacedBy8) {
                        for (n in 1..3) {
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected = s.downloadConcurrency == n,
                                onClick = {
                                    state.updateSettings(
                                        s.copy(downloadConcurrency = n),
                                    )
                                },
                                label = { Text("$n 个") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, s.downloadConcurrency == n),
                                shapes = appFilterChipShapes(),
                            )
                        }
                    }
                }
                SwitchRow(
                    Icons.Filled.CloudOff, "离线模式",
                    "开着时目录不刷新、新下载会被拦下、" +
                        "没缓存的图标不拉；正在下的不会被掐断，" +
                        "已下载的安装包照样能装",
                    state.offlineMode,
                ) { state.updateOfflineMode(it) }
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
                                "下载限速",
                                style = MaterialTheme.typography
                                    .titleMedium,
                            )
                            Text(
                                "现在选的是「" +
                                    com.tuxunopen.android.data
                                        .formatSpeedLimit(
                                            state.speedLimitKbps,
                                        ) +
                                    "」。所有下载加起来不超过" +
                                    "这个速度，立即生效，" +
                                    "正在下的也会被压住。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(SharedHeight8)
                    FlowRow(
                        modifier = SharedFillMaxWidth,
                        horizontalArrangement =
                            SpacedBy8,
                        verticalArrangement = SpacedBy8,
                    ) {
                        for (kbps in com.tuxunopen.android.data
                            .downloadSpeedLimitPresetsKbps) {
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected =
                                    state.speedLimitKbps == kbps,
                                onClick = {
                                    state.updateSpeedLimitKbps(kbps)
                                },
                                label = {
                                    Text(
                                        com.tuxunopen.android.data
                                            .formatSpeedLimit(kbps),
                                    )
                                }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, state.speedLimitKbps == kbps),
                                shapes = appFilterChipShapes(),
                            )
                        }
                    }
                }
            }
            SectionTitle("通知")
            GroupCard {
                SwitchRow(
                    Icons.Filled.Notifications, "下载完成提醒",
                    "下完发一条通知，点它安装",
                    s.notifyDone,
                ) { state.updateSettings(s.copy(notifyDone = it)) }
                SwitchRow(
                    Icons.Filled.SystemUpdate, "更新提醒",
                    "目录刷新发现已装 App 有新版时发一条通知",
                    state.updateNotify,
                ) { state.updateUpdateNotify(it) }
                SwitchRow(
                    Icons.Filled.NewReleases, "目录变更提醒",
                    "目录新增、更新、下架 App 时记进通知中心",
                    s.notifyCatalogChanges,
                ) {
                    state.updateSettings(
                        s.copy(notifyCatalogChanges = it),
                    )
                }
                MenuRow(
                    Icons.Filled.Notifications,
                    "通知中心",
                    when {
                        state.inbox.isEmptyDirect() ->
                            "更新、下载、目录变更统一收件箱"
                        state.inboxUnread > 0 ->
                            "有 ${state.inboxUnread} 条未读"
                        else -> "共 ${state.inbox.size} 条"
                    },
                ) { onOpenInbox() }
                Row(
                    modifier = SharedFillMaxWidth
                        .then(SharedPaddingH18V12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(SharedWidth16)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "单应用更新订阅",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        // Slim (v6.11.0): filter+map reran on
                        // every recomposition; remembered on
                        // the catalog and subscriptions now.
                        // Perf (v6.63.0): filter+map built
                        // every name; only count + first 5
                        // show. Count and cap in one pass.
                        val subscribed = remember(
                            state.apps, state.subscriptions,
                        ) {
                            // Perf (v10.16.0): the
                            // subscribed ids resolve
                            // through the central id
                            // index, sorted back into
                            // catalog order; same
                            // count and first five.
                            val byId = state.appsById()
                            val index = state.appsIndex()
                            val hits =
                                ArrayList<CatalogApp>()
                            for (id in state.subscriptions) {
                                val app = byId[id]
                                if (app != null) {
                                    hits.add(app)
                                }
                            }
                            hits.sortWithDirect(
                                compareBy {
                                    index[it.id]
                                        ?: Int.MAX_VALUE
                                },
                            )
                            val names = ArrayList<String>()
                            for (app in hits) {
                                if (names.size >= 5) break
                                names.add(app.name)
                            }
                            hits.size to names
                        }
                        Text(
                            if (state.subscriptions.isEmptyDirect()) {
                                "还没订阅。在任意 App 详情页打开" +
                                    "「更新提醒订阅」，装着的它" +
                                    "有新版就发通知。"
                            } else {
                                "已订阅 ${state.subscriptions.size} 个" +
                                    if (subscribed.first > 0) {
                                        "：" + subscribed.second
                                            .joinDirect("、") +
                                            if (subscribed.first > 5) {
                                                "等"
                                            } else {
                                                ""
                                            }
                                    } else {
                                        ""
                                    } +
                                    "。装着的有新版就发通知，" +
                                    "上面的总开关关着也提醒；" +
                                    "忽略了更新的不提醒。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
                // System permission honesty: switches above do
                // nothing if Android notifications are off.
                val notifContext = LocalContext.current
                val notifGranted =
                    Build.VERSION.SDK_INT <
                        Build.VERSION_CODES.TIRAMISU ||
                        notifContext.checkSelfPermission(
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) == PackageManager.PERMISSION_GRANTED
                Row(
                    modifier = SharedFillMaxWidth
                        .then(SharedPaddingH18V12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(SharedWidth16)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "系统通知权限",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (notifGranted) {
                                "已开启，上面的提醒能发出来"
                            } else {
                                "没开启，提醒发不出来。" +
                                    "点右边去系统设置打开。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    if (!notifGranted) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                Haptics.tick()
                                try {
                                    notifContext.safeStartActivity(
                                        Intent(
                                            Settings
                                                .ACTION_APP_NOTIFICATION_SETTINGS,
                                        ).putExtra(
                                            Settings.EXTRA_APP_PACKAGE,
                                            notifContext.packageName,
                                        ),
                                    )
                                } catch (_: Exception) {
                                    // Never silent (v3.0.0
                                    // external-jump audit).
                                    try {
                                        android.widget.Toast
                                            .makeText(
                                                notifContext,
                                                "没打开通知设置，" +
                                                    "请到系统设置里" +
                                                    "给 TuxunOpen " +
                                                    "开通知",
                                                android.widget.Toast
                                                    .LENGTH_SHORT,
                                            ).show()
                                    } catch (_: Exception) {
                                    }
                                }
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) { Text("去开启") }
                    }
                }
            }
            SectionTitle("外观与反馈")
            GroupCard {
                SwitchRow(
                    Icons.Filled.Palette, "动态颜色",
                    "跟着壁纸变色（Android 12 以上）",
                    s.dynamicColor,
                ) { state.updateSettings(s.copy(dynamicColor = it)) }
                SwitchRow(
                    Icons.Filled.DarkMode, "AMOLED 纯黑深色",
                    "深色模式下背景变纯黑，OLED 屏更省电；浅色时不生效",
                    state.amoledDark,
                ) { state.updateAmoledDark(it) }
                SwitchRow(
                    Icons.Filled.Vibration, "震动反馈",
                    "点按和切换时轻轻震一下",
                    s.haptics,
                ) { state.updateSettings(s.copy(haptics = it)) }
                AccessibilityFontCard(state)
                Column(modifier = SharedPaddingH18V10) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null)
                        Spacer(SharedWidth12)
                        Column {
                            Text("深色模式", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "跟随系统、一直浅色或一直深色",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(SharedHeight8)
                    Row(horizontalArrangement = SpacedBy8) {
                        for ((mode, label) in THEME_MODES) {
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected = state.settings.themeMode == mode,
                                onClick = {
                                    state.updateSettings(
                                        state.settings.copy(themeMode = mode),
                                    )
                                },
                                label = { Text(label) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, state.settings.themeMode == mode),
                                shapes = appFilterChipShapes(),
                            )
                        }
                    }
                }
            }
            var moreSettings by rememberSaveable {
                mutableStateOf(false)
            }
            GroupCard {
                MenuRow(
                    if (moreSettings) Icons.Filled.ExpandLess
                    else Icons.Filled.ExpandMore,
                    "更多设置",
                    if (moreSettings) "收起存储与数据管理"
                    else "存储、清理缓存、备份与恢复默认都在这里",
                ) {
                    moreSettings = !moreSettings
                    Haptics.tick()
                }
            }
            AnimatedVisibility(
                visible = moreSettings,
                enter = SharedFadeEnter,
                exit = SharedFadeExit,
            ) {
                Column(
                    verticalArrangement = PageSpacedBy10,
                ) {
                    SectionTitle("存储")
                    GroupCard {
                        StoragePolicyRows(state)
                        MenuRow(
                            Icons.Filled.Storage,
                            "存储占用管理",
                            "缓存、离线包、记录各占多少，分项清理",
                        ) { onOpenStorage() }
                    }
                    SectionTitle("数据管理")
                    DataManagementCard(state)
                    SettingsBackupCard(state)
                }
            }
            Spacer(SharedHeight24)
        }
    }
}

/**
 * Settings data-management group (v0.9.0): cache, records,
 * history, ignored updates, favorites and reset in one place.
 * Destructive clears ask first; every row acts on real stores.
 */
@Composable
private fun DataManagementCard(state: StoreState) {
    val context = LocalContext.current
    var tick by rememberZeroIntState()
    var feedback by rememberEmptyStringState()
    var confirm by rememberNullState<String>()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val cacheBytes = remember(tick) {
        com.tuxunopen.android.data.StorageCleaner.cacheBytes(context)
    }
    val recordCount = remember(tick) {
        // Perf (v10.10.0): count() answers without
        // building every record; same number.
        DownloadRecords.count(context)
    }
    val searchCount = remember(tick) {
        com.tuxunopen.android.data.SearchHistoryStore.load(context).size
    }
    GroupCard {
        MenuRow(
            Icons.Filled.CleaningServices,
            "清理下载缓存",
            "已下载安装包和图标缓存共 " +
                com.tuxunopen.android.data.formatSize(cacheBytes) +
                "，点一下清掉",
        ) {
            val freed = com.tuxunopen.android.data.StorageCleaner
                .clean(context)
            feedback = "已清理 " +
                com.tuxunopen.android.data.formatSize(freed) +
                "。下好的安装包也删了，需要时重新下载。"
            tick++
            Haptics.tick()
        }
        MenuRow(
            Icons.Filled.Refresh,
            "清理图标缓存",
            "只删缓存的 App 图标和截图，下次打开重新加载",
        ) {
            val freed = com.tuxunopen.android.data.StorageCleaner
                .cleanIcons(context)
            feedback = "图标缓存已清理 " +
                com.tuxunopen.android.data.formatSize(freed) + "。"
            tick++
            Haptics.tick()
        }
        MenuRow(
            Icons.Filled.History,
            "清空下载记录",
            if (recordCount == 0) {
                "现在没有下载记录"
            } else {
                "删掉 $recordCount 条下载记录，不影响已装的 App"
            },
        ) {
            if (recordCount > 0) confirm = "records"
        }
        MenuRow(
            Icons.Filled.SearchOff,
            "清空搜索与浏览记录",
            "搜索记录 $searchCount 条、最近看过 " +
                "${state.recentlyViewed.size} 个，一起删掉",
        ) {
            if (searchCount > 0 || state.recentlyViewed.isNotEmptyDirect()) {
                confirm = "history"
            }
        }
        MenuRow(
            Icons.Filled.SystemUpdate,
            "恢复忽略的更新",
            if (state.ignoredUpdates.isEmptyDirect()) {
                "没有被忽略的更新"
            } else {
                "让 ${state.ignoredUpdates.size} 个被忽略的更新" +
                    "重新出现在更新页"
            },
        ) {
            if (state.ignoredUpdates.isNotEmptyDirect()) {
                state.setIgnored(emptySetDirect())
                feedback = "被忽略的更新已恢复，去更新页看看。"
                tick++
                Haptics.tick()
            }
        }
        MenuRow(
            Icons.Filled.Favorite,
            "清空收藏、标签与分组",
            if (state.favorites.isEmptyDirect()) {
                "现在没有收藏"
            } else {
                "删掉 ${state.favorites.size} 个收藏、标签和分组"
            },
        ) {
            if (state.favorites.isNotEmptyDirect()) confirm = "favorites"
        }
        MenuRow(
            Icons.Filled.Info,
            "目录信息",
            "共 ${state.apps.size} 个 App，目录生成于 " +
                com.tuxunopen.android.data.formatDate(
                    state.catalogState?.catalog?.generatedAt,
                ) + "，点一下刷新",
        ) { state.refresh() }
        MenuRow(
            Icons.Filled.Refresh,
            "恢复默认设置",
            "所有开关回到出厂样子，收藏和记录不动",
        ) { confirm = "reset" }
        AnimatedVisibility(
visible = feedback.isNotEmptyDirect(),
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
            Text(
                feedback,
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.then(SharedPaddingH18V10),
            )
        }
    }
    val confirmKind = confirm
    if (confirmKind != null) {
        val (title, body, actionLabel) = when (confirmKind) {
            "records" -> Triple(
                "清空下载记录？",
                "记录删掉就找不回来了，已装的 App 不受影响。",
                "清空",
            )
            "history" -> Triple(
                "清空搜索与浏览记录？",
                "搜索记录和最近看过都会删掉。",
                "清空",
            )
            "favorites" -> Triple(
                "清空收藏、标签与分组？",
                "收藏、标签和分组都会删掉，删之前可以先在" +
                    "「我的收藏」里导出备份。",
                "清空",
            )
            else -> Triple(
                "恢复默认设置？",
                "所有开关回到出厂样子。收藏、记录和" +
                    "已装的 App 都不动。",
                "恢复默认",
            )
        }
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        when (confirmKind) {
                            "records" -> {
                                DownloadRecords.clear(context)
                                feedback = "下载记录已清空。"
                            }
                            "history" -> {
                                com.tuxunopen.android.data
                                    .SearchHistoryStore.clear(context)
                                state.clearRecentlyViewed()
                                feedback = "搜索与浏览记录已清空。"
                            }
                            "favorites" -> {
                                state.clearFavorites()
                                feedback = "收藏、标签与分组已清空。"
                            }
                            else -> {
                                state.updateSettings(
                                    com.tuxunopen.android.data
                                        .StoreSettings(),
                                )
                                state.updateFontScaleLevel(0)
                                state.updateAutoInstall(false)
                                state.updateAmoledDark(false)
                                state.updateUpdateNotify(true)
                                feedback = "设置已恢复默认。"
                            }
                        }
                        confirm = null
                        tick++
                        Haptics.doubleClick()
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text(actionLabel) }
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

@Composable
private fun AboutScreen(
    state: StoreState,
    onPage: (MyPage) -> Unit = {},
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val s = state.settings
    var showCrash by rememberFalseState()
    var crashTick by rememberZeroIntState()
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("关于", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            // Clean tonal surface (v3.4.0): no purple
            // gradient, normal text colors.
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = // Wave5 (v6.95.0): same primaryContainer // hero family as home/my pages.
appCardColors(MaterialTheme.colorScheme
                        .primaryContainer), elevation = appCardElevation(),
            ) {
              Box(
                modifier = SharedFillMaxWidth
                    .then(sharedClipModifier(MaterialTheme.shapes.extraLarge)),
              ) {
                Row(
                    modifier = SharedPadding20,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.app_icon),
                        contentDescription = "TuxunOpen 图标",
                        modifier = SharedSize80
                            .then(sharedClipModifier(MaterialTheme.shapes.extraLarge)),
                    )
                    Spacer(SharedWidth16)
                    Column {
                        Text(
                            "TuxunOpen",
                            style = sharedTextStyle(3, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onSurface,
                        )
                        Text(
                            "图寻开源商店 · 版本 ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Text(
                            "GitHub 与 F-Droid 开源 App 精选。本店不托管安装包，" +
                                "全部直接从作者官方渠道下载。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
              }
            }
            Text(
                "关于",
                style = sharedTextStyle(0, FontWeight.SemiBold),
                modifier = SharedPaddingStart4Top8,
            )
            GroupCard {
                MenuRow(Icons.Filled.Code, "查看原始码", "商店和爬虫的全部源码") {
                    openUrl(context, "https://github.com/liyuzhou79-star/TuxunOpen")
                }
                MenuRow(Icons.Filled.Description, "开源许可证", "GPL-3.0") {
                    openUrl(
                        context,
                        "https://github.com/liyuzhou79-star/TuxunOpen/blob/main/LICENSE",
                    )
                }
                var updateText by remember {
                    mutableStateOf("看商店自己的新版")
                }
                val scope = androidx.compose.runtime.rememberCoroutineScope()
                MenuRow(Icons.Filled.SystemUpdate, "取得更新", updateText) {
                    updateText = "正在检查…"
                    scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                        val result = try {
                            val conn = (java.net.URL(
                                "https://api.github.com/repos/" +
                                    "liyuzhou79-star/TuxunOpen/releases/latest",
                            ).openConnection()
                                as java.net.HttpURLConnection).applyDirect {
                                connectTimeout = 10_000
                                readTimeout = 15_000
                                // Hardening (v10.9.0): this
                                // request carries the GitHub
                                // sign-in token; never let a
                                // 302 carry it to another
                                // host. Same rule the login
                                // requests already had.
                                instanceFollowRedirects = false
                                setRequestProperty(
                                    "User-Agent", USER_AGENT,
                                )
                                // v6.85.0: signed-in requests
                                // carry the token (api.github.com
                                // only) for a higher rate limit.
                                GitHubAuth.applyAuthHeader(
                                    context, this,
                                )
                            }
                            // Hardening (v6.82.0): bounded read
                            // (a hostile/huge response must not
                            // OOM the about page) and disconnect
                            // even when the read throws. The
                            // release JSON is a few KB; 512KB
                            // is generous headroom.
                            val httpCode = conn.responseCode
                            val body = try {
                                conn.inputStream.use { input ->
                                    val out =
                                        java.io.ByteArrayOutputStream(
                                            32 * 1024,
                                        )
                                    val buf =
                                        com.tuxunopen.android
                                            .data.ioBuffer()
                                    while (true) {
                                        val n = input.read(
                                            buf, 0, 16 * 1024,
                                        )
                                        if (n < 0) break
                                        // Early stop
                                        // (v10.38.0): same
                                        // cap, judged
                                        // before the write.
                                        if (out.size() + n >
                                            512 * 1024
                                        ) {
                                            throw java.io.IOException(
                                                "response too large",
                                            )
                                        }
                                        out.write(buf, 0, n)
                                    }
                                    out.toString(
                                        Charsets.UTF_8.name(),
                                    )
                                }
                            } finally {
                                conn.disconnect()
                            }
                            // Honesty (v10.4.0): a 404 or
                            // rate-limit body has no tag
                            // and used to read as already
                            // latest; a newer-than-store
                            // test build read as an
                            // update. Check the HTTP code
                            // and compare versions with
                            // the updates page's own
                            // comparator; tag is capped.
                            if (httpCode !in 200..299) {
                                throw java.io.IOException(
                                    "http " + httpCode,
                                )
                            }
                            val tag = org.json.JSONObject(body)
                                .optString("tag_name")
                                .removePrefixDirect("v")
                                .trimDirect().takeDirect(32)
                            if (tag.isNotBlankDirect() &&
                                compareVersions(
                                    tag,
                                    BuildConfig.VERSION_NAME,
                                ) > 0
                            ) {
                                "有新版 v$tag，点开去下载"
                            } else if (
                                tag.isNotBlankDirect()
                            ) {
                                "已经是最新版 v${BuildConfig.VERSION_NAME}"
                            } else {
                                "检查失败，点开手动看"
                            }
                        } catch (e: Exception) {
                            "检查失败，点开手动看"
                        }
                        kotlinx.coroutines.withContext(
                            kotlinx.coroutines.Dispatchers.Main,
                        ) { updateText = result }
                    }
                    openUrl(
                        context,
                        "https://github.com/liyuzhou79-star/TuxunOpen/releases",
                    )
                }
            }
            Text(
                "版本历程",
                style = sharedTextStyle(0, FontWeight.SemiBold),
                modifier = SharedPaddingStart4Top8,
            )
            GroupCard {
                Column(modifier = SharedPadding18) {
                    val history = listOfDirect(
                        "v10.62.0 · 3130" to "最后一批写死尺寸改共享，列表卡片不再现建。",
                        "v10.61.0 · 3130" to "弹窗、进度条、顶栏与底栏默认参数只建一份共享。",
                        "v10.60.0 · 3130" to "芯片与图标按钮补上官方形状变形，漏网默认颜色与形状补齐。",
                        "v10.59.0 · 3130" to "按钮内边距只建一份共享，底栏颜色按主题缓存。",
                        "v10.58.0 · 3121" to "卡片、按钮、芯片的默认阴影高度与边框只建一份共享。",
                        "v10.57.0 · 3121" to "按钮芯片开关等组件默认颜色按主题缓存，数百处不再现建。",
                        "v10.56.0 · 3121" to "链式重复尺寸边距改接共享值，剩余卡片颜色按主题缓存。",
                        "v10.55.0 · 3121" to "文字样式与粗细预先合并只建一份，裁剪与背景修饰按主题缓存。",
                        "v10.54.0 · 3096" to "列表项动画弹簧规格只建一份，剩余尺寸链共享，状态工厂补齐。",
                        "v10.53.0 · 3077" to "常用记住状态改共用工厂，剩余重复尺寸边距 Modifier 只建一份共享。",
                        "v10.52.0 · 3077" to "常用尺寸与边距 Modifier 只建一份共享，九百余处调用点复用。",
                        "v10.51.0 · 3054" to "按钮形状与卡片颜色按主题记一份，间距排布全共享。",
                        "v10.50.0 · 3054" to "淡入淡出与展开收起过渡只建一份，进度弹簧与骨架脉冲规格复用，滚动条尺寸按密度记一份。",
                        "v10.49.0 · 3054" to "页面内边距与十距纵排只建一份，滚动条动画规格复用。",
                        "v10.48.0 · 3054" to "版本解析与日期标签去装箱、世纪年日期标签修复、图片解码复用选项、图标修饰链记住。",
                        "v10.47.0 · 3054" to "三十三个带名单字段的数据类标不可变，整行重组能跳过。",
                        "v10.46.0 · 3001" to "十九处排序比较器只建一份，名单顺序逐条不变。",
                        "v10.45.0 · 3001" to "下载进度源头合并推送、进度键去字符串、搜索建议距离与体积中位数去装箱。",
                        "v10.44.0 · 3001" to "读写缓冲每线程复用一份、目录 gzip 换大缓冲、崩溃记录只量一次大小。",
                        "v10.43.0 · 3001" to "本地名单与备份解析扫描封顶，坏条目不再扫完整段。",
                        "v10.42.0 · 3001" to "目录解析共享版本字符串与空串、每 App 四张小表压紧、名单还回预留空位。",
                        "v10.41.0 · 3001" to "网络重定向地址只解析一次、目录抓取重复判断提前算、冗余小写拷贝去掉。",
                        "v10.40.0 · 3001" to "备份/收藏导入与目录变动解析上限对齐、拆分早停、报错回显封顶。",
                        "v10.39.0 · 3001" to "小域标签静态表：补零/年龄/星级/限速/保留/时段/百分比/重试说明不再现拼。",
                        "v10.38.0 · 3001" to "版本解析记一份、有界读取早停、下载超限写前拦、图片解码与临时文件设防。",
                        "v10.37.0 · 3001" to "引导页静态表只建一次，三十余处集合按来源/上限预设容量。",
                        "v10.36.0 · 3001" to "星标/日期/许可证/月份/耗时标签记一份，本地午夜与日月标签算术直出。",
                        "v10.35.0 · 3001" to "三十多处前几条名单再进页缓存，问答筛选与覆盖缺口记一份。",
                        "v10.34.0 · 3001" to "目录分布/收藏分享/订阅作者/推荐/月报再进页缓存，集合预设容量。",
                        "v10.33.0 · 3001" to "收藏标签/分组、下载记录分析、更新分区、搜索前三十、全功能清单再进页缓存。",
                        "v10.32.0 · 3001" to "对比/存储/详情/批量确认/GitHub星标/小组件再进页缓存。",
                        "v10.31.0 · 3001" to "单调时钟全套、未来时间钳制、坏图不毒化缓存、元数据原子写、日志读锁、小部件串行。",
                        "v10.30.0 · 3001" to "分享主题封顶、崩溃记录复制设防、通知正文早停、星标分页与导出文件名封顶。",
                        "v10.29.0 · 3001" to "更新计数/名单只查版本、图片缓存名记满目录、搜索预备按名单、大小标签记一份。",
                        "v10.28.0 · 3001" to "首页/分类/订阅/收藏导入/分类深度/覆盖报告/目录趋势再进页缓存。",
                        "v10.27.0 · 3001" to "外链私有地址守卫修好、图片同图合并竞态、截断不切坏表情、日志并发加锁。",
                        "v10.26.0 · 3001" to "界面开关/字号/下载计划记一份、存储统计一趟走完、系统服务对象复用。",
                        "v10.25.0 · 3001" to "详情权限/说明/历史、已装清单、下载队列、批量管理、体检、月报、对比表再进页缓存。",
                        "v10.24.0 · 3001" to "主题方案记一份、快捷方式免重装、小部件后台刷新、图片临时文件防竞态、剪贴板上限明说。",
                        "v10.23.0 · 3001" to "设置整份记一份（限速/离线/日志等单字段读缓存）、派生选项存值、目录源/预加载策略 id 快路径。",
                        "v10.22.0 · 3001" to "GitHub 密钥/账号缓存、功能清单搜索与导出缓存、评分/收件箱/更新日志缓存。",
                        "v10.21.0 · 3001" to "只查用得上的 id（推荐/订阅提醒/收藏分享导入/分组/下载队列/收藏导出免建整目录表）、预加载排序记一份、下载记录计数读缓存。",
                        "v10.20.0 · 3001" to "目录快照/搜索历史/最近看过/忽略与订阅/批量选择与操作/小部件快照/已提醒名单解析缓存。",
                        "v10.19.0 · 3001" to "收藏导入查中央包名表、分组/保存搜索/笔记/收件箱/订阅/月报快照/性能样本/标签/首页区块解析缓存。",
                        "v10.18.0 · 3001" to "离线包/图标计数/GitHub星标查缓存表、目录快照一遍扫完、月报免重复量存储、下载记录解析缓存。",
                        "v10.17.0 · 3001" to "搜索结果/推荐/覆盖统计切页不重算、分类切片中央缓存、对比选人记一份、备份导入免建 id 集。",
                        "v10.16.0 · 3001" to "已装清单/分享清单/订阅名单查中央索引、首页健康精选与月报明细/分布展开切页不重算。",
                        "v10.15.0 · 3001" to "统计/健康页切页不重算、待更新名单缓存、下载队列查索引、离线包只数总数。",
                        "v10.14.0 · 3001" to "更新四名单中央缓存、体检/推荐复用已装名单、分类深度/订阅/收藏切页不重算。",
                        "v10.13.0 · 3001" to "对比查中央索引、分布/覆盖/收藏名单切页不重算、流量记录解析缓存。",
                        "v10.12.0 · 3001" to "首页货架/分类名单/详情推荐/已装与更新名单中央缓存，切页回来不重算。",
                        "v10.11.0 · 3001" to "更新数与分类计数中央缓存、订阅命中索引只建一次、星标匹配挪后台。",
                        "v10.10.0 · 3001" to "目录索引中央缓存、离线包与图标计数直读、网络状态一趟快照。",
                        "v10.9.0 · 2927" to "令牌不跟重定向、下载通知不串号、文件分享收窄、备份排除登录态、超长分享说人话。",
                        "v10.8.0 · 2927" to "帮助搜索预计算、功能清单查询只备一次、对比候选封顶收集、顶栏滚动免装箱。",
                        "v10.7.0 · 2927" to "图片失败负缓存、同图并发合并、图标计数一趟列目录、分享卡并行加载。",
                        "v10.6.0 · 2927" to "复制防崩、输入封顶、收藏/通知/小组件/分享卡封顶。",
                        "v10.5.0 · 2927" to "未装状态负缓存、久未更新徽标免重算、搜索命中免装箱、覆盖报告一趟扫完。",
                        "v10.4.0 · 2927" to "重定向逐跳守卫、自更新判定修正、登录轮询封顶。",
                        "v10.3.0 · 2927" to "id 名单与目录快照分段扫描封顶、最近浏览去重限量、冷启动入口白名单。",
                        "v10.2.0 · 2927" to "下载进度推状态节流、限速读缓存、常数名单提顶层、徽标滚动条免分配。",
                        "v10.1.0 · 2927" to "未来时间防毒、已装清单导入封顶去重、GitHub 登录回包封顶。",
                        "v10.0.0 · 2927" to "本地小记录解析封顶补齐、小组件快照钳制、下载计划口径一致。",
                        "v9.9.0 · 2919" to "列表行类型补齐复用、删未用引用、已装状态只查一次。",
                        "v9.8.0 · 2919" to "下载/图片主机守卫补绕过口、目录生成时间防毒、粘贴导入封顶。",
                        "v9.6.0 · 2919" to "目录剩余字段封顶、数字钳制、下载 8GB 绝对上限、内网主机拦截。",
                        "v9.5.0 · 2919" to "精简性能：分类计数不再随顶栏重算、批量卡不建全目录映射、更新尾巴缓存、删死函数",
                        "v9.4.0 · 2919" to "设置类型损坏不崩、登录坏数据拦截、日志崩溃封顶、设置极端值钳制。",
                        "v9.3.0 · 2919" to "下载多发早停、续传校验、目录字段上限、图片只走 https、降级包提前拦。",
                        "v9.2.0 · 2919" to "首页计数并入分桶，隐藏区块不占地方。",
                        "v9.1.0 · 2919" to "星标路径严格检查，令牌只走 https，本地记录有上限。",
                        "v9.0.0 · 2919" to "刷新失败能重试，下载只认 https，长文有上限。",
                        "v8.9.0 · 2919" to "搜索判定存好复用，分桶预先开好。",
                        "v8.8.0 · 2919" to "旧目录、残缺目录不再覆盖本地，校验值必查。",
                        "v8.7.0 · 2919" to "分类与下载方式认错时往安全侧归。",
                        "v8.6.0 · 2919" to "列表钥匙只算一次，查表预先开好。",
                        "v8.5.0 · 2919" to "版本比较认测试后缀，不再误报更新。",
                        "v8.4.0 · 2919" to "解析空格清理+外链空主机拦截+状态恢复。",
                        "v8.3.0 · 2919" to "界面数字排序不装箱+预分配。",
                        "v8.2.0 · 2829" to "截图画廊双指/双击放大+拖动。",
                        "v8.1.0 · 2829" to "重复 id 不闪退+状态保留打包。",
                        "v8.0.0 · 2829" to "数字排序不装箱+预分配。",
                        "v7.9.0 · 2829" to "搜索状态保留、分类计数、图标不裁切、外链更严。",
                        "v7.8.0 · 2829" to "我的页更简去重复。",
                        "v7.7.0 · 2690" to "详情展开状态保留。",
                        "v7.6.0 · 2690" to "分类头卡去重复数。",
                        "v7.5.0 · 2690" to "首页更简去重复。",
                        "v7.4.0 · 2690" to "排序不装箱提速。",
                        "v7.3.0 · 2690" to "随机不重复+分类随机。",
                        "v7.2.0 · 2690" to "滚动全保留+记录计数。",
                        "v7.1.0 · 2690" to "更新/" +
                            "队列大换新，状态恢复。",
                        "v7.0.0 · 2690" to "爬虫" +
                            "15分钟一轮。",
                        "v6.99.0" to "目录：" +
                            "离线 2690，" +
                            "启动预分配提速。",
                        "v6.98.0 · 2690" to "详情页" +
                            "大换新。",
                        "v6.97.0 · 2690" to "首页/分类" +
                            "大换新。",
                        "v6.96.0 · 2290" to "目录：" +
                            "离线 2290，" +
                            "搜索缓存防清仓。",
                        "v6.95.0 · 2290" to "搜索/关于：" +
                            "大换新第五波、" +
                            "超长词防卡。",
                        "v6.94.0 · 2290" to "滚动恢复+" +
                            "随机App+全部时间序。",
                        "v6.93.0 · 2168" to "目录：" +
                            "离线 2168，" +
                            "搜索推荐有界选取。",
                        "v6.92.0 · 2168" to "目录：离线 2168，" +
                            "并发刷新急修+详情换新。",
                        "v6.91.0 · 2168" to "首页：" +
                            "大卡真数字、" +
                            "图标换新。",
                        "v6.90.0 · 2168" to "目录：离线 2168，" +
                            "列表卡大换新第二波。",
                        "v6.89.0 · 1760" to "目录：" +
                            "离线 1760，" +
                            "推荐有界选取。",
                        "v6.88.0 · 1760" to "目录：离线 1760，" +
                            "刷新急修+我的页大换新。",
                        "v6.87.0 · 1760" to "目录：" +
                            "离线 1760，" +
                            "缓存预分配。",
                        "v6.86.0 · 1760" to "目录：" +
                            "离线 1760，" +
                            "索引预分配。",
                        "v6.85.0 · 1760" to "GitHub：" +
                            "登录点星标、" +
                            "我星标的。",
                        "v6.84.0 · 1760" to "目录：" +
                            "离线 1760，" +
                            "切换不拉伸。",
                        "v6.83.0 · 1360" to "目录：" +
                            "离线 1360，" +
                            "统计提速。",
                        "v6.82.0 · 1360" to "目录：" +
                            "离线 1360，" +
                            "更新加固。",
                        "v6.81.0" to "目录：" +
                            "离线 1360，" +
                            "索引直查。",
                        "v6.80.0" to "目录：" +
                            "离线 960，" +
                            "本地读缓存。",
                        "v6.79.0" to "目录：" +
                            "离线 960，" +
                            "查盘一查。",
                        "v6.78.0" to "目录" +
                            "545个，更" +
                            "顺。",
                        "v6.77.0" to "目录" +
                            "425个，读写" +
                            "更顺。",
                        "v6.76.0" to "更顺：" +
                            "日志尾读缓" +
                            "存直走。",
                        "v6.75.0" to "修复：" +
                            "目录读不" +
                            "出已修。",
                        "v6.74.0" to "更顺：" +
                            "建单排序直" +
                            "走。",
                        "v6.73.0" to "更顺：" +
                            "遍历取位一" +
                            "趟。",
                        "v6.72.0" to "更顺：" +
                            "兜底钳制一" +
                            "趟。",
                        "v6.71.0" to "更顺：" +
                            "空白前后" +
                            "缀直扫。",
                        "v6.70.0" to "更顺：" +
                            "正则复制一" +
                            "趟。",
                        "v6.69.0" to "更顺：" +
                            "排序校验一" +
                            "趟。",
                        "v6.68.0" to "更顺：" +
                            "上限名单一" +
                            "趟。",
                        "v6.67.0" to "更顺：" +
                            "剩余查找一" +
                            "趟。",
                        "v6.66.0" to "更顺：" +
                            "查找批量一" +
                            "趟。",
                        "v6.65.0" to "更顺：" +
                            "搜索月报一" +
                            "趟。",
                        "v6.64.0" to "更顺：" +
                            "导入提醒一" +
                            "趟。",
                        "v6.63.0" to "更顺：" +
                            "订阅搜索一" +
                            "趟，目录 385。",
                        "v6.62.0" to "更顺：" +
                            "对比收藏一" +
                            "趟。",
                        "v6.61.0" to "更顺：" +
                            "排行记录一" +
                            "趟。",
                        "v6.60.0" to "更顺：" +
                            "统计导入一" +
                            "趟。",
                        "v6.59.0" to "更顺：" +
                            "订阅帮助一" +
                            "趟。",
                        "v6.58.0" to "更顺：" +
                            "导入对比一" +
                            "趟。",
                        "v6.57.0" to "更顺：" +
                            "说明通知一" +
                            "趟。",
                        "v6.56.0" to "更顺：" +
                            "筛选分组一" +
                            "趟。",
                        "v6.55.0" to "更顺：" +
                            "本地名单直" +
                            "建。",
                        "v6.54.0" to "更顺：" +
                            "标签导入一" +
                            "趟。",
                        "v6.53.0" to "更顺：" +
                            "搜索词预" +
                            "备一次。",
                        "v6.52.0" to "更顺：" +
                            "队列原地" +
                            "排，已装" +
                            "一趟算。",
                        "v6.51.0" to "更顺：" +
                            "历史一趟" +
                            "截，尾数" +
                            "免复制。",
                        "v6.50.0" to "更顺：" +
                            "首页分类" +
                            "一趟拼，覆" +
                            "盖一趟算。",
                        "v6.49.0" to "更顺：" +
                            "分类计数" +
                            "收口，暂" +
                            "停只看表。",
                        "v6.48.0" to "更顺：" +
                            "历史共用" +
                            "长文，清" +
                            "理报实数。",
                        "v6.47.0" to "更顺：" +
                            "清理共用" +
                            "名单，恢" +
                            "复一趟好。",
                        "v6.46.0" to "更顺：" +
                            "图标键记" +
                            "住，清理" +
                            "共用名单。",
                        "v6.45.0" to "更顺：" +
                            "重复文字" +
                            "共用，搜" +
                            "索不重查。",
                        "v6.44.0" to "更顺：" +
                            "离线包名" +
                            "单只整理" +
                            "一次。",
                        "v6.43.0" to "更顺：" +
                            "存储占用" +
                            "一趟扫，" +
                            "查表只规" +
                            "范一次。",
                        "v6.42.0" to "更顺：" +
                            "月报流量" +
                            "一趟扫，" +
                            "词表只建" +
                            "一次。",
                        "v6.41.0" to "更稳：" +
                            "批量页防" +
                            "闪退、统" +
                            "计一趟扫。",
                        "v6.40.0" to "更顺：" +
                            "筛选条件" +
                            "只算一次，" +
                            "扫目录不" +
                            "重算。",
                        "v6.39.0" to "更顺：" +
                            "截图与分" +
                            "类统计一" +
                            "趟扫完。",
                        "v6.38.0" to "更顺：" +
                            "搜索长文" +
                            "免复制，标" +
                            "签手动拼" +
                            "小数。",
                        "v6.37.0" to "更顺：" +
                            "目录三百" +
                            "四十二，截" +
                            "断名单缓" +
                            "存不复制。",
                        "v6.36.0" to "更顺：" +
                            "首页分拣" +
                            "去重复，目" +
                            "录二百二" +
                            "不卡。",
                        "v6.35.0" to "更顺：" +
                            "日期格式" +
                            "化器复用，" +
                            "月报统计" +
                            "刷得更快。",
                        "v6.34.0" to "更顺：" +
                            "更新说明" +
                            "只洗前六" +
                            "十行，正" +
                            "则只编一" +
                            "次。",
                        "v6.33.0" to "更顺：" +
                            "搜索切词" +
                            "只切一次，" +
                            "文本快路" +
                            "径免复制。",
                        "v6.32.0" to "更顺：" +
                            "分类榜单" +
                            "只挑前几" +
                            "名，详情" +
                            "文本只算" +
                            "一次。",
                        "v6.31.0" to "更顺：" +
                            "搜索去重复" +
                            "计算，打字" +
                            "更跟手。",
                        "v6.30.0" to "更顺：" +
                            "图标缓存" +
                            "直出不闪" +
                            "占位，行" +
                            "信息只算" +
                            "一次。",
                        "v6.29.0" to "更全：" +
                            "新分类自动" +
                            "出按钮，搜" +
                            "索只算一遍。",
                        "v6.28.0" to "更稳：" +
                            "作者/变更/" +
                            "分布编号防" +
                            "撞，订阅勾" +
                            "选查表。",
                        "v6.27.0" to "更稳：" +
                            "列表编号防" +
                            "撞号，旧函" +
                            "数清掉。",
                        "v6.26.0" to "更小：" +
                            "数据层不再" +
                            "整包保留，" +
                            "旧函数清掉。",
                        "v6.25.0" to "更准：" +
                            "帮助改对旧" +
                            "筛选说法，" +
                            "旧代码清干" +
                            "净。",
                        "v6.24.0" to "更小：" +
                            "旧卡片旧存" +
                            "档整链清掉，" +
                            "名单不再重算。",
                        "v6.23.0" to "更顺：" +
                            "闪退记录后" +
                            "台读，旧排" +
                            "序残留清干" +
                            "净。",
                        "v6.22.0" to "更顺：" +
                            "首页藏起来" +
                            "的区块不白" +
                            "算，旧筛选" +
                            "残留清干净。",
                        "v6.21.0" to "剩余页面" +
                            "精简：评分、" +
                            "推荐、通知删" +
                            "无用筛选排序" +
                            "与旁白。",
                        "v6.20.0" to "打开更" +
                            "快：15 份存" +
                            "档后台读，不" +
                            "堵首帧。",
                        "v6.19.0" to "分类归位：" +
                            "自动发现改" +
                            "「全部」，爬虫" +
                            "App 进真实分" +
                            "类，筛选大删。",
                        "v6.18.0" to "更顺：" +
                            "收件箱后台" +
                            "读，自动更新" +
                            "没开不查电量" +
                            "网络，记录加锁。",
                        "v6.17.0" to "更顺：" +
                            "清理整理放" +
                            "后台，目录" +
                            "没变不算差" +
                            "异，首页只" +
                            "挑前几个。",
                        "v6.16.0" to "更顺：目录" +
                            "没变不重排，坏" +
                            "图标不反复等，" +
                            "反复重算改记住。",
                        "v6.15.0" to "打开更快：" +
                            "目录先上屏，" +
                            "图标预加载和" +
                            "记录整理放后" +
                            "台，不堵加载。",
                        "v6.14.0" to "继续精简：" +
                            "目录变更、批" +
                            "量操作、通知" +
                            "中心与对比查" +
                            "找合并成索引" +
                            "，样子不变。",
                        "v6.13.0" to "继续精简：" +
                            "应用对比、首" +
                            "页新收录、月" +
                            "报、小部件与" +
                            "下载记录合并" +
                            "重复查找，样" +
                            "子不变。",
                        "v6.12.0" to "继续精简：" +
                            "下载队列、目" +
                            "录分布、按名" +
                            "排序与趋势图" +
                            "合并重复计算，" +
                            "样子不变。",
                        "v6.11.0" to "继续精简：" +
                            "离线目录同步" +
                            "136 个，我的" +
                            "页、作者排行" +
                            "与批量确认合" +
                            "并重复计算，" +
                            "样子不变。",
                        "v6.10.0" to "继续精简：更" +
                            "新页分拣筛选、" +
                            "统计页尾数星标" +
                            "与目录变化对比" +
                            "合并成单趟计" +
                            "算，样子不变。",
                        "v6.9.0" to "继续精简：体" +
                            "检、权限风险、" +
                            "覆盖报告与分类" +
                            "榜计数合并成单" +
                            "趟计算，打开更" +
                            "顺，样子不变。",
                        "v6.8.0" to "继续精简：评" +
                            "分、收藏导入、" +
                            "月报与对比表的" +
                            "重复计算合并缓" +
                            "存，切换滚动更" +
                            "顺，样子不变。",
                        "v6.7.0" to "继续精简：我" +
                            "的页队列、离线" +
                            "包、对比胜负、" +
                            "预加载与趋势计" +
                            "数合并成单趟计" +
                            "算，下载刷新更" +
                            "轻，样子不变。",
                        "v6.6.0" to "继续精简：批" +
                            "量管理、收藏标" +
                            "签分组、详情推" +
                            "荐与搜索计数合" +
                            "并成单趟计算，" +
                            "勾选切换更顺，" +
                            "样子内容不变。",
                        "v6.5.0" to "继续精简：首" +
                            "页分区、目录刷" +
                            "新差分与订阅索" +
                            "引合并成单趟计" +
                            "算，打开和滚动" +
                            "更顺，样子内容" +
                            "不变。",
                        "v6.4.0" to "继续精简：更" +
                            "新页分拣、批量" +
                            "进度汇总与分类" +
                            "深度计数合并成" +
                            "单趟计算，刷新" +
                            "和滚动更顺，样" +
                            "子内容不变。",
                        "v6.3.0" to "继续精简：下" +
                            "载记录分析、收" +
                            "录构成与流量统" +
                            "计计数合并成单" +
                            "趟计算，刷新和" +
                            "滚动更顺，样子" +
                            "内容不变。",
                        "v6.2.0" to "继续精简：更" +
                            "新筛选、通知中" +
                            "心与目录健康度" +
                            "计数合并成单趟" +
                            "计算，刷新和滚" +
                            "动更顺，样子内" +
                            "容不变。",
                        "v6.1.0" to "继续精简：分" +
                            "类、搜索筛选计" +
                            "数与商店统计合" +
                            "并成单趟计算，" +
                            "切换和滚动更" +
                            "顺，样子内容不" +
                            "变。",
                        "v6.0.0" to "继续精简：下" +
                            "载队列、商店统" +
                            "计、目录健康度" +
                            "的重复计数合并" +
                            "并缓存，刷新和" +
                            "滚动更顺，样子" +
                            "内容不变。",
                        "v5.9.0" to "继续精简：详" +
                            "情截图滑到哪加" +
                            "载到哪、收藏标" +
                            "签默认前十二个" +
                            "能展开看全；统" +
                            "计与标签计数做" +
                            "了缓存，进页面" +
                            "更顺。",
                        "v5.8.0" to "继续精简：更" +
                            "新页主列表默认" +
                            "前十五个、对比" +
                            "搜索默认前二十" +
                            "个，能展开看" +
                            "全；全部更新仍" +
                            "按全部算，分类" +
                            "精选与更新计数" +
                            "做了缓存。",
                        "v5.7.0" to "继续精简：应" +
                            "用健康体检、月" +
                            "报下载明细、已" +
                            "装清单默认都只" +
                            "露前十五个，能" +
                            "展开看全；导出" +
                            "与批量卸载仍按" +
                            "全部算。",
                        "v5.6.0" to "继续精简：首" +
                            "页分类列表每类" +
                            "默认前五个，目" +
                            "录变更新增/更新" +
                            "前十五个、下架" +
                            "前十个、历史前" +
                            "十五次，为你推" +
                            "荐前十五个，都" +
                            "能展开看全。",
                        "v5.5.0" to "继续精简：批" +
                            "量更新已装列表、" +
                            "通知中心默认前十" +
                            "五个，收藏导入预" +
                            "览新增前十五个、" +
                            "重复前十个，都能" +
                            "展开看全；批量与" +
                            "通知计算缓存。",
                        "v5.4.0" to "继续精简：下" +
                            "载队列、更新日" +
                            "志聚合、等着更" +
                            "新的 App、我的" +
                            "订阅默认前十五" +
                            "个，最近命中前" +
                            "十个，都能展开" +
                            "看全；更新日志" +
                            "计算缓存。",
                        "v5.3.0" to "继续精简：分" +
                            "类默认前二十个、" +
                            "搜索结果前三十" +
                            "个、流量榜前十" +
                            "五个、收藏分享" +
                            "清单前二十个，" +
                            "都能展开看全；" +
                            "分类计算缓存。",
                        "v5.2.0" to "继续精简：我" +
                            "的收藏默认只露" +
                            "前二十个、订阅" +
                            "作者默认前十二" +
                            "位，都能展开看" +
                            "全；筛选与计数" +
                            "计算缓存。",
                        "v5.1.0" to "继续精简：离" +
                            "线安装包与新收" +
                            "录日志默认各十" +
                            "五、都能展开看" +
                            "全；离线扫描与" +
                            "已装清单计算缓" +
                            "存。",
                        "v5.0.0" to "继续精简：更" +
                            "新页已忽略/已是" +
                            "最新版默认各十" +
                            "个、评分笔记默认" +
                            "十五条，都能展开" +
                            "看全；筛选与排序" +
                            "计算缓存。",
                        "v4.9.0" to "继续精简：版" +
                            "本历史默认只露最" +
                            "近三条、分布名单" +
                            "默认十二个，都能" +
                            "展开看全；首页可" +
                            "选区块计算缓存，" +
                            "滚动更顺。",
                        "v4.8.0" to "继续精简：对比" +
                            "选 App 默认只露前二" +
                            "十个、搜了全显；订" +
                            "阅名单可展开看全；" +
                            "缺口名单可收起；统" +
                            "计页删重复说明、计" +
                            "数缓存滚动更顺。",
                        "v4.7.0" to "继续精简：商店" +
                            "统计的许可证与作者" +
                            "排行默认只露前五可" +
                            "展开全部；下载记录" +
                            "默认只露最近十五条" +
                            "可展开，分组排序缓" +
                            "存滚动更顺。",
                        "v4.6.0" to "继续精简：许可证" +
                            "说明页默认只显目录里" +
                            "真有的许可证、其余常" +
                            "见的折叠可展开；详情" +
                            "权限每组超过六项默认" +
                            "收短可展开，计数缓存" +
                            "滚动更顺。",
                        "v4.5.0" to "继续精简：帮助" +
                            "中心与全功能清单默认" +
                            "每组只露前几条可展开" +
                            "全部，搜索筛选全显；" +
                            "清单英雄区删重复总数" +
                            "，两页分组计算缓存。",
                        "v4.4.0" to "继续精简：关于" +
                            "页版本历程默认只露最" +
                            "近五条可展开，侦错区" +
                            "不再被埋；为你推荐卡" +
                            "限高整齐，详情同类推" +
                            "荐收短，首页默认区计" +
                            "算缓存。",
                        "v4.3.0" to "继续精简：详情" +
                            "信息卡问号收成小图标，" +
                            "权限区删重复计数，版本" +
                            "历史发布页收成小按钮；" +
                            "列表外链字样去重，评分" +
                            "笔记卡变矮。",
                        "v4.2.0" to "继续精简：详情" +
                            "英雄区删质量分、来源名" +
                            "和外链重复徽章，版本历" +
                            "史不再重复当前版本，长" +
                            "更新说明默认折叠可展开" +
                            "，评分卡旁白缩短。",
                        "v4.1.0" to "继续精简：详情" +
                            "没截图、没权限记录时整" +
                            "区不出现，官方外链技术" +
                            "细节不写空白行，信息片" +
                            "删重复的外链字样；首页" +
                            "今日推荐删许可证名、星" +
                            "标简写，精选池与详情计" +
                            "算缓存，滚动更顺。",
                        "v4.0.0" to "继续精简：详情介绍" +
                            "不再和顶部短介绍重复一" +
                            "遍，首页目录卡与精选大" +
                            "卡变短，为你推荐删画像" +
                            "旁白、理由收成两条；搜" +
                            "索筛选计数缓存，打字更" +
                            "顺。",
                        "v3.9.0" to "继续精简：App" +
                            " 卡片介绍收成两行、删质" +
                            "量徽标和重复提示，卡片变" +
                            "矮；详情技术细节删长链接" +
                            "行，宽屏不再两边重复介绍" +
                            "；更新与分类计数缓存。",
                        "v3.8.0" to "继续精简：首页" +
                            "顶部目录卡只剩一行；详情" +
                            "版本、大小、更新、分类不" +
                            "再出现两遍，外链说明和没" +
                            "截图的占位都收成一行；分" +
                            "类头和更新页旁白删掉。",
                        "v3.7.0" to "继续精简：详情" +
                            "版本历史不再重复当前版本" +
                            "信息，没历史记录就不出现" +
                            "；设置页存储与数据管理收" +
                            "进更多设置。",
                        "v3.4.0" to "精简重构：首页默认" +
                            "只剩精选大卡、最近更新、" +
                            "大家都在用、分类宫格四组" +
                            "（其余可在排首页区块打开）" +
                            "，欢迎卡和区块旁白删掉；" +
                            "搜索、分类、更新筛选收进" +
                            "更多筛选，排序只露常用四" +
                            "个；详情页旁白卡全删，介绍" +
                            "全文、截图、信息、权限在" +
                            "前；关于页去掉紫色渐变。",
                        "v3.3.0" to "资料齐全与介绍清楚" +
                            "双主题全站统一" +
                            "口径——首页资料齐全精选、" +
                            "分类与搜索资料齐全筛选、" +
                            "更新只看资料齐全、详情资" +
                            "料齐全吗逐项列缺项；分类" +
                            "精选卡不再固定宽度，空链" +
                            "接拦下明说。",
                        "v3.2.0" to "截图齐全全站统一" +
                            "口径——首页截图齐全精选、" +
                            "分类与搜索截图齐全筛选、" +
                            "更新只看截图齐全、详情截" +
                            "图齐全吗；并入点卡片闪退" +
                            "修复，安装器打不开明说。",
                        "v3.1.1" to "修复点卡片闪退：星标排序" +
                            "混用整数与长整数比较崩溃，" +
                            "全站统一长整数；关于页顶部" +
                            "卡改紫色渐变。",
                        "v3.1.0" to "人气高全站统一口径" +
                            "——首页大家都在用改星标过" +
                            "万门槛并说明、分类与搜索人" +
                            "气高筛选、更新只看人气高、" +
                            "详情人气高吗；离线包安装权" +
                            "限设置打不开明说不装成功。",
                        "v3.0.0" to "里程碑版：小体积全站" +
                            "统一口径——首页轻量小应用、" +
                            "分类与搜索小体积筛选、更新" +
                            "只看小体积、详情小体积吗；" +
                            "功能清单破百；安装权限与通知" +
                            "设置跳转失败明说不装成功。",
                        "v2.9.0" to "首页许可证宽松精选、分类与" +
                            "搜索许可证宽松筛选、更新只看" +
                            "许可证宽松、详情许可证宽松吗、" +
                            "卸载包名校验、目录收集查询" +
                            "分片并行与共享限流预算落地。",
                        "v2.8.1" to "点卡片闪退家族审计：页面" +
                            "切换不再双开详情、截图列表限量" +
                            "去重、异常图片链接拦下、日志有界" +
                            "读取；关于页可看上次崩溃记录；" +
                            "目录爬虫改多路并行收集。",
                        "v2.8.0" to "首页权限克制精选、分类与" +
                            "搜索权限克制筛选、更新只看" +
                            "权限克制、详情权限克制吗、" +
                            "异常链接与导出防护再加强。",
                        "v2.7.1" to "闪退防护加强：图片预加载" +
                            "坏链接拦下、下载文件名清理。",
                        "v2.7.0" to "首页本周新版、分类与搜索" +
                            "本周更新筛选、更新只看本周发布、" +
                            "详情和同类比大小、快捷入口换行" +
                            "全可见、异常链接拦下不跳。",
                        "v2.6.0" to "全 App 按钮行换行全可见不再" +
                            "横滑藏字、首页维护活跃精选、分类" +
                            "只看收藏、搜索只看有截图。",
                        "v2.5.0" to "筛选行换行全可见不再横滑藏字、" +
                            "首页状态健康精选、分类与搜索只看" +
                            "没装过、更新只看收藏、详情装前" +
                            "检查卡、关于版本历程不再挤压。",
                        "v2.4.0" to "分类内筛选、搜不到救援、" +
                            "更新分店内/外链、截图完整显示" +
                            "与画廊箭头圆点、首页截图齐全" +
                            "精选、详情信息行不再挤压。",
                        "v2.3.0" to "真机反馈家族审计：卡片文字不再被" +
                            "按钮和徽章挤压、顶栏空白收掉、所有" +
                            "链接分享打不开不退出；官方外链三步" +
                            "引导、搜索只看外链、下载空间预检。",
                        "v2.2.0" to "热修复：外链卡片按钮移到文字" +
                            "下方、动画只淡入淡出不拉伸、官方" +
                            "链接防护、标签页顶栏收高。",
                        "v2.1.0" to "分类补齐、图片缓存与目录解析" +
                            "提速、功能清单扩充。",
                        "v2.0.0" to "里程碑总审计：帮助中心扩充、" +
                            "目录覆盖报告、全功能清单，" +
                            "新手引导扩到四页。",
                        "v1.9.0" to "详情分享卡图片导出、" +
                            "分类与作者订阅提醒、性能与内存页。",
                        "v1.8.0" to "桌面小部件（更新数+推荐）、" +
                            "对比导出、存储与流量月报、" +
                            "收藏短码、详情链接健康、全局审计修复。",
                        "v1.7.0" to "收藏夹分享与导入预览、更新策略、" +
                            "目录分布可视化、桌面长按快捷方式。",
                        "v1.6.0" to "应用健康体检、本地智能推荐、" +
                            "流量统计与导出、分类深度榜。",
                        "v1.5.0" to "批量管理、通知中心、拼音与模糊搜索、" +
                            "权限风险解读、图片预加载。",
                        "v1.4.0" to "本地评分笔记、下载计划、" +
                            "目录变更中心、首页区块自定义。",
                        "v1.3.0" to "目录镜像源、收藏分组、" +
                            "更新日志聚合、存储占用管理、保存搜索。",
                        "v1.2.0" to "应用对比、下载限速、" +
                            "单应用更新订阅、离线模式。",
                        "v1.1.0" to "真暂停、精选行、搜索组合筛选、" +
                            "目录差异提示、横屏双栏详情。",
                        "v1.0.0" to "正式版里程碑：质量分与按质量排序、" +
                            "首次启动引导、批量卸载多选、" +
                            "下载队列暂停全部/继续、统计质量分布、" +
                            "首页骨架屏、久未更新标注。",
                        "v0.9.0" to "下载队列统一管理、详情分享、" +
                            "已装占用排行、更新提醒通知、收藏批量下载。",
                        "v0.8.0" to "截图全屏画廊、同作者/同类推荐、" +
                            "搜索拼音、收藏标签、目录健康度、" +
                            "下载完成自动安装、AMOLED 深色。",
                        "v0.7.0" to "批量更新总进度、权限大白话分组、" +
                            "精选大卡、离线包管理、新收录日志、" +
                            "统计趋势、无障碍字号。",
                        "v0.6.0" to "下载断点续传与自动重试、版本历史、" +
                            "收藏导出导入、统计图表扩容。",
                        "v0.5.0" to "超大版打包：下载取消、刷新增量提示、" +
                            "搜索筛选与历史、更新忽略、详情信息补齐。",
                        "v0.1.0" to "首版：GitHub 与 F-Droid 开源精选，" +
                            "店内直连官方渠道下载，安装前核对。",
                    )
                    // Slim (v4.4.0): 41 history entries fully
                    // expanded buried the 侦错 section far below;
                    // show the latest 5, expand on demand.
                    var historyExpanded by remember {
                        mutableStateOf(false)
                    }
                    val shownHistory = if (historyExpanded) {
                        history
                    } else {
                        history.takeCachedDirect(5)
                    }
                    for ((version, notes) in shownHistory) {
                        // Stacked (v2.5.0): fixed 64dp version
                        // column squeezed notes at large fonts.
                        Column(
                            modifier = Modifier
                                .then(SharedPaddingVertical6),
                        ) {
                            Text(
                                version,
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                            )
                            Text(
                                notes,
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    if (history.size > 5) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                historyExpanded = !historyExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (historyExpanded) {
                                    "收起历程"
                                } else {
                                    "展开全部历程（共 " +
                                        "${history.size} 条）"
                                },
                            )
                            Icon(
                                if (historyExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                            )
                        }
                    }
                    Spacer(SharedHeight6)
                    Text(
                        "完整更新说明在发布页。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            GroupCard {
                MenuRow(
                    Icons.Filled.Refresh, "再看一次新手引导",
                    "四页介绍，随时可跳过",
                ) { state.reopenOnboarding() }
                MenuRow(
                    Icons.Filled.Info, "帮助中心",
                    "常见问题分组搜索，答案下直达对应页面",
                ) { onPage(MyPage.HELP) }
                MenuRow(
                    Icons.Filled.Description, "全功能清单",
                    "商店所有功能一页看完，点条目直达",
                ) { onPage(MyPage.FEATURES) }
                MenuRow(
                    Icons.Filled.BarChart, "目录覆盖报告",
                    "收录规模、资料覆盖与缺口一页看清",
                ) { onPage(MyPage.COVERAGE) }
            }
            Text(
                "侦错",
                style = sharedTextStyle(0, FontWeight.SemiBold),
                modifier = SharedPaddingStart4Top8,
            )
            GroupCard {
                SwitchRow(
                    Icons.Filled.BugReport, "保存日志",
                    "记下刷新和下载的情况，出问题时能查",
                    s.saveLog,
                ) { state.updateSettings(s.copy(saveLog = it)) }
                MenuRow(Icons.Filled.Description, "导出日志", "把日志文件发出去") {
                    // FileProvider can throw on odd paths
                    // (v2.8.0 audit): never exit the store.
                    try {
                        val file = state.exportLogFile()
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.fileprovider",
                            file,
                        )
                        val intent = Intent(Intent.ACTION_SEND).applyDirect {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(
                                Intent.FLAG_GRANT_READ_URI_PERMISSION,
                            )
                        }
                        context.safeStartActivity(
                            Intent.createChooser(intent, "导出日志"),
                        )
                    } catch (_: Exception) {
                        try {
                            android.widget.Toast.makeText(
                                context,
                                "导出日志失败，稍后再试",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        } catch (_: Exception) {
                        }
                    }
                }
                MenuRow(Icons.Filled.Refresh, "清空日志", "删掉已保存的日志") {
                    AppLog.clear(context)
                    Haptics.tick()
                }
                // Crash record viewer (v2.8.1): the uncaught-
                // exception capture is only useful if the user
                // can see/copy it without a computer.
                @Suppress("UNUSED_EXPRESSION")
                crashTick
                val crashText = remember(crashTick) {
                    AppLog.lastCrash(context)
                }
                MenuRow(
                    Icons.Filled.BugReport, "上次崩溃记录",
                    if (crashText == null) {
                        "没有记录，说明上次是正常退出的"
                    } else {
                        "点开看原因，可复制发出来定位"
                    },
                ) {
                    if (crashText != null) showCrash = true
                }
                if (showCrash && crashText != null) {
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showCrash = false },
                        title = { Text("上次崩溃记录") },
                        text = {
                            Column(
                                modifier = Modifier
                                    .verticalScrollWithScrollbar(),
                            ) {
                                Text(
                                    crashText.takeDirect(4000),
                                    style = MaterialTheme
                                        .typography.bodySmall,
                                )
                            }
                        },
                        confirmButton = {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    // Guard (v10.30.0):
                                    // this copy bypassed
                                    // the shared clipboard
                                    // ceiling; a long
                                    // crash record could
                                    // crash the dialog at
                                    // the binder limit.
                                    // Same cap and plain
                                    // words as safeCopy.
                                    val cm = context
                                        .getSystemService(
                                            android.content.Context
                                                .CLIPBOARD_SERVICE,
                                        ) as? android.content
                                            .ClipboardManager
                                    val copied = try {
                                        if (crashText.length >
                                            400_000
                                        ) {
                                            false
                                        } else {
                                            cm?.setPrimaryClip(
                                                android.content
                                                    .ClipData
                                                    .newPlainText(
                                                        "崩溃记录",
                                                        crashText,
                                                    ),
                                            )
                                            cm != null
                                        }
                                    } catch (_: Exception) {
                                        false
                                    }
                                    if (!copied) {
                                        try {
                                            android.widget.Toast
                                                .makeText(
                                                    context,
                                                    "内容太长，复制发不出去，改用导出日志",
                                                    android.widget
                                                        .Toast
                                                        .LENGTH_LONG,
                                                ).show()
                                        } catch (_: Exception) {
                                        }
                                    }
                                    showCrash = false
                                },
                                colors = appTextButtonColors(),
                                shapes = appButtonShapes(),
                            ) { Text("复制") }
                        },
                        dismissButton = {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    AppLog.clearLastCrash(context)
                                    crashTick += 1
                                    showCrash = false
                                },
                                colors = appTextButtonColors(),
                                shapes = appButtonShapes(),
                            ) { Text("清除") }
                        },
                    )
                }
            }
            Spacer(SharedHeight24)
        }
    }
}

private fun openUrl(context: android.content.Context, url: String) {
    // One guarded door for every web link (v2.8.0 audit).
    context.safeOpenUrl(url)
}


// Perf (v10.14.0): the favorites list was rebuilt
// on every page entry (scan the whole catalog for
// favorites). One file-local cache keyed by the
// catalog list's and the favorites set's identity
// serves re-entry; a catalog refresh or a
// favorites change swaps either identity and it
// rebuilds once. Same list, catalog order.
// UI-thread callers only (composition).
private var favRawApps: List<CatalogApp>? = null
private var favRawFavorites: Set<String>? = null
private var favRawCache: List<CatalogApp>? = null

private fun favoritesRawCached(
    apps: List<CatalogApp>,
    favorites: Set<String>,
): List<CatalogApp> {
    val cached = favRawCache
    if (cached != null && favRawApps === apps &&
        favRawFavorites === favorites
    ) {
        return cached
    }
    val out = ArrayList<CatalogApp>(favorites.size)
    for (app in apps) {
        if (app.id in favorites) out.add(app)
    }
    favRawApps = apps
    favRawFavorites = favorites
    favRawCache = out
    return out
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FavoritesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // Tag filter (v0.8.0): null = all, "" = untagged, else tag name.
    var tagFilter by rememberSaveableNullState<String>()
    // Group filter (v1.3.0): null = all, "" = ungrouped, else group id.
    var groupFilter by rememberSaveableNullState<String>()
    var showCreateGroup by rememberFalseState()
    var groupNameText by rememberSaveable {
        mutableStateOf("")
    }
    var groupError by rememberNullState<String>()
    var renameGroupTarget by remember {
        mutableStateOf<com.tuxunopen.android.data.FavoriteGroup?>(null)
    }
    var deleteGroupTarget by remember {
        mutableStateOf<com.tuxunopen.android.data.FavoriteGroup?>(null)
    }
    var moveGroupApp by rememberNullState<CatalogApp>()
    var tagEditApp by rememberNullState<CatalogApp>()
    var tagEditText by rememberSaveable {
        mutableStateOf("")
    }
    var showImport by rememberFalseState()
    var importText by rememberEmptyStringState()
    var importError by rememberNullState<String>()
    var favFeedback by rememberNullState<String>()
    val favContext = LocalContext.current
    val favClipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    // Slim (v5.2.0): filter/sort/tag summary used to re-run
    // over the whole list on every recomposition; cache them
    // and only recompute when favorites/tags/groups change.
    val favoritesRaw = remember(state.apps, state.favorites) {
        favoritesRawCached(state.apps, state.favorites)
    }
    val favoritesSorted = favoritesRaw
    // Slim (v5.9.0): tag counts cached once (each chip used
    // to recount every favorite on every recomposition) and
    // the chip wall defaults to the first 12 tags; the
    // selected tag always stays visible even in the tail.
    // Slim (v6.6.0): the tag table and the tag counts were
    // still two flatMap passes, and the untagged chip
    // recounted uncached; one pass now builds the sorted
    // tag table, the counts and the untagged number.
    val tagIndex = remember(favoritesRaw, state.favoriteTags) {
        // Perf (v10.33.0): re-entry cache keyed by
        // favorites + tags identity; same table,
        // same counts, same untagged number.
        tagIndexCached(state, favoritesRaw) ?: run {
        val counts = HashMap<String, Int>(favoritesRaw.size * 2)
        var untagged = 0
        for (app in favoritesRaw) {
            val tags = state.tagsOf(app)
            if (tags.isEmptyDirect()) untagged++
            for (tag in tags) {
                counts[tag] = (counts[tag] ?: 0) + 1
            }
        }
        // Perf (v6.61.0): keys.sorted() copied the tag
        // table; collect and sort in place. Same tags.
        val tags = ArrayList(counts.keys)
        tags.sortDirect()
        val built = Triple(tags, counts, untagged)
        tagIndexStore(state, favoritesRaw, built)
        built
        }
    }
    val allTags = tagIndex.first
    val tagCounts = tagIndex.second
    val untaggedCount = tagIndex.third
    // Slim (v6.6.0): the ungrouped chip recounted every
    // favorite and each group chip counted its own members
    // on every recomposition; one remembered pass (first
    // group wins, as groupOf did) counts both.
    val groupIndex = remember(
        favoritesRaw, state.favoriteGroups, state.favorites,
    ) {
        // Perf (v10.33.0): re-entry cache; same
        // ungrouped number and per-group counts.
        groupIndexCached(state, favoritesRaw) ?: run {
        val groupOfApp =
            HashMap<String, String>(state.favorites.size * 2)
        for (group in state.favoriteGroups) {
            for (id in group.appIds) {
                if (id !in groupOfApp) groupOfApp[id] = group.id
            }
        }
        var ungrouped = 0
        for (app in favoritesRaw) {
            if (groupOfApp[app.id] == null) ungrouped++
        }
        // Per-group member numbers keep the exact old
        // meaning (group appIds that are still favourited,
        // counted per group), just cached instead of
        // recounted on every recomposition.
        val counts =
            HashMap<String, Int>(state.favoriteGroups.size * 2)
        for (group in state.favoriteGroups) {
            var members = 0
            for (id in group.appIds) {
                if (id in state.favorites) members++
            }
            counts[group.id] = members
        }
        val built = ungrouped to counts
        groupIndexStore(state, favoritesRaw, built)
        built
        }
    }
    val ungroupedCount = groupIndex.first
    val groupCounts = groupIndex.second
    var tagsExpanded by rememberSaveableFalseState()
    val shownTags = if (tagsExpanded || allTags.size <= 12) {
        allTags
    } else {
        val head = allTags.takeCachedDirect(12)
        val selected = tagFilter
        if (selected != null && selected.isNotEmptyDirect() &&
            selected !in head
        ) {
            head + selected
        } else {
            head
        }
    }
    val favorites = remember(
        favoritesSorted, tagFilter, groupFilter,
        state.favoriteTags, state.favoriteGroups,
    ) {
        // Perf (v6.62.0): tag filter + group filter was
        // two passes with an intermediate list; judge
        // both in one pass (group only for tag survivors,
        // as before). Same favorites, same order.
        if (tagFilter == null && groupFilter == null) {
            favoritesSorted
        } else {
            val out = ArrayList<CatalogApp>(favoritesSorted.size)
            for (app in favoritesSorted) {
                val tagOk = when (val filter = tagFilter) {
                    null -> true
                    "" -> state.tagsOf(app).isEmptyDirect()
                    else -> filter in state.tagsOf(app)
                }
                if (!tagOk) continue
                val groupOk = when (val filter = groupFilter) {
                    null -> true
                    "" -> state.groupOf(app) == null
                    else -> state.groupOf(app)?.id == filter
                }
                if (groupOk) out.add(app)
            }
            out
        }
    }
    // Slim (v5.2.0): every favorite used to render as a big
    // card plus its tag/group button row; show the first 20
    // until expanded. Batch actions still cover all of them.
    var favoritesExpanded by remember(
        tagFilter, groupFilter,
    ) { mutableStateOf(false) }
    val shownFavorites = if (favoritesExpanded) {
        favorites
    } else {
        favorites.takeCachedDirect(20)
    }
    val selectedGroup = state.favoriteGroups
        .firstDirect { it.id == groupFilter }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("我的收藏", onBack)
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V4),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            Button(
                colors = appButtonColors(),
                onClick = {
                    val text = "我的 TuxunOpen 收藏（${state.favorites.size} 个）。" +
                        "在 TuxunOpen「我的收藏」里点「导入收藏」，粘贴下面这段就能恢复：\n" +
                        favoritesExportText(state, favContext)
                    favContext.safeStartActivity(
                        Intent.createChooser(
                            Intent(Intent.ACTION_SEND).applyDirect {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            },
                            "导出我的收藏",
                        ),
                    )
                },
                enabled = state.favorites.isNotEmptyDirect(),
                shapes = appButtonShapes(), elevation = appButtonElevation(),
                contentPadding = SharedButtonContentPadding,
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(SharedWidth8)
                Text("导出收藏")
            }
            OutlinedButton(
                colors = appOutlinedButtonColors(),
                onClick = {
                    favFeedback = if (tryCopyText(
                            favClipboard,
                            favoritesExportText(state, favContext),
                        )
                    ) {
                        "导出文本已复制，粘贴到别处保存或发给自己。"
                    } else {
                        "复制失败，文本太长或剪贴板忙，改用分享。"
                    }
                    Haptics.tick()
                },
                enabled = state.favorites.isNotEmptyDirect(),
                shapes = appButtonShapes(), border = appOutlinedButtonBorder(state.favorites.isNotEmptyDirect()),
                contentPadding = SharedButtonContentPadding,
            ) { Text("复制导出文本") }
            OutlinedButton(
                colors = appOutlinedButtonColors(),
                onClick = {
                    importError = null
                    showImport = true
                },
                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                contentPadding = SharedButtonContentPadding,
            ) {
                Icon(Icons.Filled.Download, contentDescription = null)
                Spacer(SharedWidth8)
                Text("导入收藏")
            }
        }
        AnimatedVisibility(
visible = favFeedback != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
            Text(
                text = favFeedback ?: "",
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = SharedPaddingH16V2,
            )
        }
        if (showImport) {
            AlertDialog(
                onDismissRequest = { showImport = false },
                title = { Text("导入收藏") },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                    ) {
                        Text(
                            "把之前导出的那段文本粘贴进来。导入是合并，" +
                                "不会删掉你现在的收藏；目录里没有的会跳过并告诉你。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight10)
                        OutlinedTextField(
                            colors = appOutlinedTextFieldColors(),
                            value = importText,
                            onValueChange = {
                                // Paste cap (v9.8.0): a
                                // multi-MB paste froze the
                                // field layout and the
                                // import parse; a full
                                // export is ~90k chars.
                                importText = it.takeDirect(1_000_000)
                                importError = null
                            },
                            placeholder = { Text("粘贴导出的收藏文本") },
                            // Paste cap (v9.8.0) below.
                            minLines = 4,
                            maxLines = 8,
                            shape = MaterialTheme.shapes.large,
                            modifier = SharedFillMaxWidth,
                        )
                        TextButton(colors = appTextButtonColors(), onClick = {
                            val clip = favClipboard.getText()?.text
                            if (clip.isNullOrBlankDirect()) {
                                importError = "剪贴板里没有文字，先复制导出的文本再来。"
                            } else if (clip.length > 1_000_000) {
                                importError = "剪贴板里的内容太长了，不像导出的收藏文本，先确认复制对了。"
                            } else {
                                importText = clip
                                importError = null
                            }
                        }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("从剪贴板粘贴") }
                        AnimatedVisibility(
visible = importError != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Text(
                                text = importError ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            val result = parseFavoritesImport(
                                importText,
                                state.appsById(),
                                state.appsByPackage(),
                            )
                            if (result.entries == 0) {
                                importError =
                                    "没读到可导入的内容。确认粘贴的是导出的那段文本。"
                            } else {
                                try {
                                    val trimmed = importText.trimDirect()
                                    val groupCount = try {
                                        com.tuxunopen.android.data
                                            .FavoritesStore
                                            .parseImportGroups(importText)
                                            .size
                                    } catch (_: Exception) {
                                        0
                                    }
                                    val added = if (
                                        trimmed.startsWithDirect("{") ||
                                        trimmed.startsWithDirect("[")
                                    ) {
                                        // Data-layer import also
                                        // merges the groups.
                                        val n = com.tuxunopen.android
                                            .data.FavoritesStore
                                            .importJson(
                                                favContext,
                                                importText,
                                                // Perf
                                                // (v10.16.0):
                                                // the central
                                                // id index's
                                                // keys are
                                                // exactly the
                                                // valid ids;
                                                // import only
                                                // membership-
                                                // tests them.
                                                state.appsById().keys,
                                            )
                                        state.refreshFavoriteGroups()
                                        n
                                    } else {
                                        state.importFavorites(result.ids)
                                    }
                                    val already =
                                        (result.ids.size - added)
                                            .coerceAtLeastDirect(0)
                                    favFeedback =
                                        "导入完成：新增 $added 个收藏" +
                                        (if (already > 0) {
                                            "，$already 个之前就收藏了"
                                        } else {
                                            ""
                                        }) +
                                        (if (groupCount > 0) {
                                            "，合并了 $groupCount 个分组"
                                        } else {
                                            ""
                                        }) +
                                        (if (result.unknown > 0) {
                                            "，${result.unknown} 个目录里没有，已跳过"
                                        } else {
                                            ""
                                        }) + "。"
                                    importText = ""
                                    importError = null
                                    showImport = false
                                } catch (e: IllegalArgumentException) {
                                    importError = e.message
                                        ?: "导入内容读不懂。"
                                }
                            }
                        },
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("导入") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { showImport = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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
        // Slim (v6.6.0): this filter with an installed()
        // lookup per favorite re-ran uncached on every
        // recomposition; remember it on its real inputs.
        val notInstalled = remember(
            favorites, state.installedTick,
        ) {
            // Perf (v6.62.0): filter copied the list;
            // collect directly. Same list.
            val out = ArrayList<CatalogApp>(favorites.size)
            for (app in favorites) {
                if (state.installed(app) == null &&
                    !app.isExternal
                ) {
                    out.add(app)
                }
            }
            out
        }
        if (notInstalled.isNotEmptyDirect()) {
            Row(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V4),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    when {
                        selectedGroup != null ->
                            "「${selectedGroup.name}」组里 " +
                                "${notInstalled.size} 个还没装"
                        groupFilter == "" ->
                            "未分组里 ${notInstalled.size} 个还没装"
                        else -> "${notInstalled.size} 个收藏还没装"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    colors = appButtonColors(),
                    onClick = { notInstalled.forEachDirect { state.download(it) } },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Text(
                        if (selectedGroup != null) {
                            "下载本组"
                        } else {
                            "全部下载"
                        },
                    )
                }
            }
        }
        // Favorite groups (v1.3.0): filter / create / manage.
        // FlowRow (v2.5.0): long group names wrap, never squeeze.
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V2),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            Text("分组", style = MaterialTheme.typography.labelLarge)
            FilterChip(
                colors = appFilterChipColors(),
                selected = groupFilter == null,
                onClick = { groupFilter = null; Haptics.tick() },
                label = { Text("全部 ${favoritesRaw.size}") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, groupFilter == null),
                shapes = appFilterChipShapes(),
            )
            FilterChip(
                colors = appFilterChipColors(),
                selected = groupFilter == "",
                onClick = { groupFilter = ""; Haptics.tick() },
                label = {
                    Text("未分组 " + ungroupedCount)
                }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, groupFilter == ""),
                shapes = appFilterChipShapes(),
            )
            for (group in state.favoriteGroups) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = groupFilter == group.id,
                    onClick = {
                        groupFilter = if (groupFilter == group.id) {
                            null
                        } else {
                            group.id
                        }
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            group.name + " " +
                                (groupCounts[group.id] ?: 0),
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Folder,
                            contentDescription = null,
                            modifier = SharedSize16,
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, groupFilter == group.id),
                    shapes = appFilterChipShapes(),
                )
            }
            FilterChip(
                colors = appFilterChipColors(),
                selected = false,
                onClick = {
                    groupNameText = ""
                    groupError = null
                    showCreateGroup = true
                },
                label = { Text("新建分组") },
                leadingIcon = {
                    Icon(
                        Icons.Filled.CreateNewFolder,
                        contentDescription = null,
                        modifier = SharedSize16,
                    )
                }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                shapes = appFilterChipShapes(),
            )
        }
        if (selectedGroup != null) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V2),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                Text(
                    "「${selectedGroup.name}」组共 " +
                        "${groupCounts[selectedGroup.id] ?: 0} 个",
                    style = MaterialTheme.typography.bodyMedium,
                )
                TextButton(colors = appTextButtonColors(), onClick = {
                    groupNameText = selectedGroup.name
                    groupError = null
                    renameGroupTarget = selectedGroup
                }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("重命名") }
                TextButton(colors = appTextButtonColors(), onClick = {
                    deleteGroupTarget = selectedGroup
                }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("删除分组") }
            }
        }
        if (showCreateGroup || renameGroupTarget != null) {
            val renaming = renameGroupTarget
            AlertDialog(
                onDismissRequest = {
                    showCreateGroup = false
                    renameGroupTarget = null
                },
                title = {
                    Text(
                        if (renaming != null) {
                            "重命名分组"
                        } else {
                            "新建收藏分组"
                        },
                    )
                },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                    ) {
                        Text(
                            if (renaming != null) {
                                "改个名字，组里的 App 不动。"
                            } else {
                                "比如：常用、待试、影音。建好后在每个" +
                                    "收藏下面点「移动分组」把 App 放进来，" +
                                    "一个 App 只能在一个组里。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight10)
                        OutlinedTextField(
                            colors = appOutlinedTextFieldColors(),
                            value = groupNameText,
                            onValueChange = {
                                // Cap (v10.6.0): the
                                // 30-char rule still
                                // errors below; this
                                // only stops a mega-
                                // paste freezing layout.
                                groupNameText = it.takeDirect(100)
                                groupError = null
                            },
                            placeholder = { Text("分组名字") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = SharedFillMaxWidth,
                        )
                        AnimatedVisibility(
visible = groupError != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Text(
                                groupError ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = SharedPaddingTop8,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            try {
                                if (renaming != null) {
                                    state.renameFavoriteGroup(
                                        renaming.id, groupNameText,
                                    )
                                    favFeedback =
                                        "分组已改名为「${groupNameText.trimDirect()}」。"
                                } else {
                                    val created =
                                        state.createFavoriteGroup(
                                            groupNameText,
                                        )
                                    groupFilter = created.id
                                    favFeedback =
                                        "已建分组「${created.name}」，" +
                                            "在收藏下面点「移动分组」" +
                                            "把 App 放进来。"
                                }
                                showCreateGroup = false
                                renameGroupTarget = null
                            } catch (e: IllegalArgumentException) {
                                groupError = e.message
                            }
                        },
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text(if (renaming != null) "保存" else "建组") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = {
                        showCreateGroup = false
                        renameGroupTarget = null
                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("取消") }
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
        deleteGroupTarget?.letDirect { target ->
            AlertDialog(
                onDismissRequest = { deleteGroupTarget = null },
                title = { Text("删除分组「${target.name}」？") },
                text = {
                    Text(
                        "只删分组本身，组里 " +
                            "${groupCounts[target.id] ?: 0} 个 App " +
                            "还是你的收藏，只是变成未分组。",
                    )
                },
                confirmButton = {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            state.deleteFavoriteGroup(target.id)
                            if (groupFilter == target.id) {
                                groupFilter = null
                            }
                            favFeedback =
                                "分组「${target.name}」已删除，" +
                                    "里面的 App 还在收藏里。"
                            deleteGroupTarget = null
                        },
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("删除分组") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { deleteGroupTarget = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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
        moveGroupApp?.letDirect { moveApp ->
            val currentGroup = state.groupOf(moveApp)
            AlertDialog(
                onDismissRequest = { moveGroupApp = null },
                title = { Text("把「${moveApp.name}」放到哪个组？") },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                    ) {
                        Text(
                            "现在在" +
                                if (currentGroup != null) {
                                    "「${currentGroup.name}」组"
                                } else {
                                    "未分组"
                                } +
                                "。一个 App 只能在一个组里，" +
                                "移动不会取消收藏。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight8)
                        Row(
                            modifier = SharedFillMaxWidth
                                .clickable(role = Role.RadioButton) {
                                    state.moveFavoriteToGroup(
                                        moveApp, null,
                                    )
                                    favFeedback =
                                        "「${moveApp.name}」已移到未分组。"
                                    moveGroupApp = null
                                }
                                .then(SharedPaddingVertical6),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                colors = appRadioButtonColors(),
                                selected = currentGroup == null,
                                onClick = {
                                    state.moveFavoriteToGroup(
                                        moveApp, null,
                                    )
                                    moveGroupApp = null
                                },
                            )
                            Spacer(SharedWidth8)
                            Text("未分组")
                        }
                        for (group in state.favoriteGroups) {
                            Row(
                                modifier = SharedFillMaxWidth
                                    .clickable(role = Role.RadioButton) {
                                        state.moveFavoriteToGroup(
                                            moveApp, group.id,
                                        )
                                        favFeedback =
                                            "「${moveApp.name}」已移到" +
                                                "「${group.name}」组。"
                                        moveGroupApp = null
                                    }
                                    .then(SharedPaddingVertical6),
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    colors = appRadioButtonColors(),
                                    selected =
                                        currentGroup?.id == group.id,
                                    onClick = {
                                        state.moveFavoriteToGroup(
                                            moveApp, group.id,
                                        )
                                        moveGroupApp = null
                                    },
                                )
                                Spacer(SharedWidth8)
                                Icon(
                                    Icons.Filled.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .primary,
                                    modifier = SharedSize18,
                                )
                                Spacer(SharedWidth6)
                                Text(
                                    group.name + "（" +
                                        (groupCounts[group.id] ?: 0) +
                                        " 个）",
                                )
                            }
                        }
                        if (state.favoriteGroups.isEmptyDirect()) {
                            Text(
                                "还没有分组。先点上面的「新建分组」建一个。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(colors = appTextButtonColors(), onClick = {
                        moveGroupApp = null
                        groupNameText = ""
                        groupError = null
                        showCreateGroup = true
                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("新建分组") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { moveGroupApp = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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
        if (favoritesRaw.isNotEmptyDirect()) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V2),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                Text("标签", style = MaterialTheme.typography.labelLarge)
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = tagFilter == null,
                    onClick = { tagFilter = null; Haptics.tick() },
                    label = { Text("全部 ${favoritesRaw.size}") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, tagFilter == null),
                    shapes = appFilterChipShapes(),
                )
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = tagFilter == "",
                    onClick = { tagFilter = ""; Haptics.tick() },
                    label = {
                        Text("未打标签 " + untaggedCount)
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, tagFilter == ""),
                    shapes = appFilterChipShapes(),
                )
                for (tag in shownTags) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = tagFilter == tag,
                        onClick = {
                            tagFilter =
                                if (tagFilter == tag) null else tag
                            Haptics.tick()
                        },
                        label = {
                            Text(
                                "$tag " + (tagCounts[tag] ?: 0),
                            )
                        }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, tagFilter == tag),
                        shapes = appFilterChipShapes(),
                    )
                }
                if (allTags.size > 12) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = false,
                        onClick = {
                            tagsExpanded = !tagsExpanded
                            Haptics.tick()
                        },
                        label = {
                            Text(
                                if (tagsExpanded) {
                                    "收起标签"
                                } else {
                                    "展开全部 " +
                                        allTags.size + " 个标签"
                                },
                            )
                        }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                        shapes = appFilterChipShapes(),
                    )
                }
            }
        }
        tagEditApp?.letDirect { editApp ->
            AlertDialog(
                onDismissRequest = { tagEditApp = null },
                title = { Text("给「${editApp.name}」打标签") },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                    ) {
                        Text(
                            "用逗号或空格分开，最多 6 个。" +
                                "比如：常用、待试、影音。清空就是去掉全部标签。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight10)
                        OutlinedTextField(
                            colors = appOutlinedTextFieldColors(),
                            value = tagEditText,
                            // Cap (v10.6.0): at most
                            // 6 tags of 12 chars are
                            // kept; 200 covers typing
                            // room without a mega-paste
                            // re-splitting per frame.
                            onValueChange = {
                                tagEditText = it.takeDirect(200)
                            },
                            placeholder = { Text("常用，待试") },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = SharedFillMaxWidth,
                        )
                        Spacer(SharedHeight8)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            verticalArrangement =
                                SpacedBy8,
                        ) {
                            // Perf (v6.34.0): split once per
                            // text change, not per preset
                            // chip per recomposition.
                            val tagParts = remember(tagEditText) {
                                tagEditText.splitTagDirect()
                            }
                            for (preset in TAG_PRESETS) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected = preset in tagParts,
                                    onClick = {
                                        // Perf (v6.66.0):
                                        // filter + minus/plus
                                        // + join copied
                                        // several lists;
                                        // build the tag text
                                        // in one pass. Same
                                        // text.
                                        var hasPreset = false
                                        for (part in tagParts) {
                                            if (part == preset) {
                                                hasPreset = true
                                                break
                                            }
                                        }
                                        tagEditText =
                                            buildStringDirect {
                                                var first = true
                                                for (part in
                                                    tagParts) {
                                                    if (part
                                                            .isBlankDirect()
                                                    ) {
                                                        continue
                                                    }
                                                    if (hasPreset &&
                                                        part == preset
                                                    ) {
                                                        continue
                                                    }
                                                    if (!first) {
                                                        append("，")
                                                    }
                                                    first = false
                                                    append(part)
                                                }
                                                if (!hasPreset) {
                                                    if (!first) {
                                                        append("，")
                                                    }
                                                    append(preset)
                                                }
                                            }
                                        Haptics.tick()
                                    },
                                    label = { Text(preset) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, preset in tagParts),
                                    shapes = appFilterChipShapes(),
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            state.setFavoriteTags(
                                editApp,
                                tagEditText.splitTagDirect(),
                            )
                            tagEditApp = null
                        },
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("保存") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { tagEditApp = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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
        AnimatedContent(
            targetState = favorites.isEmptyDirect(),
            label = "favorites",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            EmptyState(
                icon = Icons.Filled.Favorite,
                title = when {
                    favoritesRaw.isEmptyDirect() -> "还没收藏"
                    selectedGroup != null ->
                        "「${selectedGroup.name}」组还是空的"
                    groupFilter == "" -> "没有未分组的收藏"
                    else -> "这个筛选下还没有 App"
                },
                subtitle = when {
                    favoritesRaw.isEmptyDirect() ->
                        "在 App 详情页点爱心，就能把喜欢的 App 收在这里。"
                    selectedGroup != null ->
                        "在任意收藏下面点「移动分组」，" +
                            "就能把 App 放进这个组；" +
                            "也可以点上面「全部」看所有收藏。"
                    else ->
                        "点上面的「全部」看所有收藏，或换个分组/标签。"
                },
            )
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding16,
                verticalArrangement = PageSpacedBy10,
            ) {
                items(shownFavorites, key = { it.listKey }, contentType = { "app" }) { app ->
                    Column(modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec)) {
                        AppRow(
                            app = app,
                            favorite = app.id in state.favorites,
                            compareSelected = app.id in state.compareIds,
                            onToggleCompare = { state.toggleCompare(app) },
                            installed = state.installed(app),
                            download = state.downloads[app.id]
                                ?: DownloadState.Idle,
                            onClick = { onApp(app) },
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
                        )
                        FlowRow(
                            modifier = SharedFillMaxWidth
                                .then(SharedPaddingStart8Top4),
                            horizontalArrangement =
                                SpacedBy6,
                            verticalArrangement = SpacedBy8,
                        ) {
                            for (tag in state.tagsOf(app)) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected = tagFilter == tag,
                                    onClick = {
                                        tagFilter =
                                            if (tagFilter == tag) {
                                                null
                                            } else {
                                                tag
                                            }
                                    },
                                    label = { Text(tag) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, tagFilter == tag),
                                    shapes = appFilterChipShapes(),
                                )
                            }
                            TextButton(colors = appTextButtonColors(), onClick = {
                                tagEditText =
                                    state.tagsOf(app).joinDirect("，")
                                tagEditApp = app
                            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                                Text(
                                    if (state.tagsOf(app).isEmptyDirect()) {
                                        "打标签"
                                    } else {
                                        "改标签"
                                    },
                                )
                            }
                            val appGroup = state.groupOf(app)
                            if (appGroup != null) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected = groupFilter == appGroup.id,
                                    onClick = {
                                        groupFilter =
                                            if (groupFilter ==
                                                appGroup.id
                                            ) {
                                                null
                                            } else {
                                                appGroup.id
                                            }
                                        Haptics.tick()
                                    },
                                    label = { Text(appGroup.name) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.Folder,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .then(SharedSize16),
                                        )
                                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, groupFilter == appGroup.id),
                                    shapes = appFilterChipShapes(),
                                )
                            }
                            TextButton(colors = appTextButtonColors(), onClick = {
                                moveGroupApp = app
                            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("移动分组") }
                        }
                    }
                }
                if (favorites.size > 20) {
                    item(key = "favorites-toggle") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                favoritesExpanded = !favoritesExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                if (favoritesExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                                modifier = SharedSize18,
                            )
                            Spacer(SharedWidth6)
                            Text(
                                if (favoritesExpanded) {
                                    "收起，只看前二十个"
                                } else {
                                    "展开全部 ${favorites.size} 个"
                                },
                            )
                        }
                    }
                }
            }
        }
        }
    }
}


/** Export format: human-shareable JSON carrying id + name + package. */
/**
 * Export text: data-layer favorites JSON (carries the groups,
 * v1.3.0) with each app's tags injected, so one paste restores
 * favorites + groups and the tags stay readable in the text.
 */
private fun favoritesExportText(
    state: StoreState,
    context: android.content.Context,
): String {
    val root = JSONObject(
        com.tuxunopen.android.data.FavoritesStore
            .exportJson(context, state.apps),
    )
    val favorites = root.optJSONArray("favorites")
    if (favorites != null) {
        // Fail-safe (v10.43.0): scan cap at the
        // favorites ceiling; normal exports are
        // far under it, unchanged.
        val favScan = favorites.length()
            .coerceInDirect(0, 20_000)
        for (i in 0 until favScan) {
            val entry = favorites.optJSONObject(i) ?: continue
            val tags = state.favoriteTags[entry.optString("id")]
            if (!tags.isNullOrEmptyDirect()) {
                entry.put("tags", JSONArray(tags))
            }
        }
    }
    return root.toString(2)
}

private data class FavoritesImportResult(
    val ids: Set<String>,
    val unknown: Int,
    val entries: Int,
)

/**
 * Parse pasted favorites: our exported JSON ("id" fields), or a plain
 * list of app ids / package names separated by lines, commas or spaces.
 * Only ids that exist in the current catalog are returned.
 */
private fun parseFavoritesImport(
    raw: String,
    byId: Map<String, CatalogApp>,
    byPackage: Map<String, CatalogApp>,
): FavoritesImportResult {
    // Perf (v10.19.0): every import tap rebuilt an
    // id table and a package table over the whole
    // ~3000-app catalog before reading the pasted
    // entries. Both tables are the central caches
    // now (duplicate id/package still last-wins,
    // exactly like the old build); entries collect
    // once and dedupe inline. Found, unknown and
    // total counts are unchanged.
    val jsonIds = ArrayList<String>()
    for (captured in raw.importIdsDirect(maxParts = 10_000)) {
        val id = captured.trimDirect()
        if (id.isNotEmptyDirect()) jsonIds.add(id)
    }
    val entries: List<String> = if (jsonIds.isNotEmptyDirect()) {
        jsonIds
    } else {
        val out = ArrayList<String>()
        for (part in raw.splitImportDirect(maxParts = 10_000)) {
            val entry = part.trimDirect()
                .trimCharsDirect('-', '·', '•', '"', '\'')
            if (entry.isNotEmptyDirect()) out.add(entry)
        }
        out
    }
    val seen = HashSet<String>(entries.size * 2)
    val found = LinkedHashSet<String>(entries.size * 2)
    var unknown = 0
    var distinctCount = 0
    for (entry in entries) {
        if (!seen.add(entry)) continue
        distinctCount++
        val app = byId[entry] ?: byPackage[entry]
        if (app != null) found.add(app.id) else unknown++
    }
    return FavoritesImportResult(found, unknown, distinctCount)
}

// Perf (v10.15.0): the stats page's nine catalog
// pieces (header counts, makeup, source/category
// spreads, license family + ranking, author ranking,
// quality summary) and the catalog-health counts were
// remembered only inside their pages, so leaving and
// coming back recomputed all of them over the whole
// ~3000-app catalog -- the author ranking alone
// groups and sorts near-3000 authors. One file-local
// slot cache keyed by the catalog list's identity
// serves re-entry; it also expires with the day so
// the stale count keeps its meaning, and a catalog
// refresh swaps the list and rebuilds once. Same
// numbers, rankings and order. UI-thread callers
// only (composition).
private var statsPieceApps: List<CatalogApp>? = null
private var statsPieceDay = -1L
private val statsPieces = HashMap<String, Any?>()

private fun <T> statsPiece(
    apps: List<CatalogApp>,
    slot: String,
    build: () -> T,
): T {
    val day = System.currentTimeMillis() / 86_400_000L
    if (statsPieceApps !== apps || statsPieceDay != day) {
        statsPieceApps = apps
        statsPieceDay = day
        statsPieces.clear()
    }
    if (statsPieces.containsKey(slot)) {
        @Suppress("UNCHECKED_CAST")
        return statsPieces[slot] as T
    }
    val built = build()
    statsPieces[slot] = built
    return built
}

// Slim (v6.1.0): every stats header/distribution number in
// one holder, computed in a single catalog pass below.
private data class CatalogStatsCounts(
    val curated: Int,
    val auto: Int,
    val external: Int,
    val totalStars: Long,
    val screenshot: Int,
    val icon: Int,
    val avgSize: Long,
    val qualityBuckets: List<Pair<String, Int>>,
    val unscored: Int,
    val stale: Int,
    val sizeBuckets: List<Pair<String, Int>>,
    val unknownSize: Int,
    val sizedStats: Pair<Long, Long>?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatsScreen(state: StoreState, onBack: () -> Unit) {
    val apps = state.apps
    // Slim (v4.7.0): license/author rankings default to top 5.
    var licensesExpanded by rememberSaveableFalseState()
    var authorsExpanded by rememberSaveableFalseState()
    // Slim (v6.1.0): header/distribution numbers used to be
    // about fifteen separate remembers, each scanning the
    // whole catalog; one pass now computes them all.
    val statsCounts = remember(apps) {
        statsPiece(apps, "counts") {
        val mb = 1024L * 1024L
        var curated = 0
        var auto = 0
        var external = 0
        var stars = 0L
        var screenshot = 0
        var icon = 0
        var unscored = 0
        var stale = 0
        var unknownSize = 0
        val quality = IntArray(4)
        val sizes = IntArray(5)
        val sizedSizes = mutableListOfDirect<Long>()
        var sizedSum = 0L
        // Perf (v10.5.0): one shared now for the
        // stale count instead of a clock read per
        // app; same count.
        val statsNow = System.currentTimeMillis()
        for (app in apps) {
            if (app.origin == "curated") curated++
            if (app.origin == "auto" && !app.isExternal) auto++
            if (app.isExternal) external++
            stars += app.stars ?: 0L
            if (app.screenshots.isNotEmptyDirect()) screenshot++
            if (!app.iconUrl.isNullOrBlankDirect()) icon++
            when {
                app.quality >= 80 -> quality[0]++
                app.quality in 60..79 -> quality[1]++
                app.quality in 40..59 -> quality[2]++
                app.quality in 0..39 -> quality[3]++
                else -> unscored++
            }
            if (isStale(app, statsNow)) stale++
            when {
                app.apkSize <= 0 -> unknownSize++
                app.apkSize < 5 * mb -> sizes[0]++
                app.apkSize < 20 * mb -> sizes[1]++
                app.apkSize < 50 * mb -> sizes[2]++
                app.apkSize < 100 * mb -> sizes[3]++
                else -> sizes[4]++
            }
            if (app.apkSize > 0) {
                sizedSizes.add(app.apkSize)
                sizedSum += app.apkSize
            }
        }
        sizedSizes.sortDirect()
        CatalogStatsCounts(
            curated = curated,
            auto = auto,
            external = external,
            totalStars = stars,
            screenshot = screenshot,
            icon = icon,
            avgSize = if (sizedSizes.isEmptyDirect()) {
                0L
            } else {
                sizedSum / sizedSizes.size
            },
            qualityBuckets = listOfDirect(
                "优秀（80–100）" to quality[0],
                "良好（60–79）" to quality[1],
                "一般（40–59）" to quality[2],
                "待提升（0–39）" to quality[3],
            ),
            unscored = unscored,
            stale = stale,
            sizeBuckets = listOfDirect(
                "小巧（5 MB 以内）" to sizes[0],
                "轻量（5–20 MB）" to sizes[1],
                "中等（20–50 MB）" to sizes[2],
                "偏大（50–100 MB）" to sizes[3],
                "大块头（100 MB 以上）" to sizes[4],
            ),
            unknownSize = unknownSize,
            sizedStats = if (sizedSizes.isEmptyDirect()) {
                null
            } else {
                sizedSizes[sizedSizes.size / 2] to sizedSum
            },
        )
        }
    }
    val curatedCount = statsCounts.curated
    val autoCount = statsCounts.auto
    val externalCount = statsCounts.external
    val totalStars = statsCounts.totalStars
    val screenshotCount = statsCounts.screenshot
    val iconCount = statsCounts.icon
    val avgSize = statsCounts.avgSize
    val qualityBuckets = statsCounts.qualityBuckets
    val unscoredCount = statsCounts.unscored
    val staleCount = statsCounts.stale
    val sizeBuckets = statsCounts.sizeBuckets
    val unknownSizeCount = statsCounts.unknownSize
    val sizedStats = statsCounts.sizedStats
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("商店统计", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            GroupCard {
                Column(modifier = SharedPadding18) {
                    Text(
                        "共收录 ${apps.size} 个 App",
                        style = sharedTextStyle(3, FontWeight.Bold),
                    )
                    Spacer(SharedHeight6)
                    Text(
                        "人工精选 $curatedCount 个 · " +
                            "自动发现 $autoCount 个 · " +
                            "官方外链 $externalCount 个",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (totalStars > 0) {
                        Text(
                            "这些项目在 GitHub 上一共被点了 " +
                                com.tuxunopen.android.data
                                    .formatStars(totalStars) + " 颗星",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    Text(
                        "有官方截图的 $screenshotCount 个，" +
                            "有官方图标的 $iconCount 个",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    if (avgSize > 0) {
                        Text(
                            "平均安装包 " + com.tuxunopen.android.data
                                .formatSize(avgSize),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            // Download-record analysis (v1.2.0): real local
            // records only (the store keeps the newest 50),
            // sizes estimated from the current catalog and
            // labelled as an estimate.
            SectionTitle("下载记录分析")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    val recordsContext = LocalContext.current
                    val records = remember(apps) {
                        DownloadRecords.list(recordsContext)
                    }
                    if (records.isEmptyDirect()) {
                        Text(
                            "还没下载记录。在商店里下过 App 之后，" +
                                "这里会分析成功率、常下哪些、" +
                                "最近哪天下的多。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else {
                        // Slim (v6.3.0): header counts were
                        // four remembers each rescanning the
                        // records; one remembered pass now
                        // computes them all.
                        val now = System.currentTimeMillis()
                        val recordCounts = remember(records) {
                            var ok = 0
                            var recent7 = 0
                            var recent30 = 0
                            val seenApps = HashSet<String>()
                            for (record in records) {
                                if (record.ok) ok++
                                seenApps.add(record.appId)
                                val age = now - record.timeMillis
                                if (age < 7L * 86_400_000L) {
                                    recent7++
                                }
                                if (age < 30L * 86_400_000L) {
                                    recent30++
                                }
                            }
                            DownloadRecordCounts(
                                ok = ok,
                                distinctApps = seenApps.size,
                                last7 = recent7,
                                last30 = recent30,
                            )
                        }
                        val okCount = recordCounts.ok
                        val failCount = records.size - okCount
                        val distinctApps =
                            recordCounts.distinctApps
                        val last7 = recordCounts.last7
                        val last30 = recordCounts.last30
                        Text(
                            "最近 ${records.size} 条下载记录里，" +
                                "成功 $okCount 次、失败 $failCount 次，" +
                                "涉及 $distinctApps 个 App。",
                            style = sharedTextStyle(1, FontWeight.SemiBold),
                        )
                        Spacer(SharedHeight6)
                        StatRow("下载成功", okCount, records.size)
                        StatRow("下载失败", failCount, records.size)
                        Text(
                            "最近 7 天下了 $last7 次，" +
                                "最近 30 天下了 $last30 次。" +
                                "记录只保留最近 50 条，更早的" +
                                "不在分析里。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        val estimatedBytes =
                            remember(records, apps) {
                                // Perf (v10.33.0): re-entry
                                // cache; same estimate.
                                estimatedBytesCached(
                                    records, apps,
                                ) ?: run {
                                // Perf (v10.15.0): a
                                // whole-catalog size table
                                // was built to price at
                                // most 50 records; the
                                // central id index answers
                                // directly (later duplicate
                                // id wins, as the table
                                // did). Same estimate.
                                val byId = state.appsById()
                                var bytes = 0L
                                for (record in records) {
                                    if (record.ok) {
                                        bytes +=
                                            byId[record.appId]
                                                ?.apkSize ?: 0L
                                    }
                                }
                                estimatedBytesStore(
                                    records, apps, bytes,
                                )
                                bytes
                                }
                            }
                        if (estimatedBytes > 0) {
                            Spacer(SharedHeight6)
                            Text(
                                "成功下载的安装包按现在目录里的" +
                                    "大小估算，一共约 " +
                                    com.tuxunopen.android.data
                                        .formatSize(estimatedBytes) +
                                    "（当时下的版本大小可能不同，" +
                                    "这是估算）。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        // Slim (v5.9.0): cached on the
                        // records; download ticks no longer
                        // re-group everything each recompose.
                        val topApps = remember(records) {
                            // Perf (v10.33.0): re-entry
                            // cache; same rows, same order.
                            topAppsCached(records) ?: run {
                            val built = countDesc(
                                records, 5,
                            ) { it.appName }
                            topAppsStore(records, built)
                            built
                            }
                        }
                        if (topApps.isNotEmptyDirect()) {
                            Spacer(SharedHeight10)
                            Text(
                                "下得最多的",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            for ((name, count) in topApps) {
                                StatRow(name, count, records.size)
                            }
                        }
                        val failNotes = remember(records) {
                            // Perf (v10.33.0): re-entry
                            // cache; same rows, same order.
                            failNotesCached(records) ?: run {
                            val built = countDesc(records, 3) {
                                if (!it.ok && it.note.isNotBlankDirect()) {
                                    it.note
                                } else {
                                    null
                                }
                            }
                            failNotesStore(records, built)
                            built
                            }
                        }
                        if (failNotes.isNotEmptyDirect()) {
                            Spacer(SharedHeight10)
                            Text(
                                "失败原因（出现最多的）",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            for ((note, count) in failNotes) {
                                Text(
                                    "· $note（$count 次）",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .error,
                                )
                            }
                        }
                        Spacer(SharedHeight12)
                        Text(
                            "最近 14 天每天下了几次",
                            style = sharedTextStyle(4, FontWeight.Bold),
                        )
                        Spacer(SharedHeight8)
                        // Slim (v6.3.0): fourteen count
                        // passes over the records became one
                        // bucketing pass (same day windows).
                        val perDay = remember(records) {
                            val dayMs = 86_400_000L
                            val todayStart =
                                now - now % dayMs
                            val windowStart =
                                todayStart - 13 * dayMs
                            val counts = IntArray(14)
                            for (record in records) {
                                val offset = record.timeMillis -
                                    windowStart
                                if (offset in 0 until
                                    14 * dayMs
                                ) {
                                    counts[
                                        (offset / dayMs).toInt()
                                    ]++
                                }
                            }
                            // Perf (v6.66.0): range +
                            // map copied; collect the
                            // 14 day rows directly.
                            run {
                                val out =
                                    ArrayList<Pair<Long, Int>>(14)
                                for (back in 13 downTo 0) {
                                    val start =
                                        todayStart - back * dayMs
                                    out.add(
                                        start to counts[13 - back],
                                    )
                                }
                                out
                            }
                        }
                        // Slim (v6.12.0): remembered.
                        val maxPerDay = remember(perDay) {
                            perDay.maxOfDirect { it.second }
                                .coerceAtLeastDirect(1)
                        }
                        Row(
                            modifier = SharedFillMaxWidth
                                .horizontalScrollWithScrollbar(),
                            horizontalArrangement =
                                SpacedBy8,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            for ((dayStart, count) in perDay) {
                                val frac =
                                    count.toFloat() / maxPerDay
                                val animated by animateFloatAsState(
                                    targetValue = frac,
                                    animationSpec = SharedFloatSpring,
                                    label = remember(dayStart) {
                                        "dl-day-$dayStart"
                                    },
                                )
                                Column(
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        count.toString(),
                                        style = MaterialTheme
                                            .typography.labelMedium,
                                        fontWeight =
                                            FontWeight.SemiBold,
                                    )
                                    Spacer(SharedHeight4)
                                    Box(
                                        modifier = SharedWidth24
                                            .height(
                                                (8 + 72 * animated).dp,
                                            )
                                            .then(sharedClipModifier(
                                                MaterialTheme
                                                    .shapes.small))
                                            .then(sharedBackgroundModifier(
                                                if (count > 0) {
                                                    MaterialTheme
                                                        .colorScheme
                                                        .primary
                                                } else {
                                                    MaterialTheme
                                                        .colorScheme
                                                        .surfaceContainerHigh
                                                })),
                                    )
                                    Spacer(SharedHeight4)
                                    Text(
                                        formatMonthDay(dayStart),
                                        style = MaterialTheme
                                            .typography.labelSmall,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SectionTitle("收录构成")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    // Slim (v6.3.0): makeup counts and
                    // biggest/smallest/newest were six
                    // uncached full scans per recomposition;
                    // one remembered pass computes them all
                    // (ties keep the first app, as before).
                    val makeup = remember(apps) {
                        statsPiece(apps, "makeup") {
                        var curated = 0
                        var auto = 0
                        var external = 0
                        var biggestApp: CatalogApp? = null
                        var smallestApp: CatalogApp? = null
                        var newestApp: CatalogApp? = null
                        for (app in apps) {
                            if (app.origin == "curated") {
                                curated++
                            }
                            if (app.origin == "auto" &&
                                !app.isExternal
                            ) {
                                auto++
                            }
                            if (app.isExternal) external++
                            if (app.apkSize > 0) {
                                if (biggestApp == null ||
                                    app.apkSize >
                                    biggestApp.apkSize
                                ) {
                                    biggestApp = app
                                }
                                if (smallestApp == null ||
                                    app.apkSize <
                                    smallestApp.apkSize
                                ) {
                                    smallestApp = app
                                }
                            }
                            if (newestApp == null ||
                                (app.publishedAt ?: "") >
                                (newestApp.publishedAt ?: "")
                            ) {
                                newestApp = app
                            }
                        }
                        CatalogMakeupCounts(
                            curated = curated,
                            auto = auto,
                            external = external,
                            biggest = biggestApp,
                            smallest = smallestApp,
                            newest = newestApp,
                        )
                        }
                    }
                    StatRow(
                        "人工精选",
                        makeup.curated,
                        apps.size,
                    )
                    StatRow(
                        "自动发现",
                        makeup.auto,
                        apps.size,
                    )
                    StatRow(
                        "官方外链",
                        makeup.external,
                        apps.size,
                    )
                    val biggest = makeup.biggest
                    val smallest = makeup.smallest
                    val newest = makeup.newest
                    if (biggest != null) {
                        Text(
                            "最大的 App：" + biggest.name + "（" +
                                com.tuxunopen.android.data
                                    .formatSize(biggest.apkSize) + "）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    if (smallest != null) {
                        Text(
                            "最小的 App：" + smallest.name + "（" +
                                com.tuxunopen.android.data
                                    .formatSize(smallest.apkSize) + "）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    if (newest != null) {
                        Text(
                            "最近更新的 App：" + newest.name + "（" +
                                com.tuxunopen.android.data
                                    .formatAge(newest.publishedAt) + "）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            SectionTitle("收录趋势")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    val points = state.snapshotPoints
                    if (points.size < 2) {
                        Text(
                            "趋势从现在开始记：每次目录有变化就记一个点，" +
                                "攒够两个点就能看收录涨跌。现在共收录 " +
                                "${apps.size} 个 App。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else {
                        val first = points.firstDirect()
                        val last = points.lastDirect()
                        val delta = last.total - first.total
                        Text(
                            text = "从 ${first.total} 个到 ${last.total} 个" +
                                when {
                                    delta > 0 -> "，多了 $delta 个"
                                    delta < 0 -> "，少了 ${-delta} 个"
                                    else -> "，总数没变"
                                } +
                                "（本机记录 ${points.size} 个点）",
                            style = sharedTextStyle(1, FontWeight.SemiBold),
                        )
                        Spacer(SharedHeight12)
                        // Slim (v6.12.0): remembered.
                        val maxTotal = remember(points) {
                            points.maxOfDirect { it.total }
                                .coerceAtLeastDirect(1)
                        }
                        Row(
                            modifier = SharedFillMaxWidth
                                .horizontalScrollWithScrollbar(),
                            horizontalArrangement =
                                PageSpacedBy10,
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            for (point in points) {
                                val frac = point.total.toFloat() /
                                    maxTotal
                                val animated by animateFloatAsState(
                                    targetValue = frac,
                                    animationSpec = SharedFloatSpring,
                                    label = remember(
                                        point.timeMillis,
                                    ) {
                                        "trend-" + point.timeMillis
                                    },
                                )
                                Column(
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        point.total.toString(),
                                        style = MaterialTheme.typography
                                            .labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(SharedHeight4)
                                    Box(
                                        modifier = SharedWidth30
                                            .height(
                                                (24 + 96 * animated).dp,
                                            )
                                            .then(sharedClipModifier(
                                                MaterialTheme.shapes
                                                    .small))
                                            .then(sharedBackgroundModifier(
                                                MaterialTheme.colorScheme
                                                    .primary)),
                                    )
                                    Spacer(SharedHeight4)
                                    Text(
                                        formatMonthDay(
                                            point.timeMillis,
                                        ),
                                        style = MaterialTheme.typography
                                            .labelSmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SectionTitle("来源分布")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    val sourceSpread = remember(apps) {
                        statsPiece(apps, "source") {
                            countDesc(apps, Int.MAX_VALUE) {
                                it.sourceLabel
                            }
                        }
                    }
                    for ((label, count) in sourceSpread) {
                        StatRow(label, count, apps.size)
                    }
                }
            }
            SectionTitle("分类分布")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    val categorySpread = remember(apps) {
                        statsPiece(apps, "category") {
                            countDesc(apps, Int.MAX_VALUE) {
                                it.category
                            }
                        }
                    }
                    for ((label, count) in categorySpread) {
                        StatRow(label, count, apps.size)
                    }
                }
            }
            SectionTitle("许可证排行")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    // Slim (v6.0.0): cached single grouping;
                    // licenseFamily used to run three times
                    // per app on every recomposition.
                    val familyCounts = remember(apps) {
                        statsPiece(apps, "family") {
                        // Perf (v6.61.0): groupingBy +
                        // eachCount built extra tables;
                        // count in one pass. Same numbers.
                        val counts = HashMap<String, Int>()
                        for (app in apps) {
                            val family =
                                licenseFamily(app.license)
                            counts[family] =
                                (counts[family] ?: 0) + 1
                        }
                        counts
                        }
                    }
                    val permissive = familyCounts["宽松"] ?: 0
                    val copyleft = familyCounts["传染性"] ?: 0
                    val weakCopyleft =
                        familyCounts["弱传染性"] ?: 0
                    Text(
                        "宽松许可证 $permissive 个（随便用、" +
                            "保留声明就行）· 传染性 $copyleft 个" +
                            "（改了再分发也要开源）· " +
                            "弱传染性 $weakCopyleft 个。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight8)
                    // Perf (v6.41.0): one accumulating pass
                    // (count + first three names) instead
                    // of groupBy building every group list.
                    // First-appearance order feeds the same
                    // stable sort, so ranking and
                    // representatives are unchanged.
                    val licenseGroups = remember(apps) {
                        statsPiece(apps, "licenses") {
                        val order = ArrayList<String>()
                        val counts = HashMap<String, Int>()
                        val reps =
                            HashMap<String, ArrayList<String>>()
                        for (app in apps) {
                            val key = app.licenseName
                            if (key !in counts) {
                                order.add(key)
                                reps[key] = ArrayList(3)
                            }
                            counts[key] = (counts[key] ?: 0) + 1
                            val names = reps.getValue(key)
                            if (names.size < 3) names.add(app.name)
                        }
                        // Perf (v6.61.0): map +
                        // sortedByDescending copied the
                        // ranking; build once, sort in
                        // place (stable). Same ranking.
                        val groups = ArrayList<GroupSummary>(
                            order.size,
                        )
                        for (key in order) {
                            groups.add(
                                GroupSummary(
                                    label = key,
                                    count = counts.getValue(key),
                                    stars = 0L,
                                    representatives =
                                        reps.getValue(key)
                                            .joinDirect("、"),
                                ),
                            )
                        }
                        groups.sortByIntDescendingDirect { it.count }
                        groups
                        }
                    }
                    // Perf (v6.51.0): take(5) copied on
                    // every recomposition; cache it.
                    val shownLicenses = remember(
                        licenseGroups, licensesExpanded,
                    ) {
                        if (licensesExpanded) licenseGroups
                        else licenseGroups.takeCachedDirect(5)
                    }
                    for (summary in shownLicenses) {
                        StatRow(
                            summary.label, summary.count, apps.size,
                        )
                        Text(
                            "代表：" + summary.representatives,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = SharedPaddingBottom6,
                        )
                    }
                    // Slim (v6.10.0): tail sum recomputed on
                    // every recomposition; remembered now.
                    val otherLicenses = remember(
                        licenseGroups, licensesExpanded,
                    ) {
                        if (licensesExpanded) {
                            0
                        } else {
                            // Perf (v6.51.0): drop(5)
                            // copied the tail; sum by
                            // index instead. Same number.
                            var tail = 0
                            for (i in 5 until
                                licenseGroups.size) {
                                tail += licenseGroups[i].count
                            }
                            tail
                        }
                    }
                    if (otherLicenses > 0) {
                        StatRow("其他许可证", otherLicenses, apps.size)
                    }
                    if (licenseGroups.size > 5) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                licensesExpanded = !licensesExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (licensesExpanded) {
                                    "收起，只看前五种"
                                } else {
                                    "展开全部 ${licenseGroups.size} 种许可证"
                                },
                            )
                            Icon(
                                if (licensesExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
            SectionTitle("作者排行")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    // Perf (v6.41.0): one accumulating pass
                    // (count + stars + first three names)
                    // instead of filter+groupBy lists plus
                    // a star re-sum per author. Same
                    // first-appearance order into the same
                    // stable ranking sort.
                    val authorGroups = remember(apps) {
                        statsPiece(apps, "authors") {
                        val order = ArrayList<String>()
                        val counts = HashMap<String, Int>()
                        val starSums = HashMap<String, Long>()
                        val reps =
                            HashMap<String, ArrayList<String>>()
                        for (app in apps) {
                            if (app.author.isBlankDirect()) continue
                            val key = app.author
                            if (key !in counts) {
                                order.add(key)
                                reps[key] = ArrayList(3)
                            }
                            counts[key] = (counts[key] ?: 0) + 1
                            starSums[key] = (starSums[key] ?: 0L) +
                                (app.stars ?: 0L)
                            val names = reps.getValue(key)
                            if (names.size < 3) names.add(app.name)
                        }
                        // Perf (v6.61.0): map + sortedWith
                        // copied the ranking; build once,
                        // sort in place (stable).
                        val groups = ArrayList<GroupSummary>(
                            order.size,
                        )
                        for (key in order) {
                            groups.add(
                                GroupSummary(
                                    label = key,
                                    count = counts.getValue(key),
                                    stars = starSums[key] ?: 0L,
                                    representatives =
                                        reps.getValue(key)
                                            .joinDirect("、"),
                                ),
                            )
                        }
                        groups.sortWithDirect(
                            groupSummaryComparator,
                        )
                        groups
                        }
                    }
                    Text(
                        "共 ${authorGroups.size} 位作者/团队。" +
                            if (authorGroups.isNotEmptyDirect()) {
                                "收录最多的是 " +
                                    authorGroups.firstDirect().label + "（" +
                                    authorGroups.firstDirect().count +
                                    " 个）。"
                            } else {
                                ""
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight8)
                    val shownAuthors = remember(
                        authorGroups, authorsExpanded,
                    ) {
                        if (authorsExpanded) authorGroups
                        else authorGroups.takeCachedDirect(5)
                    }
                    // Perf (v6.41.0): stars and representative
                    // names ride along in the summary; no
                    // per-row re-sum or take(3) copy.
                    for (summary in shownAuthors) {
                        StatRow(
                            summary.label, summary.count, apps.size,
                        )
                        val authorStars = summary.stars
                        Text(
                            summary.representatives +
                                if (authorStars > 0) {
                                    " · 共 ★ " + com.tuxunopen.android
                                        .data.formatStars(authorStars)
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = SharedPaddingBottom6,
                        )
                    }
                    val otherAuthors = remember(
                        authorGroups, authorsExpanded,
                    ) {
                        if (authorsExpanded) {
                            0
                        } else {
                            var tail = 0
                            for (i in 5 until
                                authorGroups.size) {
                                tail += authorGroups[i].count
                            }
                            tail
                        }
                    }
                    if (otherAuthors > 0) {
                        StatRow("其他作者", otherAuthors, apps.size)
                    }
                    if (authorGroups.size > 5) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                authorsExpanded = !authorsExpanded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (authorsExpanded) {
                                    "收起，只看前五位"
                                } else {
                                    "展开全部 ${authorGroups.size} 位作者"
                                },
                            )
                            Icon(
                                if (authorsExpanded) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                            )
                        }
                    }
                }
            }
            SectionTitle("质量分布")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    // Slim (v6.10.0): filter plus sum reran on
                    // every recomposition; remembered count and
                    // total now, average unchanged.
                    val (scoredCount, scoredTotal) =
                        remember(apps) {
                            statsPiece(apps, "scored") {
                            var count = 0
                            var total = 0
                            for (app in apps) {
                                if (app.quality >= 0) {
                                    count++
                                    total += app.quality
                                }
                            }
                            count to total
                            }
                        }
                    if (scoredCount == 0) {
                        Text(
                            "目录还没给 App 打质量分，" +
                                "下次目录更新后这里会有分布。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else {
                        Text(
                            "平均质量分 " +
                                (scoredTotal / scoredCount) +
                                " 分（已评分 ${scoredCount} 个）。" +
                                "看的是资料齐不齐：" +
                                "图标、截图、权限、版本历史、" +
                                "校验值和介绍。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight6)
                        for ((label, count) in qualityBuckets) {
                            StatRow(label, count, apps.size)
                        }
                        if (unscoredCount > 0) {
                            StatRow(
                                "还没评分", unscoredCount, apps.size,
                            )
                        }
                        Spacer(SharedHeight6)
                        Text(
                            "其中 $staleCount 个超过一年没发新版，" +
                                "卡片和详情里会标「久未更新」。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            SectionTitle("安装包大小分布")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    for ((label, count) in sizeBuckets) {
                        StatRow(label, count, apps.size)
                    }
                    if (unknownSizeCount > 0) {
                        StatRow(
                            "大小未知", unknownSizeCount, apps.size,
                        )
                    }
                    if (sizedStats != null) {
                        Spacer(SharedHeight6)
                        Text(
                            "一半的 App 不超过 " +
                                com.tuxunopen.android.data.formatSize(
                                    sizedStats.first,
                                ) + "，全部加起来 " +
                                com.tuxunopen.android.data.formatSize(
                                    sizedStats.second,
                                ) + "。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(SharedHeight24)
        }
    }
}

/** Plain family for an SPDX id: 宽松 / 弱传染性 / 传染性 / 其他. */
internal fun licenseFamily(spdx: String): String {
    val id = spdx.uppercaseDirect()
    return when {
        id.startsWithDirect("AGPL") || id.startsWithDirect("GPL") -> "传染性"
        id.startsWithDirect("LGPL") || id.startsWithDirect("MPL") ||
            id.startsWithDirect("EPL") || id.startsWithDirect("EUPL") ->
            "弱传染性"
        id.startsWithDirect("MIT") || id.startsWithDirect("APACHE") ||
            id.startsWithDirect("BSD") || id.startsWithDirect("ISC") ||
            id.startsWithDirect("ZLIB") || id.startsWithDirect("UNLICENSE") ||
            id.startsWithDirect("CC0") -> "宽松"
        else -> "其他"
    }
}

@Composable
private fun StatRow(label: String, count: Int, total: Int) {
    val fraction = if (total > 0) count.toFloat() / total else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = SharedFloatSpring,
        label = remember(label) { "stat-bar-$label" },
    )
    Column(modifier = Modifier.padding(vertical = 5.dp)) {
        Row(
            modifier = SharedFillMaxWidth,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(SharedWidth10)
            Text(
                "$count 个 · ${(fraction * 100).toInt()}%",
                style = sharedTextStyle(1, FontWeight.SemiBold),
            )
        }
        Spacer(SharedHeight4)
        androidx.compose.material3.LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = SharedFillMaxWidthHeight8
                .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LicensesScreen(state: StoreState, onBack: () -> Unit) {
    // Slim (v4.6.0): only licenses actually in the catalog show
    // by default (most-used first); the other common ones fold
    // behind a toggle instead of twenty-plus full cards.
    // Counts are cached instead of recounting per card.
    // Perf (v6.61.0): groupingBy + eachCount, keys
    // sortedWith, filter against a list and present +
    // others each built extra lists; count in one pass,
    // sort in place, check a set, join directly. Same
    // licenses, counts and order.
    // Perf (v10.12.0): central license counts; the
    // licenses page recounted the whole catalog on
    // every entry. Same counts.
    val counts = state.licenseCounts()
    val present = remember(counts) {
        val keys = ArrayList(counts.keys)
        keys.sortWithDirect(
            compareByDescending<String> { counts[it] ?: 0 }
                .thenBy { it },
        )
        keys
    }
    val others = remember(present) {
        val presentSet = HashSet(present)
        val rest = ArrayList<String>()
        for (spdx in KNOWN_SPDX) {
            if (spdx !in presentSet) rest.add(spdx)
        }
        rest
    }
    var showOthers by rememberFalseState()
    val shown = remember(present, others, showOthers) {
        if (showOthers) {
            val all = ArrayList<String>(
                present.size + others.size,
            )
            all.addAll(present)
            all.addAll(others)
            all
        } else {
            present
        }
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("许可证说明", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            Text(
                "TuxunOpen 只在店内提供 OSI 认可的开源许可证 App；" +
                    "许可证不允许的只给官方外链。下面每种都用大白话讲清：" +
                    "能干啥、必须干啥、不能干啥。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (spdx in shown) {
                val count = counts[spdx] ?: 0
                GroupCard {
                    Column(modifier = SharedPadding18) {
                        Text(
                            com.tuxunopen.android.data.licenseFullName(spdx),
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Text(
                            spdx + if (count > 0) " · 目录里 $count 个 App" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(SharedHeight6)
                        Text(
                            licenseExplanation(spdx),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            if (others.isNotEmptyDirect()) {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        showOthers = !showOthers
                        Haptics.tick()
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Text(
                        if (showOthers) {
                            "收起其他许可证"
                        } else {
                            "展开其他 ${others.size} 种常见许可证"
                        },
                    )
                }
            }
            Spacer(SharedHeight24)
        }
    }
}

private data class DownloadRecordCounts(
    val ok: Int,
    val distinctApps: Int,
    val last7: Int,
    val last30: Int,
)

private data class CatalogMakeupCounts(
    val curated: Int,
    val auto: Int,
    val external: Int,
    val biggest: CatalogApp?,
    val smallest: CatalogApp?,
    val newest: CatalogApp?,
)

private data class CatalogHealthCounts(
    val withIcon: Int,
    val withShots: Int,
    val withPerms: Int,
    val withSize: Int,
    val withDigest: Int,
    val withStars: Int,
    val withHistory: Int,
    val inStoreCount: Int,
    val iconGap: List<CatalogApp>,
    val shotsGap: List<CatalogApp>,
    val permsGap: List<CatalogApp>,
)

/**
 * Catalog health (v0.8.0): how complete the directory data is —
 * icon / screenshot / permission coverage bars up top, then the
 * actual gap lists; tapping a gap row opens that app's detail.
 * "缺权限" means the catalog has no permission list recorded for
 * it (it may truly need none, or the crawler has not captured
 * it yet) — the copy says so instead of pretending certainty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogHealthScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val apps = state.apps
    val total = apps.size
    // Slim (v6.2.0): coverage counts and gap lists were
    // eleven remembers each rescanning the directory; one
    // remembered pass computes them all (gap order kept).
    val health = remember(apps) {
        statsPiece(apps, "health") {
        var icon = 0
        var shots = 0
        var perms = 0
        var size = 0
        var digest = 0
        var stars = 0
        var history = 0
        var inStoreTotal = 0
        val iconGapList = mutableListOfDirect<CatalogApp>()
        val shotsGapList = mutableListOfDirect<CatalogApp>()
        val permsGapList = mutableListOfDirect<CatalogApp>()
        for (app in apps) {
            if (app.iconUrl.isNullOrBlankDirect()) {
                iconGapList += app
            } else {
                icon++
            }
            if (app.screenshots.isEmptyDirect()) {
                shotsGapList += app
            } else {
                shots++
            }
            if (app.permissions.isEmptyDirect()) {
                permsGapList += app
            } else {
                perms++
            }
            if (!app.isExternal) {
                inStoreTotal++
                if (app.apkSize > 0) size++
                if (!app.digest.isNullOrBlankDirect()) digest++
            }
            if (app.stars != null) stars++
            if (app.history.isNotEmptyDirect()) history++
        }
        CatalogHealthCounts(
            icon, shots, perms, size, digest, stars, history,
            inStoreTotal,
            iconGapList, shotsGapList, permsGapList,
        )
        }
    }
    val withIcon = health.withIcon
    val withShots = health.withShots
    val withPerms = health.withPerms
    val withSize = health.withSize
    val withDigest = health.withDigest
    val withStars = health.withStars
    val withHistory = health.withHistory
    val iconGap = health.iconGap
    val shotsGap = health.shotsGap
    val permsGap = health.permsGap
    val inStoreCount = health.inStoreCount
    val score = if (total > 0) {
        ((withIcon + withShots + withPerms) * 100) / (total * 3)
    } else {
        0
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("目录健康度", onBack)
        Column(
            modifier = SharedFillMaxSize
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = PageSpacedBy10,
        ) {
            GroupCard {
                Column(modifier = SharedPadding18) {
                    Text(
                        "目录完整度 $score 分",
                        style = sharedTextStyle(3, FontWeight.Bold),
                    )
                    Spacer(SharedHeight4)
                    Text(
                        "共 $total 个 App。分数是图标、截图、权限" +
                            "三项覆盖率的平均，满分 100。" +
                            "缺口多半是作者官方没提供，" +
                            "或爬虫还没抓到，不影响下载安装。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(SharedHeight10)
                    StatRow("有官方图标", withIcon, total)
                    StatRow("有官方截图", withShots, total)
                    StatRow("有权限清单", withPerms, total)
                    StatRow("店内包有体积信息", withSize, inStoreCount)
                    StatRow("店内包有校验值", withDigest, inStoreCount)
                    StatRow("有星标数", withStars, total)
                    StatRow("有版本历史", withHistory, total)
                }
            }
            HealthGapSection(
                title = "缺图标",
                gap = iconGap,
                note = "这些 App 在列表里只能显示字母图块。",
                onApp = onApp,
            )
            HealthGapSection(
                title = "缺截图",
                gap = shotsGap,
                note = "详情页看不到长什么样，装之前只能看介绍。",
                onApp = onApp,
            )
            HealthGapSection(
                title = "缺权限清单",
                gap = permsGap,
                note = "目录里没记录它要哪些权限（可能真不要，" +
                    "也可能还没抓到）。装好后详情页会列出真实权限。",
                onApp = onApp,
            )
            Spacer(SharedHeight24)
        }
    }
}

@Composable
private fun HealthGapSection(
    title: String,
    gap: List<CatalogApp>,
    note: String,
    onApp: (CatalogApp) -> Unit,
) {
    var expanded by remember(title) { mutableStateOf(false) }
    SectionTitle("$title（${gap.size} 个）")
    if (gap.isEmptyDirect()) {
        GroupCard {
            Row(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH18V14),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(SharedWidth12)
                Text(
                    "这一项全齐了，没有缺口。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        return
    }
    Text(
        note,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = SharedPaddingHorizontal4,
    )
    val shown = if (expanded) gap else gap.takeCachedDirect(8)
    GroupCard {
        Column {
            for (app in shown) {
                Row(
                    modifier = SharedFillMaxWidth
                        .semantics(mergeDescendants = true) {
                            contentDescription = app.name + "，看详情"
                        }
                        .clickable(role = Role.Button) {
                            Haptics.tick()
                            onApp(app)
                        }
                        .then(SharedPaddingH16V10),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app, size = 40)
                    Spacer(SharedWidth12)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            app.name,
                            style = sharedTextStyle(4, FontWeight.SemiBold),
                        )
                        Text(
                            "${app.author} · ${app.category}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
    if (gap.size > 8) {
        OutlinedButton(
            colors = appOutlinedButtonColors(),
            onClick = {
                expanded = !expanded
                Haptics.tick()
            },
            shapes = appButtonShapes(),
            modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
            contentPadding = SharedButtonContentPadding,
        ) {
            Text(
                if (expanded) {
                    "收起，只看前 8 个"
                } else {
                    "展开全部 ${gap.size} 个"
                },
            )
        }
    }
}

/**
 * Settings backup (v0.8.0): export every known preference plus
 * favorites / tags / ignored updates as one JSON text (share or
 * copy), and import it back by pasting. Import merges favorites
 * and tags, and only overwrites settings fields actually present
 * in the backup, so an old backup cannot reset newer switches.
 */
@Composable
private fun SettingsBackupCard(state: StoreState) {
    val context = LocalContext.current
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    var showImport by rememberFalseState()
    var importText by rememberEmptyStringState()
    var importError by rememberNullState<String>()
    var feedback by rememberNullState<String>()
    GroupCard {
        Column(modifier = SharedPadding18) {
            Text(
                "设置备份",
                style = sharedTextStyle(0, FontWeight.Bold),
            )
            Spacer(SharedHeight4)
            Text(
                "把全部设置、收藏、标签、分组、保存的搜索和忽略的更新打包成" +
                    "一段文本。换手机或重装后粘贴回来就能恢复。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(SharedHeight12)
            FlowRow(
                horizontalArrangement = SpacedBy8,
                modifier = SharedFillMaxWidth,
                verticalArrangement = SpacedBy8,
            ) {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        val text = "TuxunOpen 设置备份。" +
                            "在 TuxunOpen「设置」里点「导入备份」，" +
                            "粘贴下面这段就能恢复：\n" +
                            settingsBackupText(state, context)
                        context.safeStartActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).applyDirect {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                },
                                "导出设置备份",
                            ),
                        )
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(SharedWidth8)
                    Text("导出备份")
                }
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = {
                        feedback = if (tryCopyText(
                                clipboard,
                                settingsBackupText(state, context),
                            )
                        ) {
                            "备份文本已复制，粘贴到别处保存。"
                        } else {
                            "复制失败，文本太长或剪贴板忙，改用分享。"
                        }
                        Haptics.tick()
                    },
                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("复制备份") }
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = {
                        importError = null
                        showImport = true
                    },
                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("导入备份") }
            }
            AnimatedVisibility(
visible = feedback != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                Text(
                    text = feedback ?: "",
                    style = sharedTextStyle(1, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.then(SharedPaddingTop10),
                )
            }
        }
    }
    if (showImport) {
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("导入设置备份") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        "把之前导出的备份文本粘贴进来。设置按备份" +
                            "恢复；收藏和标签是合并，不会删掉现有的。",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(SharedHeight10)
                    OutlinedTextField(
                        colors = appOutlinedTextFieldColors(),
                        value = importText,
                        onValueChange = {
                            // Paste cap (v9.8.0): same
                            // one-million-char ceiling.
                            importText = it.takeDirect(1_000_000)
                            importError = null
                        },
                        placeholder = { Text("粘贴导出的备份文本") },
                        minLines = 4,
                        maxLines = 8,
                        shape = MaterialTheme.shapes.large,
                        modifier = SharedFillMaxWidth,
                    )
                    TextButton(colors = appTextButtonColors(), onClick = {
                        val clip = clipboard.getText()?.text
                        if (clip.isNullOrBlankDirect()) {
                            importError =
                                "剪贴板里没有文字，先复制备份文本再来。"
                        } else if (clip.length > 1_000_000) {
                            importError =
                                "剪贴板里的内容太长了，不像导出的备份文本，先确认复制对了。"
                        } else {
                            importText = clip
                            importError = null
                        }
                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("从剪贴板粘贴") }
                    AnimatedVisibility(
visible = importError != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                        Text(
                            text = importError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        val result = applySettingsBackup(state, context, importText)
                        if (result == null) {
                            importError =
                                "没读到可导入的备份。确认粘贴的是" +
                                    "导出的那段文本。"
                        } else {
                            feedback = result
                            importText = ""
                            importError = null
                            showImport = false
                            Haptics.doubleClick()
                        }
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("导入") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { showImport = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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

private fun settingsBackupText(
    state: StoreState,
    context: android.content.Context,
): String {
    val s = state.settings
    val settings = JSONObject()
        .put("autoRefresh", s.autoRefresh)
        .put("wifiOnly", s.wifiOnly)
        .put("notifyDone", s.notifyDone)
        .put("saveLog", s.saveLog)
        .put("haptics", s.haptics)
        .put("dynamicColor", s.dynamicColor)
        .put("themeMode", s.themeMode)
        .put("downloadConcurrency", s.downloadConcurrency)
        .put("fontScaleLevel", state.fontScaleLevel)
        .put("autoInstall", state.autoInstall)
        .put("amoledDark", state.amoledDark)
        .put("updateNotify", state.updateNotify)
        .put("offlineMode", s.offlineMode)
        .put("downloadSpeedLimitKbps", s.downloadSpeedLimitKbps)
        .put("catalogSource", s.catalogSourceOption.id)
        .put("autoCleanAfterDownload", s.autoCleanAfterDownload)
        .put("offlineRetentionDays", s.offlineRetentionDays)
        .put("downloadRetryCount", s.downloadRetryCount)
        .put(
            "downloadRetryBackoffSeconds",
            s.downloadRetryBackoffSeconds,
        )
        .put("imagePreloadPolicy", s.imagePreloadPolicy)
        .put("imagePreloadCount", s.imagePreloadCount)
        .put("preloadScreenshots", s.preloadScreenshots)
        .put("notifyCatalogChanges", s.notifyCatalogChanges)
    val favorites = JSONArray()
    // Perf (v6.59.0): collect and sort in place
    // instead of a sorted() copy. Same export.
    for (id in ArrayList(state.favorites).applyDirect { sort() }) {
        favorites.put(id)
    }
    val tags = JSONObject()
    for ((id, list) in state.favoriteTags) {
        val arr = JSONArray()
        list.forEachDirect { arr.put(it) }
        tags.put(id, arr)
    }
    val ignored = JSONArray()
    for (id in ArrayList(state.ignoredUpdates).applyDirect { sort() }) {
        ignored.put(id)
    }
    val subscriptions = JSONArray()
    for (id in ArrayList(state.subscriptions).applyDirect { sort() }) {
        subscriptions.put(id)
    }
    return JSONObject()
        .put("app", "TuxunOpen")
        .put("type", "settings-backup")
        .put("version", 1)
        .put("settings", settings)
        .put("favorites", favorites)
        .put("favoriteTags", tags)
        .put("ignoredUpdates", ignored)
        .put("subscriptions", subscriptions)
        .put(
            "catalogSubscriptions",
            com.tuxunopen.android.data.CatalogSubscriptionStore
                .exportJsonArray(context),
        )
        .put(
            "favoriteGroups",
            com.tuxunopen.android.data.FavoriteGroups
                .exportJsonArray(context),
        )
        .put(
            "savedSearches",
            com.tuxunopen.android.data.SavedSearches
                .exportJsonArray(context),
        )
        .put(
            "personalNotes",
            com.tuxunopen.android.data.PersonalNotesStore
                .exportJsonArray(context),
        )
        .put(
            "homeSections",
            com.tuxunopen.android.data.HomeSectionsStore
                .exportJsonArray(context),
        )
        .put(
            "catalogChangeHistory",
            com.tuxunopen.android.data.CatalogSnapshotStore
                .exportHistoryJsonArray(context),
        )
        .put(
            "notificationInbox",
            com.tuxunopen.android.data.NotificationInboxStore
                .exportJsonArray(context),
        )
        .put(
            "batchSelection",
            JSONArray().alsoDirect { arr ->
                for (
                    id in ArrayList(state.batchSelection)
                        .applyDirect { sort() }
                ) {
                    arr.put(id)
                }
            },
        )
        .put(
            "batchOperation",
            com.tuxunopen.android.data.BatchOperationStore
                .exportJsonObject(context) ?: JSONObject.NULL,
        )
        .toString()
}

/** Returns a plain-words summary, or null when nothing parsed. */
private fun applySettingsBackup(
    state: StoreState,
    context: android.content.Context,
    raw: String,
): String? {
    val start = raw.indexOfDirect('{')
    val end = raw.lastIndexOfDirect('}')
    if (start < 0 || end <= start) return null
    val root = try {
        JSONObject(raw.substringDirect(start, end + 1))
    } catch (_: Exception) {
        return null
    }
    val type = root.optString("type")
    if (type.isNotEmptyDirect() && type != "settings-backup") return null
    var applied = 0
    val settings = root.optJSONObject("settings")
    if (settings != null) {
        val cur = state.settings
        fun bool(key: String, fallback: Boolean): Boolean =
            if (settings.has(key)) settings.optBoolean(key, fallback)
            else fallback
        state.updateSettings(
            cur.copy(
                autoRefresh = bool("autoRefresh", cur.autoRefresh),
                wifiOnly = bool("wifiOnly", cur.wifiOnly),
                notifyDone = bool("notifyDone", cur.notifyDone),
                saveLog = bool("saveLog", cur.saveLog),
                haptics = bool("haptics", cur.haptics),
                dynamicColor = bool("dynamicColor", cur.dynamicColor),
                themeMode = if (settings.has("themeMode")) {
                    settings.optInt("themeMode", cur.themeMode)
                        .coerceInDirect(0, 2)
                } else {
                    cur.themeMode
                },
                downloadConcurrency =
                    if (settings.has("downloadConcurrency")) {
                        settings.optInt(
                            "downloadConcurrency",
                            cur.downloadConcurrency,
                        ).coerceInDirect(1, 3)
                    } else {
                        cur.downloadConcurrency
                    },
                offlineMode = bool("offlineMode", cur.offlineMode),
                downloadSpeedLimitKbps =
                    if (settings.has("downloadSpeedLimitKbps")) {
                        settings.optInt(
                            "downloadSpeedLimitKbps",
                            cur.downloadSpeedLimitKbps,
                        ).coerceAtLeastDirect(0)
                    } else {
                        cur.downloadSpeedLimitKbps
                    },
                catalogSource = if (settings.has("catalogSource")) {
                    com.tuxunopen.android.data.CatalogSource
                        .fromId(settings.optString("catalogSource"))
                        .id
                } else {
                    cur.catalogSource
                },
                autoCleanAfterDownload = bool(
                    "autoCleanAfterDownload",
                    cur.autoCleanAfterDownload,
                ),
                offlineRetentionDays =
                    if (settings.has("offlineRetentionDays")) {
                        settings.optInt(
                            "offlineRetentionDays",
                            cur.offlineRetentionDays,
                        ).coerceAtLeastDirect(0)
                    } else {
                        cur.offlineRetentionDays
                    },
                downloadRetryCount =
                    if (settings.has("downloadRetryCount")) {
                        settings.optInt(
                            "downloadRetryCount",
                            cur.downloadRetryCount,
                        ).coerceInDirect(0, 5)
                    } else {
                        cur.downloadRetryCount
                    },
                downloadRetryBackoffSeconds =
                    if (settings.has("downloadRetryBackoffSeconds")) {
                        settings.optInt(
                            "downloadRetryBackoffSeconds",
                            cur.downloadRetryBackoffSeconds,
                        ).coerceInDirect(1, 30)
                    } else {
                        cur.downloadRetryBackoffSeconds
                    },
                imagePreloadPolicy =
                    if (settings.has("imagePreloadPolicy")) {
                        com.tuxunopen.android.data
                            .ImagePreloadPolicy.fromId(
                                settings.optString(
                                    "imagePreloadPolicy",
                                ),
                            ).id
                    } else {
                        cur.imagePreloadPolicy
                    },
                imagePreloadCount =
                    if (settings.has("imagePreloadCount")) {
                        settings.optInt(
                            "imagePreloadCount",
                            cur.imagePreloadCount,
                        ).coerceInDirect(0, 1000)
                    } else {
                        cur.imagePreloadCount
                    },
                preloadScreenshots = bool(
                    "preloadScreenshots", cur.preloadScreenshots,
                ),
                notifyCatalogChanges = bool(
                    "notifyCatalogChanges",
                    cur.notifyCatalogChanges,
                ),
            ),
        )
        if (settings.has("fontScaleLevel")) {
            state.updateFontScaleLevel(
                settings.optInt("fontScaleLevel", 0).coerceInDirect(0, 4),
            )
        }
        if (settings.has("autoInstall")) {
            state.updateAutoInstall(
                settings.optBoolean("autoInstall", false),
            )
        }
        if (settings.has("amoledDark")) {
            state.updateAmoledDark(
                settings.optBoolean("amoledDark", false),
            )
        }
        if (settings.has("updateNotify")) {
            state.updateUpdateNotify(
                settings.optBoolean("updateNotify", true),
            )
        }
        applied++
    }
    // Perf (v10.17.0): favorites, favorite groups
    // and personal notes share the central id
    // index's key set instead of building a fresh
    // catalog-sized set per backup import; every
    // reader only checks membership. Same ids,
    // hits and import counts unchanged.
    val knownIds: Set<String> by lazy {
        state.appsById().keys
    }
    var addedFavorites = 0
    val favorites = root.optJSONArray("favorites")
    if (favorites != null) {
        val known = knownIds
        // Perf (v6.58.0): map + filter + toSet was
        // three passes; fill the set directly. Same ids.
        val ids = LinkedHashSet<String>()
        // Fail-safe (v10.40.0): scan cap aligned
        // with the favorites ceiling; the data
        // layer importer already capped its ids.
        val favScan = favorites.length()
            .coerceInDirect(0, 20_000)
        for (i in 0 until favScan) {
            val id = favorites.optString(i)
            if (id in known) ids.add(id)
        }
        if (ids.isNotEmptyDirect()) {
            addedFavorites = state.importFavorites(ids)
            applied++
        }
    }
    val tags = root.optJSONObject("favoriteTags")
    if (tags != null) {
        val incoming = LinkedHashMap<String, List<String>>()
        val keys = tags.keys()
        // Fail-safe (v10.40.0): same caps the tag
        // store's own loader applies (10000 keys,
        // 100 scanned per app, blank/over-long
        // ids skipped); normal tags unchanged.
        var scannedKeys = 0
        while (keys.hasNext() && scannedKeys < 10_000) {
            scannedKeys++
            val id = keys.next()
            if (id.isBlankDirect() || id.length > 200) {
                continue
            }
            val arr = tags.optJSONArray(id) ?: continue
            // Perf (v6.59.0): direct list fill, same tags.
            val tagScan = arr.length()
                .coerceInDirect(0, 100)
            val tagList = ArrayList<String>(tagScan)
            for (i in 0 until tagScan) {
                tagList.add(arr.optString(i))
            }
            incoming[id] = tagList
        }
        if (incoming.isNotEmptyDirect()) {
            state.mergeFavoriteTags(incoming)
            applied++
        }
    }
    val ignored = root.optJSONArray("ignoredUpdates")
    if (ignored != null) {
        // Perf (v6.58.0): direct set fill, same ids.
        val ids = LinkedHashSet<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val ignoredScan = ignored.length()
            .coerceInDirect(0, 10_000)
        for (i in 0 until ignoredScan) {
            val id = ignored.optString(i)
            if (id.isNotBlankDirect()) ids.add(id)
        }
        if (ids.isNotEmptyDirect()) {
            state.setIgnored(state.ignoredUpdates + ids)
            applied++
        }
    }
    val subscriptions = root.optJSONArray("subscriptions")
    if (subscriptions != null) {
        // Perf (v6.58.0): direct list fill, same ids.
        val ids = ArrayList<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val subScan = subscriptions.length()
            .coerceInDirect(0, 10_000)
        for (i in 0 until subScan) {
            val id = subscriptions.optString(i)
            if (id.isNotBlankDirect()) ids.add(id)
        }
        if (ids.isNotEmptyDirect() &&
            state.mergeSubscriptions(ids) > 0
        ) {
            applied++
        }
    }
    val groups = com.tuxunopen.android.data.FavoriteGroups
        .parseJsonArray(root.optJSONArray("favoriteGroups"))
    var addedGroups = 0
    if (groups.isNotEmptyDirect()) {
        val result = com.tuxunopen.android.data.FavoriteGroups
            .mergeImported(
                context, groups, knownIds,
            )
        addedGroups = result.groupsAdded + result.groupsMerged
        state.refreshFavoriteGroups()
        applied++
    }
    val catalogSubs = com.tuxunopen.android.data
        .CatalogSubscriptionStore
        .parseJsonArray(root.optJSONArray("catalogSubscriptions"))
    var addedCatalogSubs = 0
    if (catalogSubs.isNotEmptyDirect()) {
        addedCatalogSubs = com.tuxunopen.android.data
            .CatalogSubscriptionStore
            .mergeImported(context, catalogSubs)
        state.refreshCatalogSubscriptions()
        applied++
    }
    val searches = com.tuxunopen.android.data.SavedSearches
        .parseJsonArray(root.optJSONArray("savedSearches"))
    var addedSearches = 0
    if (searches.isNotEmptyDirect()) {
        addedSearches = com.tuxunopen.android.data.SavedSearches
            .mergeImported(context, searches)
        state.refreshSavedSearches()
        applied++
    }
    val personalNotes = com.tuxunopen.android.data.PersonalNotesStore
        .parseJsonArray(root.optJSONArray("personalNotes"))
    var addedNotes = 0
    if (personalNotes.isNotEmptyDirect()) {
        val result = com.tuxunopen.android.data.PersonalNotesStore
            .mergeImported(
                context, personalNotes,
                // Catalog not loaded yet: keep everything
                // rather than dropping notes as "unknown".
                knownIds.takeIfDirect { it.isNotEmptyDirect() },
            )
        addedNotes = result.added + result.updated
        state.refreshRatingNotes()
        applied++
    }
    val homeSections = com.tuxunopen.android.data.HomeSectionsStore
        .parseJsonArray(root.optJSONArray("homeSections"))
    if (homeSections.isNotEmptyDirect() &&
        com.tuxunopen.android.data.HomeSectionsStore
            .replaceAll(context, homeSections)
    ) {
        state.refreshHomeLayout()
        applied++
    }
    val changeHistory = com.tuxunopen.android.data
        .CatalogSnapshotStore
        .parseHistoryJsonArray(
            root.optJSONArray("catalogChangeHistory"),
        )
    if (changeHistory.isNotEmptyDirect()) {
        com.tuxunopen.android.data.CatalogSnapshotStore
            .mergeImportedHistory(context, changeHistory)
        state.refreshChangeHistory()
        applied++
    }
    val inboxEntries = com.tuxunopen.android.data
        .NotificationInboxStore.parseJsonArray(
            root.optJSONArray("notificationInbox"),
        )
    var addedInbox = 0
    if (inboxEntries.isNotEmptyDirect()) {
        addedInbox = com.tuxunopen.android.data
            .NotificationInboxStore
            .mergeImported(context, inboxEntries)
        state.refreshInbox()
        applied++
    }
    var addedBatchSelection = 0
    val batchSelection = root.optJSONArray("batchSelection")
    if (batchSelection != null) {
        // Perf (v6.58.0): direct set fill, same ids.
        val ids = LinkedHashSet<String>()
        // Fail-safe (v10.40.0): scan cap, as above.
        val batchScan = batchSelection.length()
            .coerceInDirect(0, 10_000)
        for (i in 0 until batchScan) {
            val id = batchSelection.optString(i)
            if (id.isNotBlankDirect()) ids.add(id)
        }
        if (ids.isNotEmptyDirect()) {
            val before = state.batchSelection.size
            state.selectBatchAll(ids)
            addedBatchSelection =
                (state.batchSelection.size - before)
                    .coerceAtLeastDirect(0)
            applied++
        }
    }
    val batchOperation = com.tuxunopen.android.data
        .BatchOperationStore.parseJsonObject(
            root.optJSONObject("batchOperation"),
        )
    var batchOperationApplied = false
    if (batchOperation != null) {
        batchOperationApplied = com.tuxunopen.android.data
            .BatchOperationStore
            .mergeImported(context, batchOperation)
        if (batchOperationApplied) {
            state.refreshBatch()
            applied++
        }
    }
    if (applied == 0) return null
    return "备份导入完成：设置已恢复" +
        (if (addedGroups > 0) "，合并了 $addedGroups 个收藏分组" else "") +
        (if (addedCatalogSubs > 0) {
            "，新增 $addedCatalogSubs 个分类/作者订阅"
        } else {
            ""
        }) +
        (if (addedSearches > 0) {
            "，新增 $addedSearches 个保存的搜索"
        } else {
            ""
        }) +
        (if (addedNotes > 0) {
            "，合并了 $addedNotes 条评分笔记"
        } else {
            ""
        }) +
        (if (addedInbox > 0) {
            "，新增 $addedInbox 条通知"
        } else {
            ""
        }) +
        (if (addedBatchSelection > 0) {
            "，恢复了 $addedBatchSelection 个批量勾选"
        } else {
            ""
        }) +
        (if (batchOperationApplied) {
            "，批量操作记录已恢复"
        } else {
            ""
        }) +
        if (addedFavorites > 0) {
            "，新增 $addedFavorites 个收藏。"
        } else {
            "。"
        }
}

// Perf (v10.25.0): re-entry caches for the
// download queue and installed list, keyed by
// source identities (progress/install changes
// swap them). Same rows, order and numbers.
// UI-thread callers only (composition).
private var queueAppsSource: List<CatalogApp>? = null
private var queueDownloadsSource:
    Map<String, DownloadState>? = null
private var queueEntriesCache:
    List<Pair<CatalogApp, DownloadState>>? = null
private var installedPairsSource:
    List<Pair<CatalogApp,
        com.tuxunopen.android.data.InstalledInfo>>? =
    null
private var installedIgnoredSource: Set<String>? = null
private var installedTripleCache:
    Triple<List<CatalogApp>, Long, Int>? = null

private fun queueEntriesCached(
    state: StoreState,
): List<Pair<CatalogApp, DownloadState>>? {
    val cached = queueEntriesCache
    return if (cached != null &&
        queueAppsSource === state.apps &&
        queueDownloadsSource === state.downloads
    ) {
        cached
    } else {
        null
    }
}

private fun queueEntriesStore(
    state: StoreState,
    built: List<Pair<CatalogApp, DownloadState>>,
) {
    queueAppsSource = state.apps
    queueDownloadsSource = state.downloads
    queueEntriesCache = built
}

private fun installedTripleCached(
    state: StoreState,
): Triple<List<CatalogApp>, Long, Int>? {
    val cached = installedTripleCache
    return if (cached != null &&
        installedPairsSource === state.installedPairs() &&
        installedIgnoredSource === state.ignoredUpdates
    ) {
        cached
    } else {
        null
    }
}

private fun installedTripleStore(
    state: StoreState,
    built: Triple<List<CatalogApp>, Long, Int>,
) {
    installedPairsSource = state.installedPairs()
    installedIgnoredSource = state.ignoredUpdates
    installedTripleCache = built
}

// Perf (v10.33.0): re-entry identity caches for the
// favorites tag/group indexes, the download-record
// analysis and the batch-uninstall targets. Sources
// are replaced wholesale on every change, so an
// identity hit always means the same inputs; lists,
// order, counts and text are identical. UI thread
// only, like the caches above.
private var tagIndexRawSource: List<CatalogApp>? = null
private var tagIndexTagsSource: Map<String, List<String>>? =
    null
private var tagIndexCache:
    Triple<List<String>, HashMap<String, Int>, Int>? = null
private var groupIndexRawSource: List<CatalogApp>? = null
private var groupIndexGroupsSource: Any? = null
private var groupIndexFavoritesSource: Set<String>? = null
private var groupIndexCache: Pair<Int, HashMap<String, Int>>? =
    null
private var estimatedRecordsSource: Any? = null
private var estimatedAppsSource: List<CatalogApp>? = null
private var estimatedBytesCache: Long? = null
private var topAppsSource: Any? = null
private var topAppsCache: List<Map.Entry<String, Int>>? = null
private var failNotesSource: Any? = null
private var failNotesCache: List<Map.Entry<String, Int>>? =
    null
private var recordsOkSource: Any? = null
private var recordsOkCache: Int? = null
private var batchInstalledSource: List<CatalogApp>? = null
private var batchSelectedSource: Set<String>? = null
private var batchTargetsCache: List<CatalogApp>? = null

private fun tagIndexCached(
    state: StoreState,
    raw: List<CatalogApp>,
): Triple<List<String>, HashMap<String, Int>, Int>? {
    val cached = tagIndexCache
    return if (cached != null &&
        tagIndexRawSource === raw &&
        tagIndexTagsSource === state.favoriteTags
    ) {
        cached
    } else {
        null
    }
}

private fun tagIndexStore(
    state: StoreState,
    raw: List<CatalogApp>,
    built: Triple<List<String>, HashMap<String, Int>, Int>,
) {
    tagIndexRawSource = raw
    tagIndexTagsSource = state.favoriteTags
    tagIndexCache = built
}

private fun groupIndexCached(
    state: StoreState,
    raw: List<CatalogApp>,
): Pair<Int, HashMap<String, Int>>? {
    val cached = groupIndexCache
    return if (cached != null &&
        groupIndexRawSource === raw &&
        groupIndexGroupsSource === state.favoriteGroups &&
        groupIndexFavoritesSource === state.favorites
    ) {
        cached
    } else {
        null
    }
}

private fun groupIndexStore(
    state: StoreState,
    raw: List<CatalogApp>,
    built: Pair<Int, HashMap<String, Int>>,
) {
    groupIndexRawSource = raw
    groupIndexGroupsSource = state.favoriteGroups
    groupIndexFavoritesSource = state.favorites
    groupIndexCache = built
}

private fun estimatedBytesCached(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
    apps: List<CatalogApp>,
): Long? {
    val cached = estimatedBytesCache
    return if (cached != null &&
        estimatedRecordsSource === records &&
        estimatedAppsSource === apps
    ) {
        cached
    } else {
        null
    }
}

private fun estimatedBytesStore(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
    apps: List<CatalogApp>,
    built: Long,
) {
    estimatedRecordsSource = records
    estimatedAppsSource = apps
    estimatedBytesCache = built
}

private fun topAppsCached(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
): List<Map.Entry<String, Int>>? {
    val cached = topAppsCache
    return if (cached != null && topAppsSource === records) {
        cached
    } else {
        null
    }
}

private fun topAppsStore(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
    built: List<Map.Entry<String, Int>>,
) {
    topAppsSource = records
    topAppsCache = built
}

private fun failNotesCached(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
): List<Map.Entry<String, Int>>? {
    val cached = failNotesCache
    return if (cached != null && failNotesSource === records) {
        cached
    } else {
        null
    }
}

private fun failNotesStore(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
    built: List<Map.Entry<String, Int>>,
) {
    failNotesSource = records
    failNotesCache = built
}

private fun recordsOkCached(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
): Int? {
    val cached = recordsOkCache
    return if (cached != null && recordsOkSource === records) {
        cached
    } else {
        null
    }
}

private fun recordsOkStore(
    records: List<com.tuxunopen.android.data.DownloadRecord>,
    built: Int,
) {
    recordsOkSource = records
    recordsOkCache = built
}

private fun batchTargetsCached(
    installed: List<CatalogApp>,
    selectedIds: Set<String>,
): List<CatalogApp>? {
    val cached = batchTargetsCache
    return if (cached != null &&
        batchInstalledSource === installed &&
        batchSelectedSource === selectedIds
    ) {
        cached
    } else {
        null
    }
}

private fun batchTargetsStore(
    installed: List<CatalogApp>,
    selectedIds: Set<String>,
    built: List<CatalogApp>,
) {
    batchInstalledSource = installed
    batchSelectedSource = selectedIds
    batchTargetsCache = built
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val groupSummaryComparator: Comparator<GroupSummary> =
    compareByDescending<GroupSummary> { it.count }
        .thenByDescending { it.stars }
