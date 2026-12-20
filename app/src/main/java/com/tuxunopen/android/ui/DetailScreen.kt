@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.trimEndDirect
import com.tuxunopen.android.data.stripMdLinksDirect
import com.tuxunopen.android.data.stripMdBulletDirect
import com.tuxunopen.android.data.replaceDirect
import com.tuxunopen.android.data.isBlankDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isNullOrBlankDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.startsWithDirect
import com.tuxunopen.android.data.removePrefixDirect
import com.tuxunopen.android.data.equalsIgnoreCaseDirect
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.coerceAtMostDirect
import com.tuxunopen.android.data.minDirect
import com.tuxunopen.android.data.maxDirect
import com.tuxunopen.android.data.containsDirect
import com.tuxunopen.android.data.linesDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.getOrPutDirect
import com.tuxunopen.android.data.removeAtDirect
import com.tuxunopen.android.data.mutableListOfDirect
import com.tuxunopen.android.data.buildStringDirect
import com.tuxunopen.android.data.alsoDirect

// Perf (v10.12.0): same-author + related scanned
// the whole catalog on every detail open, so
// backing out and re-entering (or hopping between
// recommendations and back) paid it again. The
// last eight details are kept, keyed by the
// catalog list's identity; a refresh clears them.
// Same rows, same order, same caps.
private object DetailRelatedCache {
    private var source: List<CatalogApp>? = null
    private val entries = LinkedHashMap<
        String,
        Pair<List<CatalogApp>, List<Pair<CatalogApp, Int>>>,
    >()

    fun get(
        apps: List<CatalogApp>,
        id: String,
    ): Pair<
        List<CatalogApp>,
        List<Pair<CatalogApp, Int>>,
    >? {
        if (source !== apps) {
            source = apps
            entries.clear()
            return null
        }
        return entries[id]
    }

    fun put(
        apps: List<CatalogApp>,
        id: String,
        value: Pair<
            List<CatalogApp>,
            List<Pair<CatalogApp, Int>>,
        >,
    ) {
        if (source !== apps) {
            source = apps
            entries.clear()
        }
        entries[id] = value
        while (entries.size > 8) {
            entries.remove(entries.keys.first())
        }
    }
}

