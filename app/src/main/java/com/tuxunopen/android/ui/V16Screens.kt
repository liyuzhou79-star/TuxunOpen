@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.InstalledInfo
import com.tuxunopen.android.data.RecommendationResult

import com.tuxunopen.android.data.clearDownloadTrafficStoreEntry
import com.tuxunopen.android.data.currentNetworkKindDownloadTrafficStoreEntry
import com.tuxunopen.android.data.isOnlineNetworkCheckEntry
import com.tuxunopen.android.data.listDownloadRecordsEntry
import com.tuxunopen.android.data.recommendLocalRecommendationEngineEntry
import com.tuxunopen.android.data.statsDownloadTrafficStoreEntry

import com.tuxunopen.android.data.formatAgeEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatTrafficSizeEntry
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.healthActionFeedbackText
import com.tuxunopen.android.data.tasteProfileTitleText
import com.tuxunopen.android.data.tasteSignalText
import com.tuxunopen.android.data.tasteAuthorsText
import com.tuxunopen.android.data.recommendHideButtonText
import com.tuxunopen.android.data.recommendHiddenFeedbackText
import com.tuxunopen.android.data.recommendHiddenCountText
import com.tuxunopen.android.data.recommendHiddenInCatalogCount
import com.tuxunopen.android.data.recommendHiddenToggleText
import com.tuxunopen.android.data.recommendHiddenRestoreButtonText
import com.tuxunopen.android.data.recommendHiddenRestoredText
import com.tuxunopen.android.data.recommendHiddenGoneRestoredText
import com.tuxunopen.android.data.recommendHiddenGoneRowText
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.trafficDayDetailText
import com.tuxunopen.android.data.trafficTopTitleText
import com.tuxunopen.android.data.trafficRestText
import com.tuxunopen.android.data.trafficDayHintText
import com.tuxunopen.android.data.trafficBudgetTitleText
import com.tuxunopen.android.data.trafficRecordsCountText
import com.tuxunopen.android.data.trafficBudgetOptionText
import com.tuxunopen.android.data.trafficBudgetStatusText
import com.tuxunopen.android.data.trafficBudgetBarLabelText
import com.tuxunopen.android.data.trafficBudgetBarValueText
import com.tuxunopen.android.data.trafficBudgetHintText
import com.tuxunopen.android.data.trafficBudgetFeedbackText
import com.tuxunopen.android.data.coerceAtLeastEntry

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry

import com.tuxunopen.android.data.arrayListEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.sizeEntry

import com.tuxunopen.android.data.SharedAppHealthSeverityUrgent
import com.tuxunopen.android.data.SharedTrafficNetworkKindEthernet
import com.tuxunopen.android.data.SharedTrafficNetworkKindWifi
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.mutableStateEntry

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.tuxunopen.android.data.AppHealthCheck
import com.tuxunopen.android.data.AppHealthEntry
import com.tuxunopen.android.data.AppHealthIssueKind
import com.tuxunopen.android.data.healthIssueBreakdownText
import com.tuxunopen.android.data.categoryTrendCountsText
import com.tuxunopen.android.data.depthOpenCategoryButtonText
import com.tuxunopen.android.data.depthBoardTitleText
import com.tuxunopen.android.data.depthBoardMoreButtonText
import com.tuxunopen.android.data.depthBoardCapNoteText
import com.tuxunopen.android.data.depthBoardCollapseButtonText
import com.tuxunopen.android.data.AppRecommendation
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CategoryBoard
import com.tuxunopen.android.data.CategoryRankingEntry
import com.tuxunopen.android.data.DownloadHistoryExport
import com.tuxunopen.android.data.DownloadRecords
import com.tuxunopen.android.data.DownloadTrafficStore
import com.tuxunopen.android.data.LocalRecommendationEngine
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.RecommendationSignals
import com.tuxunopen.android.data.categoryBoard
import kotlin.math.max
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.takeIfEntry
import com.tuxunopen.android.data.forEachIndexedEntry
import com.tuxunopen.android.data.substringEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry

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
    AppColumnEntry(
        modifier = SharedFillMaxWidth
            .semanticsEntry(mergeDescendants = true) {
                contentDescription = label + "，$valueText"
            },
    ) {
        AppCenterRowEntry() {
            AppBodyTextEntry(
                label,
                modifier = sharedWeightEntry(1f)
            )
            AppBodySemiBoldTextEntry(
                valueText,
                color = appPrimaryColorEntry()
            )
        }
        SpacerH4Entry()
        AppLinearProgressEntry(
            progress = { fraction.coerceInEntry(0f, 1f) },
            modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
        )
    }
}

@Composable
private fun InfoCard(title: String, body: String) {
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPadding18 {
            AppTitleBoldTextEntry(
                title
            )
            SpacerH6Entry()
            AppBodyTextEntry(
                body,
                color = appOnSurfaceVariantColorEntry()
            )
        }
    }
}

private inline fun shareText(
    context: Context,
    title: String,
    text: String,
) {
    context.safeStartActivityEntry(
        createChooserEntry(
            sendIntentEntry().applyEntry {
                type = "text/plain"
                putExtra(SharedIntentExtraText, text)
            },
            title,
        )
    )
}

// ---------------------------------------------------------------------
// 应用健康体检 (installed-app health check)
// ---------------------------------------------------------------------

