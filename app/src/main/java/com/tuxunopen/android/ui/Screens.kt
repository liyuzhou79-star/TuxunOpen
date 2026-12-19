@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.MediumTopAppBar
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.HomeSection
import com.tuxunopen.android.data.CatalogSearchFilter
import com.tuxunopen.android.data.SavedSearch
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.featuredApps
import com.tuxunopen.android.data.featuredOrTop
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.CatalogSortMode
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
import com.tuxunopen.android.data.sortedCatalog
import kotlinx.coroutines.launch

enum class SortMode(val label: String) {
    DEFAULT("默认"), QUALITY("质量最高"), STARS("星标最高"),
    UPDATED("最近更新"), SIZE("体积最小"),
    // v1.5.0: activity signal and quality+activity combined,
    // ranked by the data layer's catalogActivityScore.
    ACTIVITY("活跃优先"), COMBINED("质量+活跃"),
}

fun sortApps(apps: List<CatalogApp>, mode: SortMode): List<CatalogApp> =
    when (mode) {
        SortMode.DEFAULT -> apps
        // Unscored (-1) sinks to the end, never floats up.
        SortMode.QUALITY -> apps.sortedByDescending { it.quality }
        SortMode.STARS -> apps.sortedByDescending { it.stars ?: -1L }
        SortMode.UPDATED -> apps.sortedByDescending { it.publishedAt ?: "" }
        SortMode.SIZE -> apps.sortedBy { if (it.apkSize > 0) it.apkSize else Long.MAX_VALUE }
        SortMode.ACTIVITY ->
            apps.sortedCatalog(CatalogSortMode.ACTIVITY)
        SortMode.COMBINED ->
            apps.sortedCatalog(CatalogSortMode.COMBINED)
    }

/** Curated （精选） apps pinned first; input order kept inside each
 *  group, so the chosen sort mode still applies within both groups. */
fun pinCuratedFirst(apps: List<CatalogApp>): List<CatalogApp> =
    apps.sortedBy { if (it.origin == "curated") 0 else 1 }

@Composable
fun SortRow(mode: SortMode, onMode: (SortMode) -> Unit) {
    // FlowRow (v2.5.0 family audit): every sort chip visible,
    // none hidden off the right edge needing a sideways slide.
    FlowRow(
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (m in SortMode.entries) {
            FilterChip(
                selected = mode == m,
                onClick = { onMode(m); Haptics.tick() },
                label = { Text(m.label) },
            )
        }
    }
}

val CATEGORIES = listOf("工具系统", "浏览器隐私", "影音阅读", "生活安全", "游戏", "自动发现", "官方外链")

val CATEGORY_INTROS = mapOf(
    "工具系统" to "文件、安装、系统增强这类干活用的工具。",
    "浏览器隐私" to "浏览器、密码、网络隐私，守住你的数据。",
    "影音阅读" to "看视频、听音乐、读书看漫画。",
    "生活安全" to "日常用得上的安全与生活小帮手。",
    "游戏" to "开源游戏，免费玩、没内购套路。",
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
    "自动发现" -> Icons.Filled.Search
    "官方外链" -> Icons.Filled.OpenInNew
    else -> Icons.Filled.Apps
}

