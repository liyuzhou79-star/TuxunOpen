@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.AppHealthCheck
import com.tuxunopen.android.data.AppHealthEntry
import com.tuxunopen.android.data.AppHealthSeverity
import com.tuxunopen.android.data.AppRecommendation
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CategoryBoard
import com.tuxunopen.android.data.CategoryRankingEntry
import com.tuxunopen.android.data.DownloadHistoryExport
import com.tuxunopen.android.data.DownloadRecords
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.DownloadTrafficStore
import com.tuxunopen.android.data.LocalRecommendationEngine
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.RecommendationSignals
import com.tuxunopen.android.data.TrafficNetworkKind
import com.tuxunopen.android.data.categoryBoard
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatTrafficSize
import kotlin.math.max
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.takeIfDirect
import com.tuxunopen.android.data.forEachIndexedDirect
import com.tuxunopen.android.data.substringDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.listOfDirect

/**
 * v1.6.0 UI: installed-app health check, local smart
 * recommendations, download traffic statistics with history
 * export, and the category depth page. All computation lives
 * in the data layer (AppHealthCheck /
 * LocalRecommendationEngine / DownloadTrafficStore /
 * DownloadHistoryExport / categoryBoard in V16Data.kt); this
 * file only renders and wires real state. Per-network traffic
 * is an estimate and is labeled with the data layer's own
 * ESTIMATE_NOTICE. Every page is one scrolling list, long
 * text wraps, and every control acts on real state.
 */

// ---------------------------------------------------------------------
// Shared bits
// ---------------------------------------------------------------------