@Composable
internal fun AppHealthScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    var filter by rememberSaveableZeroIntState() // 0 全部 1 要处理 2 没问题
    // Slim (v5.7.0): every installed catalog app listed in
    // full; default to first 15, reset on filter change.
    var showAllHealth by rememberFalseStateEntry(filter)
    var recheckTick by rememberZeroIntStateEntry()
    // Installed map comes from StoreState's live read; the
    // report itself is the data layer's AppHealthCheck.
    val report = rememberEntry(
        state.apps, state.installedTick, recheckTick,
    ) {
        // Perf (v10.14.0): installed map from the
        // central installed pairs instead of another
        // whole-catalog installed() sweep; the
        // report sorts by score/name/id, so map
        // order never showed. Same report.
        val installed = LinkedHashMap<String,
            InstalledInfo>()
        for ((app, info) in state.installedPairsEntry()) {
            installed[app.id] = info
        }
        AppHealthCheck.check(state.apps, installed)
    }
    // health-issue-breakdown (v10.420.0):
    // seven groups counted in one pass
    // over the same report entries the
    // list below shows; each app counts
    // at most once per group, all nine
    // issue kinds covered.
    val healthGroups = rememberEntry(report) {
        val counts = IntArray(7)
        for (entry in report.entries) {
            var hasUpdate = false
            var hasStale = false
            var hasHighRisk = false
            var hasManyPerm = false
            var hasOversized = false
            var hasSizeMismatch = false
            var hasLowQuality = false
            for (issue in entry.issues) {
                when (issue.kind) {
                    AppHealthIssueKind.UPDATE_AVAILABLE,
                    AppHealthIssueKind.UPDATE_OVERDUE ->
                        hasUpdate = true
                    AppHealthIssueKind.SOURCE_STALE,
                    AppHealthIssueKind.LONG_UNUPDATED ->
                        hasStale = true
                    AppHealthIssueKind.HIGH_RISK_PERMISSIONS ->
                        hasHighRisk = true
                    AppHealthIssueKind.MANY_PERMISSIONS ->
                        hasManyPerm = true
                    AppHealthIssueKind.OVERSIZED ->
                        hasOversized = true
                    AppHealthIssueKind.SIZE_MISMATCH ->
                        hasSizeMismatch = true
                    AppHealthIssueKind.LOW_QUALITY ->
                        hasLowQuality = true
                }
            }
            if (hasUpdate) counts[0]++
            if (hasStale) counts[1]++
            if (hasHighRisk) counts[2]++
            if (hasManyPerm) counts[3]++
            if (hasOversized) counts[4]++
            if (hasSizeMismatch) counts[5]++
            if (hasLowQuality) counts[6]++
        }
        counts
    }
    val shown = rememberEntry(report, filter) {
        // Perf (v10.25.0): re-entry cache keyed
        // by report identity + filter; same rows.
        healthShownCached(report, filter) ?: runEntry {
        val built = if (filter == 1 || filter == 2) {
            // Perf (v10.34.0): presized to the
            // report; the filtered list cannot
            // outgrow it. Same rows.
            val out = arrayListEntry<AppHealthEntry>(
                report.entries.sizeEntry()
            )
            for (entry in report.entries) {
                if (entry.isHealthy == (filter == 2)) {
                    out.addEntry(entry)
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
    AppColumnFillMaxSize {
        SubTopBarEntry("应用健康体检", onBack)
        if (report.checkedCount == 0) {
            EmptyStateEntry(
                icon = IconHealthAndSafety,
                title = "还没有可体检的 App",
                subtitle = "体检只看目录里、并且已经装在这台手机上的 App。" +
                    "先去首页装一个，回来这里就能看报告。",
                actionLabel = "返回我的",
                onAction = onBack
            )
            return@AppColumnFillMaxSize
        }
        AppPageList {
            itemEntry(key = "health-score", contentType = "health-score") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconHealthAndSafety,
                                tint = appOnPrimaryContainerColorEntry(),
                                modifier = SharedSize30
                            )
                            SpacerW10Entry()
                            AppHeadlineSmallBoldTextEntry("平均健康分 ${report.averageScore} / 100", color = appOnPrimaryContainerColorEntry())
                        }
                        SpacerH8Entry()
                        AppBodyTextEntry(
                            report.verdict + "\n" +
                                healthIssueBreakdownText(
                                    report.checkedCount,
                                    report.issueCount,
                                    healthGroups[0],
                                    healthGroups[1],
                                    healthGroups[2],
                                    healthGroups[3],
                                    healthGroups[4],
                                    healthGroups[5],
                                    healthGroups[6],
                                ) +
                                "已装安装包合计 " +
                                formatSizeEntry(report.totalInstalledBytes) +
                                "。体检时间 " +
                                formatDateTimeEntry(report.checkedAtMillis) +
                                "。查不到的数据不扣分，也不算问题。",
                            color = appOnPrimaryContainerColorEntry()
                        )
                        SpacerH12Entry()
                        AppRowSpaced10 {
                            AppButtonEntry(
                                onClick = {
                                    state.refreshInstalledEntry()
                                    recheckTick++
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconRefresh
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("重新检查")
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    shareText(
                                        context,
                                        "分享体检报告",
                                        report.toShareText()
                                    )
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconShare
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("分享报告")
                            }
                        }
                    }
                }
            }
            itemEntry(key = "health-filter", contentType = "health-filter") {
                AppFlowRowFillSpaced8 {
                    val labels = listOfEntry(
                        "全部 ${report.checkedCount}",
                        "要处理 ${report.problemCount}",
                        "没问题 ${report.healthyCount}"
                    )
                    labels.forEachIndexedEntry { index, label ->
                        AppFilterChipEntry(
                            selected = filter == index,
                            onClick = {
                                filter = index
                                hapticsTickEntry()
                            },
                            label = { AppPlainTextEntry(label) }, border = appFilterChipBorderEntry(true, filter == index)
                        )
                    }
                }
            }
            if (shown.isEmptyEntry()) {
                itemEntry(key = "health-empty", contentType = "health-empty") {
                    EmptyStateEntry(
                        icon = IconCheckCircle,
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
                        }
                    )
                }
            }
            val shownHealth = if (showAllHealth) {
                shown
            } else {
                shown.takeCachedEntry(15)
            }
            itemsEntry(shownHealth, key = { "health-${it.app.listKey}" }, contentType = { "app" }) { entry ->
                HealthEntryCard(state, entry, onApp)
            }
            if (shown.sizeEntry() > 15) {
                itemEntry(key = "health-expand", contentType = "health-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllHealth = !showAllHealth
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllHealth) {
                                "收起，只看前十五个"
                            } else {
                                "展开全部 " +
                                    shown.sizeEntry() + " 个"
                            }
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
    // health-issue-actions
    // (v10.360.0): per-issue next-step
    // button feedback, keyed by app so
    // switching cards clears it.
    val healthContext = appContextEntry()
    var healthFeedback by
        rememberNullState<String>(entry.app.id)
    AppCardEntry(
        onClick = { onApp(entry.app) },
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPadding16 {
            AppCenterRowEntry() {
                AppIconEntry(entry.app, size = 48)
                SpacerW12Entry()
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppTitleSemiBoldTextEntry(
                        entry.app.name
                    )
                    AppSmallTextEntry(
                        "本机 " + (entry.installed.versionName ?: "未知版本") +
                            " · 目录 ${entry.app.versionName}" +
                            if (entry.installed.apkBytes > 0) {
                                " · 本机包 " +
                                    formatSizeEntry(entry.installed.apkBytes)
                            } else {
                                ""
                            },
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
                AppBadgeEntry(
                    containerColor = if (entry.isHealthy) {
                        appSecondaryContainerColorEntry()
                    } else {
                        appErrorContainerColorEntry()
                    },
                    contentColor = if (entry.isHealthy) {
                        appOnSecondaryContainerColorEntry()
                    } else {
                        appOnErrorContainerColorEntry()
                    },
                ) {
                    AppPlainTextEntry("${entry.score} 分 · ${entry.gradeLabel}")
                }
            }
            if (entry.isHealthy) {
                SpacerH8Entry()
                AppCenterRowEntry() {
                    AppIconEntry(
                        IconCheckCircle,
                        tint = appPrimaryColorEntry(),
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppBodyTextEntry(
                        "没发现问题：版本、维护、权限、体积都正常。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            } else {
                for (issue in entry.issues) {
                    SpacerH10Entry()
                    Row {
                        AppIconEntry(
                            when (issue.kind.name) {
                                "UPDATE_OVERDUE", "UPDATE_AVAILABLE" ->
                                    IconSystemUpdate
                                "HIGH_RISK_PERMISSIONS",
                                "MANY_PERMISSIONS" ->
                                    IconVerifiedUser
                                else -> IconErrorOutline
                            },
                            tint = if (
                                issue.severity ==
                                SharedAppHealthSeverityUrgent
                            ) {
                                appErrorColorEntry()
                            } else {
                                appPrimaryColorEntry()
                            },
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSmallSemiBoldTextEntry(issue.title + "（" +
                                    issue.severity.label + "）")
                            AppBodyTextEntry(
                                issue.detail,
                                color = appOnSurfaceVariantColorEntry()
                            )
                            // health-issue-
                            // actions (v10.360.0):
                            // the data layer's
                            // own next step,
                            // finally wired.
                            SpacerH6Entry()
                            AppOutlinedButtonEntry(
                                onClick = {
                                    when (issue.kind.name) {
                                        "UPDATE_OVERDUE",
                                        "UPDATE_AVAILABLE",
                                        "SIZE_MISMATCH" -> {
                                            if (entry.app.isExternal) {
                                                onApp(entry.app)
                                            } else {
                                                val dl =
                                                    state.downloads[entry.app.id]
                                                when {
                                                    dl is DownloadState.ReadyToInstall -> {
                                                        state.installEntry(entry.app)
                                                        healthFeedback =
                                                            healthActionFeedbackText(
                                                                3,
                                                                entry.app.name,
                                                                "",
                                                            )
                                                    }
                                                    dl is DownloadState.Downloading ||
                                                        dl == DownloadState.Queued ||
                                                        dl is DownloadState.Verifying -> {
                                                        healthFeedback =
                                                            healthActionFeedbackText(
                                                                1,
                                                                entry.app.name,
                                                                "",
                                                            )
                                                    }
                                                    else -> {
                                                        state.downloadEntry(entry.app)
                                                        val after =
                                                            state.downloads[entry.app.id]
                                                        healthFeedback =
                                                            if (after is DownloadState.Failed) {
                                                                healthActionFeedbackText(
                                                                    2,
                                                                    entry.app.name,
                                                                    after.reason,
                                                                )
                                                            } else {
                                                                healthActionFeedbackText(
                                                                    0,
                                                                    entry.app.name,
                                                                    "",
                                                                )
                                                            }
                                                    }
                                                }
                                            }
                                        }
                                        "HIGH_RISK_PERMISSIONS",
                                        "MANY_PERMISSIONS" -> {
                                            openAppSettings(
                                                healthContext,
                                                entry.app.packageName,
                                            )
                                            healthFeedback =
                                                healthActionFeedbackText(
                                                    4,
                                                    entry.app.name,
                                                    "",
                                                )
                                        }
                                        else -> onApp(entry.app)
                                    }
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    issue.actionLabel
                                )
                            }
                        }
                    }
                }
                val feedbackText = healthFeedback
                if (feedbackText != null) {
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        feedbackText,
                        color = appPrimaryColorEntry()
                    )
                }
            }
            SpacerH12Entry()
            AppCenterRowEntry(
                horizontalArrangement = PageSpacedBy10,
            ) {
                AppOutlinedButtonEntry(
                    onClick = { onApp(entry.app) },
                ) { AppPlainTextEntry("看详情") }
                InstallButtonEntry(
                    app = entry.app,
                    installed = entry.installed,
                    download = state.downloads[entry.app.id]
                        ?: SharedDownloadIdle,
                    onDownload = { state.downloadEntry(entry.app) },
                    onInstall = { state.installEntry(entry.app) },
                    onOpen = { state.openEntry(entry.app) },
                    onCancel = { state.cancelDownloadEntry(entry.app) }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// 智能推荐 (local smart recommendations, data engine)
// ---------------------------------------------------------------------

private inline fun recommendationSignals(state: StoreState): RecommendationSignals {
    // Perf (v6.57.0): filter + associate and filter +
    // map + toSet were multi-pass; fill the map and
    // set directly (later rating still wins).
    val ratings =
        linkedHashMapEntry<String, Int>(state.ratingNotes.sizeEntry() * 2)
    for (note in state.ratingNotes) {
        if (note.hasRating) ratings[note.appId] = note.rating
    }
    // Perf (v10.14.0): central installed pairs;
    // the signals only count installed ids per
    // category/author, so set order never showed.
    // Same ids, same recommendations.
    val installedPairs = state.installedPairsEntry()
    val installedIds =
        linkedHashSetEntry<String>(installedPairs.sizeEntry() * 2)
    for ((app, _) in installedPairs) {
        installedIds.addEntry(app.id)
    }
    return RecommendationSignals(
        favoriteIds = state.favorites,
        ratings = ratings,
        installedIds = installedIds,
        recentlyViewedIds = state.recentlyViewed,
        hiddenIds = state.hiddenRecommendIds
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
    val hidden: Set<String>,
    val day: Long,
    val result:
        RecommendationResult
)

private val recommendCache =
    hashMapEntry<Int, RecommendCacheEntry>()

private inline fun recommendCached(
    state: StoreState,
    limit: Int,
): RecommendationResult {
    val day = todayEpochDayEntry()
    val cached = recommendCache[limit]
    if (cached != null &&
        cached.apps === state.apps &&
        cached.favorites === state.favorites &&
        cached.ratingNotes === state.ratingNotes &&
        cached.installedTick == state.installedTick &&
        cached.recentlyViewed === state.recentlyViewed &&
        cached.hidden === state.hiddenRecommendIds &&
        cached.day == day
    ) {
        return cached.result
    }
    val built = LocalRecommendationEngine.recommendLocalRecommendationEngineEntry(
        state.apps, recommendationSignals(state),
        limit = limit
    )
    recommendCache[limit] = RecommendCacheEntry(
        state.apps, state.favorites,
        state.ratingNotes, state.installedTick,
        state.recentlyViewed, state.hiddenRecommendIds,
        day, built
    )
    return built
}

@Composable
private fun RecommendCard(
    state: StoreState,
    rec: AppRecommendation,
    onApp: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
    // recommend-hide (v10.372.0): only the
    // recommend page passes this; the home
    // strip card keeps its old shape.
    onHide: (() -> Unit)? = null,
) {
    AppCardEntry(
        onClick = { onApp(rec.app) },
        modifier = modifier,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPadding16 {
            AppCenterRowEntry() {
                AppIconEntry(rec.app, size = 52)
                SpacerW12Entry()
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    // Slim (v4.4.0): cap lines like the featured
                    // cards/AppRow; unlimited intro made the
                    // horizontal cards uneven heights.
                    AppTitleSemiBoldTextEntry(
                        rec.app.name,
                        maxLines = 2,
                        overflow = SharedOverflowEllipsis
                    )
                    AppSmallTextEntry(
                        rec.app.category + " · ${rec.app.versionName}" +
                            " · ${formatSizeEntry(rec.app.apkSize)}" +
                            " · ${formatAgeEntry(rec.app.publishedAt)}",
                        color = appOnSurfaceVariantColorEntry(),
                        maxLines = 2,
                        overflow = SharedOverflowEllipsis
                    )
                }
                if (rec.app.id in state.favorites) {
                    AppDescribedIconEntry(
                        IconFavorite,
                        contentDescription = "已收藏",
                        tint = appErrorColorEntry(),
                        modifier = SharedSize18
                    )
                }
            }
            if (rec.app.intro.isNotBlankEntry()) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    rec.app.intro,
                    color = appOnSurfaceVariantColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis
                )
            }
            SpacerH8Entry()
            for (reason in rec.reasons.takeEntry(2)) {
                Row {
                    AppIconEntry(
                        IconAutoAwesome,
                        tint = appPrimaryColorEntry(),
                        modifier = SharedSize16
                    )
                    SpacerW6Entry()
                    AppSmallTextEntry(
                        reason.text,
                        color = appPrimaryColorEntry(),
                        modifier = sharedWeightEntry(1f)
                    )
                }
                SpacerH2Entry()
            }
            SpacerH8Entry()
            InstallButtonEntry(
                app = rec.app,
                installed = state.installedEntry(rec.app),
                download = state.downloads[rec.app.id]
                    ?: SharedDownloadIdle,
                onDownload = { state.downloadEntry(rec.app) },
                onInstall = { state.installEntry(rec.app) },
                onOpen = { state.openEntry(rec.app) },
                onCancel = { state.cancelDownloadEntry(rec.app) }
            )
            if (onHide != null) {
                AppTextButtonEntry(
                    onClick = { onHide() },
                ) {
                    AppIconEntry(
                        IconClose,
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry(
                        recommendHideButtonText()
                    )
                }
            }
        }
    }
}

/** Home smart-recommendation strip (v1.6.0). */
@Composable
internal fun SmartRecommendSection(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onOpenAll: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val result = rememberEntry(
        state.apps, state.favorites, state.ratingNotes,
        state.installedTick, state.recentlyViewed,
        state.hiddenRecommendIds,
    ) {
        // Perf (v10.17.0): shared re-entry cache;
        // returning home re-ran the whole
        // recommendation. Same items, same order.
        recommendCachedEntry(state, limit = 8)
    }
    if (result.items.isEmptyEntry()) return
    Column {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                SectionTitleEntry("为你推荐")
            }
            AppTextButtonEntry(
                onClick = {
                    hapticsTickEntry()
                    onOpenAll()
                },
            ) { AppPlainTextEntry("查看全部") }
        }
        ScrollbarLazyRowEntry(
            horizontalArrangement = SpacedBy12,
            contentPadding = RowContentPadding2,
            modifier = SharedFillMaxWidth,
        ) {
            itemsEntry(result.items, key = { "rec-${it.app.listKey}" }, contentType = { "app" }) { rec ->
                RecommendCard(
                    state,
                    rec,
                    onApp,
                    modifier = Modifier.widthInEntry(min = 240.dpEntry(), max = 300.dpEntry())
                )
            }
        }
    }
}

@Composable
internal fun SmartRecommendScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.21.0): sort chips deleted, fixed overall
    // order. v10.288.0: batches of fifteen over the
    // same ranked list; batch 0 is the old first
    // fifteen, 换一批 walks the rest in order.
    var recBatch by rememberSaveableZeroIntState()
    // recommend-hide (v10.372.0): the last
    // hidden app, for the feedback + undo row.
    var lastHiddenId by rememberNullState<String>()
    var lastHiddenName by rememberNullState<String>()
    // recommend-hidden-list (v10.489.0):
    // expand the hidden picks one by one
    // and restore just one; feedback
    // survives restoring the last one.
    var hiddenExpanded by rememberFalseStateEntry()
    var hiddenFeedback by rememberNullState<String>()
    val result = rememberEntry(
        state.apps, state.favorites, state.ratingNotes,
        state.installedTick, state.recentlyViewed,
        state.hiddenRecommendIds,
    ) {
        // Perf (v10.17.0): shared re-entry cache,
        // same as the home strip. Same items.
        recommendCachedEntry(state, limit = 90)
    }
    // recommend-hidden-list (v10.489.0):
    // one split serves the count row, the
    // rows and the remaining count:
    // in-catalog hidden + gone ids =
    // hidden total. An unloaded catalog
    // lists nothing and fakes no delisted
    // ids. Name order, gone ids by id.
    val hiddenPair = rememberEntry(
        state.apps, state.hiddenRecommendIds,
    ) {
        val inCatalog = arrayListEntry<CatalogApp>()
        val gone = arrayListEntry<String>()
        if (state.apps.isNotEmptyEntry()) {
            val foundIds = linkedHashSetEntry<String>(
                state.hiddenRecommendIds.sizeEntry() * 2 + 2
            )
            for (app in state.apps) {
                if (app.id in state.hiddenRecommendIds) {
                    inCatalog.addEntry(app)
                    foundIds.addEntry(app.id)
                }
            }
            for (id in state.hiddenRecommendIds) {
                if (id !in foundIds) {
                    gone.addEntry(id)
                }
            }
            inCatalog.sortByEntry { it.name }
            gone.sortByEntry { it }
        }
        inCatalog to gone
    }
    val hiddenApps = hiddenPair.firstEntry()
    val hiddenGoneIds = hiddenPair.secondEntry()
    val shown = result.items
    AppColumnFillMaxSize {
        SubTopBarEntry("为你推荐", onBack)
        // recommend-hidden-list (v10.489.0):
        // all-hidden no longer dead-ends in a
        // restore-all-only empty state; it
        // falls through to the list below,
        // which names every hidden pick.
        // Feedback also keeps the page after
        // the last restore. Only a truly
        // empty page (nothing hidden, no
        // feedback) keeps the refresh state,
        // so an unloaded catalog never fakes
        // delisted hidden picks.
        if (result.items.isEmptyEntry() &&
            hiddenFeedback == null &&
            !(state.apps.isNotEmptyEntry() &&
                state.hiddenRecommendIds.isNotEmptyEntry())
        ) {
            EmptyStateEntry(
                icon = IconAutoAwesome,
                title = "暂时没有可推荐的",
                subtitle = "目录里没装、没收藏的 App 都推完了，" +
                    "或者目录还没加载出来。刷新目录后再来看看。",
                actionLabel = "刷新目录",
                onAction = { state.refreshEntry() }
            )
            return@AppColumnFillMaxSize
        }
        AppPageList {
            // recommend-taste-profile
            // (v10.362.0): the engine's
            // TasteProfile was computed on
            // every recommend() and never
            // shown. Same ranking, same
            // batches; the card only says
            // what the ranking is based on.
            // Category scores are weighted
            // affinity, labeled as such,
            // never app counts.
            if (shown.isNotEmptyEntry()) {
            itemEntry(key = "recommend-taste-profile", contentType = "recommend-taste-profile") {
                val profile = result.profile
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding16 {
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconAutoAwesome,
                                tint = appOnPrimaryContainerColorEntry(),
                                modifier = SharedSize28
                            )
                            SpacerW10Entry()
                            AppHeadlineBoldTextEntry(
                                tasteProfileTitleText(
                                    profile.isColdStart
                                ),
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        SpacerH8Entry()
                        if (profile.isColdStart) {
                            AppBodyTextEntry(
                                "先按质量和活跃度推荐。" +
                                    "收藏几个 App、给用过的" +
                                    "打分，推荐会越来越对味。" +
                                    "全程在本机计算，不上传。",
                                color = appOnPrimaryContainerColorEntry()
                            )
                        } else {
                            AppBodyTextEntry(
                                tasteSignalText(
                                    profile.favoriteCount,
                                    profile.ratedCount,
                                    profile.highRatedCount,
                                    profile.installedCount
                                ),
                                color = appOnPrimaryContainerColorEntry()
                            )
                            if (profile.topCategories.isNotEmptyEntry()) {
                                SpacerH10Entry()
                                AppTitleBoldTextEntry(
                                    "偏爱分类",
                                    color = appOnPrimaryContainerColorEntry()
                                )
                                SpacerH6Entry()
                                val topScore = profile.topCategories[0].secondEntry().coerceAtLeastEntry(1)
                                for (pair in profile.topCategories.takeEntry(3)) {
                                    StatBarEntry(
                                        pair.firstEntry(),
                                        "偏爱度 " + pair.secondEntry(),
                                        pair.secondEntry().toFloatEntry() / topScore.toFloatEntry()
                                    )
                                    SpacerH8Entry()
                                }
                                AppSmallTextEntry(
                                    "偏爱度按收藏、4 星以上" +
                                        "评分和已装加权，" +
                                        "不是 App 个数。",
                                    color = appOnPrimaryContainerColorEntry()
                                )
                            }
                            if (profile.topAuthors.isNotEmptyEntry()) {
                                SpacerH8Entry()
                                AppBodyTextEntry(
                                    tasteAuthorsText(
                                        profile.topAuthors
                                    ),
                                    color = appOnPrimaryContainerColorEntry()
                                )
                            }
                        }
                    }
                }
            }
            }
            if (shown.isEmptyEntry() &&
                state.hiddenRecommendIds.isNotEmptyEntry()
            ) {
                itemEntry(key = "recommend-all-hidden", contentType = "recommend-all-hidden") {
                    InfoCard(
                        "推荐都被你藏起来了",
                        "下面就是你藏起来的全部，" +
                            "可以逐个恢复，也可以全部恢复。" +
                            "恢复的以后可能再推给你，" +
                            "不保证马上出现。"
                    )
                }
            }
            if (hiddenFeedback != null) {
                itemEntry(key = "recommend-hidden-restored", contentType = "recommend-hidden-restored") {
                    AppBodySemiBoldTextEntry(
                        hiddenFeedback ?: "",
                        color = appPrimaryColorEntry(),
                        modifier = SharedFillMaxWidth
                    )
                }
            }
            if (shown.isEmptyEntry() &&
                state.hiddenRecommendIds.isEmptyEntry() &&
                hiddenFeedback != null
            ) {
                itemEntry(key = "recommend-empty-after-restore", contentType = "recommend-empty-after-restore") {
                    AppColumnEntry(
                        modifier = SharedFillMaxWidth
                    ) {
                        AppBodyTextEntry(
                            "暂时没有可推荐的，" +
                                "目录里没装、没收藏的 App " +
                                "都推完了。刷新目录后再来看看。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH8Entry()
                        AppOutlinedButtonEntry(
                            onClick = { state.refreshEntry() },
                        ) {
                            AppPlainTextEntry("刷新目录")
                        }
                    }
                }
            }
            if (lastHiddenName != null) {
                itemEntry(key = "recommend-hidden-feedback", contentType = "recommend-hidden-feedback") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth
                    ) {
                        AppBodySemiBoldTextEntry(
                            recommendHiddenFeedbackText(
                                lastHiddenName ?: ""
                            ),
                            color = appPrimaryColorEntry(),
                            modifier = sharedWeightEntry(1f)
                        )
                        AppTextButtonEntry(
                            onClick = {
                                val hiddenId = lastHiddenId
                                if (hiddenId != null) {
                                    state.unhideRecommend(
                                        hiddenId
                                    )
                                }
                                lastHiddenId = null
                                lastHiddenName = null
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry("撤销")
                        }
                    }
                }
            }
            if (state.hiddenRecommendIds.isNotEmptyEntry()) {
                itemEntry(key = "recommend-hidden-count", contentType = "recommend-hidden-count") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth
                    ) {
                        AppBodyTextEntry(
                            recommendHiddenCountText(
                                hiddenApps.sizeEntry(),
                                state.hiddenRecommendIds
                                    .sizeEntry(),
                            ),
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = sharedWeightEntry(1f)
                        )
                        if (shown.isNotEmptyEntry()) {
                            AppTextButtonEntry(
                                onClick = {
                                    hiddenExpanded =
                                        !hiddenExpanded
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    recommendHiddenToggleText(
                                        hiddenExpanded
                                    )
                                )
                            }
                        }
                        AppTextButtonEntry(
                            onClick = {
                                state.restoreAllRecommend()
                                lastHiddenId = null
                                lastHiddenName = null
                                hiddenExpanded = false
                                hiddenFeedback = null
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry("全部恢复")
                        }
                    }
                }
                // recommend-hidden-list
                // (v10.489.0): all-hidden shows
                // the list outright; otherwise
                // the toggle above expands it.
                // Each row restores just itself.
                if (hiddenExpanded ||
                    shown.isEmptyEntry()
                ) {
                    itemsEntry(hiddenApps, key = { "rechidden-${it.listKey}" }, contentType = { "hidden-app" }) { app ->
                        AppCardEntry(
                            onClick = { onApp(app) },
                            modifier = SharedFillMaxWidth,
                            shape = appLargeShapeEntry(),
                            containerColor = appSurfaceContainerLowColorEntry(),
                        ) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPaddingH14V10
                            ) {
                                AppIconEntry(app, size = 44)
                                SpacerW10Entry()
                                AppColumnEntry(
                                    modifier = sharedWeightEntry(1f)
                                ) {
                                    AppTitleSemiBoldTextEntry(
                                        app.name
                                    )
                                    AppSmallTextEntry(
                                        app.category + " · " +
                                            app.versionName,
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        val remaining =
                                            state.hiddenRecommendIds
                                                .sizeEntry() - 1
                                        hiddenFeedback =
                                            recommendHiddenRestoredText(
                                                app.name,
                                                remaining,
                                            )
                                        if (lastHiddenId ==
                                            app.id
                                        ) {
                                            lastHiddenId = null
                                            lastHiddenName = null
                                        }
                                        state.unhideRecommend(
                                            app.id
                                        )
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        recommendHiddenRestoreButtonText()
                                    )
                                }
                            }
                        }
                    }
                    itemsEntry(hiddenGoneIds, key = { "rechiddengone-$it" }, contentType = { "hidden-gone" }) { goneId ->
                        AppCardEntry(
                            modifier = SharedFillMaxWidth,
                            shape = appLargeShapeEntry(),
                            containerColor = appSurfaceContainerLowColorEntry(),
                        ) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPaddingH14V10
                            ) {
                                AppColumnEntry(
                                    modifier = sharedWeightEntry(1f)
                                ) {
                                    AppTitleSemiBoldTextEntry(
                                        goneId
                                    )
                                    AppSmallTextEntry(
                                        recommendHiddenGoneRowText(),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        val remaining =
                                            state.hiddenRecommendIds
                                                .sizeEntry() - 1
                                        hiddenFeedback =
                                            recommendHiddenGoneRestoredText(
                                                goneId,
                                                remaining,
                                            )
                                        if (lastHiddenId ==
                                            goneId
                                        ) {
                                            lastHiddenId = null
                                            lastHiddenName = null
                                        }
                                        state.unhideRecommend(
                                            goneId
                                        )
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        recommendHiddenRestoreButtonText()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val batchCount = (shown.sizeEntry() + 14) / 15
            val batch = if (batchCount > 0) {
                recBatch % batchCount
            } else {
                0
            }
            val shownRec = arrayListEntry<AppRecommendation>(15)
            var recIndex = batch * 15
            while (recIndex < shown.sizeEntry() &&
                shownRec.sizeEntry() < 15
            ) {
                shownRec.addEntry(shown[recIndex])
                recIndex++
            }
            if (batchCount > 1) {
                itemEntry(key = "recommend-next-batch", contentType = "recommend-next-batch") {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth
                    ) {
                        AppBodySemiBoldTextEntry(
                            "第 ${batch + 1} / $batchCount 批" +
                                " · 共 ${shown.sizeEntry()} 个",
                            modifier = sharedWeightEntry(1f)
                        )
                        AppOutlinedButtonEntry(
                            onClick = {
                                recBatch = batch + 1
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconRefresh,
                                modifier = SharedSize18
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("换一批")
                        }
                    }
                }
            }
            itemsEntry(shownRec, key = { "recpage-${it.app.listKey}" }, contentType = { "app" }) { rec ->
                RecommendCard(
                    state,
                    rec,
                    onApp,
                    modifier = SharedFillMaxWidth,
                    onHide = {
                        lastHiddenId = rec.app.id
                        lastHiddenName = rec.app.name
                        hiddenFeedback = null
                        state.hideRecommend(rec.app)
                    }
                )
            }
        }
    }
}

// ---------------------------------------------------------------------
// 流量统计 + 下载历史导出 (traffic stats + history export)
// ---------------------------------------------------------------------

@Composable
internal fun TrafficStatsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var tick by rememberZeroIntStateEntry()
    var note by rememberNullState<String>()
    var confirmClear by rememberFalseStateEntry()
    // traffic-day-detail (v10.397.0):
    // the day label picked in the
    // last-14-days chart, null = none.
    var selectedTrafficDay by
        rememberSaveableNullState<String>()
    // traffic-budget (v10.466.0):
    // the saved last-30-days limit,
    // read once from this device;
    // picking a step saves it back
    // and updates the card in place
    // (no tick, so the ranking
    // below keeps its expand state).
    var budgetMb by rememberEntry {
        mutableStateEntry(
            V12Prefs.trafficBudgetMb(context)
        )
    }
    var budgetNote by rememberNullState<String>()
    // traffic-top-rest (v10.491.0): the
    // board lists the data layer's top
    // 10; the old expand-past-15 button
    // could never appear and is gone,
    // the remainder aggregate below
    // the board replaces it.
    @Suppress("UNUSED_EXPRESSION")
    tick
    val stats = rememberEntry(tick) { DownloadTrafficStore.statsDownloadTrafficStoreEntry(context) }
    val records = rememberEntry(tick) { DownloadRecords.listDownloadRecordsEntry(context) }
    // Perf (v10.12.0): central name index; the
    // traffic page rebuilt it on every entry.
    // Same lookups.
    val byName = state.appsByNameEntry()
    val currentKind = rememberEntry(tick) {
        DownloadTrafficStore.currentNetworkKindDownloadTrafficStoreEntry(context)
    }
    // Perf (v10.10.0): remembered until the page
    // refreshes (tick), not re-asked per recomposition.
    val online = rememberEntry(tick) {
        NetworkCheck.isOnlineNetworkCheckEntry(context)
    }

    if (confirmClear) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClear = false },
            title = { AppPlainTextEntry("清掉流量记录？") },
            text = {
                AppPlainTextEntry(
                    "会删掉 ${stats.totalCount} 条下载流量记录，" +
                        "统计会从零开始。下载历史本身不受影响，" +
                        "删了不能恢复。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        DownloadTrafficStore.clearDownloadTrafficStoreEntry(context)
                        confirmClear = false
                        selectedTrafficDay = null
                        tick++
                        note = "流量记录已清掉，之后的新下载会重新开始记。"
                        hapticsDoubleClickEntry()
                    },
                ) { AppPlainTextEntry("清掉") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { confirmClear = false },
                ) { AppPlainTextEntry("取消") }
            }
        )
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("流量统计", onBack)
        AppPageList {
            itemEntry(key = "traffic-now", contentType = "traffic-now") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppCenterRowEntry() {
                            AppIconEntry(
                                if (
                                    currentKind ==
                                    SharedTrafficNetworkKindWifi ||
                                    currentKind ==
                                    SharedTrafficNetworkKindEthernet
                                ) {
                                    IconWifi
                                } else {
                                    IconSignalCellularAlt
                                },
                                tint = appOnPrimaryContainerColorEntry(),
                                modifier = SharedSize28
                            )
                            SpacerW10Entry()
                            AppHeadlineBoldTextEntry(
                                when {
                                    state.offlineMode ->
                                        "离线模式开着，不联网"
                                    !online -> "现在没网"
                                    else -> "现在连的是" +
                                        currentKind.label
                                },
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        SpacerH8Entry()
                        AppBodyTextEntry(
                            stats.summary + "\n" +
                                "今天 ${formatTrafficSizeEntry(stats.todayBytes)}" +
                                " · 近 7 天 " +
                                formatTrafficSizeEntry(stats.last7DaysBytes) +
                                " · 近 30 天 " +
                                formatTrafficSizeEntry(stats.last30DaysBytes) +
                                if (stats.totalCount > 0) {
                                    " · 平均每次 " +
                                        formatTrafficSizeEntry(
                                            stats.averageBytes,
                                        ) +
                                        " · 成功 " +
                                        formatTrafficSizeEntry(
                                            stats.successBytes,
                                        ) +
                                        " · 失败也花了 " +
                                        formatTrafficSizeEntry(
                                            stats.failedBytes
                                        )
                                } else {
                                    ""
                                },
                            color = appOnPrimaryContainerColorEntry()
                        )
                        if (note != null) {
                            SpacerH6Entry()
                            AppBodySemiBoldTextEntry(
                                note ?: "",
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                }
            }
            // traffic-budget (v10.466.0):
            // used is the same
            // last30DaysBytes the head
            // card reports; the limit is
            // only a reminder on this
            // page, downloads are never
            // blocked by it.
            itemEntry(key = "traffic-budget", contentType = "traffic-budget") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppColumnSpaced10Entry(modifier = SharedPadding18) {
                        AppTitleBoldTextEntry(
                            trafficBudgetTitleText()
                        )
                        AppBodyTextEntry(
                            trafficBudgetStatusText(
                                stats.last30DaysBytes,
                                budgetMb,
                            )
                        )
                        if (budgetMb > 0) {
                            StatBarEntry(
                                trafficBudgetBarLabelText(),
                                trafficBudgetBarValueText(
                                    stats.last30DaysBytes,
                                    budgetMb,
                                ),
                                stats.last30DaysBytes
                                    .toFloatEntry() /
                                    (budgetMb.toFloatEntry() *
                                        1024f * 1024f)
                            )
                        }
                        AppFlowRowFillSpaced8 {
                            for (optionMb in listOfEntry(
                                0, 500, 1024, 2048, 5120
                            )) {
                                AppFilterChipEntry(
                                    selected =
                                        budgetMb == optionMb,
                                    onClick = {
                                        if (budgetMb ==
                                            optionMb
                                        ) {
                                            budgetNote =
                                                trafficBudgetFeedbackText(
                                                    optionMb,
                                                    true,
                                                )
                                        } else {
                                            V12Prefs
                                                .saveTrafficBudgetMb(
                                                    context,
                                                    optionMb,
                                                )
                                            budgetMb = optionMb
                                            budgetNote =
                                                trafficBudgetFeedbackText(
                                                    optionMb,
                                                    false,
                                                )
                                        }
                                        hapticsTickEntry()
                                    },
                                    label = {
                                        AppPlainTextEntry(
                                            trafficBudgetOptionText(
                                                optionMb
                                            )
                                        )
                                    }, border = appFilterChipBorderEntry(true, budgetMb == optionMb)
                                )
                            }
                        }
                        if (budgetNote != null) {
                            AppBodySemiBoldTextEntry(
                                budgetNote ?: "",
                                color = appPrimaryColorEntry(),
                            )
                        }
                        AppSmallTextEntry(
                            trafficBudgetHintText(),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
            }
            itemEntry(key = "traffic-network", contentType = "traffic-network") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppColumnSpaced10Entry(modifier = SharedPadding18) {
                        AppTitleBoldTextEntry(
                            "按网络类型（估算）"
                        )
                        if (stats.isEmpty) {
                            AppBodyTextEntry(
                                "还没有流量记录。在商店里下完一个 App，" +
                                    "这里就会按 Wi-Fi、移动数据分开统计，" +
                                    "记的是真实下载字节。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        } else {
                            val peak = max(
                                stats.byNetwork.maxOfDirectOrNull { it.bytes }
                                    ?: 0L,
                                1L
                            )
                            for (bucket in stats.byNetwork) {
                                StatBarEntry(
                                    bucket.label,
                                    formatTrafficSizeEntry(bucket.bytes) +
                                        " · ${bucket.count} 次",
                                    bucket.bytes.toFloatEntry() / peak
                                )
                            }
                            AppSmallTextEntry(
                                DownloadTrafficStore.ESTIMATE_NOTICE,
                                color = appOnSurfaceVariantColorEntry()
                            )
                            AppOutlinedButtonEntry(
                                onClick = { confirmClear = true },
                            ) {
                                AppIconEntry(
                                    IconDeleteSweep
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("清掉流量记录")
                            }
                        }
                    }
                }
            }
            itemEntry(key = "traffic-days", contentType = "traffic-days") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppColumnSpaced8(modifier = SharedPadding18) {
                        AppTitleBoldTextEntry(
                            "近 14 天"
                        )
                        if (stats.isEmpty) {
                            AppBodyTextEntry(
                                "下过 App 之后这里按天出图。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        } else {
                            val peak = max(
                                stats.byDay.maxOfDirectOrNull { it.bytes }
                                    ?: 0L,
                                1L
                            )
                            // traffic-day-detail
                            // (v10.397.0): each day
                            // row is tappable; the
                            // detail line reads the
                            // same byDay buckets and
                            // their own byte total.
                            AppSmallTextEntry(
                                trafficDayHintText(),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            var total14 = 0L
                            for (bucket in stats.byDay) {
                                total14 += bucket.bytes
                            }
                            val dayCount =
                                stats.byDay.sizeEntry()
                            var selectedIndex = -1
                            var dayIndex = 0
                            for (bucket in stats.byDay) {
                                val index = dayIndex
                                dayIndex++
                                val selected =
                                    selectedTrafficDay ==
                                        bucket.label
                                if (selected) {
                                    selectedIndex = index
                                }
                                AppColumnEntry(
                                    modifier = SharedFillMaxWidth
                                        .thenEntry(
                                            if (selected) {
                                                Modifier.backgroundEntry(
                                                    appPrimaryContainerColorEntry(),
                                                    appLargeShapeEntry(),
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickableEntry(
                                            role = SharedRoleButton
                                        ) {
                                            selectedTrafficDay =
                                                if (selected) {
                                                    null
                                                } else {
                                                    bucket.label
                                                }
                                            hapticsTickEntry()
                                        }
                                        .thenEntry(
                                            SharedPaddingH12V10
                                        ),
                                ) {
                                    StatBarEntry(
                                        bucket.label.substringEntry(5),
                                        formatTrafficSizeEntry(bucket.bytes),
                                        bucket.bytes.toFloatEntry() / peak
                                    )
                                }
                            }
                            val detailBucket =
                                if (selectedIndex >= 0) {
                                    stats.byDay[selectedIndex]
                                } else {
                                    null
                                }
                            AppFadeVisibilityEntry(
                                detailBucket != null
                            ) {
                                if (detailBucket != null) {
                                    AppBodySemiBoldTextEntry(
                                        trafficDayDetailText(
                                            detailBucket.label,
                                            dayCount - 1 -
                                                selectedIndex,
                                            detailBucket.bytes,
                                            detailBucket.count,
                                            total14,
                                            detailBucket.bytes > 0 &&
                                                detailBucket.bytes >= peak,
                                        ),
                                        color = appPrimaryColorEntry()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (stats.byApp.isNotEmptyEntry()) {
                itemEntry(key = "traffic-top-title", contentType = "traffic-top-title") {
                    SectionTitleEntry(
                        trafficTopTitleText(
                            stats.byApp.sizeEntry(),
                            stats.byAppTotalCount,
                        )
                    )
                }
                // v6.27.0: label is an app name; two catalog
                // apps sharing a name would collide on this key
                // and crash. Index joins the key.
                itemsIndexedEntry(stats.byApp, key = { index, bucket -> "traffic-top-${bucket.label}" + "-$index" }, contentType = { _, _ -> "app" }) { _, bucket ->
                    val app = byName[bucket.label]
                    AppCardEntry(
                        onClick = { app?.letEntry(onApp) },
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedPadding16,
                        ) {
                            if (app != null) {
                                AppIconEntry(app, size = 44)
                                SpacerW12Entry()
                            }
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    bucket.label,
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppSmallTextEntry(
                                    "共 ${formatTrafficSizeEntry(bucket.bytes)}" +
                                        " · ${bucket.count} 次" +
                                        if (app == null) {
                                            "（已不在目录里）"
                                        } else {
                                            "，点开看详情"
                                        },
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppIconEntry(
                                IconDataUsage,
                                tint = appPrimaryColorEntry()
                            )
                        }
                    }
                }
            }
            if (stats.byAppTotalCount >
                stats.byApp.sizeEntry() &&
                stats.totalBytes > 0L
            ) {
                itemEntry(key = "traffic-top-rest", contentType = "traffic-top-rest") {
                    // traffic-top-rest
                    // (v10.491.0): remainder
                    // past the top 10, total
                    // minus the listed rows,
                    // same pass values.
                    var shownBytes = 0L
                    var shownTimes = 0
                    for (bucket in stats.byApp) {
                        shownBytes += bucket.bytes
                        shownTimes += bucket.count
                    }
                    val restBytes =
                        stats.totalBytes - shownBytes
                    AppBodyTextEntry(
                        trafficRestText(
                            stats.byAppTotalCount -
                                stats.byApp.sizeEntry(),
                            formatTrafficSizeEntry(
                                restBytes
                            ),
                            stats.totalCount - shownTimes,
                            ((restBytes * 100L +
                                stats.totalBytes / 2L) /
                                stats.totalBytes).toInt(),
                            "全部流量",
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            itemEntry(key = "traffic-export", contentType = "traffic-export") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            "导出下载历史"
                        )
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            "下载记录 ${records.sizeEntry()} 条、" +
                                trafficRecordsCountText(
                                    stats.totalCount
                                ) +
                                "分享文本给人看，复制 JSON 给程序读，" +
                                "复制 CSV 能进表格软件。" +
                                "导出只在你点的时候发生，不自动上传。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH12Entry()
                        AppFlowRowSpaced10V8(modifier = SharedFillMaxWidth) {
                            AppButtonEntry(
                                onClick = {
                                    shareText(
                                        context,
                                        "导出下载历史",
                                        DownloadHistoryExport
                                            .exportText(context)
                                    )
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconShare
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("分享文本")
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    note = if (tryCopyTextEntry(
                                            clipboard,
                                            DownloadHistoryExport
                                                .exportJson(context)
                                        )
                                    ) {
                                        "下载历史 JSON 已复制，" +
                                            "粘到任何地方都能存。"
                                    } else {
                                        "复制失败，文本太长或剪贴板忙，改用分享。"
                                    }
                                    hapticsDoubleClickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconContentCopy
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("复制 JSON")
                            }
                            AppOutlinedButtonEntry(
                                onClick = {
                                    note = if (tryCopyTextEntry(
                                            clipboard,
                                            DownloadHistoryExport
                                                .exportCsv(context)
                                        )
                                    ) {
                                        "流量 CSV 已复制，" +
                                            "粘进表格软件就能看。"
                                    } else {
                                        "复制失败，文本太长或剪贴板忙，改用分享。"
                                    }
                                    hapticsDoubleClickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconContentCopy
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("复制 CSV")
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
    eligibleCount: Int,
    boardKey: String,
    onApp: (CatalogApp) -> Unit,
) {
    if (rows.isEmptyEntry()) return
    // depth-board-more (v10.490.0):
    // first eight ranks, then sixteen
    // at a time up to the board limit;
    // the step count is keyed by
    // category + board, so switching
    // category starts back at eight
    // and a detail round-trip keeps
    // what was expanded.
    var shownSteps by rememberSaveableEntry(
        boardKey
    ) { mutableStateEntry(0) }
    var shownCount = 8 + shownSteps * 16
    if (shownCount > rows.sizeEntry()) {
        shownCount = rows.sizeEntry()
    }
    var nextCount = shownCount + 16
    if (nextCount > rows.sizeEntry()) {
        nextCount = rows.sizeEntry()
    }
    AppColumnSpaced10 {
        SectionTitleEntry(
            depthBoardTitleText(
                title, shownCount, eligibleCount
            )
        )
        for (row in rows.takeCachedEntry(shownCount)) {
            Column {
                AppRowEntry(
                    app = row.app,
                    pinned = row.app.origin == "curated",
                    favorite = row.app.id in state.favorites,
                    compareSelected = row.app.id in state.compareIds,
                    onToggleCompare = { state.toggleCompareEntry(row.app) },
                    // row-favorite-rest (v10.517.0)
                    onToggleFavorite = { state.toggleFavoriteEntry(row.app) },
                    installed = state.installedEntry(row.app),
                    download = state.downloads[row.app.id]
                        ?: SharedDownloadIdle,
                    onClick = { onApp(row.app) },
                    onDownload = { state.downloadEntry(row.app) },
                    onInstall = { state.installEntry(row.app) },
                    onOpen = { state.openEntry(row.app) },
                    onCancel = { state.cancelDownloadEntry(row.app) }
                )
                AppTextEntry(
                    "第 ${row.rank} 名 · ${row.metricLabel}",
                    style = sharedTextStyleEntry(8, SharedFontWeightSemiBold),
                    color = appPrimaryColorEntry(),
                    modifier = SharedPaddingStart8Top4
                )
            }
        }
        if (shownCount < rows.sizeEntry()) {
            AppOutlinedButtonEntry(
                onClick = {
                    shownSteps++
                    hapticsTickEntry()
                },
            ) {
                AppPlainTextEntry(
                    depthBoardMoreButtonText(
                        nextCount - shownCount,
                        shownCount,
                        eligibleCount,
                    )
                )
            }
        }
        if (shownCount >= rows.sizeEntry() &&
            eligibleCount > rows.sizeEntry()
        ) {
            AppBodyTextEntry(
                depthBoardCapNoteText(
                    rows.sizeEntry(), eligibleCount
                ),
                color = appOnSurfaceVariantColorEntry()
            )
        }
        if (shownSteps > 0) {
            AppTextButtonEntry(
                onClick = {
                    shownSteps = 0
                    hapticsTickEntry()
                },
            ) {
                AppPlainTextEntry(
                    depthBoardCollapseButtonText()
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
    hashMapEntry<String, CategoryBoard?>()

private inline fun categoryBoardCached(
    apps: List<CatalogApp>,
    category: String,
): CategoryBoard? {
    val day = todayEpochDayEntry()
    if (depthApps !== apps || depthDay != day) {
        depthApps = apps
        depthDay = day
        depthBoards.clearEntry()
    }
    if (depthBoards.containsKey(category)) {
        return depthBoards[category]
    }
    // depth-board-more (v10.490.0):
    // boards now carry the top 64 so
    // the page can expand past the
    // first eight; sorting already
    // ranked the whole group.
    val board = categoryBoard(
        apps, category,
        limitPerBoard = 64, trendMonths = 12
    )
    depthBoards[category] = board
    return board
}

@Composable
internal fun CategoryDepthScreen(
    state: StoreState,
    initialCategory: String? = null,
    onApp: (CatalogApp) -> Unit,
    // detail-return-origin (v10.374.0):
    // chip picks are reported up so a
    // detail round-trip returns to the
    // same category.
    onCategorySelected: (String) -> Unit = {},
    // depth-open-category (v10.447.0):
    // head-card button opens the
    // category tab with this category
    // picked, same road as the detail
    // category chip. Declared before
    // onBack so the trailing-lambda
    // call site still binds onBack.
    onOpenCategory: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.4.0): present categories and the chip
    // counts each scanned the whole catalog per category
    // on every recomposition; one remembered count table
    // now serves both.
    val categoryCounts = rememberEntry(state.apps) {
        // Perf (v10.11.0): central cache shared
        // with the category + search pages.
        state.categoryCountsEntry()
    }
    // Slim (v6.11.0): remembered on the count table.
    val present = rememberEntry(categoryCounts) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the count table identity; same order.
        presentCatsCached(categoryCounts)
    }
    var selected by rememberEntry {
        mutableStateEntry(
            initialCategory?.takeIfEntry { it in present }
                ?: present.firstDirectOrNull() ?: CATEGORIES.firstEntry()
        )
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("分类深度", onBack)
        if (present.isEmptyEntry()) {
            EmptyStateEntry(
                icon = IconInsights,
                title = "目录还没加载出来",
                subtitle = "分类深度要读目录数据，刷新目录后再来。",
                actionLabel = "刷新目录",
                onAction = { state.refreshEntry() }
            )
            return@AppColumnFillMaxSize
        }
        AppFlowRowSpaced8(modifier = SharedFillMaxWidthPaddingH16V8) {
            for (cat in present) {
                AppFilterChipEntry(
                    selected = selected == cat,
                    onClick = {
                        selected = cat
                        onCategorySelected(cat)
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            cat + " " +
                                (categoryCounts[cat] ?: 0)
                        )
                    }, border = appFilterChipBorderEntry(true, selected == cat)
                )
            }
        }
        AnimatedContentEntry(targetState = selected, label = "category-depth", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) { cat ->
            val board = rememberEntry(state.apps, cat) {
                categoryBoardCached(state.apps, cat)
            }
            if (board == null) {
                EmptyStateEntry(
                    icon = IconInsights,
                    title = "这个分类暂时是空的",
                    subtitle = "目录刷新后如果有新 App，会出现在这里。",
                    actionLabel = "刷新目录",
                    onAction = { state.refreshEntry() }
                )
                return@AnimatedContentEntry
            }
            // Slim (v6.4.0): the group filter plus two
            // counts ran uncached on every recomposition;
            // one remembered pass counts installed and
            // favourites in this category.
            val groupCounts = rememberEntry(
                state.apps, cat, state.installedTick,
                state.favorites,
            ) {
                // Perf (v10.28.0): re-entry cache
                // keyed by catalog + category + tick
                // + favorites; same two numbers.
                groupCountsCached(state, cat) ?: runEntry {
                // Perf (v10.14.0): count over the
                // category's own central list, not
                // the whole catalog; the app set is
                // the same (全部 = whole catalog).
                // Same two numbers.
                var installed = 0
                var favourites = 0
                for (app in state.categoryGroupEntry(cat)) {
                    if (state.installedEntry(app) != null) {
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
            val installedCount = groupCounts.firstEntry()
            val favCount = groupCounts.secondEntry()
            AppPageList {
                itemEntry(key = "depth-head-$cat", contentType = "depth-head-$cat") {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appPrimaryContainerColorEntry(),
                    ) {
                        AppColumnPadding18 {
                            AppCenterRowEntry() {
                                AppIconEntry(
                                    categoryIconEntry(cat),
                                    tint = appOnPrimaryContainerColorEntry(),
                                    modifier = SharedSize28
                                )
                                SpacerW10Entry()
                                AppHeadlineBoldTextEntry(
                                    cat + " · ${board.appCount}" +
                                        " 个 App",
                                    color = appOnPrimaryContainerColorEntry()
                                )
                            }
                            SpacerH8Entry()
                            AppBodyTextEntry(
                                (CATEGORY_INTROS[cat] ?: "") + "\n" +
                                    board.summary + "\n" +
                                    "精选 ${board.featuredCount} 个" +
                                    " · 官方外链 ${board.externalCount} 个" +
                                    " · 可能停更 ${board.staleCount} 个" +
                                    "\n你已装 $installedCount 个" +
                                    " · 收藏 $favCount 个" +
                                    if (board.medianBytes > 0) {
                                        " · 包大小中位 " +
                                            formatSizeEntry(board.medianBytes)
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
                                            formatAgeEntry(
                                                board.newestPublishedAt
                                            )
                                    } else {
                                        ""
                                    },
                                color = appOnPrimaryContainerColorEntry()
                            )
                            SpacerH12Entry()
                            // depth-open-category
                            // (v10.447.0): straight
                            // to this category's
                            // list instead of
                            // backing out and
                            // picking it again.
                            AppButtonEntry(
                                onClick = {
                                    hapticsTickEntry()
                                    onOpenCategory(cat)
                                },
                            ) {
                                AppPlainTextEntry(
                                    depthOpenCategoryButtonText(
                                        cat
                                    )
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "depth-trend-$cat", contentType = "depth-trend-$cat") {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnSpaced8(modifier = SharedPadding18) {
                            AppCenterRowEntry() {
                                AppIconEntry(
                                    IconBarChart,
                                    tint = appPrimaryColorEntry()
                                )
                                SpacerW8Entry()
                                AppTitleBoldTextEntry(
                                    "分类趋势 · 近 12 个月发版"
                                )
                            }
                            AppSmallTextEntry(
                                board.trend.summary + "\n" +
                                    categoryTrendCountsText(
                                        board.trend.releasedLast30Days,
                                        board.trend.releasedLast90Days,
                                        board.trend.releasedLast180Days,
                                        board.trend.releasedLast365Days,
                                        board.trend.olderThanYear,
                                        board.trend.unknownDate,
                                    ) +
                                    "每根柱是那个月发布的版本数" +
                                    "（含历史版本），看作者还在不在维护，" +
                                    "不是商店收录时间，也不是下载量。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            val peak = max(
                                board.trend.releasesPerMonth
                                    .maxOfDirectOrNull { it.count } ?: 0,
                                1
                            )
                            for (bucket in board.trend.releasesPerMonth) {
                                StatBarEntry(
                                    bucket.label,
                                    bucket.count.toStringEntry() + " 次发版",
                                    bucket.count.toFloatEntry() / peak
                                )
                            }
                        }
                    }
                }
                itemEntry(key = "depth-boards-$cat", contentType = "depth-boards-$cat") {
                    AppColumnSpaced6 {
                        RankingRowsEntry(
                            state, "活跃榜", board.activityBoard,
                            board.appCount, cat + "-activity",
                            onApp
                        )
                        RankingRowsEntry(
                            state, "质量榜", board.qualityBoard,
                            board.scoredCount, cat + "-quality",
                            onApp
                        )
                        if (board.qualityBoard.isEmptyEntry()) {
                            InfoCard(
                                title = "质量榜暂时是空的",
                                body = "这个分类的 App 还没打质量分，" +
                                    "目录刷新后会补上，不拿假分凑榜。"
                            )
                        }
                        RankingRowsEntry(
                            state, "人气榜 · 星标", board.starsBoard,
                            board.starsCount, cat + "-stars",
                            onApp
                        )
                        RankingRowsEntry(
                            state, "轻量榜 · 包最小",
                            board.smallestBoard,
                            board.sizedCount, cat + "-smallest",
                            onApp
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

private inline fun healthShownCached(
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

private inline fun healthShownStore(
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
private var groupCountsTick = -1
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

private inline fun groupCountsCached(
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

private inline fun groupCountsStore(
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

private inline fun recommendShownCached(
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
    val built = shown.takeEntry(15)
    recommendShownSource = shown
    recommendShownCache = built
    return built
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun StatBarDirect(label: String, valueText: String, fraction: Float) {
    StatBar(label, valueText, fraction)
}

@Composable
private fun RankingRowsDirect(
    state: StoreState,
    title: String,
    rows: List<CategoryRankingEntry>,
    eligibleCount: Int,
    boardKey: String,
    onApp: (CatalogApp) -> Unit,
) {
    RankingRows(
        state, title, rows, eligibleCount, boardKey, onApp
    )
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun recommendCachedEntry(
    state: StoreState,
    limit: Int,
): RecommendationResult =
    recommendCached(state, limit)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun RankingRowsEntry(
    state: StoreState,
    title: String,
    rows: List<CategoryRankingEntry>,
    eligibleCount: Int,
    boardKey: String,
    onApp: (CatalogApp) -> Unit,
) =
    RankingRowsDirect(
        state, title, rows, eligibleCount, boardKey, onApp
    )

@Composable
private fun StatBarEntry(label: String, valueText: String, fraction: Float) =
    StatBarDirect(label, valueText, fraction)
