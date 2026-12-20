@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import com.tuxunopen.android.data.formatAgeDirect

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.SharedDownloadQueued

import com.tuxunopen.android.data.hashMapDirect
import com.tuxunopen.android.data.keysDirect
import com.tuxunopen.android.data.lastIndexDirect

import com.tuxunopen.android.data.arrayListDirect
import com.tuxunopen.android.data.intentDirect

import com.tuxunopen.android.data.dpDirect
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.secondDirect
import com.tuxunopen.android.data.appendLineDirect
import com.tuxunopen.android.data.sizeDirect
import com.tuxunopen.android.data.lengthDirect
import com.tuxunopen.android.data.indicesDirect

import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.SharedIntentActionSend
import com.tuxunopen.android.data.createChooserDirect
import com.tuxunopen.android.data.addDirect
import com.tuxunopen.android.data.clearDirect
import com.tuxunopen.android.data.appendDirect
import com.tuxunopen.android.data.removeDirect
import com.tuxunopen.android.data.toDoubleDirect

import com.tuxunopen.android.data.toStringDirect
import com.tuxunopen.android.data.stringBuilderDirect
import com.tuxunopen.android.data.mutableStateDirect
import com.tuxunopen.android.data.launchDirect

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.todayEpochDay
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
import com.tuxunopen.android.data.runDirect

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
            entries.clearDirect()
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
            entries.clearDirect()
        }
        entries[id] = value
        while (entries.sizeDirect() > 8) {
            entries.removeDirect(entries.keysDirect().first())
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
    val installed = state.installedEntry(app)
    val download = state.downloads[app.id] ?: SharedDownloadIdle
    // State restore (v7.7.0): expanded 技术细节/版本历史
    // survive back and process restore, per app.
    var techExpanded by rememberSaveableFalseStateEntry(app.id)
    var historyExpanded by rememberSaveableFalseStateEntry(app.id)
    var showShareCard by rememberFalseStateEntry(app.id)

    AppColumnFillMaxSize {
        // Small top bar (v3.4.0): the medium collapsing bar
        // squashed the intro text under the title on device.
        AppTopAppBarEntry(
            // 大换新 (v6.98.0): long names ellipsize in
            // the top bar instead of squeezing controls.
            title = {
                AppBoldTextEntry(app.name, maxLines = 1, overflow = SharedOverflowEllipsis)
            },
            navigationIcon = {
                AppIconButtonEntry( onClick = onBack) {
                    AppDescribedIconEntry(IconMirroredArrowBack, contentDescription = "返回")
                }
            },
            windowInsets = appTopAppBarWindowInsetsEntry(),
        )
        // Landscape / wide two-pane (v1.1.0): summary + install
        // pinned left, details scroll right. Portrait keeps the
        // single scroll column exactly as before.
        BoxWithConstraints(modifier = SharedFillMaxSize) {
            val wide = maxWidth >= 720.dpDirect()
            AppRowEntry(modifier = SharedFillMaxSize) {
                if (wide) {
                    AppColumnSpaced14(modifier = sharedWeightEntry(0.38f)
                            .thenDirect(SharedFillMaxHeight)
                            .verticalScrollWithScrollbarEntry()
                            .thenDirect(SharedPaddingStart16End4Top12Bottom12)) {
                        AppCardEntry(
                            modifier = SharedFillMaxWidth,
                            shape = appExtraLargeShapeEntry(),
                            containerColor = appSurfaceContainerColorEntry(),
                        ) {
                            AppColumnPadding22 {
                                AppIconEntry(app, size = 96)
                                SpacerH14Entry()
                                AppHeadlineMediumBoldTextEntry(app.name, color = appOnSurfaceColorEntry())
                                AppLargeTextEntry(
                                    "作者：${app.author}",
                                    color = appOnSurfaceColorEntry(),
                                )
                                SourceBadge(app)
                                AppLargeTextEntry(
                                    app.intro.ifBlankDirect {
                                        app.description
                                    },
                                    color = appOnSurfaceColorEntry(),
                                )
                                SpacerH18Entry()
                                InstallButtonEntry(
                                    app = app,
                                    installed = installed,
                                    download = download,
                                    onDownload = {
                                        state.downloadEntry(app)
                                    },
                                    onInstall = { state.installEntry(app) },
                                    onOpen = { state.openEntry(app) },
                                    onCancel = {
                                        state.cancelDownloadEntry(app)
                                    },
                                    modifier = SharedFillMaxWidth,
                                )
                                if (state.pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        SharedDownloadQueued)
                                ) {
                                    SpacerH10Entry()
                                    AppBodySemiBoldTextEntry(
                                        "已全部暂停，进度保留着，" +
                                            "去下载队列点「继续全部」" +
                                            "接着下。",
                                        color = appOnSurfaceColorEntry(),
                                    )
                                }
                                SpacerH8Entry()
                                AppCenterRowEntry(
                                ) {
                                    AppIconButtonEntry(
                                        onClick = {
                                            state.toggleFavoriteEntry(app)
                                        },
                                    ) {
                                        AppDescribedIconEntry(
                                            if (app.id in
                                                state.favorites
                                            ) {
                                                IconFavorite
                                            } else {
                                                IconFavoriteBorder
                                            },
                                            contentDescription =
                                                if (app.id in
                                                    state.favorites
                                                ) {
                                                    "取消收藏"
                                                } else {
                                                    "收藏"
                                                },
                                            tint = appPrimaryColorEntry(),
                                        )
                                    }
                                    AppBodyTextEntry(
                                        if (app.id in state.favorites) {
                                            "已收藏"
                                        } else {
                                            "收藏这个 App"
                                        },
                                        color = appOnSurfaceColorEntry(),
                                    )
                                }
                            }
                        }
                    }
                }
        AppColumnSpaced14(modifier = Modifier
                .weight(if (wide) 0.62f else 1f)
                .thenDirect(SharedFillMaxHeight)
                .verticalScrollWithScrollbarEntry()
                .thenDirect(SharedPaddingH16V12)) {
            if (!wide) {
            // Hero: who this app is, at a glance.
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appSurfaceContainerColorEntry(),
            ) {
                AppColumnPadding22 {
                    AppCenterRowEntry() {
                        AppIconEntry(app, size = 96)
                        SpacerW18Entry()
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppHeadlineMediumBoldTextEntry(app.name, color = appOnSurfaceColorEntry())
                            SpacerH2Entry()
                            AppLargeTextEntry(
                                "作者：${app.author}",
                                color = appOnSurfaceColorEntry(),
                            )
                            SourceBadge(app)
                        }
                    }
                    SpacerH14Entry()
                    AppLargeTextEntry(
                        app.intro.ifBlankDirect { app.description },
                        color = appOnSurfaceColorEntry(),
                    )
                    SpacerH18Entry()
                    AppCenterRowEntry() {
                        InstallButtonEntry(
                            app = app,
                            installed = installed,
                            download = download,
                            onDownload = { state.downloadEntry(app) },
                            onInstall = { state.installEntry(app) },
                            onOpen = { state.openEntry(app) },
                            onCancel = { state.cancelDownloadEntry(app) },
                            modifier = sharedWeightEntry(1f),
                        )
                        SpacerW4Entry()
                        val shareContext =
                            appContextEntry()
                        AppIconButtonEntry( onClick = {
                            hapticsTickEntry()
                            shareContext.safeStartActivityEntry(
                                createChooserDirect(
                                    intentDirect(
                                        SharedIntentActionSend,
                                    ).applyDirect {
                                        type = "text/plain"
                                        putExtra(
                                            SharedIntentExtraSubject,
                                            app.name + " · 开源 App",
                                        )
                                        putExtra(
                                            SharedIntentExtraText,
                                            shareText(app),
                                        )
                                    },
                                    "分享 ${app.name}",
                                ),
                            )
                        }) {
                            AppDescribedIconEntry(
                                IconShare,
                                contentDescription = "分享 ${app.name}",
                                tint = appPrimaryColorEntry(),
                            )
                        }
                        AppIconButtonEntry( onClick = { state.toggleFavoriteEntry(app) }) {
                            AnimatedContentEntry(
                                targetState = app.id in state.favorites,
                                label = "favorite",
                            transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
                            ) { fav ->
                                AppDescribedIconEntry(
                                    if (fav) {
                                        IconFavorite
                                    } else {
                                        IconFavoriteBorder
                                    },
                                    contentDescription = if (fav) {
                                        "取消收藏"
                                    } else {
                                        "收藏"
                                    },
                                    tint = appPrimaryColorEntry(),
                                )
                            }
                        }
                    }
                    if (download is DownloadState.Failed) {
                        SpacerH10Entry()
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconErrorOutline,
                                tint = appErrorColorEntry(),
                            )
                            SpacerW6Entry()
                            AppBodyTextEntry(
                                download.reason,
                                color = appErrorColorEntry(),
                            )
                        }
                    }
                    if (installed != null || app.isExternal) {
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            if (installed != null) {
                                "已装 ${installed.versionName ?: "一个版本"}"
                            } else {
                                "许可证不允许店内下载，去官方页面获取"
                            },
                            color = appOnSurfaceVariantColorEntry(),
                        )
                    }
                }
            }

            // Perf (v6.32.0): date chip text is a pure
            // function of the catalog entry; remember it
            // instead of re-formatting on every
            // recomposition (download progress recomposes
            // this page often). Text unchanged.
            val dateChip = rememberEntry(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity + day bucket
                // (the age text rolls at midnight);
                // same text.
                detailDateChipCached(app)
            }
            // Plain facts as info chips: version / size / updated /
            // category. FlowRow wraps long version names instead of
            // squeezing them off-screen (v1.8.0 audit).
            AppFlowRowFillSpaced8 {
                InfoChipEntry("版本 ${app.versionName}", IconNewReleases)
                // No 官方外链 chip (v4.1.0): the hero button and
                // license note already say it; a third copy only
                // wrapped the chip row on narrow screens.
                if (!app.isExternal) {
                    InfoChipEntry(formatSizeEntry(app.apkSize), IconScale)
                }
                InfoChipEntry(
                    dateChip,
                    IconCalendarMonth,
                )
                InfoChipEntry(app.category, IconFolder)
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
            val restDescription = rememberEntry(app) {
                // Perf (v10.32.0): re-entry cache
                // keyed by app identity; same text.
                detailRestCached(app)
            }
            if (restDescription.isNotBlankDirect()) {
                SectionTitleEntry("介绍")
                AppLargeTextEntry(
                    restDescription,
                )
            }
            // Compact actions (v3.4.0 redesign): compare and
            // subscriptions as small chips, not essay cards.
            AppFlowRowFillSpaced8 {
                AppFilterChipEntry(
                    selected = app.id in state.compareIds,
                    onClick = {
                        if (app.id in state.compareIds &&
                            state.compareIds.sizeDirect() >= 2
                        ) {
                            onCompare()
                        } else {
                            state.toggleCompareEntry(app)
                        }
                        hapticsTickEntry()
                    },
                    label = {
                        AppPlainTextEntry(
                            when {
                                app.id in state.compareIds &&
                                    state.compareIds.sizeDirect() >= 2 ->
                                    "看对比"
                                app.id in state.compareIds ->
                                    "已加入对比"
                                else -> "加入对比"
                            },
                        )
                    }, border = appFilterChipBorderEntry(true, app.id in state.compareIds),
                )
                AppFilterChipEntry(
                    selected = app.id in state.subscriptions,
                    onClick = {
                        state.toggleSubscriptionEntry(app)
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("更新提醒") }, border = appFilterChipBorderEntry(true, app.id in state.subscriptions),
                )
                AppFilterChipEntry(
                    selected = state.isCatalogSubscribedEntry(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    ),
                    onClick = {
                        state.toggleCatalogSubscriptionEntry(
                            CatalogSubscriptionKind.AUTHOR, app.author,
                        )
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("关注作者") }, border = appFilterChipBorderEntry(true, state.isCatalogSubscribedEntry(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    )),
                )
                AppFilterChipEntry(
                    selected = false,
                    onClick = {
                        showShareCard = true
                        hapticsTickEntry()
                    },
                    label = { AppPlainTextEntry("分享卡片") }, border = appFilterChipBorderEntry(true, false),
                )
            }
            if (showShareCard) {
                ShareCardDialog(state, app) { showShareCard = false }
            }
            if (app.screenshots.isNotEmptyDirect()) {
                SectionTitleEntry("截图")
                var viewerIndex by rememberEntry(app.id) {
                    mutableStateDirect<Int?>(null)
                }
                // Slim (v5.9.0): lazy row instead of an eager
                // Row, so opening a detail page only composes
                // the screenshots on screen, not all of them.
                // Look, spacing and tap-to-fullscreen unchanged.
                ScrollbarLazyRowEntry(
                    modifier = SharedFillMaxWidth,
                    horizontalArrangement = PageSpacedBy10,
                ) {
                    itemsEntry(
                        app.screenshots.sizeDirect(),
                        key = { "shot-" + it },
                        contentType = { "shot" },
                    ) { index ->
                        val shot = app.screenshots[index]
                        AppCardEntry(
                            onClick = {
                                viewerIndex = index
                                hapticsTickEntry()
                            },
                            shape = appExtraLargeShapeEntry(),
                            containerColor = appSurfaceContainerColorEntry(),
                        ) {
                            RemoteImage(
                                url = shot,
                                // Fit, not Crop (v2.4.0): landscape
                                // screenshots were cropped into a
                                // portrait strip; show them whole.
                                modifier = Modifier
                                    .widthInEntry(min = 180.dpDirect(), max = 240.dpDirect())
                                    .heightInEntry(min = 180.dpDirect(), max = 300.dpDirect()),
                                contentScale = SharedContentScaleFit,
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
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appSurfaceContainerColorEntry(),
            ) {
                AppColumnPadding18 {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconVerifiedUser,
                            tint = appPrimaryColorEntry(),
                        )
                        SpacerW8Entry()
                        AppHeadlineBoldTextEntry(
                            "信息",
                        )
                    }
                    SpacerH4Entry()
                    HelpRowEntry(
                        label = "开源许可证",
                        value = app.licenseName +
                            if (app.license.isNotBlankDirect()) "（${app.license}）" else "",
                        helpTitle = app.licenseName,
                        helpBody = licenseExplanationEntry(app.license),
                    )
                    if (app.stars != null) {
                        HelpRowEntry(
                            label = "星标",
                            value = "★ ${formatStarsEntry(app.stars)}" +
                                (app.forks?.letDirect { " · 被复制 ${formatStarsEntry(it)} 次" } ?: ""),
                            helpTitle = "星标是什么？",
                            helpBody = "星标就是 GitHub 上的点赞收藏：多少人给这个项目点过星。" +
                                "星越多，通常说明用的人越多、越受认可；" +
                                "但星多不等于绝对安全，所以商店还会核对来源、许可证和安装包。",
                        )
                    }
                    HelpRowEntry(
                        label = "官方来源",
                        value = app.sourceLabel,
                        helpTitle = "什么是官方来源？",
                        helpBody = "GitHub 是全球最大的开源代码托管平台，作者在那里发布源代码和安装包；" +
                            "F-Droid 是专门收录开源安卓 App 的官方仓库。" +
                            "本店只从作者自己的官方渠道拿包，不从第三方网站转存，" +
                            "这样能保证包没被别人动过手脚。",
                    )
                    SpacerH6Entry()
                    val linkContext =
                        appContextEntry()
                    val linkClipboard = androidx.compose.ui.platform
                        .LocalClipboardManager.current
                    AppFlowRowSpaced8 {
                        val repoUrl = app.sourceRepo
                            ?.letDirect { "https://github.com/$it" }
                        if (repoUrl != null) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeOpenUrlEntry(repoUrl)
                                },
                                label = { AppPlainTextEntry("官方仓库") },
                            )
                        }
                        if (app.sourceUrl != null) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeOpenUrlEntry(app.sourceUrl)
                                },
                                label = { AppPlainTextEntry("发布页面") },
                            )
                        }
                        if (!app.isExternal && app.downloadUrl.isNotBlankDirect()) {
                            AppAssistChipEntry(
                                onClick = {
                                    linkContext.safeCopyText(
                                        linkClipboard,
                                        app.downloadUrl,
                                        "官方下载链接已复制",
                                    )
                                },
                                label = { AppPlainTextEntry("复制官方下载链接") },
                            )
                        }
                    }
                    AppTextButtonEntry( onClick = { techExpanded = !techExpanded }) {
                        AppPlainTextEntry(if (techExpanded) "收起技术细节" else "看技术细节")
                        AppIconEntry(
                            if (techExpanded) IconExpandLess
                            else IconExpandMore,
                        )
                    }
                    AppFadeVisibilityEntry(techExpanded) {
                        Column {
                            InfoRowEntry("包名", app.packageName)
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
                                shapes = appButtonShapesEntry(),
                                contentPadding = SharedButtonContentPadding,
                                colors = appTextButtonColorsEntry(),
                            ) { AppPlainTextEntry("复制包名") }
                            // External apps have no in-store file
                            // (v4.1.0): a blank 下载文件 row and an
                            // install-time 校验值 note only mislead.
                            if (!app.isExternal &&
                                app.apkName.isNotBlankDirect()
                            ) {
                                InfoRowEntry("下载文件", app.apkName)
                                InfoRowEntry(
                                    "校验值",
                                    app.digest
                                        ?: "官方没提供，安装前核对包名与签名",
                                )
                            }
                            if (installed?.certSha256 != null) {
                                InfoRowEntry("已装版签名指纹", installed.certSha256)
                            }
                        }
                    }
                }
            }
            // No permission data and not installed = no section
            // (v4.1.0), same rule as screenshots above.
            if (installed != null || app.permissions.isNotEmptyDirect()) {
            SectionTitleEntry("权限")
            GroupCard {
                AppColumnPadding18 {
                    if (installed != null &&
                        installed.permissions.isNotEmptyDirect()
                    ) {
                        val installedGroups = rememberEntry(
                            installed.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCachedEntry(
                                installed.permissions,
                            )
                        }
                        for (group in installedGroups) {
                            PermissionGroupRow(group)
                        }
                    } else if (installed != null) {
                        AppBodyTextEntry(
                            "已装版本没有声明任何权限。",
                        )
                    } else {
                        val catalogGroups = rememberEntry(
                            app.permissions,
                        ) {
                            // Perf (v10.25.0): re-entry
                            // cache; same groups.
                            permissionGroupsCachedEntry(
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
                SectionTitleEntry("更新说明")
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    // Long notes fold (v4.2.0): up to ~1500 chars
                    // used to stretch the whole detail page.
                    val notes = rememberEntry(app.releaseNotes) {
                        // Perf (v10.25.0): re-entry
                        // cache; same cleaned text.
                        cleanNotesCached(app.releaseNotes)
                    }
                    var notesExpanded by rememberFalseStateEntry(app.id)
                    AppColumnPadding18 {
                        AppBodyTextEntry(
                            text = if (notesExpanded ||
                                notes.lengthDirect() <= 600
                            ) {
                                notes
                            } else {
                                notes.takeDirect(600).trimEndDirect() + "…"
                            },
                        )
                        if (notes.lengthDirect() > 600) {
                            AppTextButtonEntry(
                                onClick = {
                                    notesExpanded = !notesExpanded
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (notesExpanded) {
                                        "收起更新说明"
                                    } else {
                                        "展开全文"
                                    },
                                )
                                AppIconEntry(
                                    if (notesExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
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
            val historyPair = rememberEntry(
                app.history, app.versionName, app.releaseNotes,
            ) {
                // Perf (v10.25.0): re-entry cache
                // keyed by history identity plus
                // version/notes; same rows/notes.
                historyPairCached(app) ?: runDirect {
                val current = app.versionName.trimDirect()
                    .removePrefixDirect("v").removePrefixDirect("V")
                val older =
                    ArrayList<com.tuxunopen.android.data
                        .HistoryEntry>(app.history.sizeDirect())
                val notes = arrayListDirect<String>(app.history.sizeDirect())
                for (entry in app.history) {
                    if (entry.version.trimDirect().removePrefixDirect("v")
                            .removePrefixDirect("V") == current
                    ) continue
                    older.addDirect(entry)
                    notes.addDirect(
                        if (entry.notes.isBlankDirect() ||
                            app.releaseNotes.containsDirect(
                                entry.notes.takeDirect(80),
                            )
                        ) {
                            ""
                        } else {
                            val full =
                                cleanReleaseNotesEntry(entry.notes)
                            if (full.lengthDirect() > 300) {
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
            val olderHistory = historyPair.firstDirect()
            if (olderHistory.isNotEmptyDirect()) {
                val historyNotes = historyPair.secondDirect()
                SectionTitleEntry("版本历史")
                val historyContext =
                    appContextEntry()
                GroupCard {
                    AppColumnPadding18 {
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
                        for (index in
                            shownHistory.indicesDirect()) {
                            val entry =
                                shownHistory[index]
                            if (index > 0) {
                                SpacerH10Entry()
                            }
                            AppTextEntry(
                                entry.version + " · " +
                                    formatDateEntry(entry.publishedAt) +
                                    if (entry.apkSize > 0) {
                                        " · " + formatSizeEntry(entry.apkSize)
                                    } else {
                                        ""
                                    },
                                style = sharedTextStyleEntry(1, SharedFontWeightMedium),
                            )
                            if (historyNotes[index].isNotBlankDirect()) {
                                AppSmallTextEntry(
                                    historyNotes[index],
                                    color = appOnSurfaceVariantColorEntry(),
                                )
                            }
                        }
                        if (olderHistory.sizeDirect() > 3) {
                            AppTextButtonEntry(
                                onClick = {
                                    historyExpanded =
                                        !historyExpanded
                                },
                            ) {
                                AppIconEntry(
                                    if (historyExpanded) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    modifier = SharedSize18,
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    if (historyExpanded) {
                                        "收起，只看最近三条"
                                    } else {
                                        "展开全部 " +
                                            olderHistory.sizeDirect() + " 条"
                                    },
                                )
                            }
                        }
                        val releasesUrl = app.sourceRepo
                            ?.letDirect { "https://github.com/$it/releases" }
                            ?: app.sourceUrl
                        if (releasesUrl != null) {
                            SpacerH6Entry()
                            AppTextButtonEntry(
                                onClick = {
                                    historyContext
                                        .safeOpenUrlEntry(releasesUrl)
                                },
                            ) {
                                AppIconEntry(
                                    IconOpenInNew,
                                    modifier = SharedSize18,
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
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
            val detailRelated = rememberEntry(state.apps, app.id) {
                DetailRelatedCache.get(
                    state.apps, app.id,
                ) ?: runDirect {
                val authorBlank = app.author.isBlankDirect()
                val appFamily = licenseFamilyEntry(app.license)
                val sameAuthor = mutableListOfDirect<CatalogApp>()
                // Slim (v6.89.0): only the top 4 related
                // rows ever show; bounded insertion keeps
                // just those instead of collecting every
                // hit and full-sorting. Strict comparison
                // keeps the stable-sort tie order (catalog
                // order), as on the home sections.
                val scored = arrayListDirect<Pair<CatalogApp, Int>>(4)
                // Perf (v6.89.0): license family cached per
                // license string within this pass; the
                // catalog has few distinct licenses.
                val familyCache = hashMapDirect<String, String>(64)
                for (rel in state.apps) {
                    if (rel.id == app.id) continue
                    if (!authorBlank &&
                        rel.author == app.author
                    ) {
                        if (sameAuthor.sizeDirect() < 4) {
                            sameAuthor.addDirect(rel)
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
                            licenseFamilyEntry(rel.license)
                        } == appFamily &&
                        app.license.isNotBlankDirect()
                    ) {
                        score += 1
                    }
                    if (app.apkSize > 0 && rel.apkSize > 0) {
                        val ratio = maxDirect(app.apkSize, rel.apkSize)
                            .toDoubleDirect() /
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
                        var pos = scored.sizeDirect()
                        while (pos > 0) {
                            val prev = scored[pos - 1]
                            val better = score > prev.secondDirect() ||
                                (score == prev.secondDirect() &&
                                    (rel.quality >
                                        prev.firstDirect().quality ||
                                        (rel.quality ==
                                            prev.firstDirect().quality &&
                                            (rel.stars ?: 0L) >
                                            (prev.firstDirect().stars
                                                ?: 0L))))
                            if (!better) break
                            pos--
                        }
                        if (pos < 4) {
                            scored.addDirect(pos, rel to score)
                            if (scored.sizeDirect() > 4) {
                                scored.removeAtDirect(
                                    scored.lastIndexDirect(),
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
            val sameAuthor = detailRelated.firstDirect()
            if (sameAuthor.isNotEmptyDirect()) {
                SectionTitleEntry("同一作者")
                GroupCard {
                    Column {
                        for (rel in sameAuthor) {
                            AppRowEntry(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(rel) },
                                installed = state.installedEntry(rel),
                                download = state.downloads[rel.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(rel) },
                                onDownload = { state.downloadEntry(rel) },
                                onInstall = { state.installEntry(rel) },
                                onOpen = { state.openEntry(rel) },
                                onCancel = { state.cancelDownloadEntry(rel) },
                            )
                        }
                    }
                }
            }
            // Related apps: scored by same category, same
            // license and similar size (v3.4.0: no reason
            // narration under rows). Same-author apps are
            // already listed above, not repeated.
            val related = detailRelated.secondDirect()
            if (related.isNotEmptyDirect()) {
                SectionTitleEntry("同类推荐")
                GroupCard {
                    Column {
                        for ((rel, _) in related) {
                            AppRowEntry(
                                app = rel,
                                favorite = rel.id in state.favorites,
                                compareSelected = rel.id in state.compareIds,
                                onToggleCompare = { state.toggleCompareEntry(rel) },
                                installed = state.installedEntry(rel),
                                download = state.downloads[rel.id]
                                    ?: SharedDownloadIdle,
                                onClick = { onApp(rel) },
                                onDownload = { state.downloadEntry(rel) },
                                onInstall = { state.installEntry(rel) },
                                onOpen = { state.openEntry(rel) },
                                onCancel = { state.cancelDownloadEntry(rel) },
                            )
                        }
                    }
                }
            }

            RatingNoteCard(state, app)
            SpacerH24Entry()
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
                0, (screenshots.sizeDirect() - 1).coerceAtLeastDirect(0),
            ),
            pageCount = { screenshots.sizeDirect() },
        )
    // Zoom (v8.2.0): pinch or double-tap to read small
    // text in a screenshot; pan while zoomed, pager locks
    // until back at 1x, zoom resets on page change.
    var zoomScale by rememberDirect { mutableFloatStateOf(1f) }
    var zoomOffset by rememberDirect { mutableStateDirect(SharedOffsetZero) }
    val transformState = rememberTransformableState {
        zoomChange, panChange, _ ->
        zoomScale = (zoomScale * zoomChange)
            .coerceInDirect(1f, 4f)
        zoomOffset = if (zoomScale <= 1f) {
            SharedOffsetZero
        } else {
            offsetEntry(
                (zoomOffset.x + panChange.x)
                    .coerceInDirect(-1200f, 1200f),
                (zoomOffset.y + panChange.y)
                    .coerceInDirect(-1200f, 1200f),
            )
        }
    }
    launchedEffectEntry(pagerState.currentPage) {
        hapticsTickEntry()
        zoomScale = 1f
        zoomOffset = SharedOffsetZero
    }
    val galleryScope = appCoroutineScopeEntry()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        AppBoxEntry(
            modifier = SharedFillMaxSize
                .thenDirect(sharedBackgroundModifierEntry(appBackgroundColorEntry())),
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
                    SharedOffsetZero
                }
                RemoteImage(
                    url = screenshots[page],
                    modifier = SharedFillMaxSizePaddingH8V64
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
                                        zoomOffset = SharedOffsetZero
                                    } else {
                                        zoomScale = 2.5f
                                    }
                                },
                            )
                        },
                    contentScale = SharedContentScaleFit,
                    contentDescription = appName +
                        " 截图 ${page + 1}，共 ${screenshots.sizeDirect()} 张",
                )
            }
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .thenDirect(SharedPaddingH12V10),
            ) {
                AppTitleBoldTextEntry(
                    text = appName,
                    color = appOnSurfaceColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis,
                    modifier = sharedWeightEntry(1f),
                )
                AppIconButtonEntry( onClick = onDismiss) {
                    AppDescribedIconEntry(
                        IconClose,
                        contentDescription = "关闭截图",
                    )
                }
            }
            AppColumnCenteredEntry(modifier = Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .thenDirect(SharedPaddingBottom22)) {
                if (screenshots.sizeDirect() > 1) {
                    AppCenterRowEntry(
                        horizontalArrangement =
                            SpacedBy6,
                    ) {
                        for (i in screenshots.indicesDirect()) {
                            AppBoxEntry(
                                modifier = Modifier
                                    .clickableDirect {
                                        galleryScope.launchDirect {
                                            pagerState
                                                .animateScrollToPage(i)
                                        }
                                    }
                                    .thenDirect(SharedPaddingH2V8)
                                    .sizeDirect(
                                    width = if (
                                        i == pagerState.currentPage
                                    ) {
                                        18.dpDirect()
                                    } else {
                                        8.dpDirect()
                                    },
                                    height = 8.dpDirect(),
                                ).backgroundEntry(
                                    color = if (
                                        i == pagerState.currentPage
                                    ) {
                                        appPrimaryColorEntry()
                                    } else {
                                        appOnSurfaceVariantColorEntry()
                                    },
                                    shape = appExtraSmallShapeEntry(),
                                ),
                            )
                        }
                    }
                    SpacerH8Entry()
                }
                if (screenshots.sizeDirect() > 1) {
                    AppCenterRowEntry(
                        horizontalArrangement =
                            SpacedBy16,
                    ) {
                        AppIconButtonEntry(
                            onClick = {
                                galleryScope.launchDirect {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage - 1)
                                            .coerceAtLeastDirect(0),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                        ) {
                            AppDescribedIconEntry(
                                IconMirroredKeyboardArrowLeft,
                                contentDescription = "上一张截图",
                            )
                        }
                        AppSmallTextEntry(
                            "左右滑换图 · 双指或双击放大",
                            color = appOnSurfaceVariantColorEntry(),
                        )
                        AppIconButtonEntry(
                            onClick = {
                                galleryScope.launchDirect {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage + 1)
                                            .coerceAtMostDirect(
                                                screenshots.sizeDirect() - 1,
                                            ),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage <
                                screenshots.sizeDirect() - 1,
                        ) {
                            AppDescribedIconEntry(
                                IconMirroredKeyboardArrowRight,
                                contentDescription = "下一张截图",
                            )
                        }
                    }
                    SpacerH4Entry()
                }
                AppTextEntry(
                    text = "${pagerState.currentPage + 1} / " +
                        "${screenshots.sizeDirect()}",
                    style = sharedTextStyleEntry(7, SharedFontWeightSemiBold),
                    color = appOnSurfaceVariantColorEntry(),
                )
            }
        }
    }
}

@Composable
private fun PermissionGroupRow(group: PermissionGroup) {
    var show by rememberFalseStateEntry()
    // Slim (v4.6.0): a group can hold dozens of items; show
    // the first six plus a count until expanded. The title
    // count and the help dialog are unchanged.
    var itemsExpanded by rememberFalseStateEntry(group)
    val itemsText = rememberEntry(group, itemsExpanded) {
        if (itemsExpanded || group.items.sizeDirect() <= 6) {
            group.items.joinDirect("、")
        } else {
            group.items.takeDirect(6).joinDirect("、") +
                " 等 ${group.items.sizeDirect()} 项"
        }
    }
    AppRowTop(modifier = SharedFillMaxWidthPaddingV5) {
        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
            AppTitleSmallSemiBoldTextEntry(text = group.title + "（" + group.items.sizeDirect() + " 项）")
            AppBodyTextEntry(
                text = itemsText,
                color = appOnSurfaceVariantColorEntry(),
            )
            if (group.items.sizeDirect() > 6) {
                AppTextButtonEntry(
                    onClick = {
                        itemsExpanded = !itemsExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        if (itemsExpanded) {
                            "收起"
                        } else {
                            "展开全部 ${group.items.sizeDirect()} 项"
                        },
                    )
                }
            }
        }
        AppIconButtonEntry( onClick = { show = true }) {
            AppDescribedIconEntry(
                IconHelpOutline,
                contentDescription = group.title + "权限是什么？",
                tint = appPrimaryColorEntry(),
            )
        }
    }
    if (show) {
        AppAlertDialogEntry(
            onDismissRequest = { show = false },
            title = { AppPlainTextEntry(group.title + "权限") },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) {
                    AppBodyTextEntry(
                        group.explanation,
                    )
                }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { show = false }) {
                    AppPlainTextEntry("知道了")
                }
            },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    // Stacked (v2.4.0): the fixed 110dp label column squeezed
    // long values into a narrow strip at large font sizes.
    AppColumnFillMaxWidthPaddingV5 {
        AppTextEntry(
            label,
            style = appLabelLargeStyleEntry(),
            color = appOnSurfaceVariantColorEntry(),
        )
        AppBodyTextEntry(
            value,
            modifier = SharedFillMaxWidth,
        )
    }
}


@Composable
private fun HelpRow(label: String, value: String, helpTitle: String, helpBody: String) {
    var show by rememberFalseStateEntry()
    // Stacked (v2.4.0): fixed 96dp label + value + help button
    // in one row squeezed the value at large font sizes.
    // Slim (v4.3.0): the ? sits beside the label instead of a
    // full-width "X 是什么？" button under every row; the
    // explanation dialog is unchanged.
    AppColumnFillMaxWidthPaddingV4 {
        AppCenterRowEntry() {
            AppTextEntry(
                label,
                style = appLabelLargeStyleEntry(),
                color = appOnSurfaceVariantColorEntry(),
                modifier = sharedWeightEntry(1f),
            )
            AppIconButtonEntry( onClick = { show = true }) {
                AppDescribedIconEntry(
                    IconHelpOutline,
                    contentDescription = label + "是什么？",
                    tint = appPrimaryColorEntry(),
                    modifier = SharedSize20,
                )
            }
        }
        AppBodySemiBoldTextEntry(
            value,
            modifier = SharedFillMaxWidth,
        )
    }
    if (show) {
        AppAlertDialogEntry(
            onDismissRequest = { show = false },
            title = { AppPlainTextEntry(helpTitle) },
            text = {
                AppColumnEntry(
                    modifier = Modifier.verticalScrollWithScrollbarEntry(),
                ) { AppBodyTextEntry(helpBody) }
            },
            confirmButton = {
                AppTextButtonEntry( onClick = { show = false }) { AppPlainTextEntry("知道了") }
            },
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
    return buildStringDirect(512) {
        appendLineDirect("【" + app.name + "】" + app.intro)
        if (app.description.isNotBlankDirect() &&
            app.description.trimDirect() != app.intro.trimDirect()
        ) {
            appendLineDirect(app.description.trimDirect().takeDirect(300))
        }
        appendLineDirect()
        appendLineDirect("作者：" + app.author)
        appendLineDirect("分类：" + app.category)
        appendLineDirect(
            "版本：" + app.versionName +
                if (app.apkSize > 0) {
                    " · 安装包 " + formatSizeEntry(app.apkSize)
                } else {
                    ""
                },
        )
        appendLineDirect(
            "更新：" + formatAgeDirect(app.publishedAt) +
                "（" + formatDateEntry(app.publishedAt) + "）",
        )
        appendLineDirect(
            "许可证：" + app.licenseName +
                if (app.license.isNotBlankDirect() &&
                    app.license != app.licenseName
                ) {
                    "（" + app.license + "）"
                } else {
                    ""
                },
        )
        appendLineDirect("官方来源：" + app.sourceLabel)
        app.stars?.letDirect {
            appendLineDirect("GitHub 星标：" + formatStarsEntry(it))
        }
        if (app.packageName.isNotBlankDirect()) {
            appendLineDirect("包名：" + app.packageName)
        }
        appendLineDirect()
        if (app.isExternal) {
            appendLineDirect(
                "这个项目许可证不允许商店内下载，" +
                    "去作者官方页面获取：",
            )
        } else {
            appendLineDirect(
                "在 TuxunOpen 图寻开源商店里可以直接下载，" +
                    "安装包直连作者官方渠道，装之前会核对包名与校验值。",
            )
            appendLineDirect("官方页面：")
        }
        if (!link.isNullOrBlankDirect()) appendLineDirect(link)
        appendDirect("—— 来自 TuxunOpen · GitHub 与 F-Droid 开源 App 精选")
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
    val out = stringBuilderDirect(1024)
    var kept = 0
    for (line in raw.linesDirect()) {
        val cleaned = line.trimDirect()
            .removePrefixDirect("##").removePrefixDirect("#").trimDirect()
            .stripMdLinksDirect()
            .replaceDirect("**", "").replaceDirect("`", "")
            .stripMdBulletDirect()
        if (cleaned.isBlankDirect()) continue
        if (kept > 0) out.appendDirect('\n')
        out.appendDirect(cleaned)
        kept++
        if (kept >= 60) break
    }
    return out.toStringDirect()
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
    val built = groupPermissionsEntry(raw)
    permGroupsSource = raw
    permGroupsCache = built
    return built
}

private fun cleanNotesCached(raw: String): String {
    val cached = cleanNotesCache
    if (cached != null && cleanNotesSource === raw) {
        return cached
    }
    val built = cleanReleaseNotesEntry(raw)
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
    val day = todayEpochDayEntry()
    val cached = dateChipCache
    if (cached != null && dateChipApp === app &&
        dateChipDay == day
    ) {
        return cached
    }
    val built = formatDateEntry(app.publishedAt) + " · " +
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
        if (out.sizeDirect() >= 3) break
        out.addDirect(entry)
    }
    shownHistorySource = olderHistory
    shownHistoryCache = out
    return out
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun InfoRowDirect(label: String, value: String) {
    InfoRow(label = label, value = value)
}

@Composable
private fun HelpRowDirect(label: String, value: String, helpTitle: String, helpBody: String) {
    HelpRow(label = label, value = value, helpTitle = helpTitle, helpBody = helpBody)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun licenseExplanationEntry(spdx: String): String =
    licenseExplanation(spdx = spdx)

internal fun cleanReleaseNotesEntry(raw: String): String =
    cleanReleaseNotes(raw = raw)

private fun permissionGroupsCachedEntry(
    raw: List<String>,
): List<PermissionGroup> =
    permissionGroupsCached(raw = raw)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun HelpRowEntry(label: String, value: String, helpTitle: String, helpBody: String) =
    HelpRowDirect(label = label, value = value, helpTitle = helpTitle, helpBody = helpBody)

@Composable
private fun InfoRowEntry(label: String, value: String) =
    InfoRowDirect(label = label, value = value)