/** One labeled horizontal bar (official M3 progress indicator). */
@Composable
private fun StatBar(label: String, valueText: String, fraction: Float) {
    Column(
        modifier = SharedFillMaxWidth
            .semantics(mergeDescendants = true) {
                contentDescription = label + "，" + valueText
            },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                valueText,
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(SharedHeight4)
        LinearProgressIndicator(
            progress = { fraction.coerceInDirect(0f, 1f) },
            modifier = SharedFillMaxWidthHeight8
                .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
                color = appLinearProgressColor(),
                trackColor = appLinearProgressTrackColor(),
                strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
        )
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding18) {
            Text(
                title,
                style = sharedTextStyle(0, FontWeight.Bold),
            )
            Spacer(SharedHeight6)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun shareText(
    context: android.content.Context,
    title: String,
    text: String,
) {
    context.safeStartActivity(
        Intent.createChooser(
            Intent(Intent.ACTION_SEND).applyDirect {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            },
            title,
        ),
    )
}

// ---------------------------------------------------------------------
// 应用健康体检 (installed-app health check)
// ---------------------------------------------------------------------

@Composable
fun AppHealthScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    var filter by rememberSaveableZeroIntState() // 0 全部 1 要处理 2 没问题
    // Slim (v5.7.0): every installed catalog app listed in
    // full; default to first 15, reset on filter change.
    var showAllHealth by remember(filter) {
        mutableStateOf(false)
    }
    var recheckTick by rememberZeroIntState()
    // Installed map comes from StoreState's live read; the
    // report itself is the data layer's AppHealthCheck.
    val report = remember(
        state.apps, state.installedTick, recheckTick,
    ) {
        // Perf (v10.14.0): installed map from the
        // central installed pairs instead of another
        // whole-catalog installed() sweep; the
        // report sorts by score/name/id, so map
        // order never showed. Same report.
        val installed = LinkedHashMap<String,
            com.tuxunopen.android.data.InstalledInfo>()
        for ((app, info) in state.installedPairs()) {
            installed[app.id] = info
        }
        AppHealthCheck.check(state.apps, installed)
    }
    val shown = remember(report, filter) {
        // Perf (v10.25.0): re-entry cache keyed
        // by report identity + filter; same rows.
        healthShownCached(report, filter) ?: run {
        val built = if (filter == 1 || filter == 2) {
            // Perf (v10.34.0): presized to the
            // report; the filtered list cannot
            // outgrow it. Same rows.
            val out = ArrayList<AppHealthEntry>(
                report.entries.size,
            )
            for (entry in report.entries) {
                if (entry.isHealthy == (filter == 2)) {
                    out.add(entry)
                }
            }
            out
        } else {
            report.entries
        }
        healthShownStore(report, filter, built)
        built
        }
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("应用健康体检", onBack)
        if (report.checkedCount == 0) {
            EmptyState(
                icon = Icons.Filled.HealthAndSafety,
                title = "还没有可体检的 App",
                subtitle = "体检只看目录里、并且已经装在这台手机上的 App。" +
                    "先去首页装一个，回来这里就能看报告。",
                actionLabel = "返回我的",
                onAction = onBack,
            )
            return@Column
        }
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "health-score") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(SharedWidth10)
                            Text(
                                "平均健康分 ${report.averageScore} / 100",
                                style = sharedTextStyle(3, FontWeight.Bold),
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(SharedHeight8)
                        Text(
                            report.verdict + "\n" +
                                "体检了 ${report.checkedCount} 个已装 App，" +
                                "共发现 ${report.issueCount} 项：" +
                                "有新版 ${report.updateCount} 个、" +
                                "可能停更 ${report.staleCount} 个、" +
                                "高风险权限 ${report.permissionRiskCount} 个、" +
                                "体积异常 ${report.oversizedCount} 个。" +
                                "已装安装包合计 " +
                                formatSize(report.totalInstalledBytes) +
                                "。体检时间 " +
                                formatDateTime(report.checkedAtMillis) +
                                "。查不到的数据不扣分，也不算问题。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Spacer(SharedHeight12)
                        Row(horizontalArrangement = PageSpacedBy10) {
                            Button(
                                colors = appButtonColors(),
                                onClick = {
                                    state.refreshInstalled()
                                    recheckTick++
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(), elevation = appButtonElevation(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("重新检查")
                            }
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = {
                                    shareText(
                                        context,
                                        "分享体检报告",
                                        report.toShareText(),
                                    )
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("分享报告")
                            }
                        }
                    }
                }
            }
            item(key = "health-filter") {
                FlowRow(
                    modifier = SharedFillMaxWidth,
                    horizontalArrangement = SpacedBy8,
                    verticalArrangement = SpacedBy8,
                ) {
                    val labels = listOfDirect(
                        "全部 ${report.checkedCount}",
                        "要处理 ${report.problemCount}",
                        "没问题 ${report.healthyCount}",
                    )
                    labels.forEachIndexedDirect { index, label ->
                        FilterChip(
                            colors = appFilterChipColors(),
                            selected = filter == index,
                            onClick = {
                                filter = index
                                Haptics.tick()
                            },
                            label = { Text(label) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, filter == index),
                            shapes = appFilterChipShapes(),
                        )
                    }
                }
            }
            if (shown.isEmptyDirect()) {
                item(key = "health-empty") {
                    EmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = if (filter == 1) {
                            "没有要处理的 App"
                        } else {
                            "这一类暂时是空的"
                        },
                        subtitle = if (filter == 1) {
                            "已装的目录 App 都没有查出问题，" +
                                "保持这个状态就行。"
                        } else {
                            "换个筛选看看，或者点上面的重新检查。"
                        },
                    )
                }
            }
            val shownHealth = if (showAllHealth) {
                shown
            } else {
                shown.takeCachedDirect(15)
            }
            items(shownHealth, key = { "health-" + it.app.listKey }, contentType = { "app" }) { entry ->
                HealthEntryCard(state, entry, onApp)
            }
            if (shown.size > 15) {
                item(key = "health-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllHealth = !showAllHealth
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllHealth) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    shown.size + " 个"
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HealthEntryCard(
    state: StoreState,
    entry: AppHealthEntry,
    onApp: (CatalogApp) -> Unit,
) {
    Card(
        onClick = { onApp(entry.app) },
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding16) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(entry.app, size = 48)
                Spacer(SharedWidth12)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.app.name,
                        style = sharedTextStyle(0, FontWeight.SemiBold),
                    )
                    Text(
                        "本机 " + (entry.installed.versionName ?: "未知版本") +
                            " · 目录 " + entry.app.versionName +
                            if (entry.installed.apkBytes > 0) {
                                " · 本机包 " +
                                    formatSize(entry.installed.apkBytes)
                            } else {
                                ""
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Badge(
                    containerColor = if (entry.isHealthy) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    contentColor = if (entry.isHealthy) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    },
                ) {
                    Text("${entry.score} 分 · ${entry.gradeLabel}")
                }
            }
            if (entry.isHealthy) {
                Spacer(SharedHeight8)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text(
                        "没发现问题：版本、维护、权限、体积都正常。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                for (issue in entry.issues) {
                    Spacer(SharedHeight10)
                    Row {
                        Icon(
                            when (issue.kind.name) {
                                "UPDATE_OVERDUE", "UPDATE_AVAILABLE" ->
                                    Icons.Filled.SystemUpdate
                                "HIGH_RISK_PERMISSIONS",
                                "MANY_PERMISSIONS" ->
                                    Icons.Filled.VerifiedUser
                                else -> Icons.Filled.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (
                                issue.severity ==
                                AppHealthSeverity.URGENT
                            ) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            modifier = SharedSize18,
                        )
                        Spacer(SharedWidth6)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                issue.title + "（" +
                                    issue.severity.label + "）",
                                style = sharedTextStyle(4, FontWeight.SemiBold),
                            )
                            Text(
                                issue.detail,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(SharedHeight12)
            Row(
                horizontalArrangement = PageSpacedBy10,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = { onApp(entry.app) },
                    shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("看详情") }
                InstallButton(
                    app = entry.app,
                    installed = entry.installed,
                    download = state.downloads[entry.app.id]
                        ?: DownloadState.Idle,
                    onDownload = { state.download(entry.app) },
                    onInstall = { state.install(entry.app) },
                    onOpen = { state.open(entry.app) },
                    onCancel = { state.cancelDownload(entry.app) },
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// 智能推荐 (local smart recommendations, data engine)
// ---------------------------------------------------------------------

private fun recommendationSignals(state: StoreState): RecommendationSignals {
    // Perf (v6.57.0): filter + associate and filter +
    // map + toSet were multi-pass; fill the map and
    // set directly (later rating still wins).
    val ratings =
        LinkedHashMap<String, Int>(state.ratingNotes.size * 2)
    for (note in state.ratingNotes) {
        if (note.hasRating) ratings[note.appId] = note.rating
    }
    // Perf (v10.14.0): central installed pairs;
    // the signals only count installed ids per
    // category/author, so set order never showed.
    // Same ids, same recommendations.
    val installedPairs = state.installedPairs()
    val installedIds =
        LinkedHashSet<String>(installedPairs.size * 2)
    for ((app, _) in installedPairs) {
        installedIds.add(app.id)
    }
    return RecommendationSignals(
        favoriteIds = state.favorites,
        ratings = ratings,
        installedIds = installedIds,
        recentlyViewedIds = state.recentlyViewed,
    )
}

// Perf (v10.17.0): the home strip and the
// recommendation page each kept their result in
// a page remember, so hopping between them (or
// leaving and returning) rebuilt two catalog
// indexes and re-scored the whole catalog. One
// file-local entry per limit, keyed by catalog /
// favorites / rating notes / installed tick /
// recently viewed and the day (the stale demotion
// is age-based), serves both. Same items, order
// and profile text. UI-thread only (composition).
private class RecommendCacheEntry(
    val apps: List<CatalogApp>,
    val favorites: Set<String>,
    val ratingNotes: List<*>,
    val installedTick: Int,
    val recentlyViewed: List<String>,
    val day: Long,
    val result:
        com.tuxunopen.android.data.RecommendationResult,
)

private val recommendCache =
    HashMap<Int, RecommendCacheEntry>()

private fun recommendCached(
    state: StoreState,
    limit: Int,
): com.tuxunopen.android.data.RecommendationResult {
    val day = System.currentTimeMillis() / 86_400_000L
    val cached = recommendCache[limit]
    if (cached != null &&
        cached.apps === state.apps &&
        cached.favorites === state.favorites &&
        cached.ratingNotes === state.ratingNotes &&
        cached.installedTick == state.installedTick &&
        cached.recentlyViewed === state.recentlyViewed &&
        cached.day == day
    ) {
        return cached.result
    }
    val built = LocalRecommendationEngine.recommend(
        state.apps, recommendationSignals(state),
        limit = limit,
    )
    recommendCache[limit] = RecommendCacheEntry(
        state.apps, state.favorites,
        state.ratingNotes, state.installedTick,
        state.recentlyViewed, day, built,
    )
    return built
}

@Composable
private fun RecommendCard(
    state: StoreState,
    rec: AppRecommendation,
    onApp: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = { onApp(rec.app) },
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding16) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(rec.app, size = 52)
                Spacer(SharedWidth12)
                Column(modifier = Modifier.weight(1f)) {
                    // Slim (v4.4.0): cap lines like the featured
                    // cards/AppRow; unlimited intro made the
                    // horizontal cards uneven heights.
                    Text(
                        rec.app.name,
                        style = sharedTextStyle(0, FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        rec.app.category + " · " + rec.app.versionName +
                            " · " + formatSize(rec.app.apkSize) +
                            " · " + formatAge(rec.app.publishedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (rec.app.id in state.favorites) {
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = "已收藏",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = SharedSize18,
                    )
                }
            }
            if (rec.app.intro.isNotBlankDirect()) {
                Spacer(SharedHeight8)
                Text(
                    rec.app.intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(SharedHeight8)
            for (reason in rec.reasons.takeDirect(2)) {
                Row {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = SharedSize16,
                    )
                    Spacer(SharedWidth6)
                    Text(
                        reason.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(SharedHeight2)
            }
            Spacer(SharedHeight8)
            InstallButton(
                app = rec.app,
                installed = state.installed(rec.app),
                download = state.downloads[rec.app.id]
                    ?: DownloadState.Idle,
                onDownload = { state.download(rec.app) },
                onInstall = { state.install(rec.app) },
                onOpen = { state.open(rec.app) },
                onCancel = { state.cancelDownload(rec.app) },
            )
        }
    }
}

/** Home smart-recommendation strip (v1.6.0). */
@Composable
fun SmartRecommendSection(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onOpenAll: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val result = remember(
        state.apps, state.favorites, state.ratingNotes,
        state.installedTick, state.recentlyViewed,
    ) {
        // Perf (v10.17.0): shared re-entry cache;
        // returning home re-ran the whole
        // recommendation. Same items, same order.
        recommendCached(state, limit = 8)
    }
    if (result.items.isEmptyDirect()) return
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = SharedFillMaxWidth,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle("为你推荐")
            }
            TextButton(
                colors = appTextButtonColors(),
                onClick = {
                    Haptics.tick()
                    onOpenAll()
                },
                shapes = appButtonShapes(),
                contentPadding = SharedButtonContentPadding,
            ) { Text("查看全部") }
        }
        ScrollbarLazyRow(
            horizontalArrangement = SpacedBy12,
            contentPadding = RowContentPadding2,
            modifier = SharedFillMaxWidth,
        ) {
            items(result.items, key = { "rec-" + it.app.listKey }, contentType = { "app" }) { rec ->
                RecommendCard(
                    state = state,
                    rec = rec,
                    onApp = onApp,
                    modifier = Modifier.widthIn(min = 240.dp, max = 300.dp),
                )
            }
        }
    }
}

@Composable
fun SmartRecommendScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.21.0): sort chips deleted, fixed overall
    // order; default to first 15 of up to 30 cards.
    var showAllRec by rememberSaveableFalseState()
    val result = remember(
        state.apps, state.favorites, state.ratingNotes,
        state.installedTick, state.recentlyViewed,
    ) {
        // Perf (v10.17.0): shared re-entry cache,
        // same as the home strip. Same items.
        recommendCached(state, limit = 30)
    }
    val shown = result.items
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("为你推荐", onBack)
        if (result.items.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.AutoAwesome,
                title = "暂时没有可推荐的",
                subtitle = "目录里没装、没收藏的 App 都推完了，" +
                    "或者目录还没加载出来。刷新目录后再来看看。",
                actionLabel = "刷新目录",
                onAction = { state.refresh() },
            )
            return@Column
        }
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            // Perf (v10.34.0): first-fifteen cached
            // by the result list identity; it
            // re-copied inside the list scope on
            // every recomposition. Same cards.
            val shownRec = recommendShownCached(
                shown, showAllRec,
            )
            items(shownRec, key = { "recpage-" + it.app.listKey }, contentType = { "app" }) { rec ->
                RecommendCard(
                    state = state,
                    rec = rec,
                    onApp = onApp,
                    modifier = SharedFillMaxWidth,
                )
            }
            if (shown.size > 15) {
                item(key = "rec-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllRec = !showAllRec
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllRec) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    shown.size + " 个"
                            },
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 流量统计 + 下载历史导出 (traffic stats + history export)
// ---------------------------------------------------------------------

@Composable
fun TrafficStatsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tick by rememberZeroIntState()
    var note by rememberNullState<String>()
    var confirmClear by rememberFalseState()
    // Slim (v5.3.0): traffic ranking defaults to top 15.
    var showAllTraffic by remember(tick) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION")
    tick
    val stats = remember(tick) { DownloadTrafficStore.stats(context) }
    val records = remember(tick) { DownloadRecords.list(context) }
    // Perf (v10.12.0): central name index; the
    // traffic page rebuilt it on every entry.
    // Same lookups.
    val byName = state.appsByName()
    val shownByApp = if (showAllTraffic) {
        stats.byApp
    } else {
        stats.byApp.takeCachedDirect(15)
    }
    val currentKind = remember(tick) {
        DownloadTrafficStore.currentNetworkKind(context)
    }
    // Perf (v10.10.0): remembered until the page
    // refreshes (tick), not re-asked per recomposition.
    val online = remember(tick) {
        NetworkCheck.isOnline(context)
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清掉流量记录？") },
            text = {
                Text(
                    "会删掉 ${stats.totalCount} 条下载流量记录，" +
                        "统计会从零开始。下载历史本身不受影响，" +
                        "删了不能恢复。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        DownloadTrafficStore.clear(context)
                        confirmClear = false
                        tick++
                        note = "流量记录已清掉，之后的新下载会重新开始记。"
                        Haptics.doubleClick()
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清掉") }
            },
            dismissButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { confirmClear = false },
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

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("流量统计", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "traffic-now") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (
                                    currentKind ==
                                    TrafficNetworkKind.WIFI ||
                                    currentKind ==
                                    TrafficNetworkKind.ETHERNET
                                ) {
                                    Icons.Filled.Wifi
                                } else {
                                    Icons.Filled.SignalCellularAlt
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                                modifier = SharedSize28,
                            )
                            Spacer(SharedWidth10)
                            Text(
                                when {
                                    state.offlineMode ->
                                        "离线模式开着，不联网"
                                    !online -> "现在没网"
                                    else -> "现在连的是" +
                                        currentKind.label
                                },
                                style = sharedTextStyle(2, FontWeight.Bold),
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(SharedHeight8)
                        Text(
                            stats.summary + "\n" +
                                "今天 ${formatTrafficSize(stats.todayBytes)}" +
                                " · 近 7 天 " +
                                formatTrafficSize(stats.last7DaysBytes) +
                                " · 近 30 天 " +
                                formatTrafficSize(stats.last30DaysBytes) +
                                if (stats.totalCount > 0) {
                                    " · 平均每次 " +
                                        formatTrafficSize(
                                            stats.averageBytes,
                                        ) +
                                        " · 成功 " +
                                        formatTrafficSize(
                                            stats.successBytes,
                                        ) +
                                        " · 失败也花了 " +
                                        formatTrafficSize(
                                            stats.failedBytes,
                                        )
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        if (note != null) {
                            Spacer(SharedHeight6)
                            Text(
                                note ?: "",
                                style = sharedTextStyle(1, FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                }
            }
            item(key = "traffic-network") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    Column(
                        modifier = SharedPadding18,
                        verticalArrangement = PageSpacedBy10,
                    ) {
                        Text(
                            "按网络类型（估算）",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        if (stats.isEmpty) {
                            Text(
                                "还没有流量记录。在商店里下完一个 App，" +
                                    "这里就会按 Wi-Fi、移动数据分开统计，" +
                                    "记的是真实下载字节。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        } else {
                            val peak = max(
                                stats.byNetwork.maxOfDirectOrNull { it.bytes }
                                    ?: 0L,
                                1L,
                            )
                            for (bucket in stats.byNetwork) {
                                StatBar(
                                    bucket.label,
                                    formatTrafficSize(bucket.bytes) +
                                        " · ${bucket.count} 次",
                                    bucket.bytes.toFloat() / peak,
                                )
                            }
                            Text(
                                DownloadTrafficStore.ESTIMATE_NOTICE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = { confirmClear = true },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("清掉流量记录")
                            }
                        }
                    }
                }
            }
            item(key = "traffic-days") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    Column(
                        modifier = SharedPadding18,
                        verticalArrangement = SpacedBy8,
                    ) {
                        Text(
                            "近 14 天",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        if (stats.isEmpty) {
                            Text(
                                "下过 App 之后这里按天出图。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        } else {
                            val peak = max(
                                stats.byDay.maxOfDirectOrNull { it.bytes }
                                    ?: 0L,
                                1L,
                            )
                            for (bucket in stats.byDay) {
                                StatBar(
                                    bucket.label.substringDirect(5),
                                    formatTrafficSize(bucket.bytes),
                                    bucket.bytes.toFloat() / peak,
                                )
                            }
                        }
                    }
                }
            }
            if (stats.byApp.isNotEmptyDirect()) {
                item(key = "traffic-top-title") {
                    SectionTitle("最费流量的 App")
                }
                // v6.27.0: label is an app name; two catalog
                // apps sharing a name would collide on this key
                // and crash. Index joins the key.
                itemsIndexed(shownByApp, key = { index, bucket -> "traffic-top-" + bucket.label + "-" + index }, contentType = { _, _ -> "app" }) { _, bucket ->
                    val app = byName[bucket.label]
                    Card(
                        onClick = { app?.letDirect(onApp) },
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Row(
                            modifier = SharedPadding16,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app != null) {
                                AppIcon(app, size = 44)
                                Spacer(SharedWidth12)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    bucket.label,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "共 " + formatTrafficSize(bucket.bytes) +
                                        " · ${bucket.count} 次" +
                                        if (app == null) {
                                            "（已不在目录里）"
                                        } else {
                                            "，点开看详情"
                                        },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Icon(
                                Icons.Filled.DataUsage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            if (stats.byApp.size > 15) {
                item(key = "traffic-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllTraffic = !showAllTraffic
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllTraffic) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    stats.byApp.size + " 个"
                            },
                        )
                    }
                }
            }
            item(key = "traffic-export") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Text(
                            "导出下载历史",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Spacer(SharedHeight6)
                        Text(
                            "下载记录 ${records.size} 条、" +
                                "流量记录 ${stats.totalCount} 条。" +
                                "分享文本给人看，复制 JSON 给程序读，" +
                                "复制 CSV 能进表格软件。" +
                                "导出只在你点的时候发生，不自动上传。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight12)
                        FlowRow(
                            modifier = SharedFillMaxWidth,
                            horizontalArrangement = PageSpacedBy10,
                            verticalArrangement = SpacedBy8,
                        ) {
                            Button(
                                colors = appButtonColors(),
                                onClick = {
                                    shareText(
                                        context,
                                        "导出下载历史",
                                        DownloadHistoryExport
                                            .exportText(context),
                                    )
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(), elevation = appButtonElevation(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("分享文本")
                            }
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = {
                                    note = if (tryCopyText(
                                            clipboard,
                                            DownloadHistoryExport
                                                .exportJson(context),
                                        )
                                    ) {
                                        "下载历史 JSON 已复制，" +
                                            "粘到任何地方都能存。"
                                    } else {
                                        "复制失败，文本太长或剪贴板忙，改用分享。"
                                    }
                                    Haptics.doubleClick()
                                },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("复制 JSON")
                            }
                            OutlinedButton(
                                colors = appOutlinedButtonColors(),
                                onClick = {
                                    note = if (tryCopyText(
                                            clipboard,
                                            DownloadHistoryExport
                                                .exportCsv(context),
                                        )
                                    ) {
                                        "流量 CSV 已复制，" +
                                            "粘进表格软件就能看。"
                                    } else {
                                        "复制失败，文本太长或剪贴板忙，改用分享。"
                                    }
                                    Haptics.doubleClick()
                                },
                                shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("复制 CSV")
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 分类深度页 (category depth, data boards)
// ---------------------------------------------------------------------

@Composable
private fun RankingRows(
    state: StoreState,
    title: String,
    rows: List<CategoryRankingEntry>,
    onApp: (CatalogApp) -> Unit,
) {
    if (rows.isEmptyDirect()) return
    Column(verticalArrangement = PageSpacedBy10) {
        SectionTitle(title)
        for (row in rows) {
            Column {
                AppRow(
                    app = row.app,
                    pinned = row.app.origin == "curated",
                    favorite = row.app.id in state.favorites,
                    compareSelected = row.app.id in state.compareIds,
                    onToggleCompare = { state.toggleCompare(row.app) },
                    installed = state.installed(row.app),
                    download = state.downloads[row.app.id]
                        ?: DownloadState.Idle,
                    onClick = { onApp(row.app) },
                    onDownload = { state.download(row.app) },
                    onInstall = { state.install(row.app) },
                    onOpen = { state.open(row.app) },
                    onCancel = { state.cancelDownload(row.app) },
                )
                Text(
                    "第 ${row.rank} 名 · " + row.metricLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = SharedPaddingStart8Top4,
                )
            }
        }
    }
}

// Perf (v10.14.0): each category's depth board
// (four rankings + trend) was rebuilt and re-sorted
// on every chip switch back and page re-entry. A
// file-local per-category cache keyed by the
// catalog list's identity serves them; activity
// scores depend on today, so it also expires with
// the day. Same boards, counts and order.
// UI-thread callers only (composition).
private var depthApps: List<CatalogApp>? = null
private var depthDay = -1L
private val depthBoards =
    HashMap<String, CategoryBoard?>()

private fun categoryBoardCached(
    apps: List<CatalogApp>,
    category: String,
): CategoryBoard? {
    val day = System.currentTimeMillis() / 86_400_000L
    if (depthApps !== apps || depthDay != day) {
        depthApps = apps
        depthDay = day
        depthBoards.clear()
    }
    if (depthBoards.containsKey(category)) {
        return depthBoards[category]
    }
    val board = categoryBoard(
        apps, category,
        limitPerBoard = 8, trendMonths = 12,
    )
    depthBoards[category] = board
    return board
}

@Composable
fun CategoryDepthScreen(
    state: StoreState,
    initialCategory: String? = null,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.4.0): present categories and the chip
    // counts each scanned the whole catalog per category
    // on every recomposition; one remembered count table
    // now serves both.
    val categoryCounts = remember(state.apps) {
        // Perf (v10.11.0): central cache shared
        // with the category + search pages.
        state.categoryCounts()
    }
    // Slim (v6.11.0): remembered on the count table.
    val present = remember(categoryCounts) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the count table identity; same order.
        presentCatsCached(categoryCounts)
    }
    var selected by remember {
        mutableStateOf(
            initialCategory?.takeIfDirect { it in present }
                ?: present.firstDirectOrNull() ?: CATEGORIES.firstDirect(),
        )
    }
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("分类深度", onBack)
        if (present.isEmptyDirect()) {
            EmptyState(
                icon = Icons.Filled.Insights,
                title = "目录还没加载出来",
                subtitle = "分类深度要读目录数据，刷新目录后再来。",
                actionLabel = "刷新目录",
                onAction = { state.refresh() },
            )
            return@Column
        }
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V8),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (cat in present) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = selected == cat,
                    onClick = {
                        selected = cat
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            cat + " " +
                                (categoryCounts[cat] ?: 0),
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, selected == cat),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        AnimatedContent(targetState = selected, label = "category-depth", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) { cat ->
            val board = remember(state.apps, cat) {
                categoryBoardCached(state.apps, cat)
            }
            if (board == null) {
                EmptyState(
                    icon = Icons.Filled.Insights,
                    title = "这个分类暂时是空的",
                    subtitle = "目录刷新后如果有新 App，会出现在这里。",
                    actionLabel = "刷新目录",
                    onAction = { state.refresh() },
                )
                return@AnimatedContent
            }
            // Slim (v6.4.0): the group filter plus two
            // counts ran uncached on every recomposition;
            // one remembered pass counts installed and
            // favourites in this category.
            val groupCounts = remember(
                state.apps, cat, state.installedTick,
                state.favorites,
            ) {
                // Perf (v10.28.0): re-entry cache
                // keyed by catalog + category + tick
                // + favorites; same two numbers.
                groupCountsCached(state, cat) ?: run {
                // Perf (v10.14.0): count over the
                // category's own central list, not
                // the whole catalog; the app set is
                // the same (全部 = whole catalog).
                // Same two numbers.
                var installed = 0
                var favourites = 0
                for (app in state.categoryGroup(cat)) {
                    if (state.installed(app) != null) {
                        installed++
                    }
                    if (app.id in state.favorites) {
                        favourites++
                    }
                }
                val builtCounts = installed to favourites
                groupCountsStore(state, cat, builtCounts)
                builtCounts
                }
            }
            val installedCount = groupCounts.first
            val favCount = groupCounts.second
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                contentPadding = PageContentPadding,
                verticalArrangement = PageSpacedBy10,
            ) {
                item(key = "depth-head-$cat") {
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                    ) {
                        Column(modifier = SharedPadding18) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    categoryIcon(cat),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                    modifier = SharedSize28,
                                )
                                Spacer(SharedWidth10)
                                Text(
                                    cat + " · " + board.appCount +
                                        " 个 App",
                                    style = MaterialTheme.typography
                                        .titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                            }
                            Spacer(SharedHeight8)
                            Text(
                                (CATEGORY_INTROS[cat] ?: "") + "\n" +
                                    board.summary + "\n" +
                                    "精选 ${board.featuredCount} 个" +
                                    " · 官方外链 ${board.externalCount} 个" +
                                    " · 可能停更 ${board.staleCount} 个" +
                                    "\n你已装 $installedCount 个" +
                                    " · 收藏 $favCount 个" +
                                    if (board.medianBytes > 0) {
                                        " · 包大小中位 " +
                                            formatSize(board.medianBytes)
                                    } else {
                                        ""
                                    } +
                                    if (board.averageQuality != null) {
                                        " · 平均质量分 " +
                                            board.averageQuality +
                                            "（${board.scoredCount} 个已评分）"
                                    } else {
                                        " · 还没打质量分"
                                    } +
                                    if (board.newestPublishedAt != null) {
                                        "\n最近一次更新 " +
                                            formatAge(
                                                board.newestPublishedAt,
                                            )
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                }
                item(key = "depth-trend-$cat") {
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Column(
                            modifier = SharedPadding18,
                            verticalArrangement = SpacedBy8,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(SharedWidth8)
                                Text(
                                    "分类趋势 · 近 12 个月发版",
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                board.trend.summary + "\n" +
                                    "近 30 天发版 ${board.trend.releasedLast30Days} 个" +
                                    " · 近 90 天 ${board.trend.releasedLast90Days} 个" +
                                    " · 近一年 ${board.trend.releasedLast365Days} 个" +
                                    " · 超过一年 ${board.trend.olderThanYear} 个" +
                                    if (board.trend.unknownDate > 0) {
                                        " · 发布时间未知 " +
                                            board.trend.unknownDate + " 个"
                                    } else {
                                        ""
                                    } +
                                    "。每根柱是那个月发布的版本数" +
                                    "（含历史版本），看作者还在不在维护，" +
                                    "不是商店收录时间，也不是下载量。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            val peak = max(
                                board.trend.releasesPerMonth
                                    .maxOfDirectOrNull { it.count } ?: 0,
                                1,
                            )
                            for (bucket in board.trend.releasesPerMonth) {
                                StatBar(
                                    bucket.label,
                                    bucket.count.toString() + " 次发版",
                                    bucket.count.toFloat() / peak,
                                )
                            }
                        }
                    }
                }
                item(key = "depth-boards-$cat") {
                    Column(
                        verticalArrangement = SpacedBy6,
                    ) {
                        RankingRows(
                            state, "活跃榜", board.activityBoard, onApp,
                        )
                        RankingRows(
                            state, "质量榜", board.qualityBoard, onApp,
                        )
                        if (board.qualityBoard.isEmptyDirect()) {
                            InfoCard(
                                title = "质量榜暂时是空的",
                                body = "这个分类的 App 还没打质量分，" +
                                    "目录刷新后会补上，不拿假分凑榜。",
                            )
                        }
                        RankingRows(
                            state, "人气榜 · 星标", board.starsBoard, onApp,
                        )
                        RankingRows(
                            state, "轻量榜 · 包最小",
                            board.smallestBoard, onApp,
                        )
                    }
                }
            }
        }
    }
}

// Perf (v10.25.0): re-entry cache for the
// health-check filter, keyed by the report
// identity plus filter. Same rows, same
// order. UI-thread callers only.
private var healthReportSource: Any? = null
private var healthFilterSource = -1
private var healthShownCache:
    List<AppHealthEntry>? = null

private fun healthShownCached(
    report: Any,
    filter: Int,
): List<AppHealthEntry>? {
    val cached = healthShownCache
    return if (cached != null &&
        healthReportSource === report &&
        healthFilterSource == filter
    ) {
        cached
    } else {
        null
    }
}

private fun healthShownStore(
    report: Any,
    filter: Int,
    built: List<AppHealthEntry>,
) {
    healthReportSource = report
    healthFilterSource = filter
    healthShownCache = built
}

// Perf (v10.28.0): re-entry caches for the
// category-depth present list and installed /
// favourite counts, keyed by source identities.
// Same order and numbers. UI-thread only.
private var presentCatsSource: Map<String, Int>? = null
private var presentCatsCache: List<String>? = null
private var groupCountsAppsSource: List<CatalogApp>? = null
private var groupCountsCat: String? = null
private var groupCountsTick: Int = -1
private var groupCountsFavoritesSource: Set<String>? = null
private var groupCountsCache: Pair<Int, Int>? = null

private fun presentCatsCached(
    counts: Map<String, Int>,
): List<String> {
    val cached = presentCatsCache
    if (cached != null && presentCatsSource === counts) {
        return cached
    }
    val built = orderedCategories(counts, false)
    presentCatsSource = counts
    presentCatsCache = built
    return built
}

private fun groupCountsCached(
    state: StoreState,
    cat: String,
): Pair<Int, Int>? {
    val cached = groupCountsCache
    return if (cached != null &&
        groupCountsAppsSource === state.apps &&
        groupCountsCat == cat &&
        groupCountsTick == state.installedTick &&
        groupCountsFavoritesSource === state.favorites
    ) {
        cached
    } else {
        null
    }
}

private fun groupCountsStore(
    state: StoreState,
    cat: String,
    built: Pair<Int, Int>,
) {
    groupCountsAppsSource = state.apps
    groupCountsCat = cat
    groupCountsTick = state.installedTick
    groupCountsFavoritesSource = state.favorites
    groupCountsCache = built
}

// Perf (v10.34.0): first-fifteen cache for the
// recommendation page, keyed by result identity.
// Expanded returns the list itself, as before.
// UI-thread callers only (composition).
private var recommendShownSource:
    List<AppRecommendation>? = null
private var recommendShownCache:
    List<AppRecommendation>? = null

private fun recommendShownCached(
    shown: List<AppRecommendation>,
    showAll: Boolean,
): List<AppRecommendation> {
    if (showAll) return shown
    val cached = recommendShownCache
    if (cached != null &&
        recommendShownSource === shown
    ) {
        return cached
    }
    val built = shown.takeDirect(15)
    recommendShownSource = shown
    recommendShownCache = built
    return built
}