/**
 * Detail page, written for people who have never heard of GitHub:
 * big icon, plain words, one obvious install button, and the technical
 * source/license facts tucked into a friendly expandable card.
 * Whole page is one scrollable column.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    state: StoreState,
    app: CatalogApp,
    onApp: (CatalogApp) -> Unit,
    onCompare: () -> Unit = {},
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val installed = state.installed(app)
    val download = state.downloads[app.id] ?: DownloadState.Idle
    // State restore (v7.7.0): expanded 技术细节/版本历史
    // survive back and process restore, per app.
    var techExpanded by rememberSaveable(app.id) {
        mutableStateOf(false)
    }
    var historyExpanded by rememberSaveable(app.id) {
        mutableStateOf(false)
    }
    var showShareCard by rememberFalseState(app.id)

    Column(modifier = SharedFillMaxSize) {
        // Small top bar (v3.4.0): the medium collapsing bar
        // squashed the intro text under the title on device.
        TopAppBar(
            colors = appTopAppBarColors(),
            // 大换新 (v6.98.0): long names ellipsize in
            // the top bar instead of squeezing controls.
            title = {
                Text(
                    app.name,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style
                        .TextOverflow.Ellipsis,
                )
            },
            navigationIcon = {
                IconButton(colors = appIconButtonColors(), onClick = onBack, shapes = appIconButtonShapes()) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
            windowInsets = appTopAppBarWindowInsets(),
        )
        // Landscape / wide two-pane (v1.1.0): summary + install
        // pinned left, details scroll right. Portrait keeps the
        // single scroll column exactly as before.
        BoxWithConstraints(modifier = SharedFillMaxSize) {
            val wide = maxWidth >= 720.dp
            Row(modifier = SharedFillMaxSize) {
                if (wide) {
                    Column(
                        modifier = Modifier.weight(0.38f)
                            .fillMaxHeight()
                            .verticalScrollWithScrollbar()
                            .padding(
                                start = 16.dp, end = 4.dp,
                                top = 12.dp, bottom = 12.dp,
                            ),
                        verticalArrangement =
                            SpacedBy14,
                    ) {
                        Card(
                            modifier = SharedFillMaxWidth,
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
                        ) {
                            Column(
                                modifier = SharedPadding22,
                            ) {
                                AppIcon(app, size = 96)
                                Spacer(SharedHeight14)
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .onSurface,
                                )
                                Text(
                                    "作者：${app.author}",
                                    style = MaterialTheme.typography
                                        .bodyLarge,
                                    color = MaterialTheme.colorScheme
                                        .onSurface,
                                )
                                SourceBadge(app)
                                Text(
                                    app.intro.ifBlankDirect {
                                        app.description
                                    },
                                    style = MaterialTheme.typography
                                        .bodyLarge,
                                    color = MaterialTheme.colorScheme
                                        .onSurface,
                                )
                                Spacer(SharedHeight18)
                                InstallButton(
                                    app = app,
                                    installed = installed,
                                    download = download,
                                    onDownload = {
                                        state.download(app)
                                    },
                                    onInstall = { state.install(app) },
                                    onOpen = { state.open(app) },
                                    onCancel = {
                                        state.cancelDownload(app)
                                    },
                                    modifier = SharedFillMaxWidth,
                                )
                                if (state.pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        DownloadState.Queued)
                                ) {
                                    Spacer(SharedHeight10)
                                    Text(
                                        "已全部暂停，进度保留着，" +
                                            "去下载队列点「继续全部」" +
                                            "接着下。",
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurface,
                                    )
                                }
                                Spacer(SharedHeight8)
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        colors = appIconButtonColors(),
                                        onClick = {
                                            state.toggleFavorite(app)
                                        },
                                        shapes = appIconButtonShapes(),
                                    ) {
                                        Icon(
                                            if (app.id in
                                                state.favorites
                                            ) {
                                                Icons.Filled.Favorite
                                            } else {
                                                Icons.Filled
                                                    .FavoriteBorder
                                            },
                                            contentDescription =
                                                if (app.id in
                                                    state.favorites
                                                ) {
                                                    "取消收藏"
                                                } else {
                                                    "收藏"
                                                },
                                            tint = MaterialTheme
                                                .colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        if (app.id in state.favorites) {
                                            "已收藏"
                                        } else {
                                            "收藏这个 App"
                                        },
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
        Column(
            modifier = Modifier
                .weight(if (wide) 0.62f else 1f)
                .fillMaxHeight()
                .verticalScrollWithScrollbar()
                .then(SharedPaddingH16V12),
            verticalArrangement = SpacedBy14,
        ) {
            if (!wide) {
            // Hero: who this app is, at a glance.
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
            ) {
                Column(modifier = SharedPadding22) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app, size = 96)
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                app.name,
                                style = sharedTextStyle(5, FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(SharedHeight2)
                            Text(
                                "作者：${app.author}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            SourceBadge(app)
                        }
                    }
                    Spacer(SharedHeight14)
                    Text(
                        app.intro.ifBlankDirect { app.description },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(SharedHeight18)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InstallButton(
                            app = app,
                            installed = installed,
                            download = download,
                            onDownload = { state.download(app) },
                            onInstall = { state.install(app) },
                            onOpen = { state.open(app) },
                            onCancel = { state.cancelDownload(app) },
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(SharedWidth4)
                        val shareContext =
                            androidx.compose.ui.platform.LocalContext.current
                        IconButton(colors = appIconButtonColors(), onClick = {
                            Haptics.tick()
                            shareContext.safeStartActivity(
                                android.content.Intent.createChooser(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_SEND,
                                    ).applyDirect {
                                        type = "text/plain"
                                        putExtra(
                                            android.content.Intent.EXTRA_SUBJECT,
                                            app.name + " · 开源 App",
                                        )
                                        putExtra(
                                            android.content.Intent.EXTRA_TEXT,
                                            shareText(app),
                                        )
                                    },
                                    "分享 ${app.name}",
                                ),
                            )
                        }, shapes = appIconButtonShapes()) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = "分享 ${app.name}",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(colors = appIconButtonColors(), onClick = { state.toggleFavorite(app) }, shapes = appIconButtonShapes()) {
                            AnimatedContent(
                                targetState = app.id in state.favorites,
                                label = "favorite",
                            transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
                            ) { fav ->
                                Icon(
                                    if (fav) {
                                        Icons.Filled.Favorite
                                    } else {
                                        Icons.Filled.FavoriteBorder
                                    },
                                    contentDescription = if (fav) {
                                        "取消收藏"
                                    } else {
                                        "收藏"
                                    },
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    if (download is DownloadState.Failed) {
                        Spacer(SharedHeight10)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(SharedWidth6)
                            Text(
                                download.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (installed != null || app.isExternal) {
                        Spacer(SharedHeight10)
                        Text(
                            if (installed != null) {
                                "已装 ${installed.versionName ?: "一个版本"}"
                            } else {
                                "许可证不允许店内下载，去官方页面获取"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }

            // Perf (v6.32.0): date chip text is a pure
            // function of the catalog entry; remember it
            // instead of re-formatting on every
            // recomposition (download progress recomposes
            // this page often). Text unchanged.
            val dateChip = remember(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity + day bucket
                // (the age text rolls at midnight);
                // same text.
                detailDateChipCached(app)
            }
            // Plain facts as info chips: version / size / updated /
            // category. FlowRow wraps long version names instead of
            // squeezing them off-screen (v1.8.0 audit).
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                InfoChip("版本 ${app.versionName}", Icons.Filled.NewReleases)
                // No 官方外链 chip (v4.1.0): the hero button and
                // license note already say it; a third copy only
                // wrapped the chip row on narrow screens.
                if (!app.isExternal) {
                    InfoChip(formatSize(app.apkSize), Icons.Filled.Scale)
                }
                InfoChip(
                    dateChip,
                    Icons.Filled.CalendarMonth,
                )
                InfoChip(app.category, Icons.Filled.Folder)
            }

            }
            // GitHub star (v6.85.0): GitHub-sourced apps only,
            // the button hides itself for other sources.
            GitHubStarButton(app)
            // Intro already shown at the top; the 介绍 section
            // only carries what the intro does not repeat.
            // Perf (v6.32.0): long descriptions were
            // re-trimmed and re-compared on every
            // recomposition; pure function of the entry,
            // compute once. Text unchanged.
            val restDescription = remember(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity; same text.
                detailRestCached(app)
            }
            if (restDescription.isNotBlankDirect()) {
                SectionTitle("介绍")
                Text(
                    restDescription,
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            // Compact actions (v3.4.0 redesign): compare and
            // subscriptions as small chips, not essay cards.
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = app.id in state.compareIds,
                    onClick = {
                        if (app.id in state.compareIds &&
                            state.compareIds.size >= 2
                        ) {
                            onCompare()
                        } else {
                            state.toggleCompare(app)
                        }
                        Haptics.tick()
                    },
                    label = {
                        Text(
                            when {
                                app.id in state.compareIds &&
                                    state.compareIds.size >= 2 ->
                                    "看对比"
                                app.id in state.compareIds ->
                                    "已加入对比"
                                else -> "加入对比"
                            },
                        )
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, app.id in state.compareIds),
                    shapes = appFilterChipShapes(),
                )
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = app.id in state.subscriptions,
                    onClick = {
                        state.toggleSubscription(app)
                        Haptics.tick()
                    },
                    label = { Text("更新提醒") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, app.id in state.subscriptions),
                    shapes = appFilterChipShapes(),
                )
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = state.isCatalogSubscribed(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    ),
                    onClick = {
                        state.toggleCatalogSubscription(
                            CatalogSubscriptionKind.AUTHOR, app.author,
                        )
                        Haptics.tick()
                    },
                    label = { Text("关注作者") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, state.isCatalogSubscribed(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    )),
                    shapes = appFilterChipShapes(),
                )
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = false,
                    onClick = {
                        showShareCard = true
                        Haptics.tick()
                    },
                    label = { Text("分享卡片") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, false),
                    shapes = appFilterChipShapes(),
                )
            }
            if (showShareCard) {
                ShareCardDialog(state, app) { showShareCard = false }
            }
            if (app.screenshots.isNotEmptyDirect()) {
                SectionTitle("截图")
                var viewerIndex by remember(app.id) {
                    mutableStateOf<Int?>(null)
                }
                // Slim (v5.9.0): lazy row instead of an eager
                // Row, so opening a detail page only composes
                // the screenshots on screen, not all of them.
                // Look, spacing and tap-to-fullscreen unchanged.
                ScrollbarLazyRow(
                    modifier = SharedFillMaxWidth,
                    horizontalArrangement = PageSpacedBy10,
                ) {
                    items(
                        app.screenshots.size,
                        key = { "shot-" + it },
                        contentType = { "shot" },
                    ) { index ->
                        val shot = app.screenshots[index]
                        Card(
                            onClick = {
                                viewerIndex = index
                                Haptics.tick()
                            },
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
                        ) {
                            RemoteImage(
                                url = shot,
                                // Fit, not Crop (v2.4.0): landscape
                                // screenshots were cropped into a
                                // portrait strip; show them whole.
                                modifier = Modifier
                                    .widthIn(min = 180.dp, max = 240.dp)
                                    .heightIn(min = 180.dp, max = 300.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                contentDescription = app.name +
                                    " 截图 ${index + 1}，点按全屏看",
                            )
                        }
                    }
                }
                viewerIndex?.letDirect { startIndex ->
                    ScreenshotGallery(
                        screenshots = app.screenshots,
                        startIndex = startIndex,
                        appName = app.name,
                        onDismiss = { viewerIndex = null },
                    )
                }
            }
            // No screenshots = no section at all (v4.1.0): a
            // title-less "官方暂时没放截图。" line only took
            // space on 19 of 56 detail pages.

            // Source & license in plain words; technical details expandable.
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = appCardColors(MaterialTheme.colorScheme.surfaceContainer), elevation = appCardElevation(),
            ) {
                Column(modifier = SharedPadding18) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(SharedWidth8)
                        Text(
                            "信息",
                            style = sharedTextStyle(2, FontWeight.Bold),
                        )
                    }
                    Spacer(SharedHeight4)
                    HelpRow(
                        label = "开源许可证",
                        value = app.licenseName +
                            if (app.license.isNotBlankDirect()) "（${app.license}）" else "",
                        helpTitle = app.licenseName,
                        helpBody = licenseExplanation(app.license),
                    )
                    if (app.stars != null) {
                        HelpRow(
                            label = "星标",
                            value = "★ ${formatStars(app.stars)}" +
                                (app.forks?.letDirect { " · 被复制 ${formatStars(it)} 次" } ?: ""),
                            helpTitle = "星标是什么？",
                            helpBody = "星标就是 GitHub 上的点赞收藏：多少人给这个项目点过星。" +
                                "星越多，通常说明用的人越多、越受认可；" +
                                "但星多不等于绝对安全，所以商店还会核对来源、许可证和安装包。",
                        )
                    }
                    HelpRow(
                        label = "官方来源",
                        value = app.sourceLabel,
                        helpTitle = "什么是官方来源？",
                        helpBody = "GitHub 是全球最大的开源代码托管平台，作者在那里发布源代码和安装包；" +
                            "F-Droid 是专门收录开源安卓 App 的官方仓库。" +
                            "本店只从作者自己的官方渠道拿包，不从第三方网站转存，" +
                            "这样能保证包没被别人动过手脚。",
                    )
                    Spacer(SharedHeight6)
                    val linkContext =
                        androidx.compose.ui.platform.LocalContext.current
                    val linkClipboard = androidx.compose.ui.platform
                        .LocalClipboardManager.current
                    FlowRow(
                        horizontalArrangement = SpacedBy8,
                        verticalArrangement = SpacedBy8,
                    ) {
                        val repoUrl = app.sourceRepo
                            ?.letDirect { "https://github.com/$it" }
                        if (repoUrl != null) {
                            AssistChip(
                                colors = appAssistChipColors(),
                                onClick = {
                                    linkContext.safeOpenUrl(repoUrl)
                                },
                                label = { Text("官方仓库") }, elevation = appAssistChipElevation(), border = appAssistChipBorder(true),
                                shape = appAssistChipShape(),
                            )
                        }
                        if (app.sourceUrl != null) {
                            AssistChip(
                                colors = appAssistChipColors(),
                                onClick = {
                                    linkContext.safeOpenUrl(app.sourceUrl)
                                },
                                label = { Text("发布页面") }, elevation = appAssistChipElevation(), border = appAssistChipBorder(true),
                                shape = appAssistChipShape(),
                            )
                        }
                        if (!app.isExternal && app.downloadUrl.isNotBlankDirect()) {
                            AssistChip(
                                colors = appAssistChipColors(),
                                onClick = {
                                    linkContext.safeCopyText(
                                        linkClipboard,
                                        app.downloadUrl,
                                        "官方下载链接已复制",
                                    )
                                },
                                label = { Text("复制官方下载链接") }, elevation = appAssistChipElevation(), border = appAssistChipBorder(true),
                                shape = appAssistChipShape(),
                            )
                        }
                    }
                    TextButton(colors = appTextButtonColors(), onClick = { techExpanded = !techExpanded }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                        Text(if (techExpanded) "收起技术细节" else "看技术细节")
                        Icon(
                            if (techExpanded) Icons.Filled.ExpandLess
                            else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    AnimatedVisibility(
visible = techExpanded,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                        Column {
                            InfoRow("包名", app.packageName)
                            val clipboard = androidx.compose.ui.platform
                                .LocalClipboardManager.current
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    linkContext.safeCopyText(
                                        clipboard,
                                        app.packageName,
                                        "包名已复制",
                                    )
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColors(),
                            ) { Text("复制包名") }
                            // External apps have no in-store file
                            // (v4.1.0): a blank 下载文件 row and an
                            // install-time 校验值 note only mislead.
                            if (!app.isExternal &&
                                app.apkName.isNotBlankDirect()
                            ) {
                                InfoRow("下载文件", app.apkName)
                                InfoRow(
                                    "校验值",
                                    app.digest
                                        ?: "官方没提供，安装前核对包名与签名",
                                )
                            }
                            if (installed?.certSha256 != null) {
                                InfoRow("已装版签名指纹", installed.certSha256)
                            }
                        }
                    }
                }
            }
            // No permission data and not installed = no section
            // (v4.1.0), same rule as screenshots above.
            if (installed != null || app.permissions.isNotEmptyDirect()) {
            SectionTitle("权限")
            GroupCard {
                Column(modifier = SharedPadding18) {
                    if (installed != null &&
                        installed.permissions.isNotEmptyDirect()
                    ) {
                        val installedGroups = remember(
                            installed.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCached(
                                installed.permissions,
                            )
                        }
                        for (group in installedGroups) {
                            PermissionGroupRow(group)
                        }
                    } else if (installed != null) {
                        Text(
                            "已装版本没有声明任何权限。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        val catalogGroups = remember(
                            app.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCached(
                                app.permissions,
                            )
                        }
                        for (group in catalogGroups) {
                            PermissionGroupRow(group)
                        }
                    }
                }
            }
            }

            if (app.releaseNotes.isNotBlankDirect()) {
                SectionTitle("更新说明")
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    // Long notes fold (v4.2.0): up to ~1500 chars
                    // used to stretch the whole detail page.
                    val notes = remember(app.releaseNotes) {
                        // Perf (v10.25.0): re-entry
                        // cache; same cleaned text.
                        cleanNotesCached(app.releaseNotes)
                    }
                    var notesExpanded by remember(app.id) {
                        mutableStateOf(false)
                    }
                    Column(modifier = SharedPadding18) {
                        Text(
                            text = if (notesExpanded ||
                                notes.length <= 600
                            ) {
                                notes
                            } else {
                                notes.takeDirect(600).trimEndDirect() + "…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (notes.length > 600) {
                            TextButton(
                                colors = appTextButtonColors(),
                                onClick = {
                                    notesExpanded = !notesExpanded
                                    Haptics.tick()
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Text(
                                    if (notesExpanded) {
                                        "收起更新说明"
                                    } else {
                                        "展开全文"
                                    },
                                )
                                Icon(
                                    if (notesExpanded) {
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

            // Version history (v3.7.0 slim): current version/size/date
            // already live in the info card above, so this section only
            // appears when the catalog really has older entries, and
            // lists just those plus one official releases button.
            // History dedupe (v4.2.0): for most apps the first
            // history entry IS the current version, already
            // shown in the info chips and release notes above.
            // Perf (v6.59.0): older versions and their
            // notes were two passes in two remembers;
            // collect both in one pass. Same rows, same
            // notes, same order.
            val historyPair = remember(
                app.history, app.versionName, app.releaseNotes,
            ) {
                // Perf (v10.25.0): re-entry cache
                // keyed by history identity plus
                // version/notes; same rows/notes.
                historyPairCached(app) ?: run {
                val current = app.versionName.trimDirect()
                    .removePrefixDirect("v").removePrefixDirect("V")
                val older =
                    ArrayList<com.tuxunopen.android.data
                        .HistoryEntry>(app.history.size)
                val notes = ArrayList<String>(app.history.size)
                for (entry in app.history) {
                    if (entry.version.trimDirect().removePrefixDirect("v")
                            .removePrefixDirect("V") == current
                    ) continue
                    older.add(entry)
                    notes.add(
                        if (entry.notes.isBlankDirect() ||
                            app.releaseNotes.containsDirect(
                                entry.notes.takeDirect(80),
                            )
                        ) {
                            ""
                        } else {
                            val full =
                                cleanReleaseNotes(entry.notes)
                            if (full.length > 300) {
                                full.takeDirect(300).trimEndDirect() + "…"
                            } else {
                                full
                            }
                        },
                    )
                }
                val built = older to notes
                historyPairStore(app, built)
                built
                }
            }
            val olderHistory = historyPair.first
            if (olderHistory.isNotEmptyDirect()) {
                val historyNotes = historyPair.second
                SectionTitle("版本历史")
                val historyContext =
                    androidx.compose.ui.platform.LocalContext.current
                GroupCard {
                    Column(modifier = SharedPadding18) {
                        // Slim (v4.9.0): default the three
                        // newest older entries; the rest sit
                        // behind one expand toggle instead of
                        // burying the detail body.
                        val shownHistory = if (historyExpanded) {
                            olderHistory
                        } else {
                            // Perf (v10.32.0): first-three
                            // cache keyed by the history
                            // list identity; same rows.
                            detailShownHistoryCached(
                                olderHistory,
                            )
                        }
                        for ((index, entry) in
                            shownHistory.withIndex()) {
                            if (index > 0) {
                                Spacer(SharedHeight10)
                            }
                            Text(
                                entry.version + " · " +
                                    formatDate(entry.publishedAt) +
                                    if (entry.apkSize > 0) {
                                        " · " + formatSize(entry.apkSize)
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (historyNotes[index].isNotBlankDirect()) {
                                Text(
                                    historyNotes[index],
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                        if (olderHistory.size > 3) {
                            TextButton(
                                colors = appTextButtonColors(),
                                onClick = {
                                    historyExpanded =
                                        !historyExpanded
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    if (historyExpanded) {
                                        Icons.Filled.ExpandLess
                                    } else {
                                        Icons.Filled.ExpandMore
                                    },
                                    contentDescription = null,
                                    modifier = SharedSize18,
                                )
                                Spacer(SharedWidth6)
                                Text(
                                    if (historyExpanded) {
                                        "收起，只看最近三条"
                                    } else {
                                        "展开全部 " +
                                            olderHistory.size + " 条"
                                    },
                                )
                            }
                        }
                        val releasesUrl = app.sourceRepo
                            ?.letDirect { "https://github.com/$it/releases" }
                            ?: app.sourceUrl
                        if (releasesUrl != null) {
                            Spacer(SharedHeight6)
                            TextButton(
                                colors = appTextButtonColors(),
                                onClick = {
                                    historyContext
                                        .safeOpenUrl(releasesUrl)
                                },
                                shapes = appButtonShapes(),
                                contentPadding = SharedButtonContentPadding,
                            ) {
                                Icon(
                                    Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = SharedSize18,
                                )
                                Spacer(SharedWidth6)
                                Text(
                                    if (app.sourceRepo != null) {
                                        "查看官方发布页"
                                    } else {
                                        "查看官方页面"
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Slim (v6.6.0): same-author and related used to
            // be two remembers each scanning the catalog,
            // related chaining filter+map+filter and
            // recomputing this app's license family per
            // candidate. One remembered pass now splits
            // both; scoring, order and the 4-row caps
            // (v4.4.0) are unchanged.
            val detailRelated = remember(state.apps, app.id) {
                DetailRelatedCache.get(
                    state.apps, app.id,
                ) ?: run {
                val authorBlank = app.author.isBlankDirect()
                val appFamily = licenseFamily(app.license)
                val sameAuthor = mutableListOfDirect<CatalogApp>()
                // Slim (v6.89.0): only the top 4 related
                // rows ever show; bounded insertion keeps
                // just those instead of collecting every
                // hit and full-sorting. Strict comparison
                // keeps the stable-sort tie order (catalog
                // order), as on the home sections.
                val scored = ArrayList<Pair<CatalogApp, Int>>(4)
                // Perf (v6.89.0): license family cached per
                // license string within this pass; the
                // catalog has few distinct licenses.
                val familyCache = HashMap<String, String>(64)
                for (rel in state.apps) {
                    if (rel.id == app.id) continue
                    if (!authorBlank &&
                        rel.author == app.author
                    ) {
                        if (sameAuthor.size < 4) {
                            sameAuthor.add(rel)
                        }
                        continue
                    }
                    var score = 0
                    if (rel.category == app.category) {
                        score += 3
                    }
                    if (rel.license.isNotBlankDirect() &&
                        rel.license.equalsIgnoreCaseDirect(
                            app.license, ignoreCase = true,
                        )
                    ) {
                        score += 2
                    } else if (
                        familyCache.getOrPutDirect(rel.license) {
                            licenseFamily(rel.license)
                        } == appFamily &&
                        app.license.isNotBlankDirect()
                    ) {
                        score += 1
                    }
                    if (app.apkSize > 0 && rel.apkSize > 0) {
                        val ratio = maxDirect(app.apkSize, rel.apkSize)
                            .toDouble() /
                            minDirect(app.apkSize, rel.apkSize)
                        when {
                            ratio <= 1.5 -> {
                                score += 2
                            }
                            ratio <= 3.0 -> {
                                score += 1
                            }
                        }
                    }
                    if (score > 0) {
                        var pos = scored.size
                        while (pos > 0) {
                            val prev = scored[pos - 1]
                            val better = score > prev.second ||
                                (score == prev.second &&
                                    (rel.quality >
                                        prev.first.quality ||
                                        (rel.quality ==
                                            prev.first.quality &&
                                            (rel.stars ?: 0L) >
                                            (prev.first.stars
                                                ?: 0L))))
                            if (!better) break
                            pos--
                        }
                        if (pos < 4) {
                            scored.add(pos, rel to score)
                            if (scored.size > 4) {
                                scored.removeAtDirect(
                                    scored.lastIndex,
                                )
                            }
                        }
                    }
                }
                (sameAuthor to scored).alsoDirect { built ->
                    DetailRelatedCache.put(
                        state.apps, app.id, built,
                    )
                }
                }
            }
            val sameAuthor = detailRelated.first
            if (sameAuthor.isNotEmptyDirect()) {
                SectionTitle("同一作者")
                GroupCard {
                    Column {
                        for (rel in sameAuthor) {
                            AppRow(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(rel) },
                                installed = state.installed(rel),
                                download = state.downloads[rel.id]
                                    ?: DownloadState.Idle,
                                onClick = { onApp(rel) },
                                onDownload = { state.download(rel) },
                                onInstall = { state.install(rel) },
                                onOpen = { state.open(rel) },
                                onCancel = { state.cancelDownload(rel) },
                            )
                        }
                    }
                }
            }
            // Related apps: scored by same category, same
            // license and similar size (v3.4.0: no reason
            // narration under rows). Same-author apps are
            // already listed above, not repeated.
            val related = detailRelated.second
            if (related.isNotEmptyDirect()) {
                SectionTitle("同类推荐")
                GroupCard {
                    Column {
                        for ((rel, _) in related) {
                            AppRow(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompare(rel) },
                                installed = state.installed(rel),
                                download = state.downloads[rel.id]
                                    ?: DownloadState.Idle,
                                onClick = { onApp(rel) },
                                onDownload = { state.download(rel) },
                                onInstall = { state.install(rel) },
                                onOpen = { state.open(rel) },
                                onCancel = { state.cancelDownload(rel) },
                            )
                        }
                    }
                }
            }

            RatingNoteCard(state, app)
            Spacer(SharedHeight24)
        }
            }
        }
    }
}

/** One plain-language permission group with a ? explanation. */
/**
 * Fullscreen screenshot gallery (v0.8.0): tap a thumbnail, swipe
 * sideways through every screenshot, page dots + "n / total" tell
 * you where you are, close button / back / tap outside exits.
 * Fit (not Crop) so nothing of the screenshot is cut off.
 */
@OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
)
@Composable
private fun ScreenshotGallery(
    screenshots: List<String>,
    startIndex: Int,
    appName: String,
    onDismiss: () -> Unit,
) {
    val pagerState = androidx.compose.foundation.pager
        .rememberPagerState(
            initialPage = startIndex.coerceInDirect(
                0, (screenshots.size - 1).coerceAtLeastDirect(0),
            ),
            pageCount = { screenshots.size },
        )
    // Zoom (v8.2.0): pinch or double-tap to read small
    // text in a screenshot; pan while zoomed, pager locks
    // until back at 1x, zoom resets on page change.
    var zoomScale by remember { mutableStateOf(1f) }
    var zoomOffset by remember { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState {
        zoomChange, panChange, _ ->
        zoomScale = (zoomScale * zoomChange)
            .coerceInDirect(1f, 4f)
        zoomOffset = if (zoomScale <= 1f) {
            Offset.Zero
        } else {
            Offset(
                (zoomOffset.x + panChange.x)
                    .coerceInDirect(-1200f, 1200f),
                (zoomOffset.y + panChange.y)
                    .coerceInDirect(-1200f, 1200f),
            )
        }
    }
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        Haptics.tick()
        zoomScale = 1f
        zoomOffset = Offset.Zero
    }
    val galleryScope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = SharedFillMaxSize
                .then(sharedBackgroundModifier(MaterialTheme.colorScheme.background)),
        ) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = SharedFillMaxSize,
                userScrollEnabled = zoomScale <= 1.01f,
            ) { page ->
                val pageScale = if (
                    page == pagerState.currentPage
                ) {
                    zoomScale
                } else {
                    1f
                }
                val pageOffset = if (
                    page == pagerState.currentPage
                ) {
                    zoomOffset
                } else {
                    Offset.Zero
                }
                RemoteImage(
                    url = screenshots[page],
                    modifier = SharedFillMaxSize
                        .padding(horizontal = 8.dp, vertical = 64.dp)
                        .graphicsLayer {
                            scaleX = pageScale
                            scaleY = pageScale
                            translationX = pageOffset.x
                            translationY = pageOffset.y
                        }
                        .transformable(transformState)
                        .pointerInput(page) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (zoomScale > 1.01f) {
                                        zoomScale = 1f
                                        zoomOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.5f
                                    }
                                },
                            )
                        },
                    contentScale = androidx.compose.ui.layout
                        .ContentScale.Fit,
                    contentDescription = appName +
                        " 截图 ${page + 1}，共 ${screenshots.size} 张",
                )
            }
            Row(
                modifier = SharedFillMaxWidth
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appName,
                    style = sharedTextStyle(0, FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style
                        .TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(colors = appIconButtonColors(), onClick = onDismiss, shapes = appIconButtonShapes()) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "关闭截图",
                    )
                }
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (screenshots.size > 1) {
                    Row(
                        horizontalArrangement =
                            SpacedBy6,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in screenshots.indices) {
                            Box(
                                modifier = Modifier
                                    .clickable {
                                        galleryScope.launch {
                                            pagerState
                                                .animateScrollToPage(i)
                                        }
                                    }
                                    .padding(
                                        horizontal = 2.dp,
                                        vertical = 8.dp,
                                    )
                                    .size(
                                    width = if (
                                        i == pagerState.currentPage
                                    ) {
                                        18.dp
                                    } else {
                                        8.dp
                                    },
                                    height = 8.dp,
                                ).background(
                                    color = if (
                                        i == pagerState.currentPage
                                    ) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme
                                            .onSurfaceVariant
                                    },
                                    shape = MaterialTheme.shapes
                                        .extraSmall,
                                ),
                            )
                        }
                    }
                    Spacer(SharedHeight8)
                }
                if (screenshots.size > 1) {
                    Row(
                        horizontalArrangement =
                            SpacedBy16,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            colors = appIconButtonColors(),
                            onClick = {
                                galleryScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage - 1)
                                            .coerceAtLeastDirect(0),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                            shapes = appIconButtonShapes(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled
                                    .KeyboardArrowLeft,
                                contentDescription = "上一张截图",
                            )
                        }
                        Text(
                            "左右滑换图 · 双指或双击放大",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        IconButton(
                            colors = appIconButtonColors(),
                            onClick = {
                                galleryScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage + 1)
                                            .coerceAtMostDirect(
                                                screenshots.size - 1,
                                            ),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage <
                                screenshots.size - 1,
                                shapes = appIconButtonShapes(),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled
                                    .KeyboardArrowRight,
                                contentDescription = "下一张截图",
                            )
                        }
                    }
                    Spacer(SharedHeight4)
                }
                Text(
                    text = "${pagerState.currentPage + 1} / " +
                        "${screenshots.size}",
                    style = sharedTextStyle(7, FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionGroupRow(group: PermissionGroup) {
    var show by rememberFalseState()
    // Slim (v4.6.0): a group can hold dozens of items; show
    // the first six plus a count until expanded. The title
    // count and the help dialog are unchanged.
    var itemsExpanded by remember(group) { mutableStateOf(false) }
    val itemsText = remember(group, itemsExpanded) {
        if (itemsExpanded || group.items.size <= 6) {
            group.items.joinDirect("、")
        } else {
            group.items.takeDirect(6).joinDirect("、") +
                " 等 ${group.items.size} 项"
        }
    }
    Row(
        modifier = SharedFillMaxWidthPaddingV5,
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title + "（" + group.items.size + " 项）",
                style = sharedTextStyle(4, FontWeight.SemiBold),
            )
            Text(
                text = itemsText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (group.items.size > 6) {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        itemsExpanded = !itemsExpanded
                        Haptics.tick()
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Text(
                        if (itemsExpanded) {
                            "收起"
                        } else {
                            "展开全部 ${group.items.size} 项"
                        },
                    )
                }
            }
        }
        IconButton(colors = appIconButtonColors(), onClick = { show = true }, shapes = appIconButtonShapes()) {
            Icon(
                Icons.Filled.HelpOutline,
                contentDescription = group.title + "权限是什么？",
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(group.title + "权限") },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) {
                    Text(
                        group.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(colors = appTextButtonColors(), onClick = { show = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("知道了")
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
private fun InfoRow(label: String, value: String) {
    // Stacked (v2.4.0): the fixed 110dp label column squeezed
    // long values into a narrow strip at large font sizes.
    Column(
        modifier = SharedFillMaxWidthPaddingV5,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = SharedFillMaxWidth,
        )
    }
}


@Composable
private fun HelpRow(label: String, value: String, helpTitle: String, helpBody: String) {
    var show by rememberFalseState()
    // Stacked (v2.4.0): fixed 96dp label + value + help button
    // in one row squeezed the value at large font sizes.
    // Slim (v4.3.0): the ? sits beside the label instead of a
    // full-width "X 是什么？" button under every row; the
    // explanation dialog is unchanged.
    Column(
        modifier = SharedFillMaxWidth.then(SharedPaddingV4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(colors = appIconButtonColors(), onClick = { show = true }, shapes = appIconButtonShapes()) {
                Icon(
                    Icons.Filled.HelpOutline,
                    contentDescription = label + "是什么？",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = SharedSize20,
                )
            }
        }
        Text(
            value,
            style = sharedTextStyle(1, FontWeight.SemiBold),
            modifier = SharedFillMaxWidth,
        )
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(helpTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScrollWithScrollbar(),
                ) { Text(helpBody, style = MaterialTheme.typography.bodyMedium) }
            },
            confirmButton = {
                TextButton(colors = appTextButtonColors(), onClick = { show = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) { Text("知道了") }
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

/** Plain-language license explanations for every allowlisted license. */
/**
 * Rich plain-text share card (v0.9.0): everything a friend needs
 * to judge the app without opening the store — what it is, who
 * made it, version/size/license/source, and the official link.
 * Only facts the catalog actually carries; blanks are omitted,
 * never invented.
 */
fun shareText(app: CatalogApp): String {
    val link = app.sourceUrl
        ?: app.sourceRepo?.letDirect { "https://github.com/$it" }
    return buildStringDirect {
        appendLine("【" + app.name + "】" + app.intro)
        if (app.description.isNotBlankDirect() &&
            app.description.trimDirect() != app.intro.trimDirect()
        ) {
            appendLine(app.description.trimDirect().takeDirect(300))
        }
        appendLine()
        appendLine("作者：" + app.author)
        appendLine("分类：" + app.category)
        appendLine(
            "版本：" + app.versionName +
                if (app.apkSize > 0) {
                    " · 安装包 " + formatSize(app.apkSize)
                } else {
                    ""
                },
        )
        appendLine(
            "更新：" + formatAge(app.publishedAt) +
                "（" + formatDate(app.publishedAt) + "）",
        )
        appendLine(
            "许可证：" + app.licenseName +
                if (app.license.isNotBlankDirect() &&
                    app.license != app.licenseName
                ) {
                    "（" + app.license + "）"
                } else {
                    ""
                },
        )
        appendLine("官方来源：" + app.sourceLabel)
        app.stars?.letDirect {
            appendLine("GitHub 星标：" + formatStars(it))
        }
        if (app.packageName.isNotBlankDirect()) {
            appendLine("包名：" + app.packageName)
        }
        appendLine()
        if (app.isExternal) {
            appendLine(
                "这个项目许可证不允许商店内下载，" +
                    "去作者官方页面获取：",
            )
        } else {
            appendLine(
                "在 TuxunOpen 图寻开源商店里可以直接下载，" +
                    "安装包直连作者官方渠道，装之前会核对包名与校验值。",
            )
            appendLine("官方页面：")
        }
        if (!link.isNullOrBlankDirect()) appendLine(link)
        append("—— 来自 TuxunOpen · GitHub 与 F-Droid 开源 App 精选")
    }
}

fun licenseExplanation(spdx: String): String {
    val noWarranty = "作者不提供任何担保，出了问题不能找作者索赔。"
    return when {
        spdx.startsWithDirect("AGPL") ->
            "这是最严格的开源许可证之一。你可以免费使用、复制、修改，甚至拿去商用；" +
                "但只要你把改过的版本给别人用（哪怕只是放在网上让人用），" +
                "就必须把源代码也公开，并且继续用同一个许可证。$noWarranty"
        spdx.startsWithDirect("GPL") ->
            "最常见的开源许可证。你可以免费使用、复制、修改、商用；" +
                "但如果你把改过的版本分发给别人，必须同时公开源代码，" +
                "并继续用同一个许可证，不能改成闭源。$noWarranty"
        spdx.startsWithDirect("LGPL") ->
            "GPL 的宽松版。你可以免费使用、复制、修改、商用；" +
                "如果只是调用这个库做自己的 App，你的 App 可以闭源；" +
                "但改了这个库本身并分发，就要公开库的源代码。$noWarranty"
        spdx.startsWithDirect("MPL") ->
            "你可以免费使用、复制、修改、商用。改过的文件要公开源代码并保留许可证，" +
                "但你自己新写的文件可以闭源。$noWarranty"
        spdx.startsWithDirect("EPL") ->
            "你可以免费使用、复制、修改、商用。分发改过的版本时要公开源代码，" +
                "并保留版权声明。$noWarranty"
        spdx.startsWithDirect("EUPL") ->
            "欧盟的开源许可证。你可以免费使用、复制、修改、商用；" +
                "分发改过的版本要公开源代码并用兼容的开源许可证。$noWarranty"
        spdx == "Apache-2.0" ->
            "很宽松的许可证。你可以免费使用、复制、修改、商用，甚至闭源出售；" +
                "只需保留版权声明、说明你改了什么。作者还把相关专利也授权给你用。$noWarranty"
        spdx == "MIT" || spdx == "ISC" ->
            "最宽松的许可证之一。随便用、随便改、可以商用也可以闭源，" +
                "只要保留作者的版权声明就行。$noWarranty"
        spdx.startsWithDirect("BSD") ->
            "很宽松的许可证。可以免费使用、复制、修改、商用、闭源；" +
                "保留版权声明即可，不能拿作者名字给你的产品打广告。$noWarranty"
        spdx == "Zlib" ->
            "很宽松的许可证。可以免费使用、复制、修改、商用；" +
                "不能谎称软件是你写的，改过的版本要标明。$noWarranty"
        spdx == "Unlicense" || spdx == "CC0-1.0" ->
            "作者把权利基本都放弃了，等于公共领域。随便用、随便改、可以商用，" +
                "连署名都不强制。$noWarranty"
        spdx.isBlankDirect() ->
            "这个 App 没有标注明确的开源许可证，所以商店不会在店内提供下载，" +
                "只能跳到作者的官方页面，由你自己判断。"
        else ->
            "这个许可证（$spdx）不在商店认定的开源许可证名单里，" +
                "所以商店不会在店内提供下载，只能跳到作者的官方页面。" +
                "具体能做什么、不能做什么，以作者官方页面写的条款为准。"
    }
}


/** Strip markdown noise so release notes read like plain text. */
fun cleanReleaseNotes(raw: String): String {
    // Perf (v6.57.0): map + filter + take + join was
    // four passes; clean line by line straight into
    // the output and stop at 60 lines. Same output.
    val out = StringBuilder()
    var kept = 0
    for (line in raw.linesDirect()) {
        val cleaned = line.trimDirect()
            .removePrefixDirect("##").removePrefixDirect("#").trimDirect()
            .stripMdLinksDirect()
            .replaceDirect("**", "").replaceDirect("`", "")
            .stripMdBulletDirect()
        if (cleaned.isBlankDirect()) continue
        if (kept > 0) out.append('\n')
        out.append(cleaned)
        kept++
        if (kept >= 60) break
    }
    return out.toString()
}

// Perf (v10.25.0): re-entry caches for the
// detail page, keyed by list/text identity
// (a different app or a catalog refresh swaps
// them). Same groups, text, rows and order.
// UI-thread callers only (composition).
private var permGroupsSource: List<String>? = null
private var permGroupsCache: List<PermissionGroup>? = null
private var cleanNotesSource: String? = null
private var cleanNotesCache: String? = null
private var historySource:
    List<com.tuxunopen.android.data.HistoryEntry>? = null
private var historyVersion: String? = null
private var historyNotes: String? = null
private var historyCache: Pair<
    List<com.tuxunopen.android.data.HistoryEntry>,
    List<String>,
    >? = null

private fun permissionGroupsCached(
    raw: List<String>,
): List<PermissionGroup> {
    val cached = permGroupsCache
    if (cached != null && permGroupsSource === raw) {
        return cached
    }
    val built = groupPermissions(raw)
    permGroupsSource = raw
    permGroupsCache = built
    return built
}

private fun cleanNotesCached(raw: String): String {
    val cached = cleanNotesCache
    if (cached != null && cleanNotesSource === raw) {
        return cached
    }
    val built = cleanReleaseNotes(raw)
    cleanNotesSource = raw
    cleanNotesCache = built
    return built
}

private fun historyPairCached(
    app: CatalogApp,
): Pair<
    List<com.tuxunopen.android.data.HistoryEntry>,
    List<String>,
    >? {
    val cached = historyCache
    return if (cached != null &&
        historySource === app.history &&
        historyVersion == app.versionName &&
        historyNotes === app.releaseNotes
    ) {
        cached
    } else {
        null
    }
}

private fun historyPairStore(
    app: CatalogApp,
    built: Pair<
        List<com.tuxunopen.android.data.HistoryEntry>,
        List<String>,
        >,
) {
    historySource = app.history
    historyVersion = app.versionName
    historyNotes = app.releaseNotes
    historyCache = built
}

// Perf (v10.32.0): re-entry caches for the
// detail date chip (app identity + day bucket,
// the age text rolls at midnight), the intro-
// trimmed description and the first-three
// history rows. Same text, same rows.
// UI-thread callers only (composition).
private var dateChipApp:
    com.tuxunopen.android.data.CatalogApp? = null
private var dateChipDay = -1L
private var dateChipCache: String? = null
private var restApp:
    com.tuxunopen.android.data.CatalogApp? = null
private var restCache: String? = null
private var shownHistorySource: List<
    com.tuxunopen.android.data.HistoryEntry>? = null
private var shownHistoryCache: List<
    com.tuxunopen.android.data.HistoryEntry>? = null

private fun detailDateChipCached(
    app: com.tuxunopen.android.data.CatalogApp,
): String {
    val day = System.currentTimeMillis() / 86_400_000L
    val cached = dateChipCache
    if (cached != null && dateChipApp === app &&
        dateChipDay == day
    ) {
        return cached
    }
    val built = formatDate(app.publishedAt) + " · " +
        com.tuxunopen.android.data
            .formatAge(app.publishedAt)
    dateChipApp = app
    dateChipDay = day
    dateChipCache = built
    return built
}

private fun detailRestCached(
    app: com.tuxunopen.android.data.CatalogApp,
): String {
    val cached = restCache
    if (cached != null && restApp === app) {
        return cached
    }
    val built = app.description.trimDirect()
        .removePrefixDirect(app.intro.trimDirect())
        .trimDirect()
    restApp = app
    restCache = built
    return built
}

private fun detailShownHistoryCached(
    olderHistory: List<
        com.tuxunopen.android.data.HistoryEntry>,
): List<com.tuxunopen.android.data.HistoryEntry> {
    val cached = shownHistoryCache
    if (cached != null &&
        shownHistorySource === olderHistory
    ) {
        return cached
    }
    // Perf (v6.63.0): take copied per
    // recomposition; cap-stop collect.
    val out = ArrayList<
        com.tuxunopen.android.data.HistoryEntry>()
    for (entry in olderHistory) {
        if (out.size >= 3) break
        out.add(entry)
    }
    shownHistorySource = olderHistory
    shownHistoryCache = out
    return out
}
