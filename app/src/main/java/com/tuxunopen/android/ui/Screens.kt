@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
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
        val all = ArrayList<CatalogApp>(apps.size)
        all.addAll(apps)
        all.sortByDescendingDirect { it.publishedAt ?: "" }
        return all
    }
    // Perf (v7.4.0): curated entries number in
    // the dozens; presize instead of growing.
    val curated = ArrayList<CatalogApp>(64)
    val rest = ArrayList<CatalogApp>(apps.size)
    for (app in apps) {
        if (category != null && category != "全部" &&
            app.category != category
        ) {
            continue
        }
        if (app.origin == "curated") {
            curated.add(app)
        } else {
            rest.add(app)
        }
    }
    curated.addAll(rest)
    return curated
}

/** Home section lists (v6.5.0): every apps-only section in one
 *  holder, filled by a single bucketing pass over the catalog
 *  instead of seventeen remembers each filtering/sorting it. */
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
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(listState) {
        var prevIndex = 0
        var prevOffset = 0
        // Perf (v10.8.0): the scroll position was
        // boxed into a fresh Pair on every scroll
        // frame on three pages; pack index+offset
        // into one Long instead. Same thresholds,
        // same show/hide behaviour.
        snapshotFlow {
            (listState.firstVisibleItemIndex.toLong()
                shl 32) or
                (listState.firstVisibleItemScrollOffset
                    .toLong() and 0xFFFFFFFFL)
        }.collect { packed ->
            val index = (packed shr 32).toInt()
            val offset = packed.toInt()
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
        state.categorySlice(categoryFilter)
    }
    // Keyword = relevance order; no keyword =
    // catalog order, exactly as the page built it.
    val built = if (
        query.trimDirect().isNotEmptyDirect()
    ) {
        SearchMatch.search(inCategory, query)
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
    val built = SearchMatch.suggestions(apps, query)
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
    val counts = HashMap<String, Int>(32)
    for (app in apps) {
        counts[app.category] =
            (counts[app.category] ?: 0) + 1
    }
    counts["全部"] = apps.size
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
        val out = ArrayList<String>(CATEGORIES.size)
        for (name in CATEGORIES) {
            if ((counts[name] ?: 0) > 0) out.add(name)
        }
        out
    }
    // Perf (v6.49.0): unknown categories were a filter
    // copy plus a comparator doing two map lookups per
    // comparison. Collect (name, count) in one pass
    // and sort in place; same order (count desc, then
    // name), same chips.
    val unknownPairs = ArrayList<Pair<String, Int>>(counts.size)
    for ((name, count) in counts) {
        if (name !in CATEGORIES && count > 0) {
            unknownPairs.add(name to count)
        }
    }
    unknownPairs.sortWithDirect(
        countPairComparator,
    )
    val out = ArrayList<String>(
        known.size + unknownPairs.size,
    )
    out.addAll(known)
    for (pair in unknownPairs) out.add(pair.first)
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
    "工具系统" -> Icons.Filled.Settings
    "浏览器隐私" -> Icons.Filled.VerifiedUser
    "影音阅读" -> Icons.Filled.Description
    "生活安全" -> Icons.Filled.Favorite
    "游戏" -> Icons.Filled.Apps
    "全部" -> Icons.Filled.Search
    "自动发现" -> Icons.Filled.Search
    "官方外链" -> Icons.Filled.OpenInNew
    else -> Icons.Filled.Apps
}

