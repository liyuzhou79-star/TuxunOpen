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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatAge
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.highRiskPermissionCount
import com.tuxunopen.android.data.isPermissionLight
import com.tuxunopen.android.data.isPermissiveLicense
import com.tuxunopen.android.data.isSmallApp
import com.tuxunopen.android.data.isPopularApp
import com.tuxunopen.android.data.isScreenshotRich
import com.tuxunopen.android.data.isProfileComplete
import com.tuxunopen.android.data.profileMissingParts
import com.tuxunopen.android.data.isDescriptionRich
import com.tuxunopen.android.data.licenseUnknown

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
    var techExpanded by remember(app.id) { mutableStateOf(false) }
    var showShareCard by remember(app.id) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        MediumTopAppBar(
            title = { Text(app.name, fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                }
            },
        )
        // Landscape / wide two-pane (v1.1.0): summary + install
        // pinned left, details scroll right. Portrait keeps the
        // single scroll column exactly as before.
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 720.dp
            Row(modifier = Modifier.fillMaxSize()) {
                if (wide) {
                    Column(
                        modifier = Modifier.weight(0.38f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 16.dp, end = 4.dp,
                                top = 12.dp, bottom = 12.dp,
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(14.dp),
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme
                                    .colorScheme.primaryContainer,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                            ) {
                                AppIcon(app, size = 88)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Text(
                                    "作者：${app.author}",
                                    style = MaterialTheme.typography
                                        .bodyLarge,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Spacer(Modifier.height(8.dp))
                                SourceBadge(app)
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    app.description,
                                    style = MaterialTheme.typography
                                        .bodyLarge,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Spacer(Modifier.height(18.dp))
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
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                if (state.pausedAll &&
                                    (download is
                                        DownloadState.Downloading ||
                                        download ==
                                        DownloadState.Queued)
                                ) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        "已全部暂停，进度保留着，" +
                                            "去下载队列点「继续全部」" +
                                            "接着下。",
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onPrimaryContainer,
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    "版本 ${app.versionName} · " +
                                        formatSize(app.apkSize) +
                                        " · " + app.category,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Text(
                                    app.licenseName +
                                        (app.stars?.let {
                                            " · ★ " + formatStars(it)
                                        } ?: ""),
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    IconButton(
                                        onClick = {
                                            state.toggleFavorite(app)
                                        },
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
                                            .onPrimaryContainer,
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!wide) {
            // Hero: who this app is, at a glance.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app, size = 88)
                        Spacer(Modifier.width(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                app.name,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "作者：${app.author}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Spacer(Modifier.height(8.dp))
                            SourceBadge(app)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        app.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(18.dp))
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
                        Spacer(Modifier.width(4.dp))
                        val shareContext =
                            androidx.compose.ui.platform.LocalContext.current
                        IconButton(onClick = {
                            Haptics.tick()
                            shareContext.safeStartActivity(
                                android.content.Intent.createChooser(
                                    android.content.Intent(
                                        android.content.Intent.ACTION_SEND,
                                    ).apply {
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
                        }) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = "分享 ${app.name}",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        IconButton(onClick = { state.toggleFavorite(app) }) {
                            AnimatedContent(
                                targetState = app.id in state.favorites,
                                label = "favorite",
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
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
                    if (download is DownloadState.Downloading &&
                        (download.note != null || download.attempt > 1)
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = download.note
                                ?: "网络中断，正在重试" +
                                "（第 ${download.attempt} 次）…",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                    }
                    if (download is DownloadState.Failed) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                download.reason,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        when {
                            installed != null ->
                                "你手机里已经装了 ${installed.versionName ?: "一个版本"}，" +
                                    if (app.isExternal) {
                                        "新版要去作者官方页面获取，" +
                                            "装好回来这里能打开。"
                                    } else {
                                        "点上面就能更新或打开。"
                                    }
                            app.isExternal ->
                                "这个 App 的许可证不允许商店内下载，" +
                                    "点上面去作者官方页面获取，" +
                                    "商店不存包、不做镜像。"
                            else ->
                                "点安装后会在商店里直接下载，装之前会先核对，" +
                                    "不用去别的网站找安装包。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            // Plain facts as info chips: version / size / updated /
            // category. FlowRow wraps long version names instead of
            // squeezing them off-screen (v1.8.0 audit).
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoChip("版本 ${app.versionName}", Icons.Filled.NewReleases)
                if (app.isExternal) {
                    InfoChip("官方外链", Icons.Filled.OpenInNew)
                } else {
                    InfoChip(formatSize(app.apkSize), Icons.Filled.Scale)
                }
                InfoChip(
                    com.tuxunopen.android.data
                        .formatAge(app.publishedAt),
                    Icons.Filled.CalendarMonth,
                )
                InfoChip(app.category, Icons.Filled.Folder)
            }

            }
            // External-only guide card (v2.3.0): why this app
            // cannot be downloaded in-store, and the exact
            // three steps to get it from the author. Buttons
            // full-width below the text, never beside it.
            if (app.isExternal) {
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "为什么要去官方页面下载？",
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "它的许可证（${app.licenseName}）不允许" +
                                "商店在店内分发安装包，所以这里只" +
                                "展示介绍。TuxunOpen 不存包、不提供" +
                                "镜像，下载永远直连作者官方页面。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "1. 点下面按钮，去作者官方 GitHub 页面\n" +
                                "2. 在那边找到最新版安装包下载\n" +
                                "3. 装好后回来，商店能认出已装版本，" +
                                "有新版会在更新页提醒你",
                            style = MaterialTheme.typography
                                .bodyMedium,
                        )
                        Spacer(Modifier.height(14.dp))
                        val extContext =
                            androidx.compose.ui.platform
                                .LocalContext.current
                        val extClipboard = androidx.compose.ui
                            .platform.LocalClipboardManager.current
                        val extUrl = app.sourceUrl
                            ?: app.sourceRepo?.let {
                                "https://github.com/$it"
                            }
                        Button(
                            onClick = {
                                extContext.safeOpenUrl(extUrl)
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(
                                Icons.Filled.OpenInNew,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("前往官方 GitHub")
                        }
                        if (!extUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    extClipboard.setText(
                                        androidx.compose.ui.text
                                            .AnnotatedString(extUrl),
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("复制官方链接") }
                        }
                    }
                }
            }
            // Quality score (v1.0.0): catalog-record completeness,
            // said plainly so it is never read as an app rating.
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "质量分",
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        if (app.quality >= 0) {
                            Text(
                                "${app.quality} 分" +
                                    (qualityTier(app.quality)
                                        ?.let { " · $it" } ?: ""),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .primary,
                            )
                        } else {
                            Text(
                                "还没评分",
                                style = MaterialTheme.typography
                                    .titleMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    if (app.quality >= 0) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = {
                                app.quality.coerceIn(0, 100) / 100f
                            },
                            modifier = Modifier.fillMaxWidth()
                                .height(8.dp)
                                .clip(MaterialTheme.shapes.extraSmall),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (app.quality >= 0) {
                            "满分 100，看的是这个 App 在商店里的资料" +
                                "齐不齐：图标、截图、权限、版本历史、" +
                                "校验值和介绍。分高说明资料全、好判断，" +
                                "不是给 App 本身打的好坏分。"
                        } else {
                            "目录还没给它打分，下次目录更新后会补上。" +
                                "这不代表 App 有问题。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    if (app.healthScore >= 0) {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Text(
                                "链接健康",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "${app.healthScore} 分",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (
                                    app.healthScore >= 90
                                ) {
                                    MaterialTheme.colorScheme
                                        .primary
                                } else {
                                    MaterialTheme.colorScheme
                                        .error
                                },
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = {
                                app.healthScore
                                    .coerceIn(0, 100) / 100f
                            },
                            modifier = Modifier.fillMaxWidth()
                                .height(8.dp)
                                .clip(
                                    MaterialTheme.shapes
                                        .extraSmall,
                                ),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (app.healthFlags.isEmpty()) {
                                "巡检没发现死链接，下载地址和" +
                                    "官方页面都通。"
                            } else {
                                "巡检发现：" +
                                    app.healthFlags
                                        .joinToString("、") +
                                    "。下载前留意，失败了" +
                                    "可以去官方页面看看。"
                            },
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    if (isStale(app)) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            StaleBadge(app)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "超过一年没发新版了（" +
                                    formatAge(app.publishedAt) +
                                    "），作者可能已经停更。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .error,
                            )
                        }
                    }
                }
            }

            // Update subscription + compare entry (v1.2.0).
            GroupCard {
                SwitchRow(
                    Icons.Filled.NotificationsActive,
                    "更新提醒订阅",
                    if (app.id in state.subscriptions) {
                        "已订阅：装着的它有新版就发通知，" +
                            "设置里的总开关关着也照样提醒这一款；" +
                            "忽略了它的更新则不提醒"
                    } else {
                        "打开后，装着的它有新版就发通知，" +
                            "总开关关着也提醒这一款，" +
                            "不用盯着更新页"
                    },
                    app.id in state.subscriptions,
                ) { state.toggleSubscription(app) }
                SwitchRow(
                    Icons.Filled.Person,
                    "关注作者「" + app.author + "」",
                    if (state.isCatalogSubscribed(
                            CatalogSubscriptionKind.AUTHOR, app.author,
                        )
                    ) {
                        "已关注：这位作者有新 App 收录就提醒你，" +
                            "在「我的 → 订阅管理」里能管"
                    } else {
                        "打开后，这位作者有新 App 收录就提醒你"
                    },
                    state.isCatalogSubscribed(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    ),
                ) {
                    state.toggleCatalogSubscription(
                        CatalogSubscriptionKind.AUTHOR, app.author,
                    )
                }
                SwitchRow(
                    Icons.Filled.Category,
                    "关注分类「" + app.category + "」",
                    if (state.isCatalogSubscribed(
                            CatalogSubscriptionKind.CATEGORY,
                            app.category,
                        )
                    ) {
                        "已关注：这个分类有新 App 收录就提醒你，" +
                            "在「我的 → 订阅管理」里能管"
                    } else {
                        "打开后，这个分类有新 App 收录就提醒你"
                    },
                    state.isCatalogSubscribed(
                        CatalogSubscriptionKind.CATEGORY, app.category,
                    ),
                ) {
                    state.toggleCatalogSubscription(
                        CatalogSubscriptionKind.CATEGORY, app.category,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "分享卡片图片",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "生成一张带介绍和官方链接的图，" +
                                "发给朋友或保存到相册",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    }
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            showShareCard = true
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("生成预览") }
                }
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                    Icon(
                        Icons.Filled.CompareArrows,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "加入对比",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            when {
                                app.id in state.compareIds &&
                                    state.compareIds.size >= 2 ->
                                    "已选好两个，点下面看并排对比表"
                                app.id in state.compareIds ->
                                    "已加入，再选一个就能并排比"
                                state.compareIds.size >= 2 ->
                                    "对比已选满两个，加入会换掉最早选的那个"
                                else ->
                                    "和另一个 App 并排比体积、星标、权限这些"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (app.id in state.compareIds &&
                        state.compareIds.size >= 2
                    ) {
                        Button(
                            onClick = onCompare,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("看对比") }
                    } else {
                        OutlinedButton(
                            onClick = { state.toggleCompare(app) },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                if (app.id in state.compareIds) {
                                    "移出"
                                } else {
                                    "加入"
                                },
                            )
                        }
                    }
                }
            }

            // Personal rating + note (v1.4.0, data store).
            RatingNoteCard(state, app)
            if (showShareCard) {
                ShareCardDialog(state, app) { showShareCard = false }
            }

            val ageDays = try {
                val d = java.text.SimpleDateFormat(
                    "yyyy-MM-dd", java.util.Locale.US,
                ).parse((app.publishedAt ?: "").substringBefore('T'))
                if (d == null) 0L else
                    (System.currentTimeMillis() - d.time) / 86_400_000L
            } catch (_: Exception) {
                0L
            }
            if (app.apkSize > 104_857_600L && !app.isExternal) {
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "这个 App 比较大",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "安装包 " + formatSize(app.apkSize) +
                                "，建议连 Wi-Fi 再下载，省流量也更快。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            if (ageDays > 365) {
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "这个 App 超过一年没更新了",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            "作者可能已经停更。装之前想清楚：旧版本可能有" +
                                "没修的安全问题，也可能和新系统不合。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }

            // Pre-install checklist (v2.5.0): the facts that
            // decide "装不装" in one stacked card, honest about
            // unknowns (external size, uncollected permissions).
            SectionTitle("装之前先看一眼")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val checkLines = listOf(
                        "来源：" + app.sourceLabel +
                            if (app.isExternal) {
                                "（官方外链，去作者页面下载）"
                            } else {
                                "（商店内直连官方渠道下载）"
                            },
                        "许可证：" + app.licenseName,
                        if (app.isExternal) {
                            "安装包大小：去官方页面看，商店不代下"
                        } else {
                            "安装包大小：" + formatSize(app.apkSize) +
                                "，装前会核对包名与校验值"
                        },
                        if (app.permissions.isEmpty()) {
                            "权限：目录里还没记录，不等于不要权限，" +
                                "装好后详情页能看真实清单"
                        } else {
                            "权限：目录记录了 " +
                                app.permissions.size +
                                " 项，下面有大白话分组"
                        },
                        if (app.screenshots.isEmpty()) {
                            "截图：作者官方渠道暂时没放"
                        } else {
                            "截图：官方截图 " +
                                app.screenshots.size + " 张"
                        },
                        "最近更新：" + formatAge(app.publishedAt) +
                            if (app.stale || ageDays > 365) {
                                "，已经很久没更新，装前想清楚"
                            } else {
                                ""
                            },
                    )
                    for ((index, line) in checkLines.withIndex()) {
                        if (index > 0) Spacer(Modifier.height(8.dp))
                        Text(
                            line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }

            // Size vs category average (v2.7.0): real catalog
            // numbers only; external/unknown sizes say so plainly.
            SectionTitle("和同类比大小")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val peers = state.apps.filter {
                        it.category == app.category &&
                            !it.isExternal && it.apkSize > 0
                    }
                    val avg = if (peers.isEmpty()) {
                        0L
                    } else {
                        peers.sumOf { it.apkSize } / peers.size
                    }
                    val line = when {
                        app.isExternal ->
                            "这是官方外链 App，安装包大小去" +
                                "官方页面看。店内同分类 " +
                                peers.size + " 个 App 平均 " +
                                formatSize(avg) + "，可以参考。"
                        app.apkSize <= 0 || avg <= 0 ->
                            "目录里还没有这个 App 的体积" +
                                "记录，比不了大小。"
                        app.apkSize < avg ->
                            "这个 App " + formatSize(app.apkSize) +
                                "，比同分类平均 " +
                                formatSize(avg) + " 小，相对轻量。"
                        app.apkSize > avg ->
                            "这个 App " + formatSize(app.apkSize) +
                                "，比同分类平均 " +
                                formatSize(avg) +
                                " 大，下载和占用都会多一些。"
                        else ->
                            "这个 App " + formatSize(app.apkSize) +
                                "，和同分类平均差不多。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    if (!app.isExternal && app.apkSize > 0 &&
                        avg > 0
                    ) {
                        Spacer(Modifier.height(10.dp))
                        val frac = (app.apkSize.toFloat() /
                            (avg * 2).toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth()
                                .height(8.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "条越长体积越大，中间位置约等于" +
                                "同分类平均。",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }


            // Permission-light verdict (v2.8.0): recorded
            // permissions <=12 and none high-risk counts as
            // light; unknown is said plainly, never light.
            SectionTitle("权限克制吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val highCount =
                        highRiskPermissionCount(app)
                    val line = when {
                        app.permissions.isEmpty() ->
                            "目录里还没记录这个 App 的权限，" +
                                "所以判断不了克不克制——未知" +
                                "不等于不要权限。装好后下面" +
                                "能看真实清单。"
                        isPermissionLight(app) ->
                            "克制：目录记录了 " +
                                app.permissions.size +
                                " 项权限，没有位置、相机、" +
                                "麦克风、短信、通讯录这类" +
                                "高风险权限。"
                        highCount > 0 ->
                            "不算克制：目录记录了 " +
                                app.permissions.size +
                                " 项权限，其中 " + highCount +
                                " 项是高风险的（位置/相机/" +
                                "麦克风/短信/通讯录等）。" +
                                "功能需要的话可以装，敏感" +
                                "权限系统会再问你一次。"
                        else ->
                            "不算克制：没有高风险权限，但" +
                                "目录记录了 " +
                                app.permissions.size +
                                " 项，超过 12 项的克制线。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：记录不超过 12 项且无高风险" +
                            "才算克制；首页「权限克制精选」" +
                            "和各页筛选用的都是这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Permissive-license verdict (v2.9.0): MIT/Apache/
            // BSD family counts as permissive; copyleft is said
            // plainly without calling it bad, and an unrecorded
            // license never counts as permissive.
            SectionTitle("许可证宽松吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val line = when {
                        licenseUnknown(app) ->
                            "目录里还没记录这个 App 的" +
                                "许可证，所以判断不了宽不" +
                                "宽松——未标注不等于随便用，" +
                                "想改想分享先去官方仓库确认。"
                        isPermissiveLicense(app) ->
                            "宽松：这个 App 用的是 " +
                                app.license +
                                " 许可证，能用、能改、能" +
                                "分享，保留原作者的版权" +
                                "声明就行。"
                        else ->
                            "不算宽松：这个 App 用的是 " +
                                app.license +
                                " 许可证，属于改了也要" +
                                "开源的那类。这不是不好，" +
                                "只是规矩不同；自己装来用" +
                                "完全没问题。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：MIT、Apache、BSD、ISC、" +
                            "Zlib、Unlicense、CC0 算宽松；" +
                            "首页「许可证宽松精选」和各页" +
                            "筛选用的都是这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Small-app verdict (v3.0.0): under 10 MiB in-store
            // counts as small; external / unknown size is said
            // plainly and never dressed up as small.
            SectionTitle("小体积吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val line = when {
                        app.isExternal ->
                            "判断不了：这个 App 是官方外链，" +
                                "商店里没有它的安装包大小，" +
                                "去官方页面能看到实际体积。"
                        app.apkSize <= 0L ->
                            "判断不了：目录里还没记录这个" +
                                " App 的安装包大小，刷新目录" +
                                "后再看看。"
                        isSmallApp(app) ->
                            "小体积：安装包只有 " +
                                formatSize(app.apkSize) +
                                "，不到 10 MB，省流量也" +
                                "省空间。"
                        else ->
                            "不算小：安装包有 " +
                                formatSize(app.apkSize) +
                                "，超过 10 MB。功能多的" +
                                " App 大一点很正常，空间" +
                                "紧张可以看看同类小体积的。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：店内下载且安装包不到 " +
                            "10 MB 算小体积；首页「轻量" +
                            "小应用」和各页筛选用的都是" +
                            "这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Popular verdict (v3.1.0): >=10k recorded stars
            // counts as popular; unknown stars is said plainly
            // and never dressed up as popular or unpopular.
            SectionTitle("人气高吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val line = when {
                        app.stars == null ->
                            "判断不了：目录里还没记录这个" +
                                " App 的星标数（多半是只在" +
                                " F-Droid 上架），人气高不" +
                                "高不能光看这个。"
                        isPopularApp(app) ->
                            "人气高：已经有 " + app.stars +
                                " 个星标，过万了，说明用" +
                                "的人很多。星标多不代表一" +
                                "定适合你，装之前先看权限" +
                                "和截图。"
                        else ->
                            "还没到人气高：现在有 " +
                                app.stars + " 个星标，没过" +
                                "万。星标少不代表不好，小" +
                                "众 App 也可能正合你用。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：记录到的星标过万算人气" +
                            "高；首页「大家都在用」和各" +
                            "页筛选用的都是这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Screenshot-rich verdict (v3.2.0): >=3 official
            // shots counts as rich; fewer is said plainly.
            SectionTitle("截图齐全吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val line = when {
                        isScreenshotRich(app) ->
                            "截图齐全：官方放了 " +
                                app.screenshots.size +
                                " 张截图，装之前能先看清" +
                                "长什么样。往下翻就能看，" +
                                "点任意一张全屏看。"
                        app.screenshots.isNotEmpty() ->
                            "还不够齐全：官方只放了 " +
                                app.screenshots.size +
                                " 张截图，能看个大概，" +
                                "细节还得装上才知道。"
                        else ->
                            "一张截图都没有：作者官方" +
                                "渠道暂时没放截图，装之" +
                                "前看不到长什么样。介意" +
                                "的话可以先去官方页面看" +
                                "看。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：官方截图至少三张算截" +
                            "图齐全；首页「截图齐全精" +
                            "选」和各页筛选用的都是这" +
                            "个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Description-rich verdict (v3.3.0): intro of
            // at least 60 chars counts as clear; shorter is
            // said plainly, never dressed up.
            SectionTitle("介绍清楚吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val chars = app.description.trim().length
                    val line = when {
                        isDescriptionRich(app) ->
                            "介绍清楚：介绍了 " + chars +
                                " 个字，装之前能先了解" +
                                "它能干什么。"
                        chars > 0 ->
                            "介绍偏短：只有 " + chars +
                                " 个字，能看个大概，细" +
                                "节还得装上才知道。介绍" +
                                "短不代表不好。"
                        else ->
                            "还没介绍：作者暂时没写" +
                                "介绍，装之前了解得少。" +
                                "介意的话可以先去官方" +
                                "页面看看。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：介绍至少六十字算介" +
                            "绍清楚；首页「介绍清楚" +
                            "精选」和各页筛选用的都" +
                            "是这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            // Profile-complete verdict (v3.3.0): icon +
            // screenshot + known license + intro, all four;
            // missing parts are named plainly.
            SectionTitle("资料齐全吗")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    val missing = profileMissingParts(app)
                    val line = if (isProfileComplete(app)) {
                        "资料齐全：官方图标有、截图 " +
                            app.screenshots.size +
                            " 张、许可证是 " +
                            app.license +
                            "、介绍也写了，装之前" +
                            "能看清再决定。"
                    } else {
                        "还差" + missing.size + "项：" +
                            missing.joinToString("、") +
                            "暂时没有。资料不齐不" +
                            "代表不好，只是装之前" +
                            "能确认的少一些。"
                    }
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "口径：图标、截图、许可证、" +
                            "介绍四项全有算资料齐全；" +
                            "首页「资料齐全精选」和各" +
                            "页筛选用的都是这个口径。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }

            if (app.screenshots.isNotEmpty()) {
                SectionTitle("长什么样（" + app.screenshots.size + " 张）")
                var viewerIndex by remember(app.id) {
                    mutableStateOf<Int?>(null)
                }
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    for ((index, shot) in app.screenshots.withIndex()) {
                        Card(
                            onClick = {
                                viewerIndex = index
                                Haptics.tick()
                            },
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor =
                                    MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                        ) {
                            RemoteImage(
                                url = shot,
                                // Fit, not Crop (v2.4.0): landscape
                                // screenshots were cropped into a
                                // portrait strip; show them whole.
                                modifier = Modifier
                                    .widthIn(min = 180.dp, max = 240.dp)
                                    .height(300.dp),
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                contentDescription = app.name +
                                    " 截图 ${index + 1}，点按全屏看",
                            )
                        }
                    }
                }
                Text(
                    "截图来自作者官方渠道，点任意一张全屏看，左右滑换图。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                viewerIndex?.let { startIndex ->
                    ScreenshotGallery(
                        screenshots = app.screenshots,
                        startIndex = startIndex,
                        appName = app.name,
                        onDismiss = { viewerIndex = null },
                    )
                }
            } else {
                // Honest no-screenshot card (v2.4.0): say so and
                // point at the official page instead of silence.
                SectionTitle("长什么样")
                GroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            "作者官方渠道暂时没放截图",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "商店只用作者官方渠道的图片，不拿" +
                                "别处的图充数。想先看长什么样，" +
                                "可以去官方页面看。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        val shotContext =
                            androidx.compose.ui.platform
                                .LocalContext.current
                        val officialUrl = app.sourceUrl
                            ?: app.sourceRepo?.let {
                                "https://github.com/$it"
                            }
                        if (!officialUrl.isNullOrBlank()) {
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    shotContext.safeOpenUrl(
                                        officialUrl,
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("去官方页面看")
                            }
                        }
                    }
                }
            }

            val sameAuthor = state.apps.filter {
                it.author == app.author && it.id != app.id &&
                    app.author.isNotBlank()
            }.take(8)
            if (sameAuthor.isNotEmpty()) {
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
            // Related apps (v1.3.0): scored by same category,
            // same license and similar size, with the reason
            // said out loud under each row. Same-author apps are
            // already listed above, so they are not repeated.
            val related = state.apps
                .filter {
                    it.id != app.id &&
                        !(it.author == app.author &&
                            app.author.isNotBlank())
                }
                .map { rel ->
                    val reasons = mutableListOf<String>()
                    var score = 0
                    if (rel.category == app.category) {
                        score += 3
                        reasons += "同分类（${app.category}）"
                    }
                    if (rel.license.isNotBlank() &&
                        rel.license.equals(
                            app.license, ignoreCase = true,
                        )
                    ) {
                        score += 2
                        reasons += "同许可证（${rel.license}）"
                    } else if (
                        licenseFamily(rel.license) ==
                        licenseFamily(app.license) &&
                        app.license.isNotBlank()
                    ) {
                        score += 1
                        reasons += "许可证类型相近" +
                            "（${licenseFamily(app.license)}）"
                    }
                    if (app.apkSize > 0 && rel.apkSize > 0) {
                        val ratio = maxOf(app.apkSize, rel.apkSize)
                            .toDouble() /
                            minOf(app.apkSize, rel.apkSize)
                        when {
                            ratio <= 1.5 -> {
                                score += 2
                                reasons += "体积相近（" +
                                    formatSize(rel.apkSize) +
                                    "，这个是 " +
                                    formatSize(app.apkSize) + "）"
                            }
                            ratio <= 3.0 -> {
                                score += 1
                                reasons += "体积接近（" +
                                    formatSize(rel.apkSize) + "）"
                            }
                        }
                    }
                    Triple(rel, score, reasons)
                }
                .filter { it.second > 0 }
                .sortedWith(
                    compareByDescending<Triple<CatalogApp, Int, List<String>>> {
                        it.second
                    }.thenByDescending { it.first.quality }
                        .thenByDescending { it.first.stars ?: 0L },
                )
                .take(6)
            if (related.isNotEmpty()) {
                SectionTitle("同类推荐")
                Text(
                    "按同分类、同许可证、体积相近挑的，" +
                        "每条下面写了推荐理由。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 4.dp, bottom = 8.dp,
                    ),
                )
                GroupCard {
                    Column {
                        for ((rel, _, reasons) in related) {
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
                            Text(
                                "推荐理由：" +
                                    reasons.joinToString(" · "),
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .primary,
                                modifier = Modifier.padding(
                                    start = 18.dp, end = 18.dp,
                                    bottom = 10.dp,
                                ),
                            )
                        }
                    }
                }
            }

            SectionTitle("它要的权限")
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (installed != null &&
                        installed.permissions.isNotEmpty()
                    ) {
                        Text(
                            "这是你手机里已装版本真实声明的 " +
                                "${installed.permissions.size} 项权限，" +
                                "按用途分组，点问号看大白话说明。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        for (group in groupPermissions(
                            installed.permissions,
                        )) {
                            PermissionGroupRow(group)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "权限越少越好。敏感权限（位置、通讯录、短信）" +
                                "如果和这个 App 的功能对不上，就别装。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else if (installed != null) {
                        Text(
                            "已装版本没有声明任何权限，很干净。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else if (app.permissions.isNotEmpty()) {
                        Text(
                            "还没装，这是目录从官方来源拿到的 " +
                                "${app.permissions.size} 项权限，" +
                                "按用途分组，点问号看大白话说明。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(Modifier.height(8.dp))
                        for (group in groupPermissions(app.permissions)) {
                            PermissionGroupRow(group)
                        }
                    } else {
                        Text(
                            "还没装，暂时看不到它要哪些权限：" +
                                "目录里还没有这个 App 的权限清单。" +
                                "装好之后回到这一页，这里会列出它真实" +
                                "声明的全部权限。安装时系统也会逐项" +
                                "让你确认，敏感权限可以拒绝。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            // Permission risk reading (v1.5.0): high/medium/low
            // per permission plus dangerous-combination calls.
            PermissionRiskCard(app, installed)

            if (app.releaseNotes.isNotBlank()) {
                SectionTitle("这次更新了什么")
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                ) {
                    Text(
                        text = cleanReleaseNotes(app.releaseNotes),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }

            // Version history entry: catalog keeps only the newest build,
            // older releases live on the author's official releases page.
            SectionTitle("版本历史")
            val historyContext = androidx.compose.ui.platform.LocalContext.current
            GroupCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "目录里的最新版",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Badge(
                            containerColor = MaterialTheme.colorScheme
                                .primaryContainer,
                            contentColor = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        ) { Text("当前版本") }
                    }
                    Spacer(Modifier.height(8.dp))
                    InfoRow(
                        "版本",
                        app.versionName +
                            (app.versionCode?.let { "（versionCode $it）" } ?: ""),
                    )
                    InfoRow(
                        "发布时间",
                        formatDate(app.publishedAt) + " · " +
                            formatAge(app.publishedAt),
                    )
                    InfoRow(
                        "安装包",
                        (if (app.apkName.isNotBlank()) app.apkName + " · " else "") +
                            formatSize(app.apkSize),
                    )
                    if (installed != null) {
                        InfoRow(
                            "你手机里",
                            (installed.versionName ?: "未知版本") +
                                if (hasUpdate(app, installed)) {
                                    "，可以更新到上面这个版本"
                                } else {
                                    "，已经是最新版"
                                },
                        )
                    }
                    if (app.history.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "最近几个版本",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        for (entry in app.history) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                entry.version + " · " +
                                    formatDate(entry.publishedAt) +
                                    if (entry.apkSize > 0) {
                                        " · " + formatSize(entry.apkSize)
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (entry.notes.isNotBlank()) {
                                Text(
                                    cleanReleaseNotes(entry.notes)
                                        .take(300),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "商店目录只保留每个 App 的最新版，这样下载到的永远是" +
                            "作者最新修好的版本。想看以前每个版本改了什么，" +
                            "去作者的官方发布页，那里有完整的版本历史和更新说明。" +
                            "旧版本可能有没修的安全问题，不建议装旧版。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (app.releaseNotes.isBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "官方这次没写更新说明，发布页上可能有更详细的内容。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    val releasesUrl = app.sourceRepo
                        ?.let { "https://github.com/$it/releases" }
                        ?: app.sourceUrl
                    val repoUrl = app.sourceRepo
                        ?.let { "https://github.com/$it" }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (releasesUrl != null) {
                            Button(
                                onClick = {
                                    // safeOpenUrl (v2.8.0 audit):
                                    // sourceUrl is catalog data,
                                    // never bare Uri.parse it.
                                    historyContext
                                        .safeOpenUrl(releasesUrl)
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Icon(
                                    Icons.Filled.OpenInNew,
                                    contentDescription = null,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (app.sourceRepo != null) {
                                        "查看官方发布页"
                                    } else {
                                        "查看官方页面"
                                    },
                                )
                            }
                        }
                        if (repoUrl != null) {
                            OutlinedButton(
                                onClick = {
                                    historyContext
                                        .safeOpenUrl(repoUrl)
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("官方仓库") }
                        }
                    }
                }
            }

            // Version comparison + size composition (v1.5.0).
            VersionCompareCard(app, installed)
            SizeCompositionCard(state, app, installed)

            // Source & license in plain words; technical details expandable.
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "来源靠谱吗？",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (app.isExternal) {
                            "这个 App 的许可证（${app.licenseName}）不允许商店在店内提供下载，" +
                                "所以这里只展示介绍，点上面的按钮会跳到作者的官方 GitHub 页面，" +
                                "在那边下载。TuxunOpen 不托管任何安装包。"
                        } else {
                            "这个 App 是开源的，意思是它的源代码公开，谁都能看、能检查。" +
                                "安装包直接从作者的官方发布渠道（${app.sourceLabel}）下载，" +
                                "TuxunOpen 不提供镜像、不托管安装包，下载不经过商店的服务器，" +
                                "拿到的就是作者原版，不是别人改过的。" +
                                if (app.origin == "auto") {
                                    "它是由商店自动发现并通过检查后收录的。"
                                } else {
                                    "它经过人工核对后收录进精选名单。"
                                }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(10.dp))
                    HelpRow(
                        label = "开源许可证",
                        value = app.licenseName +
                            if (app.license.isNotBlank()) "（${app.license}）" else "",
                        helpTitle = app.licenseName,
                        helpBody = licenseExplanation(app.license),
                    )
                    if (app.stars != null) {
                        HelpRow(
                            label = "星标",
                            value = "★ ${formatStars(app.stars)}" +
                                (app.forks?.let { " · 被复制 ${formatStars(it)} 次" } ?: ""),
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
                    HelpRow(
                        label = "安装前核对",
                        value = "包名＋校验值",
                        helpTitle = "安装前核对什么？",
                        helpBody = "下载完成后、安装之前，商店会核对这个包是不是目录里登记的那个 App" +
                            "（包名对不对、文件校验值对不对、和已装版本的签名是不是同一作者）。" +
                            "对不上就拦下不装，并告诉你原因，防止装到冒牌或被篡改的包。",
                    )
                    Spacer(Modifier.height(6.dp))
                    val linkContext =
                        androidx.compose.ui.platform.LocalContext.current
                    val linkClipboard = androidx.compose.ui.platform
                        .LocalClipboardManager.current
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val repoUrl = app.sourceRepo
                            ?.let { "https://github.com/$it" }
                        if (repoUrl != null) {
                            AssistChip(
                                onClick = {
                                    linkContext.safeOpenUrl(repoUrl)
                                },
                                label = { Text("官方仓库") },
                            )
                        }
                        if (app.sourceUrl != null) {
                            AssistChip(
                                onClick = {
                                    linkContext.safeOpenUrl(app.sourceUrl)
                                },
                                label = { Text("发布页面") },
                            )
                        }
                        if (!app.isExternal && app.downloadUrl.isNotBlank()) {
                            AssistChip(
                                onClick = {
                                    linkClipboard.setText(
                                        androidx.compose.ui.text
                                            .AnnotatedString(app.downloadUrl),
                                    )
                                },
                                label = { Text("复制官方下载链接") },
                            )
                        }
                    }
                    TextButton(onClick = { techExpanded = !techExpanded }, shapes = ButtonDefaults.shapes()) {
                        Text(if (techExpanded) "收起技术细节" else "看技术细节")
                        Icon(
                            if (techExpanded) Icons.Filled.ExpandLess
                            else Icons.Filled.ExpandMore,
                            contentDescription = null,
                        )
                    }
                    AnimatedVisibility(
visible = techExpanded,
enter = androidx.compose.animation.fadeIn(),
exit = androidx.compose.animation.fadeOut(),
) {
                        Column {
                            InfoRow("官方来源", app.sourceLabel)
                            if (app.sourceRepo != null) InfoRow("官方仓库", app.sourceRepo)
                            if (app.sourceUrl != null) InfoRow("发布页面", app.sourceUrl)
                            InfoRow("包名", app.packageName)
                            val clipboard = androidx.compose.ui.platform
                                .LocalClipboardManager.current
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    clipboard.setText(
                                        androidx.compose.ui.text
                                            .AnnotatedString(app.packageName),
                                    )
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) { Text("复制包名") }
                            InfoRow("下载文件", app.apkName)
                            InfoRow(
                                "校验值",
                                app.digest ?: "官方没提供，安装前核对包名与签名",
                            )
                            if (installed?.certSha256 != null) {
                                InfoRow("已装版签名指纹", installed.certSha256)
                            }
                            Text(
                                "下载在商店内完成，安装前会核对包名" +
                                    (if (app.digest != null) "和校验值" else "") +
                                    "，对不上会拦下不装。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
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
            initialPage = startIndex.coerceIn(
                0, (screenshots.size - 1).coerceAtLeast(0),
            ),
            pageCount = { screenshots.size },
        )
    androidx.compose.runtime.LaunchedEffect(pagerState.currentPage) {
        Haptics.tick()
    }
    val galleryScope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            androidx.compose.foundation.pager.HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                RemoteImage(
                    url = screenshots[page],
                    modifier = Modifier.fillMaxSize()
                        .padding(horizontal = 8.dp, vertical = 64.dp),
                    contentScale = androidx.compose.ui.layout
                        .ContentScale.Fit,
                    contentDescription = appName +
                        " 截图 ${page + 1}，共 ${screenshots.size} 张",
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = androidx.compose.ui.text.style
                        .TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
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
                            Arrangement.spacedBy(6.dp),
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
                    Spacer(Modifier.height(8.dp))
                }
                if (screenshots.size > 1) {
                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = {
                                galleryScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage - 1)
                                            .coerceAtLeast(0),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage > 0,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled
                                    .KeyboardArrowLeft,
                                contentDescription = "上一张截图",
                            )
                        }
                        Text(
                            "左右滑或点圆点换图",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        IconButton(
                            onClick = {
                                galleryScope.launch {
                                    pagerState.animateScrollToPage(
                                        (pagerState.currentPage + 1)
                                            .coerceAtMost(
                                                screenshots.size - 1,
                                            ),
                                    )
                                }
                            },
                            enabled = pagerState.currentPage <
                                screenshots.size - 1,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled
                                    .KeyboardArrowRight,
                                contentDescription = "下一张截图",
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = "${pagerState.currentPage + 1} / " +
                        "${screenshots.size}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PermissionGroupRow(group: PermissionGroup) {
    var show by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = group.title + "（" + group.items.size + " 项）",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = group.items.joinToString("、"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = { show = true }) {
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
                    modifier = Modifier.verticalScroll(
                        rememberScrollState(),
                    ),
                ) {
                    Text(
                        group.explanation,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { show = false }, shapes = ButtonDefaults.shapes()) {
                    Text("知道了")
                }
            },
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    // Stacked (v2.4.0): the fixed 110dp label column squeezed
    // long values into a narrow strip at large font sizes.
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}


@Composable
private fun HelpRow(label: String, value: String, helpTitle: String, helpBody: String) {
    var show by remember { mutableStateOf(false) }
    // Stacked (v2.4.0): fixed 96dp label + value + help button
    // in one row squeezed the value at large font sizes.
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.fillMaxWidth(),
        )
        TextButton(
            onClick = { show = true },
            shapes = ButtonDefaults.shapes(),
        ) {
            Icon(
                Icons.Filled.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(label + "是什么？")
        }
    }
    if (show) {
        AlertDialog(
            onDismissRequest = { show = false },
            title = { Text(helpTitle) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                ) { Text(helpBody, style = MaterialTheme.typography.bodyMedium) }
            },
            confirmButton = {
                TextButton(onClick = { show = false }, shapes = ButtonDefaults.shapes()) { Text("知道了") }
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
        ?: app.sourceRepo?.let { "https://github.com/$it" }
    return buildString {
        appendLine("【" + app.name + "】" + app.intro)
        if (app.description.isNotBlank() &&
            app.description.trim() != app.intro.trim()
        ) {
            appendLine(app.description.trim().take(300))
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
                if (app.license.isNotBlank() &&
                    app.license != app.licenseName
                ) {
                    "（" + app.license + "）"
                } else {
                    ""
                },
        )
        appendLine("官方来源：" + app.sourceLabel)
        app.stars?.let {
            appendLine("GitHub 星标：" + formatStars(it))
        }
        if (app.packageName.isNotBlank()) {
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
        if (!link.isNullOrBlank()) appendLine(link)
        append("—— 来自 TuxunOpen · GitHub 与 F-Droid 开源 App 精选")
    }
}

fun licenseExplanation(spdx: String): String {
    val noWarranty = "作者不提供任何担保，出了问题不能找作者索赔。"
    return when {
        spdx.startsWith("AGPL") ->
            "这是最严格的开源许可证之一。你可以免费使用、复制、修改，甚至拿去商用；" +
                "但只要你把改过的版本给别人用（哪怕只是放在网上让人用），" +
                "就必须把源代码也公开，并且继续用同一个许可证。$noWarranty"
        spdx.startsWith("GPL") ->
            "最常见的开源许可证。你可以免费使用、复制、修改、商用；" +
                "但如果你把改过的版本分发给别人，必须同时公开源代码，" +
                "并继续用同一个许可证，不能改成闭源。$noWarranty"
        spdx.startsWith("LGPL") ->
            "GPL 的宽松版。你可以免费使用、复制、修改、商用；" +
                "如果只是调用这个库做自己的 App，你的 App 可以闭源；" +
                "但改了这个库本身并分发，就要公开库的源代码。$noWarranty"
        spdx.startsWith("MPL") ->
            "你可以免费使用、复制、修改、商用。改过的文件要公开源代码并保留许可证，" +
                "但你自己新写的文件可以闭源。$noWarranty"
        spdx.startsWith("EPL") ->
            "你可以免费使用、复制、修改、商用。分发改过的版本时要公开源代码，" +
                "并保留版权声明。$noWarranty"
        spdx.startsWith("EUPL") ->
            "欧盟的开源许可证。你可以免费使用、复制、修改、商用；" +
                "分发改过的版本要公开源代码并用兼容的开源许可证。$noWarranty"
        spdx == "Apache-2.0" ->
            "很宽松的许可证。你可以免费使用、复制、修改、商用，甚至闭源出售；" +
                "只需保留版权声明、说明你改了什么。作者还把相关专利也授权给你用。$noWarranty"
        spdx == "MIT" || spdx == "ISC" ->
            "最宽松的许可证之一。随便用、随便改、可以商用也可以闭源，" +
                "只要保留作者的版权声明就行。$noWarranty"
        spdx.startsWith("BSD") ->
            "很宽松的许可证。可以免费使用、复制、修改、商用、闭源；" +
                "保留版权声明即可，不能拿作者名字给你的产品打广告。$noWarranty"
        spdx == "Zlib" ->
            "很宽松的许可证。可以免费使用、复制、修改、商用；" +
                "不能谎称软件是你写的，改过的版本要标明。$noWarranty"
        spdx == "Unlicense" || spdx == "CC0-1.0" ->
            "作者把权利基本都放弃了，等于公共领域。随便用、随便改、可以商用，" +
                "连署名都不强制。$noWarranty"
        spdx.isBlank() ->
            "这个 App 没有标注明确的开源许可证，所以商店不会在店内提供下载，" +
                "只能跳到作者的官方页面，由你自己判断。"
        else ->
            "这个许可证（$spdx）不在商店认定的开源许可证名单里，" +
                "所以商店不会在店内提供下载，只能跳到作者的官方页面。" +
                "具体能做什么、不能做什么，以作者官方页面写的条款为准。"
    }
}

/** Strip markdown noise so release notes read like plain text. */
fun cleanReleaseNotes(raw: String): String =
    raw.lines().map { line ->
        line.trim()
            .removePrefix("##").removePrefix("#").trim()
            .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
            .replace("**", "").replace("`", "")
            .replace(Regex("^[-*]\\s+"), "· ")
    }.filter { it.isNotBlank() }
        .take(60)
        .joinToString("\n")
