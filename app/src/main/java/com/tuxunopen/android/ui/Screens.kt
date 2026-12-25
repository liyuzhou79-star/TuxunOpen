@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedButton
import com.tuxunopen.android.data.SearchHistoryStore
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.intentEntry
import com.tuxunopen.android.data.updatesShareText
import com.tuxunopen.android.data.homeShelfTitleText
import com.tuxunopen.android.data.appSizeSortKey
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.categoryDownloadButtonText
import com.tuxunopen.android.data.categoryDownloadConfirmText
import com.tuxunopen.android.data.categoryDownloadConfirmButtonText
import com.tuxunopen.android.data.categoryDownloadQueuedText
import com.tuxunopen.android.data.ignoreAllUpdatesButtonText
import com.tuxunopen.android.data.ignoreAllUpdatesConfirmText
import com.tuxunopen.android.data.ignoreAllUpdatesConfirmButtonText
import com.tuxunopen.android.data.updatesAllButtonText
import com.tuxunopen.android.data.updatesAllConfirmText
import com.tuxunopen.android.data.updatesAllConfirmButtonText
import com.tuxunopen.android.data.updatesAllQueuedText
import com.tuxunopen.android.data.sharedSearchNoteText
import com.tuxunopen.android.data.selectedSearchNoteText
import com.tuxunopen.android.data.marketSearchNoteText
import com.tuxunopen.android.data.droppedSearchNoteText
import com.tuxunopen.android.data.updatesSmallHintText
import com.tuxunopen.android.data.updatesUnknownSizeSuffixText
import com.tuxunopen.android.data.restoreIgnoredButtonText
import com.tuxunopen.android.data.restoreIgnoredConfirmText
import com.tuxunopen.android.data.restoreIgnoredConfirmButtonText
import com.tuxunopen.android.data.savedSearchRenameDialogText
import com.tuxunopen.android.data.savedSearchRenameFeedbackText
import com.tuxunopen.android.data.savedSearchRenameDuplicateText
import com.tuxunopen.android.data.savedSearchCapText
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.categorySubscribeChipText
import com.tuxunopen.android.data.categorySubscribeFeedbackText
import com.tuxunopen.android.data.searchResultSplitText
import com.tuxunopen.android.data.voiceSearchPromptText
import com.tuxunopen.android.data.voiceSearchFilledText
import com.tuxunopen.android.data.voiceSearchFeedbackText
import com.tuxunopen.android.data.showEntry

import com.tuxunopen.android.data.searchSearchMatchEntry
import com.tuxunopen.android.data.suggestionsSearchMatchEntry

import com.tuxunopen.android.data.catalogSearchFilterEntry
import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.catalogActivityScoreEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.recentFavoriteButtonText
import com.tuxunopen.android.data.recentFavoriteConfirmText
import com.tuxunopen.android.data.recentFavoriteFeedbackText
import com.tuxunopen.android.data.recentClearConfirmText
import com.tuxunopen.android.data.recentClearConfirmButtonText
import com.tuxunopen.android.data.recentClearFeedbackText
import com.tuxunopen.android.data.recentViewedTitleText
import com.tuxunopen.android.data.recentViewedHintText
import com.tuxunopen.android.data.recentViewedExpandText
import com.tuxunopen.android.data.searchHistoryTitleText
import com.tuxunopen.android.data.searchHistoryHintText
import com.tuxunopen.android.data.searchHistoryPausedEmptyText
import com.tuxunopen.android.data.searchHistoryClearConfirmText
import com.tuxunopen.android.data.searchHistoryClearConfirmButtonText
import com.tuxunopen.android.data.searchHistoryRemovedFeedbackText
import com.tuxunopen.android.data.searchHistoryClearedFeedbackText
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.valuesEntry
import com.tuxunopen.android.data.lastIndexEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.hashSetEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedHomeSectionActivePicks
import com.tuxunopen.android.data.SharedHomeSectionAutoNew
import com.tuxunopen.android.data.SharedHomeSectionCategoryGrid
import com.tuxunopen.android.data.SharedHomeSectionCategoryLists
import com.tuxunopen.android.data.SharedHomeSectionCurated
import com.tuxunopen.android.data.SharedHomeSectionDescriptionRich
import com.tuxunopen.android.data.SharedHomeSectionExternal
import com.tuxunopen.android.data.SharedHomeSectionFeaturedCards
import com.tuxunopen.android.data.SharedHomeSectionFreshWeek
import com.tuxunopen.android.data.SharedHomeSectionHealthyPicks
import com.tuxunopen.android.data.SharedHomeSectionNewlyAdded
import com.tuxunopen.android.data.SharedHomeSectionPermissionLight
import com.tuxunopen.android.data.SharedHomeSectionPermissivePicks
import com.tuxunopen.android.data.SharedHomeSectionPopular
import com.tuxunopen.android.data.SharedHomeSectionProfileComplete
import com.tuxunopen.android.data.SharedHomeSectionQuickEntries
import com.tuxunopen.android.data.SharedHomeSectionRandomPick
import com.tuxunopen.android.data.SharedHomeSectionRecentlyUpdated
import com.tuxunopen.android.data.SharedHomeSectionRecentlyViewed
import com.tuxunopen.android.data.SharedHomeSectionScreenshotRich
import com.tuxunopen.android.data.SharedHomeSectionSmallApps
import com.tuxunopen.android.data.SharedHomeSectionTodayPick
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.addAllEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toLongEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchEntry

import com.tuxunopen.android.data.nowMillisEntry

import androidx.compose.runtime.Immutable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import android.app.Activity
import android.content.ActivityNotFoundException
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.InputChip
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.style.TextOverflow
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.toSetEntry
import com.tuxunopen.android.data.HomeSection
import com.tuxunopen.android.data.SavedSearch
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.catalogQualityComparator
import com.tuxunopen.android.data.SearchMatch
import com.tuxunopen.android.data.isFreshThisWeek
import com.tuxunopen.android.data.isPermissionLight
import com.tuxunopen.android.data.isPermissiveLicense
import com.tuxunopen.android.data.isSmallApp
import com.tuxunopen.android.data.isPopularApp
import com.tuxunopen.android.data.isScreenshotRich
import com.tuxunopen.android.data.isProfileComplete
import com.tuxunopen.android.data.isDescriptionRich
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.sortByDescendingEntry
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.sortByIntDescendingEntry
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.maxEntry
import com.tuxunopen.android.data.takeIfEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.getOrNullEntry
import com.tuxunopen.android.data.getOrPutEntry
import com.tuxunopen.android.data.randomAvoidingEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.sortWithEntry
import com.tuxunopen.android.data.removeAtEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.mapOfEntry
import com.tuxunopen.android.data.repeatEntry
import com.tuxunopen.android.data.alsoEntry
import com.tuxunopen.android.data.runEntry

/** Curated （精选） apps pinned first; input order kept inside each
 *  group, so the chosen sort mode still applies within both groups. */
internal fun pinCuratedFirst(
    apps: List<CatalogApp>,
    category: String? = null,
): List<CatalogApp> {
    // Perf (v6.32.0): one partition pass instead of a
    // stable sort of the whole category just to move
    // curated apps first. Same order inside each group
    // as the stable sort gave.
    // Perf (v6.45.0): the category page used to filter
    // the catalog into an intermediate list first, then
    // partition that list again. A non-null [category]
    // (other than "全部") now filters inside the same
    // pass; the resulting list is identical.
    // User order (v6.94.0): 全部 = newest first by
    // publishedAt, no curated pinning; undated last,
    // ties keep catalog order (stable sort).
    if (category == "全部") {
        val all = arrayListEntry<CatalogApp>(apps.sizeEntry())
        all.addAllEntry(apps)
        all.sortByDescendingEntry { it.publishedAt ?: "" }
        return all
    }
    // Perf (v7.4.0): curated entries number in
    // the dozens; presize instead of growing.
    val curated = arrayListEntry<CatalogApp>(64)
    val rest = arrayListEntry<CatalogApp>(apps.sizeEntry())
    for (app in apps) {
        if (category != null && category != "全部" &&
            app.category != category
        ) {
            continue
        }
        if (app.origin == "curated") {
            curated.addEntry(app)
        } else {
            rest.addEntry(app)
        }
    }
    curated.addAllEntry(rest)
    return curated
}

/** Home section lists (v6.5.0): every apps-only section in one
 *  holder, filled by a single bucketing pass over the catalog
 *  instead of seventeen remembers each filtering/sorting it. */
@Immutable
private data class HomeLists(
    val preloadUrls: List<String>,
    val featuredPool: List<CatalogApp>,
    val recent: List<CatalogApp>,
    val popular: List<CatalogApp>,
    val gridCategories: List<String>,
    val shotRich: List<CatalogApp>,
    val descRich: List<CatalogApp>,
    val profileComplete: List<CatalogApp>,
    val active: List<CatalogApp>,
    val fresh: List<CatalogApp>,
    val light: List<CatalogApp>,
    val permissive: List<CatalogApp>,
    val smallApps: List<CatalogApp>,
    val curatedTop: List<CatalogApp>,
    val external: List<CatalogApp>,
    val newAuto: List<CatalogApp>,
    val categoryGroups: List<Pair<String, List<CatalogApp>>>,
    val byId: Map<String, CatalogApp>,
    // Perf (v9.2.0): counted in the one home
    // bucketing pass; the hero card and the
    // category grid each used to rescan all
    // 2919 apps for these two numbers.
    val externalCount: Int,
    val categoryCounts: Map<String, Int>,
    // home-shelf-total (v10.492.0):
    // qualifying-pool size behind each
    // top-five shelf, counted in the
    // same bucketing pass that picked
    // the rows, so titles can state
    // shown vs total. External reuses
    // externalCount above.
    val recentTotal: Int,
    val popularTotal: Int,
    val shotRichTotal: Int,
    val descRichTotal: Int,
    val profileCompleteTotal: Int,
    val activeTotal: Int,
    val freshTotal: Int,
    val lightTotal: Int,
    val permissiveTotal: Int,
    val smallAppsTotal: Int,
    val curatedTotal: Int,
    val newAutoTotal: Int
)

// Perf (v10.12.0): the home shelves were only
// remembered inside the page, so leaving the tab
// and coming back (or returning from a detail)
// re-bucketed and re-sorted the whole catalog.
// One central copy keyed by the catalog list's
// identity plus the visible-section list; a
// catalog refresh or a layout change rebuilds
// once. Same sections, same apps, same order.
private object HomeListsCache {
    private var source: List<CatalogApp>? = null
    private var sections:
        List<HomeSection>? =
        null
    private var lists: HomeLists? = null

    fun get(
        apps: List<CatalogApp>,
        visible: List<
            HomeSection,
        >,
    ): HomeLists? {
        val cached = lists
        return if (cached != null &&
            source === apps && sections == visible
        ) {
            cached
        } else {
            null
        }
    }

    fun put(
        apps: List<CatalogApp>,
        visible: List<
            HomeSection,
        >,
        built: HomeLists,
    ) {
        source = apps
        sections = visible
        lists = built
    }
}

/**
 * Top filter area visibility (v6.19.0, user feedback: filter
 * bars ate the screen and could not collapse): visible at the
 * top, hides while scrolling down, returns on scroll up.
 */
@Composable
private fun rememberTopBarVisible(listState: LazyListState): Boolean {
    var visible by rememberTrueState()
    launchedEffectEntry(listState) {
        var prevIndex = 0
        var prevOffset = 0
        // Perf (v10.8.0): the scroll position was
        // boxed into a fresh Pair on every scroll
        // frame on three pages; pack index+offset
        // into one Long instead. Same thresholds,
        // same show/hide behaviour.
        snapshotFlow {
            (listState.firstVisibleItemIndex.toLongEntry()
                shl 32) or
                (listState.firstVisibleItemScrollOffset
                    .toLongEntry() and 0xFFFFFFFFL)
        }.collect { packed ->
            val index = (packed shr 32).toIntEntry()
            val offset = packed.toIntEntry()
            visible = when {
                index == 0 && offset <= 24 -> true
                index > prevIndex -> false
                index < prevIndex -> true
                offset > prevOffset + 24 -> false
                offset < prevOffset - 24 -> true
                else -> visible
            }
            if (index != prevIndex ||
                kotlin.math.abs(offset - prevOffset) > 24
            ) {
                prevIndex = index
                prevOffset = offset
            }
        }
    }
    return visible
}

// v6.19.0: 自动发现 is a badge/origin, not a category;
// this entry is 全部 = the whole catalog.
internal val CATEGORIES = listOfEntry("工具系统", "浏览器隐私", "影音阅读", "生活安全", "游戏", "全部", "官方外链")

// Perf (v10.2.0): one shared hot-keyword list;
// both search surfaces rebuilt it per recomposition.
private val HOT_KEYWORDS = listOfEntry(
    "浏览器", "播放器", "下载", "密码", "聊天", "文件", "键盘"
)

/**
 * Categories to show as chips (v6.29.0): the known ones in
 * their fixed order, then any category the catalog actually
 * carries that is not in [CATEGORIES] (a new crawler
 * category, or the blank-category fallback), biggest first.
 * Without this those apps were invisible in every category
 * entry and only reachable via 全部/search. With no unknown
 * category the list is exactly what it was before.
 */
// Perf (v10.17.0): search results and the
// no-hit suggestions lived in page remembers, so
// leaving the search tab and returning re-scored
// (and, for a typo, re-swept edit distance over)
// the whole catalog for the same query. One
// file-local entry each, keyed by catalog /
// query / category, serves re-entry; typing a
// new query replaces it. Same results, order and
// suggestions. UI-thread callers only
// (composition).
private var searchCacheApps: List<CatalogApp>? = null
private var searchCacheQuery: String? = null
private var searchCacheCategory: String? = null
private var searchCacheResults:
    List<CatalogApp>? = null

private inline fun searchResultsCached(
    state: StoreState,
    query: String,
    categoryFilter: String?,
): List<CatalogApp> {
    val apps = state.apps
    val cached = searchCacheResults
    if (cached != null && searchCacheApps === apps &&
        searchCacheQuery == query &&
        searchCacheCategory == categoryFilter
    ) {
        return cached
    }
    val inCategory = if (categoryFilter == null ||
        categoryFilter == "全部"
    ) {
        apps
    } else {
        state.categorySliceEntry(categoryFilter)
    }
    // Keyword = relevance order; no keyword =
    // catalog order, exactly as the page built it.
    val built = if (
        query.trimEntry().isNotEmptyEntry()
    ) {
        SearchMatch.searchSearchMatchEntry(inCategory, query)
    } else {
        inCategory
    }
    searchCacheApps = apps
    searchCacheQuery = query
    searchCacheCategory = categoryFilter
    searchCacheResults = built
    return built
}

private var suggestCacheApps: List<CatalogApp>? = null
private var suggestCacheQuery: String? = null
private var suggestCacheResults:
    List<CatalogApp>? = null

private inline fun searchSuggestionsCached(
    apps: List<CatalogApp>,
    query: String,
): List<CatalogApp> {
    val cached = suggestCacheResults
    if (cached != null &&
        suggestCacheApps === apps &&
        suggestCacheQuery == query
    ) {
        return cached
    }
    val built = SearchMatch.suggestionsSearchMatchEntry(apps, query)
    suggestCacheApps = apps
    suggestCacheQuery = query
    suggestCacheResults = built
    return built
}

/**
 * Category -> app count, plus 全部 = catalog size.
 * Slim (v6.49.0): the category page, search page and
 * category-depth page each carried a copy of this
 * one-pass count; they share it now, numbers identical.
 */
internal fun countCategories(
    apps: List<CatalogApp>,
): Map<String, Int> {
    val counts = hashMapEntry<String, Int>(32)
    for (app in apps) {
        counts[app.category] =
            (counts[app.category] ?: 0) + 1
    }
    counts["全部"] = apps.sizeEntry()
    return counts
}

internal fun orderedCategories(
    counts: Map<String, Int>,
    includeEmptyKnown: Boolean,
): List<String> {
    val known: List<String> = if (includeEmptyKnown) {
        CATEGORIES
    } else {
        // Perf (v6.62.0): filter copied the known
        // categories; collect directly. Same chips.
        val out = arrayListEntry<String>(CATEGORIES.sizeEntry())
        for (name in CATEGORIES) {
            if ((counts[name] ?: 0) > 0) out.addEntry(name)
        }
        out
    }
    // Perf (v6.49.0): unknown categories were a filter
    // copy plus a comparator doing two map lookups per
    // comparison. Collect (name, count) in one pass
    // and sort in place; same order (count desc, then
    // name), same chips.
    val unknownPairs = arrayListEntry<Pair<String, Int>>(counts.sizeEntry())
    for ((name, count) in counts) {
        if (name !in CATEGORIES && count > 0) {
            unknownPairs.addEntry(name to count)
        }
    }
    unknownPairs.sortWithEntry(
        countPairComparator
    )
    val out = arrayListEntry<String>(
        known.sizeEntry() + unknownPairs.sizeEntry()
    )
    out.addAllEntry(known)
    for (pair in unknownPairs) out.addEntry(pair.firstEntry())
    return out
}

internal val CATEGORY_INTROS = mapOfEntry(
    "工具系统" to "文件、安装、系统增强这类干活用的工具。",
    "浏览器隐私" to "浏览器、密码、网络隐私，守住你的数据。",
    "影音阅读" to "看视频、听音乐、读书看漫画。",
    "生活安全" to "日常用得上的安全与生活小帮手。",
    "游戏" to "开源游戏，免费玩、没内购套路。",
    "全部" to "商店里全部 App，都在这里。",
    "自动发现" to "爬虫按严格门槛自动收录的开源 App，来源和许可证都核对过。",
    "官方外链" to "许可证不允许商店内下载的项目，点开去作者官方页面获取。"
)

/** Icon per home category shortcut; proven icon set only. */
private inline fun categoryIcon(category: String) = when (category) {
    "工具系统" -> IconSettings
    "浏览器隐私" -> IconVerifiedUser
    "影音阅读" -> IconDescription
    "生活安全" -> IconFavorite
    "游戏" -> IconApps
    "全部" -> IconSearch
    "自动发现" -> IconSearch
    "官方外链" -> IconOpenInNew
    else -> IconApps
}