@Composable
fun CatalogFreshness(state: StoreState) {
    val cs = state.catalogState ?: return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                if (cs.refreshError != null) Icons.Filled.CloudOff else Icons.Filled.Storefront,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.padding(horizontal = 6.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "GitHub 与 F-Droid 开源 App 精选 · 共 ${cs.catalog.apps.size} 个",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = cs.refreshError
                        ?: ("精选 " +
                            cs.catalog.apps.count { it.origin == "curated" } +
                            " · 自动发现 " +
                            cs.catalog.apps.count {
                                it.origin == "auto" && !it.isExternal
                            } +
                            " · 官方外链 " +
                            cs.catalog.apps.count { it.isExternal } +
                            "，目录生成于 ${formatDate(cs.catalog.generatedAt)}") +
                        if (cs.fetchedAtMillis > 0) {
                            "，本机更新于 ${formatDateTime(cs.fetchedAtMillis)}"
                        } else {
                            "（包内自带，联网后自动更新）"
                        } +
                        " · 目录来自${cs.sourceLabel}" +
                        if (cs.sourceFellBack) {
                            "（镜像没拉到，已自动切回官方源）"
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.refreshing) {
                LoadingIndicator(modifier = Modifier.size(24.dp))
            } else {
                IconButton(onClick = { state.refresh() }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "刷新目录")
                }
            }
        }
        // Refresh diff banner (v1.1.0): 新增 X · 更新 Y, dismissible.
        AnimatedVisibility(

            visible = state.refreshNote != null &&
                cs.refreshError == null,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp, end = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.NewReleases,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = state.refreshNote ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { state.dismissRefreshNote() }) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "关掉目录更新提示",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/** Home quick-entry destinations (v1.2.0), routed by MainActivity. */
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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Column(modifier = Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = {
                Column {
                    Text("TuxunOpen", fontWeight = FontWeight.Bold)
                    Text(
                        "图寻开源商店 · 开源 App 精选",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(onClick = onCustomizeHome) {
                    Icon(
                        Icons.Filled.Tune,
                        contentDescription = "排首页区块",
                    )
                }
                IconButton(onClick = onSearch) {
                    Icon(Icons.Filled.Search, contentDescription = "搜索")
                }
            },
            scrollBehavior = scrollBehavior,
        )
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = { state.refresh() },
            modifier = Modifier.fillMaxSize(),
        ) {
            val apps = state.apps
            if (apps.isEmpty() &&
                (state.refreshing || state.catalogState == null)
            ) {
                HomeSkeleton()
            } else if (apps.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Storefront,
                    title = "目录还没加载出来",
                    subtitle = "联网后点刷新，商店会把最新目录拉下来。",
                    actionLabel = "刷新目录",
                    onAction = { state.refresh() },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "welcome") {
                        val welcomeContext =
                            androidx.compose.ui.platform.LocalContext.current
                        var showWelcome by remember {
                            mutableStateOf(
                                !welcomeContext.getSharedPreferences(
                                    "tuxunopen-ui",
                                    android.content.Context.MODE_PRIVATE,
                                ).getBoolean("welcomeSeen", false),
                            )
                        }
                        if (showWelcome) {
                            Card(
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme
                                        .colorScheme.secondaryContainer,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        "欢迎来到 TuxunOpen",
                                        style = MaterialTheme.typography
                                            .titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "这里全是开源 App。商店不托管安装包，" +
                                            "下载直连作者官方渠道，安装前核对包名和校验值。" +
                                            "许可证不允许店内下载的，会标成「官方外链」。",
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Button(
                                        onClick = {
                                            welcomeContext
                                                .getSharedPreferences(
                                                    "tuxunopen-ui",
                                                    android.content.Context
                                                        .MODE_PRIVATE,
                                                ).edit()
                                                .putBoolean("welcomeSeen", true)
                                                .apply()
                                            showWelcome = false
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                    ) { Text("知道了，开始逛") }
                                }
                            }
                        }
                    }
                    item(key = "freshness") { CatalogFreshness(state) }
                    // Offline-mode banner (v1.2.0): honest state,
                    // one tap to the switch that turns it off.
                    if (state.offlineMode) {
                        item(key = "offline-banner") {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme
                                        .colorScheme.errorContainer,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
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
                                    Spacer(Modifier.width(12.dp))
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
                                            "目录不刷新、新下载会被拦下，" +
                                                "没缓存的图标也不拉。" +
                                                "已下载的安装包照样能装。",
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onErrorContainer,
                                        )
                                    }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Button(
                                        onClick = {
                                            onQuick(QuickEntry.SETTINGS)
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) { Text("去设置") }
                                }
                            }
                        }
                    }
                    item(key = "icon-preload") {
                        // Warm the icon cache for the cards below so
                        // the first scroll does not pop icons in.
                        val preloadContext =
                            androidx.compose.ui.platform.LocalContext.current
                        val preloadUrls = remember(apps) {
                            apps.filter { !it.isExternal }
                                .sortedByDescending { it.stars ?: 0L }
                                .mapNotNull { it.iconUrl }.take(12)
                        }
                        androidx.compose.runtime.LaunchedEffect(
                            preloadUrls,
                        ) {
                            for (url in preloadUrls) {
                                loadImageCached(preloadContext, url)
                            }
                        }
                    }
                    // Home sections dispatch (v1.4.0): order and
                    // visibility come from HomeSectionsStore via
                    // state.visibleHomeSections; each block below
                    // is the pre-v1.4.0 section unchanged. Fixed
                    // welcome/freshness/offline/footer stay put.
                    val homeSections:
                        Map<HomeSection, LazyListScope.() -> Unit> =
                        mapOf(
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
                            apps.count { app ->
                                val info = state.installed(app)
                                info != null && hasUpdate(app, info) &&
                                    app.id !in state.ignoredUpdates
                            }
                        }
                        val queueActive = state.downloads.values
                            .count {
                                it is DownloadState.Downloading ||
                                    it is DownloadState.Verifying ||
                                    it == DownloadState.Queued
                            }
                        val offlineCount = remember(apps) {
                            OfflinePackages
                                .list(quickContext, apps).size
                        }
                        val entries = listOf(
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
                                if (state.compareIds.isEmpty()) {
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
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                                Arrangement.spacedBy(10.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(10.dp),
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
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme
                                            .colorScheme
                                            .surfaceContainerLow,
                                    ),
                                    modifier = Modifier.widthIn(min = 104.dp, max = 160.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .padding(14.dp),
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = MaterialTheme
                                                .colorScheme.primary,
                                            modifier = Modifier
                                                .size(26.dp),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            label,
                                            style = MaterialTheme
                                                .typography.titleSmall,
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
                                    apps.randomOrNull()?.let(onApp)
                                },
                                shape = MaterialTheme.shapes.extraLarge,
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme
                                        .colorScheme
                                        .surfaceContainerLow,
                                ),
                                modifier = Modifier.widthIn(min = 104.dp, max = 160.dp),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                ) {
                                    Icon(
                                        Icons.Filled.Shuffle,
                                        contentDescription = "随便逛逛",
                                        tint = MaterialTheme.colorScheme
                                            .primary,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "随便逛逛",
                                        style = MaterialTheme.typography
                                            .titleSmall,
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
                    val gridCategories = CATEGORIES.filter { cat ->
                        apps.any { it.category == cat }
                    }
                    if (gridCategories.isNotEmpty()) {
                        item(key = "title-category-grid") {
                            SectionTitle("按分类逛")
                        }
                        item(key = "category-grid") {
                            Column(
                                verticalArrangement =
                                    Arrangement.spacedBy(10.dp),
                            ) {
                                for (pair in gridCategories.chunked(2)) {
                                    Row(
                                        horizontalArrangement =
                                            Arrangement.spacedBy(10.dp),
                                    ) {
                                        for (cat in pair) {
                                            val count = apps.count {
                                                it.category == cat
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
                                                    Modifier.weight(1f),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .padding(16.dp),
                                                ) {
                                                    Icon(
                                                        categoryIcon(cat),
                                                        contentDescription =
                                                            null,
                                                        tint = MaterialTheme
                                                            .colorScheme
                                                            .primary,
                                                        modifier = Modifier
                                                            .size(28.dp),
                                                    )
                                                    Spacer(
                                                        Modifier.height(8.dp),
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
                                                            .bodySmall,
                                                        color = MaterialTheme
                                                            .colorScheme
                                                            .onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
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
                    val featuredCards = apps.filter { !it.isExternal }
                        .featuredOrTop(8)
                    if (featuredCards.size >= 2) {
                        item(key = "title-featured-cards") {
                            SectionTitle("精选大卡")
                        }
                        item(key = "featured-cards") {
                            val rowState = rememberLazyListState()
                            LazyRow(
                                state = rowState,
                                flingBehavior = rememberSnapFlingBehavior(
                                    rowState,
                                ),
                                horizontalArrangement =
                                    Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(
                                    horizontal = 2.dp,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(
                                    featuredCards,
                                    key = { "card-" + it.id },
                                ) { app ->
                                    Card(
                                        onClick = { onApp(app) },
                                        shape = MaterialTheme.shapes
                                            .extraLarge,
                                        colors = CardDefaults.cardColors(
                                            containerColor = MaterialTheme
                                                .colorScheme
                                                .surfaceContainerLow,
                                        ),
                                        modifier = Modifier.widthIn(min = 220.dp, max = 280.dp),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .padding(18.dp),
                                        ) {
                                            AppIcon(app, size = 64)
                                            Spacer(Modifier.height(12.dp))
                                            Text(
                                                app.name,
                                                style = MaterialTheme
                                                    .typography.titleLarge,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                app.intro,
                                                style = MaterialTheme
                                                    .typography.bodyMedium,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant,
                                                maxLines = 2,
                                                overflow =
                                                    TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .heightIn(min = 44.dp),
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = listOfNotNull(
                                                    if (app.featured) {
                                                        "编辑精选"
                                                    } else {
                                                        null
                                                    },
                                                    app.stars?.let {
                                                        "★ " +
                                                            formatStars(it)
                                                    },
                                                    app.licenseName,
                                                    formatSize(app.apkSize),
                                                ).joinToString(" · "),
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
                    val newlyAdded = state.newlyAddedLog
                        .mapNotNull { entry ->
                            apps.firstOrNull { it.id == entry.appId }
                                ?.let { entry to it }
                        }
                        .distinctBy { it.second.id }
                        .take(5)
                    if (newlyAdded.isNotEmpty()) {
                        item(key = "title-newly") {
                            SectionTitle("新收录")
                        }
                        items(
                            newlyAdded,
                            key = { "new-" + it.second.id },
                        ) { (entry, app) ->
                            Column(modifier = Modifier.animateItem()) {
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
                                    modifier = Modifier.padding(
                                        start = 8.dp, top = 4.dp,
                                    ),
                                )
                            }
                        }
                    }
                            },
                            HomeSection.TODAY_PICK to {
                    val featuredPool = apps.filter { !it.isExternal }
                        .featuredOrTop(8)
                    if (featuredPool.isNotEmpty()) {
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
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme
                                        .colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AppIcon(featured, size = 72)
                                    Spacer(Modifier.width(14.dp))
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
                                        )
                                        Text(
                                            featured.intro,
                                            style = MaterialTheme.typography
                                                .bodyMedium,
                                            color = MaterialTheme.colorScheme
                                                .onPrimaryContainer,
                                        )
                                        if (featured.stars != null) {
                                            Text(
                                                "★ ${featured.stars} · " +
                                                    featured.licenseName,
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
                    val recentViewed = state.recentlyViewed
                        .mapNotNull { id -> apps.firstOrNull { it.id == id } }
                        .take(5)
                    if (recentViewed.isNotEmpty()) {
                        item(key = "title-viewed") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    SectionTitle("最近看过")
                                }
                                androidx.compose.material3.TextButton(
                                    onClick = { state.clearRecentlyViewed() },
                                    shapes = ButtonDefaults.shapes(),
                                ) { Text("清空") }
                            }
                        }
                        items(recentViewed, key = { "viewed-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                    val featuredPicks = apps.filter { !it.isExternal }
                        .featuredApps()
                    val curatedTop = if (featuredPicks.isNotEmpty()) {
                        featuredPicks.take(5)
                    } else {
                        apps.filter {
                            it.origin == "curated" && !it.isExternal
                        }.sortedByDescending { it.stars ?: 0L }.take(5)
                    }
                    if (curatedTop.isNotEmpty()) {
                        item(key = "title-curated") {
                            SectionTitle("精选推荐")
                        }
                        items(curatedTop, key = { "cur-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                    val externalApps = apps.filter { it.isExternal }.take(5)
                    if (externalApps.isNotEmpty()) {
                        item(key = "title-external") {
                            SectionTitle("官方外链专区")
                        }
                        items(externalApps, key = { "ext-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                            onClick = { apps.randomOrNull()?.let(onApp) },
                            shapes = androidx.compose.material3
                                .ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("随便逛逛：随机看一个 App") }
                    }
                            },
                            HomeSection.AUTO_NEW to {
                    val newAuto = apps.filter {
                        it.origin == "auto" && !it.isExternal
                    }.take(5)
                    if (newAuto.isNotEmpty()) {
                        item(key = "title-auto") {
                            SectionTitle("自动发现新货")
                        }
                        items(newAuto, key = { "auto-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                        val shotRich = apps.filter {
                            isScreenshotRich(it)
                        }.sortedByDescending { it.stars ?: 0L }.take(5)
                        if (shotRich.isNotEmpty()) {
                            item(key = "title-shot-rich") {
                                SectionTitle("截图齐全精选")
                            }
                            item(key = "shot-rich-note") {
                                Text(
                                    "这些 App 官方截图至少三张，" +
                                        "点进去先看清长什么样再装。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                shotRich,
                                key = { "shotrich-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val descRich = apps.filter {
                            isDescriptionRich(it)
                        }.sortedByDescending { it.stars ?: 0L }.take(5)
                        if (descRich.isNotEmpty()) {
                            item(key = "title-desc-rich") {
                                SectionTitle("介绍清楚精选")
                            }
                            item(key = "desc-rich-note") {
                                Text(
                                    "这些 App 介绍写得够详细，" +
                                        "装之前先了解清楚再决定。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                descRich,
                                key = { "desrich-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val profileComplete = apps.filter {
                            isProfileComplete(it)
                        }.sortedByDescending { it.stars ?: 0L }.take(5)
                        if (profileComplete.isNotEmpty()) {
                            item(key = "title-profile-complete") {
                                SectionTitle("资料齐全精选")
                            }
                            item(key = "profile-complete-note") {
                                Text(
                                    "这些 App 图标、截图、" +
                                        "许可证和介绍都齐全，" +
                                        "装之前能看清再决定。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                profileComplete,
                                key = { "profile-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val healthy = apps.filter {
                            it.healthScore >= 90 && it.quality >= 70 &&
                                state.installed(it) == null
                        }.sortedByDescending { it.quality }.take(5)
                        if (healthy.isNotEmpty()) {
                            item(key = "title-healthy") {
                                SectionTitle("状态健康精选")
                            }
                            item(key = "healthy-note") {
                                Text(
                                    "链接和资料都齐全、质量分靠前，" +
                                        "而且你还没装过的 App。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                healthy,
                                key = { "healthy-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val active = apps.filter {
                            catalogActivityScore(it) >= 70
                        }.sortedByDescending {
                            catalogActivityScore(it)
                        }.take(5)
                        if (active.isNotEmpty()) {
                            item(key = "title-active") {
                                SectionTitle("维护活跃精选")
                            }
                            item(key = "active-note") {
                                Text(
                                    "最近还在更新、星标和质量都靠前" +
                                        "的 App，作者维护得勤快。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                active,
                                key = { "active-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val fresh = apps.filter {
                            isFreshThisWeek(it.publishedAt)
                        }.sortedByDescending {
                            it.publishedAt ?: ""
                        }.take(5)
                        if (fresh.isNotEmpty()) {
                            item(key = "title-fresh-week") {
                                SectionTitle("本周新版")
                            }
                            item(key = "fresh-week-note") {
                                Text(
                                    "最近七天刚发布新版的 App，" +
                                        "作者还在勤快维护。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                fresh,
                                key = { "freshweek-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val light = apps.filter {
                            isPermissionLight(it)
                        }.sortedByDescending {
                            it.stars ?: 0L
                        }.take(5)
                        if (light.isNotEmpty()) {
                            item(key = "title-permission-light") {
                                SectionTitle("权限克制精选")
                            }
                            item(key = "permission-light-note") {
                                Text(
                                    "权限不超过 12 项、且没有" +
                                        "位置相机麦克风这类高风险" +
                                        "权限的 App。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                light,
                                key = { "permlight-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val permissive = apps.filter {
                            isPermissiveLicense(it)
                        }.sortedByDescending {
                            it.stars ?: 0L
                        }.take(5)
                        if (permissive.isNotEmpty()) {
                            item(key = "title-permissive-picks") {
                                SectionTitle("许可证宽松精选")
                            }
                            item(key = "permissive-picks-note") {
                                Text(
                                    "MIT、Apache、BSD 这类宽松" +
                                        "许可证的 App：能用、能改、" +
                                        "能分享，保留版权声明就行。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                permissive,
                                key = { "permissive-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                        val smallApps = apps.filter {
                            isSmallApp(it)
                        }.sortedByDescending { it.stars ?: 0L }.take(5)
                        if (smallApps.isNotEmpty()) {
                            item(key = "title-small") {
                                SectionTitle("轻量小应用")
                            }
                            item(key = "small-note") {
                                Text(
                                    "安装包不到 10 MB 的店内" +
                                        " App：省流量、省空间，" +
                                        "空间紧张先看这几个。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        horizontal = 4.dp,
                                    ),
                                )
                            }
                            items(
                                smallApps,
                                key = { "small-" + it.id },
                                contentType = { "app" },
                            ) { app ->
                                AppRow(
                                    modifier = Modifier.animateItem(),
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
                    val recent = sortApps(apps, SortMode.UPDATED).take(5)
                    if (recent.isNotEmpty()) {
                        item(key = "title-recent") { SectionTitle("最近更新") }
                        items(recent, key = { "recent-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                    val popular = sortApps(
                        apps.filter { isPopularApp(it) },
                        SortMode.STARS,
                    ).take(5)
                    if (popular.isNotEmpty()) {
                        item(key = "title-popular") { SectionTitle("大家都在用") }
                        item(key = "popular-note") {
                            Text(
                                "星标过万的人气 App，星标多" +
                                    "说明用的人多，不代表一定" +
                                    "适合你，装之前先看详情。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = Modifier.padding(
                                    horizontal = 4.dp,
                                ),
                            )
                        }
                        items(popular, key = { "pop-" + it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                    for (category in CATEGORIES) {
                        val group = apps.filter { it.category == category }
                        if (group.isEmpty()) continue
                        item(key = "title-$category") { SectionTitle(category) }
                        items(group, key = { it.id }, contentType = { "app" }) { app ->
                            AppRow(
                                modifier = Modifier.animateItem(),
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
                    }
                            },
                        )
                    for (section in state.visibleHomeSections) {
                        homeSections[section]?.invoke(this)
                    }
                    if (state.visibleHomeSections.isEmpty()) {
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
                    item(key = "footer") {
                        Text(
                            text = "全部 App 来自 GitHub / F-Droid / Tor 官方来源，下载在商店内完成，" +
                                "安装前会核对包名与校验值。每个 App 的许可证见详情页。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 20.dp),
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
    var selected by remember {
        mutableStateOf(
            initialCategory?.takeIf { it in CATEGORIES }
                ?: CATEGORIES.first(),
        )
    }
    // Home shortcut grid jump: honor a changed target even if this
    // screen was already composed once.
    androidx.compose.runtime.LaunchedEffect(initialCategory) {
        if (initialCategory != null && initialCategory in CATEGORIES) {
            selected = initialCategory
        }
    }
    var sort by remember { mutableStateOf(SortMode.DEFAULT) }
    var catFilter by remember { mutableStateOf("all") }
    Column(modifier = Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = { Text("分类", fontWeight = FontWeight.Bold) },
        )
        // FlowRow (v2.3.0): all categories visible, wrapping
        // instead of hiding off the right edge.
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val orderedCategories = CATEGORIES.sortedByDescending {
                cat -> state.apps.count { it.category == cat }
            }
            for (category in orderedCategories) {
                FilterChip(
                    selected = selected == category,
                    onClick = {
                        selected = category
                        Haptics.tick()
                    },
                    label = {
                        val count = state.apps.count {
                            it.category == category
                        }
                        Text("$category $count")
                    },
                )
            }
        }
        SortRow(sort) { sort = it }
        // Category sub-filter (v2.4.0): in-store / external /
        // has-screenshots with real counts, wrapping FlowRow so
        // long labels never squeeze each other.
        val inCategory = remember(state.apps, selected) {
            state.apps.filter { it.category == selected }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val options = listOf(
                "all" to ("全部 " + inCategory.size),
                "instore" to ("仅店内下载 " +
                    inCategory.count { !it.isExternal }),
                "external" to ("仅官方外链 " +
                    inCategory.count { it.isExternal }),
                "shots" to ("有截图 " +
                    inCategory.count { it.screenshots.isNotEmpty() }),
                "notinstalled" to ("只看没装过 " +
                    inCategory.count {
                        state.installed(it) == null
                    }),
                "favorites" to ("只看收藏 " +
                    inCategory.count {
                        it.id in state.favorites
                    }),
                "freshweek" to ("本周更新 " +
                    inCategory.count {
                        isFreshThisWeek(it.publishedAt)
                    }),
                "permlight" to ("权限克制 " +
                    inCategory.count {
                        isPermissionLight(it)
                    }),
                "permissive" to ("许可证宽松 " +
                    inCategory.count {
                        isPermissiveLicense(it)
                    }),
                "small" to ("小体积 " +
                    inCategory.count {
                        isSmallApp(it)
                    }),
                "popular" to ("人气高 " +
                    inCategory.count {
                        isPopularApp(it)
                    }),
                "shotrich" to ("截图齐全 " +
                    inCategory.count {
                        isScreenshotRich(it)
                    }),
                "profile" to ("资料齐全 " +
                    inCategory.count {
                        isProfileComplete(it)
                    }),
                "desrich" to ("介绍清楚 " +
                    inCategory.count {
                        isDescriptionRich(it)
                    }),
            )
            for ((value, label) in options) {
                FilterChip(
                    selected = catFilter == value,
                    onClick = {
                        catFilter = value
                        Haptics.tick()
                    },
                    label = { Text(label) },
                )
            }
        }
        val pinnedCount = state.apps.count {
            it.category == selected && it.origin == "curated"
        }
        Text(
            text = (CATEGORY_INTROS[selected] ?: "") +
                if (pinnedCount > 0) {
                    " 带「精选」徽章的 $pinnedCount 个排在最前面。"
                } else {
                    ""
                },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        )
        AnimatedContent(targetState = selected, label = "category", transitionSpec = { fadeIn() togetherWith fadeOut() }) { category ->
            val group = pinCuratedFirst(
                sortApps(
                    state.apps.filter { app ->
                        app.category == category && when (catFilter) {
                            "instore" -> !app.isExternal
                            "external" -> app.isExternal
                            "shots" -> app.screenshots.isNotEmpty()
                            "notinstalled" ->
                                state.installed(app) == null
                            "favorites" ->
                                app.id in state.favorites
                            "freshweek" ->
                                isFreshThisWeek(app.publishedAt)
                            "permlight" ->
                                isPermissionLight(app)
                            "permissive" ->
                                isPermissiveLicense(app)
                            "small" ->
                                isSmallApp(app)
                            "popular" ->
                                isPopularApp(app)
                            "shotrich" ->
                                isScreenshotRich(app)
                            "profile" ->
                                isProfileComplete(app)
                            "desrich" ->
                                isDescriptionRich(app)
                            else -> true
                        }
                    },
                    sort,
                ),
            )
            if (group.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = if (catFilter == "all") {
                        "这个分类暂时是空的"
                    } else {
                        "这个筛选下没有 App"
                    },
                    subtitle = if (catFilter == "all") {
                        "目录刷新后如果有新 App，会出现在这里。"
                    } else {
                        "换个筛选，或者点下面看这个分类的全部 App。"
                    },
                    actionLabel = if (catFilter == "all") {
                        "刷新目录"
                    } else {
                        "看全部"
                    },
                    onAction = {
                        if (catFilter == "all") {
                            state.refresh()
                        } else {
                            catFilter = "all"
                        }
                    },
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "category-header-" + category) {
                        CategoryHeaderStats(
                            state, category, group, onOpenDepth,
                        )
                    }
                    val featured = categoryFeatured(group)
                    if (featured.isNotEmpty()) {
                        item(key = "category-featured-" + category) {
                            CategoryFeaturedRow(
                                state = state,
                                apps = featured,
                                onApp = onApp,
                            )
                        }
                    }
                    items(group, key = { it.id }, contentType = { "app" }) { app ->
                        AppRow(
                            modifier = Modifier.animateItem(),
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
                }
            }
        }
    }
}

/** Featured picks for one category: curated first, then stars. */
fun categoryFeatured(apps: List<CatalogApp>): List<CatalogApp> =
    apps.sortedWith(
        compareByDescending<CatalogApp> { it.featured }
            .thenByDescending { it.origin == "curated" }
            .thenByDescending { it.stars ?: -1L }
            .thenByDescending { it.publishedAt ?: "" },
    ).take(8)

/** Category header stats (v0.9.0): counts, installed/update state
 *  on this device, average size, freshest app — all real numbers. */
@Composable
private fun CategoryHeaderStats(
    state: StoreState,
    category: String,
    group: List<CatalogApp>,
    onOpenDepth: (String) -> Unit = {},
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val curated = group.count { it.origin == "curated" }
    val installedCount = group.count { state.installed(it) != null }
    val updateCount = group.count { app ->
        val info = state.installed(app)
        info != null && hasUpdate(app, info) &&
            app.id !in state.ignoredUpdates
    }
    val sized = group.filter { it.apkSize > 0 }
    val freshest = group.maxByOrNull { it.publishedAt ?: "" }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    categoryIcon(category),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    category + " · " + group.size + " 个 App",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = buildString {
                    append("精选 " + curated + " 个")
                    append(" · 你已装 " + installedCount + " 个")
                    if (updateCount > 0) {
                        append(" · " + updateCount + " 个有新版")
                    }
                    if (sized.isNotEmpty()) {
                        append(
                            " · 平均安装包 " + formatSize(
                                sized.sumOf { it.apkSize } / sized.size,
                            ),
                        )
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (freshest != null && !freshest.publishedAt.isNullOrBlank()) {
                Text(
                    "最近更新：" + freshest.name + "（" +
                        com.tuxunopen.android.data
                            .formatAge(freshest.publishedAt) + "）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    Haptics.tick()
                    onOpenDepth(category)
                },
                shapes = ButtonDefaults.shapes(),
            ) { Text("看分类深度：趋势 / 活跃榜 / 质量榜") }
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
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(apps, key = { "cat-card-" + it.id }, contentType = { "app" }) { app ->
                Card(
                    onClick = { onApp(app) },
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .surfaceContainerLow,
                    ),
                    modifier = Modifier.widthIn(min = 220.dp, max = 280.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppIcon(app, size = 56)
                            Spacer(Modifier.width(12.dp))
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
                        Spacer(Modifier.height(10.dp))
                        Text(
                            app.intro,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            app.versionName + " · " +
                                formatSize(app.apkSize) +
                                (app.stars?.let {
                                    " · ★ " + formatStars(it)
                                } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        InstallButton(
                            app = app,
                            installed = state.installed(app),
                            download = state.downloads[app.id]
                                ?: DownloadState.Idle,
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
                            modifier = Modifier.fillMaxWidth(),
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
    var query by remember { mutableStateOf("") }
    var sort by remember { mutableStateOf(SortMode.DEFAULT) }
    val context = androidx.compose.ui.platform.LocalContext.current
    var history by remember {
        mutableStateOf(
            com.tuxunopen.android.data.SearchHistoryStore.load(context),
        )
    }
    Column(modifier = Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = { Text("搜索", fontWeight = FontWeight.Bold) },
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("名称、作者、包名、拼音首字母，打错字也能找") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "清空搜索")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = MaterialTheme.shapes.extraLarge,
        )
        if (query.isEmpty() && history.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("最近搜过", style = MaterialTheme.typography.labelLarge)
                for (h in history) {
                    InputChip(
                        selected = false,
                        onClick = { query = h },
                        label = { Text(h) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    history = com.tuxunopen.android.data
                                        .SearchHistoryStore.remove(context, h)
                                },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "删掉搜索记录 " + h,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        },
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = {
                        com.tuxunopen.android.data.SearchHistoryStore.clear(context)
                        history = emptyList()
                    },
                    label = { Text("清空") },
                )
            }
        }
        if (query.isEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("热门", style = MaterialTheme.typography.labelLarge)
                for (kw in listOf(
                    "浏览器", "播放器", "下载", "密码", "聊天", "文件", "键盘",
                )) {
                    FilterChip(
                        selected = false,
                        onClick = { query = kw },
                        label = { Text(kw) },
                    )
                }
            }
        }
        SortRow(sort) { sort = it }
        var favoritesOnly by remember { mutableStateOf(false) }
        var onlyInStore by remember { mutableStateOf(false) }
        var onlyExternal by remember { mutableStateOf(false) }
        var onlyNotInstalled by remember { mutableStateOf(false) }
        var onlyHasShots by remember { mutableStateOf(false) }
        var onlyFreshWeek by remember { mutableStateOf(false) }
        var onlyPermLight by remember { mutableStateOf(false) }
        var onlyPopular by remember { mutableStateOf(false) }
        var onlyShotRich by remember { mutableStateOf(false) }
        var onlyProfile by remember { mutableStateOf(false) }
        var onlyDescRich by remember { mutableStateOf(false) }
        // Exact license / custom size bounds from an applied saved
        // search that the family/bucket chips cannot express.
        var exactLicenses by remember {
            mutableStateOf<Set<String>>(emptySet())
        }
        var customSizeMin by remember { mutableStateOf<Long?>(null) }
        var customSizeMax by remember { mutableStateOf<Long?>(null) }
        var showSaveSearch by remember { mutableStateOf(false) }
        var saveSearchName by remember { mutableStateOf("") }
        var saveSearchPinned by remember { mutableStateOf(false) }
        var saveSearchError by remember { mutableStateOf<String?>(null) }
        var showSavedManager by remember { mutableStateOf(false) }
        var savedFeedback by remember { mutableStateOf<String?>(null) }
        // Combo filters (v1.1.0): source + license family + size
        // bucket combine with category/author/favorites (AND).
        var sizeFilter by remember { mutableStateOf<String?>(null) }
        var licenseFilter by remember { mutableStateOf<String?>(null) }
        var sourceFilter by remember { mutableStateOf<String?>(null) }
        var categoryFilter by remember { mutableStateOf<String?>(null) }
        var authorFilter by remember { mutableStateOf<String?>(null) }
        val anyFilter = favoritesOnly || onlyInStore ||
            onlyExternal || onlyNotInstalled || onlyHasShots ||
            onlyFreshWeek || onlyPermLight || onlyPopular ||
            onlyShotRich || onlyProfile || onlyDescRich ||
            sizeFilter != null || licenseFilter != null ||
            sourceFilter != null || categoryFilter != null ||
            authorFilter != null || exactLicenses.isNotEmpty() ||
            customSizeMin != null || customSizeMax != null
        // Saved search conditions (v1.3.0): pinned first, tap to
        // apply the whole condition, manage pin/delete in dialog.
        fun applySavedSearch(saved: SavedSearch) {
            query = saved.query
            favoritesOnly = saved.favoritesOnly
            categoryFilter = saved.category
            sort = SortMode.entries
                .firstOrNull { it.name == saved.sort }
                ?: SortMode.DEFAULT
            sourceFilter = saved.filter.sources.firstOrNull()
                ?.let { raw ->
                    when (
                        CatalogSearchFilter.normalizeSource(raw)
                    ) {
                        "github" -> "GitHub"
                        "fdroid" -> "F-Droid"
                        "tor" -> "Tor 官方"
                        else -> null
                    }
                }
            val families = listOf("宽松", "弱传染性", "传染性", "其他")
            if (saved.filter.licenses.size == 1 &&
                saved.filter.licenses.first() in families
            ) {
                licenseFilter = saved.filter.licenses.first()
                exactLicenses = emptySet()
            } else {
                licenseFilter = null
                exactLicenses = saved.filter.licenses
            }
            val lo = saved.filter.minSizeBytes
            val hi = saved.filter.maxSizeBytes
            sizeFilter = when {
                lo == null && hi == 10_485_759L -> "<10MB"
                lo == 10_485_760L && hi == 52_428_800L -> "10–50MB"
                lo == 52_428_801L && hi == null -> ">50MB"
                else -> null
            }
            if (sizeFilter == null) {
                customSizeMin = lo
                customSizeMax = hi
            } else {
                customSizeMin = null
                customSizeMax = null
            }
            onlyInStore = false
            onlyExternal = false
            authorFilter = null
            state.markSavedSearchUsed(saved.id)
            savedFeedback = "已套用保存的搜索「${saved.name}」：" +
                saved.summary() + "。"
            Haptics.tick()
        }
        val conditionMeaningful = query.isNotBlank() || anyFilter
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("保存的搜索", style = MaterialTheme.typography.labelLarge)
            for (saved in state.savedSearches) {
                FilterChip(
                    selected = false,
                    onClick = { applySavedSearch(saved) },
                    label = { Text(saved.name) },
                    leadingIcon = if (saved.pinned) {
                        {
                            Icon(
                                Icons.Filled.PushPin,
                                contentDescription = "已置顶",
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
            FilterChip(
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
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
            if (state.savedSearches.isNotEmpty()) {
                FilterChip(
                    selected = false,
                    onClick = { showSavedManager = true },
                    label = { Text("管理") },
                )
            }
        }
        AnimatedVisibility(
visible = savedFeedback != null,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
            Text(
                savedFeedback ?: "",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(
                    horizontal = 16.dp, vertical = 2.dp,
                ),
            )
        }
        if (showSaveSearch) {
            AlertDialog(
                onDismissRequest = { showSaveSearch = false },
                title = { Text("保存当前搜索条件") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(
                            rememberScrollState(),
                        ),
                    ) {
                        Text(
                            "会保存关键词、分类、来源、许可证、" +
                                "体积、仅收藏和排序，下次点一下就套用。" +
                                if (onlyInStore ||
                                    authorFilter != null
                                ) {
                                    "注意：「仅店内下载」和作者筛选" +
                                        "不在保存范围内，这次不会存。"
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = saveSearchName,
                            onValueChange = {
                                saveSearchName = it
                                saveSearchError = null
                            },
                            placeholder = {
                                Text("起个名字，留空自动按条件生成")
                            },
                            singleLine = true,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Checkbox(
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
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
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
                        onClick = {
                            try {
                                val bounds = when (sizeFilter) {
                                    "<10MB" -> null to 10_485_759L
                                    "10–50MB" ->
                                        10_485_760L to 52_428_800L
                                    ">50MB" -> 52_428_801L to null
                                    else -> customSizeMin to customSizeMax
                                }
                                val saved = state.saveSearchCondition(
                                    name = saveSearchName,
                                    query = query,
                                    filter = CatalogSearchFilter(
                                        sources = sourceFilter
                                            ?.let { setOf(it) }
                                            ?: emptySet(),
                                        licenses = licenseFilter
                                            ?.let { setOf(it) }
                                            ?: exactLicenses,
                                        minSizeBytes = bounds.first,
                                        maxSizeBytes = bounds.second,
                                    ),
                                    favoritesOnly = favoritesOnly,
                                    category = categoryFilter,
                                    sort = sort.name,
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
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("保存") }
                },
                dismissButton = {
                    TextButton(onClick = { showSaveSearch = false }, shapes = ButtonDefaults.shapes()) {
                        Text("取消")
                    }
                },
            )
        }
        if (showSavedManager) {
            AlertDialog(
                onDismissRequest = { showSavedManager = false },
                title = { Text("管理保存的搜索") },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(
                            rememberScrollState(),
                        ),
                        verticalArrangement =
                            Arrangement.spacedBy(10.dp),
                    ) {
                        if (state.savedSearches.isEmpty()) {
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
                                                .size(16.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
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
                                        Arrangement.spacedBy(8.dp),
                                    verticalArrangement =
                                        Arrangement.spacedBy(8.dp),
                                ) {
                                    TextButton(onClick = {
                                        applySavedSearch(saved)
                                        showSavedManager = false
                                    }, shapes = ButtonDefaults.shapes()) { Text("套用") }
                                    TextButton(onClick = {
                                        state.toggleSavedSearchPin(
                                            saved.id,
                                        )
                                    }, shapes = ButtonDefaults.shapes()) {
                                        Text(
                                            if (saved.pinned) {
                                                "取消置顶"
                                            } else {
                                                "置顶"
                                            },
                                        )
                                    }
                                    TextButton(onClick = {
                                        state.deleteSavedSearch(
                                            saved.id,
                                        )
                                        savedFeedback =
                                            "已删除保存的搜索" +
                                                "「${saved.name}」。"
                                    }, shapes = ButtonDefaults.shapes()) { Text("删除") }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSavedManager = false }, shapes = ButtonDefaults.shapes()) {
                        Text("完成")
                    }
                },
            )
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = favoritesOnly,
                onClick = { favoritesOnly = !favoritesOnly; Haptics.tick() },
                label = { Text("仅收藏") },
                leadingIcon = {
                    Icon(
                        Icons.Filled.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
            )
            FilterChip(
                selected = onlyInStore,
                onClick = {
                    onlyInStore = !onlyInStore
                    if (onlyInStore) onlyExternal = false
                    Haptics.tick()
                },
                label = { Text("仅店内下载") },
            )
            FilterChip(
                selected = onlyExternal,
                onClick = {
                    onlyExternal = !onlyExternal
                    if (onlyExternal) onlyInStore = false
                    Haptics.tick()
                },
                label = {
                    Text(
                        "仅官方外链 " +
                            state.apps.count { it.isExternal },
                    )
                },
            )
            FilterChip(
                selected = onlyNotInstalled,
                onClick = {
                    onlyNotInstalled = !onlyNotInstalled
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看没装过 " + state.apps.count {
                            state.installed(it) == null
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyHasShots,
                onClick = {
                    onlyHasShots = !onlyHasShots
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看有截图 " + state.apps.count {
                            it.screenshots.isNotEmpty()
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyFreshWeek,
                onClick = {
                    onlyFreshWeek = !onlyFreshWeek
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看本周更新 " + state.apps.count {
                            isFreshThisWeek(it.publishedAt)
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyPermLight,
                onClick = {
                    onlyPermLight = !onlyPermLight
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看权限克制 " + state.apps.count {
                            isPermissionLight(it)
                        },
                    )
                },
            )
            // Permissive shortcut (v2.9.0): reuses the existing
            // license-family filter state, so this chip and the
            // 许可证 row below always agree and 清除筛选
            // turns both off together.
            FilterChip(
                selected = licenseFilter == "宽松",
                onClick = {
                    licenseFilter =
                        if (licenseFilter == "宽松") null else "宽松"
                    exactLicenses = emptySet()
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看许可证宽松 " + state.apps.count {
                            isPermissiveLicense(it)
                        },
                    )
                },
            )
            // Small-app shortcut (v3.0.0): reuses the existing
            // 体积 <10MB bucket state, so this chip and the
            // bucket chip below always agree and 清除筛选
            // turns both off together.
            FilterChip(
                selected = sizeFilter == "<10MB",
                onClick = {
                    sizeFilter =
                        if (sizeFilter == "<10MB") null else "<10MB"
                    customSizeMin = null
                    customSizeMax = null
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看小体积 " + state.apps.count {
                            isSmallApp(it)
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyShotRich,
                onClick = {
                    onlyShotRich = !onlyShotRich
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看截图齐全 " + state.apps.count {
                            isScreenshotRich(it)
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyProfile,
                onClick = {
                    onlyProfile = !onlyProfile
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看资料齐全 " + state.apps.count {
                            isProfileComplete(it)
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyDescRich,
                onClick = {
                    onlyDescRich = !onlyDescRich
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看介绍清楚 " + state.apps.count {
                            isDescriptionRich(it)
                        },
                    )
                },
            )
            FilterChip(
                selected = onlyPopular,
                onClick = {
                    onlyPopular = !onlyPopular
                    Haptics.tick()
                },
                label = {
                    Text(
                        "只看人气高 " + state.apps.count {
                            isPopularApp(it)
                        },
                    )
                },
            )
            for (bucket in listOf("<10MB", "10–50MB", ">50MB")) {
                FilterChip(
                    selected = sizeFilter == bucket,
                    onClick = {
                        sizeFilter =
                            if (sizeFilter == bucket) null else bucket
                        customSizeMin = null
                        customSizeMax = null
                        Haptics.tick()
                    },
                    label = { Text("体积 $bucket") },
                )
            }
            for (cat in CATEGORIES) {
                FilterChip(
                    selected = categoryFilter == cat,
                    onClick = {
                        categoryFilter = if (categoryFilter == cat) null else cat
                    },
                    label = { Text(cat) },
                )
            }
            for (src in listOf("GitHub", "F-Droid", "Tor 官方")) {
                val count = state.apps.count { it.sourceLabel == src }
                if (count == 0) continue
                FilterChip(
                    selected = sourceFilter == src,
                    onClick = {
                        sourceFilter =
                            if (sourceFilter == src) null else src
                        Haptics.tick()
                    },
                    label = { Text("$src $count") },
                )
            }
            if (anyFilter) {
                FilterChip(
                    selected = false,
                    onClick = {
                        favoritesOnly = false
                        onlyInStore = false
                        onlyExternal = false
                        onlyNotInstalled = false
                        onlyHasShots = false
                        onlyFreshWeek = false
                        onlyPermLight = false
                        onlyPopular = false
                        onlyShotRich = false
                        onlyProfile = false
                        onlyDescRich = false
                        sizeFilter = null
                        licenseFilter = null
                        sourceFilter = null
                        categoryFilter = null
                        authorFilter = null
                        exactLicenses = emptySet()
                        customSizeMin = null
                        customSizeMax = null
                        Haptics.tick()
                    },
                    label = { Text("清除筛选") },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                )
            }
        }
        // License-family row: plain families, counts included,
        // only families actually present in the catalog.
        val licenseFamilies = remember(state.apps) {
            listOf(
                "宽松", "弱传染性", "传染性", "其他",
            ).map { family ->
                family to state.apps.count {
                    licenseFamily(it.license) == family
                }
            }.filter { it.second > 0 }
        }
        if (licenseFamilies.size > 1) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("许可证", style = MaterialTheme.typography.labelLarge)
                for ((family, count) in licenseFamilies) {
                    FilterChip(
                        selected = licenseFilter == family,
                        onClick = {
                            licenseFilter =
                                if (licenseFilter == family) {
                                    null
                                } else {
                                    family
                                }
                            exactLicenses = emptySet()
                            Haptics.tick()
                        },
                        label = { Text("$family $count") },
                    )
                }
            }
        }
        val q = query.trim().lowercase()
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
        val exactLicenseFilter = remember(exactLicenses) {
            CatalogSearchFilter(licenses = exactLicenses)
        }
        val customSizeFilter = remember(customSizeMin, customSizeMax) {
            CatalogSearchFilter(
                minSizeBytes = customSizeMin,
                maxSizeBytes = customSizeMax,
            )
        }
        val baseResults = remember(
            state.apps, query, favoritesOnly, state.favorites,
            onlyInStore, onlyExternal, onlyNotInstalled,
            onlyHasShots, onlyFreshWeek, onlyPermLight,
            onlyPopular, onlyShotRich, onlyProfile, onlyDescRich,
            state.installedTick, sizeFilter, licenseFilter,
            exactLicenseFilter,
            customSizeFilter, sourceFilter, categoryFilter,
        ) {
            state.apps.filter { app ->
            (q.isEmpty() || SearchMatch.matches(query, app)) &&
                (!favoritesOnly || app.id in state.favorites) &&
                (!onlyInStore || !app.isExternal) &&
                (!onlyExternal || app.isExternal) &&
                (!onlyNotInstalled ||
                    state.installed(app) == null) &&
                (!onlyHasShots ||
                    app.screenshots.isNotEmpty()) &&
                (!onlyFreshWeek ||
                    isFreshThisWeek(app.publishedAt)) &&
                (!onlyPermLight ||
                    isPermissionLight(app)) &&
                (!onlyPopular || isPopularApp(app)) &&
                (!onlyShotRich || isScreenshotRich(app)) &&
                (!onlyProfile || isProfileComplete(app)) &&
                (!onlyDescRich || isDescriptionRich(app)) &&
                (sizeFilter == null || when (sizeFilter) {
                    "<10MB" -> app.apkSize in 1 until 10_485_760L
                    "10–50MB" ->
                        app.apkSize in 10_485_760L..52_428_800L
                    else -> app.apkSize > 52_428_800L
                }) &&
                (licenseFilter == null ||
                    licenseFamily(app.license) == licenseFilter) &&
                (exactLicenses.isEmpty() ||
                    exactLicenseFilter.matches(app)) &&
                (customSizeMin == null && customSizeMax == null ||
                    customSizeFilter.matches(app)) &&
                (sourceFilter == null || app.sourceLabel == sourceFilter) &&
                (categoryFilter == null || app.category == categoryFilter)
            }
        }
        // Author aggregation chips (v0.8.0): who made the matches,
        // biggest first; tap to see only that author's apps.
        val authorGroups = remember(baseResults) {
            baseResults
                .filter { it.author.isNotBlank() }
                .groupBy { it.author }
                .entries
                .sortedByDescending { it.value.size }
                .take(12)
        }
        if (authorGroups.size > 1 || authorFilter != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("按作者", style = MaterialTheme.typography.labelLarge)
                for ((author, authored) in authorGroups) {
                    FilterChip(
                        selected = authorFilter == author,
                        onClick = {
                            authorFilter =
                                if (authorFilter == author) null else author
                            Haptics.tick()
                        },
                        label = { Text("$author · ${authored.size} 个") },
                    )
                }
                if (authorFilter != null &&
                    authorGroups.none { it.key == authorFilter }
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { authorFilter = null },
                        label = { Text("$authorFilter · 清除") },
                    )
                }
            }
        }
        val authorFiltered = remember(baseResults, authorFilter) {
            baseResults.filter { app ->
                authorFilter == null || app.author == authorFilter
            }
        }
        val results = remember(authorFiltered, sort, query) {
            when {
            // Default + a query = relevance order (exact and
            // initials hits first, fuzzy typo hits last).
            sort == SortMode.DEFAULT && q.isNotEmpty() ->
                SearchMatch.search(authorFiltered, query)
            sort == SortMode.COMBINED ->
                authorFiltered.sortedCatalog(
                    CatalogSortMode.COMBINED, query,
                )
            else -> sortApps(authorFiltered, sort)
            }
        }
        // "Did you mean" for typo'd queries with no/weak hits.
        val suggestions = remember(results, query, state.apps) {
            if (results.isEmpty() && query.isNotBlank()) {
                SearchMatch.suggestions(state.apps, query)
            } else {
                emptyList()
            }
        }
        Text(
            "找到 ${results.size} 个" + if (anyFilter) {
                "（筛选：" + listOfNotNull(
                    if (favoritesOnly) "仅收藏" else null,
                    if (onlyInStore) "仅店内下载" else null,
                    if (onlyExternal) "仅官方外链" else null,
                    if (onlyNotInstalled) "只看没装过" else null,
                    if (onlyHasShots) "只看有截图" else null,
                    if (onlyFreshWeek) "只看本周更新" else null,
                    if (onlyPermLight) "只看权限克制" else null,
                    if (onlyPopular) "只看人气高" else null,
                    if (onlyShotRich) "只看截图齐全" else null,
                    if (onlyProfile) "只看资料齐全" else null,
                    if (onlyDescRich) "只看介绍清楚" else null,
                    sizeFilter?.let { "体积 $it" },
                    licenseFilter?.let { "许可证 $it" },
                    exactLicenses.takeIf { it.isNotEmpty() }
                        ?.joinToString("/")?.let { "许可证 $it" },
                    if (customSizeMin != null ||
                        customSizeMax != null
                    ) {
                        "体积范围"
                    } else {
                        null
                    },
                    sourceFilter,
                    categoryFilter,
                    authorFilter,
                ).joinToString(" + ") + "）"
            } else {
                ""
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
        )
        if (sort == SortMode.ACTIVITY ||
            sort == SortMode.COMBINED
        ) {
            Text(
                if (sort == SortMode.ACTIVITY) {
                    "活跃优先：最近还在更新、星标高、质量分" +
                        "高的排前面，久未更新的往后沉。"
                } else {
                    "质量+活跃：质量分和活跃度一起算，" +
                        "搜了关键词时越相关的越靠前。"
                } + if (results.isNotEmpty()) {
                    "排第一的「" + results.first().name +
                        "」活跃度 " +
                        catalogActivityScore(results.first()) +
                        " 分（满分约 100）。"
                } else {
                    ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = 16.dp, vertical = 2.dp,
                ),
            )
        }
        if (suggestions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "你是不是想搜",
                    style = MaterialTheme.typography.labelLarge,
                )
                for (suggestion in suggestions) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            query = suggestion.name
                            Haptics.tick()
                        },
                        label = { Text(suggestion.name) },
                    )
                }
            }
        }
        AnimatedContent(
            targetState = results.isEmpty(),
            label = "search-results",
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        ) { empty ->
        if (empty) {
            // No-result rescue (v2.4.0): never a dead end — clear
            // filters in one tap, hot words, and the most-starred
            // apps to keep browsing. Whole column scrolls.
            Column(
                modifier = Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                EmptyState(
                    icon = Icons.Filled.SearchOff,
                    title = if (favoritesOnly &&
                        state.favorites.isEmpty()
                    ) {
                        "你还没收藏任何 App"
                    } else {
                        "没找到「$query」"
                    },
                    subtitle = if (anyFilter) {
                        "现在开着筛选，符合的没有了。点下面" +
                            "「清除筛选看全部」，或者换个关键词。"
                    } else {
                        "换个关键词试试，拼音首字母和打错" +
                            "一两个字也能找。也可以先逛逛下面这些。"
                    },
                    actionLabel = if (anyFilter) {
                        "清除筛选看全部"
                    } else {
                        null
                    },
                    onAction = if (anyFilter) {
                        {
                            favoritesOnly = false
                            onlyInStore = false
                            onlyExternal = false
                            onlyNotInstalled = false
                            onlyHasShots = false
                            onlyFreshWeek = false
                            onlyPermLight = false
                            onlyPopular = false
                            onlyShotRich = false
                            onlyProfile = false
                            onlyDescRich = false
                            sizeFilter = null
                            licenseFilter = null
                            sourceFilter = null
                            categoryFilter = null
                            authorFilter = null
                            exactLicenses = emptySet()
                            customSizeMin = null
                            customSizeMax = null
                            Haptics.tick()
                        }
                    } else {
                        null
                    },
                )
                Text(
                    "热门搜索",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (kw in listOf(
                        "浏览器", "播放器", "下载", "密码",
                        "聊天", "文件", "键盘",
                    )) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                query = kw
                                Haptics.tick()
                            },
                            label = { Text(kw) },
                        )
                    }
                }
                Text(
                    "大家都在用",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                val popular = remember(state.apps) {
                    state.apps.filter { it.stars != null }
                        .sortedByDescending { it.stars ?: 0L }
                        .take(5)
                }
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
                Spacer(Modifier.height(24.dp))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(results, key = { it.id }, contentType = { "app" }) { app ->
                    AppRow(
                        modifier = Modifier.animateItem(),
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
    val entries = state.downloads.entries.toList()
    val downloading = entries.mapNotNull {
        (it.value as? DownloadState.Downloading)?.let { d -> it.key to d }
    }
    val queuedIds = entries.filter { it.value == DownloadState.Queued }
        .map { it.key }
    val verifying = entries.count { it.value == DownloadState.Verifying }
    val ready = entries.count {
        it.value is DownloadState.ReadyToInstall
    }
    val active = downloading.size + queuedIds.size + verifying
    if (active == 0 && ready == 0) return
    val doneBytes = downloading.sumOf { it.second.doneBytes }
    val queuedBytes = queuedIds.sumOf { id ->
        state.apps.firstOrNull { it.id == id }?.apkSize ?: 0L
    }
    val totalBytes = downloading.sumOf {
        maxOf(it.second.totalBytes, it.second.doneBytes)
    } + queuedBytes
    val speed = downloading.sumOf { it.second.bytesPerSecond }
    val fraction = if (totalBytes > 0) {
        (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f)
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
                .coerceAtLeast(0L) / speed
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
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            active > 0 ->
                                "正在批量更新：下载中 ${downloading.size} 个" +
                                    if (queuedIds.isNotEmpty()) {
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
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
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
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                    }
                }
                if (downloading.isNotEmpty() ||
                    queuedIds.isNotEmpty()
                ) {
                    androidx.compose.material3.TextButton(
                        onClick = {
                            if (state.pausedAll) {
                                state.resumePausedDownloads()
                            } else {
                                state.pauseAllDownloads()
                            }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            if (state.pausedAll) {
                                Icons.Filled.PlayArrow
                            } else {
                                Icons.Filled.Pause
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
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
                            val ids = (downloading.map { it.first } +
                                queuedIds).toSet()
                            state.apps.filter { it.id in ids }
                                .forEach { state.cancelDownload(it) }
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) { Text("全部取消") }
                }
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth().height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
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

/** Updates ordering (v0.8.0): by package size or release time. */
enum class UpdateSort(val label: String) {
    DEFAULT("默认"),
    SIZE_DESC("体积大到小"),
    SIZE_ASC("体积小到大"),
    NEWEST("最近发布"),
    OLDEST("最早发布"),
}

fun sortUpdates(
    apps: List<CatalogApp>,
    mode: UpdateSort,
): List<CatalogApp> = when (mode) {
    UpdateSort.DEFAULT -> apps
    UpdateSort.SIZE_DESC -> apps.sortedByDescending { it.apkSize }
    UpdateSort.SIZE_ASC -> apps.sortedBy {
        if (it.apkSize > 0) it.apkSize else Long.MAX_VALUE
    }
    UpdateSort.NEWEST -> apps.sortedByDescending { it.publishedAt ?: "" }
    UpdateSort.OLDEST -> apps.sortedBy {
        it.publishedAt?.takeIf { d -> d.isNotBlank() } ?: "9999"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onOpenChangelog: () -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = { Text("更新", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = {
                    state.refreshInstalled()
                    state.refresh()
                }) {
                    Icon(Icons.Filled.Refresh, contentDescription = "重新检测")
                }
            },
        )
        // Reading installedTick makes this recompose after installs.
        @Suppress("UNUSED_EXPRESSION")
        state.installedTick
        val installedApps = state.apps.filter { state.installed(it) != null }
        val updates = installedApps.filter { app ->
            val info = state.installed(app)
            info != null && hasUpdate(app, info) &&
                app.id !in state.ignoredUpdates
        }
        val ignored = installedApps.filter { app ->
            val info = state.installed(app)
            info != null && hasUpdate(app, info) &&
                app.id in state.ignoredUpdates
        }
        val upToDate = installedApps.filter { app ->
            app !in updates && app !in ignored
        }
        var updateSort by remember { mutableStateOf(UpdateSort.DEFAULT) }
        var onlyUpdatable by remember { mutableStateOf(true) }
        var updateFilter by remember { mutableStateOf("all") }
        var favUpdatesOnly by remember { mutableStateOf(false) }
        var freshUpdatesOnly by remember { mutableStateOf(false) }
        var permLightUpdatesOnly by remember { mutableStateOf(false) }
        var permissiveUpdatesOnly by remember { mutableStateOf(false) }
        var smallUpdatesOnly by remember { mutableStateOf(false) }
        var popularUpdatesOnly by remember { mutableStateOf(false) }
        var shotRichUpdatesOnly by remember { mutableStateOf(false) }
        var profileUpdatesOnly by remember { mutableStateOf(false) }
        var descRichUpdatesOnly by remember { mutableStateOf(false) }
        val sortedUpdates = sortUpdates(updates, updateSort)
        val sortedIgnored = sortUpdates(ignored, updateSort)
        val sortedUpToDate = sortUpdates(upToDate, updateSort)
        BatchProgressCard(state)
        if (updates.isNotEmpty() || ignored.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Text(
                    "想一次看完所有更新说明？",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenChangelog,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("更新日志聚合") }
            }
        }
        if (installedApps.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = onlyUpdatable,
                    onClick = {
                        onlyUpdatable = !onlyUpdatable
                        Haptics.tick()
                    },
                    label = { Text("只看可更新") },
                )
                for (mode in UpdateSort.entries) {
                    FilterChip(
                        selected = updateSort == mode,
                        onClick = {
                            updateSort = mode
                            Haptics.tick()
                        },
                        label = { Text(mode.label) },
                    )
                }
            }
        }
        if (updates.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val options = listOf(
                    "all" to ("全部更新 " + updates.size),
                    "instore" to ("店内可直接更新 " +
                        updates.count { !it.isExternal }),
                    "external" to ("官方外链更新 " +
                        updates.count { it.isExternal }),
                )
                FilterChip(
                    selected = favUpdatesOnly,
                    onClick = {
                        favUpdatesOnly = !favUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看收藏的更新 " + updates.count {
                                it.id in state.favorites
                            },
                        )
                    },
                )
                FilterChip(
                    selected = freshUpdatesOnly,
                    onClick = {
                        freshUpdatesOnly = !freshUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看本周发布的更新 " + updates.count {
                                isFreshThisWeek(it.publishedAt)
                            },
                        )
                    },
                )
                FilterChip(
                    selected = permLightUpdatesOnly,
                    onClick = {
                        permLightUpdatesOnly =
                            !permLightUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看权限克制的更新 " +
                                updates.count {
                                    isPermissionLight(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = permissiveUpdatesOnly,
                    onClick = {
                        permissiveUpdatesOnly =
                            !permissiveUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看许可证宽松的更新 " +
                                updates.count {
                                    isPermissiveLicense(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = smallUpdatesOnly,
                    onClick = {
                        smallUpdatesOnly = !smallUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看小体积的更新 " +
                                updates.count {
                                    isSmallApp(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = popularUpdatesOnly,
                    onClick = {
                        popularUpdatesOnly =
                            !popularUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看人气高的更新 " +
                                updates.count {
                                    isPopularApp(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = shotRichUpdatesOnly,
                    onClick = {
                        shotRichUpdatesOnly =
                            !shotRichUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看截图齐全的更新 " +
                                updates.count {
                                    isScreenshotRich(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = profileUpdatesOnly,
                    onClick = {
                        profileUpdatesOnly =
                            !profileUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看资料齐全的更新 " +
                                updates.count {
                                    isProfileComplete(it)
                                },
                        )
                    },
                )
                FilterChip(
                    selected = descRichUpdatesOnly,
                    onClick = {
                        descRichUpdatesOnly =
                            !descRichUpdatesOnly
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            "只看介绍清楚的更新 " +
                                updates.count {
                                    isDescriptionRich(it)
                                },
                        )
                    },
                )
                for ((value, label) in options) {
                    FilterChip(
                        selected = updateFilter == value,
                        onClick = {
                            updateFilter = value
                            Haptics.tick()
                        },
                        label = { Text(label) },
                    )
                }
            }
        }
        val shownUpdates = sortedUpdates.filter { app ->
            (!favUpdatesOnly || app.id in state.favorites) &&
            (!freshUpdatesOnly ||
                isFreshThisWeek(app.publishedAt)) &&
            (!permLightUpdatesOnly ||
                isPermissionLight(app)) &&
            (!permissiveUpdatesOnly ||
                isPermissiveLicense(app)) &&
            (!smallUpdatesOnly || isSmallApp(app)) &&
            (!popularUpdatesOnly || isPopularApp(app)) &&
            (!shotRichUpdatesOnly || isScreenshotRich(app)) &&
            (!profileUpdatesOnly || isProfileComplete(app)) &&
            (!descRichUpdatesOnly || isDescriptionRich(app)) &&
            when (updateFilter) {
                "instore" -> !app.isExternal
                "external" -> app.isExternal
                else -> true
            }
        }
        val inStoreUpdates = updates.filter { !it.isExternal }
        val externalUpdates = updates.filter { it.isExternal }
        when {
            updates.isEmpty() && onlyUpdatable -> {
                EmptyState(
                    icon = Icons.Filled.CheckCircle,
                    title = "都已经是最新版",
                    subtitle = if (installedApps.isEmpty()) {
                        "你还没装过目录里的 App，去首页逛逛吧。"
                    } else {
                        "目录里你装了 ${installedApps.size} 个 App，暂时没有新版。" +
                            if (ignored.isNotEmpty()) {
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
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "summary") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (updates.isEmpty()) {
                                    "没有可更新的，下面是你装的全部 App"
                                } else {
                                    "${updates.size} 个 App 有新版" +
                                        if (inStoreUpdates.isNotEmpty()) {
                                            "，店内可直接更新 " +
                                                inStoreUpdates.size +
                                                " 个共 " +
                                                com.tuxunopen.android
                                                    .data.formatSize(
                                                        inStoreUpdates
                                                            .sumOf {
                                                                it.apkSize
                                                            },
                                                    )
                                        } else {
                                            ""
                                        } +
                                        if (externalUpdates
                                                .isNotEmpty()
                                        ) {
                                            "；官方外链 " +
                                                externalUpdates.size +
                                                " 个要去官方页下"
                                        } else {
                                            ""
                                        }
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            val batchUpdates =
                                inStoreUpdates.filter {
                                    (!favUpdatesOnly ||
                                        it.id in state.favorites) &&
                                        (!freshUpdatesOnly ||
                                            isFreshThisWeek(
                                                it.publishedAt,
                                            )) &&
                                        (!permLightUpdatesOnly ||
                                            isPermissionLight(it)) &&
                                        (!permissiveUpdatesOnly ||
                                            isPermissiveLicense(it)) &&
                                        (!smallUpdatesOnly ||
                                            isSmallApp(it)) &&
                                        (!popularUpdatesOnly ||
                                            isPopularApp(it)) &&
                                        (!shotRichUpdatesOnly ||
                                            isScreenshotRich(it)) &&
                                        (!profileUpdatesOnly ||
                                            isProfileComplete(it)) &&
                                        (!descRichUpdatesOnly ||
                                            isDescriptionRich(it))
                                }
                            if (batchUpdates.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        batchUpdates.forEach {
                                            state.download(it)
                                        }
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        (when {
                                            descRichUpdatesOnly ->
                                                "更新介绍清楚的（店内 "
                                            profileUpdatesOnly ->
                                                "更新资料齐全的（店内 "
                                            shotRichUpdatesOnly ->
                                                "更新截图齐全的（店内 "
                                            popularUpdatesOnly ->
                                                "更新人气高的（店内 "
                                            smallUpdatesOnly ->
                                                "更新小体积的（店内 "
                                            permissiveUpdatesOnly ->
                                                "更新许可证宽松的（店内 "
                                            permLightUpdatesOnly ->
                                                "更新权限克制的（店内 "
                                            freshUpdatesOnly ->
                                                "更新本周发布的（店内 "
                                            favUpdatesOnly ->
                                                "更新收藏的（店内 "
                                            else -> "全部更新（店内 "
                                        }) +
                                            batchUpdates.size +
                                            " 个）",
                                    )
                                }
                            }
                        }
                        if (updates.isNotEmpty()) {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    state.setIgnored(
                                        state.ignoredUpdates +
                                            updates.map { it.id }.toSet(),
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("这些都先不更新") }
                        }
                    }
                    if (updates.isNotEmpty() &&
                        shownUpdates.isEmpty()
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
                    items(shownUpdates, key = { it.id }, contentType = { "app" }) { app ->
                        val info = state.installed(app)
                        Column(modifier = Modifier.animateItem()) {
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
                                    modifier = Modifier.padding(start = 8.dp, top = 4.dp),
                                )
                            }
                            androidx.compose.material3.TextButton(
                                onClick = { state.toggleIgnored(app) },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("这个先不更新") }
                        }
                    }
                    if (ignored.isNotEmpty()) {
                        item(key = "ignored-title") {
                            Column {
                                SectionTitle("已忽略的更新")
                                androidx.compose.material3.TextButton(
                                    onClick = { state.setIgnored(emptySet()) },
                                    shapes = ButtonDefaults.shapes(),
                                ) { Text("全部恢复提醒") }
                            }
                        }
                        items(sortedIgnored, key = { "ig-" + it.id }, contentType = { "app" }) { app ->
                            Column(modifier = Modifier.animateItem()) {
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
                                    shapes = ButtonDefaults.shapes(),
                                ) { Text("恢复提醒") }
                            }
                        }
                    }
                    if (!onlyUpdatable && sortedUpToDate.isNotEmpty()) {
                        item(key = "uptodate-title") {
                            SectionTitle("已是最新版")
                        }
                        items(
                            sortedUpToDate,
                            key = { "ok-" + it.id },
                        ) { app ->
                            Column(modifier = Modifier.animateItem()) {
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
                                    text = "已装 " +
                                        (state.installed(app)
                                            ?.versionName ?: "最新版") +
                                        "，暂时没有新版",
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        start = 8.dp, top = 4.dp,
                                    ),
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
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton-alpha",
    )
    val block = MaterialTheme.colorScheme.surfaceContainerHigh
        .copy(alpha = alpha)
    Column(
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            "正在加载目录…",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box(
            modifier = Modifier.fillMaxWidth().height(72.dp)
                .clip(MaterialTheme.shapes.large).background(block),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier.weight(1f).height(96.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(block),
            )
            Box(
                modifier = Modifier.weight(1f).height(96.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(block),
            )
        }
        repeat(6) {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme
                        .surfaceContainerLow,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.size(52.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(block),
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.55f)
                                .height(18.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(block),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(0.85f)
                                .height(14.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(block),
                        )
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(0.4f)
                                .height(12.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(block),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier.width(72.dp).height(40.dp)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(block),
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

/**
 * First-launch onboarding (v1.0.0): four plain-language pages,
 * skip any time, finish on the last page. Shown once; the seen
 * flag lives in UiPrefsStore (existing users who already saw the
 * old welcome card are not shown it again).
 */
@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = listOf(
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
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val page = pagerState.currentPage
    Column(
        modifier = Modifier.fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = {
                Haptics.tick()
                onFinish()
            }, shapes = ButtonDefaults.shapes()) { Text("跳过") }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { index ->
            val (icon, title, body) = pages[index]
            Column(
                modifier = Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier.size(120.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer,
                        ),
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
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            for (i in pages.indices) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (i == page) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (i == page) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainerHigh
                            },
                        ),
                )
            }
        }
        Button(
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
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Text(
                if (page >= pages.lastIndex) "开始逛商店" else "下一页",
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
