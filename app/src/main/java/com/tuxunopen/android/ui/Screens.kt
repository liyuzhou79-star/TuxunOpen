@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import com.tuxunopen.android.data.searchSearchMatchEntry
import com.tuxunopen.android.data.suggestionsSearchMatchEntry

import com.tuxunopen.android.data.catalogSearchFilterDirect
import com.tuxunopen.android.data.hasUpdateDirect
import com.tuxunopen.android.data.catalogActivityScoreDirect

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.messageDirect
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued
import com.tuxunopen.android.data.SharedDownloadVerifying

import com.tuxunopen.android.data.hashMapDirect
import com.tuxunopen.android.data.valuesDirect
import com.tuxunopen.android.data.lastIndexDirect

import com.tuxunopen.android.data.arrayListDirect
import com.tuxunopen.android.data.hashSetDirect
import com.tuxunopen.android.data.tripleDirect

import com.tuxunopen.android.data.dpDirect
import com.tuxunopen.android.data.secondDirect
import com.tuxunopen.android.data.sizeDirect
import com.tuxunopen.android.data.indicesDirect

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
import com.tuxunopen.android.data.addDirect
import com.tuxunopen.android.data.addAllDirect
import com.tuxunopen.android.data.toIntDirect
import com.tuxunopen.android.data.toLongDirect
import com.tuxunopen.android.data.toFloatDirect

import com.tuxunopen.android.data.mutableStateDirect
import com.tuxunopen.android.data.launchDirect

import com.tuxunopen.android.data.nowMillisDirect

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.InputChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.todayEpochDay
import com.tuxunopen.android.data.toSetDirect
import com.tuxunopen.android.data.HomeSection
import com.tuxunopen.android.data.CatalogSearchFilter
import com.tuxunopen.android.data.SavedSearch
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.catalogQualityComparator
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.SearchMatch
import com.tuxunopen.android.data.catalogActivityScore
import com.tuxunopen.android.data.isFreshThisWeek
import com.tuxunopen.android.data.isPermissionLight
import com.tuxunopen.android.data.isPermissiveLicense
import com.tuxunopen.android.data.isSmallApp
import com.tuxunopen.android.data.isPopularApp
import com.tuxunopen.android.data.isScreenshotRich
import com.tuxunopen.android.data.isProfileComplete
import com.tuxunopen.android.data.isDescriptionRich
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.sortByDescendingDirect
import com.tuxunopen.android.data.sortByIntDescendingDirect
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.lowercaseDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isNullOrBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.maxDirect
import com.tuxunopen.android.data.takeIfDirect
import com.tuxunopen.android.data.forEachDirect
import com.tuxunopen.android.data.getOrNullDirect
import com.tuxunopen.android.data.getOrPutDirect
import com.tuxunopen.android.data.randomAvoidingDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.sortWithDirect
import com.tuxunopen.android.data.removeAtDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.emptySetDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.mapOfDirect
import com.tuxunopen.android.data.repeatDirect
import com.tuxunopen.android.data.alsoDirect
import com.tuxunopen.android.data.runDirect

/** Curated （精选） apps pinned first; input order kept inside each
 *  group, so the chosen sort mode still applies within both groups. */
