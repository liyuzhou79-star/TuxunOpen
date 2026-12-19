@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.AppHealthCheck
import com.tuxunopen.android.data.AppHealthEntry
import com.tuxunopen.android.data.AppHealthSeverity
import com.tuxunopen.android.data.AppRecommendation
import com.tuxunopen.android.data.CatalogApp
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
        modifier = Modifier.fillMaxWidth()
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
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp)
                .clip(MaterialTheme.shapes.extraSmall),
        )
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(6.dp))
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
            Intent(Intent.ACTION_SEND).apply {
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
    var filter by remember { mutableStateOf(0) } // 0 全部 1 要处理 2 没问题
    // Slim (v5.7.0): every installed catalog app listed in
    // full; default to first 15, reset on filter change.
    var showAllHealth by remember(filter) {
        mutableStateOf(false)
    }
    var recheckTick by remember { mutableStateOf(0) }
    // Installed map comes from StoreState's live read; the
    // report itself is the data layer's AppHealthCheck.
    val report = remember(
        state.apps, state.installedTick, recheckTick,
    ) {
        val installed = state.apps.mapNotNull { app ->
            state.installed(app)?.let { app.id to it }
        }.toMap()
        AppHealthCheck.check(state.apps, installed)
    }
    val shown = remember(report, filter) {
        when (filter) {
            1 -> report.entries.filter { !it.isHealthy }
            2 -> report.entries.filter { it.isHealthy }
            else -> report.entries
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "health-score") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .primaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.HealthAndSafety,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "平均健康分 ${report.averageScore} / 100",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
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
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    state.refreshInstalled()
                                    recheckTick++
                                    Haptics.tick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("重新检查")
                            }
                            OutlinedButton(
                                onClick = {
                                    shareText(
                                        context,
                                        "分享体检报告",
                                        report.toShareText(),
                                    )
                                    Haptics.tick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("分享报告")
                            }
                        }
                    }
                }
            }
            item(key = "health-filter") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val labels = listOf(
                        "全部 ${report.checkedCount}",
                        "要处理 ${report.problemCount}",
                        "没问题 ${report.healthyCount}",
                    )
                    labels.forEachIndexed { index, label ->
                        FilterChip(
                            selected = filter == index,
                            onClick = {
                                filter = index
                                Haptics.tick()
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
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
                shown.take(15)
            }
            items(shownHealth, key = { "health-" + it.app.id }, contentType = { "app" }) { entry ->
                HealthEntryCard(state, entry, onApp)
            }
            if (shown.size > 15) {
                item(key = "health-expand") {
                    TextButton(
                        onClick = {
                            showAllHealth = !showAllHealth
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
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
            item(key = "health-foot") {
                Text(
                    "体检只读本机已装信息和目录数据，不联网、不上传。" +
                        "每个 App 的分数只因上面列出的问题扣，" +
                        "权限真正给没给，以系统设置为准。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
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
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(entry.app, size = 48)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        entry.app.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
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
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "没发现问题：版本、维护、权限、体积都正常。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                for (issue in entry.issues) {
                    Spacer(Modifier.height(10.dp))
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
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                issue.title + "（" +
                                    issue.severity.label + "）",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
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
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onApp(entry.app) },
                    shapes = ButtonDefaults.shapes(),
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

private fun recommendationSignals(state: StoreState): RecommendationSignals =
    RecommendationSignals(
        favoriteIds = state.favorites,
        ratings = state.ratingNotes
            .filter { it.hasRating }
            .associate { it.appId to it.rating },
        installedIds = state.apps
            .filter { state.installed(it) != null }
            .map { it.id }
            .toSet(),
        recentlyViewedIds = state.recentlyViewed,
    )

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
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(rec.app, size = 52)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    // Slim (v4.4.0): cap lines like the featured
                    // cards/AppRow; unlimited intro made the
                    // horizontal cards uneven heights.
                    Text(
                        rec.app.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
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
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (rec.app.intro.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    rec.app.intro,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            for (reason in rec.reasons.take(2)) {
                Row {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        reason.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(2.dp))
            }
            Spacer(Modifier.height(8.dp))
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
        LocalRecommendationEngine.recommend(
            state.apps, recommendationSignals(state), limit = 8,
        )
    }
    if (result.items.isEmpty()) return
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionTitle("为你推荐")
            }
            TextButton(
                onClick = {
                    Haptics.tick()
                    onOpenAll()
                },
                shapes = ButtonDefaults.shapes(),
            ) { Text("查看全部") }
        }
        ScrollbarLazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(result.items, key = { "rec-" + it.app.id }, contentType = { "app" }) { rec ->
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
    var sort by remember { mutableStateOf(0) } // 0 综合 1 质量 2 星标 3 最新
    // Slim (v5.6.0): up to 30 big cards listed in full;
    // default to first 15, reset on sort change.
    var showAllRec by remember(sort) { mutableStateOf(false) }
    val result = remember(
        state.apps, state.favorites, state.ratingNotes,
        state.installedTick, state.recentlyViewed,
    ) {
        LocalRecommendationEngine.recommend(
            state.apps, recommendationSignals(state), limit = 30,
        )
    }
    val shown = remember(result, sort) {
        when (sort) {
            1 -> result.items.sortedByDescending { it.app.quality }
            2 -> result.items.sortedByDescending {
                it.app.stars ?: -1L
            }
            3 -> result.items.sortedByDescending {
                it.app.publishedAt ?: ""
            }
            else -> result.items
        }
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("为你推荐", onBack)
        if (result.items.isEmpty()) {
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "rec-head") {
                val profile = result.profile
                InfoCard(
                    title = "推荐是怎么算的",
                    body = profile.summary + "\n" +
                        "信号都在这台手机上：收藏 ${profile.favoriteCount} 个、" +
                        "评分 ${profile.ratedCount} 个" +
                        "（高分 ${profile.highRatedCount} 个）、" +
                        "已装 ${profile.installedCount} 个，" +
                        "再叠加质量分、星标和更新活跃度。" +
                        "已装、已收藏和你打低分的不会推，" +
                        "停更的往后排但不藏起来。全程不联网。",
                )
            }
            item(key = "rec-sort") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("综合推荐", "质量优先", "星标优先", "最新更新")
                        .forEachIndexed { index, label ->
                            FilterChip(
                                selected = sort == index,
                                onClick = {
                                    sort = index
                                    Haptics.tick()
                                },
                                label = { Text(label) },
                            )
                        }
                }
            }
            val shownRec = if (showAllRec) {
                shown
            } else {
                shown.take(15)
            }
            items(shownRec, key = { "recpage-" + it.app.id }, contentType = { "app" }) { rec ->
                RecommendCard(
                    state = state,
                    rec = rec,
                    onApp = onApp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (shown.size > 15) {
                item(key = "rec-expand") {
                    TextButton(
                        onClick = {
                            showAllRec = !showAllRec
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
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
            item(key = "rec-foot") {
                Text(
                    "推荐理由每条都写在卡片上，点卡片看详情，" +
                        "按钮直接下载安装。觉得推得不对，" +
                        "多收藏、多评分就会慢慢校准。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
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
    var tick by remember { mutableStateOf(0) }
    var note by remember { mutableStateOf<String?>(null) }
    var confirmClear by remember { mutableStateOf(false) }
    // Slim (v5.3.0): traffic ranking defaults to top 15.
    var showAllTraffic by remember(tick) { mutableStateOf(false) }
    @Suppress("UNUSED_EXPRESSION")
    tick
    val stats = remember(tick) { DownloadTrafficStore.stats(context) }
    val records = remember(tick) { DownloadRecords.list(context) }
    val byName = remember(state.apps) {
        state.apps.associateBy { it.name }
    }
    val shownByApp = if (showAllTraffic) {
        stats.byApp
    } else {
        stats.byApp.take(15)
    }
    val currentKind = remember(tick) {
        DownloadTrafficStore.currentNetworkKind(context)
    }
    val online = NetworkCheck.isOnline(context)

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
                    onClick = {
                        DownloadTrafficStore.clear(context)
                        confirmClear = false
                        tick++
                        note = "流量记录已清掉，之后的新下载会重新开始记。"
                        Haptics.doubleClick()
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("清掉") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClear = false },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("取消") }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("流量统计", onBack)
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "traffic-now") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .primaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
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
                                modifier = Modifier.size(28.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                when {
                                    state.offlineMode ->
                                        "离线模式开着，不联网"
                                    !online -> "现在没网"
                                    else -> "现在连的是" +
                                        currentKind.label
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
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
                            Spacer(Modifier.height(6.dp))
                            Text(
                                note ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                }
            }
            item(key = "traffic-network") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .surfaceContainerLow,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            "按网络类型（估算）",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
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
                                stats.byNetwork.maxOfOrNull { it.bytes }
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
                                onClick = { confirmClear = true },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("清掉流量记录")
                            }
                        }
                    }
                }
            }
            item(key = "traffic-days") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .surfaceContainerLow,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "近 14 天",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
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
                                stats.byDay.maxOfOrNull { it.bytes }
                                    ?: 0L,
                                1L,
                            )
                            for (bucket in stats.byDay) {
                                StatBar(
                                    bucket.label.substring(5),
                                    formatTrafficSize(bucket.bytes),
                                    bucket.bytes.toFloat() / peak,
                                )
                            }
                        }
                    }
                }
            }
            if (stats.byApp.isNotEmpty()) {
                item(key = "traffic-top-title") {
                    SectionTitle("最费流量的 App")
                }
                items(shownByApp, key = { "traffic-top-" + it.label }, contentType = { "app" }) { bucket ->
                    val app = byName[bucket.label]
                    Card(
                        onClick = { app?.let(onApp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme
                                .surfaceContainerLow,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (app != null) {
                                AppIcon(app, size = 44)
                                Spacer(Modifier.width(12.dp))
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
                        onClick = {
                            showAllTraffic = !showAllTraffic
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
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
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .surfaceContainerLow,
                    ),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "导出下载历史",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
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
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    shareText(
                                        context,
                                        "导出下载历史",
                                        DownloadHistoryExport
                                            .exportText(context),
                                    )
                                    Haptics.tick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("分享文本")
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString(
                                            DownloadHistoryExport
                                                .exportJson(context),
                                        ),
                                    )
                                    note = "下载历史 JSON 已复制，" +
                                        "粘到任何地方都能存。"
                                    Haptics.doubleClick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("复制 JSON")
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString(
                                            DownloadHistoryExport
                                                .exportCsv(context),
                                        ),
                                    )
                                    note = "流量 CSV 已复制，" +
                                        "粘进表格软件就能看。"
                                    Haptics.doubleClick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("复制 CSV")
                            }
                        }
                    }
                }
            }
            item(key = "traffic-foot") {
                Text(
                    "流量只统计这个商店里的下载字节，" +
                        "不含别的 App、系统更新和协议开销。" +
                        "想省流量：设置里开「仅 Wi-Fi 下载」，" +
                        "大包等连上 Wi-Fi 再下。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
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
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                )
            }
        }
    }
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
        val counts = HashMap<String, Int>()
        for (app in state.apps) {
            counts[app.category] =
                (counts[app.category] ?: 0) + 1
        }
        counts["全部"] = state.apps.size
        counts
    }
    // Slim (v6.11.0): remembered on the count table.
    val present = remember(categoryCounts) {
        CATEGORIES.filter { cat ->
            (categoryCounts[cat] ?: 0) > 0
        }
    }
    var selected by remember {
        mutableStateOf(
            initialCategory?.takeIf { it in present }
                ?: present.firstOrNull() ?: CATEGORIES.first(),
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("分类深度", onBack)
        if (present.isEmpty()) {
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
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (cat in present) {
                FilterChip(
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
                    },
                )
            }
        }
        AnimatedContent(targetState = selected, label = "category-depth", transitionSpec = { fadeIn() togetherWith fadeOut() }) { cat ->
            val board = remember(state.apps, cat) {
                categoryBoard(
                    state.apps, cat,
                    limitPerBoard = 8, trendMonths = 12,
                )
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
                var installed = 0
                var favourites = 0
                for (app in state.apps) {
                    if (cat != "全部" && app.category != cat) {
                        continue
                    }
                    if (state.installed(app) != null) {
                        installed++
                    }
                    if (app.id in state.favorites) {
                        favourites++
                    }
                }
                installed to favourites
            }
            val installedCount = groupCounts.first
            val favCount = groupCounts.second
            ScrollbarLazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = 16.dp, vertical = 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "depth-head-$cat") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme
                                .primaryContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    categoryIcon(cat),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.width(10.dp))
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
                            Spacer(Modifier.height(8.dp))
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
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme
                                .surfaceContainerLow,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(8.dp))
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
                                    .maxOfOrNull { it.count } ?: 0,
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
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        RankingRows(
                            state, "活跃榜", board.activityBoard, onApp,
                        )
                        RankingRows(
                            state, "质量榜", board.qualityBoard, onApp,
                        )
                        if (board.qualityBoard.isEmpty()) {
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
                item(key = "depth-foot-$cat") {
                    Text(
                        "榜单都按目录现在的真实字段排：" +
                            "活跃看发版新旧与频率，质量看爬虫质量分，" +
                            "人气看 GitHub 星标（F-Droid 的 App 没星标，" +
                            "不在人气榜里，不代表不好）。" +
                            "商店没有服务器下载量，不编这个数。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
        }
    }
}