@Composable
fun CatalogFreshness(state: StoreState) {
    val cs = state.catalogState ?: return
    // 大换新第二波 (v6.90.0): extraLarge status card
    // with a tonal icon container, M3E tokens only.
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
    ) {
        Column {
        Row(
            modifier = SharedFillMaxWidth.then(SharedPaddingH16V14),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = SharedSize44
                    .then(sharedClipModifier(MaterialTheme.shapes.large))
                    .then(sharedBackgroundModifier(
                        if (cs.refreshError != null) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        })),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (cs.refreshError != null) Icons.Filled.CloudOff else Icons.Filled.Storefront,
                    contentDescription = null,
                    tint = if (cs.refreshError != null) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    },
                )
            }
            Spacer(SharedWidth12)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "共 ${cs.catalog.apps.size} 个开源 App",
                    style = sharedTextStyle(0, FontWeight.Bold),
                )
                Text(
                    text = cs.refreshError
                        ?: ("目录更新于 " +
                            formatDate(cs.catalog.generatedAt) +
                            if (cs.fetchedAtMillis > 0) {
                                ""
                            } else {
                                "（包内自带，联网后自动更新）"
                            }),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.refreshing) {
                LoadingIndicator(modifier = SharedSize24)
            } else {
                IconButton(colors = appIconButtonColors(), onClick = { state.refresh() }, shapes = appIconButtonShapes()) {
                    Icon(Icons.Filled.Refresh, contentDescription = "刷新目录")
                }
            }
        }
        // Refresh diff banner (v1.1.0): 新增 X · 更新 Y, dismissible.
        AnimatedVisibility(

            visible = state.refreshNote != null &&
                cs.refreshError == null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
            Row(
                modifier = SharedFillMaxWidth
                    .padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.NewReleases,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = SharedSize18,
                )
                Spacer(SharedWidth8)
                Text(
                    text = state.refreshNote ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(colors = appIconButtonColors(), onClick = { state.dismissRefreshNote() }, shapes = appIconButtonShapes()) {
                    Icon(
                        Icons.Filled.Close,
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
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = sharedTextStyle(5, FontWeight.Bold),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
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
    var expandedHomeCats by remember {
        mutableStateOf<Set<String>>(emptySetDirect())
    }
    // Random no-repeat (v7.3.0): shared by the top
    // shuffle button, the shortcut card and the
    // 随便逛逛 button; saveable across back/tab.
    var lastRandomId by rememberSaveable {
        mutableStateOf<String?>(null)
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
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(
            colors = appTopAppBarColors(),
            title = {
                Text("TuxunOpen", fontWeight = FontWeight.Bold)
            },
            actions = {
                IconButton(colors = appIconButtonColors(), onClick = onCustomizeHome, shapes = appIconButtonShapes()) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "排首页区块",
                    )
                }
                IconButton(colors = appIconButtonColors(), onClick = pickRandomHome, shapes = appIconButtonShapes()) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "随机 App",
                    )
                }
                IconButton(colors = appIconButtonColors(), onClick = onSearch, shapes = appIconButtonShapes()) {
                    Icon(Icons.Filled.Search, contentDescription = "搜索")
                }
            },
            scrollBehavior = scrollBehavior,
            windowInsets = appTopAppBarWindowInsets(),
        )
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { state.refresh() },
            modifier = SharedFillMaxSize,
        ) {
            val apps = state.apps
            if (apps.isEmptyDirect() &&
                (state.refreshing || state.catalogState == null)
            ) {
                HomeSkeleton()
            } else if (apps.isEmptyDirect()) {
                EmptyState(
                    icon = Icons.Filled.Storefront,
                    title = "目录还没加载出来",
                    subtitle = "联网后点刷新，商店会把最新目录拉下来。",
                    actionLabel = "刷新目录",
                    onAction = { state.refresh() },
                )
            } else {
                // Warm the icon cache for the cards below so the
                // first scroll does not pop icons in.
                val preloadContext =
                    androidx.compose.ui.platform.LocalContext.current
                // Slim (v6.5.0): the seventeen apps-only home
                // sections each filtered/sorted the whole
                // catalog in their own remember (activity score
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
                val homeLists = remember(apps, visibleSections) {
                    HomeListsCache.get(
                        apps, visibleSections,
                    ) ?: run {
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
                        val top = ArrayList<CatalogApp>(limit)
                        for (app in list) {
                            val stars = app.stars ?: 0L
                            var pos = top.size
                            while (pos > 0 &&
                                (top[pos - 1].stars ?: 0L) < stars
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.add(pos, app)
                                if (top.size > limit) {
                                    top.removeAtDirect(top.lastIndex)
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
                        val top = ArrayList<T>(limit)
                        for (item in list) {
                            var pos = top.size
                            while (pos > 0 &&
                                better(item, top[pos - 1])
                            ) {
                                pos--
                            }
                            if (pos < limit) {
                                top.add(pos, item)
                                if (top.size > limit) {
                                    top.removeAtDirect(top.lastIndex)
                                }
                            }
                        }
                        return top
                    }
                    // Perf (v9.2.0): the id index is
                    // only filled when a section needs
                    // it; do not size it for the whole
                    // catalog otherwise. Same lookups.
                    val byId = HashMap<String, CatalogApp>(
                        if (needById) apps.size * 2 else 0,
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
                    val preloadTop = ArrayList<CatalogApp>(12)
                    var externalCount = 0
                    // Perf (v9.2.0): hidden sections
                    // never collect, so their buckets
                    // must not presize a 256-slot
                    // backing array each (nine of them
                    // on the default four-section home).
                    // Shown sections keep the presize.
                    val popular = ArrayList<CatalogApp>(
                        if (showPopular) 256 else 0,
                    )
                    val shotRich = ArrayList<CatalogApp>(
                        if (showShotRich) 256 else 0,
                    )
                    val descRich = ArrayList<CatalogApp>(
                        if (showDescRich) 256 else 0,
                    )
                    val profileComplete =
                        ArrayList<CatalogApp>(
                            if (showProfileComplete) {
                                256
                            } else {
                                0
                            },
                        )
                    val active =
                        ArrayList<Pair<CatalogApp, Int>>(
                            if (showActive) 256 else 0,
                        )
                    val fresh = ArrayList<CatalogApp>(
                        if (showFresh) 256 else 0,
                    )
                    val light = ArrayList<CatalogApp>(
                        if (showLight) 256 else 0,
                    )
                    val permissive = ArrayList<CatalogApp>(
                        if (showPermissive) 256 else 0,
                    )
                    val smallApps = ArrayList<CatalogApp>(
                        if (showSmallApps) 256 else 0,
                    )
                    val curated = ArrayList<CatalogApp>(
                        if (showCurated) 64 else 0,
                    )
                    val featuredApps = ArrayList<CatalogApp>(
                        if (needPicks) 64 else 0,
                    )
                    val external = ArrayList<CatalogApp>(8)
                    val newAuto = ArrayList<CatalogApp>(
                        if (showAutoNew) 8 else 0,
                    )
                    val byCategory =
                        HashMap<String, ArrayList<CatalogApp>>(
                            if (needCategories) 16 else 0,
                        )
                    // Perf (v10.5.0): activity score
                    // and fresh-this-week each read
                    // the clock per app; one shared
                    // now for the whole pass, same
                    // scores and sections.
                    val homeNow =
                        System.currentTimeMillis()
                    for (app in apps) {
                        if (needById) byId[app.id] = app
                        if (app.isExternal) {
                            externalCount++
                            if (external.size < 5) external.add(app)
                        } else {
                            val preloadStars = app.stars ?: 0L
                            var preloadPos = preloadTop.size
                            while (preloadPos > 0 &&
                                (preloadTop[preloadPos - 1]
                                    .stars ?: 0L) < preloadStars
                            ) {
                                preloadPos--
                            }
                            if (preloadPos < 12) {
                                preloadTop.add(preloadPos, app)
                                if (preloadTop.size > 12) {
                                    preloadTop.removeAtDirect(
                                        preloadTop.lastIndex,
                                    )
                                }
                            }
                            if (needPicks && app.featured) {
                                featuredApps.add(app)
                            }
                            if (app.origin == "curated" &&
                                showCurated
                            ) {
                                curated.add(app)
                            }
                            if (app.origin == "auto" &&
                                newAuto.size < 5 &&
                                showAutoNew
                            ) {
                                newAuto.add(app)
                            }
                        }
                        if (showPopular && isPopularApp(app)
                        ) popular.add(app)
                        if (showShotRich && isScreenshotRich(app)
                        ) shotRich.add(app)
                        if (showDescRich && isDescriptionRich(app)
                        ) descRich.add(app)
                        if (showProfileComplete && isProfileComplete(app)
                        ) {
                            profileComplete.add(app)
                        }
                        if (showActive
                        ) {
                            val score =
                                catalogActivityScore(
                                    app, homeNow,
                                )
                            if (score >= 70) {
                                active.add(app to score)
                            }
                        }
                        if (showFresh && isFreshThisWeek(
                                app.publishedAt, homeNow,
                            )
                        ) {
                            fresh.add(app)
                        }
                        if (showLight && isPermissionLight(app)
                        ) {
                            light.add(app)
                        }
                        if (showPermissive && isPermissiveLicense(app)
                        ) {
                            permissive.add(app)
                        }
                        if (showSmallApps && isSmallApp(app)
                        ) {
                            smallApps.add(app)
                        }
                        if (needCategories) {
                            // Perf (v8.9.0): buckets hold
                            // up to 1344 apps (tools);
                            // presized instead of
                            // doubling-copy growth from
                            // empty on every home pass.
                            byCategory.getOrPutDirect(app.category) {
                                ArrayList(256)
                            }.add(app)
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
                                groups.add(category to apps)
                            } else {
                                byCategory[category]?.letDirect {
                                    groups.add(category to it)
                                }
                            }
                        }
                        val unknown = ArrayList<
                            Pair<String, List<CatalogApp>>,
                        >()
                        for ((name, list) in byCategory) {
                            if (name !in CATEGORIES) {
                                unknown.add(name to list)
                            }
                        }
                        unknown.sortByIntDescendingDirect {
                            it.second.size
                        }
                        groups.addAll(unknown)
                        groups
                    }
                    HomeLists(
                        // Perf (v6.62.0): mapNotNull
                        // copied the preload urls;
                        // collect directly. Same urls.
                        preloadUrls = run {
                            val out = ArrayList<String>(
                                preloadTop.size,
                            )
                            for (app in preloadTop) {
                                val url = app.iconUrl
                                if (url != null) out.add(url)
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
                            run {
                                // Perf (v9.2.0): same pool
                                // (non-external, not stale,
                                // catalog order), collected
                                // only in this no-picks
                                // branch instead of keeping
                                // the whole table around.
                                val fresh =
                                    ArrayList<CatalogApp>(
                                        apps.size,
                                    )
                                for (app in apps) {
                                    if (!app.isExternal &&
                                        !app.stale
                                    ) {
                                        fresh.add(app)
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
                        gridCategories = run {
                            val out = ArrayList<String>(
                                categoryGroups.size,
                            )
                            for (group in categoryGroups) {
                                out.add(group.first)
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
                        active = run {
                            val out = ArrayList<CatalogApp>(5)
                            val top = topBounded(
                                active, 5,
                            ) { a, b -> a.second > b.second }
                            for (pair in top) {
                                out.add(pair.first)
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
                            val out = ArrayList<CatalogApp>(5)
                            for (app in picks) {
                                if (out.size >= 5) break
                                out.add(app)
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
                                HashMap<String, Int>(16)
                            for ((name, list) in byCategory) {
                                counts[name] = list.size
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
                androidx.compose.runtime.LaunchedEffect(preloadUrls) {
                    for (url in preloadUrls) {
                        loadImageCached(preloadContext, url)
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
                val homeRecentViewed = remember(
                    homeLists, state.recentlyViewed,
                ) {
                    // Perf (v10.28.0): re-entry cache
                    // keyed by home lists + viewed
                    // list identity; same five apps.
                    homeRecentCached(
                        homeLists, state.recentlyViewed,
                    ) ?: run {
                    val byId = homeLists.byId
                    // Perf (v6.53.0): mapNotNull + take
                    // built two lists; collect once,
                    // stop at five. Same five apps.
                    val out = ArrayList<CatalogApp>(5)
                    for (id in state.recentlyViewed) {
                        val app = byId[id] ?: continue
                        out.add(app)
                        if (out.size >= 5) break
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
                val homeNewlyAdded = remember(
                    homeLists, state.newlyAddedLog,
                ) {
                    // Perf (v10.28.0): re-entry cache
                    // keyed by home lists + log
                    // identity; same five entries.
                    homeNewlyCached(
                        homeLists, state.newlyAddedLog,
                    ) ?: run {
                    val byId = homeLists.byId
                    // Perf (v6.53.0): mapNotNull +
                    // distinctBy + take built three
                    // lists; one pass, dedupe inline,
                    // stop at five. Same entries.
                    val seen = HashSet<String>()
                    val out = ArrayList<
                        Pair<NewlyAddedEntry, CatalogApp>,
                    >(5)
                    for (entry in state.newlyAddedLog) {
                        val app = byId[entry.appId]
                            ?: continue
                        if (!seen.add(app.id)) continue
                        out.add(entry to app)
                        if (out.size >= 5) break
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
                val homeHealthy = remember(
                    apps, state.installedTick, visibleSections,
                ) {
                    // Perf (v10.16.0): central cache in
                    // StoreState; tab/detail returns no
                    // longer rescan the catalog. Same
                    // five apps, hidden shelf unscanned.
                    state.healthyPicks(visibleSections)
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
                val homeListState = rememberSaveableLazyListState("home-scroll")
                ScrollbarLazyColumn(
                    modifier = SharedFillMaxSize
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    state = homeListState,
                    contentPadding = PageContentPaddingTop16,
                    verticalArrangement = PageSpacedBy10,
                ) {
                    item(key = "freshness") { CatalogFreshness(state) }
                    // 大换新第三波 (v6.91.0): home hero with
                    // real catalog counts and a full-width
                    // search entry; official M3E tokens only,
                    // same look family as the My-page hero.
                    item(key = "home-hero") {
                        // Perf (v9.2.0): counted in the
                        // home bucketing pass; was a
                        // separate full-catalog scan.
                        val externalCount =
                            homeLists.externalCount
                        Card(
                            modifier = SharedFillMaxWidth,
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = appCardColors(MaterialTheme
                                    .colorScheme.primaryContainer, MaterialTheme
                                    .colorScheme.onPrimaryContainer), elevation = appCardElevation(),
                        ) {
                            Column(
                                modifier = SharedPadding20,
                                verticalArrangement =
                                    SpacedBy12,
                            ) {
                                Text(
                                    "图寻开源商店",
                                    style = MaterialTheme.typography
                                        .headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                // Simpler (v7.5.0): one short
                                // line; freshness card above
                                // already carries total +
                                // updated-at + refresh.
                                Text(
                                    "GitHub 与 F-Droid 精选，直连官方渠道。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                )
                                Row(
                                    modifier = SharedFillMaxWidth,
                                    horizontalArrangement =
                                        Arrangement.SpaceBetween,
                                ) {
                                    HomeStat(
                                        "${apps.size - externalCount}",
                                        "店内直装",
                                    )
                                    HomeStat(
                                        "$externalCount", "官方外链",
                                    )
                                    HomeStat(
                                        "${CATEGORIES.size - 1}",
                                        "分类",
                                    )
                                }
                                Button(
                                    colors = appButtonColors(),
                                    onClick = onSearch,
                                    shapes = appButtonShapes(),
                                    modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Icon(
                                        Icons.Filled.Search,
                                        contentDescription = null,
                                    )
                                    Spacer(SharedWidth8)
                                    Text("搜索 App")
                                }
                            }
                        }
                    }
                    // Offline-mode banner (v1.2.0): honest state,
                    // one tap to the switch that turns it off.
                    if (state.offlineMode) {
                        item(key = "offline-banner") {
                            Card(
                                modifier = SharedFillMaxWidth,
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = appCardColors(MaterialTheme.colorScheme.errorContainer), elevation = appCardElevation(),
                            ) {
                                Column(
                                    modifier = SharedPadding16,
                                ) {
                                    Row(
                                        verticalAlignment =
                                            Alignment.CenterVertically,
                                    ) {
                                    Icon(
                                        Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme
                                            .onErrorContainer,
                                    )
                                    Spacer(SharedWidth12)
                                    Column(
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            "离线模式开着",
                                            style = MaterialTheme
                                                .typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onErrorContainer,
                                        )
                                        Text(
                                            "目录不刷新、新下载会被拦下。",
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onErrorContainer,
                                        )
                                    }
                                    }
                                    Spacer(SharedHeight10)
                                    Button(
                                        colors = appButtonColors(),
                                        onClick = {
                                            onQuick(QuickEntry.SETTINGS)
                                        },
                                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                                        contentPadding = SharedButtonContentPadding,
                                    ) { Text("去设置") }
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
                            HomeSection.QUICK_ENTRIES to {
                    // Quick entries row (v1.2.0): widget-style
                    // shortcuts with live counts, horizontally
                    // scrollable so small screens never squeeze.
                    item(key = "quick-entries") {
                        val quickContext =
                            androidx.compose.ui.platform
                                .LocalContext.current
                        val updateCount = remember(
                            apps, state.installedTick,
                            state.ignoredUpdates,
                        ) {
                            // Perf (v10.11.0): central
                            // cache shared with the
                            // bottom-nav badge; same
                            // number, one scan total.
                            state.updateCount()
                        }
                        // Slim (v6.10.0): counted on every
                        // recomposition; remembered on the
                        // downloads map now.
                        val queueActive = remember(state.downloads) {
                            // Perf (v10.33.0): re-entry
                            // cache; same number.
                            queueActiveCached(state.downloads)
                                ?: run {
                            // Perf (v6.65.0): count{}
                            // lambda pass; count directly.
                            var count = 0
                            for (download in
                                state.downloads.values) {
                                if (download is
                                    DownloadState.Downloading ||
                                    download is
                                    DownloadState.Verifying ||
                                    download ==
                                    DownloadState.Queued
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
                        val offlineCount = remember(apps) {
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
                            Triple(
                                Icons.Filled.SystemUpdate,
                                "查更新",
                                if (updateCount > 0) {
                                    "$updateCount 个可更新"
                                } else {
                                    "都是最新"
                                },
                            ) to QuickEntry.UPDATES,
                            Triple(
                                Icons.Filled.Favorite,
                                "我的收藏",
                                "${state.favorites.size} 个",
                            ) to QuickEntry.FAVORITES,
                            Triple(
                                Icons.Filled.Queue,
                                "下载队列",
                                if (queueActive > 0) {
                                    "正在处理 $queueActive 个"
                                } else {
                                    "现在空着"
                                },
                            ) to QuickEntry.QUEUE,
                            Triple(
                                Icons.Filled.Download,
                                "离线安装包",
                                "$offlineCount 个已缓存",
                            ) to QuickEntry.OFFLINE_PACKAGES,
                            Triple(
                                Icons.Filled.CompareArrows,
                                "应用对比",
                                if (state.compareIds.isEmptyDirect()) {
                                    "选两个比一比"
                                } else {
                                    "已选 ${state.compareIds.size} 个"
                                },
                            ) to QuickEntry.COMPARE,
                        )
                        // FlowRow (v2.7.0 audit): quick-entry
                        // cards wrap fully visible instead of
                        // hiding off the right edge.
                        FlowRow(
                            modifier = SharedFillMaxWidth,
                            horizontalArrangement =
                                PageSpacedBy10,
                            verticalArrangement =
                                PageSpacedBy10,
                        ) {
                            for ((entry, target) in entries) {
                                val (icon, label, sub) = entry
                                Card(
                                    onClick = {
                                        Haptics.tick()
                                        onQuick(target)
                                    },
                                    shape = MaterialTheme.shapes
                                        .extraLarge,
                                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow),
                                    modifier = SharedWidthIn104To160, elevation = appCardElevation(),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .then(SharedPadding14),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .then(SharedSize44)
                                                .then(sharedClipModifier(
                                                    MaterialTheme.shapes
                                                        .large))
                                                .then(sharedBackgroundModifier(
                                                    MaterialTheme
                                                        .colorScheme
                                                        .secondaryContainer)),
                                            contentAlignment =
                                                Alignment.Center,
                                        ) {
                                            Icon(
                                                icon,
                                                contentDescription = label,
                                                tint = MaterialTheme
                                                    .colorScheme
                                                    .onSecondaryContainer,
                                            )
                                        }
                                        Spacer(SharedHeight8)
                                        Text(
                                            label,
                                            style = MaterialTheme
                                                .typography.titleMedium,
                                            fontWeight =
                                                FontWeight.Bold,
                                            maxLines = 2,
                                        )
                                        Text(
                                            sub,
                                            style = MaterialTheme
                                                .typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                            Card(
                                onClick = {
                                    Haptics.tick()
                                    pickRandomHome()
                                },
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = SharedWidthIn104To160, elevation = appCardElevation(),
                            ) {
                                Column(
                                    modifier = Modifier.then(SharedPadding14),
                                ) {
                                    Box(
                                        modifier = SharedSize44
                                            .then(sharedClipModifier(
                                                MaterialTheme.shapes.large))
                                            .then(sharedBackgroundModifier(
                                                MaterialTheme.colorScheme
                                                    .secondaryContainer)),
                                        contentAlignment =
                                            Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Filled.Shuffle,
                                            contentDescription = "随便逛逛",
                                            tint = MaterialTheme
                                                .colorScheme
                                                .onSecondaryContainer,
                                        )
                                    }
                                    Spacer(SharedHeight8)
                                    Text(
                                        "随便逛逛",
                                        style = MaterialTheme.typography
                                            .titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                    )
                                    Text(
                                        "随机看一个",
                                        style = MaterialTheme.typography
                                            .bodySmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                        maxLines = 2,
                                    )
                                }
                            }
                        }
                    }
                            },
                            HomeSection.CATEGORY_GRID to {
                    // Category shortcut grid (v0.8.0): two columns,
                    // tap jumps to the category tab pre-selected.
                    val gridCategories = homeGridCategories
                    if (gridCategories.isNotEmptyDirect()) {
                        item(key = "title-category-grid") {
                            SectionTitle("按分类逛")
                        }
                        item(key = "category-grid") {
                            // Perf (v9.2.0): bucket sizes
                            // from the home pass; was a
                            // separate full-catalog scan.
                            val gridCounts =
                                homeLists.categoryCounts
                            Column(
                                verticalArrangement =
                                    PageSpacedBy10,
                            ) {
                                for (pairStart in gridCategories.indices step 2) {
                                    Row(
                                        horizontalArrangement =
                                            PageSpacedBy10,
                                    ) {
                                        for (pairOffset in 0 until 2) {
                                            val cat = gridCategories
                                                .getOrNullDirect(
                                                    pairStart +
                                                        pairOffset,
                                                ) ?: break
                                            val count =
                                                if (cat == "全部") {
                                                    apps.size
                                                } else {
                                                    gridCounts[cat]
                                                        ?: 0
                                                }
                                            Card(
                                                onClick = {
                                                    Haptics.tick()
                                                    onCategory(cat)
                                                },
                                                shape = MaterialTheme.shapes
                                                    .extraLarge,
                                                colors = CardDefaults
                                                    .cardColors(
                                                        containerColor =
                                                            MaterialTheme
                                                                .colorScheme
                                                                .surfaceContainerLow,
                                                    ),
                                                modifier =
                                                    Modifier.weight(1f), elevation = appCardElevation(),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .then(SharedPadding16),
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .then(SharedSize44)
                                                            .then(sharedClipModifier(
                                                                MaterialTheme
                                                                    .shapes
                                                                    .large))
                                                            .then(sharedBackgroundModifier(
                                                                MaterialTheme
                                                                    .colorScheme
                                                                    .secondaryContainer)),
                                                        contentAlignment =
                                                            Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            categoryIcon(cat),
                                                            contentDescription =
                                                                null,
                                                            tint = MaterialTheme
                                                                .colorScheme
                                                                .onSecondaryContainer,
                                                        )
                                                    }
                                                    Spacer(
                                                        SharedHeight8,
                                                    )
                                                    Text(
                                                        cat,
                                                        style = MaterialTheme
                                                            .typography
                                                            .titleMedium,
                                                        fontWeight =
                                                            FontWeight.Bold,
                                                    )
                                                    Text(
                                                        "$count 个 App",
                                                        style = MaterialTheme
                                                            .typography
                                                            .bodyMedium,
                                                        color = MaterialTheme
                                                            .colorScheme
                                                            .onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                        if (pairStart + 1 >= gridCategories.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            HomeSection.FEATURED_CARDS to {
                    // Editorial featured picks first (v1.1.0);
                    // featuredOrTop falls back to top quality on
                    // catalogs that predate the featured flag.
                    val featuredCards = featuredPool
                    if (featuredCards.size >= 2) {
                        item(key = "title-featured-cards") {
                            SectionTitle("精选大卡")
                        }
                        item(key = "featured-cards") {
                            val rowState = rememberLazyListState()
                            ScrollbarLazyRow(
                                state = rowState,
                                flingBehavior = rememberSnapFlingBehavior(
                                    rowState,
                                ),
                                horizontalArrangement =
                                    SpacedBy12,
                                contentPadding = RowContentPadding2,
                                modifier = SharedFillMaxWidth,
                            ) {
                                items(
                                    featuredCards,
                                    key = { "card-" + it.listKey },
                                    contentType = { "card" },
                                ) { app ->
                                    Card(
                                        onClick = { onApp(app) },
                                        shape = MaterialTheme.shapes
                                            .extraLarge,
                                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow),
                                        modifier = SharedWidthIn220To280, elevation = appCardElevation(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .then(SharedPadding18),
                                        ) {
                                            AppIcon(app, size = 64)
                                            Spacer(SharedHeight12)
                                            Text(
                                                app.name,
                                                style = MaterialTheme
                                                    .typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                            )
                                            if (app.intro.isNotBlankDirect()) {
                                                Text(
                                                    app.intro,
                                                    style = MaterialTheme
                                                        .typography
                                                        .bodyMedium,
                                                    color = MaterialTheme
                                                        .colorScheme
                                                        .onSurfaceVariant,
                                                    maxLines = 2,
                                                    overflow =
                                                        TextOverflow
                                                            .Ellipsis,
                                                )
                                            }
                                            Spacer(SharedHeight8)
                                            Text(
                                                text = listOfNotNull(
                                                    if (app.featured) {
                                                        "编辑精选"
                                                    } else {
                                                        null
                                                    },
                                                    app.stars?.letDirect {
                                                        "★ " +
                                                            formatStars(it)
                                                    },
                                                    formatSize(app.apkSize),
                                                ).joinDirect(" · "),
                                                style = MaterialTheme
                                                    .typography.labelMedium,
                                                color = MaterialTheme
                                                    .colorScheme.primary,
                                                fontWeight =
                                                    FontWeight.SemiBold,
                                                maxLines = 2,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            HomeSection.NEWLY_ADDED to {
                    val newlyAdded = homeNewlyAdded
                    if (newlyAdded.isNotEmptyDirect()) {
                        item(key = "title-newly") {
                            SectionTitle("新收录")
                        }
                        items(
                            newlyAdded,
                            key = { "new-" + it.second.listKey },
                            contentType = { "app" },
                        ) { (entry, app) ->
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
                                    text = "新收录于 " +
                                        com.tuxunopen.android.data
                                            .formatDateTime(
                                                entry.timeMillis,
                                            ),
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                        }
                    }
                            },
                            HomeSection.TODAY_PICK to {
                    if (featuredPool.isNotEmptyDirect()) {
                        val day = (System.currentTimeMillis() / 86_400_000L)
                            .toInt()
                        val featured = featuredPool[
                            ((day % featuredPool.size) + featuredPool.size) %
                                featuredPool.size
                        ]
                        item(key = "featured") {
                            Card(
                                onClick = { onApp(featured) },
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = appCardColors(MaterialTheme.colorScheme.primaryContainer),
                                modifier = SharedFillMaxWidth, elevation = appCardElevation(),
                            ) {
                                Row(
                                    modifier = SharedPadding18,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIcon(featured, size = 72)
                                    Spacer(SharedWidth14)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "今日推荐",
                                            style = MaterialTheme.typography
                                                .labelLarge,
                                            color = MaterialTheme.colorScheme
                                                .onPrimaryContainer,
                                        )
                                        Text(
                                            featured.name,
                                            style = MaterialTheme.typography
                                                .headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme
                                                .onPrimaryContainer,
                                            maxLines = 2,
                                            overflow =
                                                TextOverflow.Ellipsis,
                                        )
                                        if (featured.intro
                                                .isNotBlankDirect()
                                        ) {
                                            Text(
                                                featured.intro,
                                                style = MaterialTheme
                                                    .typography.bodyMedium,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onPrimaryContainer,
                                                maxLines = 3,
                                                overflow =
                                                    TextOverflow
                                                        .Ellipsis,
                                            )
                                        }
                                        if (featured.stars != null) {
                                            Text(
                                                "★ " + formatStars(
                                                    featured.stars,
                                                ),
                                                style = MaterialTheme
                                                    .typography.bodySmall,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onPrimaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                            },
                            HomeSection.RECENTLY_VIEWED to {
                    val recentViewed = homeRecentViewed
                    if (recentViewed.isNotEmptyDirect()) {
                        item(key = "title-viewed") {
                            Row(
                                modifier = SharedFillMaxWidth,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SectionTitle("最近看过")
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = { state.clearRecentlyViewed() },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColors(),
                                ) { Text("清空") }
                            }
                        }
                        items(recentViewed, key = { "viewed-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.CURATED to {
                    val curatedTop = homeCuratedTop
                    if (curatedTop.isNotEmptyDirect()) {
                        item(key = "title-curated") {
                            SectionTitle("精选推荐")
                        }
                        items(curatedTop, key = { "cur-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.EXTERNAL to {
                    val externalApps = homeExternal
                    if (externalApps.isNotEmptyDirect()) {
                        item(key = "title-external") {
                            SectionTitle("官方外链专区")
                        }
                        items(externalApps, key = { "ext-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.RANDOM_PICK to {
                    item(key = "random-pick") {
                        androidx.compose.material3.OutlinedButton(
                            onClick = pickRandomHome,
                            shapes = appButtonShapes(),
                            modifier = SharedFillMaxWidthHeightInMin52, border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                "随便逛逛：从 " + apps.size +
                                    " 个里随机看一个，不连着重复",
                            )
                        }
                    }
                            },
                            HomeSection.AUTO_NEW to {
                    val newAuto = homeNewAuto
                    if (newAuto.isNotEmptyDirect()) {
                        item(key = "title-auto") {
                            SectionTitle("自动发现新货")
                        }
                        items(newAuto, key = { "auto-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.SCREENSHOT_RICH to {
                        // Screenshot-rich (v3.2.0): one shared
                        // isScreenshotRich rule (>=3 official
                        // shots) for home/category/search/
                        // updates/detail.
                        val shotRich = homeShotRich
                        if (shotRich.isNotEmptyDirect()) {
                            item(key = "title-shot-rich") {
                                SectionTitle("截图齐全精选")
                            }
                            items(
                                shotRich,
                                key = { "shotrich-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.DESCRIPTION_RICH to {
                        // Description-rich (v3.3.0): one shared
                        // isDescriptionRich rule (intro >=60
                        // chars) for home/category/search/
                        // updates/detail.
                        val descRich = homeDescRich
                        if (descRich.isNotEmptyDirect()) {
                            item(key = "title-desc-rich") {
                                SectionTitle("介绍清楚精选")
                            }
                            items(
                                descRich,
                                key = { "desrich-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.PROFILE_COMPLETE to {
                        // Profile-complete (v3.3.0): one shared
                        // isProfileComplete rule (icon + shot +
                        // known license + intro) for home/
                        // category/search/updates/detail.
                        val profileComplete = homeProfileComplete
                        if (profileComplete.isNotEmptyDirect()) {
                            item(key = "title-profile-complete") {
                                SectionTitle("资料齐全精选")
                            }
                            items(
                                profileComplete,
                                key = { "profile-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.HEALTHY_PICKS to {
                        // Healthy picks (v2.5.0): high catalog
                        // health + quality, not installed yet, so
                        // the row is always something new to try.
                        val healthy = homeHealthy
                        if (healthy.isNotEmptyDirect()) {
                            item(key = "title-healthy") {
                                SectionTitle("状态健康精选")
                            }
                            items(
                                healthy,
                                key = { "healthy-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.ACTIVE_PICKS to {
                        // Active picks (v2.6.0): catalog activity
                        // score (recent release + stars + quality,
                        // stale penalized) top five, wrapping rows
                        // like every other home section.
                        val active = homeActive
                        if (active.isNotEmptyDirect()) {
                            item(key = "title-active") {
                                SectionTitle("维护活跃精选")
                            }
                            items(
                                active,
                                key = { "active-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.FRESH_WEEK to {
                        // Fresh this week (v2.7.0): releases
                        // from the last 7 days, newest first;
                        // hidden entirely when none qualify.
                        val fresh = homeFresh
                        if (fresh.isNotEmptyDirect()) {
                            item(key = "title-fresh-week") {
                                SectionTitle("本周新版")
                            }
                            items(
                                fresh,
                                key = { "freshweek-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.PERMISSION_LIGHT to {
                        // Permission-light picks (v2.8.0):
                        // recorded permissions <=12 and none
                        // high-risk; unknown never qualifies.
                        val light = homeLight
                        if (light.isNotEmptyDirect()) {
                            item(key = "title-permission-light") {
                                SectionTitle("权限克制精选")
                            }
                            items(
                                light,
                                key = { "permlight-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.PERMISSIVE_PICKS to {
                        // Permissive-license picks (v2.9.0):
                        // MIT/Apache/BSD family only; unknown
                        // licenses never qualify.
                        val permissive = homePermissive
                        if (permissive.isNotEmptyDirect()) {
                            item(key = "title-permissive-picks") {
                                SectionTitle("许可证宽松精选")
                            }
                            items(
                                permissive,
                                key = { "permissive-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.SMALL_APPS to {
                        // Small apps (v3.0.0): one shared
                        // isSmallApp rule everywhere; unknown
                        // size / external never qualifies.
                        val smallApps = homeSmallApps
                        if (smallApps.isNotEmptyDirect()) {
                            item(key = "title-small") {
                                SectionTitle("轻量小应用")
                            }
                            items(
                                smallApps,
                                key = { "small-" + it.listKey },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                            }
                        }
                            },
                            HomeSection.RECENTLY_UPDATED to {
                    val recent = homeRecent
                    if (recent.isNotEmptyDirect()) {
                        item(key = "title-recent") { SectionTitle("最近更新") }
                        items(recent, key = { "recent-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.POPULAR to {
                    // Popular (v3.1.0): one shared isPopularApp
                    // rule (>=10k recorded stars) everywhere;
                    // unknown stars never qualifies.
                    val popular = homePopular
                    if (popular.isNotEmptyDirect()) {
                        item(key = "title-popular") { SectionTitle("大家都在用") }
                        items(popular, key = { "pop-" + it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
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
                        }
                    }
                            },
                            HomeSection.CATEGORY_LISTS to {
                    for ((category, group) in homeCategoryGroups) {
                        item(key = "title-$category") { SectionTitle(category) }
                        val shownCatGroup =
                            if (category in expandedHomeCats) {
                                group
                            } else {
                                group.takeCachedDirect(5)
                            }
                        items(shownCatGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(app) },
                                installed = state.installed(app),
                                download = state.downloads[app.id] ?: DownloadState.Idle,
                                onClick = { onApp(app) },
                                onDownload = { state.download(app) },
                                onInstall = { state.install(app) },
                                onOpen = { state.open(app) },
                                onCancel = { state.cancelDownload(app) },
                            )
                        }
                        if (group.size > 5) {
                            item(key = "cat-expand-$category") {
                                TextButton(
                                    colors = appTextButtonColors(),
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
                                        Haptics.tick()
                                    },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                ) {
                                    Text(
                                        if (category in
                                            expandedHomeCats
                                        ) {
                                            "收起，只看前五个"
                                        } else {
                                            "展开全部 " +
                                                group.size + " 个"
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
                        item(key = "home-sections-empty") {
                            EmptyState(
                                icon = Icons.Filled.Tune,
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
                    item(key = "smart-recommend") {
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
    var selected by rememberSaveable {
        mutableStateOf(
            initialCategory?.takeIfDirect { it.isNotBlankDirect() }
                ?: CATEGORIES.firstDirect(),
        )
    }
    // Home shortcut grid jump: honor a changed target even if this
    // screen was already composed once.
    androidx.compose.runtime.LaunchedEffect(initialCategory) {
        if (!initialCategory.isNullOrBlankDirect()) {
            selected = initialCategory
        }
    }
    // Fix (v6.94.0): saveable per-category scroll;
    // detail back / tab switch no longer jumps top.
    val catListState = rememberSaveableLazyListState("cat-scroll-" + selected)
    val catTopVisible = rememberTopBarVisible(catListState)
    // Perf (v9.5.0): the chip counts used to be
    // remembered inside the auto-hiding
    // AnimatedVisibility below; hiding the bar
    // disposed that composition and showing it
    // again recounted all 2919 apps. Hoisted
    // out, they live as long as the page does.
    // Chip order and counts unchanged.
    val categoryCounts = remember(state.apps) {
        // Perf (v10.11.0): central cache shared
        // with search + category overview.
        state.categoryCounts()
    }
    val orderedCategories = remember(categoryCounts) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the count table identity; same chip order.
        orderedCatsCached(categoryCounts) ?: run {
        val pairs = ArrayList<Pair<String, Int>>()
        for (category in orderedCategories(
            categoryCounts, true,
        )) {
            pairs.add(
                category to
                    (categoryCounts[category] ?: 0),
            )
        }
        pairs.sortByIntDescendingDirect { it.second }
        val out = ArrayList<String>(pairs.size)
        for (pair in pairs) out.add(pair.first)
        orderedCatsStore(categoryCounts, out)
        out
        }
    }
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(
            colors = appTopAppBarColors(),
            title = { Text("分类", fontWeight = FontWeight.Bold) },
            windowInsets = appTopAppBarWindowInsets(),
        )
        // FlowRow (v2.3.0): all categories visible, wrapping
        // instead of hiding off the right edge.
        AnimatedVisibility(
            visible = catTopVisible,
            enter = SharedExpandFadeEnter,
            exit = SharedShrinkFadeExit,
        ) {
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V8),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (category in orderedCategories) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = selected == category,
                    onClick = {
                        selected = category
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "$category " +
                                (categoryCounts[category] ?: 0),
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, selected == category),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        }
        // v6.19.0: sort row + 13 sub-filters deleted (user
        // feedback); category chips are the only filter.
        AnimatedContent(targetState = selected, label = "category", transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null }) { category ->
            // Slim (v5.3.0): filter+sort+pin used to re-run over
            // the whole catalog on every recomposition; cache it.
            // Slim (v6.22.0): dead sort/sub-filter state
            // from before v6.19.0 deleted; fixed curated
            // first + catalog order, same list as before.
            // State restore (v7.3.0): expanded-all
            // survives detail back / tab switch,
            // per category.
            var showAllCat by rememberSaveable(category) {
                mutableStateOf(false)
            }
            // Perf (v10.12.0): central per-category
            // cache; switching chips away and back
            // used to rebuild (and for 全部 re-sort)
            // the whole list. Same apps, same order.
            val group = state.categoryGroup(category)
            // Perf (v6.37.0): take(20) copied on every
            // recomposition (download ticks included).
            val shownGroup = remember(group, showAllCat) {
                if (showAllCat) group else group.takeCachedDirect(20)
            }
            // Slim (v5.8.0): featured sort cached on the
            // group instead of re-sorting on every
            // recomposition (download ticks included).
            val featured =
                state.categoryFeaturedApps(category)
            if (group.isEmptyDirect()) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = "这个分类暂时是空的",
                    subtitle = "目录刷新后如果有新 App，" +
                        "会出现在这里。",
                    actionLabel = "刷新目录",
                    onAction = { state.refresh() },
                )
            } else {
                ScrollbarLazyColumn(
                    modifier = SharedFillMaxSize,
                    state = catListState,
                    contentPadding = PageContentPadding,
                    verticalArrangement = PageSpacedBy10,
                ) {
                    item(key = "category-header-" + category) {
                        CategoryHeaderStats(
                            state, category, group, onOpenDepth,
                            onApp,
                        )
                    }
                    if (featured.isNotEmptyDirect()) {
                        item(key = "category-featured-" + category) {
                            CategoryFeaturedRow(
                                state = state,
                                apps = featured,
                                onApp = onApp,
                            )
                        }
                    }
                    items(shownGroup, key = { it.listKey }, contentType = { "app" }) { app ->
                        AppRow(
                            modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                            app = app,
                            pinned = app.origin == "curated",
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(app) },
                            installed = state.installed(app),
                            download = state.downloads[app.id] ?: DownloadState.Idle,
                            onClick = { onApp(app) },
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
                        )
                    }
                    if (group.size > 20) {
                        item(key = "category-expand-" + category) {
                            TextButton(
                                colors = appTextButtonColors(),
                                onClick = {
                                    showAllCat = !showAllCat
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Text(
                                    if (showAllCat) {
                                        "收起，只看前二十个"
                                    } else {
                                        "展开全部 " +
                                            group.size + " 个"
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
    val top = ArrayList<CatalogApp>(8)
    for (app in apps) {
        var pos = top.size
        while (pos > 0 &&
            comparator.compare(app, top[pos - 1]) < 0
        ) {
            pos--
        }
        if (pos < 8) {
            top.add(pos, app)
            if (top.size > 8) {
                top.removeAtDirect(top.lastIndex)
            }
        }
    }
    return top
}

/** Category header stats (v0.9.0): counts, installed/update state
 *  on this device, average size, freshest app — all real numbers. */
@Composable
private fun CategoryStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value,
            style = sharedTextStyle(5, FontWeight.Bold),
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
    var lastCatRandomId by rememberSaveable(category) {
        mutableStateOf<String?>(null)
    }
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Slim (v6.5.0): two uncached counts called installed()
    // twice per app on every recompose; one remembered pass
    // now, same numbers.
    // Simpler (v7.6.0): one pass also counts in-store
    // apps; header title + chip already show the total,
    // so the old 收录 stat only repeated it.
    val headerCounts = remember(
        group, state.installedTick, state.ignoredUpdates,
    ) {
        // Perf (v10.28.0): re-entry cache keyed by
        // group identity + tick + ignored set;
        // same three numbers.
        headerCountsCached(state, group) ?: run {
        var installed = 0
        var updates = 0
        var inStore = 0
        for (app in group) {
            if (!app.isExternal) inStore++
            val info = state.installed(app) ?: continue
            installed++
            if (hasUpdate(app, info) &&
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
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding18) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = SharedSize48
                        .then(sharedClipModifier(MaterialTheme.shapes.large))
                        .then(sharedBackgroundModifier(
                            MaterialTheme.colorScheme
                                .surfaceContainerLowest)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        categoryIcon(category),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme
                            .onPrimaryContainer,
                        modifier = SharedSize28,
                    )
                }
                Spacer(SharedWidth14)
                Text(
                    category + " · " + group.size + " 个 App",
                    style = sharedTextStyle(2, FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(SharedHeight14)
            Row(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CategoryStat(
                    "" + inStoreCount, "店内直装",
                )
                CategoryStat(
                    "" + installedCount, "你已装",
                )
                CategoryStat(
                    "" + updateCount, "有新版",
                )
            }
            FlowRow(
                horizontalArrangement =
                    SpacedBy8,
                verticalArrangement =
                    SpacedBy4,
            ) {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        Haptics.tick()
                        onOpenDepth(category)
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("趋势 / 活跃榜 / 质量榜") }
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        Haptics.tick()
                        val picked = group
                            .randomAvoidingDirect(
                                lastCatRandomId,
                            ) { it.id }
                        if (picked != null) {
                            lastCatRandomId = picked.id
                            onApp(picked)
                        }
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = null,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text(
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
        SectionTitle("本分类精选")
        ScrollbarLazyRow(
            horizontalArrangement = SpacedBy12,
            contentPadding = RowContentPadding2,
            modifier = SharedFillMaxWidth,
        ) {
            items(apps, key = { "cat-card-" + it.listKey }, contentType = { "app" }) { app ->
                Card(
                    onClick = { onApp(app) },
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer),
                    modifier = SharedWidthIn220To280, elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding16) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app, size = 56)
                            Spacer(SharedWidth12)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    app.author,
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(SharedHeight10)
                        Text(
                            app.intro,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(SharedHeight8)
                        Text(
                            app.versionName + " · " +
                                formatSize(app.apkSize) +
                                (app.stars?.letDirect {
                                    " · ★ " + formatStars(it)
                                } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight12)
                        InstallButton(
                            app = app,
                            installed = state.installed(app),
                            download = state.downloads[app.id]
                                ?: DownloadState.Idle,
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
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
    var query by rememberSaveableEmptyStringState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var history by remember {
        mutableStateOf(
            com.tuxunopen.android.data.SearchHistoryStore.load(context),
        )
    }
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(
            colors = appTopAppBarColors(),
            title = { Text("搜索", fontWeight = FontWeight.Bold) },
            windowInsets = appTopAppBarWindowInsets(),
        )
        OutlinedTextField(
            colors = appOutlinedTextFieldColors(),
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
            modifier = SharedFillMaxWidth.then(SharedPaddingH16V8),
            placeholder = { Text("名称、作者或包名") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmptyDirect()) {
                {
                    IconButton(colors = appIconButtonColors(), onClick = { query = "" }, shapes = appIconButtonShapes()) {
                        Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
        )
        if (query.isEmptyDirect() && history.isNotEmptyDirect()) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V4),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                Text(
                    "最近搜过",
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
                for (h in history) {
                    InputChip(
                        colors = appInputChipColors(),
                        selected = false,
                        onClick = { query = h },
                        label = { Text(h) },
                        trailingIcon = {
                            IconButton(
                                colors = appIconButtonColors(),
                                onClick = {
                                    history = com.tuxunopen.android.data
                                        .SearchHistoryStore.remove(context, h)
                                },
                                modifier = SharedSize24,
                                shapes = appIconButtonShapes(),
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "删掉搜索记录 " + h,
                                    modifier = SharedSize16,
                                )
                            }
                        }, elevation = appInputChipElevation(), border = appInputChipBorder(true, false),
                        shapes = appInputChipShapes(),
                    )
                }
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = false,
                    onClick = {
                        com.tuxunopen.android.data.SearchHistoryStore.clear(context)
                        history = emptyListDirect()
                    },
                    label = { Text("清空") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        if (query.isEmptyDirect()) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V4),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                Text(
                    "热门",
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
                for (kw in HOT_KEYWORDS) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = false,
                        onClick = { query = kw },
                        label = { Text(kw) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                        shapes = appFilterChipShapes(),
                    )
                }
            }
        }
        val searchListState = rememberSaveableLazyListState("search-scroll")
        val searchTopVisible =
            rememberTopBarVisible(searchListState)
        // Slim (v6.22.0): the toggle/bucket/license/
        // source/author filters deleted in v6.19.0 left
        // dead state and dead logic behind; keyword +
        // category is the whole search now.
        // State restore (v7.9.0): query already
        // saveable; the picked category now survives
        // tab switches and process restore too.
        var categoryFilter by rememberSaveable {
            mutableStateOf<String?>(null)
        }
        var showSaveSearch by rememberFalseState()
        var saveSearchName by rememberEmptyStringState()
        var saveSearchPinned by rememberFalseState()
        var saveSearchError by remember {
            mutableStateOf<String?>(null)
        }
        var showSavedManager by rememberFalseState()
        var savedFeedback by remember {
            mutableStateOf<String?>(null)
        }
        val anyFilter = categoryFilter != null
        fun applySavedSearch(saved: SavedSearch) {
            query = saved.query
            categoryFilter = saved.category
            state.markSavedSearchUsed(saved.id)
            savedFeedback = "已套用保存的搜索「${saved.name}」：" +
                saved.summary() + "。"
            Haptics.tick()
        }
        val conditionMeaningful = query.isNotBlankDirect() || anyFilter
        AnimatedVisibility(
            visible = searchTopVisible &&
                (state.savedSearches.isNotEmptyDirect() ||
                    conditionMeaningful),
            enter = SharedExpandFadeEnter,
            exit = SharedShrinkFadeExit,
        ) {
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V2),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            Text(
                    "保存的搜索",
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
            for (saved in state.savedSearches) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = false,
                    onClick = { applySavedSearch(saved) },
                    label = { Text(saved.name) },
                    leadingIcon = if (saved.pinned) {
                        {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "已置顶",
                                modifier = SharedSize16,
                            )
                        }
                    } else {
                        null
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                    shapes = appFilterChipShapes(),
                )
            }
            FilterChip(
                colors = appFilterChipColors(),
                selected = false,
                onClick = {
                    saveSearchName = ""
                    saveSearchPinned = false
                    saveSearchError = null
                    showSaveSearch = true
                },
                enabled = conditionMeaningful,
                label = { Text("保存当前条件") },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Bookmark,
                        contentDescription = null,
                        modifier = SharedSize16,
                    )
                }, elevation = appFilterChipElevation(), border = appFilterChipBorder(conditionMeaningful, false),
                shapes = appFilterChipShapes(),
            )
            if (state.savedSearches.isNotEmptyDirect()) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = false,
                    onClick = { showSavedManager = true },
                    label = { Text("管理") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        }
        AnimatedVisibility(
visible = savedFeedback != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
            Text(
                savedFeedback ?: "",
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.then(SharedPaddingH16V2),
            )
        }
        if (showSaveSearch) {
            AlertDialog(
                onDismissRequest = { showSaveSearch = false },
                title = { Text("保存当前搜索条件") },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                    ) {
                        Text(
                            "会保存关键词和分类，下次点一下" +
                                "就套用。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight10)
                        OutlinedTextField(
                            colors = appOutlinedTextFieldColors(),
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
                                Text("起个名字，留空自动按条件生成")
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = SharedFillMaxWidth,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = SharedPaddingTop8,
                        ) {
                            Checkbox(
                                colors = appCheckboxColors(),
                                checked = saveSearchPinned,
                                onCheckedChange = {
                                    saveSearchPinned = it
                                },
                            )
                            Text(
                                "置顶（常用筛选排在最前面）",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                            )
                        }
                        AnimatedVisibility(

                            visible = saveSearchError != null,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                            Text(
                                saveSearchError ?: "",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            try {
                                val saved = state.saveSearchCondition(
                                    name = saveSearchName,
                                    query = query,
                                    filter = CatalogSearchFilter(),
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
                                saveSearchError = e.message
                            }
                        },
                        shapes = appButtonShapes(), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("保存") }
                },
                dismissButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { showSaveSearch = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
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
        if (showSavedManager) {
            AlertDialog(
                onDismissRequest = { showSavedManager = false },
                title = { Text("管理保存的搜索") },
                text = {
                    Column(
                        modifier = Modifier.verticalScrollWithScrollbar(),
                        verticalArrangement =
                            PageSpacedBy10,
                    ) {
                        if (state.savedSearches.isEmptyDirect()) {
                            Text(
                                "还没有保存的搜索。选好筛选后点" +
                                    "「保存当前条件」就能存下来。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                            )
                        }
                        for (saved in state.savedSearches) {
                            Column {
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    if (saved.pinned) {
                                        Icon(
                                            Icons.Filled.PushPin,
                                            contentDescription = "已置顶",
                                            tint = MaterialTheme
                                                .colorScheme.primary,
                                            modifier = Modifier
                                                .then(SharedSize16),
                                        )
                                        Spacer(SharedWidth6)
                                    }
                                    Text(
                                        saved.name,
                                        style = MaterialTheme
                                            .typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Text(
                                    saved.summary() +
                                        if (saved.useCount > 0) {
                                            " · 用过 ${saved.useCount} 次"
                                        } else {
                                            ""
                                        },
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                                FlowRow(
                                    horizontalArrangement =
                                        SpacedBy8,
                                    verticalArrangement =
                                        SpacedBy8,
                                ) {
                                    TextButton(colors = appTextButtonColors(), onClick = {
                                        applySavedSearch(saved)
                                        showSavedManager = false
                                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("套用") }
                                    TextButton(colors = appTextButtonColors(), onClick = {
                                        state.toggleSavedSearchPin(
                                            saved.id,
                                        )
                                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                                        Text(
                                            if (saved.pinned) {
                                                "取消置顶"
                                            } else {
                                                "置顶"
                                            },
                                        )
                                    }
                                    TextButton(colors = appTextButtonColors(), onClick = {
                                        state.deleteSavedSearch(
                                            saved.id,
                                        )
                                        savedFeedback =
                                            "已删除保存的搜索" +
                                                "「${saved.name}」。"
                                    }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("删除") }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(colors = appTextButtonColors(), onClick = { showSavedManager = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                        Text("完成")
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
        // v6.19.0: every toggle/bucket/license/source filter
        // deleted (user feedback); category chips are the only
        // filter left, auto-hiding on scroll down.
        // Perf (v9.5.0): chip counts hoisted out of
        // the auto-hiding AnimatedVisibility, same
        // as the category page; hiding the bar no
        // longer throws the count away and recounts
        // all 2919 apps on the way back up. Chip
        // order and counts unchanged.
        val searchCatCounts = remember(state.apps) {
            // Perf (v10.11.0): central cache, same
            // counts and chip order.
            state.categoryCounts()
        }
        val searchCategories =
            remember(searchCatCounts) {
                orderedCategories(searchCatCounts, true)
            }
        AnimatedVisibility(
            visible = searchTopVisible,
            enter = SharedExpandFadeEnter,
            exit = SharedShrinkFadeExit,
        ) {
        FlowRow(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V2),
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (cat in searchCategories) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = categoryFilter == cat,
                    onClick = {
                        categoryFilter =
                            if (categoryFilter == cat) null else cat
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            cat + " " +
                                (searchCatCounts[cat] ?: 0),
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, categoryFilter == cat),
                    shapes = appFilterChipShapes(),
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
        val results = remember(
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
        var showAllResults by rememberSaveable(
            query, categoryFilter,
        ) {
            mutableStateOf(false)
        }
        // Perf (v6.37.0): take(30) copied on every
        // recomposition; cache it on its inputs.
        val shownResults = remember(results, showAllResults) {
            if (showAllResults) {
                results
            } else {
                // Perf (v10.33.0): re-entry cache
                // keyed by the results identity;
                // same first 30, same order.
                shownResultsCached(results) ?: run {
                // Perf (v6.63.0): take copied; cap-stop.
                val out = ArrayList<CatalogApp>(30)
                for (app in results) {
                    if (out.size >= 30) break
                    out.add(app)
                }
                shownResultsStore(results, out)
                out
                }
            }
        }
        // "Did you mean" for typo'd queries with no/weak hits.
        val suggestions = remember(results, query, state.apps) {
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
        Text(
            "找到 ${results.size} 个" +
                (categoryFilter?.letDirect { "（分类：$it）" } ?: ""),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = SharedPaddingH16V2,
        )
        if (suggestions.isNotEmptyDirect()) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V4),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                Text(
                    "你是不是想搜",
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
                for (suggestion in suggestions) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = false,
                        onClick = {
                            query = suggestion.name
                            Haptics.tick()
                        },
                        label = { Text(suggestion.name) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                        shapes = appFilterChipShapes(),
                    )
                }
            }
        }
        AnimatedContent(
            targetState = results.isEmptyDirect(),
            label = "search-results",
        transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
        ) { empty ->
        if (empty) {
            // No-result rescue (v2.4.0): never a dead end — clear
            // filters in one tap, hot words, and the most-starred
            // apps to keep browsing. Whole column scrolls.
            Column(
                modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbar()
                    .then(SharedPaddingH16V12),
                verticalArrangement = PageSpacedBy10,
            ) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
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
                            Haptics.tick()
                        }
                    } else {
                        null
                    },
                )
                Text(
                    "热门搜索",
                    style = sharedTextStyle(0, FontWeight.Bold),
                )
                FlowRow(
                    horizontalArrangement = SpacedBy8,
                    verticalArrangement = SpacedBy8,
                ) {
                    for (kw in HOT_KEYWORDS) {
                        FilterChip(
                            colors = appFilterChipColors(),
                            selected = false,
                            onClick = {
                                query = kw
                                Haptics.tick()
                            },
                            label = { Text(kw) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                            shapes = appFilterChipShapes(),
                        )
                    }
                }
                Text(
                    "大家都在用",
                    style = sharedTextStyle(0, FontWeight.Bold),
                )
                // Perf (v10.12.0): central top-five
                // cache; the search page rescanned the
                // whole catalog on every entry. Same
                // five, same order.
                val popular = state.popularApps()
                for (app in popular) {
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
                }
                Spacer(SharedHeight24)
            }
        } else {
            ScrollbarLazyColumn(
                modifier = SharedFillMaxSize,
                state = searchListState,
                contentPadding = PageContentPadding,
                verticalArrangement = PageSpacedBy10,
            ) {
                items(shownResults, key = { it.listKey }, contentType = { "app" }) { app ->
                    AppRow(
                        modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                        app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(app) },
                        installed = state.installed(app),
                        download = state.downloads[app.id] ?: DownloadState.Idle,
                        onClick = {
                            history = com.tuxunopen.android.data
                                .SearchHistoryStore.add(context, query)
                            onApp(app)
                        },
                        onDownload = { state.download(app) },
                        onInstall = { state.install(app) },
                        onOpen = { state.open(app) },
                        onCancel = { state.cancelDownload(app) },
                    )
                }
                if (results.size > 30) {
                    item(key = "search-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllResults = !showAllResults
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllResults) {
                                    "收起，只看前三十个"
                                } else {
                                    "展开全部 " +
                                        results.size + " 个"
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
        ArrayList<Pair<String, DownloadState.Downloading>>(
            state.downloads.size,
        )
    val queuedIds = ArrayList<String>(state.downloads.size)
    var verifying = 0
    var ready = 0
    var doneBytes = 0L
    var downloadingTotalBytes = 0L
    var speed = 0L
    for ((id, download) in state.downloads) {
        when (download) {
            is DownloadState.Downloading -> {
                downloading.add(id to download)
                doneBytes += download.doneBytes
                downloadingTotalBytes += maxDirect(
                    download.totalBytes, download.doneBytes,
                )
                speed += download.bytesPerSecond
            }
            DownloadState.Queued -> queuedIds.add(id)
            DownloadState.Verifying -> verifying++
            is DownloadState.ReadyToInstall -> ready++
            else -> Unit
        }
    }
    val queuedBytes = remember(state.apps, queuedIds) {
        if (queuedIds.isEmptyDirect()) {
            0L
        } else {
            // Perf (v10.14.0): central id index
            // instead of scanning the catalog for
            // the queued few; catalog ids are
            // deduped at parse and a missing id
            // still counts 0. Same total.
            val byId = state.appsById()
            val seen = HashSet<String>()
            var total = 0L
            for (id in queuedIds) {
                if (!seen.add(id)) continue
                val app = byId[id] ?: continue
                total += app.apkSize
            }
            total
        }
    }
    val active = downloading.size + queuedIds.size + verifying
    if (active == 0 && ready == 0) return
    val totalBytes = downloadingTotalBytes + queuedBytes
    val fraction = if (totalBytes > 0) {
        (doneBytes.toFloat() / totalBytes).coerceInDirect(0f, 1f)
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
        it.second.note ?: if (it.second.attempt > 1) {
            "有下载在重试（第 ${it.second.attempt} 次）…"
        } else {
            null
        }
    }
    Card(
        modifier = SharedFillMaxWidth
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding18) {
            // Modern (v7.1.0): pause/cancel used to sit
            // beside the title column and squeeze it on
            // narrow screens; they now wrap in a FlowRow
            // under the texts. Same actions and words.
            Text(
                text = when {
                    active > 0 ->
                        "正在批量更新：下载中 ${downloading.size} 个" +
                            if (queuedIds.isNotEmptyDirect()) {
                                "，排队 ${queuedIds.size} 个"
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
                style = sharedTextStyle(2, FontWeight.Bold),
                color = MaterialTheme.colorScheme
                    .onPrimaryContainer,
            )
            Text(
                text = "已下 " + formatSize(doneBytes) +
                    " / 共 " + formatSize(totalBytes) +
                    if (speed > 0) {
                        " · " + formatSize(speed) + "/s"
                    } else {
                        ""
                    } +
                    " · " + etaText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme
                    .onPrimaryContainer,
            )
            if (retryNote != null) {
                Text(
                    text = retryNote,
                    style = sharedTextStyle(1, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme
                        .onPrimaryContainer,
                )
            }
            if (downloading.isNotEmptyDirect() ||
                queuedIds.isNotEmptyDirect() || active > 0
            ) {
                FlowRow(
                    horizontalArrangement =
                        SpacedBy8,
                    verticalArrangement =
                        SpacedBy4,
                    modifier = SharedFillMaxWidth,
                ) {
                    if (downloading.isNotEmptyDirect() ||
                        queuedIds.isNotEmptyDirect()
                    ) {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                if (state.pausedAll) {
                                    state.resumePausedDownloads()
                                } else {
                                    state.pauseAllDownloads()
                                }
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                            colors = appTextButtonColors(),
                        ) {
                            Icon(
                                if (state.pausedAll) {
                                    Icons.Filled.PlayArrow
                                } else {
                                    Icons.Filled.Pause
                                },
                                contentDescription = null,
                                modifier = SharedSize18,
                            )
                            Text(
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
                                val ids = HashSet<String>()
                                for (item in downloading) {
                                    ids.add(item.first)
                                }
                                ids.addAll(queuedIds)
                                val byId = state.appsById()
                                val index = state.appsIndex()
                                val targets =
                                    ArrayList<CatalogApp>()
                                for (id in ids) {
                                    val app = byId[id]
                                    if (app != null) {
                                        targets.add(app)
                                    }
                                }
                                targets.sortWithDirect(
                                    compareBy {
                                        index[it.id]
                                            ?: Int.MAX_VALUE
                                    },
                                )
                                for (app in targets) {
                                    state.cancelDownload(app)
                                }
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                            colors = appTextButtonColors(),
                        ) { Text("全部取消") }
                    }
                }
            }
            Spacer(SharedHeight10)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = SharedFillMaxWidth.height(10.dp)
                    .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
                    color = appLinearProgressColor(),
                    trackColor = appLinearProgressTrackColor(),
                    strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                    gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
            )
            Text(
                text = "总进度 ${(fraction * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(top = 6.dp),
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
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(
            colors = appTopAppBarColors(),
            title = { Text("更新", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(colors = appIconButtonColors(), onClick = {
                    state.refreshInstalled()
                    state.refresh()
                }, shapes = appIconButtonShapes()) {
                    Icon(Icons.Filled.Refresh, contentDescription = "重新检测")
                }
            },
            windowInsets = appTopAppBarWindowInsets(),
        )
        // Reading installedTick makes this recompose after installs.
        @Suppress("UNUSED_EXPRESSION")
        state.installedTick
        // Perf (v10.14.0): central partition cache;
        // entering the updates tab re-swept
        // installed() over the whole catalog every
        // time. Same four lists, catalog order.
        val updateLists = state.updatesPartition()
        val installedApps = updateLists[0]
        val updates = updateLists[1]
        val ignored = updateLists[2]
        val upToDate = updateLists[3]
        var onlyUpdatable by rememberSaveable {
            mutableStateOf(true)
        }
        val updatesListState = rememberSaveableLazyListState("updates-scroll")
        val updatesTopVisible =
            rememberTopBarVisible(updatesListState)
        var ignoredExpanded by rememberSaveable {
            mutableStateOf(false)
        }
        var upToDateExpanded by rememberSaveable {
            mutableStateOf(false)
        }
        // Slim (v5.8.0): the main updatable list itself was
        // shown in full (only the ignored / up-to-date tails
        // were slimmed); default to first 15, reset when the
        // filter or sort changes. Batch update and ignore-all
        // still cover everything.
        var showAllUpdates by rememberSaveable {
            mutableStateOf(false)
        }
        BatchProgressCard(state)
        // v6.19.0: all update sorts (size/newest/oldest) and
        // eleven filters deleted (user: nobody sorts updates
        // by size); only 可更新/全部 remain, auto-hiding.
        AnimatedVisibility(
            visible = updatesTopVisible &&
                installedApps.isNotEmptyDirect(),
            enter = SharedExpandFadeEnter,
            exit = SharedShrinkFadeExit,
        ) {
            FlowRow(
                modifier = SharedFillMaxWidth
                    .then(SharedPaddingH16V4),
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = onlyUpdatable,
                    onClick = {
                        onlyUpdatable = true
                        Haptics.tick()
                    },
                    label = {
                        Text("只看可更新 " + updates.size)
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, onlyUpdatable),
                    shapes = appFilterChipShapes(),
                )
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = !onlyUpdatable,
                    onClick = {
                        onlyUpdatable = false
                        Haptics.tick()
                    },
                    label = {
                        Text("全部 " + installedApps.size)
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, !onlyUpdatable),
                    shapes = appFilterChipShapes(),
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
        val shownIgnored = remember(
            ignored, ignoredExpanded,
        ) {
            if (ignoredExpanded) {
                ignored
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownIgnoredCached(ignored) ?: run {
                val out = ArrayList<CatalogApp>()
                for (app in ignored) {
                    if (out.size >= 10) break
                    out.add(app)
                }
                shownIgnoredStore(ignored, out)
                out
                }
            }
        }
        val shownUpToDate = remember(
            upToDate, upToDateExpanded,
        ) {
            if (upToDateExpanded) {
                upToDate
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 10, same order.
                shownUpToDateCached(upToDate) ?: run {
                val out = ArrayList<CatalogApp>()
                for (app in upToDate) {
                    if (out.size >= 10) break
                    out.add(app)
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
            remember(updates) {
                // Perf (v10.33.0): re-entry cache
                // keyed by the updates identity.
                updatesPartitionCached(updates) ?: run {
                // Perf (v6.63.0): partition chain -> one
                // direct split pass, same lists/order.
                val inStore = ArrayList<CatalogApp>()
                val external = ArrayList<CatalogApp>()
                for (app in updates) {
                    if (app.isExternal) {
                        external.add(app)
                    } else {
                        inStore.add(app)
                    }
                }
                val built = inStore to external
                updatesPartitionStore(updates, built)
                built
                }
            }
        val inStoreUpdateBytes = remember(inStoreUpdates) {
            // Perf (v10.33.0): re-entry cache; same total.
            inStoreBytesCached(inStoreUpdates) ?: run {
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
        val visibleUpdates = remember(
            shownUpdates, showAllUpdates,
        ) {
            if (showAllUpdates) {
                shownUpdates
            } else {
                // Perf (v10.33.0): re-entry cache;
                // same first 15, same order.
                visibleUpdatesCached(shownUpdates) ?: run {
                val out = ArrayList<CatalogApp>()
                for (app in shownUpdates) {
                    if (out.size >= 15) break
                    out.add(app)
                }
                visibleUpdatesStore(shownUpdates, out)
                out
                }
            }
        }
        when {
            updates.isEmptyDirect() && onlyUpdatable -> {
                EmptyState(
                    icon = Icons.Filled.CheckCircle,
                    title = "都已经是最新版",
                    subtitle = if (installedApps.isEmptyDirect()) {
                        "你还没装过目录里的 App，去首页逛逛吧。"
                    } else {
                        "目录里你装了 ${installedApps.size} 个 App，暂时没有新版。" +
                            if (ignored.isNotEmptyDirect()) {
                                "（有 ${ignored.size} 个更新被你忽略了）"
                            } else {
                                ""
                            }
                    },
                    actionLabel = "重新检测",
                    onAction = {
                        state.refreshInstalled()
                        state.refresh()
                    },
                )
            }
            else -> {
                ScrollbarLazyColumn(
                    modifier = SharedFillMaxSize,
                    state = updatesListState,
                    contentPadding = PageContentPadding,
                    verticalArrangement = PageSpacedBy10,
                ) {
                    item(key = "summary") {
                        // Modern (v7.1.0): summary was a
                        // plain column; now an extraLarge
                        // surfaceContainer card like the
                        // rest of the redesign, batch
                        // button 52dp tall, secondary
                        // actions wrap in a FlowRow.
                        Card(
                            modifier = SharedFillMaxWidth,
                            shape = MaterialTheme.shapes
                                .extraLarge,
                            colors = appCardColors(MaterialTheme.colorScheme
                                        .surfaceContainer), elevation = appCardElevation(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .then(SharedPadding18),
                            ) {
                                Text(
                                    text = if (updates
                                            .isEmptyDirect()
                                    ) {
                                        "没有可更新的，下面是你装的全部 App"
                                    } else {
                                        "${updates.size} 个 App 有新版" +
                                            if (inStoreUpdates
                                                    .isNotEmptyDirect()
                                            ) {
                                                "，店内可直接更新 " +
                                                    inStoreUpdates.size +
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
                                                        .size +
                                                    " 个要去官方页下"
                                            } else {
                                                ""
                                            }
                                    },
                                    style = MaterialTheme
                                        .typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                val batchUpdates =
                                    inStoreUpdates
                                if (batchUpdates
                                        .isNotEmptyDirect()
                                ) {
                                    Spacer(
                                        SharedHeight12,
                                    )
                                    Button(
                                        colors = appButtonColors(),
                                        onClick = {
                                            batchUpdates
                                                .forEachDirect {
                                                    state
                                                        .download(it)
                                                }
                                        },
                                        shapes = ButtonDefaults
                                            .shapes(),
                                        modifier = SharedFillMaxWidthHeightInMin52, elevation = appButtonElevation(),
                                        contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Text(
                                            "全部更新（店内 " +
                                                batchUpdates.size +
                                                " 个）",
                                        )
                                    }
                                }
                                if (updates
                                        .isNotEmptyDirect()
                                ) {
                                    FlowRow(
                                        horizontalArrangement =
                                            Arrangement
                                                .spacedBy(8.dp),
                                        verticalArrangement =
                                            Arrangement
                                                .spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                    ) {
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick = {
                                                state.setIgnored(
                                                    state
                                                        .ignoredUpdates +
                                                        run {
                                                            val ids =
                                                                LinkedHashSet<
                                                                    String>()
                                                            for (app in
                                                                updates) {
                                                                ids.add(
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
                                            Text("这些都先不更新")
                                        }
                                        androidx.compose
                                            .material3.TextButton(
                                            onClick =
                                                onOpenChangelog,
                                            shapes =
                                                ButtonDefaults
                                                    .shapes(),
                                        ) {
                                            Text("更新日志聚合")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (updates.isNotEmptyDirect() &&
                        shownUpdates.isEmptyDirect()
                    ) {
                        item(key = "updates-filter-empty") {
                            Text(
                                "这个筛选下没有更新，换上面" +
                                    "的筛选看看。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = 4.dp, vertical = 8.dp,
                                ),
                            )
                        }
                    }
                    items(visibleUpdates, key = { it.listKey }, contentType = { "app" }) { app ->
                        val info = state.installed(app)
                        Column(modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec)) {
                            AppRow(
                                app = app,
                                favorite = app.id in state.favorites,
                                compareSelected = app.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(app) },
                                installed = info,
                                download = state.downloads[app.id] ?: DownloadState.Idle,
                                onClick = { onApp(app) },
                                onDownload = { state.download(app) },
                                onInstall = { state.install(app) },
                                onOpen = { state.open(app) },
                                onCancel = { state.cancelDownload(app) },
                            )
                            if (info != null) {
                                Text(
                                    text = "已装 ${info.versionName ?: "未知版本"} → 新版 ${app.versionName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { state.toggleIgnored(app) },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColors(),
                            ) { Text("这个先不更新") }
                        }
                    }
                    if (shownUpdates.size > 15) {
                        item(key = "updates-expand") {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    showAllUpdates = !showAllUpdates
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColors(),
                            ) {
                                Text(
                                    if (showAllUpdates) {
                                        "收起，只看前十五个"
                                    } else {
                                        "展开全部 " +
                                            shownUpdates.size + " 个"
                                    },
                                )
                            }
                        }
                    }
                    if (ignored.isNotEmptyDirect()) {
                        item(key = "ignored-title") {
                            Column {
                                SectionTitle("已忽略的更新")
                                androidx.compose.material3.TextButton(
                                    onClick = { state.setIgnored(emptySetDirect()) },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColors(),
                                ) { Text("全部恢复提醒") }
                            }
                        }
                        items(shownIgnored, key = { "ig-" + it.listKey }, contentType = { "app" }) { app ->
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
                                androidx.compose.material3.TextButton(
                                    onClick = { state.toggleIgnored(app) },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColors(),
                                ) { Text("恢复提醒") }
                            }
                        }
                        if (ignored.size > 10) {
                            item(key = "ignored-toggle") {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        ignoredExpanded =
                                            !ignoredExpanded
                                        Haptics.tick()
                                    },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColors(),
                                ) {
                                    Text(
                                        if (ignoredExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                ignored.size +
                                                " 个已忽略"
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (!onlyUpdatable && upToDate.isNotEmptyDirect()) {
                        item(key = "uptodate-title") {
                            SectionTitle("已是最新版")
                        }
                        items(
                            shownUpToDate,
                            key = { "ok-" + it.listKey },
                            contentType = { "app" },
                        ) { app ->
                            // Perf (v9.9.0): one installed
                            // lookup shared by the row and
                            // the caption below it.
                            val info = state.installed(app)
                            Column(modifier = Modifier.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec)) {
                                AppRow(
                                    app = app,
                                    favorite = app.id in state.favorites,
                                    compareSelected = app.id in state.compareIds,
                                    onToggleCompare = { state.toggleCompare(app) },
                                    installed = info,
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
                                    text = "已装 " +
                                        (info?.versionName
                                            ?: "最新版") +
                                        "，暂时没有新版",
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = SharedPaddingStart8Top4,
                                )
                            }
                        }
                        if (upToDate.size > 10) {
                            item(key = "uptodate-toggle") {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        upToDateExpanded =
                                            !upToDateExpanded
                                        Haptics.tick()
                                    },
                                    shapes = appButtonShapes(),
                                    contentPadding = SharedButtonContentPadding,
                                    colors = appTextButtonColors(),
                                ) {
                                    Text(
                                        if (upToDateExpanded) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                upToDate.size +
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
    val block = MaterialTheme.colorScheme.surfaceContainerHigh
        .copy(alpha = alpha)
    Column(
        modifier = SharedFillMaxSize
            .verticalScrollWithScrollbar()
            .then(SharedPaddingH16V12),
        verticalArrangement = PageSpacedBy10,
    ) {
        Text(
            "正在加载目录…",
            style = sharedTextStyle(0, FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = SharedFillMaxWidth.height(72.dp)
                .then(sharedClipModifier(MaterialTheme.shapes.large)).then(sharedBackgroundModifier(block)),
        )
        Row(horizontalArrangement = PageSpacedBy10) {
            Box(
                modifier = Modifier.weight(1f).then(SharedHeight96)
                    .then(sharedClipModifier(MaterialTheme.shapes.extraLarge))
                    .then(sharedBackgroundModifier(block)),
            )
            Box(
                modifier = Modifier.weight(1f).then(SharedHeight96)
                    .then(sharedClipModifier(MaterialTheme.shapes.extraLarge))
                    .then(sharedBackgroundModifier(block)),
            )
        }
        repeatDirect(6) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = SharedFillMaxWidth, elevation = appCardElevation(),
            ) {
                Row(
                    modifier = SharedFillMaxWidthPadding14,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(52.dp)
                            .then(sharedClipModifier(MaterialTheme.shapes.large))
                            .then(sharedBackgroundModifier(block)),
                    )
                    Spacer(SharedWidth14)
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.55f)
                                .height(18.dp)
                                .then(sharedClipModifier(MaterialTheme.shapes.small))
                                .then(sharedBackgroundModifier(block)),
                        )
                        Spacer(SharedHeight8)
                        Box(
                            modifier = Modifier.fillMaxWidth(0.85f)
                                .height(14.dp)
                                .then(sharedClipModifier(MaterialTheme.shapes.small))
                                .then(sharedBackgroundModifier(block)),
                        )
                        Spacer(SharedHeight8)
                        Box(
                            modifier = Modifier.fillMaxWidth(0.4f)
                                .height(12.dp)
                                .then(sharedClipModifier(MaterialTheme.shapes.small))
                                .then(sharedBackgroundModifier(block)),
                        )
                    }
                    Spacer(SharedWidth10)
                    Box(
                        modifier = SharedWidthIn64To96.height(40.dp)
                            .then(sharedClipModifier(MaterialTheme.shapes.extraLarge))
                            .then(sharedBackgroundModifier(block)),
                    )
                }
            }
        }
        Spacer(SharedHeight24)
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
        Triple(
            Icons.Filled.Storefront,
            "欢迎来到 TuxunOpen",
            "这里全是开源 App，精选自 GitHub 和 F-Droid。" +
                "商店不托管安装包，下载直连作者官方渠道。",
        ),
        Triple(
            Icons.Filled.VerifiedUser,
            "装之前先核对",
            "每个 App 都写清许可证和来源，安装前核对包名和校验值。" +
                "许可证不允许店内下载的，会标成「官方外链」，去作者页面获取。",
        ),
        Triple(
            Icons.Filled.Favorite,
            "逛起来很顺手",
            "点卡片看详情，收藏喜欢的，更新页盯着新版，" +
                "下载队列统一管进度。质量分帮你看资料齐不齐。",
        ),
        Triple(
            Icons.Filled.Storefront,
            "有问题找帮助中心",
            "「我的」里有帮助中心和全功能清单：常见问题能搜，" +
                "每个功能在哪、干什么的一页看清，点条目直达。" +
                "目录收了多少、资料齐不齐，看目录覆盖报告。",
        ),
)
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = ONBOARDING_PAGES
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    Column(
        modifier = SharedFillMaxSize
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(colors = appTextButtonColors(), onClick = {
                Haptics.tick()
                onFinish()
            }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("跳过") }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { index ->
            val (icon, title, body) = pages[index]
            Column(
                modifier = SharedFillMaxSize
                    .verticalScrollWithScrollbar()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(120.dp)
                        .then(sharedClipModifier(MaterialTheme.shapes.extraLarge))
                        .then(sharedBackgroundModifier(
                            MaterialTheme.colorScheme.primaryContainer)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme
                            .onPrimaryContainer,
                        modifier = Modifier.size(60.dp),
                    )
                }
                Spacer(Modifier.height(28.dp))
                Text(
                    title,
                    style = sharedTextStyle(5, FontWeight.Bold),
                )
                Spacer(SharedHeight12)
                Text(
                    body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = SharedFillMaxWidth.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indices) {
                Box(
                    modifier = Modifier
                        .then(SharedPaddingHorizontal4)
                        .size(if (i == page) 10.dp else 8.dp)
                        .then(sharedClipModifier(CircleShape))
                        .then(sharedBackgroundModifier(
                            if (i == page) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainerHigh
                            })),
                )
            }
        }
        Button(
            colors = appButtonColors(),
            onClick = {
                Haptics.tick()
                if (page >= pages.lastIndex) {
                    onFinish()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(page + 1)
                    }
                }
            },
            shapes = appButtonShapes(),
            modifier = SharedFillMaxWidthHeightInMin56, elevation = appButtonElevation(),
            contentPadding = SharedButtonContentPadding,
        ) {
            Text(
                if (page >= pages.lastIndex) "开始逛商店" else "下一页",
                style = MaterialTheme.typography.titleMedium,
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
    compareByDescending<Pair<String, Int>> { it.second }
        .thenBy { it.first }

private val categoryFeaturedComparator: Comparator<CatalogApp> =
    compareByDescending<CatalogApp> { it.featured }
        .thenByDescending { it.origin == "curated" }
        .thenByDescending { it.stars ?: -1L }
        .thenByDescending { it.publishedAt ?: "" }