@Composable
internal fun CatalogFreshness(state: StoreState) {
    val cs = state.catalogState ?: return
    // 大换新第二波 (v6.90.0): extraLarge status card
    // with a tonal icon container, M3E tokens only.
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerColorEntry(),
    ) {
        Column {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidthPaddingH16V14,
        ) {
            AppCenterBoxEntry(
                modifier = sharedThenClipEntry(SharedSize44, appLargeShapeEntry())
                    .thenEntry(sharedBackgroundModifierEntry(
                        if (cs.refreshError != null) {
                            appErrorContainerColorEntry()
                        } else {
                            appPrimaryContainerColorEntry()
                        })),
            ) {
                AppIconEntry(
                    if (cs.refreshError != null) IconCloudOff else IconStorefront,
                    tint = if (cs.refreshError != null) {
                        appOnErrorContainerColorEntry()
                    } else {
                        appOnPrimaryContainerColorEntry()
                    }
                )
            }
            SpacerW12Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleBoldTextEntry(
                    text = "共 ${cs.catalog.apps.sizeEntry()} 个开源 App"
                )
                AppSmallTextEntry(
                    text = cs.refreshError
                        ?: ("目录更新于 " +
                            formatDateEntry(cs.catalog.generatedAt) +
                            if (cs.fetchedAtMillis > 0) {
                                ""
                            } else {
                                "（包内自带，联网后自动更新）"
                            }),
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            if (state.refreshing) {
                AppLoading24()
            } else {
                AppIconButtonEntry( onClick = { state.refreshEntry() }) {
                    AppDescribedIconEntry(IconRefresh, contentDescription = "刷新目录")
                }
            }
        }
        // Refresh diff banner (v1.1.0): 新增 X · 更新 Y, dismissible.
        // catalog-freshness-fix (v10.343.0): the
        // result note shows even when refreshError
        // is set; manual failure must be visible.
        AppFadeVisibilityEntry(state.refreshNote != null) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingStart16End4Bottom8,
            ) {
                AppIconEntry(
                    IconNewReleases,
                    tint = appPrimaryColorEntry(),
                    modifier = SharedSize18
                )
                SpacerW8Entry()
                AppBodySemiBoldTextEntry(
                    text = state.refreshNote ?: "",
                    color = appPrimaryColorEntry(),
                    modifier = sharedWeightEntry(1f)
                )
                AppIconButtonEntry( onClick = { state.dismissRefreshNoteEntry() }) {
                    AppDescribedIconEntry(
                        IconClose,
                        contentDescription = "关掉目录更新提示",
                        modifier = SharedSize18
                    )
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** Home quick-entry destinations (v1.2.0), routed by MainActivity. */
@Composable
private fun HomeStat(value: String, label: String) {
    AppColumnCentered {
        AppHeadlineMediumBoldTextEntry(value)
        AppTextEntry(
            label,
            style = appLabelMediumStyleEntry()
        )
    }
}

internal enum class QuickEntry {
    UPDATES, FAVORITES, QUEUE, OFFLINE_PACKAGES, COMPARE, SETTINGS,
}

@Composable
internal fun HomeScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onCategory: (String) -> Unit = {},
    onQuick: (QuickEntry) -> Unit = {},
    onCustomizeHome: () -> Unit = {},
    onOpenRecommend: () -> Unit = {},
    onSearch: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // recent-favorite-missing (v10.355.0)
    var showRecentFavoriteConfirm by
        rememberFalseStateEntry()
    var recentFavoriteFeedback by
        rememberNullState<String>()
    // recent-clear-confirm (v10.419.0)
    var showRecentClearConfirm by
        rememberFalseStateEntry()
    var recentClearFeedback by
        rememberNullState<String>()
    // recent-viewed-50 (v10.500.0):
    // home section expands past the
    // newest five to the whole list.
    var recentExpanded by
        rememberSaveableFalseStateEntry()
    // Slim (v5.6.0): home category lists expanded every
    // category in full; each now defaults to first 5 like
    // the other home sections, expandable per category.
    var expandedHomeCats by rememberEntry {
        mutableStateEntry<Set<String>>(emptySetEntry())
    }
    // Random no-repeat (v7.3.0): shared by the top
    // shuffle button, the shortcut card and the
    // 随便逛逛 button; saveable across back/tab.
    var lastRandomId by rememberSaveableEntry {
        mutableStateEntry<String?>(null)
    }
    val pickRandomHome: () -> Unit = {
        val picked = state.apps.randomAvoidingEntry(
            lastRandomId,
        ) { it.id }
        if (picked != null) {
            lastRandomId = picked.id
            onApp(picked)
        }
    }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = {
                AppBoldTextEntry("TuxunOpen")
            },
            actions = {
                AppIconButtonEntry( onClick = onCustomizeHome) {
                    AppDescribedIconEntry(
                        IconTune,
                        contentDescription = "排首页区块"
                    )
                }
                AppIconButtonEntry( onClick = pickRandomHome) {
                    AppDescribedIconEntry(
                        IconShuffle,
                        contentDescription = "随机 App"
                    )
                }
                AppIconButtonEntry( onClick = onSearch) {
                    AppDescribedIconEntry(IconSearch, contentDescription = "搜索")
                }
            },
            scrollBehavior = scrollBehavior,
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { state.refreshEntry() },
            modifier = SharedFillMaxSize,
        ) {
            val apps = state.apps
            if (apps.isEmptyEntry() &&
                (state.refreshing || state.catalogState == null)
            ) {
                HomeSkeleton()
            } else if (apps.isEmptyEntry()) {
                EmptyStateEntry(
                    icon = IconStorefront,
                    title = "目录还没加载出来",
                    subtitle = "联网后点刷新，商店会把最新目录拉下来。",
                    actionLabel = "刷新目录",
                    onAction = { state.refreshEntry() }
                )
            } else {
                // Warm the icon cache for the cards below so the
                // first scroll does not pop icons in.
                val preloadContext =
                    appContextEntry()
                // Slim (v6.5.0): the seventeen apps-only home
                // sections each filtered/sorted the whole
                // catalog in their own rememberDirect (activity score
                // computed twice per app, featured picks twice).
                // One bucketing pass now fills every section;
                // bucket order is catalog order and every sort
                // below is the same stable sort as before, so
                // each section shows exactly the same apps.
                // Slim (v6.22.0): default home shows four
                // sections, but every section's list used to
                // be bucketed/sorted anyway. Only visible
                // sections compute now; unhiding one
                // recomputes. Visible content is unchanged.
                val visibleSections = state.visibleHomeSections
                val homeLists = rememberEntry(apps, visibleSections) {
                    HomeListsCache.get(
                        apps, visibleSections,
                    ) ?: runEntry {
                    val visible = visibleSections.toSetEntry()
                    fun shown(
                        section: com.tuxunopen.android.data
                            .HomeSection,
                    ) = section in visible
                    val needById = shown(
                        HomeSection
                            .RECENTLY_VIEWED,
                    ) || shown(
                        HomeSection
                            .NEWLY_ADDED
                    )
                    val needPicks = shown(
                        HomeSection
                            .FEATURED_CARDS,
                    ) || shown(
                        HomeSection
                            .TODAY_PICK,
                    ) || shown(
                        HomeSection
                            .CURATED
                    )
                    val needCategories = shown(
                        HomeSection
                            .CATEGORY_GRID,
                    ) || shown(
                        HomeSection
                            .CATEGORY_LISTS
                    )
                    // Perf (v6.36.0): section visibility is
                    // fixed for the whole pass; checking the
                    // set 11x per app (220 apps) was waste.
                    // Hoist to booleans, same sections.
                    val showCurated = shown(
                        HomeSection
                            .CURATED
                    )
                    val showAutoNew = shown(
                        HomeSection
                            .AUTO_NEW
                    )
                    val showPopular = shown(
                        HomeSection
                            .POPULAR
                    )
                    val showShotRich = shown(
                        HomeSection
                            .SCREENSHOT_RICH
                    )
                    val showDescRich = shown(
                        HomeSection
                            .DESCRIPTION_RICH
                    )
                    val showProfileComplete = shown(
                        HomeSection
                            .PROFILE_COMPLETE
                    )
                    val showActive = shown(
                        HomeSection
                            .ACTIVE_PICKS
                    )
                    val showFresh = shown(
                        HomeSection
                            .FRESH_WEEK
                    )
                    val showLight = shown(
                        HomeSection
                            .PERMISSION_LIGHT
                    )
                    val showPermissive = shown(
                        HomeSection
                            .PERMISSIVE_PICKS
                    )
                    val showSmallApps = shown(
                        HomeSection
                            .SMALL_APPS
                    )
                    val showRecent = shown(
                        HomeSection
                            .RECENTLY_UPDATED
                    )
                    // Slim (v6.17.0): sections below only ever
                    // show the top few by stars; a bounded
                    // single pass picks them instead of seven
                    // full sorts. Strict comparison keeps the
                    // stable-sort tie order (catalog order).
                    fun topByStars(
                        list: List<CatalogApp>,
                        limit: Int,
                    ): List<CatalogApp> {
                        val top = arrayListEntry<CatalogApp>(limit)
                        for (app in list) {
                            val stars = app.stars ?: 0L
                            var pos = top.sizeEntry()
                            while (pos > 0 &&
                                (top[pos - 1].stars ?: 0L) < stars
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.addEntry(pos, app)
                                if (top.sizeEntry() > limit) {
                                    top.removeAtEntry(top.lastIndexEntry())
                                }
                            }
                        }
                        return top
                    }
                    // Slim (v6.18.0): same bounded pick for
                    // the remaining home sections that still
                    // full-sorted then took 5/8. [better] is
                    // strict, so ties keep catalog order,
                    // exactly like the stable sorts did.
                    fun <T> topBounded(
                        list: List<T>,
                        limit: Int,
                        better: (T, T) -> Boolean,
                    ): List<T> {
                        val top = arrayListEntry<T>(limit)
                        for (item in list) {
                            var pos = top.sizeEntry()
                            while (pos > 0 &&
                                better(item, top[pos - 1])
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.addEntry(pos, item)
                                if (top.sizeEntry() > limit) {
                                    top.removeAtEntry(top.lastIndexEntry())
                                }
                            }
                        }
                        return top
                    }
                    // Perf (v9.2.0): the id index is
                    // only filled when a section needs
                    // it; do not size it for the whole
                    // catalog otherwise. Same lookups.
                    val byId = hashMapEntry<String, CatalogApp>(
                        if (needById) apps.sizeEntry() * 2 else 0
                    )
                    // Perf (v9.2.0): icon preload only
                    // ever wanted the top 12 non-external
                    // apps by stars, but a full 2919-slot
                    // non-external table was built and
                    // kept for it (and the featured
                    // fallback). Bounded insertion in
                    // the main pass instead; strict
                    // comparison keeps catalog order on
                    // ties, exactly like topByStars did.
                    val preloadTop = arrayListEntry<CatalogApp>(12)
                    var externalCount = 0
                    // home-shelf-total
                    // (v10.492.0): pools that
                    // were trimmed during the
                    // pass itself get counted
                    // here, same conditions as
                    // the rows they feed.
                    var newAutoCount = 0
                    var datedCount = 0
                    // Perf (v9.2.0): hidden sections
                    // never collect, so their buckets
                    // must not presize a 256-slot
                    // backing array each (nine of them
                    // on the default four-section home).
                    // Shown sections keep the presize.
                    val popular = arrayListEntry<CatalogApp>(
                        if (showPopular) 256 else 0
                    )
                    val shotRich = arrayListEntry<CatalogApp>(
                        if (showShotRich) 256 else 0
                    )
                    val descRich = arrayListEntry<CatalogApp>(
                        if (showDescRich) 256 else 0
                    )
                    val profileComplete =
                        arrayListEntry<CatalogApp>(
                            if (showProfileComplete) {
                                256
                            } else {
                                0
                            }
                        )
                    val active =
                        arrayListEntry<Pair<CatalogApp, Int>>(
                            if (showActive) 256 else 0
                        )
                    val fresh = arrayListEntry<CatalogApp>(
                        if (showFresh) 256 else 0
                    )
                    val light = arrayListEntry<CatalogApp>(
                        if (showLight) 256 else 0
                    )
                    val permissive = arrayListEntry<CatalogApp>(
                        if (showPermissive) 256 else 0
                    )
                    val smallApps = arrayListEntry<CatalogApp>(
                        if (showSmallApps) 256 else 0
                    )
                    val curated = arrayListEntry<CatalogApp>(
                        if (showCurated) 64 else 0
                    )
                    val featuredApps = arrayListEntry<CatalogApp>(
                        if (needPicks) 64 else 0
                    )
                    val external = arrayListEntry<CatalogApp>(8)
                    val newAuto = arrayListEntry<CatalogApp>(
                        if (showAutoNew) 8 else 0
                    )
                    val byCategory =
                        hashMapEntry<String, ArrayList<CatalogApp>>(
                            if (needCategories) 16 else 0
                        )
                    // Perf (v10.5.0): activity score
                    // and fresh-this-week each read
                    // the clock per app; one shared
                    // now for the whole pass, same
                    // scores and sections.
                    val homeNow =
                        nowMillisEntry()
                    for (app in apps) {
                        if (needById) byId[app.id] = app
                        if (app.isExternal) {
                            externalCount++
                            if (external.sizeEntry() < 5) external.addEntry(app)
                        } else {
                            val preloadStars = app.stars ?: 0L
                            var preloadPos = preloadTop.sizeEntry()
                            while (preloadPos > 0 &&
                                (preloadTop[preloadPos - 1]
                                    .stars ?: 0L) < preloadStars
                            ) {
                                preloadPos--
                            }
                            if (preloadPos < 12) {
                                preloadTop.addEntry(preloadPos, app)
                                if (preloadTop.sizeEntry() > 12) {
                                    preloadTop.removeAtEntry(
                                        preloadTop.lastIndexEntry()
                                    )
                                }
                            }
                            if (needPicks && app.featured) {
                                featuredApps.addEntry(app)
                            }
                            if (app.origin == "curated" &&
                                showCurated
                            ) {
                                curated.addEntry(app)
                            }
                            if (app.origin == "auto" &&
                                showAutoNew
                            ) {
                                newAutoCount++
                                if (newAuto.sizeEntry() < 5) {
                                    newAuto.addEntry(app)
                                }
                            }
                        }
                        if (showRecent &&
                            !app.publishedAt
                                .isNullOrBlankEntry()
                        ) {
                            datedCount++
                        }
                        if (showPopular && isPopularApp(app)
                        ) popular.addEntry(app)
                        if (showShotRich && isScreenshotRich(app)
                        ) shotRich.addEntry(app)
                        if (showDescRich && isDescriptionRich(app)
                        ) descRich.addEntry(app)
                        if (showProfileComplete && isProfileComplete(app)
                        ) {
                            profileComplete.addEntry(app)
                        }
                        if (showActive
                        ) {
                            val score =
                                catalogActivityScoreEntry(
                                    app, homeNow
                                )
                            if (score >= 70) {
                                active.addEntry(app to score)
                            }
                        }
                        if (showFresh && isFreshThisWeek(
                                app.publishedAt, homeNow
                            )
                        ) {
                            fresh.addEntry(app)
                        }
                        if (showLight && isPermissionLight(app)
                        ) {
                            light.addEntry(app)
                        }
                        if (showPermissive && isPermissiveLicense(app)
                        ) {
                            permissive.addEntry(app)
                        }
                        if (showSmallApps && isSmallApp(app)
                        ) {
                            smallApps.addEntry(app)
                        }
                        if (needCategories) {
                            // Perf (v8.9.0): buckets hold
                            // up to 1344 apps (tools);
                            // presized instead of
                            // doubling-copy growth from
                            // empty on every home pass.
                            byCategory.getOrPutEntry(app.category) {
                                arrayListEntry(256)
                            }.addEntry(app)
                        }
                    }
                    // Slim (v6.18.0): featured picks were a
                    // full quality sort of every featured app
                    // for a top-8 row (top-5 reused below).
                    val picks = if (needPicks) {
                        // Perf (v6.36.0): featured apps were
                        // bucketed in the main pass; no
                        // filter copy of nonExternal here.
                        topBounded(featuredApps, 8) { a, b ->
                            catalogQualityComparator
                                .compare(a, b) < 0
                        }
                    } else {
                        emptyListEntry()
                    }
                    // Perf (v6.36.0): both category sections
                    // hidden -> groups are never rendered.
                    val categoryGroups = if (!needCategories) {
                        emptyListEntry()
                    } else {
                        // Perf (v6.50.0): known groups were
                        // one mapNotNull list, unknown
                        // groups a filter + sorted + map
                        // chain, then plus copied both.
                        // Build once: known in fixed order,
                        // unknown collected in one pass and
                        // sorted in place (stable), then
                        // appended. Same groups/order.
                        val groups = ArrayList<
                            Pair<String, List<CatalogApp>>,
                        >()
                        for (category in CATEGORIES) {
                            if (category == "全部") {
                                groups.addEntry(category to apps)
                            } else {
                                byCategory[category]?.letEntry {
                                    groups.addEntry(category to it)
                                }
                            }
                        }
                        val unknown = ArrayList<
                            Pair<String, List<CatalogApp>>,
                        >()
                        for ((name, list) in byCategory) {
                            if (name !in CATEGORIES) {
                                unknown.addEntry(name to list)
                            }
                        }
                        unknown.sortByIntDescendingEntry {
                            it.secondEntry().sizeEntry()
                        }
                        groups.addAllEntry(unknown)
                        groups
                    }
                    HomeLists(
                        // Perf (v6.62.0): mapNotNull
                        // copied the preload urls;
                        // collect directly. Same urls.
                        preloadUrls = runEntry {
                            val out = arrayListEntry<String>(
                                preloadTop.sizeEntry()
                            )
                            for (app in preloadTop) {
                                val url = app.iconUrl
                                if (url != null) out.addEntry(url)
                            }
                            out
                        },
                        featuredPool = if (!needPicks) {
                            emptyListEntry()
                        } else if (picks.isNotEmptyEntry()) {
                            picks
                        } else {
                            // Perf (v6.62.0): filter
                            // copied the fresh pool;
                            // collect directly first.
                            runEntry {
                                // Perf (v9.2.0): same pool
                                // (non-external, not stale,
                                // catalog order), collected
                                // only in this no-picks
                                // branch instead of keeping
                                // the whole table around.
                                val fresh =
                                    arrayListEntry<CatalogApp>(
                                        apps.sizeEntry()
                                    )
                                for (app in apps) {
                                    if (!app.isExternal &&
                                        !app.stale
                                    ) {
                                        fresh.addEntry(app)
                                    }
                                }
                                topBounded(fresh, 8) { a, b ->
                                    catalogQualityComparator
                                        .compare(a, b) < 0
                                }
                            }
                        },
                        recent = if (shown(
                                com.tuxunopen.android.data
                                    .HomeSection
                                    .RECENTLY_UPDATED
                            )
                        ) {
                            topBounded(apps, 5) { a, b ->
                                (a.publishedAt ?: "") >
                                    (b.publishedAt ?: "")
                            }
                        } else {
                            emptyListEntry()
                        },
                        popular = topBounded(popular, 5) { a, b ->
                            (a.stars ?: -1L) > (b.stars ?: -1L)
                        },
                        // Perf (v6.62.0): map copied
                        // the grid categories; collect
                        // directly. Same categories.
                        gridCategories = runEntry {
                            val out = arrayListEntry<String>(
                                categoryGroups.sizeEntry()
                            )
                            for (group in categoryGroups) {
                                out.addEntry(group.firstEntry())
                            }
                            out
                        },
                        shotRich = topByStars(shotRich, 5),
                        descRich = topByStars(descRich, 5),
                        profileComplete =
                            topByStars(profileComplete, 5),
                        // Perf (v6.62.0): map copied
                        // the active list; collect
                        // directly. Same list.
                        active = runEntry {
                            val out = arrayListEntry<CatalogApp>(5)
                            val top = topBounded(
                                active, 5,
                            ) { a, b -> a.secondEntry() > b.secondEntry() }
                            for (pair in top) {
                                out.addEntry(pair.firstEntry())
                            }
                            out
                        },
                        fresh = topBounded(fresh, 5) { a, b ->
                            (a.publishedAt ?: "") >
                                (b.publishedAt ?: "")
                        },
                        light = topByStars(light, 5),
                        permissive = topByStars(permissive, 5),
                        smallApps = topByStars(smallApps, 5),
                        curatedTop = if (picks.isNotEmptyEntry()) {
                            // Perf (v6.62.0): take(5)
                            // copied; collect to the cap.
                            val out = arrayListEntry<CatalogApp>(5)
                            for (app in picks) {
                                if (out.sizeEntry() >= 5) break
                                out.addEntry(app)
                            }
                            out
                        } else {
                            topByStars(curated, 5)
                        },
                        external = external,
                        newAuto = newAuto,
                        categoryGroups = categoryGroups,
                        byId = byId,
                        externalCount = externalCount,
                        categoryCounts = if (!needCategories) {
                            mapOfEntry()
                        } else {
                            val counts =
                                hashMapEntry<String, Int>(16)
                            for ((name, list) in byCategory) {
                                counts[name] = list.sizeEntry()
                            }
                            counts
                        },
                        // home-shelf-total
                        // (v10.492.0): pool sizes
                        // from the lists above,
                        // before their top-five
                        // trims in this same
                        // construction.
                        recentTotal = datedCount,
                        popularTotal =
                            popular.sizeEntry(),
                        shotRichTotal =
                            shotRich.sizeEntry(),
                        descRichTotal =
                            descRich.sizeEntry(),
                        profileCompleteTotal =
                            profileComplete
                                .sizeEntry(),
                        activeTotal =
                            active.sizeEntry(),
                        freshTotal =
                            fresh.sizeEntry(),
                        lightTotal =
                            light.sizeEntry(),
                        permissiveTotal =
                            permissive.sizeEntry(),
                        smallAppsTotal =
                            smallApps.sizeEntry(),
                        curatedTotal =
                            if (picks
                                    .isNotEmptyEntry()
                            ) {
                                featuredApps
                                    .sizeEntry()
                            } else {
                                curated.sizeEntry()
                            },
                        newAutoTotal = newAutoCount,
                    ).alsoEntry { built ->
                        HomeListsCache.put(
                            apps, visibleSections, built
                        )
                    }
                    }
                }
                val preloadUrls = homeLists.preloadUrls
                launchedEffectEntry(preloadUrls) {
                    for (url in preloadUrls) {
                        loadImageCachedEntry(preloadContext, url)
                    }
                }
                val featuredPool = homeLists.featuredPool
                val homeRecent = homeLists.recent
                val homePopular = homeLists.popular
                val homeGridCategories = homeLists.gridCategories
                // Slim (v6.14.0): index lookup instead of a
                // catalog scan per remembered id.
                // Slim (v6.17.0): reuse the home pass id
                // index instead of rebuilding it per section.
                val homeRecentViewed = rememberEntry(
                    homeLists, state.recentlyViewed,
                ) {
                    // Perf (v10.28.0): re-entry cache
                    // keyed by home lists + viewed
                    // list identity.
                    // recent-viewed-50 (v10.500.0):
                    // resolve every stored id the
                    // catalog still has (up to 50),
                    // not just the newest five;
                    // the section folds to five.
                    homeRecentCached(
                        homeLists, state.recentlyViewed,
                    ) ?: runEntry {
                    val byId = homeLists.byId
                    val out = arrayListEntry<CatalogApp>(
                        state.recentlyViewed.sizeEntry()
                    )
                    for (id in state.recentlyViewed) {
                        val app = byId[id] ?: continue
                        out.addEntry(app)
                    }
                    homeRecentStore(
                        homeLists, state.recentlyViewed, out
                    )
                    out
                    }
                }
                // Slim (v6.13.0): remembered; the newly-added
                // log used to scan the catalog per entry and
                // dedupe on every home recomposition.
                val homeNewlyAdded = rememberEntry(
                    homeLists, state.newlyAddedLog,
                ) {
                    // Perf (v10.28.0): re-entry cache
                    // keyed by home lists + log
                    // identity; same five entries.
                    homeNewlyCached(
                        homeLists, state.newlyAddedLog,
                    ) ?: runEntry {
                    val byId = homeLists.byId
                    // Perf (v6.53.0): mapNotNull +
                    // distinctBy + take built three
                    // lists; one pass, dedupe inline,
                    // stop at five. Same entries.
                    val seen = hashSetEntry<String>(state.newlyAddedLog.sizeEntry() * 2)
                    val out = ArrayList<
                        Pair<NewlyAddedEntry, CatalogApp>,
                    >(5)
                    for (entry in state.newlyAddedLog) {
                        val app = byId[entry.appId]
                            ?: continue
                        if (!seen.addEntry(app.id)) continue
                        out.addEntry(entry to app)
                        if (out.sizeEntry() >= 5) break
                    }
                    homeNewlyStore(
                        homeLists, state.newlyAddedLog, out
                    )
                    out
                    }
                }
                val homeShotRich = homeLists.shotRich
                val homeDescRich = homeLists.descRich
                val homeProfileComplete = homeLists.profileComplete
                val homeHealthy = rememberEntry(
                    apps, state.installedTick, visibleSections,
                ) {
                    // Perf (v10.16.0): central cache in
                    // StoreState; tab/detail returns no
                    // longer rescan the catalog. Same
                    // five apps, hidden shelf unscanned.
                    state.healthyPicksEntry(visibleSections)
                }
                val homeActive = homeLists.active
                val homeFresh = homeLists.fresh
                val homeLight = homeLists.light
                val homePermissive = homeLists.permissive
                val homeSmallApps = homeLists.smallApps
                val homeCuratedTop = homeLists.curatedTop
                val homeExternal = homeLists.external
                val homeNewAuto = homeLists.newAuto
                val homeCategoryGroups = homeLists.categoryGroups
                val homeListState = rememberSaveableLazyListStateEntry("home-scroll")
                ScrollbarLazyColumnEntry(
                    modifier = SharedFillMaxSize
                        .nestedScrollEntry(scrollBehavior.nestedScrollConnection),
                    state = homeListState,
                    contentPadding = PageContentPaddingTop16,
                    verticalArrangement = PageSpacedBy10,
                ) {
                    itemEntry(key = "freshness", contentType = "freshness") { CatalogFreshness(state) }
                    // 大换新第三波 (v6.91.0): home hero with
                    // real catalog counts and a full-width
                    // search entry; official M3E tokens only,
                    // same look family as the My-page hero.
                    itemEntry(key = "home-hero", contentType = "home-hero") {
                        // Perf (v9.2.0): counted in the
                        // home bucketing pass; was a
                        // separate full-catalog scan.
                        val externalCount =
                            homeLists.externalCount
                        CardEntry(
                            modifier = SharedFillMaxWidth,
                            shape = appExtraLargeShapeEntry(),
                            colors = appCardColorsEntry(appPrimaryContainerColorEntry(), appOnPrimaryContainerColorEntry()), elevation = appCardElevationEntry(),
                        ) {
                            AppColumnSpaced12Entry(modifier = SharedPadding20) {
                                AppHeadlineSmallBoldTextEntry("图寻开源商店")
                                // Simpler (v7.5.0): one short
                                // line; freshness card above
                                // already carries total +
                                // updated-at + refresh.
                                AppBodyTextEntry(
                                    "GitHub 与 F-Droid 精选，直连官方渠道。"
                                )
                                AppRowSpaceBetween(modifier = SharedFillMaxWidth) {
                                    HomeStatEntry(
                                        "${apps.sizeEntry() - externalCount}",
                                        "店内直装"
                                    )
                                    HomeStatEntry(
                                        "$externalCount", "官方外链"
                                    )
                                    HomeStatEntry(
                                        "${CATEGORIES.sizeEntry() - 1}",
                                        "分类"
                                    )
                                }
                                AppButtonEntry(
                                    onClick = onSearch,
                                    modifier = SharedFillMaxWidth,
                                ) {
                                    AppIconEntry(
                                        IconSearch
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry("搜索 App")
                                }
                            }
                        }
                    }
                    // Offline-mode banner (v1.2.0): honest state,
                    // one tap to the switch that turns it off.
                    if (state.offlineMode) {
                        itemEntry(key = "offline-banner", contentType = "offline-banner") {
                            AppCardEntry(
                                modifier = SharedFillMaxWidth,
                                shape = appExtraLargeShapeEntry(),
                                containerColor = appErrorContainerColorEntry(),
                            ) {
                                AppColumnPadding16 {
                                    AppCenterRowEntry(
                                    ) {
                                    AppIconEntry(
                                        IconCloudOff,
                                        tint = appOnErrorContainerColorEntry()
                                    )
                                    SpacerW12Entry()
                                    AppColumnEntry(
                                        modifier = sharedWeightEntry(1f),
                                    ) {
                                        AppTitleBoldTextEntry(
                                            "离线模式开着",
                                            color = appOnErrorContainerColorEntry()
                                        )
                                        AppBodyTextEntry(
                                            "目录不刷新、新下载会被拦下。",
                                            color = appOnErrorContainerColorEntry()
                                        )
                                    }
                                    }
                                    SpacerH10Entry()
                                    AppButtonEntry(
                                        onClick = {
                                            onQuick(SharedQuickEntrySettings)
                                        },
                                    ) { AppPlainTextEntry("去设置") }
                                }
                            }
                        }
                    }
                    // Icon preload lives at page level above
                    // (v4.1.0): an empty LazyColumn item still
                    // took a spacedBy gap on the home page.
                    // Home sections dispatch (v1.4.0): order and
                    // visibility come from HomeSectionsStore via
                    // state.visibleHomeSections; each block below
                    // is the pre-v1.4.0 section unchanged. Fixed
                    // welcome/freshness/offline/footer stay put.
                    val homeSections:
                        Map<HomeSection, LazyListScope.() -> Unit> =
                        mapOfEntry(
                            SharedHomeSectionQuickEntries to {
                    // Quick entries row (v1.2.0): widget-style
                    // shortcuts with live counts, horizontally
                    // scrollable so small screens never squeeze.
                    itemEntry(key = "quick-entries", contentType = "quick-entries") {
                        val quickContext = appContextEntry()
                        val updateCount = rememberEntry(
                            apps, state.installedTick,
                            state.ignoredUpdates,
                        ) {
                            // Perf (v10.11.0): central
                            // cache shared with the
                            // bottom-nav badge; same
                            // number, one scan total.
                            state.updateCountEntry()
                        }
                        // Slim (v6.10.0): counted on every
                        // recomposition; remembered on the
                        // downloads map now.
                        val queueActive = rememberEntry(state.downloads) {
                            // Perf (v10.33.0): re-entry
                            // cache; same number.
                            queueActiveCached(state.downloads)
                                ?: runEntry {
                            // Perf (v6.65.0): count{}
                            // lambda pass; count directly.
                            var count = 0
                            for (download in
                                state.downloads.valuesEntry()) {
                                if (download is
                                    DownloadState.Downloading ||
                                    download is
                                    DownloadState.Verifying ||
                                    download ==
                                    SharedDownloadQueued
                                ) {
                                    count++
                                }
                            }
                            queueActiveStore(
                                state.downloads, count
                            )
                            count
                                }
                        }
                        val offlineCount = rememberEntry(apps) {
                            // Perf (v10.10.0): count the
                            // files directly; list() built
                            // a catalog id set, parsed
                            // names and sorted for this
                            // one number. Same count.
                            // Fully qualified: the ui
                            // package has its own
                            // OfflinePackages (list UI),
                            // which shadows the data one.
                            com.tuxunopen.android.data
                                .OfflinePackages
                                .count(quickContext)
                        }
                        val entries = listOfEntry(
                            tripleEntry(
                                IconSystemUpdate,
                                "查更新",
                                if (updateCount > 0) {
                                    "$updateCount 个可更新"
                                } else {
                                    "都是最新"
                                },
                            ) to SharedQuickEntryUpdates,
                            tripleEntry(
                                IconFavorite,
                                "我的收藏",
                                "${state.favorites.sizeEntry()} 个",
                            ) to SharedQuickEntryFavorites,
                            tripleEntry(
                                IconQueue,
                                "下载队列",
                                if (queueActive > 0) {
                                    "正在处理 $queueActive 个"
                                } else {
                                    "现在空着"
                                },
                            ) to SharedQuickEntryQueue,
                            tripleEntry(
                                IconDownload,
                                "离线安装包",
                                "$offlineCount 个已缓存",
                            ) to SharedQuickEntryOfflinePackages,
                            tripleEntry(
                                IconCompareArrows,
                                "应用对比",
                                if (state.compareIds.isEmptyEntry()) {
                                    "选两个比一比"
                                } else {
                                    "已选 ${state.compareIds.sizeEntry()} 个"
                                },
                            ) to SharedQuickEntryCompare
                        )
                        // FlowRow (v2.7.0 audit): quick-entry
                        // cards wrap fully visible instead of
                        // hiding off the right edge.
                        AppFlowRowEntry(
                            modifier = SharedFillMaxWidth,
                            horizontalArrangement =
                                PageSpacedBy10,
                            verticalArrangement =
                                PageSpacedBy10,
                        ) {
                            for ((entry, target) in entries) {
                                val (icon, label, sub) = entry
                                AppCardEntry(
                                    onClick = {
                                        hapticsTickEntry()
                                        onQuick(target)
                                    },
                                    shape = appExtraLargeShapeEntry(),
                                    containerColor = appSurfaceContainerLowColorEntry(),
                                    modifier = SharedWidthIn104To160,
                                ) {
                                    AppColumnEntry(
                                        modifier = Modifier
                                            .thenEntry(SharedPadding14),
                                    ) {
                                        AppCenterBoxEntry(
                                            modifier = Modifier
                                                .thenEntry(SharedSize44)
                                                .thenEntry(sharedClipModifierEntry(
                                                    appLargeShapeEntry()))
                                                .thenEntry(sharedBackgroundModifierEntry(
                                                    appSecondaryContainerColorEntry())),
                                        ) {
                                            AppDescribedIconEntry(
                                                icon,
                                                contentDescription = label,
                                                tint = appOnSecondaryContainerColorEntry()
                                            )
                                        }
                                        SpacerH8Entry()
                                        AppTitleBoldTextEntry(
                                            label,
                                            maxLines = 2
                                        )
                                        AppSmallTextEntry(
                                            sub,
                                            color = appOnSurfaceVariantColorEntry(),
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                            AppCardEntry(
                                onClick = {
                                    hapticsTickEntry()
                                    pickRandomHome()
                                },
                                shape = appExtraLargeShapeEntry(),
                                containerColor = appSurfaceContainerLowColorEntry(),
                                modifier = SharedWidthIn104To160,
                            ) {
                                AppColumnPadding14 {
                                    AppCenterBoxEntry(
                                        modifier = SharedSize44
                                            .thenEntry(sharedClipModifierEntry(
                                                appLargeShapeEntry()))
                                            .thenEntry(sharedBackgroundModifierEntry(
                                                appSecondaryContainerColorEntry())),
                                    ) {
                                        AppDescribedIconEntry(
                                            IconShuffle,
                                            contentDescription = "随便逛逛",
                                            tint = appOnSecondaryContainerColorEntry()
                                        )
                                    }
                                    SpacerH8Entry()
                                    AppTitleBoldTextEntry(
                                        "随便逛逛",
                                        maxLines = 2
                                    )
                                    AppSmallTextEntry(
                                        "随机看一个",
                                        color = appOnSurfaceVariantColorEntry(),
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                            },
                            SharedHomeSectionCategoryGrid to {
                    // Category shortcut grid (v0.8.0): two columns,
                    // tap jumps to the category tab pre-selected.
                    val gridCategories = homeGridCategories
                    if (gridCategories.isNotEmptyEntry()) {
                        itemEntry(key = "title-category-grid", contentType = "title-category-grid") {
                            SectionTitleEntry("按分类逛")
                        }
                        itemEntry(key = "category-grid", contentType = "category-grid") {
                            // Perf (v9.2.0): bucket sizes
                            // from the home pass; was a
                            // separate full-catalog scan.
                            val gridCounts =
                                homeLists.categoryCounts
                            AppColumnSpaced10 {
                                for (pairStart in gridCategories.indicesEntry() step 2) {
                                    AppRowSpaced10 {
                                        for (pairOffset in 0 until 2) {
                                            val cat = gridCategories
                                                .getOrNullEntry(
                                                    pairStart +
                                                        pairOffset,
                                                ) ?: break
                                            val count =
                                                if (cat == "全部") {
                                                    apps.sizeEntry()
                                                } else {
                                                    gridCounts[cat]
                                                        ?: 0
                                                }
                                            CardEntry(
                                                onClick = {
                                                    hapticsTickEntry()
                                                    onCategory(cat)
                                                },
                                                shape = appExtraLargeShapeEntry(),
                                                colors = CardDefaults
                                                    .cardColors(
                                                        containerColor =
                                                            appSurfaceContainerLowColorEntry(),
                                                    ),
                                                modifier =
                                                    sharedWeightEntry(1f), elevation = appCardElevationEntry(),
                                            ) {
                                                AppColumnEntry(
                                                    modifier = Modifier
                                                        .thenEntry(SharedPadding16),
                                                ) {
                                                    AppCenterBoxEntry(
                                                        modifier = Modifier
                                                            .thenEntry(SharedSize44)
                                                            .thenEntry(sharedClipModifierEntry(
                                                                appLargeShapeEntry()))
                                                            .thenEntry(sharedBackgroundModifierEntry(
                                                                appSecondaryContainerColorEntry())),
                                                    ) {
                                                        AppIconEntry(
                                                            categoryIconEntry(cat),
                                                            tint = appOnSecondaryContainerColorEntry()
                                                        )
                                                    }
                                                    AppSpacer(
                                                        SharedHeight8
                                                    )
                                                    AppTitleBoldTextEntry(
                                                        cat
                                                    )
                                                    AppBodyTextEntry(
                                                        "$count 个 App",
                                                        color = appOnSurfaceVariantColorEntry()
                                                    )
                                                }
                                            }
                                        }
                                        if (pairStart + 1 >= gridCategories.sizeEntry()) {
                                            AppSpacer(sharedWeightEntry(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            SharedHomeSectionFeaturedCards to {
                    // Editorial featured picks first (v1.1.0);
                    // featuredOrTop falls back to top quality on
                    // catalogs that predate the featured flag.
                    val featuredCards = featuredPool
                    if (featuredCards.sizeEntry() >= 2) {
                        itemEntry(key = "title-featured-cards", contentType = "title-featured-cards") {
                            SectionTitleEntry("精选大卡")
                        }
                        itemEntry(key = "featured-cards", contentType = "featured-cards") {
                            val rowState = rememberLazyListStateEntry()
                            ScrollbarLazyRowEntry(
                                state = rowState,
                                flingBehavior = rememberSnapFlingBehavior(
                                    rowState,
                                ),
                                horizontalArrangement =
                                    SpacedBy12,
                                contentPadding = RowContentPadding2,
                                modifier = SharedFillMaxWidth,
                            ) {
                                itemsEntry(
                                    featuredCards,
                                    key = { "card-${it.listKey}" },
                                    contentType = { "card" },
                                ) { app ->
                                    AppCardEntry(
                                        onClick = { onApp(app) },
                                        shape = appExtraLargeShapeEntry(),
                                        containerColor = appSurfaceContainerLowColorEntry(),
                                        modifier = SharedWidthIn220To280,
                                    ) {
                                        AppColumnEntry(
                                            modifier = Modifier
                                                .thenEntry(SharedPadding18),
                                        ) {
                                            AppIconEntry(app, size = 64)
                                            SpacerH12Entry()
                                            AppHeadlineBoldTextEntry(
                                                app.name,
                                                maxLines = 2,
                                                overflow =
                                                    SharedOverflowEllipsis
                                            )
                                            if (app.intro.isNotBlankEntry()) {
                                                AppBodyTextEntry(
                                                    app.intro,
                                                    color = appOnSurfaceVariantColorEntry(),
                                                    maxLines = 2,
                                                    overflow =
                                                        TextOverflow
                                                            .Ellipsis
                                                )
                                            }
                                            SpacerH8Entry()
                                            AppTextEntry(
                                                text = listOfNotNull(
                                                    if (app.featured) {
                                                        "编辑精选"
                                                    } else {
                                                        null
                                                    },
                                                    app.stars?.letEntry {
                                                        "★ " +
                                                            formatStarsEntry(it)
                                                    },
                                                    formatSizeEntry(app.apkSize),
                                                ).joinEntry(" · "),
                                                style = sharedTextStyleEntry(6, SharedFontWeightSemiBold),
                                                color = appPrimaryColorEntry(),
                                                maxLines = 2,
                                                overflow =
                                                    SharedOverflowEllipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            SharedHomeSectionNewlyAdded to {
                    val newlyAdded = homeNewlyAdded
                    if (newlyAdded.isNotEmptyEntry()) {
                        itemEntry(key = "title-newly", contentType = "title-newly") {
                            SectionTitleEntry(
                                "新收录 · 最近 " +
                                    newlyAdded.sizeEntry() + " 个"
                            )
                        }
                        itemsEntry(
                            newlyAdded,
                            key = { "new-${it.secondEntry().listKey}" },
                            contentType = { "app" },
                        ) { (entry, app) ->
                            AppColumnEntry(modifier = sharedAnimateItem()) {
                                AppRowEntry(
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    }
                                )
                                AppSmallTextEntry(
                                    text = "新收录于 " +
                                        com.tuxunopen.android.data
                                            .formatDateTime(
                                                entry.timeMillis,
                                            ),
                                    color = appPrimaryColorEntry(),
                                    modifier = SharedPaddingStart8Top4
                                )
                            }
                        }
                    }
                            },
                            SharedHomeSectionTodayPick to {
                    if (featuredPool.isNotEmptyEntry()) {
                        val day = (todayEpochDayEntry())
                            .toIntEntry()
                        val featured = featuredPool[
                            ((day % featuredPool.sizeEntry()) + featuredPool.sizeEntry()) %
                                featuredPool.sizeEntry()
                        ]
                        itemEntry(key = "featured", contentType = "featured") {
                            AppCardEntry(
                                onClick = { onApp(featured) },
                                shape = appExtraLargeShapeEntry(),
                                containerColor = appPrimaryContainerColorEntry(),
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppCenterRowEntry(
                                    modifier = SharedPadding18,
                                ) {
                                    AppIconEntry(featured, size = 72)
                                    SpacerW14Entry()
                                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                        AppTextEntry(
                                            "今日推荐",
                                            style = appLabelLargeStyleEntry(),
                                            color = appOnPrimaryContainerColorEntry()
                                        )
                                        AppHeadlineSmallBoldTextEntry(featured.name, color = appOnPrimaryContainerColorEntry(), maxLines = 2, overflow =
                                                SharedOverflowEllipsis)
                                        if (featured.intro
                                                .isNotBlankEntry()
                                        ) {
                                            AppBodyTextEntry(
                                                featured.intro,
                                                color = appOnPrimaryContainerColorEntry(),
                                                maxLines = 3,
                                                overflow =
                                                    TextOverflow
                                                        .Ellipsis
                                            )
                                        }
                                        if (featured.stars != null) {
                                            AppSmallTextEntry(
                                                "★ " + formatStarsEntry(
                                                    featured.stars,
                                                ),
                                                color = appOnPrimaryContainerColorEntry()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            SharedHomeSectionRecentlyViewed to {
                    val recentViewed = homeRecentViewed
                    // recent-viewed-50 (v10.500.0):
                    // stored = resolved in the
                    // catalog + no longer in it;
                    // shown folds to the newest
                    // five until expanded.
                    val recentStored =
                        state.recentlyViewed.sizeEntry()
                    val recentMissingCatalog =
                        recentStored -
                            recentViewed.sizeEntry()
                    val shownRecent =
                        if (recentExpanded ||
                            recentViewed.sizeEntry() <= 5
                        ) {
                            recentViewed
                        } else {
                            recentViewed.takeCachedEntry(5)
                        }
                    if (recentViewed.isNotEmptyEntry()) {
                        itemEntry(key = "title-viewed", contentType = "title-viewed") {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                                    SectionTitleEntry(
                                        recentViewedTitleText(
                                            recentStored,
                                            recentViewed
                                                .sizeEntry(),
                                            recentExpanded,
                                        )
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        // recent-clear-confirm
                                        // (v10.419.0):
                                        // stored count
                                        // first, clear
                                        // only on confirm.
                                        showRecentClearConfirm =
                                            true
                                        hapticsTickEntry()
                                    },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) { AppPlainTextEntry("清空") }
                            }
                        }
                        itemEntry(key = "viewed-hint", contentType = "viewed-hint") {
                            AppBodyTextEntry(
                                recentViewedHintText(
                                    state.recordHistory,
                                    recentMissingCatalog,
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        itemsEntry(shownRecent, key = { "viewed-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                onRemove = { state.removeRecentlyViewed(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            if (recentViewed.sizeEntry() > 5) {
                                itemEntry(key = "viewed-expand", contentType = "viewed-expand") {
                                    AppTextButtonEntry(
                                        onClick = {
                                            recentExpanded =
                                                !recentExpanded
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            recentViewedExpandText(
                                                recentViewed
                                                    .sizeEntry(),
                                                recentExpanded,
                                            )
                                        )
                                    }
                                }
                            }
                            // recent-favorite-missing
                            // (v10.355.0): one pass,
                            // missing + already =
                            // recent total.
                            // recent-viewed-50
                            // (v10.500.0): the pass
                            // now covers every
                            // resolved recent app,
                            // not just the five
                            // shown.
                            val recentMissingIds =
                                hashSetEntry<String>(
                                    recentViewed.sizeEntry() * 2 + 2
                                )
                            var recentAlready = 0
                            for (app in recentViewed) {
                                if (app.id in state.favorites) {
                                    recentAlready++
                                } else {
                                    recentMissingIds.addEntry(app.id)
                                }
                            }
                            if (recentMissingIds.isNotEmptyEntry()) {
                                itemEntry(key = "recent-favorite-missing", contentType = "recent-favorite") {
                                    AppButtonEntry(
                                        onClick = {
                                            showRecentFavoriteConfirm =
                                                true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppIconEntry(IconFavorite)
                                        SpacerW8Entry()
                                        AppPlainTextEntry(
                                            recentFavoriteButtonText(
                                                recentMissingIds.sizeEntry()
                                            )
                                        )
                                    }
                                }
                            }
                            if (recentFavoriteFeedback != null) {
                                itemEntry(key = "recent-favorite-feedback", contentType = "recent-favorite") {
                                    AppBodySemiBoldTextEntry(
                                        recentFavoriteFeedback ?: "",
                                        color = appPrimaryColorEntry(),
                                    )
                                }
                            }
                            if (showRecentFavoriteConfirm) {
                                itemEntry(key = "recent-favorite-dialog", contentType = "recent-favorite") {
                                    AppAlertDialogEntry(
                                        onDismissRequest = {
                                            showRecentFavoriteConfirm =
                                                false
                                        },
                                        title = {
                                            AppPlainTextEntry(
                                                "收藏最近看过的？"
                                            )
                                        },
                                        text = {
                                            AppPlainTextEntry(
                                                recentFavoriteConfirmText(
                                                    recentMissingIds.sizeEntry(),
                                                    recentAlready,
                                                    recentMissingCatalog,
                                                )
                                            )
                                        },
                                        confirmButton = {
                                            AppButtonEntry(
                                                onClick = {
                                                    showRecentFavoriteConfirm =
                                                        false
                                                    val added =
                                                        state.importFavoritesEntry(
                                                            recentMissingIds
                                                        )
                                                    recentFavoriteFeedback =
                                                        recentFavoriteFeedbackText(
                                                            added
                                                        )
                                                    hapticsTickEntry()
                                                },
                                            ) {
                                                AppPlainTextEntry("收藏")
                                            }
                                        },
                                        dismissButton = {
                                            AppTextButtonEntry(
                                                onClick = {
                                                    showRecentFavoriteConfirm =
                                                        false
                                                },
                                            ) { AppPlainTextEntry("先不") }
                                        }
                                    )
                                }
                            }
                            // recent-clear-confirm
                            // (v10.419.0): stored
                            // count is what clear
                            // really removes; the
                            // shown count is the
                            // home section's five.
                            if (recentClearFeedback != null &&
                                recentViewed.isEmptyEntry()
                            ) {
                                itemEntry(key = "recent-clear-feedback", contentType = "recent-clear") {
                                    AppBodySemiBoldTextEntry(
                                        recentClearFeedback ?: "",
                                        color = appPrimaryColorEntry(),
                                    )
                                }
                            }
                            if (showRecentClearConfirm) {
                                itemEntry(key = "recent-clear-dialog", contentType = "recent-clear") {
                                    AppAlertDialogEntry(
                                        onDismissRequest = {
                                            showRecentClearConfirm =
                                                false
                                        },
                                        title = {
                                            AppPlainTextEntry(
                                                "清空最近看过？"
                                            )
                                        },
                                        text = {
                                            AppPlainTextEntry(
                                                recentClearConfirmText(
                                                    state.recentlyViewed
                                                        .sizeEntry(),
                                                    shownRecent
                                                        .sizeEntry(),
                                                    recentViewed
                                                        .sizeEntry(),
                                                )
                                            )
                                        },
                                        confirmButton = {
                                            AppButtonEntry(
                                                onClick = {
                                                    showRecentClearConfirm =
                                                        false
                                                    val cleared =
                                                        state.recentlyViewed
                                                            .sizeEntry()
                                                    state
                                                        .clearRecentlyViewedEntry()
                                                    recentClearFeedback =
                                                        recentClearFeedbackText(
                                                            cleared
                                                        )
                                                    hapticsTickEntry()
                                                },
                                            ) {
                                                AppPlainTextEntry(
                                                    recentClearConfirmButtonText(
                                                        state.recentlyViewed
                                                            .sizeEntry()
                                                    )
                                                )
                                            }
                                        },
                                        dismissButton = {
                                            AppTextButtonEntry(
                                                onClick = {
                                                    showRecentClearConfirm =
                                                        false
                                                },
                                            ) {
                                                AppPlainTextEntry("先不")
                                            }
                                        }
                                    )
                                }
                            }
                            },
                            SharedHomeSectionCurated to {
                    val curatedTop = homeCuratedTop
                    if (curatedTop.isNotEmptyEntry()) {
                        itemEntry(key = "title-curated", contentType = "title-curated") {
                            SectionTitleEntry(homeShelfTitleText("精选推荐", curatedTop.sizeEntry(), homeLists.curatedTotal, "符合"))
                        }
                        itemsEntry(curatedTop, key = { "cur-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            },
                            SharedHomeSectionExternal to {
                    val externalApps = homeExternal
                    if (externalApps.isNotEmptyEntry()) {
                        itemEntry(key = "title-external", contentType = "title-external") {
                            SectionTitleEntry(homeShelfTitleText("官方外链专区", externalApps.sizeEntry(), homeLists.externalCount, "官方外链"))
                        }
                        itemsEntry(externalApps, key = { "ext-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            },
                            SharedHomeSectionRandomPick to {
                    itemEntry(key = "random-pick", contentType = "random-pick") {
                        OutlinedButton(
                            onClick = pickRandomHome,
                            shapes = appButtonShapesEntry(),
                            modifier = SharedFillMaxWidthHeightInMin52, border = appOutlinedButtonBorderEntry(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            AppPlainTextEntry(
                                "随便逛逛：从 ${apps.sizeEntry()}" +
                                    " 个里随机看一个，不连着重复"
                            )
                        }
                    }
                            },
                            SharedHomeSectionAutoNew to {
                    val newAuto = homeNewAuto
                    if (newAuto.isNotEmptyEntry()) {
                        itemEntry(key = "title-auto", contentType = "title-auto") {
                            SectionTitleEntry(homeShelfTitleText("自动发现新货", newAuto.sizeEntry(), homeLists.newAutoTotal, "自动发现"))
                        }
                        itemsEntry(newAuto, key = { "auto-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            },
                            SharedHomeSectionScreenshotRich to {
                        // Screenshot-rich (v3.2.0): one shared
                        // isScreenshotRich rule (>=3 official
                        // shots) for home/category/search/
                        // updates/detail.
                        val shotRich = homeShotRich
                        if (shotRich.isNotEmptyEntry()) {
                            itemEntry(key = "title-shot-rich", contentType = "title-shot-rich") {
                                SectionTitleEntry(homeShelfTitleText("截图齐全精选", shotRich.sizeEntry(), homeLists.shotRichTotal, "符合"))
                            }
                            itemsEntry(
                                shotRich,
                                key = { "shotrich-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionDescriptionRich to {
                        // Description-rich (v3.3.0): one shared
                        // isDescriptionRich rule (intro >=60
                        // chars) for home/category/search/
                        // updates/detail.
                        val descRich = homeDescRich
                        if (descRich.isNotEmptyEntry()) {
                            itemEntry(key = "title-desc-rich", contentType = "title-desc-rich") {
                                SectionTitleEntry(homeShelfTitleText("介绍清楚精选", descRich.sizeEntry(), homeLists.descRichTotal, "符合"))
                            }
                            itemsEntry(
                                descRich,
                                key = { "desrich-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionProfileComplete to {
                        // Profile-complete (v3.3.0): one shared
                        // isProfileComplete rule (icon + shot +
                        // known license + intro) for home/
                        // category/search/updates/detail.
                        val profileComplete = homeProfileComplete
                        if (profileComplete.isNotEmptyEntry()) {
                            itemEntry(key = "title-profile-complete", contentType = "title-profile-complete") {
                                SectionTitleEntry(homeShelfTitleText("资料齐全精选", profileComplete.sizeEntry(), homeLists.profileCompleteTotal, "符合"))
                            }
                            itemsEntry(
                                profileComplete,
                                key = { "profile-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionHealthyPicks to {
                        // Healthy picks (v2.5.0): high catalog
                        // health + quality, not installed yet, so
                        // the row is always something new to try.
                        val healthy =
                            homeHealthy.firstEntry()
                        if (healthy.isNotEmptyEntry()) {
                            itemEntry(key = "title-healthy", contentType = "title-healthy") {
                                SectionTitleEntry(
                                    homeShelfTitleText(
                                        "状态健康精选",
                                        healthy.sizeEntry(),
                                        homeHealthy
                                            .secondEntry(),
                                        "符合",
                                    )
                                )
                            }
                            itemsEntry(
                                healthy,
                                key = { "healthy-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionActivePicks to {
                        // Active picks (v2.6.0): catalog activity
                        // score (recent release + stars + quality,
                        // stale penalized) top five, wrapping rows
                        // like every other home section.
                        val active = homeActive
                        if (active.isNotEmptyEntry()) {
                            itemEntry(key = "title-active", contentType = "title-active") {
                                SectionTitleEntry(homeShelfTitleText("维护活跃精选", active.sizeEntry(), homeLists.activeTotal, "符合"))
                            }
                            itemsEntry(
                                active,
                                key = { "active-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionFreshWeek to {
                        // Fresh this week (v2.7.0): releases
                        // from the last 7 days, newest first;
                        // hidden entirely when none qualify.
                        val fresh = homeFresh
                        if (fresh.isNotEmptyEntry()) {
                            itemEntry(key = "title-fresh-week", contentType = "title-fresh-week") {
                                SectionTitleEntry(homeShelfTitleText("本周新版", fresh.sizeEntry(), homeLists.freshTotal, "符合"))
                            }
                            itemsEntry(
                                fresh,
                                key = { "freshweek-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionPermissionLight to {
                        // Permission-light picks (v2.8.0):
                        // recorded permissions <=12 and none
                        // high-risk; unknown never qualifies.
                        val light = homeLight
                        if (light.isNotEmptyEntry()) {
                            itemEntry(key = "title-permission-light", contentType = "title-permission-light") {
                                SectionTitleEntry(homeShelfTitleText("权限克制精选", light.sizeEntry(), homeLists.lightTotal, "符合"))
                            }
                            itemsEntry(
                                light,
                                key = { "permlight-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionPermissivePicks to {
                        // Permissive-license picks (v2.9.0):
                        // MIT/Apache/BSD family only; unknown
                        // licenses never qualify.
                        val permissive = homePermissive
                        if (permissive.isNotEmptyEntry()) {
                            itemEntry(key = "title-permissive-picks", contentType = "title-permissive-picks") {
                                SectionTitleEntry(homeShelfTitleText("许可证宽松精选", permissive.sizeEntry(), homeLists.permissiveTotal, "符合"))
                            }
                            itemsEntry(
                                permissive,
                                key = { "permissive-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionSmallApps to {
                        // Small apps (v3.0.0): one shared
                        // isSmallApp rule everywhere; unknown
                        // size / external never qualifies.
                        val smallApps = homeSmallApps
                        if (smallApps.isNotEmptyEntry()) {
                            itemEntry(key = "title-small", contentType = "title-small") {
                                SectionTitleEntry(homeShelfTitleText("轻量小应用", smallApps.sizeEntry(), homeLists.smallAppsTotal, "符合"))
                            }
                            itemsEntry(
                                smallApps,
                                key = { "small-${it.listKey}" },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                            }
                        }
                            },
                            SharedHomeSectionRecentlyUpdated to {
                    val recent = homeRecent
                    if (recent.isNotEmptyEntry()) {
                        itemEntry(key = "title-recent", contentType = "title-recent") { SectionTitleEntry(homeShelfTitleText("最近更新", recent.sizeEntry(), homeLists.recentTotal, "有更新时间")) }
                        itemsEntry(recent, key = { "recent-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            },
                            SharedHomeSectionPopular to {
                    // Popular (v3.1.0): one shared isPopularApp
                    // rule (>=10k recorded stars) everywhere;
                    // unknown stars never qualifies.
                    val popular = homePopular
                    if (popular.isNotEmptyEntry()) {
                        itemEntry(key = "title-popular", contentType = "title-popular") { SectionTitleEntry(homeShelfTitleText("大家都在用", popular.sizeEntry(), homeLists.popularTotal, "符合")) }
                        itemsEntry(popular, key = { "pop-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                    }
                            },
                            SharedHomeSectionCategoryLists to {
                    for ((category, group) in homeCategoryGroups) {
                        itemEntry(key = "title-$category", contentType = "title-$category") {
                            SectionTitleEntry(
                                category + " · " +
                                    group.sizeEntry() + " 个"
                            )
                        }
                        val shownCatGroup =
                            if (category in expandedHomeCats) {
                                group
                            } else {
                                group.takeCachedEntry(5)
                            }
                        if (group.sizeEntry() > 5) {
                            itemEntry(key = "cat-expand-top-$category", contentType = "cat-expand-top-$category") {
                                AppTextButtonEntry(
                                    onClick = {
                                        expandedHomeCats =
                                            if (category in
                                                expandedHomeCats
                                            ) {
                                                expandedHomeCats -
                                                    category
                                            } else {
                                                expandedHomeCats +
                                                    category
                                            }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        if (category in
                                            expandedHomeCats
                                        ) {
                                            "收起，只看前五个"
                                        } else {
                                            "展开全部 " +
                                                group.sizeEntry() + " 个"
                                        }
                                    )
                                }
                            }
                        }
                        itemsEntry(shownCatGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id] ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                        }
                        if (group.sizeEntry() > 5) {
                            itemEntry(key = "cat-expand-$category", contentType = "cat-expand-$category") {
                                AppTextButtonEntry(
                                    onClick = {
                                        expandedHomeCats =
                                            if (category in
                                                expandedHomeCats
                                            ) {
                                                expandedHomeCats -
                                                    category
                                            } else {
                                                expandedHomeCats +
                                                    category
                                            }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        if (category in
                                            expandedHomeCats
                                        ) {
                                            "收起，只看前五个"
                                        } else {
                                            "展开全部 " +
                                                group.sizeEntry() + " 个"
                                        }
                                    )
                                }
                            }
                        }
                    }
                            }
                        )
                    // Slim (v6.23.0): reuse the visible list
                    // computed above instead of filtering
                    // the layout twice more per composition.
                    for (section in visibleSections) {
                        homeSections[section]?.invoke(this)
                    }
                    if (visibleSections.isEmptyEntry()) {
                        itemEntry(key = "home-sections-empty", contentType = "home-sections-empty") {
                            EmptyStateEntry(
                                icon = IconTune,
                                title = "首页区块全藏起来了",
                                subtitle = "目录状态还在上面。" +
                                    "打开任意一个区块，首页就回来了。",
                                actionLabel = "去排首页区块",
                                onAction = onCustomizeHome
                            )
                        }
                    }
                    // Smart recommendations (v1.6.0): local
                    // signals only, reasons on every card.
                    itemEntry(key = "smart-recommend", contentType = "smart-recommend") {
                        SmartRecommendSection(
                            state,
                            onApp,
                            onOpenAll = onOpenRecommend
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryScreen(
    state: StoreState,
    initialCategory: String? = null,
    onOpenDepth: (String) -> Unit = {},
    onApp: (CatalogApp) -> Unit,
) {
    var selected by rememberSaveableEntry {
        mutableStateEntry(
            initialCategory?.takeIfEntry { it.isNotBlankEntry() }
                ?: CATEGORIES.firstEntry()
        )
    }
    var catQuery by rememberSaveableEmptyStringStateEntry()
    // Home shortcut grid jump: honor a changed target even if this
    // screen was already composed once.
    launchedEffectEntry(initialCategory) {
        if (!initialCategory.isNullOrBlankEntry()) {
            selected = initialCategory
            // detail-category-chip (v10.382.0):
            // a jump lands on the whole
            // category, not on whatever the
            // in-category search last filtered
            // it down to (home grid jumps
            // share this). Sort choice stays.
            catQuery = ""
        }
    }
    // category-sort (v10.273.0): user-picked list
    // order; 0 = default (original order,
    // untouched), 1 = stars, 2 = newest,
    // 3 = name. Same apps, same count. One
    // dropdown like search-sort (v10.269.0),
    // not the old sub-filter wall.
    var catSortMode by rememberSaveableZeroIntState()
    var catSortMenuOpen by rememberFalseStateEntry()
    // category-grid-view (v10.551.0): list or
    // icon-grid look at the same category list;
    // same apps, same order, same counts. Kept
    // like the sort choice (this opening only),
    // not a setting.
    var catGridMode by rememberSaveableFalseStateEntry()
    // category-download-page-missing (v10.315.0)
    var confirmDownloadCatPage by rememberFalseStateEntry()
    // Fix (v6.94.0): saveable per-category scroll;
    // detail back / tab switch no longer jumps top.
    val catListState = rememberSaveableLazyListStateEntry("cat-scroll-$selected")
    val catTopVisible = rememberTopBarVisibleEntry(catListState)
    // Perf (v9.5.0): the chip counts used to be
    // remembered inside the auto-hiding
    // AnimatedVisibility below; hiding the bar
    // disposed that composition and showing it
    // again recounted all 2919 apps. Hoisted
    // out, they live as long as the page does.
    // Chip order and counts unchanged.
    val categoryCounts = rememberEntry(state.apps) {
        // Perf (v10.11.0): central cache shared
        // with search + category overview.
        state.categoryCountsEntry()
    }
    val orderedCategories = rememberEntry(categoryCounts) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the count table identity; same chip order.
        orderedCatsCached(categoryCounts) ?: runEntry {
        val pairs = arrayListEntry<Pair<String, Int>>()
        for (category in orderedCategories(
            categoryCounts, true,
        )) {
            pairs.addEntry(
                category to
                    (categoryCounts[category] ?: 0)
            )
        }
        pairs.sortByIntDescendingEntry { it.secondEntry() }
        val out = arrayListEntry<String>(pairs.sizeEntry())
        for (pair in pairs) out.addEntry(pair.firstEntry())
        orderedCatsStore(categoryCounts, out)
        out
        }
    }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("分类") },
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        // FlowRow (v2.3.0): all categories visible, wrapping
        // instead of hiding off the right edge.
        AppExpandVisibilityEntry(catTopVisible) {
        AppFlowRowSpaced8(modifier = SharedFillMaxWidthPaddingH16V8) {
            for (category in orderedCategories) {
                AppFilterChipEntry(
                    selected = selected == category,
                    onClick = {
                        selected = category
                        catQuery = ""
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            "$category " +
                                (categoryCounts[category] ?: 0)
                        )
                    }, border = appFilterChipBorderEntry(true, selected == category)
                )
            }
        }
        }
        // v6.19.0: sort row + 13 sub-filters deleted (user
        // feedback); category chips are the only filter.
        // category-pull-refresh (v10.264.0):
        // pull down on the category list to
        // refresh the catalog, same action
        // as the home pull-to-refresh.
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = {
                state.refreshEntry()
                hapticsTickEntry()
            },
            modifier = SharedFillMaxSize,
        ) {
        AnimatedContentEntry(targetState = selected, label = "category", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) { category ->
            // Slim (v5.3.0): filter+sort+pin used to re-run over
            // the whole catalog on every recomposition; cache it.
            // Slim (v6.22.0): dead sort/sub-filter state
            // from before v6.19.0 deleted; fixed curated
            // first + catalog order, same list as before.
            // State restore (v7.3.0): expanded-all
            // survives detail back / tab switch,
            // per category.
            var showAllCat by rememberSaveableFalseStateEntry(category, catSortMode)
            // Perf (v10.12.0): central per-category
            // cache; switching chips away and back
            // used to rebuild (and for 全部 re-sort)
            // the whole list. Same apps, same order.
            val group = state.categoryGroupEntry(category)
            val sortedGroup = rememberEntry(group, catSortMode) {
                when (catSortMode) {
                    1 -> {
                        val out = arrayListEntry<CatalogApp>(
                            group.sizeEntry()
                        )
                        out.addAllEntry(group)
                        out.sortByDescendingEntry {
                            it.stars ?: -1L
                        }
                        out
                    }
                    2 -> {
                        val out = arrayListEntry<CatalogApp>(
                            group.sizeEntry()
                        )
                        out.addAllEntry(group)
                        out.sortByDescendingEntry {
                            it.publishedAt ?: ""
                        }
                        out
                    }
                    3 -> {
                        val out = arrayListEntry<CatalogApp>(
                            group.sizeEntry()
                        )
                        out.addAllEntry(group)
                        out.sortByEntry {
                            it.name.lowercaseEntry()
                        }
                        out
                    }
                    // list-sort-smallest
                    // (v10.519.0): known sizes
                    // smallest first; no size
                    // recorded (external /
                    // unrecorded) sorts last,
                    // never as fake zero.
                    4 -> {
                        val out = arrayListEntry<CatalogApp>(
                            group.sizeEntry()
                        )
                        out.addAllEntry(group)
                        out.sortByEntry {
                            appSizeSortKey(it.apkSize)
                        }
                        out
                    }
                    else -> group
                }
            }
            // Perf (v6.37.0): take(20) copied on every
            // recomposition (download ticks included).
            // category-search (v10.291.0): search
            // inside this category by name/author/
            // package, stacked on the sort order;
            // plain loop, same rows, same order.
            val filteredGroup = rememberEntry(sortedGroup, catQuery) {
                val q = catQuery.trimEntry()
                if (q.isEmptyEntry()) {
                    sortedGroup
                } else {
                    val out = arrayListEntry<CatalogApp>(
                        sortedGroup.sizeEntry()
                    )
                    for (app in sortedGroup) {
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
            val shownGroup = rememberEntry(filteredGroup, showAllCat) {
                if (showAllCat) filteredGroup else filteredGroup.takeCachedEntry(20)
            }
            // category-grid-view (v10.551.0):
            // columns follow the window width,
            // same breakpoints as the wide
            // navigation rail; rows are plain
            // chunks of the shown list, order
            // and count untouched.
            val catGridWidthDp =
                LocalConfiguration.current.screenWidthDp
            val catGridColumns = when {
                catGridWidthDp >= 840 -> 6
                catGridWidthDp >= 600 -> 4
                else -> 3
            }
            val catGridRows = rememberEntry(
                shownGroup, catGridColumns,
            ) {
                val rows =
                    arrayListEntry<List<CatalogApp>>()
                var start = 0
                while (start < shownGroup.sizeEntry()) {
                    val row = arrayListEntry<CatalogApp>(
                        catGridColumns
                    )
                    var i = start
                    while (i < shownGroup.sizeEntry() &&
                        row.sizeEntry() < catGridColumns
                    ) {
                        row.addEntry(shownGroup[i])
                        i++
                    }
                    rows.addEntry(row)
                    start = i
                }
                rows
            }
            // category-download-page-missing
            // (v10.315.0): same missing test as
            // search page batch (in-store, not
            // installed, not already downloading/
            // queued/verifying/ready), over the
            // shown page only.
            val catPageMissing = rememberEntry(
                shownGroup, state.installedTick,
                state.downloads,
            ) {
                val out = arrayListEntry<CatalogApp>(
                    shownGroup.sizeEntry()
                )
                for (app in shownGroup) {
                    val dl = state.downloads[app.id]
                    if (!app.isExternal &&
                        state.installedEntry(app) == null &&
                        (dl == null ||
                            dl == SharedDownloadIdle ||
                            dl is DownloadState.Failed)
                    ) {
                        out.addEntry(app)
                    }
                }
                out
            }
            val catPageMissingBytes =
                rememberEntry(catPageMissing) {
                    var total = 0L
                    for (app in catPageMissing) {
                        total += app.apkSize
                    }
                    total
                }
            // Slim (v5.8.0): featured sort cached on the
            // group instead of re-sorting on every
            // recomposition (download ticks included).
            val featured =
                state.categoryFeaturedAppsEntry(category)
            // category-download-page-missing
            // (v10.315.0)
            if (confirmDownloadCatPage) {
                val catContext = appContextEntry()
                AppAlertDialogEntry(
                    onDismissRequest = {
                        confirmDownloadCatPage = false
                    },
                    title = {
                        AppPlainTextEntry(
                            "下载本分类这一页没装的？"
                        )
                    },
                    text = {
                        AppPlainTextEntry(
                            categoryDownloadConfirmText(
                                catPageMissing.sizeEntry(),
                                formatSizeEntry(
                                    catPageMissingBytes
                                ),
                            )
                        )
                    },
                    confirmButton = {
                        AppButtonEntry(
                            onClick = {
                                val targets = catPageMissing
                                for (app in targets) {
                                    state.downloadEntry(app)
                                }
                                toastMakeTextEntry(
                                    catContext,
                                    categoryDownloadQueuedText(
                                        targets.sizeEntry()
                                    ),
                                    SharedToastLengthShort,
                                ).showEntry()
                                confirmDownloadCatPage = false
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                categoryDownloadConfirmButtonText(
                                    catPageMissing.sizeEntry()
                                )
                            )
                        }
                    },
                    dismissButton = {
                        AppTextButtonEntry(
                            onClick = {
                                confirmDownloadCatPage = false
                            },
                        ) { AppPlainTextEntry("先不") }
                    }
                )
            }
            if (group.isEmptyEntry()) {
                EmptyStateEntry(
                    icon = IconSearchOff,
                    title = "这个分类暂时是空的",
                    subtitle = "目录刷新后如果有新 App，" +
                        "会出现在这里。",
                    actionLabel = "刷新目录",
                    onAction = { state.refreshEntry() }
                )
            } else {
                AppPageList(state = catListState) {
                    itemEntry(key = "category-header-$category", contentType = "category-header-$category") {
                        CategoryHeaderStats(
                            state, category, group, onOpenDepth,
                            onApp
                        )
                    }
                    if (featured.isNotEmptyEntry()) {
                        itemEntry(key = "category-featured-$category", contentType = "category-featured-$category") {
                            CategoryFeaturedRow(
                                state,
                                apps = featured,
                                onApp = onApp
                            )
                        }
                    }
                    itemEntry(key = "category-sort-$category", contentType = "category-sort-$category") {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth,
                        ) {
                            AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                                AppTextEntry(
                                    "名单 · " + group.sizeEntry() + " 个",
                                    style = appLabelLargeStyleEntry(),
                                    color = appOnSurfaceVariantColorEntry(),
                                    modifier = SharedPaddingH16V2
                                )
                            }
                            TextButton(
                                onClick = {
                                    catGridMode = !catGridMode
                                    hapticsTickEntry()
                                },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) {
                                AppPlainTextEntry(
                                    if (catGridMode) {
                                        "列表"
                                    } else {
                                        "网格"
                                    }
                                )
                            }
                            AppBoxEntry(modifier = SharedPaddingH16V2) {
                                TextButton(
                                    onClick = { catSortMenuOpen = true },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        "排序：" + when (catSortMode) {
                                            1 -> "星标最高"
                                            2 -> "最近更新"
                                            3 -> "名称"
                                            4 -> "包最小"
                                            else -> "默认顺序"
                                        }
                                    )
                                }
                                DropdownMenu(
                                    expanded = catSortMenuOpen,
                                    onDismissRequest = { catSortMenuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { AppPlainTextEntry("默认顺序") },
                                        leadingIcon = if (catSortMode == 0) {
                                            {
                                                AppIconEntry(
                                                    IconCheckCircle,
                                                    modifier = SharedSize16
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            catSortMode = 0
                                            catSortMenuOpen = false
                                            hapticsTickEntry()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { AppPlainTextEntry("星标最高") },
                                        leadingIcon = if (catSortMode == 1) {
                                            {
                                                AppIconEntry(
                                                    IconCheckCircle,
                                                    modifier = SharedSize16
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            catSortMode = 1
                                            catSortMenuOpen = false
                                            hapticsTickEntry()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { AppPlainTextEntry("最近更新") },
                                        leadingIcon = if (catSortMode == 2) {
                                            {
                                                AppIconEntry(
                                                    IconCheckCircle,
                                                    modifier = SharedSize16
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            catSortMode = 2
                                            catSortMenuOpen = false
                                            hapticsTickEntry()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { AppPlainTextEntry("名称") },
                                        leadingIcon = if (catSortMode == 3) {
                                            {
                                                AppIconEntry(
                                                    IconCheckCircle,
                                                    modifier = SharedSize16
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            catSortMode = 3
                                            catSortMenuOpen = false
                                            hapticsTickEntry()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { AppPlainTextEntry("包最小") },
                                        leadingIcon = if (catSortMode == 4) {
                                            {
                                                AppIconEntry(
                                                    IconCheckCircle,
                                                    modifier = SharedSize16
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = {
                                            catSortMode = 4
                                            catSortMenuOpen = false
                                            hapticsTickEntry()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    itemEntry(key = "category-search-$category", contentType = "category-search-$category") {
                        AppOutlinedTextFieldEntry(
                            value = catQuery,
                            onValueChange = {
                                catQuery = it.takeEntry(100)
                            },
                            modifier = SharedFillMaxWidth,
                            placeholder = {
                                AppPlainTextEntry("在本分类里搜名称、作者或包名")
                            },
                            leadingIcon = { AppIconEntry(IconSearch) },
                            trailingIcon = if (catQuery.isNotEmptyEntry()) {
                                {
                                    AppIconButtonEntry(
                                        onClick = {
                                            catQuery = ""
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
                    if (catQuery.trimEntry().isNotEmptyEntry()) {
                        itemEntry(key = "category-found-$category", contentType = "category-found-$category") {
                            AppBodyTextEntry(
                                "找到 " + filteredGroup.sizeEntry() + " 个",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    if (filteredGroup.isEmptyEntry() &&
                        catQuery.trimEntry().isNotEmptyEntry()
                    ) {
                        itemEntry(key = "category-search-empty-$category", contentType = "category-search-empty-$category") {
                            EmptyStateEntry(
                                icon = IconSearchOff,
                                title = "本分类里没搜到",
                                subtitle = "换个词试试，或者清空搜索看本分类全部。",
                                actionLabel = "清空搜索",
                                onAction = { catQuery = "" }
                            )
                        }
                    }
                    if (catPageMissing.isNotEmptyEntry()) {
                        itemEntry(key = "category-download-page-missing-$category", contentType = "category-download-page-missing-$category") {
                            AppButtonEntry(
                                onClick = {
                                    confirmDownloadCatPage = true
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    categoryDownloadButtonText(
                                        catPageMissing.sizeEntry()
                                    )
                                )
                            }
                        }
                    }
                    if (filteredGroup.sizeEntry() > 20) {
                        itemEntry(key = "category-expand-top-$category", contentType = "category-expand-top-$category") {
                            AppTextButtonEntry(
                                onClick = {
                                    showAllCat = !showAllCat
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (showAllCat) {
                                        "收起，只看前二十个"
                                    } else {
                                        "展开全部 " +
                                            filteredGroup.sizeEntry() + " 个"
                                    }
                                )
                            }
                        }
                    }
                    if (catGridMode) {
                        itemsEntry(
                            catGridRows,
                            key = {
                                "cat-grid-" +
                                    it.firstEntry().listKey
                            },
                            contentType = { "app-grid" },
                        ) { rowApps ->
                            AppRowSpaced8(
                                modifier = sharedAnimateItem(),
                            ) {
                                for (app in rowApps) {
                                    CategoryGridCell(
                                        state = state,
                                        app = app,
                                        modifier =
                                            sharedWeightEntry(1f),
                                        onApp = onApp,
                                    )
                                }
                                var filler = rowApps.sizeEntry()
                                while (filler < catGridColumns) {
                                    AppBoxEntry(
                                        modifier =
                                            sharedWeightEntry(1f)
                                    )
                                    filler++
                                }
                            }
                        }
                    } else {
                    itemsEntry(shownGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                        AppRowEntry(
                            modifier = sharedAnimateItem(),
                            app = app,
                            pinned = app.origin == "curated",
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id] ?: SharedDownloadIdle,
                            onClick = { onApp(app) },
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) }
                        )
                    }
                    }
                    if (filteredGroup.sizeEntry() > 20) {
                        itemEntry(key = "category-expand-$category", contentType = "category-expand-$category") {
                            AppTextButtonEntry(
                                onClick = {
                                    showAllCat = !showAllCat
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (showAllCat) {
                                        "收起，只看前二十个"
                                    } else {
                                        "展开全部 " +
                                            filteredGroup.sizeEntry() + " 个"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/** Featured picks for one category: curated first, then stars. */
internal fun categoryFeatured(apps: List<CatalogApp>): List<CatalogApp> {
    // Perf (v6.32.0): bounded top-8 insertion instead of
    // sorting the whole category then taking 8. Same
    // comparator; strict-better insertion keeps ties in
    // catalog order, exactly like the stable sort did.
    val comparator = categoryFeaturedComparator
    val top = arrayListEntry<CatalogApp>(8)
    for (app in apps) {
        var pos = top.sizeEntry()
        while (pos > 0 &&
            comparator.compare(app, top[pos - 1]) < 0
        ) {
            pos--
        }
        if (pos < 8) {
            top.addEntry(pos, app)
            if (top.sizeEntry() > 8) {
                top.removeAtEntry(top.lastIndexEntry())
            }
        }
    }
    return top
}

/** Category header stats (v0.9.0): counts, installed/update state
 *  on this device, average size, freshest app — all real numbers. */
@Composable
private fun CategoryStat(value: String, label: String) {
    AppColumnCentered {
        AppHeadlineMediumBoldTextEntry(value, color = appOnPrimaryContainerColorEntry())
        AppTextEntry(
            label,
            style = appLabelMediumStyleEntry(),
            color = appOnPrimaryContainerColorEntry()
        )
    }
}

@Composable
private fun CategoryHeaderStats(
    state: StoreState,
    category: String,
    group: List<CatalogApp>,
    onOpenDepth: (String) -> Unit = {},
    onApp: (CatalogApp) -> Unit = {},
) {
    // In-category random (v7.3.0): pool is the
    // already-filtered group (全部 = whole catalog
    // in time order), no extra catalog scan.
    var lastCatRandomId by rememberSaveableEntry(category) {
        mutableStateEntry<String?>(null)
    }
    // category-subscribe-chip (v10.339.0):
    // subscribe feedback for this category
    // only; keyed remember clears it when
    // the category chip switches.
    var catSubFeedback by rememberNullState<String>(category)
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.5.0): two uncached counts called installed()
    // twice per app on every recompose; one remembered pass
    // now, same numbers.
    // Simpler (v7.6.0): one pass also counts in-store
    // apps; header title + chip already show the total,
    // so the old 收录 stat only repeated it.
    val headerCounts = rememberEntry(
        group, state.installedTick, state.ignoredUpdates,
    ) {
        // Perf (v10.28.0): re-entry cache keyed by
        // group identity + tick + ignored set;
        // same three numbers.
        headerCountsCached(state, group) ?: runEntry {
        var installed = 0
        var updates = 0
        var inStore = 0
        for (app in group) {
            if (!app.isExternal) inStore++
            val info = state.installedEntry(app) ?: continue
            installed++
            if (hasUpdateEntry(app, info) &&
                app.id !in state.ignoredUpdates
            ) {
                updates++
            }
        }
        val builtCounts =
            listOfEntry(inStore, installed, updates)
        headerCountsStore(state, group, builtCounts)
        builtCounts
        }
    }
    val inStoreCount = headerCounts[0]
    val installedCount = headerCounts[1]
    val updateCount = headerCounts[2]
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appPrimaryContainerColorEntry(),
    ) {
        AppColumnPadding18 {
            AppCenterRowEntry() {
                AppCenterBoxEntry(
                    modifier = sharedThenClipEntry(SharedSize48, appLargeShapeEntry())
                        .thenEntry(sharedBackgroundModifierEntry(
                            appSurfaceContainerLowestColor())),
                ) {
                    AppIconEntry(
                        categoryIconEntry(category),
                        tint = appOnPrimaryContainerColorEntry(),
                        modifier = SharedSize28
                    )
                }
                SpacerW14Entry()
                AppHeadlineBoldTextEntry(
                    category + " · ${group.sizeEntry()}" + " 个 App",
                    color = appOnPrimaryContainerColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis,
                    modifier = sharedWeightEntry(1f)
                )
            }
            SpacerH14Entry()
            AppRowSpaceBetween(modifier = SharedFillMaxWidth) {
                CategoryStatEntry(
                    "$inStoreCount", "店内直装"
                )
                CategoryStatEntry(
                    "$installedCount", "你已装"
                )
                CategoryStatEntry(
                    "$updateCount", "有新版"
                )
            }
            AppFlowRowSpaced8V4 {
                AppTextButtonEntry(
                    onClick = {
                        hapticsTickEntry()
                        onOpenDepth(category)
                    },
                ) { AppPlainTextEntry("趋势 / 活跃榜 / 质量榜") }
                AppTextButtonEntry(
                    onClick = {
                        hapticsTickEntry()
                        val picked = group
                            .randomAvoidingEntry(
                                lastCatRandomId,
                            ) { it.id }
                        if (picked != null) {
                            lastCatRandomId = picked.id
                            onApp(picked)
                        }
                    },
                ) {
                    AppIconEntry(
                        IconShuffle,
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry(
                        if (category == "全部") {
                            "随机看一个"
                        } else {
                            "在本分类随机看一个"
                        }
                    )
                }
                // category-subscribe-chip (v10.339.0)
                if (category != "全部") {
                    val catSubscribed =
                        state.isCatalogSubscribedEntry(
                            CatalogSubscriptionKind.CATEGORY,
                            category,
                        )
                    AppFilterChipEntry(
                        selected = catSubscribed,
                        onClick = {
                            val nowOn = state
                                .toggleCatalogSubscriptionEntry(
                                    CatalogSubscriptionKind
                                        .CATEGORY,
                                    category,
                                )
                            catSubFeedback =
                                categorySubscribeFeedbackText(
                                    category, nowOn,
                                    catSubscribed,
                                )
                            hapticsTickEntry()
                        },
                        label = {
                            AppPlainTextEntry(
                                categorySubscribeChipText(
                                    catSubscribed,
                                )
                            )
                        }, border = appFilterChipBorderEntry(
                            true, catSubscribed,
                        )
                    )
                }
            }
            // category-subscribe-chip (v10.339.0)
            if (catSubFeedback != null) {
                SpacerH6Entry()
                AppBodyTextEntry(
                    catSubFeedback ?: "",
                    color = appOnPrimaryContainerColorEntry()
                )
            }
        }
    }
}

/** Horizontal featured cards inside a category (v0.9.0). */
@Composable
@Composable
private fun CategoryGridCell(
    state: StoreState,
    app: CatalogApp,
    modifier: Modifier,
    onApp: (CatalogApp) -> Unit,
) {
    // category-grid-view (v10.551.0): one grid
    // cell opens the detail page, same as a
    // list row tap. The small line names the
    // state in words: external first (never
    // dressed as an in-store download), then
    // update / installed, else the recorded
    // size (formatSize says unknown itself).
    val installed = state.installedEntry(app)
    val statusText = when {
        app.isExternal -> "官方外链"
        installed != null &&
            hasUpdateEntry(app, installed) -> "有更新"
        installed != null -> "已装"
        else -> formatSizeEntry(app.apkSize)
    }
    AppCardEntry(
        onClick = { onApp(app) },
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerColorEntry(),
        modifier = modifier,
    ) {
        AppColumnCenteredEntry(
            modifier = SharedFillMaxWidthPadding14,
        ) {
            AppIconEntry(app, size = 56)
            SpacerH8Entry()
            AppTitleSemiBoldTextEntry(
                app.name,
                textAlign = SharedTextAlignCenter,
                maxLines = 2,
                overflow = SharedOverflowEllipsis,
            )
            SpacerH4Entry()
            AppCenterRowEntry() {
                if (app.id in state.favorites) {
                    AppIconEntry(
                        IconFavorite,
                        tint = appErrorColorEntry(),
                        modifier = SharedSize16,
                    )
                    SpacerW4Entry()
                }
                AppSmallTextEntry(
                    statusText,
                    color = appOnSurfaceVariantColorEntry(),
                    textAlign = SharedTextAlignCenter,
                    maxLines = 1,
                    overflow = SharedOverflowEllipsis,
                )
            }
        }
    }
}

private fun CategoryFeaturedRow(
    state: StoreState,
    apps: List<CatalogApp>,
    onApp: (CatalogApp) -> Unit,
) {
    Column {
        SectionTitleEntry("本分类精选 · " + apps.sizeEntry() + " 个")
        ScrollbarLazyRowEntry(
            horizontalArrangement = SpacedBy12,
            contentPadding = RowContentPadding2,
            modifier = SharedFillMaxWidth,
        ) {
            itemsEntry(apps, key = { "cat-card-${it.listKey}" }, contentType = { "app" }) { app ->
                AppCardEntry(
                    onClick = { onApp(app) },
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerColorEntry(),
                    modifier = SharedWidthIn220To280,
                ) {
                    AppColumnPadding16 {
                        AppCenterRowEntry() {
                            AppIconEntry(app, size = 56)
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    app.name,
                                    maxLines = 2,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppSmallTextEntry(
                                    app.author,
                                    color = appOnSurfaceVariantColorEntry(),
                                    maxLines = 2,
                                    overflow = SharedOverflowEllipsis
                                )
                            }
                        }
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            app.intro,
                            color = appOnSurfaceVariantColorEntry(),
                            maxLines = 2,
                            overflow = SharedOverflowEllipsis
                        )
                        SpacerH8Entry()
                        AppTextEntry(
                            app.versionName + " · " +
                                formatSizeEntry(app.apkSize) +
                                (app.stars?.letEntry {
                                    " · ★ ${formatStarsEntry(it)}"
                                } ?: ""),
                            style = appLabelMediumStyleEntry(),
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH12Entry()
                        InstallButtonEntry(
                            app,
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id]
                                ?: SharedDownloadIdle,
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) },
                            modifier = SharedFillMaxWidth
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SearchScreen(
    state: StoreState,
    initialQuery: String = "",
    fromSelection: Boolean = false,
    fromMarketLink: Boolean = false,
    fromDrop: Boolean = false,
    onApp: (CatalogApp) -> Unit,
) {
    var query by rememberSaveableEmptyStringStateEntry()
    // share-in (v10.521.0): a shared
    // text that matched nothing exact
    // lands here prefilled; the note
    // under the box says where the
    // words came from until they are
    // edited. Manual entry passes an
    // empty initial query and is
    // unchanged, saved query included.
    launchedEffectEntry(initialQuery) {
        if (initialQuery.isNotEmptyEntry()) {
            query = initialQuery
        }
    }
    val context = appContextEntry()
    var history by rememberEntry {
        mutableStateEntry(
            SearchHistoryStore.load(context)
        )
    }
    // search-history-guard (v10.483.0):
    // clear asks first, the 12-word cap
    // and a paused recording switch are
    // stated on this page, and single
    // deletes / clears report in place.
    // Page-local state: leaving the
    // search page drops the note.
    var historyFeedback by rememberNullState<String>()
    var confirmClearHistory by rememberFalseStateEntry()
    // voice-search (v10.537.0): system
    // speech recognition fills the box;
    // the store holds no recording
    // permission and sends nothing.
    var voiceFeedback by rememberNullState<String>()
    val voiceLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts
                .StartActivityForResult(),
        ) { result ->
            val spoken =
                if (result.resultCode ==
                    Activity.RESULT_OK
                ) {
                    result.data
                        ?.getStringArrayListExtra(
                            RecognizerIntent
                                .EXTRA_RESULTS
                        )
                        ?.firstOrNull()
                        ?.trim()
                } else {
                    null
                }
            if (spoken == null ||
                spoken.isEmpty()
            ) {
                voiceFeedback =
                    voiceSearchFeedbackText(3)
            } else {
                query = spoken.takeEntry(100)
                voiceFeedback =
                    voiceSearchFilledText(query)
                hapticsTickEntry()
            }
        }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("搜索") },
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        AppOutlinedTextFieldEntry(
            value = query,
            // Hardening (v6.95.0): a pasted mega-text
            // query re-scored the whole 2000+ catalog
            // per keystroke; cap at 100 chars, far
            // beyond any real app/author/package name.
            onValueChange = {
                // v10.27.0: same 100-char cap via
                // the surrogate-safe central cut,
                // so a pasted emoji at the boundary
                // cannot leave half a character.
                query = it.takeEntry(100)
            },
            modifier = SharedFillMaxWidthPaddingH16V8,
            placeholder = { AppPlainTextEntry("名称、作者或包名") },
            leadingIcon = { AppIconEntry(IconSearch) },
            trailingIcon = {
                AppRowEntry {
                    AppIconButtonEntry(
                        onClick = {
                            voiceFeedback = null
                            if (state.offlineMode) {
                                voiceFeedback =
                                    voiceSearchFeedbackText(1)
                            } else {
                                try {
                                    val voiceIntent =
                                        intentEntry(
                                            RecognizerIntent
                                                .ACTION_RECOGNIZE_SPEECH
                                        )
                                    voiceIntent.putExtra(
                                        RecognizerIntent
                                            .EXTRA_LANGUAGE_MODEL,
                                        RecognizerIntent
                                            .LANGUAGE_MODEL_FREE_FORM,
                                    )
                                    voiceIntent.putExtra(
                                        RecognizerIntent
                                            .EXTRA_PROMPT,
                                        voiceSearchPromptText(),
                                    )
                                    voiceLauncher.launch(
                                        voiceIntent
                                    )
                                } catch (
                                    _: ActivityNotFoundException
                                ) {
                                    voiceFeedback =
                                        voiceSearchFeedbackText(2)
                                }
                            }
                            hapticsTickEntry()
                        },
                    ) {
                        AppDescribedIconEntry(
                            IconMic,
                            contentDescription = "语音搜索",
                        )
                    }
                    if (query.isNotEmptyEntry()) {
                        AppIconButtonEntry(
                            onClick = { query = "" },
                        ) {
                            AppDescribedIconEntry(
                                IconClose,
                                contentDescription = "清空搜索",
                            )
                        }
                    }
                }
            },
            singleLine = true,
            shape = appExtraLargeShapeEntry()
        )
        val voiceNote = voiceFeedback
        if (voiceNote != null) {
            AppBodySemiBoldTextEntry(
                voiceNote,
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        if (initialQuery.isNotEmptyEntry() &&
            query == initialQuery
        ) {
            AppSmallTextEntry(
                if (fromDrop) {
                    droppedSearchNoteText(
                        initialQuery
                    )
                } else if (fromMarketLink) {
                    marketSearchNoteText(
                        initialQuery
                    )
                } else if (fromSelection) {
                    selectedSearchNoteText(
                        initialQuery
                    )
                } else {
                    sharedSearchNoteText(
                        initialQuery
                    )
                },
                color = appOnSurfaceVariantColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        if (query.isEmptyEntry()) {
            if (history.isNotEmptyEntry()) {
                AppTitleSemiBoldTextEntry(
                    searchHistoryTitleText(
                        history.sizeEntry()
                    ),
                    modifier = SharedPaddingH16V2
                )
                AppSmallTextEntry(
                    searchHistoryHintText(
                        state.recordHistory
                    ),
                    color = appOnSurfaceVariantColorEntry(),
                    modifier = SharedPaddingH16V2
                )
                AppFlowRowFillH16V4Spaced8 {
                    for (h in history) {
                        InputChip(
                            colors = appInputChipColors(),
                            selected = false,
                            onClick = { query = h },
                            label = { AppPlainTextEntry(h) },
                            trailingIcon = {
                                AppIconButtonEntry(
                                    onClick = {
                                        history = com.tuxunopen.android.data
                                            .SearchHistoryStore.remove(context, h)
                                        historyFeedback =
                                            searchHistoryRemovedFeedbackText(
                                                h,
                                                history.sizeEntry(),
                                            )
                                        hapticsTickEntry()
                                    },
                                    modifier = SharedSize24,
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "删掉搜索记录 $h",
                                        modifier = SharedSize16
                                    )
                                }
                            }, elevation = appInputChipElevation(), border = appInputChipBorder(true, false),
                            shapes = appInputChipShapes()
                        )
                    }
                    AppFilterChipEntry(
                        selected = false,
                        onClick = {
                            confirmClearHistory = true
                            hapticsTickEntry()
                        },
                        label = { AppPlainTextEntry("清空") }, border = appFilterChipBorderEntry(true, false)
                    )
                }
            } else if (!state.recordHistory &&
                historyFeedback == null
            ) {
                AppSmallTextEntry(
                    searchHistoryPausedEmptyText(),
                    color = appOnSurfaceVariantColorEntry(),
                    modifier = SharedPaddingH16V2
                )
            }
            val historyNote = historyFeedback
            if (historyNote != null) {
                AppBodySemiBoldTextEntry(
                    historyNote,
                    color = appPrimaryColorEntry(),
                    modifier = SharedPaddingH16V2
                )
            }
        }
        if (confirmClearHistory &&
            history.isNotEmptyEntry()
        ) {
            val clearHistoryCount = history.sizeEntry()
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmClearHistory = false
                },
                title = {
                    AppPlainTextEntry("清空最近搜过？")
                },
                text = {
                    AppPlainTextEntry(
                        searchHistoryClearConfirmText(
                            clearHistoryCount,
                            state.recordHistory,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            SearchHistoryStore.clear(context)
                            history = emptyListEntry()
                            confirmClearHistory = false
                            historyFeedback =
                                searchHistoryClearedFeedbackText(
                                    clearHistoryCount
                                )
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            searchHistoryClearConfirmButtonText(
                                clearHistoryCount
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        confirmClearHistory = false
                    }) {
                        AppPlainTextEntry("先不")
                    }
                }
            )
        }
        if (query.isEmptyEntry()) {
            AppFlowRowFillH16V4Spaced8 {
                AppTitleSemiBoldTextEntry(
                    "热门"
                )
                for (kw in HOT_KEYWORDS) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = { query = kw },
                        label = { AppPlainTextEntry(kw) }, border = appFilterChipBorderEntry(true, false)
                    )
                }
            }
        }
        val searchListState = rememberSaveableLazyListStateEntry("search-scroll")
        val searchTopVisible =
            rememberTopBarVisibleEntry(searchListState)
        // Slim (v6.22.0): the toggle/bucket/license/
        // source/author filters deleted in v6.19.0 left
        // dead state and dead logic behind; keyword +
        // category is the whole search now.
        // State restore (v7.9.0): query already
        // saveable; the picked category now survives
        // tab switches and process restore too.
        var categoryFilter by rememberSaveableEntry {
            mutableStateEntry<String?>(null)
        }
        var showSaveSearch by rememberFalseStateEntry()
        var saveSearchName by rememberEmptyStringStateEntry()
        var saveSearchPinned by rememberFalseStateEntry()
        var saveSearchError by rememberEntry {
            mutableStateEntry<String?>(null)
        }
        var showSavedManager by rememberFalseStateEntry()
        // saved-search-clear-unpinned (v10.300.0)
        var confirmClearUnpinned by rememberFalseStateEntry()
        var savedFeedback by rememberEntry {
            mutableStateEntry<String?>(null)
        }
        // saved-search-rename (v10.336.0)
        var renameSavedTarget by rememberEntry {
            mutableStateEntry<SavedSearch?>(null)
        }
        var renameSavedText by rememberEmptyStringStateEntry()
        var renameSavedError by rememberEntry {
            mutableStateEntry<String?>(null)
        }
        val anyFilter = categoryFilter != null
        fun applySavedSearch(saved: SavedSearch) {
            query = saved.query
            categoryFilter = saved.category
            state.markSavedSearchUsedEntry(saved.id)
            savedFeedback = "已套用保存的搜索「${saved.name}」：" +
                saved.summary() + "。"
            hapticsTickEntry()
        }
        val conditionMeaningful = query.isNotBlankEntry() || anyFilter
        AppExpandVisibilityEntry(searchTopVisible &&
                (state.savedSearches.isNotEmptyEntry() ||
                    conditionMeaningful)) {
        AppFlowRowFillH16V2Spaced8 {
            AppTitleSemiBoldTextEntry(
                    "保存的搜索"
                )
            for (saved in state.savedSearches) {
                AppFilterChipEntry(
                    selected = false,
                    onClick = { applySavedSearch(saved) },
                    label = { AppPlainTextEntry(saved.name) },
                    leadingIcon = if (saved.pinned) {
                        {
                            AppDescribedIconEntry(
                                IconPushPin,
                                contentDescription = "已置顶",
                                modifier = SharedSize16
                            )
                        }
                    } else {
                        null
                    }, border = appFilterChipBorderEntry(true, false)
                )
            }
            AppFilterChipEntry(
                selected = false,
                onClick = {
                    saveSearchName = ""
                    saveSearchPinned = false
                    saveSearchError = null
                    showSaveSearch = true
                },
                enabled = conditionMeaningful,
                label = { AppPlainTextEntry("保存当前条件") },
                leadingIcon = {
                    AppIconEntry(
                        IconBookmark,
                        modifier = SharedSize16
                    )
                }, border = appFilterChipBorderEntry(conditionMeaningful, false)
            )
            if (state.savedSearches.isNotEmptyEntry()) {
                AppFilterChipEntry(
                    selected = false,
                    onClick = { showSavedManager = true },
                    label = { AppPlainTextEntry("管理") }, border = appFilterChipBorderEntry(true, false)
                )
            }
        }
        }
        AppFadeVisibilityEntry(savedFeedback != null) {
            AppBodySemiBoldTextEntry(
                savedFeedback ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        if (showSaveSearch) {
            AppAlertDialogEntry(
                onDismissRequest = { showSaveSearch = false },
                title = { AppPlainTextEntry("保存当前搜索条件") },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            "会保存关键词和分类，下次点一下" +
                                "就套用。"
                        )
                        SpacerH8Entry()
                        AppBodyTextEntry(
                            savedSearchCapText(
                                state.savedSearches
                                    .sizeEntry()
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = saveSearchName,
                            onValueChange = {
                                // Cap (v10.6.0): stored
                                // name caps at 40; this
                                // stops a mega-paste
                                // freezing the dialog.
                                saveSearchName = it.takeEntry(100)
                                saveSearchError = null
                            },
                            placeholder = {
                                AppPlainTextEntry("起个名字，留空自动按条件生成")
                            },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        AppCenterRowEntry(
                            modifier = SharedPaddingTop8,
                        ) {
                            AppCheckboxEntry(
                                checked = saveSearchPinned,
                                onCheckedChange = {
                                    saveSearchPinned = it
                                }
                            )
                            AppBodyTextEntry(
                                "置顶（常用筛选排在最前面）"
                            )
                        }
                        AppFadeVisibilityEntry(saveSearchError != null) {
                            AppBodyTextEntry(
                                saveSearchError ?: "",
                                color = appErrorColorEntry()
                            )
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            try {
                                val saved = state.saveSearchConditionEntry(
                                    name = saveSearchName,
                                    query = query,
                                    filter = catalogSearchFilterEntry(),
                                    favoritesOnly = false,
                                    category = categoryFilter,
                                    sort = "DEFAULT",
                                    pinned = saveSearchPinned
                                )
                                savedFeedback =
                                    "已保存搜索「${saved.name}」" +
                                    if (saved.pinned) {
                                        "，并置顶了。"
                                    } else {
                                        "。"
                                    }
                                showSaveSearch = false
                            } catch (e: IllegalArgumentException) {
                                saveSearchError = e.messageEntry()
                            }
                        },
                    ) { AppPlainTextEntry("保存") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { showSaveSearch = false }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        if (showSavedManager) {
            AppAlertDialogEntry(
                onDismissRequest = { showSavedManager = false },
                title = { AppPlainTextEntry("管理保存的搜索") },
                text = {
                    AppColumnSpaced10Entry(modifier = Modifier.verticalScrollWithScrollbarEntry()) {
                        AppBodyTextEntry(
                            savedSearchCapText(
                                state.savedSearches
                                    .sizeEntry()
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                        // saved-search-clear-unpinned
                        // (v10.300.0): the unpinned list
                        // is counted once here; the
                        // button number, the confirm
                        // text and the deletions all
                        // use this same list, pinned
                        // searches are never touched.
                        val unpinnedSaved =
                            arrayListEntry<SavedSearch>(
                                state.savedSearches.sizeEntry()
                            )
                        for (saved in state.savedSearches) {
                            if (!saved.pinned) {
                                unpinnedSaved.addEntry(saved)
                            }
                        }
                        if (unpinnedSaved.isNotEmptyEntry()) {
                            if (confirmClearUnpinned) {
                                AppBodyTextEntry(
                                    "清掉 " +
                                        unpinnedSaved.sizeEntry() +
                                        " 个没置顶的保存搜索？" +
                                        "置顶的 " +
                                        (state.savedSearches
                                            .sizeEntry() -
                                            unpinnedSaved
                                                .sizeEntry()) +
                                        " 个不动，删了不能恢复。"
                                )
                                AppFlowRowSpaced8 {
                                    AppTextButtonEntry( onClick = {
                                        val cleared =
                                            unpinnedSaved
                                                .sizeEntry()
                                        for (saved in unpinnedSaved) {
                                            state
                                                .deleteSavedSearchEntry(
                                                    saved.id
                                                )
                                        }
                                        confirmClearUnpinned =
                                            false
                                        savedFeedback =
                                            "已清掉 " + cleared +
                                                " 个没置顶的保存搜索，" +
                                                "置顶的都留着。"
                                        hapticsTickEntry()
                                    }) {
                                        AppPlainTextEntry(
                                            "确认清掉"
                                        )
                                    }
                                    AppTextButtonEntry( onClick = {
                                        confirmClearUnpinned =
                                            false
                                    }) {
                                        AppPlainTextEntry("先不")
                                    }
                                }
                            } else {
                                AppOutlinedButtonFullEntry(
                                    onClick = {
                                        confirmClearUnpinned = true
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        "清掉没置顶的（" +
                                            unpinnedSaved
                                                .sizeEntry() + "）"
                                    )
                                }
                            }
                        }
                        if (state.savedSearches.isEmptyEntry()) {
                            AppBodyTextEntry(
                                "还没有保存的搜索。选好筛选后点" +
                                    "「保存当前条件」就能存下来。"
                            )
                        }
                        for (saved in state.savedSearches) {
                            Column {
                                AppCenterRowEntry(
                                ) {
                                    if (saved.pinned) {
                                        AppDescribedIconEntry(
                                            IconPushPin,
                                            contentDescription = "已置顶",
                                            tint = appPrimaryColorEntry(),
                                            modifier = Modifier
                                                .thenEntry(SharedSize16)
                                        )
                                        SpacerW6Entry()
                                    }
                                    AppTitleSmallSemiBoldTextEntry(saved.name, modifier = sharedWeightEntry(1f))
                                }
                                AppSmallTextEntry(
                                    saved.summary() +
                                        if (saved.useCount > 0) {
                                            " · 用过 ${saved.useCount} 次"
                                        } else {
                                            ""
                                        },
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                AppFlowRowSpaced8 {
                                    AppTextButtonEntry( onClick = {
                                        applySavedSearch(saved)
                                        showSavedManager = false
                                    }) { AppPlainTextEntry("套用") }
                                    AppTextButtonEntry( onClick = {
                                        state.toggleSavedSearchPinEntry(
                                            saved.id
                                        )
                                    }) {
                                        AppPlainTextEntry(
                                            if (saved.pinned) {
                                                "取消置顶"
                                            } else {
                                                "置顶"
                                            }
                                        )
                                    }
                                    AppTextButtonEntry( onClick = {
                                        renameSavedTarget = saved
                                        renameSavedText = saved.name
                                        renameSavedError = null
                                        hapticsTickEntry()
                                    }) { AppPlainTextEntry("改名") }
                                    AppTextButtonEntry( onClick = {
                                        state.deleteSavedSearchEntry(
                                            saved.id
                                        )
                                        savedFeedback =
                                            "已删除保存的搜索" +
                                                "「${saved.name}」。"
                                    }) { AppPlainTextEntry("删除") }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    AppTextButtonEntry( onClick = { showSavedManager = false }) {
                        AppPlainTextEntry("完成")
                    }
                }
            )
        }
        val renameSaved = renameSavedTarget
        if (renameSaved != null) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    renameSavedTarget = null
                    renameSavedError = null
                },
                title = {
                    AppPlainTextEntry("给保存的搜索改名")
                },
                text = {
                    AppColumnEntry(
                        modifier = Modifier.verticalScrollWithScrollbarEntry(),
                    ) {
                        AppBodyTextEntry(
                            savedSearchRenameDialogText(
                                renameSaved.name,
                                renameSaved.summary(),
                                renameSaved.pinned,
                                renameSaved.useCount,
                            )
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = renameSavedText,
                            onValueChange = {
                                renameSavedText =
                                    it.takeEntry(100)
                                renameSavedError = null
                            },
                            placeholder = {
                                AppPlainTextEntry(
                                    "新名字，最多 40 个字"
                                )
                            },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth
                        )
                        AppFadeVisibilityEntry(
                            renameSavedError != null
                        ) {
                            AppBodyTextEntry(
                                renameSavedError ?: "",
                                color = appErrorColorEntry(),
                                modifier = SharedPaddingTop8
                            )
                        }
                    }
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val capped = renameSavedText
                                .trimEntry().takeEntry(40)
                            if (capped.isEmptyEntry()) {
                                renameSavedError =
                                    "名字不能为空，" +
                                        "改个名字再保存。"
                            } else if (capped ==
                                renameSaved.name
                            ) {
                                savedFeedback =
                                    savedSearchRenameFeedbackText(
                                        renameSaved.name,
                                        false,
                                    )
                                renameSavedTarget = null
                                renameSavedError = null
                            } else {
                                var duplicate = false
                                for (other in
                                    state.savedSearches) {
                                    if (other.id !=
                                        renameSaved.id &&
                                        other.name == capped
                                    ) {
                                        duplicate = true
                                        break
                                    }
                                }
                                if (duplicate) {
                                    renameSavedError =
                                        savedSearchRenameDuplicateText(
                                            capped
                                        )
                                } else {
                                    try {
                                        val renamed = state
                                            .renameSavedSearchEntry(
                                                renameSaved.id,
                                                capped,
                                            )
                                        savedFeedback =
                                            if (renamed == null) {
                                                "这条保存的搜索" +
                                                    "已经不在了，" +
                                                    "名字没改成。"
                                            } else {
                                                savedSearchRenameFeedbackText(
                                                    renamed.name,
                                                    true,
                                                )
                                            }
                                        renameSavedTarget = null
                                        renameSavedError = null
                                    } catch (
                                        e: IllegalArgumentException
                                    ) {
                                        renameSavedError =
                                            e.messageEntry()
                                    }
                                }
                            }
                        },
                    ) { AppPlainTextEntry("保存新名字") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = {
                        renameSavedTarget = null
                        renameSavedError = null
                    }) {
                        AppPlainTextEntry("取消")
                    }
                }
            )
        }
        // v6.19.0: every toggle/bucket/license/source filter
        // deleted (user feedback); category chips are the only
        // filter left, auto-hiding on scroll down.
        // Perf (v9.5.0): chip counts hoisted out of
        // the auto-hiding AnimatedVisibility, same
        // as the category page; hiding the bar no
        // longer throws the count away and recounts
        // all 2919 apps on the way back up. Chip
        // order and counts unchanged.
        val searchCatCounts = rememberEntry(state.apps) {
            // Perf (v10.11.0): central cache, same
            // counts and chip order.
            state.categoryCountsEntry()
        }
        val searchCategories =
            rememberEntry(searchCatCounts) {
                orderedCategories(searchCatCounts, true)
            }
        AppExpandVisibilityEntry(searchTopVisible) {
        AppFlowRowFillH16V2Spaced8 {
            for (cat in searchCategories) {
                AppFilterChipEntry(
                    selected = categoryFilter == cat,
                    onClick = {
                        categoryFilter =
                            if (categoryFilter == cat) null else cat
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            cat + " " +
                                (searchCatCounts[cat] ?: 0)
                        )
                    }, border = appFilterChipBorderEntry(true, categoryFilter == cat)
                )
            }
        }
        }
        val q = query.trimEntry().lowercaseEntry()
        // Base results before the author filter, so author chips can
        // aggregate counts over everything the query matched.
        // v1.5.0 search matching lives in the data layer:
        // name/author/package/category/intro hits, pinyin
        // initials and full pinyin for latin queries
        // (tx -> TuxunOpen, llq -> 浏览器), multi-word AND,
        // and fuzzy typo tolerance as the weakest hit.
        // v2.1.0: filtering/sorting is remembered on its inputs;
        // unrelated recompositions (download ticks in result
        // cards) must not re-run the whole search pipeline, and
        // the two CatalogSearchFilters are built once, not per app.
        // Slim (v6.29.0): this used to score every app
        // once in a matches() filter and again inside
        // search() for ordering. Category first, then one
        // scoring pass; same results, same order.
        val results = rememberEntry(
            state.apps, query, categoryFilter,
        ) {
            // Perf (v10.17.0): file-local cache;
            // leaving the search tab and returning
            // re-scored the whole catalog for the
            // same query. The category slice is the
            // central cache now, not a fresh scan
            // per keystroke. Same results, order.
            searchResultsCached(
                state, query, categoryFilter
            )
        }
        // Slim (v5.3.0): results default to the first 30 with
        // an expand toggle; any query/filter/sort change makes
        // a new results list and resets to collapsed.
        // State restore (v7.9.0): expanded results
        // survive returning to the tab for the same
        // query+category; a new query still resets.
        // search-sort (v10.269.0): user-picked result
        // order; 0 = relevance (original order,
        // untouched), 1 = stars, 2 = newest,
        // 3 = name. Same results, same count.
        var sortMode by rememberSaveableZeroIntState()
        var sortMenuOpen by rememberFalseStateEntry()
        val sortedResults = rememberEntry(results, sortMode) {
            when (sortMode) {
                1 -> {
                    val out = arrayListEntry<CatalogApp>(
                        results.sizeEntry()
                    )
                    out.addAllEntry(results)
                    out.sortByDescendingEntry {
                        it.stars ?: -1L
                    }
                    out
                }
                2 -> {
                    val out = arrayListEntry<CatalogApp>(
                        results.sizeEntry()
                    )
                    out.addAllEntry(results)
                    out.sortByDescendingEntry {
                        it.publishedAt ?: ""
                    }
                    out
                }
                3 -> {
                    val out = arrayListEntry<CatalogApp>(
                        results.sizeEntry()
                    )
                    out.addAllEntry(results)
                    out.sortByEntry {
                        it.name.lowercaseEntry()
                    }
                    out
                }
                // list-sort-smallest
                // (v10.519.0): known sizes
                // smallest first; no size
                // recorded (external /
                // unrecorded) sorts last,
                // never as fake zero.
                4 -> {
                    val out = arrayListEntry<CatalogApp>(
                        results.sizeEntry()
                    )
                    out.addAllEntry(results)
                    out.sortByEntry {
                        appSizeSortKey(it.apkSize)
                    }
                    out
                }
                else -> results
            }
        }
        var showAllResults by rememberSaveableFalseStateEntry(query, categoryFilter, sortMode)
        // search-download-page-missing (v10.307.0)
        var confirmDownloadPage by rememberFalseStateEntry()
        // Perf (v6.37.0): take(30) copied on every
        // recomposition; cache it on its inputs.
        val shownResults = rememberEntry(sortedResults, showAllResults) {
            if (showAllResults) {
                sortedResults
            } else {
                // Perf (v10.33.0): re-entry cache
                // keyed by the results identity;
                // same first 30, same order.
                shownResultsCached(sortedResults) ?: runEntry {
                // Perf (v6.63.0): take copied; cap-stop.
                val out = arrayListEntry<CatalogApp>(30)
                for (app in sortedResults) {
                    if (out.sizeEntry() >= 30) break
                    out.addEntry(app)
                }
                shownResultsStore(sortedResults, out)
                out
                }
            }
        }
        // search-download-page-missing (v10.307.0):
        // the same missing test as favorites bulk
        // download (in-store, not installed), plus
        // not already downloading/queued/verifying/
        // ready, over the shown page only.
        val pageMissing = rememberEntry(
            shownResults, state.installedTick,
            state.downloads,
        ) {
            val out = arrayListEntry<CatalogApp>(
                shownResults.sizeEntry()
            )
            for (app in shownResults) {
                val dl = state.downloads[app.id]
                if (!app.isExternal &&
                    state.installedEntry(app) == null &&
                    (dl == null ||
                        dl == SharedDownloadIdle ||
                        dl is DownloadState.Failed)
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
        val pageMissingBytes = rememberEntry(pageMissing) {
            var total = 0L
            for (app in pageMissing) {
                total += app.apkSize
            }
            total
        }
        // "Did you mean" for typo'd queries with no/weak hits.
        val suggestions = rememberEntry(results, query, state.apps) {
            if (results.isEmptyEntry() && query.isNotBlankEntry()) {
                // Perf (v10.17.0): same re-entry
                // cache as the results; the edit-
                // distance sweep over the whole
                // catalog ran again on return.
                searchSuggestionsCached(state.apps, query)
            } else {
                emptyListEntry()
            }
        }
        // search-result-split (v10.417.0):
        // one pass over the whole results
        // list (not just the shown page):
        // installed / missing in-store /
        // missing external, mutually
        // exclusive, summing to the found
        // count above the list.
        val searchSplitCounts = rememberEntry(
            results, state.installedTick,
        ) {
            var installedCount = 0
            var inStoreMissing = 0
            var externalMissing = 0
            for (app in results) {
                if (state.installedEntry(app) != null) {
                    installedCount++
                } else if (app.isExternal) {
                    externalMissing++
                } else {
                    inStoreMissing++
                }
            }
            listOfEntry(
                installedCount, inStoreMissing,
                externalMissing,
            )
        }
        val searchSplitText =
            if (!query.isNotBlankEntry() &&
                categoryFilter == null
            ) {
                ""
            } else {
                searchResultSplitText(
                    searchSplitCounts[0],
                    searchSplitCounts[1],
                    searchSplitCounts[2],
                )
            }
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                AppTextEntry(
                    "找到 ${results.sizeEntry()} 个" +
                        (categoryFilter?.letEntry { "（分类：$it）" } ?: ""),
                    style = appLabelLargeStyleEntry(),
                    color = appOnSurfaceVariantColorEntry(),
                    modifier = SharedPaddingH16V2
                )
            }
            AppBoxEntry(modifier = SharedPaddingH16V2) {
                TextButton(
                    onClick = { sortMenuOpen = true },
                    shapes = appButtonShapesEntry(),
                    contentPadding = SharedButtonContentPadding,
                    colors = appTextButtonColorsEntry(),
                ) {
                    AppPlainTextEntry(
                        "排序：" + when (sortMode) {
                            1 -> "星标最高"
                            2 -> "最近更新"
                            3 -> "名称"
                            4 -> "包最小"
                            else -> "相关程度"
                        }
                    )
                }
                DropdownMenu(
                    expanded = sortMenuOpen,
                    onDismissRequest = { sortMenuOpen = false },
                ) {
                    DropdownMenuItem(
                        text = { AppPlainTextEntry("相关程度") },
                        leadingIcon = if (sortMode == 0) {
                            {
                                AppIconEntry(
                                    IconCheckCircle,
                                    modifier = SharedSize16
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            sortMode = 0
                            sortMenuOpen = false
                            hapticsTickEntry()
                        },
                    )
                    DropdownMenuItem(
                        text = { AppPlainTextEntry("星标最高") },
                        leadingIcon = if (sortMode == 1) {
                            {
                                AppIconEntry(
                                    IconCheckCircle,
                                    modifier = SharedSize16
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            sortMode = 1
                            sortMenuOpen = false
                            hapticsTickEntry()
                        },
                    )
                    DropdownMenuItem(
                        text = { AppPlainTextEntry("最近更新") },
                        leadingIcon = if (sortMode == 2) {
                            {
                                AppIconEntry(
                                    IconCheckCircle,
                                    modifier = SharedSize16
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            sortMode = 2
                            sortMenuOpen = false
                            hapticsTickEntry()
                        },
                    )
                    DropdownMenuItem(
                        text = { AppPlainTextEntry("名称") },
                        leadingIcon = if (sortMode == 3) {
                            {
                                AppIconEntry(
                                    IconCheckCircle,
                                    modifier = SharedSize16
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            sortMode = 3
                            sortMenuOpen = false
                            hapticsTickEntry()
                        },
                    )
                    DropdownMenuItem(
                        text = { AppPlainTextEntry("包最小") },
                        leadingIcon = if (sortMode == 4) {
                            {
                                AppIconEntry(
                                    IconCheckCircle,
                                    modifier = SharedSize16
                                )
                            }
                        } else {
                            null
                        },
                        onClick = {
                            sortMode = 4
                            sortMenuOpen = false
                            hapticsTickEntry()
                        },
                    )
                }
            }
        }
        // search-result-split (v10.417.0)
        if (searchSplitText.isNotEmptyEntry()) {
            AppBodyTextEntry(
                searchSplitText,
                color = appOnSurfaceVariantColorEntry(),
                modifier = SharedPaddingH16V2
            )
        }
        if (suggestions.isNotEmptyEntry()) {
            AppFlowRowFillH16V4Spaced8 {
                AppTitleSemiBoldTextEntry(
                    "你是不是想搜"
                )
                for (suggestion in suggestions) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = {
                            query = suggestion.name
                            hapticsTickEntry()
                        },
                        label = { AppPlainTextEntry(suggestion.name) }, border = appFilterChipBorderEntry(true, false)
                    )
                }
            }
        }
        // search-download-page-missing (v10.307.0)
        if (confirmDownloadPage) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmDownloadPage = false
                },
                title = {
                    AppPlainTextEntry("下载这一页没装的？")
                },
                text = {
                    AppPlainTextEntry(
                        "下载 " + pageMissing.sizeEntry() +
                            " 个，总大小约 " +
                            formatSizeEntry(pageMissingBytes) +
                            "。已装的、外链的和正在下的" +
                            "不动；展开全部后再点会包含" +
                            "更多。下载走和逐个下载同一" +
                            "条路，离线模式或流量计划" +
                            "拦下的会在下载队列里写明" +
                            "原因。"
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val targets = pageMissing
                            for (app in targets) {
                                state.downloadEntry(app)
                            }
                            savedFeedback =
                                "已排队下载 " +
                                    targets.sizeEntry() +
                                    " 个，去「我的 → " +
                                    "下载队列」看进度。"
                            confirmDownloadPage = false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            "下载 " +
                                pageMissing.sizeEntry() +
                                " 个"
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmDownloadPage = false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        // search-pull-refresh (v10.265.0):
        // pull down on the search results to
        // refresh the catalog, same action
        // as the home pull-to-refresh.
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = {
                state.refreshEntry()
                hapticsTickEntry()
            },
            modifier = SharedFillMaxSize,
        ) {
        AnimatedContentEntry(
            targetState = results.isEmptyEntry(),
            label = "search-results",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            // No-result rescue (v2.4.0): never a dead end — clear
            // filters in one tap, hot words, and the most-starred
            // apps to keep browsing. Whole column scrolls.
            AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbarEntry()
                    .thenEntry(SharedPaddingH16V12)) {
                EmptyStateEntry(
                    icon = IconSearchOff,
                    title = "没找到「$query」",
                    subtitle = if (anyFilter) {
                        "现在选着分类，符合的没有了。点下面" +
                            "「清除分类看全部」，或者换个关键词。"
                    } else {
                        "换个关键词试试，拼音首字母和打错" +
                            "一两个字也能找。也可以先逛逛下面这些。"
                    },
                    actionLabel = if (anyFilter) {
                        "清除分类看全部"
                    } else {
                        null
                    },
                    onAction = if (anyFilter) {
                        {
                            categoryFilter = null
                            hapticsTickEntry()
                        }
                    } else {
                        null
                    }
                )
                AppTitleBoldTextEntry(
                    "热门搜索"
                )
                AppFlowRowSpaced8 {
                    for (kw in HOT_KEYWORDS) {
                        AppFilterChipEntry(
                            selected = false,
                            onClick = {
                                query = kw
                                hapticsTickEntry()
                            },
                            label = { AppPlainTextEntry(kw) }, border = appFilterChipBorderEntry(true, false)
                        )
                    }
                }
                AppTitleBoldTextEntry(
                    "大家都在用"
                )
                // Perf (v10.12.0): central top-five
                // cache; the search page rescanned the
                // whole catalog on every entry. Same
                // five, same order.
                val popular = state.popularAppsEntry()
                for (app in popular) {
                    AppRowEntry(
                        app = app,
                        favorite = app.id in state.favorites,
                        compareSelected = app.id in state.compareIds,
                        onToggleCompare = { state.toggleCompareEntry(app) },
                        onToggleFavorite = { state.toggleFavoriteEntry(app) },
                        installed = state.installedEntry(app),
                        download = state.downloads[app.id]
                            ?: SharedDownloadIdle,
                        onClick = { onApp(app) },
                        onDownload = { state.downloadEntry(app) },
                        onInstall = { state.installEntry(app) },
                        onOpen = { state.openEntry(app) },
                        onCancel = { state.cancelDownloadEntry(app) }
                    )
                }
                SpacerH24Entry()
            }
        } else {
            AppPageList(state = searchListState) {
                if (conditionMeaningful &&
                    pageMissing.isNotEmptyEntry()
                ) {
                    itemEntry(key = "search-download-page-missing", contentType = "search-download-page-missing") {
                        AppButtonEntry(
                            onClick = {
                                confirmDownloadPage = true
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                "下载这一页没装的（" +
                                    pageMissing.sizeEntry() +
                                    "）"
                            )
                        }
                    }
                }
                if (results.sizeEntry() > 30) {
                    itemEntry(key = "search-expand-top", contentType = "search-expand-top") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllResults = !showAllResults
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllResults) {
                                    "收起，只看前三十个"
                                } else {
                                    "展开全部 " +
                                        results.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
                itemsEntry(shownResults, key = { it.listKey }, contentType = { "app" }) { app ->
                    AppRowEntry(
                        modifier = sharedAnimateItem(),
                        // search-highlight
                        // (v10.548.0): matched
                        // words light up in the
                        // name and intro.
                        highlightQuery = query,
                        app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                        installed = state.installedEntry(app),
                        download = state.downloads[app.id] ?: SharedDownloadIdle,
                        onClick = {
                            // record-history
                            // (v10.467.0): paused
                            // recording leaves
                            // the search word
                            // out of history.
                            if (state.recordHistory) {
                                history =
                                    com.tuxunopen.android.data
                                        .SearchHistoryStore
                                        .add(context, query)
                            }
                            onApp(app)
                        },
                        onDownload = { state.downloadEntry(app) },
                        onInstall = { state.installEntry(app) },
                        onOpen = { state.openEntry(app) },
                        onCancel = { state.cancelDownloadEntry(app) }
                    )
                }
                if (results.sizeEntry() > 30) {
                    itemEntry(key = "search-expand", contentType = "search-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllResults = !showAllResults
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllResults) {
                                    "收起，只看前三十个"
                                } else {
                                    "展开全部 " +
                                        results.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
            }
        }
        }
        }
    }
}

/**
 * Aggregate progress for a batch update: how many are downloading /
 * queued / verifying / ready, bytes done of total, combined speed
 * and a plain-words ETA. Hidden when nothing is in flight.
 */
@Composable
private fun BatchProgressCard(state: StoreState) {
    // Slim (v6.4.0): this card recomposes on every progress
    // tick and used to run toList/mapNotNull/filter, two
    // counts and three sumOf passes. One pass now
    // accumulates everything.
    // Perf (v9.5.0): queued sizes used to come from
    // a remembered id->size table built for all
    // 2919 apps on entering the updates page,
    // even with nothing downloading. Only the
    // queued few are summed now, and only when
    // something is actually queued; first app
    // wins and a missing id counts 0, exactly
    // like the old table. Cached on the queued
    // list, so progress ticks do not rescan.
    val downloading =
        arrayListEntry<Pair<String, DownloadState.Downloading>>(
            state.downloads.sizeEntry()
        )
    val queuedIds = arrayListEntry<String>(state.downloads.sizeEntry())
    var verifying = 0
    var ready = 0
    var doneBytes = 0L
    var downloadingTotalBytes = 0L
    var speed = 0L
    for ((id, download) in state.downloads) {
        when (download) {
            is DownloadState.Downloading -> {
                downloading.addEntry(id to download)
                doneBytes += download.doneBytes
                downloadingTotalBytes += maxEntry(
                    download.totalBytes, download.doneBytes
                )
                speed += download.bytesPerSecond
            }
            DownloadState.Queued -> queuedIds.addEntry(id)
            DownloadState.Verifying -> verifying++
            is DownloadState.ReadyToInstall -> ready++
            else -> Unit
        }
    }
    val queuedBytes = rememberEntry(state.apps, queuedIds) {
        if (queuedIds.isEmptyEntry()) {
            0L
        } else {
            // Perf (v10.14.0): central id index
            // instead of scanning the catalog for
            // the queued few; catalog ids are
            // deduped at parse and a missing id
            // still counts 0. Same total.
            val byId = state.appsByIdEntry()
            val seen = hashSetEntry<String>(queuedIds.sizeEntry() * 2)
            var total = 0L
            for (id in queuedIds) {
                if (!seen.addEntry(id)) continue
                val app = byId[id] ?: continue
                total += app.apkSize
            }
            total
        }
    }
    val active = downloading.sizeEntry() + queuedIds.sizeEntry() + verifying
    if (active == 0 && ready == 0) return
    val totalBytes = downloadingTotalBytes + queuedBytes
    val fraction = if (totalBytes > 0) {
        (doneBytes.toFloatEntry() / totalBytes).coerceInEntry(0f, 1f)
    } else {
        0f
    }
    val etaText = when {
        state.pausedAll && active > 0 ->
            "已全部暂停，进度都保留着，点继续接着下"
        active == 0 -> "都下完了，点「待安装」逐个装"
        speed <= 0L -> "正在连接，速度出来后会显示还要多久"
        else -> {
            val remainSec = (totalBytes - doneBytes)
                .coerceAtLeastEntry(0L) / speed
            when {
                remainSec < 60 -> "不到 1 分钟下完"
                remainSec < 3600 -> "大约还要 ${remainSec / 60} 分钟"
                else -> "大约还要 ${remainSec / 3600} 小时 " +
                    "${(remainSec % 3600) / 60} 分钟"
            }
        }
    }
    val retryNote = downloading.firstNotNullOfOrNull {
        it.secondEntry().note ?: if (it.secondEntry().attempt > 1) {
            "有下载在重试（第 ${it.secondEntry().attempt} 次）…"
        } else {
            null
        }
    }
    AppCardEntry(
        modifier = SharedFillMaxWidthPaddingH16V6,
        shape = appExtraLargeShapeEntry(),
        containerColor = appPrimaryContainerColorEntry(),
    ) {
        AppColumnPadding18 {
            // Modern (v7.1.0): pause/cancel used to sit
            // beside the title column and squeeze it on
            // narrow screens; they now wrap in a FlowRow
            // under the texts. Same actions and words.
            AppHeadlineBoldTextEntry(
                text = when {
                    active > 0 ->
                        "正在批量更新：下载中 ${downloading.sizeEntry()} 个" +
                            if (queuedIds.isNotEmptyEntry()) {
                                "，排队 ${queuedIds.sizeEntry()} 个"
                            } else {
                                ""
                            } +
                            if (verifying > 0) {
                                "，校验中 $verifying 个"
                            } else {
                                ""
                            } +
                            if (ready > 0) {
                                "，已下好 $ready 个"
                            } else {
                                ""
                            }
                    else -> "已下好 $ready 个，等你安装"
                },
                color = appOnPrimaryContainerColorEntry()
            )
            AppBodyTextEntry(
                text = "已下 ${formatSizeEntry(doneBytes)}" +
                    " / 共 ${formatSizeEntry(totalBytes)}" +
                    if (speed > 0) {
                        " · ${formatSizeEntry(speed)}" + "/s"
                    } else {
                        ""
                    } +
                    " · $etaText",
                color = appOnPrimaryContainerColorEntry()
            )
            if (retryNote != null) {
                AppBodySemiBoldTextEntry(
                    text = retryNote,
                    color = appOnPrimaryContainerColorEntry()
                )
            }
            if (downloading.isNotEmptyEntry() ||
                queuedIds.isNotEmptyEntry() || active > 0
            ) {
                AppFlowRowSpaced8V4(modifier = SharedFillMaxWidth) {
                    if (downloading.isNotEmptyEntry() ||
                        queuedIds.isNotEmptyEntry()
                    ) {
                        TextButton(
                            onClick = {
                                if (state.pausedAll) {
                                    state.resumePausedDownloadsEntry()
                                } else {
                                    state.pauseAllDownloadsEntry()
                                }
                            },
                            shapes = appButtonShapesEntry(),
                            contentPadding = SharedButtonContentPadding,
                            colors = appTextButtonColorsEntry(),
                        ) {
                            AppIconEntry(
                                if (state.pausedAll) {
                                    IconPlayArrow
                                } else {
                                    IconPause
                                },
                                modifier = SharedSize18
                            )
                            AppPlainTextEntry(
                                if (state.pausedAll) {
                                    "继续全部"
                                } else {
                                    "全部暂停"
                                }
                            )
                        }
                    }
                    if (active > 0) {
                        TextButton(
                            onClick = {
                                // Perf (v10.16.0): the
                                // few active ids resolve
                                // through the central id
                                // index instead of a
                                // whole-catalog scan;
                                // sorted by catalog
                                // position so cancels
                                // fire in the same order.
                                val ids = hashSetEntry<String>(downloading.sizeEntry() * 2)
                                for (item in downloading) {
                                    ids.addEntry(item.firstEntry())
                                }
                                ids.addAllEntry(queuedIds)
                                val byId = state.appsByIdEntry()
                                val index = state.appsIndexEntry()
                                val targets =
                                    arrayListEntry<CatalogApp>(ids.sizeEntry())
                                for (id in ids) {
                                    val app = byId[id]
                                    if (app != null) {
                                        targets.addEntry(app)
                                    }
                                }
                                targets.sortWithEntry(
                                    catalogIndexComparator(index)
                                )
                                for (app in targets) {
                                    state.cancelDownloadEntry(app)
                                }
                            },
                            shapes = appButtonShapesEntry(),
                            contentPadding = SharedButtonContentPadding,
                            colors = appTextButtonColorsEntry(),
                        ) { AppPlainTextEntry("全部取消") }
                    }
                }
            }
            SpacerH10Entry()
            AppLinearProgressEntry(
                progress = { fraction },
                modifier = SharedFillMaxWidth.heightEntry(10.dpEntry())
                    .thenEntry(sharedClipModifierEntry(appExtraSmallShapeEntry()))
            )
            AppTextEntry(
                text = "总进度 ${(fraction * 100).toIntEntry()}%",
                style = appLabelMediumStyleEntry(),
                color = appOnPrimaryContainerColorEntry(),
                modifier = SharedPaddingTop6
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UpdatesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onOpenChangelog: () -> Unit = {},
) {
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("更新") },
            actions = {
                AppIconButtonEntry( onClick = {
                    state.refreshInstalledEntry()
                    state.refreshEntry()
                }) {
                    AppDescribedIconEntry(IconRefresh, contentDescription = "重新检测")
                }
            },
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        // Reading installedTick makes this recompose after installs.
        @Suppress("UNUSED_EXPRESSION")
        state.installedTick
        // Perf (v10.14.0): central partition cache;
        // entering the updates tab re-swept
        // installed() over the whole catalog every
        // time. Same four lists, catalog order.
        val updateLists = state.updatesPartitionEntry()
        val installedApps = updateLists[0]
        val updates = updateLists[1]
        val ignored = updateLists[2]
        val upToDate = updateLists[3]
        var onlyUpdatable by rememberSaveableTrueState()
        val updatesListState = rememberSaveableLazyListStateEntry("updates-scroll")
        val updatesTopVisible =
            rememberTopBarVisibleEntry(updatesListState)
        var ignoredExpanded by rememberSaveableFalseStateEntry()
        var upToDateExpanded by rememberSaveableFalseStateEntry()
        // Slim (v5.8.0): the main updatable list itself was
        // shown in full (only the ignored / up-to-date tails
        // were slimmed); default to first 15, reset when the
        // filter or sort changes. Batch update and ignore-all
        // still cover everything.
        var showAllUpdates by rememberSaveableFalseStateEntry()
        var updatesQuery by rememberSaveableEmptyStringStateEntry()
        // updates-ignore-confirm (v10.324.0)
        var confirmIgnoreAllUpdates by
            rememberFalseStateEntry()
        var confirmRestoreIgnored by
            rememberFalseStateEntry()
        // updates-all-confirm (v10.363.0)
        var confirmAllUpdates by
            rememberFalseStateEntry()
        var confirmSmallUpdates by
            rememberFalseStateEntry()
        var updatesQueuedFeedback by
            rememberNullState<String>()
        // updates-pull-refresh (v10.263.0):
        // pull down on the updates list to
        // re-detect installed versions and
        // refresh the catalog, same action
        // as the top-bar refresh button.
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = {
                state.refreshInstalledEntry()
                state.refreshEntry()
                hapticsTickEntry()
            },
            modifier = SharedFillMaxSize,
        ) {
        AppColumnFillMaxSize {
        BatchProgressCard(state)
        // v6.19.0: all update sorts (size/newest/oldest) and
        // eleven filters deleted (user: nobody sorts updates
        // by size); only 可更新/全部 remain, auto-hiding.
        AppExpandVisibilityEntry(updatesTopVisible &&
                installedApps.isNotEmptyEntry()) {
            AppFlowRowFillH16V4Spaced8 {
                AppFilterChipEntry(
                    selected = onlyUpdatable,
                    onClick = {
                        onlyUpdatable = true
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry("只看可更新 ${updates.sizeEntry()}")
                    }, border = appFilterChipBorderEntry(true, onlyUpdatable)
                )
                AppFilterChipEntry(
                    selected = !onlyUpdatable,
                    onClick = {
                        onlyUpdatable = false
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry("全部 ${installedApps.sizeEntry()}")
                    }, border = appFilterChipBorderEntry(true, !onlyUpdatable)
                )
            }
        }
        // updates-search (v10.271.0): one search box filters
        // the updatable / ignored / up-to-date lists by name,
        // author or package; summary and batch actions still
        // cover everything. Empty query keeps list identity.
        fun filterUpdates(list: List<CatalogApp>): List<CatalogApp> {
            val q = updatesQuery.trimEntry()
            if (q.isEmptyEntry()) {
                return list
            }
            val out = arrayListEntry<CatalogApp>(list.sizeEntry())
            for (app in list) {
                if (app.name.containsEntry(q, ignoreCase = true) ||
                    app.author.containsEntry(q, ignoreCase = true) ||
                    app.packageName.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(app)
                }
            }
            return out
        }
        val shownUpdates = rememberEntry(updates, updatesQuery) {
            filterUpdates(updates)
        }
        val ignoredFiltered = rememberEntry(ignored, updatesQuery) {
            filterUpdates(ignored)
        }
        val upToDateFiltered = rememberEntry(upToDate, updatesQuery) {
            filterUpdates(upToDate)
        }
        val updatesFoundCount = shownUpdates.sizeEntry() +
            ignoredFiltered.sizeEntry() +
            if (onlyUpdatable) 0 else upToDateFiltered.sizeEntry()
        // Slim (v5.0.0): the ignored / up-to-date tails below
        // the real updates listed every installed app as a
        // full card; default to ten each with an expand
        // toggle, same pattern as the other slim lists.
        // Perf (v6.63.0): take copied both tails per
        // recomposition; cap-stop collect, same first 10.
        // Perf (v9.5.0): both tails used to recopy
        // their first 10 on every recomposition,
        // download ticks included; cached on their
        // inputs now, same lists and order.
        val shownIgnored = rememberEntry(
            ignoredFiltered, ignoredExpanded,
        ) {
            if (ignoredExpanded) {
                ignoredFiltered
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownIgnoredCached(ignoredFiltered) ?: runEntry {
                val out = arrayListEntry<CatalogApp>(10)
                for (app in ignoredFiltered) {
                    if (out.sizeEntry() >= 10) break
                    out.addEntry(app)
                }
                shownIgnoredStore(ignoredFiltered, out)
                out
                }
            }
        }
        val shownUpToDate = rememberEntry(
            upToDateFiltered, upToDateExpanded,
        ) {
            if (upToDateExpanded) {
                upToDateFiltered
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownUpToDateCached(upToDateFiltered) ?: runEntry {
                val out = arrayListEntry<CatalogApp>(10)
                for (app in upToDateFiltered) {
                    if (out.sizeEntry() >= 10) break
                    out.addEntry(app)
                }
                shownUpToDateStore(upToDateFiltered, out)
                out
                }
            }
        }
        // Slim (v5.8.0): counts cached; download ticks
        // recomposing the page no longer re-filter the list.
        // Slim (v6.10.0): two filters over the updates and a
        // summary sumOf on every recomposition; one partition
        // plus a remembered byte total now, numbers unchanged.
        val (inStoreUpdates, externalUpdates) =
            rememberEntry(updates) {
                // Perf (v10.33.0): re-entry cache
                // keyed by the updates identity.
                updatesPartitionCached(updates) ?: runEntry {
                // Perf (v6.63.0): partition chain -> one
                // direct split pass, same lists/order.
                val inStore = arrayListEntry<CatalogApp>(updates.sizeEntry())
                val external = arrayListEntry<CatalogApp>(updates.sizeEntry())
                for (app in updates) {
                    if (app.isExternal) {
                        external.addEntry(app)
                    } else {
                        inStore.addEntry(app)
                    }
                }
                val built = inStore to external
                updatesPartitionStore(updates, built)
                built
                }
            }
        val inStoreUpdateBytes = rememberEntry(inStoreUpdates) {
            // Perf (v10.33.0): re-entry cache; same total.
            inStoreBytesCached(inStoreUpdates) ?: runEntry {
            // Perf (v6.65.0): sumOf lambda pass; add
            // directly. Same total.
            var total = 0L
            for (app in inStoreUpdates) {
                total += app.apkSize
            }
            inStoreBytesStore(inStoreUpdates, total)
            total
            }
        }
        // Perf (v9.5.0): same caching for the main
        // list head; same first 15, same order.
        val visibleUpdates = rememberEntry(
            shownUpdates, showAllUpdates,
        ) {
            if (showAllUpdates) {
                shownUpdates
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 15, same order.
                visibleUpdatesCached(shownUpdates) ?: runEntry {
                val out = arrayListEntry<CatalogApp>(15)
                for (app in shownUpdates) {
                    if (out.sizeEntry() >= 15) break
                    out.addEntry(app)
                }
                visibleUpdatesStore(shownUpdates, out)
                out
                }
            }
        }
        // updates-all-confirm (v10.363.0):
        // one pass splits in-store updates
        // into target (idle/none/failed,
        // same pending test as 347) and
        // active (queued/downloading/
        // verifying/ready). Button counts,
        // confirm words and the queue loop
        // share the same target set;
        // external and ignored never enter.
        val updatesAllBuckets = rememberEntry(
            inStoreUpdates, state.downloads,
        ) {
            val target =
                arrayListEntry<CatalogApp>(
                    inStoreUpdates.sizeEntry()
                )
            var active = 0
            var bytes = 0L
            for (app in inStoreUpdates) {
                val dl = state.downloads[app.id]
                if (dl == null ||
                    dl == SharedDownloadIdle ||
                    dl is DownloadState.Failed
                ) {
                    target.addEntry(app)
                    bytes += app.apkSize
                } else {
                    active++
                }
            }
            tripleEntry(target, active, bytes)
        }
        val updatesAllTarget =
            updatesAllBuckets.firstEntry()
        val updatesAllActive =
            updatesAllBuckets.secondEntry()
        val updatesSmall = rememberEntry(
            updatesAllTarget,
        ) {
            val out =
                arrayListEntry<CatalogApp>(
                    updatesAllTarget.sizeEntry()
                )
            for (app in updatesAllTarget) {
                // updates-unknown-size
                // (v10.520.0): no recorded
                // size is never a small
                // package; unknown stays
                // for all-update / single.
                if (app.apkSize > 0L &&
                    app.apkSize <=
                    50L * 1024L * 1024L
                ) {
                    out.addEntry(app)
                }
            }
            out
        }
        var updatesSmallBytes = 0L
        for (app in updatesSmall) {
            updatesSmallBytes += app.apkSize
        }
        // updates-unknown-size (v10.520.0):
        // unknown-size counts from the same
        // lists the totals sum: target set
        // for button/confirm, all in-store
        // updates for the summary headline.
        var updatesTargetUnknownSize = 0
        for (app in updatesAllTarget) {
            if (app.apkSize <= 0L) {
                updatesTargetUnknownSize++
            }
        }
        var inStoreUnknownSize = 0
        for (app in inStoreUpdates) {
            if (app.apkSize <= 0L) {
                inStoreUnknownSize++
            }
        }
        if (confirmAllUpdates ||
            confirmSmallUpdates
        ) {
            val smallOnly = confirmSmallUpdates
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmAllUpdates = false
                    confirmSmallUpdates = false
                },
                title = {
                    AppPlainTextEntry(
                        if (smallOnly) {
                            "只更新小包？"
                        } else {
                            "全部更新？"
                        }
                    )
                },
                text = {
                    AppPlainTextEntry(
                        updatesAllConfirmText(
                            smallOnly,
                            if (smallOnly) {
                                updatesSmall
                                    .sizeEntry()
                            } else {
                                updatesAllTarget
                                    .sizeEntry()
                            },
                            formatSizeEntry(
                                if (smallOnly) {
                                    updatesSmallBytes
                                } else {
                                    updatesAllBuckets
                                        .third
                                }
                            ),
                            updatesAllActive,
                            externalUpdates
                                .sizeEntry(),
                            ignored.sizeEntry(),
                            updatesTargetUnknownSize,
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            val targets =
                                if (smallOnly) {
                                    updatesSmall
                                } else {
                                    updatesAllTarget
                                }
                            for (app in targets) {
                                state
                                    .downloadEntry(app)
                            }
                            updatesQueuedFeedback =
                                updatesAllQueuedText(
                                    targets.sizeEntry(),
                                    updatesAllActive,
                                )
                            confirmAllUpdates = false
                            confirmSmallUpdates =
                                false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            updatesAllConfirmButtonText(
                                if (smallOnly) {
                                    updatesSmall
                                        .sizeEntry()
                                } else {
                                    updatesAllTarget
                                        .sizeEntry()
                                }
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmAllUpdates =
                                false
                            confirmSmallUpdates =
                                false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        // updates-ignore-confirm (v10.324.0):
        // both bulk actions confirm the
        // unfiltered total first; search only
        // filters the lists, never the scope.
        if (confirmIgnoreAllUpdates) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmIgnoreAllUpdates = false
                },
                title = {
                    AppPlainTextEntry(
                        "这些都先不更新？"
                    )
                },
                text = {
                    AppPlainTextEntry(
                        ignoreAllUpdatesConfirmText(
                            updates.sizeEntry(),
                            inStoreUpdates.sizeEntry(),
                            externalUpdates.sizeEntry(),
                            shownUpdates.sizeEntry(),
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            state.setIgnoredEntry(
                                state.ignoredUpdates +
                                    runEntry {
                                        val ids =
                                            LinkedHashSet<
                                                String>()
                                        for (app in
                                            updates) {
                                            ids.addEntry(
                                                app.id
                                            )
                                        }
                                        ids
                                    }
                            )
                            confirmIgnoreAllUpdates =
                                false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            ignoreAllUpdatesConfirmButtonText(
                                updates.sizeEntry()
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmIgnoreAllUpdates =
                                false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        if (confirmRestoreIgnored) {
            AppAlertDialogEntry(
                onDismissRequest = {
                    confirmRestoreIgnored = false
                },
                title = {
                    AppPlainTextEntry(
                        "全部恢复提醒？"
                    )
                },
                text = {
                    AppPlainTextEntry(
                        restoreIgnoredConfirmText(
                            ignored.sizeEntry(),
                            ignoredFiltered.sizeEntry(),
                        )
                    )
                },
                confirmButton = {
                    AppButtonEntry(
                        onClick = {
                            state.setIgnoredEntry(
                                emptySetEntry()
                            )
                            confirmRestoreIgnored =
                                false
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            restoreIgnoredConfirmButtonText(
                                ignored.sizeEntry()
                            )
                        )
                    }
                },
                dismissButton = {
                    AppTextButtonEntry(
                        onClick = {
                            confirmRestoreIgnored =
                                false
                        },
                    ) { AppPlainTextEntry("先不") }
                }
            )
        }
        when {
            updates.isEmptyEntry() && onlyUpdatable -> {
                EmptyStateEntry(
                    icon = IconCheckCircle,
                    title = "都已经是最新版",
                    subtitle = if (installedApps.isEmptyEntry()) {
                        "你还没装过目录里的 App，去首页逛逛吧。"
                    } else {
                        "目录里你装了 ${installedApps.sizeEntry()} 个 App，暂时没有新版。" +
                            if (ignored.isNotEmptyEntry()) {
                                "（有 ${ignored.sizeEntry()} 个更新被你忽略了）"
                            } else {
                                ""
                            }
                    },
                    actionLabel = "重新检测",
                    onAction = {
                        state.refreshInstalledEntry()
                        state.refreshEntry()
                    }
                )
            }
            else -> {
                AppPageList(state = updatesListState) {
                    itemEntry(key = "summary", contentType = "summary") {
                        // Modern (v7.1.0): summary was a
                        // plain column; now an extraLarge
                        // surfaceContainer card like the
                        // rest of the redesign, batch
                        // button 52dp tall, secondary
                        // actions wrap in a FlowRow.
                        AppCardEntry(
                            modifier = SharedFillMaxWidth,
                            shape = appExtraLargeShapeEntry(),
                            containerColor = appSurfaceContainerColorEntry(),
                        ) {
                            AppColumnEntry(
                                modifier = Modifier
                                    .thenEntry(SharedPadding18),
                            ) {
                                AppHeadlineBoldTextEntry(
                                    text = if (updates
                                            .isEmptyEntry()
                                    ) {
                                        "没有可更新的，下面是你装的全部 App"
                                    } else {
                                        "${updates.sizeEntry()} 个 App 有新版" +
                                            if (inStoreUpdates
                                                    .isNotEmptyEntry()
                                            ) {
                                                "，店内可直接更新 " +
                                                    inStoreUpdates.sizeEntry() +
                                                    " 个共 " +
                                                    com.tuxunopen
                                                        .android.data
                                                        .formatSize(
                                                            inStoreUpdateBytes
                                                        ) +
                                                    updatesUnknownSizeSuffixText(
                                                        inStoreUnknownSize
                                                    )
                                            } else {
                                                ""
                                            } +
                                            if (externalUpdates
                                                    .isNotEmptyEntry()
                                            ) {
                                                "；官方外链 " +
                                                    externalUpdates
                                                        .sizeEntry() +
                                                    " 个要去官方页下"
                                            } else {
                                                ""
                                            }
                                    }
                                )
                                val batchUpdates =
                                    inStoreUpdates
                                // updates-small-only
                                // (v10.295.0): in-store
                                // updates of 50MB or less,
                                // same list the batch
                                // button uses; external
                                // updates never enter.
                                // updates-all-confirm
                                // (v10.363.0): small
                                // list is the target
                                // set's 50MB subset,
                                // computed above;
                                // active apps are in
                                // neither list.
                                val smallUpdates =
                                    updatesSmall
                                val smallUpdateBytes =
                                    updatesSmallBytes
                                if (batchUpdates
                                        .isNotEmptyEntry()
                                ) {
                                    AppSpacer(
                                        SharedHeight12
                                    )
                                    AppButtonFullEntry(
                                        onClick = {
                                            confirmAllUpdates =
                                                true
                                            hapticsTickEntry()
                                        },
                                        modifier = SharedFillMaxWidthHeightInMin52,
                                        enabled =
                                            updatesAllTarget
                                                .isNotEmptyEntry(),
                                    ) {
                                        AppPlainTextEntry(
                                            updatesAllButtonText(
                                                updatesAllTarget
                                                    .sizeEntry(),
                                                updatesAllActive,
                                            )
                                        )
                                    }
                                }
                                if (smallUpdates
                                        .isNotEmptyEntry() &&
                                    smallUpdates.sizeEntry() <
                                    updatesAllTarget
                                        .sizeEntry()
                                ) {
                                    AppSpacer(
                                        SharedHeight12
                                    )
                                    AppOutlinedButtonFullEntry(
                                        onClick = {
                                            confirmSmallUpdates =
                                                true
                                            hapticsTickEntry()
                                        },
                                        modifier =
                                            SharedFillMaxWidthHeightInMin52,
                                    ) {
                                        AppPlainTextEntry(
                                            "只更新小包（50MB 以内 " +
                                                smallUpdates
                                                    .sizeEntry() +
                                                " 个，共 " +
                                                formatSizeEntry(
                                                    smallUpdateBytes
                                                ) +
                                                "）"
                                        )
                                    }
                                    AppSmallTextEntry(
                                        text = updatesSmallHintText(
                                            updatesTargetUnknownSize
                                        ),
                                        color =
                                            appOnSurfaceVariantColorEntry(),
                                        modifier =
                                            SharedPaddingStart8Top4
                                    )
                                }
                                val queuedFeedback =
                                    updatesQueuedFeedback
                                if (!queuedFeedback
                                        .isNullOrBlankEntry()
                                ) {
                                    AppSpacer(
                                        SharedHeight12
                                    )
                                    AppBodySemiBoldTextEntry(
                                        queuedFeedback,
                                        color =
                                            appPrimaryColorEntry()
                                    )
                                }
                                if (updates
                                        .isNotEmptyEntry()
                                ) {
                                    AppFlowRowSpaced8V4(modifier = SharedFillMaxWidth) {
                                        // updates-ignore-confirm
                                        // (v10.324.0): count
                                        // first, confirm
                                        // before ignoring
                                        // the whole list.
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick = {
                                                confirmIgnoreAllUpdates =
                                                    true
                                                hapticsTickEntry()
                                            },
                                            shapes =
                                                ButtonDefaults
                                                    .shapes(),
                                        ) {
                                            AppPlainTextEntry(
                                                ignoreAllUpdatesButtonText(
                                                    updates
                                                        .sizeEntry()
                                                )
                                            )
                                        }
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick =
                                                onOpenChangelog,
                                            shapes =
                                                ButtonDefaults
                                                    .shapes(),
                                        ) {
                                            AppPlainTextEntry("更新日志聚合")
                                        }
                                        // updates-share-list
                                        // (v10.313.0)
                                        val shareContext =
                                            appContextEntry()
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick = {
                                                // Text built
                                                // in the data
                                                // layer
                                                // (updatesShareText):
                                                // building it
                                                // in this
                                                // lambda was
                                                // outlined by
                                                // R8 into an
                                                // unconditional
                                                // cycle (CI
                                                // guard, three
                                                // 313 rounds).
                                                val installedVersions =
                                                    hashMapEntry<String, String?>(
                                                        updates.sizeEntry()
                                                    )
                                                for (app in updates) {
                                                    installedVersions[app.id] =
                                                        state
                                                            .installedEntry(
                                                                app
                                                            )
                                                            ?.versionName
                                                }
                                                val shareText =
                                                    updatesShareText(
                                                        updates,
                                                        inStoreUpdates
                                                            .sizeEntry(),
                                                        externalUpdates
                                                            .sizeEntry(),
                                                        installedVersions,
                                                    )
                                                try {
                                                    shareContext
                                                        .safeStartActivityEntry(
                                                            createChooserEntry(
                                                                intentEntry(
                                                                    SharedIntentActionSend,
                                                                ).applyEntry {
                                                                    type =
                                                                        "text/plain"
                                                                    putExtra(
                                                                        SharedIntentExtraText,
                                                                        shareText
                                                                    )
                                                                },
                                                                "分享待更新名单",
                                                            )
                                                        )
                                                } catch (_: Exception) {
                                                }
                                                hapticsTickEntry()
                                            },
                                            shapes =
                                                ButtonDefaults
                                                    .shapes(),
                                        ) {
                                            AppPlainTextEntry("分享待更新名单")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (installedApps.isNotEmptyEntry()) {
                        itemEntry(key = "updates-search", contentType = "updates-search") {
                            AppOutlinedTextFieldEntry(
                                value = updatesQuery,
                                onValueChange = {
                                    updatesQuery = it.takeEntry(100)
                                },
                                modifier = SharedFillMaxWidth,
                                placeholder = {
                                    AppPlainTextEntry("在更新里搜名称、作者或包名")
                                },
                                leadingIcon = { AppIconEntry(IconSearch) },
                                trailingIcon = if (updatesQuery.isNotEmptyEntry()) {
                                    {
                                        AppIconButtonEntry(
                                            onClick = { updatesQuery = "" }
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
                    if (updatesQuery.trimEntry().isNotEmptyEntry()) {
                        itemEntry(key = "updates-found", contentType = "updates-found") {
                            AppBodyTextEntry(
                                "找到 " + updatesFoundCount + " 个",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                    if (updatesQuery.trimEntry().isNotEmptyEntry() &&
                        updatesFoundCount == 0
                    ) {
                        itemEntry(key = "updates-search-empty", contentType = "updates-search-empty") {
                            EmptyStateEntry(
                                icon = IconSearchOff,
                                title = "没搜到更新",
                                subtitle = "换个词试试，或者清空搜索看全部更新。",
                                actionLabel = "清空搜索",
                                onAction = { updatesQuery = "" }
                            )
                        }
                    }
                    if (updates.isNotEmptyEntry() &&
                        shownUpdates.isEmptyEntry() &&
                        updatesQuery.trimEntry().isEmptyEntry()
                    ) {
                        itemEntry(key = "updates-filter-empty", contentType = "updates-filter-empty") {
                            AppBodyTextEntry(
                                "这个筛选下没有更新，换上面" +
                                    "的筛选看看。",
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH4V8
                            )
                        }
                    }
                    if (shownUpdates.sizeEntry() > 15) {
                        itemEntry(key = "updates-expand-top", contentType = "updates-expand-top") {
                            AppTextButtonEntry(
                                onClick = {
                                    showAllUpdates = !showAllUpdates
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (showAllUpdates) {
                                        "收起，只看前十五个"
                                    } else {
                                        "展开全部 " +
                                        shownUpdates.sizeEntry() + " 个"
                                    }
                                )
                            }
                        }
                    }
                    itemsEntry(visibleUpdates, key = { it.listKey }, contentType = { "app" }) { app ->
                        val info = state.installedEntry(app)
                        AppColumnEntry(modifier = sharedAnimateItem()) {
                            AppRowEntry(
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                installed = info,
                                download = state.downloads[app.id] ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) }
                            )
                            if (info != null) {
                                AppSmallTextEntry(
                                    text = "已装 ${info.versionName ?: "未知版本"} → 新版 ${app.versionName}",
                                    color = appOnSurfaceVariantColorEntry(),
                                    modifier = SharedPaddingStart8Top4
                                )
                            }
                            TextButton(
                                onClick = { state.toggleIgnoredEntry(app) },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) { AppPlainTextEntry("这个先不更新") }
                        }
                    }
                    if (shownUpdates.sizeEntry() > 15) {
                        itemEntry(key = "updates-expand", contentType = "updates-expand") {
                            TextButton(
                                onClick = {
                                    showAllUpdates = !showAllUpdates
                                    hapticsTickEntry()
                                },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) {
                                AppPlainTextEntry(
                                    if (showAllUpdates) {
                                        "收起，只看前十五个"
                                    } else {
                                        "展开全部 " +
                                            shownUpdates.sizeEntry() + " 个"
                                    }
                                )
                            }
                        }
                    }
                    if (ignoredFiltered.isNotEmptyEntry()) {
                        itemEntry(key = "ignored-title", contentType = "ignored-title") {
                            Column {
                                SectionTitleEntry(
                                    "已忽略的更新 · " +
                                        ignoredFiltered.sizeEntry() +
                                        " 个"
                                )
                                TextButton(
                                    onClick = {
                                        confirmRestoreIgnored =
                                            true
                                        hapticsTickEntry()
                                    },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        restoreIgnoredButtonText(
                                            ignored.sizeEntry()
                                        )
                                    )
                                }
                            }
                        }
                        if (ignoredFiltered.sizeEntry() > 10) {
                            itemEntry(key = "ignored-expand-top", contentType = "ignored-expand-top") {
                                AppTextButtonEntry(
                                    onClick = {
                                        ignoredExpanded =
                                            !ignoredExpanded
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        if (ignoredExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                            ignoredFiltered.sizeEntry() +
                                            " 个已忽略"
                                        }
                                    )
                                }
                            }
                        }
                        itemsEntry(shownIgnored, key = { "ig-${it.listKey}" }, contentType = { "app" }) { app ->
                            AppColumnEntry(modifier = sharedAnimateItem()) {
                                AppRowEntry(
                                    app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) }
                                )
                                TextButton(
                                    onClick = { state.toggleIgnoredEntry(app) },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) { AppPlainTextEntry("恢复提醒") }
                            }
                        }
                        if (ignoredFiltered.sizeEntry() > 10) {
                            itemEntry(key = "ignored-toggle", contentType = "ignored-toggle") {
                                TextButton(
                                    onClick = {
                                        ignoredExpanded =
                                            !ignoredExpanded
                                        hapticsTickEntry()
                                    },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        if (ignoredExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                ignoredFiltered.sizeEntry() +
                                                " 个已忽略"
                                        }
                                    )
                                }
                            }
                        }
                    }
                    if (!onlyUpdatable && upToDateFiltered.isNotEmptyEntry()) {
                        itemEntry(key = "uptodate-title", contentType = "uptodate-title") {
                            SectionTitleEntry(
                                "已是最新版 · " +
                                    upToDateFiltered.sizeEntry() +
                                    " 个"
                            )
                        }
                        if (upToDateFiltered.sizeEntry() > 10) {
                            itemEntry(key = "uptodate-expand-top", contentType = "uptodate-expand-top") {
                                AppTextButtonEntry(
                                    onClick = {
                                        upToDateExpanded =
                                            !upToDateExpanded
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        if (upToDateExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                            upToDateFiltered.sizeEntry() +
                                            " 个已是最新版"
                                        }
                                    )
                                }
                            }
                        }
                        itemsEntry(
                            shownUpToDate,
                            key = { "ok-${it.listKey}" },
                            contentType = { "app" },
                        ) { app ->
                            // Perf (v9.9.0): one installed
                            // lookup shared by the row and
                            // the caption below it.
                            val info = state.installedEntry(app)
                            AppColumnEntry(modifier = sharedAnimateItem()) {
                                AppRowEntry(
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    onToggleFavorite = { state.toggleFavoriteEntry(app) },
                                    installed = info,
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    }
                                )
                                AppSmallTextEntry(
                                    text = "已装 " +
                                        (info?.versionName
                                            ?: "最新版") +
                                        "，暂时没有新版",
                                    color = appOnSurfaceVariantColorEntry(),
                                    modifier = SharedPaddingStart8Top4
                                )
                            }
                        }
                        if (upToDateFiltered.sizeEntry() > 10) {
                            itemEntry(key = "uptodate-toggle", contentType = "uptodate-toggle") {
                                TextButton(
                                    onClick = {
                                        upToDateExpanded =
                                            !upToDateExpanded
                                        hapticsTickEntry()
                                    },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) {
                                    AppPlainTextEntry(
                                        if (upToDateExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                upToDateFiltered.sizeEntry() +
                                                " 个已是最新版"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
        }
    }
}

/**
 * Home skeleton (v1.0.0): shown only while the first catalog load
 * is in flight, so a cold start reads as "loading" instead of an
 * empty store. Pulsing placeholder blocks in the same shapes the
 * real cards use; no fake text, no fake buttons.
 */
@Composable
private fun HomeSkeleton() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = SharedSkeletonPulse,
        label = "skeleton-alpha"
    )
    val block = appSurfaceContainerHighColorEntry()
        .copy(alpha = alpha)
    AppColumnSpaced10Entry(modifier = SharedFillMaxSize
            .verticalScrollWithScrollbarEntry()
            .thenEntry(SharedPaddingH16V12)) {
        AppTitleSemiBoldTextEntry(
            "正在加载目录…",
            color = appOnSurfaceVariantColorEntry()
        )
        AppBoxEntry(
            modifier = SharedFillMaxWidth.heightEntry(72.dpEntry())
                .thenEntry(sharedClipModifierEntry(appLargeShapeEntry())).thenEntry(sharedBackgroundModifierEntry(block))
        )
        AppRowSpaced10 {
            AppBoxEntry(
                modifier = sharedWeightEntry(1f).thenEntry(SharedHeight96)
                    .thenEntry(sharedClipModifierEntry(appExtraLargeShapeEntry()))
                    .thenEntry(sharedBackgroundModifierEntry(block))
            )
            AppBoxEntry(
                modifier = sharedWeightEntry(1f).thenEntry(SharedHeight96)
                    .thenEntry(sharedClipModifierEntry(appExtraLargeShapeEntry()))
                    .thenEntry(sharedBackgroundModifierEntry(block))
            )
        }
        repeatEntry(6) {
            AppCardEntry(
                shape = appLargeShapeEntry(),
                containerColor = appSurfaceContainerLowColorEntry(),
                modifier = SharedFillMaxWidth,
            ) {
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidthPadding14,
                ) {
                    AppBoxEntry(
                        modifier = sharedThenClipEntry(SharedSize52, appLargeShapeEntry())
                            .thenEntry(sharedBackgroundModifierEntry(block))
                    )
                    SpacerW14Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth55Height18, appSmallShapeEntry())
                                .thenEntry(sharedBackgroundModifierEntry(block))
                        )
                        SpacerH8Entry()
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth85Height14, appSmallShapeEntry())
                                .thenEntry(sharedBackgroundModifierEntry(block))
                        )
                        SpacerH8Entry()
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth40Height12, appSmallShapeEntry())
                                .thenEntry(sharedBackgroundModifierEntry(block))
                        )
                    }
                    SpacerW10Entry()
                    AppBoxEntry(
                        modifier = sharedThenClipEntry(SharedWidthIn64To96Height40, appExtraLargeShapeEntry())
                            .thenEntry(sharedBackgroundModifierEntry(block))
                    )
                }
            }
        }
        SpacerH24Entry()
    }
}

/**
 * First-launch onboarding (v1.0.0): four plain-language pages,
 * skip any time, finish on the last page. Shown once; the seen
 * flag lives in UiPrefsStore (existing users who already saw the
 * old welcome card are not shown it again).
 */
// Perf (v10.37.0): the four onboarding pages are
// static; build the table once instead of on
// every recomposition. Same pages, same order.
private val ONBOARDING_PAGES = listOfEntry(
        tripleEntry(
            IconStorefront,
            "欢迎来到 TuxunOpen",
            "这里全是开源 App，精选自 GitHub 和 F-Droid。" +
                "商店不托管安装包，下载直连作者官方渠道。",
        ),
        tripleEntry(
            IconVerifiedUser,
            "装之前先核对",
            "每个 App 都写清许可证和来源，安装前核对包名和校验值。" +
                "许可证不允许店内下载的，会标成「官方外链」，去作者页面获取。",
        ),
        tripleEntry(
            IconFavorite,
            "逛起来很顺手",
            "点卡片看详情，收藏喜欢的，更新页盯着新版，" +
                "下载队列统一管进度。质量分帮你看资料齐不齐。",
        ),
        tripleEntry(
            IconStorefront,
            "有问题找帮助中心",
            "「我的」里有帮助中心和全功能清单：常见问题能搜，" +
                "每个功能在哪、干什么的一页看清，点条目直达。" +
                "目录收了多少、资料齐不齐，看目录覆盖报告。",
        )
)
@Composable
internal fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = ONBOARDING_PAGES
    val pagerState = rememberPagerState(pageCount = { pages.sizeEntry() })
    val scope = appCoroutineScopeEntry()
    val page = pagerState.currentPage
    AppColumnEntry(
        modifier = SharedFillMaxSize
            .statusBarsPadding()
            .navigationBarsPadding()
            .thenEntry(SharedPaddingH24V16),
    ) {
        AppRowEnd(modifier = SharedFillMaxWidth) {
            AppTextButtonEntry( onClick = {
                hapticsTickEntry()
                onFinish()
            }) { AppPlainTextEntry("跳过") }
        }
        HorizontalPager(
            state = pagerState,
            modifier = sharedWeightEntry(1f).thenEntry(SharedFillMaxWidth),
        ) { index ->
            val (icon, title, body) = pages[index]
            AppColumnCenterBoth(modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbarEntry()
                    .thenEntry(SharedPaddingH8V12)) {
                AppCenterBoxEntry(
                    modifier = sharedThenClipEntry(SharedSize120, appExtraLargeShapeEntry())
                        .thenEntry(sharedBackgroundModifierEntry(
                            appPrimaryContainerColorEntry())),
                ) {
                    AppIconEntry(
                        icon,
                        tint = appOnPrimaryContainerColorEntry(),
                        modifier = SharedSize60
                    )
                }
                SpacerH28Entry()
                AppHeadlineMediumBoldTextEntry(title)
                SpacerH12Entry()
                AppLargeTextEntry(
                    body,
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        AppRowEntry(
            modifier = SharedFillMaxWidthPaddingV16,
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indicesEntry()) {
                AppBoxEntry(
                    modifier = Modifier
                        .thenEntry(SharedPaddingHorizontal4)
                        .thenEntry(if (i == page) SharedSize10 else SharedSize8)
                        .thenEntry(sharedClipModifierEntry(CircleShape))
                        .thenEntry(sharedBackgroundModifierEntry(
                            if (i == page) {
                                appPrimaryColorEntry()
                            } else {
                                appSurfaceContainerHighColorEntry()
                            }))
                )
            }
        }
        AppButtonEntry(
            onClick = {
                hapticsTickEntry()
                if (page >= pages.lastIndexEntry()) {
                    onFinish()
                } else {
                    scope.launchEntry {
                        pagerState.animateScrollToPage(page + 1)
                    }
                }
            },
            modifier = SharedFillMaxWidthHeightInMin56,
        ) {
            AppTitleTextEntry(
                if (page >= pages.lastIndexEntry()) "开始逛商店" else "下一页"
            )
        }
    }
}

// Perf (v10.28.0): re-entry caches for the home
// recent/newly shelves, category chip order and
// category header counts, keyed by source
// identities (a catalog refresh, a new view, an
// install or an ignore change swaps them). Same
// lists, order and numbers. UI-thread only.
private var homeRecentLists: HomeLists? = null
private var homeRecentSource: List<String>? = null
private var homeRecentCache: List<CatalogApp>? = null
private var homeNewlyLists: HomeLists? = null
private var homeNewlySource:
    List<NewlyAddedEntry>? = null
private var homeNewlyCache: List<Pair<
    NewlyAddedEntry,
    CatalogApp,
    >>? = null
private var orderedCatsSource: Map<String, Int>? = null
private var orderedCatsCache: List<String>? = null
private var headerGroupSource: List<CatalogApp>? = null
private var headerTick = -1
private var headerIgnoredSource: Set<String>? = null
private var headerCountsCache: List<Int>? = null

private inline fun homeRecentCached(
    lists: HomeLists,
    viewed: List<String>,
): List<CatalogApp>? {
    val cached = homeRecentCache
    return if (cached != null &&
        homeRecentLists === lists &&
        homeRecentSource === viewed
    ) {
        cached
    } else {
        null
    }
}

private inline fun homeRecentStore(
    lists: HomeLists,
    viewed: List<String>,
    built: List<CatalogApp>,
) {
    homeRecentLists = lists
    homeRecentSource = viewed
    homeRecentCache = built
}

private inline fun homeNewlyCached(
    lists: HomeLists,
    log: List<NewlyAddedEntry>,
): List<Pair<
    NewlyAddedEntry,
    CatalogApp,
    >>? {
    val cached = homeNewlyCache
    return if (cached != null &&
        homeNewlyLists === lists &&
        homeNewlySource === log
    ) {
        cached
    } else {
        null
    }
}

private inline fun homeNewlyStore(
    lists: HomeLists,
    log: List<NewlyAddedEntry>,
    built: List<Pair<
        NewlyAddedEntry,
        CatalogApp,
        >>,
) {
    homeNewlyLists = lists
    homeNewlySource = log
    homeNewlyCache = built
}

private fun orderedCatsCached(
    counts: Map<String, Int>,
): List<String>? {
    val cached = orderedCatsCache
    return if (cached != null &&
        orderedCatsSource === counts
    ) {
        cached
    } else {
        null
    }
}

private fun orderedCatsStore(
    counts: Map<String, Int>,
    built: List<String>,
) {
    orderedCatsSource = counts
    orderedCatsCache = built
}

private inline fun headerCountsCached(
    state: StoreState,
    group: List<CatalogApp>,
): List<Int>? {
    val cached = headerCountsCache
    return if (cached != null &&
        headerGroupSource === group &&
        headerTick == state.installedTick &&
        headerIgnoredSource === state.ignoredUpdates
    ) {
        cached
    } else {
        null
    }
}

private inline fun headerCountsStore(
    state: StoreState,
    group: List<CatalogApp>,
    built: List<Int>,
) {
    headerGroupSource = group
    headerTick = state.installedTick
    headerIgnoredSource = state.ignoredUpdates
    headerCountsCache = built
}

// Perf (v10.33.0): re-entry identity caches for the
// home queue count, search first-30 and the updates
// partition/bytes/head lists. Sources are replaced
// wholesale on every change, so an identity hit
// always means the same inputs; lists, order and
// numbers are identical. UI thread only.
private var queueActiveSource: Any? = null
private var queueActiveCache: Int? = null
private var shownResultsSource: List<CatalogApp>? = null
private var shownResultsCache: List<CatalogApp>? = null
private var shownIgnoredSource: List<CatalogApp>? = null
private var shownIgnoredCache: List<CatalogApp>? = null
private var shownUpToDateSource: List<CatalogApp>? = null
private var shownUpToDateCache: List<CatalogApp>? = null
private var updatesPartitionSource: List<CatalogApp>? = null
private var updatesPartitionCache:
    Pair<List<CatalogApp>, List<CatalogApp>>? = null
private var inStoreBytesSource: List<CatalogApp>? = null
private var inStoreBytesCache: Long? = null
private var visibleUpdatesSource: List<CatalogApp>? = null
private var visibleUpdatesCache: List<CatalogApp>? = null

private inline fun queueActiveCached(downloads: Any): Int? {
    val cached = queueActiveCache
    return if (cached != null &&
        queueActiveSource === downloads
    ) {
        cached
    } else {
        null
    }
}

private inline fun queueActiveStore(downloads: Any, built: Int) {
    queueActiveSource = downloads
    queueActiveCache = built
}

private inline fun shownResultsCached(
    results: List<CatalogApp>,
): List<CatalogApp>? {
    val cached = shownResultsCache
    return if (cached != null &&
        shownResultsSource === results
    ) {
        cached
    } else {
        null
    }
}

private inline fun shownResultsStore(
    results: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownResultsSource = results
    shownResultsCache = built
}

private inline fun shownIgnoredCached(
    ignored: List<CatalogApp>,
): List<CatalogApp>? {
    val cached = shownIgnoredCache
    return if (cached != null &&
        shownIgnoredSource === ignored
    ) {
        cached
    } else {
        null
    }
}

private inline fun shownIgnoredStore(
    ignored: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownIgnoredSource = ignored
    shownIgnoredCache = built
}

private inline fun shownUpToDateCached(
    upToDate: List<CatalogApp>,
): List<CatalogApp>? {
    val cached = shownUpToDateCache
    return if (cached != null &&
        shownUpToDateSource === upToDate
    ) {
        cached
    } else {
        null
    }
}

private inline fun shownUpToDateStore(
    upToDate: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownUpToDateSource = upToDate
    shownUpToDateCache = built
}

private inline fun updatesPartitionCached(
    updates: List<CatalogApp>,
): Pair<List<CatalogApp>, List<CatalogApp>>? {
    val cached = updatesPartitionCache
    return if (cached != null &&
        updatesPartitionSource === updates
    ) {
        cached
    } else {
        null
    }
}

private inline fun updatesPartitionStore(
    updates: List<CatalogApp>,
    built: Pair<List<CatalogApp>, List<CatalogApp>>,
) {
    updatesPartitionSource = updates
    updatesPartitionCache = built
}

private inline fun inStoreBytesCached(
    inStore: List<CatalogApp>,
): Long? {
    val cached = inStoreBytesCache
    return if (cached != null &&
        inStoreBytesSource === inStore
    ) {
        cached
    } else {
        null
    }
}

private inline fun inStoreBytesStore(
    inStore: List<CatalogApp>,
    built: Long,
) {
    inStoreBytesSource = inStore
    inStoreBytesCache = built
}

private inline fun visibleUpdatesCached(
    shown: List<CatalogApp>,
): List<CatalogApp>? {
    val cached = visibleUpdatesCache
    return if (cached != null &&
        visibleUpdatesSource === shown
    ) {
        cached
    } else {
        null
    }
}

private inline fun visibleUpdatesStore(
    shown: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    visibleUpdatesSource = shown
    visibleUpdatesCache = built
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val countPairComparator =
    compareByDescending<Pair<String, Int>> { it.secondEntry() }
        .thenBy { it.firstEntry() }

private val categoryFeaturedComparator =
    compareByDescending<CatalogApp> { it.featured }
        .thenByDescending { it.origin == "curated" }
        .thenByDescending { it.stars ?: -1L }
        .thenByDescending { it.publishedAt ?: "" }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun HomeStatDirect(value: String, label: String) {
    HomeStat(value, label)
}

@Composable
private fun CategoryStatDirect(value: String, label: String) {
    CategoryStat(value, label)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun rememberTopBarVisibleEntry(listState: LazyListState): Boolean =
    rememberTopBarVisible(listState)

internal inline fun categoryIconEntry(category: String) =
    categoryIcon(category)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun CategoryStatEntry(value: String, label: String) =
    CategoryStatDirect(value, label)

@Composable
private fun HomeStatEntry(value: String, label: String) =
    HomeStatDirect(value, label)