fun pinCuratedFirst(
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
        val all = arrayListDirect<CatalogApp>(apps.sizeDirect())
        all.addAllDirect(apps)
        all.sortByDescendingDirect { it.publishedAt ?: "" }
        return all
    }
    // Perf (v7.4.0): curated entries number in
    // the dozens; presize instead of growing.
    val curated = arrayListDirect<CatalogApp>(64)
    val rest = arrayListDirect<CatalogApp>(apps.sizeDirect())
    for (app in apps) {
        if (category != null && category != "全部" &&
            app.category != category
        ) {
            continue
        }
        if (app.origin == "curated") {
            curated.addDirect(app)
        } else {
            rest.addDirect(app)
        }
    }
    curated.addAllDirect(rest)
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
        List<com.tuxunopen.android.data.HomeSection>? =
        null
    private var lists: HomeLists? = null

    fun get(
        apps: List<CatalogApp>,
        visible: List<
            com.tuxunopen.android.data.HomeSection,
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
            com.tuxunopen.android.data.HomeSection,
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
fun rememberTopBarVisible(listState: LazyListState): Boolean {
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
            (listState.firstVisibleItemIndex.toLongDirect()
                shl 32) or
                (listState.firstVisibleItemScrollOffset
                    .toLongDirect() and 0xFFFFFFFFL)
        }.collect { packed ->
            val index = (packed shr 32).toIntDirect()
            val offset = packed.toIntDirect()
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
val CATEGORIES = listOfDirect("工具系统", "浏览器隐私", "影音阅读", "生活安全", "游戏", "全部", "官方外链")

// Perf (v10.2.0): one shared hot-keyword list;
// both search surfaces rebuilt it per recomposition.
private val HOT_KEYWORDS = listOfDirect(
    "浏览器", "播放器", "下载", "密码", "聊天", "文件", "键盘",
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

private fun searchResultsCached(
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
        query.trimDirect().isNotEmptyDirect()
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

private fun searchSuggestionsCached(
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
fun countCategories(
    apps: List<com.tuxunopen.android.data.CatalogApp>,
): Map<String, Int> {
    val counts = hashMapDirect<String, Int>(32)
    for (app in apps) {
        counts[app.category] =
            (counts[app.category] ?: 0) + 1
    }
    counts["全部"] = apps.sizeDirect()
    return counts
}

fun orderedCategories(
    counts: Map<String, Int>,
    includeEmptyKnown: Boolean,
): List<String> {
    val known: List<String> = if (includeEmptyKnown) {
        CATEGORIES
    } else {
        // Perf (v6.62.0): filter copied the known
        // categories; collect directly. Same chips.
        val out = arrayListDirect<String>(CATEGORIES.sizeDirect())
        for (name in CATEGORIES) {
            if ((counts[name] ?: 0) > 0) out.addDirect(name)
        }
        out
    }
    // Perf (v6.49.0): unknown categories were a filter
    // copy plus a comparator doing two map lookups per
    // comparison. Collect (name, count) in one pass
    // and sort in place; same order (count desc, then
    // name), same chips.
    val unknownPairs = arrayListDirect<Pair<String, Int>>(counts.sizeDirect())
    for ((name, count) in counts) {
        if (name !in CATEGORIES && count > 0) {
            unknownPairs.addDirect(name to count)
        }
    }
    unknownPairs.sortWithDirect(
        countPairComparator,
    )
    val out = arrayListDirect<String>(
        known.sizeDirect() + unknownPairs.sizeDirect(),
    )
    out.addAllDirect(known)
    for (pair in unknownPairs) out.addDirect(pair.firstDirect())
    return out
}

val CATEGORY_INTROS = mapOfDirect(
    "工具系统" to "文件、安装、系统增强这类干活用的工具。",
    "浏览器隐私" to "浏览器、密码、网络隐私，守住你的数据。",
    "影音阅读" to "看视频、听音乐、读书看漫画。",
    "生活安全" to "日常用得上的安全与生活小帮手。",
    "游戏" to "开源游戏，免费玩、没内购套路。",
    "全部" to "商店里全部 App，都在这里。",
    "自动发现" to "爬虫按严格门槛自动收录的开源 App，来源和许可证都核对过。",
    "官方外链" to "许可证不允许商店内下载的项目，点开去作者官方页面获取。",
)

/** Icon per home category shortcut; proven icon set only. */
fun categoryIcon(category: String) = when (category) {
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
fun CatalogFreshness(state: StoreState) {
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
                    .thenDirect(sharedBackgroundModifierEntry(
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
                    },
                )
            }
            SpacerW12Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleBoldTextEntry(
                    text = "共 ${cs.catalog.apps.sizeDirect()} 个开源 App",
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
                    color = appOnSurfaceVariantColorEntry(),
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
        AppFadeVisibilityEntry(state.refreshNote != null &&
                cs.refreshError == null) {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidthPaddingStart16End4Bottom8,
            ) {
                AppIconEntry(
                    IconNewReleases,
                    tint = appPrimaryColorEntry(),
                    modifier = SharedSize18,
                )
                SpacerW8Entry()
                AppBodySemiBoldTextEntry(
                    text = state.refreshNote ?: "",
                    color = appPrimaryColorEntry(),
                    modifier = sharedWeightEntry(1f),
                )
                AppIconButtonEntry( onClick = { state.dismissRefreshNoteEntry() }) {
                    AppDescribedIconEntry(
                        IconClose,
                        contentDescription = "关掉目录更新提示",
                        modifier = SharedSize18,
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
            style = appLabelMediumStyleEntry(),
        )
    }
}

enum class QuickEntry {
    UPDATES, FAVORITES, QUEUE, OFFLINE_PACKAGES, COMPARE, SETTINGS,
}

@Composable
fun HomeScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onCategory: (String) -> Unit = {},
    onQuick: (QuickEntry) -> Unit = {},
    onCustomizeHome: () -> Unit = {},
    onOpenRecommend: () -> Unit = {},
    onSearch: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    // Slim (v5.6.0): home category lists expanded every
    // category in full; each now defaults to first 5 like
    // the other home sections, expandable per category.
    var expandedHomeCats by rememberDirect {
        mutableStateDirect<Set<String>>(emptySetDirect())
    }
    // Random no-repeat (v7.3.0): shared by the top
    // shuffle button, the shortcut card and the
    // 随便逛逛 button; saveable across back/tab.
    var lastRandomId by rememberSaveableDirect {
        mutableStateDirect<String?>(null)
    }
    val pickRandomHome: () -> Unit = {
        val picked = state.apps.randomAvoidingDirect(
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
                        contentDescription = "排首页区块",
                    )
                }
                AppIconButtonEntry( onClick = pickRandomHome) {
                    AppDescribedIconEntry(
                        IconShuffle,
                        contentDescription = "随机 App",
                    )
                }
                AppIconButtonEntry( onClick = onSearch) {
                    AppDescribedIconEntry(IconSearch, contentDescription = "搜索")
                }
            },
            scrollBehavior = scrollBehavior,
            windowInsets = appTopAppBarWindowInsetsEntry(),
        )
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { state.refreshEntry() },
            modifier = SharedFillMaxSize,
        ) {
            val apps = state.apps
            if (apps.isEmptyDirect() &&
                (state.refreshing || state.catalogState == null)
            ) {
                HomeSkeleton()
            } else if (apps.isEmptyDirect()) {
                EmptyStateEntry(
                    icon = IconStorefront,
                    title = "目录还没加载出来",
                    subtitle = "联网后点刷新，商店会把最新目录拉下来。",
                    actionLabel = "刷新目录",
                    onAction = { state.refreshEntry() },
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
                    ) ?: runDirect {
                    val visible = visibleSections.toSetDirect()
                    fun shown(
                        section: com.tuxunopen.android.data
                            .HomeSection,
                    ) = section in visible
                    val needById = shown(
                        com.tuxunopen.android.data.HomeSection
                            .RECENTLY_VIEWED,
                    ) || shown(
                        com.tuxunopen.android.data.HomeSection
                            .NEWLY_ADDED,
                    )
                    val needPicks = shown(
                        com.tuxunopen.android.data.HomeSection
                            .FEATURED_CARDS,
                    ) || shown(
                        com.tuxunopen.android.data.HomeSection
                            .TODAY_PICK,
                    ) || shown(
                        com.tuxunopen.android.data.HomeSection
                            .CURATED,
                    )
                    val needCategories = shown(
                        com.tuxunopen.android.data.HomeSection
                            .CATEGORY_GRID,
                    ) || shown(
                        com.tuxunopen.android.data.HomeSection
                            .CATEGORY_LISTS,
                    )
                    // Perf (v6.36.0): section visibility is
                    // fixed for the whole pass; checking the
                    // set 11x per app (220 apps) was waste.
                    // Hoist to booleans, same sections.
                    val showCurated = shown(
                        com.tuxunopen.android.data.HomeSection
                            .CURATED,
                    )
                    val showAutoNew = shown(
                        com.tuxunopen.android.data.HomeSection
                            .AUTO_NEW,
                    )
                    val showPopular = shown(
                        com.tuxunopen.android.data.HomeSection
                            .POPULAR,
                    )
                    val showShotRich = shown(
                        com.tuxunopen.android.data.HomeSection
                            .SCREENSHOT_RICH,
                    )
                    val showDescRich = shown(
                        com.tuxunopen.android.data.HomeSection
                            .DESCRIPTION_RICH,
                    )
                    val showProfileComplete = shown(
                        com.tuxunopen.android.data.HomeSection
                            .PROFILE_COMPLETE,
                    )
                    val showActive = shown(
                        com.tuxunopen.android.data.HomeSection
                            .ACTIVE_PICKS,
                    )
                    val showFresh = shown(
                        com.tuxunopen.android.data.HomeSection
                            .FRESH_WEEK,
                    )
                    val showLight = shown(
                        com.tuxunopen.android.data.HomeSection
                            .PERMISSION_LIGHT,
                    )
                    val showPermissive = shown(
                        com.tuxunopen.android.data.HomeSection
                            .PERMISSIVE_PICKS,
                    )
                    val showSmallApps = shown(
                        com.tuxunopen.android.data.HomeSection
                            .SMALL_APPS,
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
                        val top = arrayListDirect<CatalogApp>(limit)
                        for (app in list) {
                            val stars = app.stars ?: 0L
                            var pos = top.sizeDirect()
                            while (pos > 0 &&
                                (top[pos - 1].stars ?: 0L) < stars
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.addDirect(pos, app)
                                if (top.sizeDirect() > limit) {
                                    top.removeAtDirect(top.lastIndexDirect())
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
                        val top = arrayListDirect<T>(limit)
                        for (item in list) {
                            var pos = top.sizeDirect()
                            while (pos > 0 &&
                                better(item, top[pos - 1])
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.addDirect(pos, item)
                                if (top.sizeDirect() > limit) {
                                    top.removeAtDirect(top.lastIndexDirect())
                                }
                            }
                        }
                        return top
                    }
                    // Perf (v9.2.0): the id index is
                    // only filled when a section needs
                    // it; do not size it for the whole
                    // catalog otherwise. Same lookups.
                    val byId = hashMapDirect<String, CatalogApp>(
                        if (needById) apps.sizeDirect() * 2 else 0,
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
                    val preloadTop = arrayListDirect<CatalogApp>(12)
                    var externalCount = 0
                    // Perf (v9.2.0): hidden sections
                    // never collect, so their buckets
                    // must not presize a 256-slot
                    // backing array each (nine of them
                    // on the default four-section home).
                    // Shown sections keep the presize.
                    val popular = arrayListDirect<CatalogApp>(
                        if (showPopular) 256 else 0,
                    )
                    val shotRich = arrayListDirect<CatalogApp>(
                        if (showShotRich) 256 else 0,
                    )
                    val descRich = arrayListDirect<CatalogApp>(
                        if (showDescRich) 256 else 0,
                    )
                    val profileComplete =
                        arrayListDirect<CatalogApp>(
                            if (showProfileComplete) {
                                256
                            } else {
                                0
                            },
                        )
                    val active =
                        arrayListDirect<Pair<CatalogApp, Int>>(
                            if (showActive) 256 else 0,
                        )
                    val fresh = arrayListDirect<CatalogApp>(
                        if (showFresh) 256 else 0,
                    )
                    val light = arrayListDirect<CatalogApp>(
                        if (showLight) 256 else 0,
                    )
                    val permissive = arrayListDirect<CatalogApp>(
                        if (showPermissive) 256 else 0,
                    )
                    val smallApps = arrayListDirect<CatalogApp>(
                        if (showSmallApps) 256 else 0,
                    )
                    val curated = arrayListDirect<CatalogApp>(
                        if (showCurated) 64 else 0,
                    )
                    val featuredApps = arrayListDirect<CatalogApp>(
                        if (needPicks) 64 else 0,
                    )
                    val external = arrayListDirect<CatalogApp>(8)
                    val newAuto = arrayListDirect<CatalogApp>(
                        if (showAutoNew) 8 else 0,
                    )
                    val byCategory =
                        hashMapDirect<String, ArrayList<CatalogApp>>(
                            if (needCategories) 16 else 0,
                        )
                    // Perf (v10.5.0): activity score
                    // and fresh-this-week each read
                    // the clock per app; one shared
                    // now for the whole pass, same
                    // scores and sections.
                    val homeNow =
                        nowMillisDirect()
                    for (app in apps) {
                        if (needById) byId[app.id] = app
                        if (app.isExternal) {
                            externalCount++
                            if (external.sizeDirect() < 5) external.addDirect(app)
                        } else {
                            val preloadStars = app.stars ?: 0L
                            var preloadPos = preloadTop.sizeDirect()
                            while (preloadPos > 0 &&
                                (preloadTop[preloadPos - 1]
                                    .stars ?: 0L) < preloadStars
                            ) {
                                preloadPos--
                            }
                            if (preloadPos < 12) {
                                preloadTop.addDirect(preloadPos, app)
                                if (preloadTop.sizeDirect() > 12) {
                                    preloadTop.removeAtDirect(
                                        preloadTop.lastIndexDirect(),
                                    )
                                }
                            }
                            if (needPicks && app.featured) {
                                featuredApps.addDirect(app)
                            }
                            if (app.origin == "curated" &&
                                showCurated
                            ) {
                                curated.addDirect(app)
                            }
                            if (app.origin == "auto" &&
                                newAuto.sizeDirect() < 5 &&
                                showAutoNew
                            ) {
                                newAuto.addDirect(app)
                            }
                        }
                        if (showPopular && isPopularApp(app)
                        ) popular.addDirect(app)
                        if (showShotRich && isScreenshotRich(app)
                        ) shotRich.addDirect(app)
                        if (showDescRich && isDescriptionRich(app)
                        ) descRich.addDirect(app)
                        if (showProfileComplete && isProfileComplete(app)
                        ) {
                            profileComplete.addDirect(app)
                        }
                        if (showActive
                        ) {
                            val score =
                                catalogActivityScoreDirect(
                                    app, homeNow,
                                )
                            if (score >= 70) {
                                active.addDirect(app to score)
                            }
                        }
                        if (showFresh && isFreshThisWeek(
                                app.publishedAt, homeNow,
                            )
                        ) {
                            fresh.addDirect(app)
                        }
                        if (showLight && isPermissionLight(app)
                        ) {
                            light.addDirect(app)
                        }
                        if (showPermissive && isPermissiveLicense(app)
                        ) {
                            permissive.addDirect(app)
                        }
                        if (showSmallApps && isSmallApp(app)
                        ) {
                            smallApps.addDirect(app)
                        }
                        if (needCategories) {
                            // Perf (v8.9.0): buckets hold
                            // up to 1344 apps (tools);
                            // presized instead of
                            // doubling-copy growth from
                            // empty on every home pass.
                            byCategory.getOrPutDirect(app.category) {
                                arrayListDirect(256)
                            }.addDirect(app)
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
                        emptyListDirect()
                    }
                    // Perf (v6.36.0): both category sections
                    // hidden -> groups are never rendered.
                    val categoryGroups = if (!needCategories) {
                        emptyListDirect()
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
                                groups.addDirect(category to apps)
                            } else {
                                byCategory[category]?.letDirect {
                                    groups.addDirect(category to it)
                                }
                            }
                        }
                        val unknown = ArrayList<
                            Pair<String, List<CatalogApp>>,
                        >()
                        for ((name, list) in byCategory) {
                            if (name !in CATEGORIES) {
                                unknown.addDirect(name to list)
                            }
                        }
                        unknown.sortByIntDescendingDirect {
                            it.secondDirect().sizeDirect()
                        }
                        groups.addAllDirect(unknown)
                        groups
                    }
                    HomeLists(
                        // Perf (v6.62.0): mapNotNull
                        // copied the preload urls;
                        // collect directly. Same urls.
                        preloadUrls = runDirect {
                            val out = arrayListDirect<String>(
                                preloadTop.sizeDirect(),
                            )
                            for (app in preloadTop) {
                                val url = app.iconUrl
                                if (url != null) out.addDirect(url)
                            }
                            out
                        },
                        featuredPool = if (!needPicks) {
                            emptyListDirect()
                        } else if (picks.isNotEmptyDirect()) {
                            picks
                        } else {
                            // Perf (v6.62.0): filter
                            // copied the fresh pool;
                            // collect directly first.
                            runDirect {
                                // Perf (v9.2.0): same pool
                                // (non-external, not stale,
                                // catalog order), collected
                                // only in this no-picks
                                // branch instead of keeping
                                // the whole table around.
                                val fresh =
                                    arrayListDirect<CatalogApp>(
                                        apps.sizeDirect(),
                                    )
                                for (app in apps) {
                                    if (!app.isExternal &&
                                        !app.stale
                                    ) {
                                        fresh.addDirect(app)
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
                                    .RECENTLY_UPDATED,
                            )
                        ) {
                            topBounded(apps, 5) { a, b ->
                                (a.publishedAt ?: "") >
                                    (b.publishedAt ?: "")
                            }
                        } else {
                            emptyListDirect()
                        },
                        popular = topBounded(popular, 5) { a, b ->
                            (a.stars ?: -1L) > (b.stars ?: -1L)
                        },
                        // Perf (v6.62.0): map copied
                        // the grid categories; collect
                        // directly. Same categories.
                        gridCategories = runDirect {
                            val out = arrayListDirect<String>(
                                categoryGroups.sizeDirect(),
                            )
                            for (group in categoryGroups) {
                                out.addDirect(group.firstDirect())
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
                        active = runDirect {
                            val out = arrayListDirect<CatalogApp>(5)
                            val top = topBounded(
                                active, 5,
                            ) { a, b -> a.secondDirect() > b.secondDirect() }
                            for (pair in top) {
                                out.addDirect(pair.firstDirect())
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
                        curatedTop = if (picks.isNotEmptyDirect()) {
                            // Perf (v6.62.0): take(5)
                            // copied; collect to the cap.
                            val out = arrayListDirect<CatalogApp>(5)
                            for (app in picks) {
                                if (out.sizeDirect() >= 5) break
                                out.addDirect(app)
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
                            mapOfDirect()
                        } else {
                            val counts =
                                hashMapDirect<String, Int>(16)
                            for ((name, list) in byCategory) {
                                counts[name] = list.sizeDirect()
                            }
                            counts
                        },
                    ).alsoDirect { built ->
                        HomeListsCache.put(
                            apps, visibleSections, built,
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
                    // list identity; same five apps.
                    homeRecentCached(
                        homeLists, state.recentlyViewed,
                    ) ?: runDirect {
                    val byId = homeLists.byId
                    // Perf (v6.53.0): mapNotNull + take
                    // built two lists; collect once,
                    // stop at five. Same five apps.
                    val out = arrayListDirect<CatalogApp>(5)
                    for (id in state.recentlyViewed) {
                        val app = byId[id] ?: continue
                        out.addDirect(app)
                        if (out.sizeDirect() >= 5) break
                    }
                    homeRecentStore(
                        homeLists, state.recentlyViewed, out,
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
                    ) ?: runDirect {
                    val byId = homeLists.byId
                    // Perf (v6.53.0): mapNotNull +
                    // distinctBy + take built three
                    // lists; one pass, dedupe inline,
                    // stop at five. Same entries.
                    val seen = hashSetDirect<String>(state.newlyAddedLog.sizeDirect() * 2)
                    val out = ArrayList<
                        Pair<NewlyAddedEntry, CatalogApp>,
                    >(5)
                    for (entry in state.newlyAddedLog) {
                        val app = byId[entry.appId]
                            ?: continue
                        if (!seen.addDirect(app.id)) continue
                        out.addDirect(entry to app)
                        if (out.sizeDirect() >= 5) break
                    }
                    homeNewlyStore(
                        homeLists, state.newlyAddedLog, out,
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
                        .nestedScrollDirect(scrollBehavior.nestedScrollConnection),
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
                                    "GitHub 与 F-Droid 精选，直连官方渠道。",
                                )
                                AppRowSpaceBetween(modifier = SharedFillMaxWidth) {
                                    HomeStatEntry(
                                        "${apps.sizeDirect() - externalCount}",
                                        "店内直装",
                                    )
                                    HomeStatEntry(
                                        "$externalCount", "官方外链",
                                    )
                                    HomeStatEntry(
                                        "${CATEGORIES.sizeDirect() - 1}",
                                        "分类",
                                    )
                                }
                                AppButtonEntry(
                                    onClick = onSearch,
                                    modifier = SharedFillMaxWidth,
                                ) {
                                    AppIconEntry(
                                        IconSearch,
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
                                        tint = appOnErrorContainerColorEntry(),
                                    )
                                    SpacerW12Entry()
                                    AppColumnEntry(
                                        modifier = sharedWeightEntry(1f),
                                    ) {
                                        AppTitleBoldTextEntry(
                                            "离线模式开着",
                                            color = appOnErrorContainerColorEntry(),
                                        )
                                        AppBodyTextEntry(
                                            "目录不刷新、新下载会被拦下。",
                                            color = appOnErrorContainerColorEntry(),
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
                        mapOfDirect(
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
                                ?: runDirect {
                            // Perf (v6.65.0): count{}
                            // lambda pass; count directly.
                            var count = 0
                            for (download in
                                state.downloads.valuesDirect()) {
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
                                state.downloads, count,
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
                        val entries = listOfDirect(
                            tripleDirect(
                                IconSystemUpdate,
                                "查更新",
                                if (updateCount > 0) {
                                    "$updateCount 个可更新"
                                } else {
                                    "都是最新"
                                },
                            ) to SharedQuickEntryUpdates,
                            tripleDirect(
                                IconFavorite,
                                "我的收藏",
                                "${state.favorites.sizeDirect()} 个",
                            ) to SharedQuickEntryFavorites,
                            tripleDirect(
                                IconQueue,
                                "下载队列",
                                if (queueActive > 0) {
                                    "正在处理 $queueActive 个"
                                } else {
                                    "现在空着"
                                },
                            ) to SharedQuickEntryQueue,
                            tripleDirect(
                                IconDownload,
                                "离线安装包",
                                "$offlineCount 个已缓存",
                            ) to SharedQuickEntryOfflinePackages,
                            tripleDirect(
                                IconCompareArrows,
                                "应用对比",
                                if (state.compareIds.isEmptyDirect()) {
                                    "选两个比一比"
                                } else {
                                    "已选 ${state.compareIds.sizeDirect()} 个"
                                },
                            ) to SharedQuickEntryCompare,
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
                                            .thenDirect(SharedPadding14),
                                    ) {
                                        AppCenterBoxEntry(
                                            modifier = Modifier
                                                .thenDirect(SharedSize44)
                                                .thenDirect(sharedClipModifierEntry(
                                                    appLargeShapeEntry()))
                                                .thenDirect(sharedBackgroundModifierEntry(
                                                    appSecondaryContainerColorEntry())),
                                        ) {
                                            AppDescribedIconEntry(
                                                icon,
                                                contentDescription = label,
                                                tint = appOnSecondaryContainerColorEntry(),
                                            )
                                        }
                                        SpacerH8Entry()
                                        AppTitleBoldTextEntry(
                                            label,
                                            maxLines = 2,
                                        )
                                        AppSmallTextEntry(
                                            sub,
                                            color = appOnSurfaceVariantColorEntry(),
                                            maxLines = 2,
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
                                            .thenDirect(sharedClipModifierEntry(
                                                appLargeShapeEntry()))
                                            .thenDirect(sharedBackgroundModifierEntry(
                                                appSecondaryContainerColorEntry())),
                                    ) {
                                        AppDescribedIconEntry(
                                            IconShuffle,
                                            contentDescription = "随便逛逛",
                                            tint = appOnSecondaryContainerColorEntry(),
                                        )
                                    }
                                    SpacerH8Entry()
                                    AppTitleBoldTextEntry(
                                        "随便逛逛",
                                        maxLines = 2,
                                    )
                                    AppSmallTextEntry(
                                        "随机看一个",
                                        color = appOnSurfaceVariantColorEntry(),
                                        maxLines = 2,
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
                    if (gridCategories.isNotEmptyDirect()) {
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
                                for (pairStart in gridCategories.indicesDirect() step 2) {
                                    AppRowSpaced10 {
                                        for (pairOffset in 0 until 2) {
                                            val cat = gridCategories
                                                .getOrNullDirect(
                                                    pairStart +
                                                        pairOffset,
                                                ) ?: break
                                            val count =
                                                if (cat == "全部") {
                                                    apps.sizeDirect()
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
                                                        .thenDirect(SharedPadding16),
                                                ) {
                                                    AppCenterBoxEntry(
                                                        modifier = Modifier
                                                            .thenDirect(SharedSize44)
                                                            .thenDirect(sharedClipModifierEntry(
                                                                appLargeShapeEntry()))
                                                            .thenDirect(sharedBackgroundModifierEntry(
                                                                appSecondaryContainerColorEntry())),
                                                    ) {
                                                        AppIconEntry(
                                                            categoryIconEntry(cat),
                                                            tint = appOnSecondaryContainerColorEntry(),
                                                        )
                                                    }
                                                    AppSpacer(
                                                        SharedHeight8,
                                                    )
                                                    AppTitleBoldTextEntry(
                                                        cat,
                                                    )
                                                    AppBodyTextEntry(
                                                        "$count 个 App",
                                                        color = appOnSurfaceVariantColorEntry(),
                                                    )
                                                }
                                            }
                                        }
                                        if (pairStart + 1 >= gridCategories.sizeDirect()) {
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
                    if (featuredCards.sizeDirect() >= 2) {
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
                                    key = { "card-" + it.listKey },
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
                                                .thenDirect(SharedPadding18),
                                        ) {
                                            AppIconEntry(app, size = 64)
                                            SpacerH12Entry()
                                            AppHeadlineBoldTextEntry(
                                                app.name,
                                                maxLines = 2,
                                                overflow =
                                                    SharedOverflowEllipsis,
                                            )
                                            if (app.intro.isNotBlankDirect()) {
                                                AppBodyTextEntry(
                                                    app.intro,
                                                    color = appOnSurfaceVariantColorEntry(),
                                                    maxLines = 2,
                                                    overflow =
                                                        TextOverflow
                                                            .Ellipsis,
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
                                                    app.stars?.letDirect {
                                                        "★ " +
                                                            formatStarsEntry(it)
                                                    },
                                                    formatSizeEntry(app.apkSize),
                                                ).joinDirect(" · "),
                                                style = sharedTextStyleEntry(6, SharedFontWeightSemiBold),
                                                color = appPrimaryColorEntry(),
                                                maxLines = 2,
                                                overflow =
                                                    SharedOverflowEllipsis,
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
                    if (newlyAdded.isNotEmptyDirect()) {
                        itemEntry(key = "title-newly", contentType = "title-newly") {
                            SectionTitleEntry("新收录")
                        }
                        itemsEntry(
                            newlyAdded,
                            key = { "new-" + it.secondDirect().listKey },
                            contentType = { "app" },
                        ) { (entry, app) ->
                            AppColumnEntry(modifier = sharedAnimateItem()) {
                                AppRowEntry(
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    },
                                )
                                AppSmallTextEntry(
                                    text = "新收录于 " +
                                        com.tuxunopen.android.data
                                            .formatDateTime(
                                                entry.timeMillis,
                                            ),
                                    color = appPrimaryColorEntry(),
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                        }
                    }
                            },
                            SharedHomeSectionTodayPick to {
                    if (featuredPool.isNotEmptyDirect()) {
                        val day = (todayEpochDayEntry())
                            .toIntDirect()
                        val featured = featuredPool[
                            ((day % featuredPool.sizeDirect()) + featuredPool.sizeDirect()) %
                                featuredPool.sizeDirect()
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
                                            color = appOnPrimaryContainerColorEntry(),
                                        )
                                        AppHeadlineSmallBoldTextEntry(featured.name, color = appOnPrimaryContainerColorEntry(), maxLines = 2, overflow =
                                                SharedOverflowEllipsis)
                                        if (featured.intro
                                                .isNotBlankDirect()
                                        ) {
                                            AppBodyTextEntry(
                                                featured.intro,
                                                color = appOnPrimaryContainerColorEntry(),
                                                maxLines = 3,
                                                overflow =
                                                    TextOverflow
                                                        .Ellipsis,
                                            )
                                        }
                                        if (featured.stars != null) {
                                            AppSmallTextEntry(
                                                "★ " + formatStarsEntry(
                                                    featured.stars,
                                                ),
                                                color = appOnPrimaryContainerColorEntry(),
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
                    if (recentViewed.isNotEmptyDirect()) {
                        itemEntry(key = "title-viewed", contentType = "title-viewed") {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                                    SectionTitleEntry("最近看过")
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = { state.clearRecentlyViewedEntry() },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) { AppPlainTextEntry("清空") }
                            }
                        }
                        itemsEntry(recentViewed, key = { "viewed-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                    }
                            },
                            SharedHomeSectionCurated to {
                    val curatedTop = homeCuratedTop
                    if (curatedTop.isNotEmptyDirect()) {
                        itemEntry(key = "title-curated", contentType = "title-curated") {
                            SectionTitleEntry("精选推荐")
                        }
                        itemsEntry(curatedTop, key = { "cur-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                    }
                            },
                            SharedHomeSectionExternal to {
                    val externalApps = homeExternal
                    if (externalApps.isNotEmptyDirect()) {
                        itemEntry(key = "title-external", contentType = "title-external") {
                            SectionTitleEntry("官方外链专区")
                        }
                        itemsEntry(externalApps, key = { "ext-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                    }
                            },
                            SharedHomeSectionRandomPick to {
                    itemEntry(key = "random-pick", contentType = "random-pick") {
                        androidx.compose.material3.OutlinedButton(
                            onClick = pickRandomHome,
                            shapes = appButtonShapesEntry(),
                            modifier = SharedFillMaxWidthHeightInMin52, border = appOutlinedButtonBorderEntry(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            AppPlainTextEntry(
                                "随便逛逛：从 " + apps.sizeDirect() +
                                    " 个里随机看一个，不连着重复",
                            )
                        }
                    }
                            },
                            SharedHomeSectionAutoNew to {
                    val newAuto = homeNewAuto
                    if (newAuto.isNotEmptyDirect()) {
                        itemEntry(key = "title-auto", contentType = "title-auto") {
                            SectionTitleEntry("自动发现新货")
                        }
                        itemsEntry(newAuto, key = { "auto-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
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
                        if (shotRich.isNotEmptyDirect()) {
                            itemEntry(key = "title-shot-rich", contentType = "title-shot-rich") {
                                SectionTitleEntry("截图齐全精选")
                            }
                            itemsEntry(
                                shotRich,
                                key = { "shotrich-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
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
                        if (descRich.isNotEmptyDirect()) {
                            itemEntry(key = "title-desc-rich", contentType = "title-desc-rich") {
                                SectionTitleEntry("介绍清楚精选")
                            }
                            itemsEntry(
                                descRich,
                                key = { "desrich-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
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
                        if (profileComplete.isNotEmptyDirect()) {
                            itemEntry(key = "title-profile-complete", contentType = "title-profile-complete") {
                                SectionTitleEntry("资料齐全精选")
                            }
                            itemsEntry(
                                profileComplete,
                                key = { "profile-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionHealthyPicks to {
                        // Healthy picks (v2.5.0): high catalog
                        // health + quality, not installed yet, so
                        // the row is always something new to try.
                        val healthy = homeHealthy
                        if (healthy.isNotEmptyDirect()) {
                            itemEntry(key = "title-healthy", contentType = "title-healthy") {
                                SectionTitleEntry("状态健康精选")
                            }
                            itemsEntry(
                                healthy,
                                key = { "healthy-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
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
                        if (active.isNotEmptyDirect()) {
                            itemEntry(key = "title-active", contentType = "title-active") {
                                SectionTitleEntry("维护活跃精选")
                            }
                            itemsEntry(
                                active,
                                key = { "active-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionFreshWeek to {
                        // Fresh this week (v2.7.0): releases
                        // from the last 7 days, newest first;
                        // hidden entirely when none qualify.
                        val fresh = homeFresh
                        if (fresh.isNotEmptyDirect()) {
                            itemEntry(key = "title-fresh-week", contentType = "title-fresh-week") {
                                SectionTitleEntry("本周新版")
                            }
                            itemsEntry(
                                fresh,
                                key = { "freshweek-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionPermissionLight to {
                        // Permission-light picks (v2.8.0):
                        // recorded permissions <=12 and none
                        // high-risk; unknown never qualifies.
                        val light = homeLight
                        if (light.isNotEmptyDirect()) {
                            itemEntry(key = "title-permission-light", contentType = "title-permission-light") {
                                SectionTitleEntry("权限克制精选")
                            }
                            itemsEntry(
                                light,
                                key = { "permlight-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionPermissivePicks to {
                        // Permissive-license picks (v2.9.0):
                        // MIT/Apache/BSD family only; unknown
                        // licenses never qualify.
                        val permissive = homePermissive
                        if (permissive.isNotEmptyDirect()) {
                            itemEntry(key = "title-permissive-picks", contentType = "title-permissive-picks") {
                                SectionTitleEntry("许可证宽松精选")
                            }
                            itemsEntry(
                                permissive,
                                key = { "permissive-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionSmallApps to {
                        // Small apps (v3.0.0): one shared
                        // isSmallApp rule everywhere; unknown
                        // size / external never qualifies.
                        val smallApps = homeSmallApps
                        if (smallApps.isNotEmptyDirect()) {
                            itemEntry(key = "title-small", contentType = "title-small") {
                                SectionTitleEntry("轻量小应用")
                            }
                            itemsEntry(
                                smallApps,
                                key = { "small-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRowEntry(
                                    modifier = sharedAnimateItem(),
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                            }
                        }
                            },
                            SharedHomeSectionRecentlyUpdated to {
                    val recent = homeRecent
                    if (recent.isNotEmptyDirect()) {
                        itemEntry(key = "title-recent", contentType = "title-recent") { SectionTitleEntry("最近更新") }
                        itemsEntry(recent, key = { "recent-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                    }
                            },
                            SharedHomeSectionPopular to {
                    // Popular (v3.1.0): one shared isPopularApp
                    // rule (>=10k recorded stars) everywhere;
                    // unknown stars never qualifies.
                    val popular = homePopular
                    if (popular.isNotEmptyDirect()) {
                        itemEntry(key = "title-popular", contentType = "title-popular") { SectionTitleEntry("大家都在用") }
                        itemsEntry(popular, key = { "pop-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                    }
                            },
                            SharedHomeSectionCategoryLists to {
                    for ((category, group) in homeCategoryGroups) {
                        itemEntry(key = "title-$category", contentType = "title-$category") { SectionTitleEntry(category) }
                        val shownCatGroup =
                            if (category in expandedHomeCats) {
                                group
                            } else {
                                group.takeCachedDirect(5)
                            }
                        itemsEntry(shownCatGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                            AppRowEntry(
                                modifier = sharedAnimateItem(),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                installed = state.installedEntry(app),
                                download = state.downloads[app.id] ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                        }
                        if (group.sizeDirect() > 5) {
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
                                                group.sizeDirect() + " 个"
                                        },
                                    )
                                }
                            }
                        }
                    }
                            },
                        )
                    // Slim (v6.23.0): reuse the visible list
                    // computed above instead of filtering
                    // the layout twice more per composition.
                    for (section in visibleSections) {
                        homeSections[section]?.invoke(this)
                    }
                    if (visibleSections.isEmptyDirect()) {
                        itemEntry(key = "home-sections-empty", contentType = "home-sections-empty") {
                            EmptyStateEntry(
                                icon = IconTune,
                                title = "首页区块全藏起来了",
                                subtitle = "目录状态还在上面。" +
                                    "打开任意一个区块，首页就回来了。",
                                actionLabel = "去排首页区块",
                                onAction = onCustomizeHome,
                            )
                        }
                    }
                    // Smart recommendations (v1.6.0): local
                    // signals only, reasons on every card.
                    itemEntry(key = "smart-recommend", contentType = "smart-recommend") {
                        SmartRecommendSection(
                            state = state,
                            onApp = onApp,
                            onOpenAll = onOpenRecommend,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(
    state: StoreState,
    initialCategory: String? = null,
    onOpenDepth: (String) -> Unit = {},
    onApp: (CatalogApp) -> Unit,
) {
    var selected by rememberSaveableDirect {
        mutableStateDirect(
            initialCategory?.takeIfDirect { it.isNotBlankDirect() }
                ?: CATEGORIES.firstDirect(),
        )
    }
    // Home shortcut grid jump: honor a changed target even if this
    // screen was already composed once.
    launchedEffectEntry(initialCategory) {
        if (!initialCategory.isNullOrBlankDirect()) {
            selected = initialCategory
        }
    }
    // Fix (v6.94.0): saveable per-category scroll;
    // detail back / tab switch no longer jumps top.
    val catListState = rememberSaveableLazyListStateEntry("cat-scroll-" + selected)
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
        orderedCatsCached(categoryCounts) ?: runDirect {
        val pairs = arrayListDirect<Pair<String, Int>>()
        for (category in orderedCategories(
            categoryCounts, true,
        )) {
            pairs.addDirect(
                category to
                    (categoryCounts[category] ?: 0),
            )
        }
        pairs.sortByIntDescendingDirect { it.secondDirect() }
        val out = arrayListDirect<String>(pairs.sizeDirect())
        for (pair in pairs) out.addDirect(pair.firstDirect())
        orderedCatsStore(categoryCounts, out)
        out
        }
    }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("分类") },
            windowInsets = appTopAppBarWindowInsetsEntry(),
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
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            "$category " +
                                (categoryCounts[category] ?: 0),
                        )
                    }, border = appFilterChipBorderEntry(true, selected == category),
                )
            }
        }
        }
        // v6.19.0: sort row + 13 sub-filters deleted (user
        // feedback); category chips are the only filter.
        AnimatedContentEntry(targetState = selected, label = "category", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) { category ->
            // Slim (v5.3.0): filter+sort+pin used to re-run over
            // the whole catalog on every recomposition; cache it.
            // Slim (v6.22.0): dead sort/sub-filter state
            // from before v6.19.0 deleted; fixed curated
            // first + catalog order, same list as before.
            // State restore (v7.3.0): expanded-all
            // survives detail back / tab switch,
            // per category.
            var showAllCat by rememberSaveableFalseStateEntry(category)
            // Perf (v10.12.0): central per-category
            // cache; switching chips away and back
            // used to rebuild (and for 全部 re-sort)
            // the whole list. Same apps, same order.
            val group = state.categoryGroupEntry(category)
            // Perf (v6.37.0): take(20) copied on every
            // recomposition (download ticks included).
            val shownGroup = rememberEntry(group, showAllCat) {
                if (showAllCat) group else group.takeCachedDirect(20)
            }
            // Slim (v5.8.0): featured sort cached on the
            // group instead of re-sorting on every
            // recomposition (download ticks included).
            val featured =
                state.categoryFeaturedAppsEntry(category)
            if (group.isEmptyDirect()) {
                EmptyStateEntry(
                    icon = IconSearchOff,
                    title = "这个分类暂时是空的",
                    subtitle = "目录刷新后如果有新 App，" +
                        "会出现在这里。",
                    actionLabel = "刷新目录",
                    onAction = { state.refreshEntry() },
                )
            } else {
                AppPageList(state = catListState) {
                    itemEntry(key = "category-header-" + category, contentType = "category-header-" + category) {
                        CategoryHeaderStats(
                            state, category, group, onOpenDepth,
                            onApp,
                        )
                    }
                    if (featured.isNotEmptyDirect()) {
                        itemEntry(key = "category-featured-" + category, contentType = "category-featured-" + category) {
                            CategoryFeaturedRow(
                                state = state,
                                apps = featured,
                                onApp = onApp,
                            )
                        }
                    }
                    itemsEntry(shownGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                        AppRowEntry(
                            modifier = sharedAnimateItem(),
                            app = app,
                            pinned = app.origin == "curated",
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id] ?: SharedDownloadIdle,
                            onClick = { onApp(app) },
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) },
                        )
                    }
                    if (group.sizeDirect() > 20) {
                        itemEntry(key = "category-expand-" + category, contentType = "category-expand-" + category) {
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
                                            group.sizeDirect() + " 个"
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

/** Featured picks for one category: curated first, then stars. */
fun categoryFeatured(apps: List<CatalogApp>): List<CatalogApp> {
    // Perf (v6.32.0): bounded top-8 insertion instead of
    // sorting the whole category then taking 8. Same
    // comparator; strict-better insertion keeps ties in
    // catalog order, exactly like the stable sort did.
    val comparator = categoryFeaturedComparator
    val top = arrayListDirect<CatalogApp>(8)
    for (app in apps) {
        var pos = top.sizeDirect()
        while (pos > 0 &&
            comparator.compare(app, top[pos - 1]) < 0
        ) {
            pos--
        }
        if (pos < 8) {
            top.addDirect(pos, app)
            if (top.sizeDirect() > 8) {
                top.removeAtDirect(top.lastIndexDirect())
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
            color = appOnPrimaryContainerColorEntry(),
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
        mutableStateDirect<String?>(null)
    }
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
        headerCountsCached(state, group) ?: runDirect {
        var installed = 0
        var updates = 0
        var inStore = 0
        for (app in group) {
            if (!app.isExternal) inStore++
            val info = state.installedEntry(app) ?: continue
            installed++
            if (hasUpdateDirect(app, info) &&
                app.id !in state.ignoredUpdates
            ) {
                updates++
            }
        }
        val builtCounts =
            listOfDirect(inStore, installed, updates)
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
                        .thenDirect(sharedBackgroundModifierEntry(
                            appSurfaceContainerLowestColor())),
                ) {
                    AppIconEntry(
                        categoryIconEntry(category),
                        tint = appOnPrimaryContainerColorEntry(),
                        modifier = SharedSize28,
                    )
                }
                SpacerW14Entry()
                AppHeadlineBoldTextEntry(
                    category + " · " + group.sizeDirect() + " 个 App",
                    color = appOnPrimaryContainerColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis,
                    modifier = sharedWeightEntry(1f),
                )
            }
            SpacerH14Entry()
            AppRowSpaceBetween(modifier = SharedFillMaxWidth) {
                CategoryStatEntry(
                    "" + inStoreCount, "店内直装",
                )
                CategoryStatEntry(
                    "" + installedCount, "你已装",
                )
                CategoryStatEntry(
                    "" + updateCount, "有新版",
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
                            .randomAvoidingDirect(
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
                        modifier = SharedSize18,
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry(
                        if (category == "全部") {
                            "随机看一个"
                        } else {
                            "在本分类随机看一个"
                        },
                    )
                }
            }
        }
    }
}

/** Horizontal featured cards inside a category (v0.9.0). */
@Composable
private fun CategoryFeaturedRow(
    state: StoreState,
    apps: List<CatalogApp>,
    onApp: (CatalogApp) -> Unit,
) {
    Column {
        SectionTitleEntry("本分类精选")
        ScrollbarLazyRowEntry(
            horizontalArrangement = SpacedBy12,
            contentPadding = RowContentPadding2,
            modifier = SharedFillMaxWidth,
        ) {
            itemsEntry(apps, key = { "cat-card-" + it.listKey }, contentType = { "app" }) { app ->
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
                                    overflow = SharedOverflowEllipsis,
                                )
                                AppSmallTextEntry(
                                    app.author,
                                    color = appOnSurfaceVariantColorEntry(),
                                    maxLines = 2,
                                    overflow = SharedOverflowEllipsis,
                                )
                            }
                        }
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            app.intro,
                            color = appOnSurfaceVariantColorEntry(),
                            maxLines = 2,
                            overflow = SharedOverflowEllipsis,
                        )
                        SpacerH8Entry()
                        AppTextEntry(
                            app.versionName + " · " +
                                formatSizeEntry(app.apkSize) +
                                (app.stars?.letDirect {
                                    " · ★ " + formatStarsEntry(it)
                                } ?: ""),
                            style = appLabelMediumStyleEntry(),
                            color = appOnSurfaceVariantColorEntry(),
                        )
                        SpacerH12Entry()
                        InstallButtonEntry(
                            app = app,
                            installed = state.installedEntry(app),
                            download = state.downloads[app.id]
                                ?: SharedDownloadIdle,
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) },
                            modifier = SharedFillMaxWidth,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(state: StoreState, onApp: (CatalogApp) -> Unit) {
    var query by rememberSaveableEmptyStringStateEntry()
    val context = appContextEntry()
    var history by rememberDirect {
        mutableStateDirect(
            com.tuxunopen.android.data.SearchHistoryStore.load(context),
        )
    }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("搜索") },
            windowInsets = appTopAppBarWindowInsetsEntry(),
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
                query = it.takeDirect(100)
            },
            modifier = SharedFillMaxWidthPaddingH16V8,
            placeholder = { AppPlainTextEntry("名称、作者或包名") },
            leadingIcon = { AppIconEntry(IconSearch) },
            trailingIcon = if (query.isNotEmptyDirect()) {
                {
                    AppIconButtonEntry( onClick = { query = "" }) {
                        AppDescribedIconEntry(IconClose, contentDescription = "清空搜索")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = appExtraLargeShapeEntry(),
        )
        if (query.isEmptyDirect() && history.isNotEmptyDirect()) {
            AppFlowRowFillH16V4Spaced8 {
                AppTitleSemiBoldTextEntry(
                    "最近搜过",
                )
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
                                },
                                modifier = SharedSize24,
                            ) {
                                AppDescribedIconEntry(
                                    IconClose,
                                    contentDescription = "删掉搜索记录 " + h,
                                    modifier = SharedSize16,
                                )
                            }
                        }, elevation = appInputChipElevation(), border = appInputChipBorder(true, false),
                        shapes = appInputChipShapes(),
                    )
                }
                AppFilterChipEntry(
                    selected = false,
                    onClick = {
                        com.tuxunopen.android.data.SearchHistoryStore.clear(context)
                        history = emptyListDirect()
                    },
                    label = { AppPlainTextEntry("清空") }, border = appFilterChipBorderEntry(true, false),
                )
            }
        }
        if (query.isEmptyDirect()) {
            AppFlowRowFillH16V4Spaced8 {
                AppTitleSemiBoldTextEntry(
                    "热门",
                )
                for (kw in HOT_KEYWORDS) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = { query = kw },
                        label = { AppPlainTextEntry(kw) }, border = appFilterChipBorderEntry(true, false),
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
        var categoryFilter by rememberSaveableDirect {
            mutableStateDirect<String?>(null)
        }
        var showSaveSearch by rememberFalseStateEntry()
        var saveSearchName by rememberEmptyStringStateEntry()
        var saveSearchPinned by rememberFalseStateEntry()
        var saveSearchError by rememberDirect {
            mutableStateDirect<String?>(null)
        }
        var showSavedManager by rememberFalseStateEntry()
        var savedFeedback by rememberDirect {
            mutableStateDirect<String?>(null)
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
        val conditionMeaningful = query.isNotBlankDirect() || anyFilter
        AppExpandVisibilityEntry(searchTopVisible &&
                (state.savedSearches.isNotEmptyDirect() ||
                    conditionMeaningful)) {
        AppFlowRowFillH16V2Spaced8 {
            AppTitleSemiBoldTextEntry(
                    "保存的搜索",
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
                                modifier = SharedSize16,
                            )
                        }
                    } else {
                        null
                    }, border = appFilterChipBorderEntry(true, false),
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
                        modifier = SharedSize16,
                    )
                }, border = appFilterChipBorderEntry(conditionMeaningful, false),
            )
            if (state.savedSearches.isNotEmptyDirect()) {
                AppFilterChipEntry(
                    selected = false,
                    onClick = { showSavedManager = true },
                    label = { AppPlainTextEntry("管理") }, border = appFilterChipBorderEntry(true, false),
                )
            }
        }
        }
        AppFadeVisibilityEntry(savedFeedback != null) {
            AppBodySemiBoldTextEntry(
                savedFeedback ?: "",
                color = appPrimaryColorEntry(),
                modifier = SharedPaddingH16V2,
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
                                "就套用。",
                        )
                        SpacerH10Entry()
                        AppOutlinedTextFieldEntry(
                            value = saveSearchName,
                            onValueChange = {
                                // Cap (v10.6.0): stored
                                // name caps at 40; this
                                // stops a mega-paste
                                // freezing the dialog.
                                saveSearchName = it.takeDirect(100)
                                saveSearchError = null
                            },
                            placeholder = {
                                AppPlainTextEntry("起个名字，留空自动按条件生成")
                            },
                            singleLine = true,
                            shape = appLargeShapeEntry(),
                            modifier = SharedFillMaxWidth,
                        )
                        AppCenterRowEntry(
                            modifier = SharedPaddingTop8,
                        ) {
                            AppCheckboxEntry(
                                checked = saveSearchPinned,
                                onCheckedChange = {
                                    saveSearchPinned = it
                                },
                            )
                            AppBodyTextEntry(
                                "置顶（常用筛选排在最前面）",
                            )
                        }
                        AppFadeVisibilityEntry(saveSearchError != null) {
                            AppBodyTextEntry(
                                saveSearchError ?: "",
                                color = appErrorColorEntry(),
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
                                    filter = catalogSearchFilterDirect(),
                                    favoritesOnly = false,
                                    category = categoryFilter,
                                    sort = "DEFAULT",
                                    pinned = saveSearchPinned,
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
                                saveSearchError = e.messageDirect()
                            }
                        },
                    ) { AppPlainTextEntry("保存") }
                },
                dismissButton = {
                    AppTextButtonEntry( onClick = { showSaveSearch = false }) {
                        AppPlainTextEntry("取消")
                    }
                },
            )
        }
        if (showSavedManager) {
            AppAlertDialogEntry(
                onDismissRequest = { showSavedManager = false },
                title = { AppPlainTextEntry("管理保存的搜索") },
                text = {
                    AppColumnSpaced10Entry(modifier = Modifier.verticalScrollWithScrollbarEntry()) {
                        if (state.savedSearches.isEmptyDirect()) {
                            AppBodyTextEntry(
                                "还没有保存的搜索。选好筛选后点" +
                                    "「保存当前条件」就能存下来。",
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
                                                .thenDirect(SharedSize16),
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
                                    color = appOnSurfaceVariantColorEntry(),
                                )
                                AppFlowRowSpaced8 {
                                    AppTextButtonEntry( onClick = {
                                        applySavedSearch(saved)
                                        showSavedManager = false
                                    }) { AppPlainTextEntry("套用") }
                                    AppTextButtonEntry( onClick = {
                                        state.toggleSavedSearchPinEntry(
                                            saved.id,
                                        )
                                    }) {
                                        AppPlainTextEntry(
                                            if (saved.pinned) {
                                                "取消置顶"
                                            } else {
                                                "置顶"
                                            },
                                        )
                                    }
                                    AppTextButtonEntry( onClick = {
                                        state.deleteSavedSearchEntry(
                                            saved.id,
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
                },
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
                                (searchCatCounts[cat] ?: 0),
                        )
                    }, border = appFilterChipBorderEntry(true, categoryFilter == cat),
                )
            }
        }
        }
        val q = query.trimDirect().lowercaseDirect()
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
                state, query, categoryFilter,
            )
        }
        // Slim (v5.3.0): results default to the first 30 with
        // an expand toggle; any query/filter/sort change makes
        // a new results list and resets to collapsed.
        // State restore (v7.9.0): expanded results
        // survive returning to the tab for the same
        // query+category; a new query still resets.
        var showAllResults by rememberSaveableFalseStateEntry(query, categoryFilter)
        // Perf (v6.37.0): take(30) copied on every
        // recomposition; cache it on its inputs.
        val shownResults = rememberEntry(results, showAllResults) {
            if (showAllResults) {
                results
            } else {
                // Perf (v10.33.0): re-entry cache
                // keyed by the results identity;
                // same first 30, same order.
                shownResultsCached(results) ?: runDirect {
                // Perf (v6.63.0): take copied; cap-stop.
                val out = arrayListDirect<CatalogApp>(30)
                for (app in results) {
                    if (out.sizeDirect() >= 30) break
                    out.addDirect(app)
                }
                shownResultsStore(results, out)
                out
                }
            }
        }
        // "Did you mean" for typo'd queries with no/weak hits.
        val suggestions = rememberEntry(results, query, state.apps) {
            if (results.isEmptyDirect() && query.isNotBlankDirect()) {
                // Perf (v10.17.0): same re-entry
                // cache as the results; the edit-
                // distance sweep over the whole
                // catalog ran again on return.
                searchSuggestionsCached(state.apps, query)
            } else {
                emptyListDirect()
            }
        }
        AppTextEntry(
            "找到 ${results.sizeDirect()} 个" +
                (categoryFilter?.letDirect { "（分类：$it）" } ?: ""),
            style = appLabelLargeStyleEntry(),
            color = appOnSurfaceVariantColorEntry(),
            modifier = SharedPaddingH16V2,
        )
        if (suggestions.isNotEmptyDirect()) {
            AppFlowRowFillH16V4Spaced8 {
                AppTitleSemiBoldTextEntry(
                    "你是不是想搜",
                )
                for (suggestion in suggestions) {
                    AppFilterChipEntry(
                        selected = false,
                        onClick = {
                            query = suggestion.name
                            hapticsTickEntry()
                        },
                        label = { AppPlainTextEntry(suggestion.name) }, border = appFilterChipBorderEntry(true, false),
                    )
                }
            }
        }
        AnimatedContentEntry(
            targetState = results.isEmptyDirect(),
            label = "search-results",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            // No-result rescue (v2.4.0): never a dead end — clear
            // filters in one tap, hot words, and the most-starred
            // apps to keep browsing. Whole column scrolls.
            AppColumnSpaced10Entry(modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbarEntry()
                    .thenDirect(SharedPaddingH16V12)) {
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
                    },
                )
                AppTitleBoldTextEntry(
                    "热门搜索",
                )
                AppFlowRowSpaced8 {
                    for (kw in HOT_KEYWORDS) {
                        AppFilterChipEntry(
                            selected = false,
                            onClick = {
                                query = kw
                                hapticsTickEntry()
                            },
                            label = { AppPlainTextEntry(kw) }, border = appFilterChipBorderEntry(true, false),
                        )
                    }
                }
                AppTitleBoldTextEntry(
                    "大家都在用",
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
                        installed = state.installedEntry(app),
                        download = state.downloads[app.id]
                            ?: SharedDownloadIdle,
                        onClick = { onApp(app) },
                        onDownload = { state.downloadEntry(app) },
                        onInstall = { state.installEntry(app) },
                        onOpen = { state.openEntry(app) },
                        onCancel = { state.cancelDownloadEntry(app) },
                    )
                }
                SpacerH24Entry()
            }
        } else {
            AppPageList(state = searchListState) {
                itemsEntry(shownResults, key = { it.listKey }, contentType = { "app" }) { app ->
                    AppRowEntry(
                        modifier = sharedAnimateItem(),
                        app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                        installed = state.installedEntry(app),
                        download = state.downloads[app.id] ?: SharedDownloadIdle,
                        onClick = {
                            history = com.tuxunopen.android.data
                                .SearchHistoryStore.add(context, query)
                            onApp(app)
                        },
                        onDownload = { state.downloadEntry(app) },
                        onInstall = { state.installEntry(app) },
                        onOpen = { state.openEntry(app) },
                        onCancel = { state.cancelDownloadEntry(app) },
                    )
                }
                if (results.sizeDirect() > 30) {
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
                                        results.sizeDirect() + " 个"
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

/**
 * Aggregate progress for a batch update: how many are downloading /
 * queued / verifying / ready, bytes done of total, combined speed
 * and a plain-words ETA. Hidden when nothing is in flight.
 */
@Composable
fun BatchProgressCard(state: StoreState) {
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
        arrayListDirect<Pair<String, DownloadState.Downloading>>(
            state.downloads.sizeDirect(),
        )
    val queuedIds = arrayListDirect<String>(state.downloads.sizeDirect())
    var verifying = 0
    var ready = 0
    var doneBytes = 0L
    var downloadingTotalBytes = 0L
    var speed = 0L
    for ((id, download) in state.downloads) {
        when (download) {
            is DownloadState.Downloading -> {
                downloading.addDirect(id to download)
                doneBytes += download.doneBytes
                downloadingTotalBytes += maxDirect(
                    download.totalBytes, download.doneBytes,
                )
                speed += download.bytesPerSecond
            }
            DownloadState.Queued -> queuedIds.addDirect(id)
            DownloadState.Verifying -> verifying++
            is DownloadState.ReadyToInstall -> ready++
            else -> Unit
        }
    }
    val queuedBytes = rememberEntry(state.apps, queuedIds) {
        if (queuedIds.isEmptyDirect()) {
            0L
        } else {
            // Perf (v10.14.0): central id index
            // instead of scanning the catalog for
            // the queued few; catalog ids are
            // deduped at parse and a missing id
            // still counts 0. Same total.
            val byId = state.appsByIdEntry()
            val seen = hashSetDirect<String>(queuedIds.sizeDirect() * 2)
            var total = 0L
            for (id in queuedIds) {
                if (!seen.addDirect(id)) continue
                val app = byId[id] ?: continue
                total += app.apkSize
            }
            total
        }
    }
    val active = downloading.sizeDirect() + queuedIds.sizeDirect() + verifying
    if (active == 0 && ready == 0) return
    val totalBytes = downloadingTotalBytes + queuedBytes
    val fraction = if (totalBytes > 0) {
        (doneBytes.toFloatDirect() / totalBytes).coerceInDirect(0f, 1f)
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
                .coerceAtLeastDirect(0L) / speed
            when {
                remainSec < 60 -> "不到 1 分钟下完"
                remainSec < 3600 -> "大约还要 ${remainSec / 60} 分钟"
                else -> "大约还要 ${remainSec / 3600} 小时 " +
                    "${(remainSec % 3600) / 60} 分钟"
            }
        }
    }
    val retryNote = downloading.firstNotNullOfOrNull {
        it.secondDirect().note ?: if (it.secondDirect().attempt > 1) {
            "有下载在重试（第 ${it.secondDirect().attempt} 次）…"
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
                        "正在批量更新：下载中 ${downloading.sizeDirect()} 个" +
                            if (queuedIds.isNotEmptyDirect()) {
                                "，排队 ${queuedIds.sizeDirect()} 个"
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
                color = appOnPrimaryContainerColorEntry(),
            )
            AppBodyTextEntry(
                text = "已下 " + formatSizeEntry(doneBytes) +
                    " / 共 " + formatSizeEntry(totalBytes) +
                    if (speed > 0) {
                        " · " + formatSizeEntry(speed) + "/s"
                    } else {
                        ""
                    } +
                    " · " + etaText,
                color = appOnPrimaryContainerColorEntry(),
            )
            if (retryNote != null) {
                AppBodySemiBoldTextEntry(
                    text = retryNote,
                    color = appOnPrimaryContainerColorEntry(),
                )
            }
            if (downloading.isNotEmptyDirect() ||
                queuedIds.isNotEmptyDirect() || active > 0
            ) {
                AppFlowRowSpaced8V4(modifier = SharedFillMaxWidth) {
                    if (downloading.isNotEmptyDirect() ||
                        queuedIds.isNotEmptyDirect()
                    ) {
                        androidx.compose.material3.TextButton(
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
                                modifier = SharedSize18,
                            )
                            AppPlainTextEntry(
                                if (state.pausedAll) {
                                    "继续全部"
                                } else {
                                    "全部暂停"
                                },
                            )
                        }
                    }
                    if (active > 0) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                // Perf (v10.16.0): the
                                // few active ids resolve
                                // through the central id
                                // index instead of a
                                // whole-catalog scan;
                                // sorted by catalog
                                // position so cancels
                                // fire in the same order.
                                val ids = hashSetDirect<String>(downloading.sizeDirect() * 2)
                                for (item in downloading) {
                                    ids.addDirect(item.firstDirect())
                                }
                                ids.addAllDirect(queuedIds)
                                val byId = state.appsByIdEntry()
                                val index = state.appsIndexEntry()
                                val targets =
                                    arrayListDirect<CatalogApp>(ids.sizeDirect())
                                for (id in ids) {
                                    val app = byId[id]
                                    if (app != null) {
                                        targets.addDirect(app)
                                    }
                                }
                                targets.sortWithDirect(
                                    catalogIndexComparator(index),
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
                modifier = SharedFillMaxWidth.heightEntry(10.dpDirect())
                    .thenDirect(sharedClipModifierEntry(appExtraSmallShapeEntry())),
            )
            AppTextEntry(
                text = "总进度 ${(fraction * 100).toIntDirect()}%",
                style = appLabelMediumStyleEntry(),
                color = appOnPrimaryContainerColorEntry(),
                modifier = SharedPaddingTop6,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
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
            windowInsets = appTopAppBarWindowInsetsEntry(),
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
        BatchProgressCard(state)
        // v6.19.0: all update sorts (size/newest/oldest) and
        // eleven filters deleted (user: nobody sorts updates
        // by size); only 可更新/全部 remain, auto-hiding.
        AppExpandVisibilityEntry(updatesTopVisible &&
                installedApps.isNotEmptyDirect()) {
            AppFlowRowFillH16V4Spaced8 {
                AppFilterChipEntry(
                    selected = onlyUpdatable,
                    onClick = {
                        onlyUpdatable = true
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry("只看可更新 " + updates.sizeDirect())
                    }, border = appFilterChipBorderEntry(true, onlyUpdatable),
                )
                AppFilterChipEntry(
                    selected = !onlyUpdatable,
                    onClick = {
                        onlyUpdatable = false
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry("全部 " + installedApps.sizeDirect())
                    }, border = appFilterChipBorderEntry(true, !onlyUpdatable),
                )
            }
        }
        val shownUpdates = updates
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
            ignored, ignoredExpanded,
        ) {
            if (ignoredExpanded) {
                ignored
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownIgnoredCached(ignored) ?: runDirect {
                val out = arrayListDirect<CatalogApp>(10)
                for (app in ignored) {
                    if (out.sizeDirect() >= 10) break
                    out.addDirect(app)
                }
                shownIgnoredStore(ignored, out)
                out
                }
            }
        }
        val shownUpToDate = rememberEntry(
            upToDate, upToDateExpanded,
        ) {
            if (upToDateExpanded) {
                upToDate
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownUpToDateCached(upToDate) ?: runDirect {
                val out = arrayListDirect<CatalogApp>(10)
                for (app in upToDate) {
                    if (out.sizeDirect() >= 10) break
                    out.addDirect(app)
                }
                shownUpToDateStore(upToDate, out)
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
                updatesPartitionCached(updates) ?: runDirect {
                // Perf (v6.63.0): partition chain -> one
                // direct split pass, same lists/order.
                val inStore = arrayListDirect<CatalogApp>(updates.sizeDirect())
                val external = arrayListDirect<CatalogApp>(updates.sizeDirect())
                for (app in updates) {
                    if (app.isExternal) {
                        external.addDirect(app)
                    } else {
                        inStore.addDirect(app)
                    }
                }
                val built = inStore to external
                updatesPartitionStore(updates, built)
                built
                }
            }
        val inStoreUpdateBytes = rememberEntry(inStoreUpdates) {
            // Perf (v10.33.0): re-entry cache; same total.
            inStoreBytesCached(inStoreUpdates) ?: runDirect {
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
                visibleUpdatesCached(shownUpdates) ?: runDirect {
                val out = arrayListDirect<CatalogApp>(15)
                for (app in shownUpdates) {
                    if (out.sizeDirect() >= 15) break
                    out.addDirect(app)
                }
                visibleUpdatesStore(shownUpdates, out)
                out
                }
            }
        }
        when {
            updates.isEmptyDirect() && onlyUpdatable -> {
                EmptyStateEntry(
                    icon = IconCheckCircle,
                    title = "都已经是最新版",
                    subtitle = if (installedApps.isEmptyDirect()) {
                        "你还没装过目录里的 App，去首页逛逛吧。"
                    } else {
                        "目录里你装了 ${installedApps.sizeDirect()} 个 App，暂时没有新版。" +
                            if (ignored.isNotEmptyDirect()) {
                                "（有 ${ignored.sizeDirect()} 个更新被你忽略了）"
                            } else {
                                ""
                            }
                    },
                    actionLabel = "重新检测",
                    onAction = {
                        state.refreshInstalledEntry()
                        state.refreshEntry()
                    },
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
                                    .thenDirect(SharedPadding18),
                            ) {
                                AppHeadlineBoldTextEntry(
                                    text = if (updates
                                            .isEmptyDirect()
                                    ) {
                                        "没有可更新的，下面是你装的全部 App"
                                    } else {
                                        "${updates.sizeDirect()} 个 App 有新版" +
                                            if (inStoreUpdates
                                                    .isNotEmptyDirect()
                                            ) {
                                                "，店内可直接更新 " +
                                                    inStoreUpdates.sizeDirect() +
                                                    " 个共 " +
                                                    com.tuxunopen
                                                        .android.data
                                                        .formatSize(
                                                            inStoreUpdateBytes,
                                                        )
                                            } else {
                                                ""
                                            } +
                                            if (externalUpdates
                                                    .isNotEmptyDirect()
                                            ) {
                                                "；官方外链 " +
                                                    externalUpdates
                                                        .sizeDirect() +
                                                    " 个要去官方页下"
                                            } else {
                                                ""
                                            }
                                    },
                                )
                                val batchUpdates =
                                    inStoreUpdates
                                if (batchUpdates
                                        .isNotEmptyDirect()
                                ) {
                                    AppSpacer(
                                        SharedHeight12,
                                    )
                                    AppButtonFullEntry(
                                        onClick = {
                                            batchUpdates
                                                .forEachDirect {
                                                    state
                                                        .download(it)
                                                }
                                        },
                                        modifier = SharedFillMaxWidthHeightInMin52,
                                    ) {
                                        AppPlainTextEntry(
                                            "全部更新（店内 " +
                                                batchUpdates.sizeDirect() +
                                                " 个）",
                                        )
                                    }
                                }
                                if (updates
                                        .isNotEmptyDirect()
                                ) {
                                    AppFlowRowSpaced8V4(modifier = SharedFillMaxWidth) {
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick = {
                                                state.setIgnoredEntry(
                                                    state
                                                        .ignoredUpdates +
                                                        runDirect {
                                                            val ids =
                                                                LinkedHashSet<
                                                                    String>()
                                                            for (app in
                                                                updates) {
                                                                ids.addDirect(
                                                                    app.id,
                                                                )
                                                            }
                                                            ids
                                                        },
                                                )
                                            },
                                            shapes =
                                                ButtonDefaults
                                                    .shapes(),
                                        ) {
                                            AppPlainTextEntry("这些都先不更新")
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
                                    }
                                }
                            }
                        }
                    }
                    if (updates.isNotEmptyDirect() &&
                        shownUpdates.isEmptyDirect()
                    ) {
                        itemEntry(key = "updates-filter-empty", contentType = "updates-filter-empty") {
                            AppBodyTextEntry(
                                "这个筛选下没有更新，换上面" +
                                    "的筛选看看。",
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH4V8,
                            )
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
                                installed = info,
                                download = state.downloads[app.id] ?: SharedDownloadIdle,
                                onClick = { onApp(app) },
                                onDownload = { state.downloadEntry(app) },
                                onInstall = { state.installEntry(app) },
                                onOpen = { state.openEntry(app) },
                                onCancel = { state.cancelDownloadEntry(app) },
                            )
                            if (info != null) {
                                AppSmallTextEntry(
                                    text = "已装 ${info.versionName ?: "未知版本"} → 新版 ${app.versionName}",
                                    color = appOnSurfaceVariantColorEntry(),
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { state.toggleIgnoredEntry(app) },
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) { AppPlainTextEntry("这个先不更新") }
                        }
                    }
                    if (shownUpdates.sizeDirect() > 15) {
                        itemEntry(key = "updates-expand", contentType = "updates-expand") {
                            androidx.compose.material3.TextButton(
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
                                            shownUpdates.sizeDirect() + " 个"
                                    },
                                )
                            }
                        }
                    }
                    if (ignored.isNotEmptyDirect()) {
                        itemEntry(key = "ignored-title", contentType = "ignored-title") {
                            Column {
                                SectionTitleEntry("已忽略的更新")
                                androidx.compose.material3.TextButton(
                                    onClick = { state.setIgnoredEntry(emptySetDirect()) },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) { AppPlainTextEntry("全部恢复提醒") }
                            }
                        }
                        itemsEntry(shownIgnored, key = { "ig-" + it.listKey }, contentType = { "app" }) { app ->
                            AppColumnEntry(modifier = sharedAnimateItem()) {
                                AppRowEntry(
                                    app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(app) },
                                    installed = state.installedEntry(app),
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = { state.cancelDownloadEntry(app) },
                                )
                                androidx.compose.material3.TextButton(
                                    onClick = { state.toggleIgnoredEntry(app) },
                                    shapes = appButtonShapesEntry(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColorsEntry(),
                                ) { AppPlainTextEntry("恢复提醒") }
                            }
                        }
                        if (ignored.sizeDirect() > 10) {
                            itemEntry(key = "ignored-toggle", contentType = "ignored-toggle") {
                                androidx.compose.material3.TextButton(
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
                                                ignored.sizeDirect() +
                                                " 个已忽略"
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (!onlyUpdatable && upToDate.isNotEmptyDirect()) {
                        itemEntry(key = "uptodate-title", contentType = "uptodate-title") {
                            SectionTitleEntry("已是最新版")
                        }
                        itemsEntry(
                            shownUpToDate,
                            key = { "ok-" + it.listKey },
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
                                    installed = info,
                                    download = state.downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onClick = { onApp(app) },
                                    onDownload = { state.downloadEntry(app) },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    },
                                )
                                AppSmallTextEntry(
                                    text = "已装 " +
                                        (info?.versionName
                                            ?: "最新版") +
                                        "，暂时没有新版",
                                    color = appOnSurfaceVariantColorEntry(),
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                        }
                        if (upToDate.sizeDirect() > 10) {
                            itemEntry(key = "uptodate-toggle", contentType = "uptodate-toggle") {
                                androidx.compose.material3.TextButton(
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
                                                upToDate.sizeDirect() +
                                                " 个已是最新版"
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
}

/**
 * Home skeleton (v1.0.0): shown only while the first catalog load
 * is in flight, so a cold start reads as "loading" instead of an
 * empty store. Pulsing placeholder blocks in the same shapes the
 * real cards use; no fake text, no fake buttons.
 */
@Composable
fun HomeSkeleton() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.8f,
        animationSpec = SharedSkeletonPulse,
        label = "skeleton-alpha",
    )
    val block = appSurfaceContainerHighColorEntry()
        .copy(alpha = alpha)
    AppColumnSpaced10Entry(modifier = SharedFillMaxSize
            .verticalScrollWithScrollbarEntry()
            .thenDirect(SharedPaddingH16V12)) {
        AppTitleSemiBoldTextEntry(
            "正在加载目录…",
            color = appOnSurfaceVariantColorEntry(),
        )
        AppBoxEntry(
            modifier = SharedFillMaxWidth.heightEntry(72.dpDirect())
                .thenDirect(sharedClipModifierEntry(appLargeShapeEntry())).thenDirect(sharedBackgroundModifierEntry(block)),
        )
        AppRowSpaced10 {
            AppBoxEntry(
                modifier = sharedWeightEntry(1f).thenDirect(SharedHeight96)
                    .thenDirect(sharedClipModifierEntry(appExtraLargeShapeEntry()))
                    .thenDirect(sharedBackgroundModifierEntry(block)),
            )
            AppBoxEntry(
                modifier = sharedWeightEntry(1f).thenDirect(SharedHeight96)
                    .thenDirect(sharedClipModifierEntry(appExtraLargeShapeEntry()))
                    .thenDirect(sharedBackgroundModifierEntry(block)),
            )
        }
        repeatDirect(6) {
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
                            .thenDirect(sharedBackgroundModifierEntry(block)),
                    )
                    SpacerW14Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth55Height18, appSmallShapeEntry())
                                .thenDirect(sharedBackgroundModifierEntry(block)),
                        )
                        SpacerH8Entry()
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth85Height14, appSmallShapeEntry())
                                .thenDirect(sharedBackgroundModifierEntry(block)),
                        )
                        SpacerH8Entry()
                        AppBoxEntry(
                            modifier = sharedThenClipEntry(SharedFillMaxWidth40Height12, appSmallShapeEntry())
                                .thenDirect(sharedBackgroundModifierEntry(block)),
                        )
                    }
                    SpacerW10Entry()
                    AppBoxEntry(
                        modifier = sharedThenClipEntry(SharedWidthIn64To96Height40, appExtraLargeShapeEntry())
                            .thenDirect(sharedBackgroundModifierEntry(block)),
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
private val ONBOARDING_PAGES = listOfDirect(
        tripleDirect(
            IconStorefront,
            "欢迎来到 TuxunOpen",
            "这里全是开源 App，精选自 GitHub 和 F-Droid。" +
                "商店不托管安装包，下载直连作者官方渠道。",
        ),
        tripleDirect(
            IconVerifiedUser,
            "装之前先核对",
            "每个 App 都写清许可证和来源，安装前核对包名和校验值。" +
                "许可证不允许店内下载的，会标成「官方外链」，去作者页面获取。",
        ),
        tripleDirect(
            IconFavorite,
            "逛起来很顺手",
            "点卡片看详情，收藏喜欢的，更新页盯着新版，" +
                "下载队列统一管进度。质量分帮你看资料齐不齐。",
        ),
        tripleDirect(
            IconStorefront,
            "有问题找帮助中心",
            "「我的」里有帮助中心和全功能清单：常见问题能搜，" +
                "每个功能在哪、干什么的一页看清，点条目直达。" +
                "目录收了多少、资料齐不齐，看目录覆盖报告。",
        ),
)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = ONBOARDING_PAGES
    val pagerState = rememberPagerState(pageCount = { pages.sizeDirect() })
    val scope = appCoroutineScopeEntry()
    val page = pagerState.currentPage
    AppColumnEntry(
        modifier = SharedFillMaxSize
            .statusBarsPadding()
            .navigationBarsPadding()
            .thenDirect(SharedPaddingH24V16),
    ) {
        AppRowEnd(modifier = SharedFillMaxWidth) {
            AppTextButtonEntry( onClick = {
                hapticsTickEntry()
                onFinish()
            }) { AppPlainTextEntry("跳过") }
        }
        HorizontalPager(
            state = pagerState,
            modifier = sharedWeightEntry(1f).thenDirect(SharedFillMaxWidth),
        ) { index ->
            val (icon, title, body) = pages[index]
            AppColumnCenterBoth(modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbarEntry()
                    .thenDirect(SharedPaddingH8V12)) {
                AppCenterBoxEntry(
                    modifier = sharedThenClipEntry(SharedSize120, appExtraLargeShapeEntry())
                        .thenDirect(sharedBackgroundModifierEntry(
                            appPrimaryContainerColorEntry())),
                ) {
                    AppIconEntry(
                        icon,
                        tint = appOnPrimaryContainerColorEntry(),
                        modifier = SharedSize60,
                    )
                }
                SpacerH28Entry()
                AppHeadlineMediumBoldTextEntry(title)
                SpacerH12Entry()
                AppLargeTextEntry(
                    body,
                    color = appOnSurfaceVariantColorEntry(),
                )
            }
        }
        AppRowEntry(
            modifier = SharedFillMaxWidthPaddingV16,
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indicesDirect()) {
                AppBoxEntry(
                    modifier = Modifier
                        .thenDirect(SharedPaddingHorizontal4)
                        .thenDirect(if (i == page) SharedSize10 else SharedSize8)
                        .thenDirect(sharedClipModifierEntry(CircleShape))
                        .thenDirect(sharedBackgroundModifierEntry(
                            if (i == page) {
                                appPrimaryColorEntry()
                            } else {
                                appSurfaceContainerHighColorEntry()
                            })),
                )
            }
        }
        AppButtonEntry(
            onClick = {
                hapticsTickEntry()
                if (page >= pages.lastIndexDirect()) {
                    onFinish()
                } else {
                    scope.launchDirect {
                        pagerState.animateScrollToPage(page + 1)
                    }
                }
            },
            modifier = SharedFillMaxWidthHeightInMin56,
        ) {
            AppTitleTextEntry(
                if (page >= pages.lastIndexDirect()) "开始逛商店" else "下一页",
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
private var headerTick: Int = -1
private var headerIgnoredSource: Set<String>? = null
private var headerCountsCache: List<Int>? = null

private fun homeRecentCached(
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

private fun homeRecentStore(
    lists: HomeLists,
    viewed: List<String>,
    built: List<CatalogApp>,
) {
    homeRecentLists = lists
    homeRecentSource = viewed
    homeRecentCache = built
}

private fun homeNewlyCached(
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

private fun homeNewlyStore(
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

private fun headerCountsCached(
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

private fun headerCountsStore(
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

private fun queueActiveCached(downloads: Any): Int? {
    val cached = queueActiveCache
    return if (cached != null &&
        queueActiveSource === downloads
    ) {
        cached
    } else {
        null
    }
}

private fun queueActiveStore(downloads: Any, built: Int) {
    queueActiveSource = downloads
    queueActiveCache = built
}

private fun shownResultsCached(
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

private fun shownResultsStore(
    results: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownResultsSource = results
    shownResultsCache = built
}

private fun shownIgnoredCached(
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

private fun shownIgnoredStore(
    ignored: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownIgnoredSource = ignored
    shownIgnoredCache = built
}

private fun shownUpToDateCached(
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

private fun shownUpToDateStore(
    upToDate: List<CatalogApp>,
    built: List<CatalogApp>,
) {
    shownUpToDateSource = upToDate
    shownUpToDateCache = built
}

private fun updatesPartitionCached(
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

private fun updatesPartitionStore(
    updates: List<CatalogApp>,
    built: Pair<List<CatalogApp>, List<CatalogApp>>,
) {
    updatesPartitionSource = updates
    updatesPartitionCache = built
}

private fun inStoreBytesCached(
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

private fun inStoreBytesStore(
    inStore: List<CatalogApp>,
    built: Long,
) {
    inStoreBytesSource = inStore
    inStoreBytesCache = built
}

private fun visibleUpdatesCached(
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

private fun visibleUpdatesStore(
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
private val countPairComparator: Comparator<Pair<String, Int>> =
    compareByDescending<Pair<String, Int>> { it.secondDirect() }
        .thenBy { it.firstDirect() }

private val categoryFeaturedComparator: Comparator<CatalogApp> =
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
    HomeStat(value = value, label = label)
}

@Composable
private fun CategoryStatDirect(value: String, label: String) {
    CategoryStat(value = value, label = label)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
internal fun rememberTopBarVisibleEntry(listState: LazyListState): Boolean =
    rememberTopBarVisible(listState = listState)

internal fun categoryIconEntry(category: String) =
    categoryIcon(category = category)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun CategoryStatEntry(value: String, label: String) =
    CategoryStatDirect(value = value, label = label)

@Composable
private fun HomeStatEntry(value: String, label: String) =
    HomeStatDirect(value = value, label = label)
