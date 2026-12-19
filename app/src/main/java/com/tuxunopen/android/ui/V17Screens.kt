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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.AutoUpdatePolicy
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DistributionSlice
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.FavoriteImportItemStatus
import com.tuxunopen.android.data.FavoriteImportPreview
import com.tuxunopen.android.data.FavoriteImportPreviewItem
import com.tuxunopen.android.data.FavoritesShare
import com.tuxunopen.android.data.autoUpdateWindowPresets
import com.tuxunopen.android.data.catalogDistributionStats
import com.tuxunopen.android.data.foldOtherSlices
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.publishedAgeDays

/**
 * v1.7.0 UI: favorites share page with import preview,
 * update policy settings, and the catalog distribution
 * visualization page. All computation and persistence live
 * in the data layer (FavoritesShare / AutoUpdatePolicy +
 * StoreSettings / catalogDistributionStats in V17Data.kt);
 * this file renders and wires real state. Manual update
 * taps are never gated by the policy. Desktop widgets need
 * a manifest receiver + res layout and are NOT faked here;
 * long-press shortcuts are dynamic shortcuts set from
 * MainActivity instead. Every page is one scrolling list,
 * long text wraps, and every control acts on real state.
 */

@Composable
private fun V17Card(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) { content() }
    }
}

private fun sharePlainText(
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

/** Compact tappable app line used inside preview/chart cards. */
@Composable
private fun CompactAppRow(
    app: CatalogApp,
    trailing: String,
    onApp: (CatalogApp) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clickable(role = Role.Button) { onApp(app) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app, size = 36)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                app.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (app.intro.isNotBlank()) {
                Text(
                    app.intro,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            trailing,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ---------------------------------------------------------------------
// 收藏夹分享 + 导入预览
// ---------------------------------------------------------------------

@Composable
fun FavoritesShareScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val favoriteApps = remember(state.apps, state.favorites) {
        // Slim (v6.12.0): lowercase precomputed once.
        state.apps.filter { it.id in state.favorites }
            .map { it.name.lowercase() to it }
            .sortedBy { it.first }
            .map { it.second }
    }
    var shareTitle by remember { mutableStateOf("我的收藏") }
    var shareNote by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var preview by remember {
        mutableStateOf<FavoriteImportPreview?>(null)
    }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var error by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    // Slim (v5.3.0): favorites list defaults to first 20;
    // share/import still cover every favorite.
    var showAllFavShare by remember { mutableStateOf(false) }
    // Slim (v5.5.0): import preview listed every item;
    // new defaults to 15, duplicates to 10. Select-all
    // still covers every new item.
    var showAllImportNew by remember { mutableStateOf(false) }
    var showAllImportOther by remember {
        mutableStateOf(false)
    }
    // Slim (v6.8.0): the import preview's new/other
    // filters ran uncached inside the list scope on
    // every recomposition, and each preview row
    // scanned the whole catalog for its app. One
    // remembered partition plus an id index now serve
    // both; selection and wording unchanged.
    val importPartition = remember(preview) {
        val newItems =
            mutableListOf<FavoriteImportPreviewItem>()
        val otherItems =
            mutableListOf<FavoriteImportPreviewItem>()
        for (item in preview?.items.orEmpty()) {
            if (item.status ==
                FavoriteImportItemStatus.NEW
            ) {
                newItems.add(item)
            } else {
                otherItems.add(item)
            }
        }
        newItems to otherItems
    }
    val appById = remember(state.apps) {
        state.apps.associateBy { it.id }
    }
    val shownFavApps = if (showAllFavShare) {
        favoriteApps
    } else {
        favoriteApps.take(20)
    }

    fun buildPreview() {
        error = null
        note = null
        try {
            val result = FavoritesShare.preview(
                context, importText, state.apps,
            )
            preview = result
            selectedIds = result.newIds.toSet()
            Haptics.tick()
        } catch (e: IllegalArgumentException) {
            preview = null
            error = e.message ?: "导入内容读不懂，请粘贴分享的完整文本。"
            Haptics.tick()
        }
    }

    fun applyImport(replace: Boolean) {
        try {
            val result = FavoritesShare.applyImport(
                context = context,
                text = importText,
                catalog = state.apps,
                replace = replace,
                selectedIds = if (replace) null else selectedIds,
            )
            state.refreshFavorites()
            note = result.summary
            preview = null
            importText = ""
            error = null
            Haptics.doubleClick()
        } catch (e: IllegalArgumentException) {
            error = e.message ?: "导入没成功，收藏没有被改动。"
            Haptics.tick()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("收藏夹分享", onBack)
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "fav-share-head") {
                V17Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "我的收藏夹 · ${favoriteApps.size} 个",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "分享出去的是收藏清单（App 名字、id" +
                            if (state.favoriteGroups.isEmpty()) {
                                "），不含安装包。"
                            } else {
                                "，加上 ${state.favoriteGroups.size} 个分组），" +
                                    "不含安装包。"
                            } +
                            "对方把整段文字粘贴到自己的 TuxunOpen " +
                            "收藏夹分享页，就能预览并导入。" +
                            "商店不托管安装包，下载仍然直连作者官方渠道。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = shareTitle,
                        onValueChange = { shareTitle = it },
                        label = { Text("收藏夹标题") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = shareNote,
                        onValueChange = { shareNote = it },
                        label = { Text("给朋友的一句话（可不填）") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                sharePlainText(
                                    context,
                                    "分享我的收藏夹",
                                    FavoritesShare.shareTextForAll(
                                        context,
                                        state.apps,
                                        title = shareTitle
                                            .ifBlank { "我的收藏" },
                                        note = shareNote,
                                    ),
                                )
                                Haptics.tick()
                            },
                            enabled = favoriteApps.isNotEmpty(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("分享收藏夹")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(
                                    AnnotatedString(
                                        FavoritesShare.exportAllJson(
                                            context,
                                            state.apps,
                                            title = shareTitle
                                                .ifBlank { "我的收藏" },
                                            note = shareNote,
                                        ),
                                    ),
                                )
                                note = "收藏夹清单已复制，粘贴给朋友就行。"
                                Haptics.tick()
                            },
                            enabled = favoriteApps.isNotEmpty(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("复制清单")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(
                                AnnotatedString(
                                    FavoritesShare.compactCode(
                                        favoriteApps.map { it.id },
                                    ),
                                ),
                            )
                            note = "短码已复制：一行名单，" +
                                "朋友粘贴到收藏分享页就能导入，" +
                                "也能拿去做二维码。"
                            Haptics.tick()
                        },
                        enabled = favoriteApps.isNotEmpty(),
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("复制收藏短码（一行）")
                    }
                }
            }
            if (state.favoriteGroups.isNotEmpty()) {
                item(key = "fav-share-groups") {
                    V17Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                "只分享某一个分组",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        state.favoriteGroups.forEach { group ->
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Text(
                                    "${group.name}（${group.appIds.size} 个）",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = {
                                        try {
                                            sharePlainText(
                                                context,
                                                "分享分组「${group.name}」",
                                                FavoritesShare
                                                    .shareTextForGroup(
                                                        context,
                                                        group.id,
                                                        state.apps,
                                                    ),
                                            )
                                        } catch (
                                            e: IllegalArgumentException
                                        ) {
                                            error = e.message
                                        }
                                        Haptics.tick()
                                    },
                                    shapes = ButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        Icons.Filled.Share,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("分享")
                                }
                            }
                        }
                    }
                }
            }
            if (favoriteApps.isEmpty()) {
                item(key = "fav-share-empty") {
                    EmptyState(
                        icon = Icons.Filled.Favorite,
                        title = "收藏夹还是空的",
                        subtitle = "在 App 详情页点收藏，这里就能把整个" +
                            "收藏夹分享给朋友；也可以直接在下面粘贴" +
                            "朋友分享的清单导入。",
                    )
                }
            } else {
                item(key = "fav-share-list-title") {
                    SectionTitle("收藏夹里有什么")
                }
                items(shownFavApps, key = { "fav-" + it.id }, contentType = { "app" }) { app ->
                    V17Card {
                        CompactAppRow(
                            app,
                            trailing = app.versionName + " · " +
                                formatSize(app.apkSize),
                            onApp = onApp,
                        )
                    }
                }
            }
            if (favoriteApps.size > 20) {
                item(key = "fav-share-expand") {
                    TextButton(
                        onClick = {
                            showAllFavShare = !showAllFavShare
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(
                            if (showAllFavShare) {
                                "收起，只看前二十个"
                            } else {
                                "展开全部 " +
                                    favoriteApps.size + " 个"
                            },
                        )
                    }
                }
            }
            item(key = "fav-import") {
                SectionTitle("导入别人的收藏夹")
                V17Card {
                    Text(
                        "把朋友分享的整段文字粘贴进来，先预览再决定" +
                            "导入哪些。合并导入不会动你现在的收藏；" +
                            "目录里没有的 App 会单独列出来并跳过。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = importText,
                        onValueChange = {
                            importText = it
                            preview = null
                            error = null
                        },
                        label = { Text("粘贴收藏夹分享文本") },
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 110.dp, max = 220.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                val pasted = clipboard.getText()?.text
                                if (pasted.isNullOrBlank()) {
                                    error = "剪贴板里没有文字，" +
                                        "先复制朋友分享的清单再回来。"
                                } else {
                                    importText = pasted
                                    preview = null
                                    error = null
                                }
                                Haptics.tick()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.Filled.ContentPaste,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("从剪贴板粘贴")
                        }
                        Button(
                            onClick = { buildPreview() },
                            enabled = importText.isNotBlank(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("预览导入内容")
                        }
                    }
                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                error!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    if (note != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                note!!,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            val currentPreview = preview
            if (currentPreview != null) {
                item(key = "fav-import-preview") {
                    V17Card {
                        Text(
                            currentPreview.title.ifBlank { "导入预览" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (currentPreview.note.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                currentPreview.note,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            currentPreview.summary +
                                if (currentPreview.exportedAtMillis != null &&
                                    currentPreview.exportedAtMillis > 0
                                ) {
                                    "。导出于 " + formatDateTime(
                                        currentPreview.exportedAtMillis,
                                    ) + "。"
                                } else {
                                    "。"
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (currentPreview.groups.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            currentPreview.groups.forEach { group ->
                                Text(
                                    "· " + group.summary,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                )
                            }
                        }
                    }
                }
                val newItems = importPartition.first
                if (newItems.isNotEmpty()) {
                    item(key = "fav-import-new-title") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "将新增的（勾选才导入）",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    selectedIds = if (
                                        selectedIds.size == newItems.size
                                    ) {
                                        emptySet()
                                    } else {
                                        newItems.map { it.appId }.toSet()
                                    }
                                    Haptics.tick()
                                },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(
                                    if (selectedIds.size == newItems.size) {
                                        "全不选"
                                    } else {
                                        "全选"
                                    },
                                )
                            }
                        }
                    }
                    val shownNewItems = if (showAllImportNew) {
                        newItems
                    } else {
                        newItems.take(15)
                    }
                    items(shownNewItems, key = { "import-new-" + it.appId }, contentType = { "app" }) {
                        item ->
                        val app = appById[item.appId]
                        V17Card {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = item.appId in selectedIds,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) {
                                            selectedIds + item.appId
                                        } else {
                                            selectedIds - item.appId
                                        }
                                        Haptics.tick()
                                    },
                                    modifier = Modifier.semantics {
                                        contentDescription =
                                            "导入" + item.displayName
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    if (app != null) {
                                        CompactAppRow(
                                            app,
                                            trailing = listOfNotNull(
                                                item.groupName,
                                                formatSize(app.apkSize),
                                            ).joinToString(" · "),
                                            onApp = onApp,
                                        )
                                    } else {
                                        Text(
                                            item.displayName,
                                            style = MaterialTheme
                                                .typography.titleSmall,
                                        )
                                        Text(
                                            item.appId,
                                            style = MaterialTheme
                                                .typography.bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (newItems.size > 15) {
                    item(key = "fav-import-new-expand") {
                        TextButton(
                            onClick = {
                                showAllImportNew = !showAllImportNew
                                Haptics.tick()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(
                                if (showAllImportNew) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        newItems.size + " 个"
                                },
                            )
                        }
                    }
                }
                val otherItems = importPartition.second
                if (otherItems.isNotEmpty()) {
                    item(key = "fav-import-other") {
                        V17Card {
                            Text(
                                "不会重复导入的 ${otherItems.size} 个",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(6.dp))
                            val shownOtherItems =
                                if (showAllImportOther) {
                                    otherItems
                                } else {
                                    otherItems.take(10)
                                }
                            shownOtherItems.forEach { item ->
                                Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.displayName,
                                            style = MaterialTheme
                                                .typography.bodyMedium,
                                        )
                                        if (item.groupName != null) {
                                            Text(
                                                "分组：" + item.groupName,
                                                style = MaterialTheme
                                                    .typography.bodySmall,
                                                color = MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        item.status.label,
                                        style = MaterialTheme
                                            .typography.bodySmall,
                                        color = if (
                                            item.status ==
                                            FavoriteImportItemStatus
                                                .UNKNOWN_IN_CATALOG
                                        ) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme
                                                .onSurfaceVariant
                                        },
                                    )
                                }
                            }
                            if (otherItems.size > 10) {
                                TextButton(
                                    onClick = {
                                        showAllImportOther =
                                            !showAllImportOther
                                        Haptics.tick()
                                    },
                                    shapes =
                                        ButtonDefaults.shapes(),
                                ) {
                                    Text(
                                        if (showAllImportOther) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                otherItems.size +
                                                " 个"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                item(key = "fav-import-actions") {
                    V17Card {
                        Text(
                            "合并导入只加勾选的 ${selectedIds.size} 个，" +
                                "分组随勾选的成员一起进来，" +
                                "不动现在的收藏。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { applyImport(replace = false) },
                                enabled = selectedIds.isNotEmpty(),
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text("合并导入勾选的")
                            }
                            OutlinedButton(
                                onClick = { confirmReplace = true },
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text("替换全部收藏")
                            }
                        }
                    }
                }
            }
            item(key = "fav-share-tail") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    if (confirmReplace) {
        AlertDialog(
            onDismissRequest = { confirmReplace = false },
            title = { Text("替换全部收藏？") },
            text = {
                Text(
                    "现在的 ${state.favorites.size} 个收藏和 " +
                        "${state.favoriteGroups.size} 个分组会被这份" +
                        "清单整体替换，勾选状态不算数，" +
                        "目录里没有的会跳过。这个操作不能撤销。",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReplace = false
                        applyImport(replace = true)
                    },
                    shapes = ButtonDefaults.shapes(),
                ) { Text("确认替换") }
            },
            dismissButton = {
                TextButton(onClick = { confirmReplace = false }, shapes = ButtonDefaults.shapes()) {
                    Text("取消")
                }
            },
        )
    }
}

// ---------------------------------------------------------------------
// 更新策略（自动更新组合：时段 / 充电 / Wi-Fi）
// ---------------------------------------------------------------------

@Composable
fun UpdatePolicyScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val settings = state.settings
    var checkTick by remember { mutableStateOf(0) }
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val decision = remember(settings, checkTick) {
        AutoUpdatePolicy.evaluateNow(context, settings)
    }
    val pending = remember(state.apps, state.installedTick, checkTick) {
        state.pendingUpdateApps()
    }
    val pendingBytes = pending.sumOf { it.apkSize.coerceAtLeast(0L) }
    // Slim (v5.4.0): pending list defaults to first 15;
    // count and total size still cover every pending app.
    var showAllPending by remember { mutableStateOf(false) }
    val matchingPreset = AutoUpdatePolicy.matchingPreset(settings)

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("更新策略", onBack)
        ScrollbarLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "policy-head") {
                V17Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "自动更新，条件你定",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        AutoUpdatePolicy.summary(settings) +
                            " 策略只管没人点时的自动下载：" +
                            "刷新目录发现新版、且时段/充电/Wi-Fi " +
                            "条件都满足，才自己排进下载队列。" +
                            "你手动点更新永远立刻下，不受策略限制；" +
                            "下完安装仍由你点。大包规则在" +
                            "「设置 → 下载计划」，全局仅 Wi-Fi 也在设置里。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "现在有 ${pending.size} 个更新等着" +
                            if (pending.isEmpty()) {
                                "。"
                            } else {
                                "，安装包合计约 ${formatSize(pendingBytes)}。"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                state.queuePendingUpdates()
                                checkTick++
                            },
                            enabled = pending.isNotEmpty(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.Filled.SystemUpdate,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("手动更新全部")
                        }
                        OutlinedButton(
                            onClick = {
                                checkTick++
                                Haptics.tick()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("重新检测条件")
                        }
                    }
                    if (state.lastPolicyNote != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            state.lastPolicyNote!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item(key = "policy-decision") {
                SectionTitle("现在会不会自动更新")
                V17Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (decision.allowed) {
                                Icons.Filled.CheckCircle
                            } else {
                                Icons.Filled.ErrorOutline
                            },
                            contentDescription = null,
                            tint = if (decision.allowed) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(26.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            decision.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        decision.conditions.summary +
                            " · 自动更新时段 ${decision.windowLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (decision.blockReasons.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        decision.blockReasons.forEach { reason ->
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                                    .padding(vertical = 4.dp),
                            ) {
                                Icon(
                                    Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        reason.label,
                                        style = MaterialTheme
                                            .typography.titleSmall,
                                    )
                                    Text(
                                        reason.description,
                                        style = MaterialTheme
                                            .typography.bodySmall,
                                        color = MaterialTheme.colorScheme
                                            .onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    if (decision.nextWindowStartMillis != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "下一个自动更新时段从 " +
                                formatDateTime(
                                    decision.nextWindowStartMillis,
                                ) + " 开始（到时还要看充电和 Wi-Fi 条件）。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item(key = "policy-switches") {
                SectionTitle("策略开关")
                GroupCard {
                    SwitchRow(
                        Icons.Filled.SystemUpdate, "自动下载更新",
                        "刷新目录发现新版、条件都满足时自己下载，" +
                            "安装仍由你点",
                        settings.autoUpdateEnabled,
                    ) { state.setAutoUpdateEnabled(it) }
                    SwitchRow(
                        Icons.Filled.Wifi, "自动更新仅 Wi-Fi",
                        "没连 Wi-Fi 时不自动下，省流量；手动更新不受影响",
                        settings.autoUpdateWifiOnly,
                    ) { state.setAutoUpdateWifiOnly(it) }
                    SwitchRow(
                        Icons.Filled.BatteryChargingFull,
                        "自动更新仅充电时",
                        "没插充电器时不自动下，省电；手动更新不受影响",
                        settings.autoUpdateChargingOnly,
                    ) { state.setAutoUpdateChargingOnly(it) }
                }
            }
            item(key = "policy-window") {
                SectionTitle("自动更新时段")
                V17Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "每天 " + AutoUpdatePolicy
                                .windowLabel(settings) +
                                " 可以自动下载" +
                                if (settings.autoUpdateAllDay) {
                                    "（全天）"
                                } else {
                                    "（结束时间不含在内）"
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        autoUpdateWindowPresets.forEach { preset ->
                            FilterChip(
                                selected = matchingPreset?.id == preset.id,
                                onClick = {
                                    state.setAutoUpdateWindow(
                                        preset.startHour, preset.endHour,
                                    )
                                },
                                label = { Text(preset.label) },
                            )
                        }
                    }
                    if (matchingPreset != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            matchingPreset.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "自己定开始时间",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (0..23).forEach { hour ->
                            FilterChip(
                                selected =
                                    settings.autoUpdateWindowStart == hour,
                                onClick = {
                                    state.setAutoUpdateWindow(
                                        hour,
                                        settings.autoUpdateWindowEnd,
                                    )
                                },
                                label = { Text("$hour:00") },
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "自己定结束时间（和开始一样就是全天）",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (0..23).forEach { hour ->
                            FilterChip(
                                selected =
                                    settings.autoUpdateWindowEnd == hour,
                                onClick = {
                                    state.setAutoUpdateWindow(
                                        settings.autoUpdateWindowStart,
                                        hour,
                                    )
                                },
                                label = { Text("$hour:00") },
                            )
                        }
                    }
                }
            }
            item(key = "policy-pending-title") {
                SectionTitle("等着更新的 App")
            }
            if (pending.isEmpty()) {
                item(key = "policy-pending-empty") {
                    EmptyState(
                        icon = Icons.Filled.CheckCircle,
                        title = "没有等着更新的 App",
                        subtitle = "已装的 App 都是目录里的最新版，" +
                            "或者还没装目录里的 App。" +
                            "忽略掉的更新不算在这里。",
                    )
                }
            } else {
                val shownPending = if (showAllPending) {
                    pending
                } else {
                    pending.take(15)
                }
                items(shownPending, key = { "pending-" + it.id }, contentType = { "app" }) { app ->
                    AppRow(
                        app = app,
                        installed = state.installed(app),
                        download = state.downloads[app.id]
                            ?: DownloadState.Idle,
                        favorite = app.id in state.favorites,
                        onClick = { onApp(app) },
                        onDownload = { state.download(app) },
                        onInstall = { state.install(app) },
                        onOpen = { state.open(app) },
                        onCancel = { state.cancelDownload(app) },
                    )
                }
                if (pending.size > 15) {
                    item(key = "pending-expand") {
                        TextButton(
                            onClick = {
                                showAllPending = !showAllPending
                                Haptics.tick()
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(
                                if (showAllPending) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        pending.size + " 个"
                                },
                            )
                        }
                    }
                }
            }
            item(key = "policy-tail") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------
// 目录分布可视化
// ---------------------------------------------------------------------

/** Apps behind one data-layer slice, matched by the slice key. */
private fun appsForSlice(
    apps: List<CatalogApp>,
    dimension: Int,
    slice: DistributionSlice,
): List<CatalogApp> {
    val matched = when (dimension) {
        0 -> apps.filter {
            val raw = it.license.trim()
            val key = if (raw.isEmpty() ||
                raw.equals("NOASSERTION", ignoreCase = true)
            ) {
                "unknown"
            } else {
                raw
            }
            key == slice.key
        }
        1 -> apps.filter {
            licenseFamilyKey(it) == slice.key
        }
        2 -> apps.filter {
            it.sourceType.trim().lowercase()
                .ifBlank { "unknown" } == slice.key
        }
        3 -> apps.filter {
            it.origin.trim().lowercase()
                .ifBlank { "curated" } == slice.key
        }
        4 -> apps.filter {
            it.downloadPolicy.trim().lowercase()
                .ifBlank { "in-store" } == slice.key
        }
        5 -> apps.filter {
            it.category.trim().ifBlank { "未分类" } == slice.key
        }
        6 -> apps.filter { app ->
            com.tuxunopen.android.data.catalogSizeBuckets
                .firstOrNull { it.key == slice.key }
                ?.let { bucket ->
                    if (bucket.key == "unknown") {
                        app.apkSize <= 0
                    } else {
                        app.apkSize >= bucket.minBytes &&
                            (bucket.maxBytesExclusive == null ||
                                app.apkSize < bucket.maxBytesExclusive)
                    }
                } == true
        }
        7 -> apps.filter { qualityBucketLabel(it.quality) == slice.key }
        else -> apps.filter { ageBucketLabel(it) == slice.key }
    }
    // Slim (v6.12.0): lowercase precomputed once.
    return matched
        .map { it.name.lowercase() to it }
        .sortedBy { it.first }
        .map { it.second }
}

private fun licenseFamilyKey(app: CatalogApp): String {
    val raw = app.license.trim()
    val key = if (raw.isEmpty() ||
        raw.equals("NOASSERTION", ignoreCase = true)
    ) {
        "unknown"
    } else {
        raw
    }
    val upper = key.uppercase()
    return when {
        key == "unknown" -> "unknown"
        upper.startsWith("AGPL") -> "agpl"
        upper.startsWith("LGPL") -> "lgpl"
        upper.startsWith("GPL") -> "gpl"
        upper.startsWith("APACHE") -> "apache"
        upper.startsWith("MPL") || upper.startsWith("EPL") ||
            upper.startsWith("EUPL") -> "weak-copyleft"
        upper == "MIT" || upper.startsWith("BSD") ||
            upper == "ISC" || upper == "ZLIB" ||
            upper == "UNLICENSE" || upper.startsWith("CC0") ->
            "permissive"
        else -> "other"
    }
}

private fun qualityBucketLabel(quality: Int): String = when {
    quality < 0 -> "还没打分"
    quality >= 90 -> "90 分以上"
    quality >= 75 -> "75–89 分"
    quality >= 60 -> "60–74 分"
    quality >= 40 -> "40–59 分"
    else -> "40 分以下"
}

private fun ageBucketLabel(app: CatalogApp): String {
    val days = publishedAgeDays(app.publishedAt) ?: return "时间未知"
    return when {
        days <= 30 -> "近 30 天更新"
        days <= 180 -> "近半年更新"
        days <= 365 -> "近一年更新"
        days <= 730 -> "一到两年没更新"
        else -> "两年以上没更新"
    }
}

/** Local slices for the two dimensions the data layer does
 *  not carry (quality / activity), same slice shape. */
private fun localSlices(
    apps: List<CatalogApp>,
    labelsInOrder: List<String>,
    labelOf: (CatalogApp) -> String,
): List<DistributionSlice> {
    if (apps.isEmpty()) return emptyList()
    val grouped = apps.groupBy(labelOf)
    return labelsInOrder.mapNotNull { label ->
        val group = grouped[label] ?: return@mapNotNull null
        val bytes = group.sumOf { it.apkSize.coerceAtLeast(0L) }
        DistributionSlice(
            key = label,
            label = label,
            count = group.size,
            percent = group.size * 100.0 / apps.size,
            totalBytes = bytes,
            averageBytes = bytes / group.size,
        )
    }
}

@Composable
private fun VizSliceCard(
    slice: DistributionSlice,
    apps: List<CatalogApp>,
    maxCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onApp: (CatalogApp) -> Unit,
) {
    V17Card {
        Column(
            modifier = Modifier.fillMaxWidth()
                .clickable(role = Role.Button) { onToggle() }
                .semantics(mergeDescendants = true) {
                    contentDescription = slice.label + "，" +
                        slice.countLabel +
                        if (expanded) "，已展开" else "，点按展开"
                },
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    slice.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    slice.countLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    if (expanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (slice.subLabel.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    slice.subLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = {
                    if (maxCount <= 0) {
                        0f
                    } else {
                        slice.count.toFloat() / maxCount.toFloat()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(8.dp)
                    .clip(MaterialTheme.shapes.extraSmall),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "安装包合计 ${formatSize(slice.totalBytes)}，" +
                    "平均每个 ${formatSize(slice.averageBytes)}。" +
                    "点开看是哪些 App。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            if (apps.isEmpty()) {
                Text(
                    "这一组是合并出来的「其他」，细项在完整分布里。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                // Slim (v4.9.0): a big group used to list
                // every app inside the card; default 12
                // with one expand/collapse toggle.
                var showAllApps by remember(slice.key) {
                    mutableStateOf(false)
                }
                val shownApps = if (showAllApps) {
                    apps
                } else {
                    apps.take(12)
                }
                shownApps.forEach { app ->
                    CompactAppRow(
                        app,
                        trailing = formatSize(app.apkSize),
                        onApp = onApp,
                    )
                }
                if (apps.size > 12) {
                    TextButton(
                        onClick = { showAllApps = !showAllApps },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(
                            if (showAllApps) {
                                Icons.Filled.ExpandLess
                            } else {
                                Icons.Filled.ExpandMore
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (showAllApps) {
                                "收起，只看前十二个"
                            } else {
                                "展开全部 ${apps.size} 个"
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CatalogVizScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val apps = state.apps
    var dimension by remember { mutableStateOf(0) }
    var expandedKey by remember { mutableStateOf<String?>(null) }
    // Slim (v6.12.0): constant list, remembered.
    val dimensions = remember {
        listOf(
            "许可证", "许可证家族", "来源", "收录方式",
            "下载方式", "分类", "体积", "质量分", "活跃度",
        )
    }
    val stats = remember(apps) { catalogDistributionStats(apps) }
    val slices = remember(apps, dimension, stats) {
        when (dimension) {
            0 -> stats.byLicense.foldOtherSlices(12)
            1 -> stats.byLicenseFamily
            2 -> stats.bySource
            3 -> stats.byOrigin
            4 -> stats.byDownloadPolicy
            5 -> stats.byCategory.foldOtherSlices(12)
            6 -> stats.bySizeBucket
            7 -> localSlices(
                apps,
                listOf(
                    "90 分以上", "75–89 分", "60–74 分",
                    "40–59 分", "40 分以下", "还没打分",
                ),
            ) { qualityBucketLabel(it.quality) }
            else -> localSlices(
                apps,
                listOf(
                    "近 30 天更新", "近半年更新", "近一年更新",
                    "一到两年没更新", "两年以上没更新", "时间未知",
                ),
            ) { ageBucketLabel(it) }
        }
    }

    // Slim (v6.12.0): max count remembered, and the
    // expanded slice's apps were re-filtered from the
    // whole catalog on every recomposition.
    val maxCount = remember(slices) {
        slices.maxOfOrNull { it.count } ?: 0
    }
    val expandedApps = remember(
        apps, dimension, expandedKey, slices,
    ) {
        val slice = slices.firstOrNull { it.key == expandedKey }
        if (slice == null) {
            emptyList()
        } else {
            appsForSlice(apps, dimension, slice)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("目录分布", onBack)
        if (apps.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.PieChart,
                title = "目录还没加载出来",
                subtitle = "等目录刷新完成，这里就能看许可证、" +
                    "来源、分类、体积等分布。也可以先回首页下拉刷新。",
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
            item(key = "viz-head") {
                V17Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.PieChart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "目录里都收了些什么",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stats.summary + "\n" +
                            "已知大小的 ${stats.knownSizeCount} 个" +
                            "（大小未知 ${stats.unknownSizeCount} 个）" +
                            "安装包合计 ${formatSize(stats.totalKnownBytes)}，" +
                            "平均 ${formatSize(stats.averageSizeBytes)}，" +
                            "中间大小 ${formatSize(stats.medianSizeBytes)}，" +
                            "四分之一在 ${formatSize(stats.p25SizeBytes)} 以下，" +
                            "四分之三在 ${formatSize(stats.p75SizeBytes)} 以下，" +
                            "九成在 ${formatSize(stats.p90SizeBytes)} 以下。" +
                            (stats.largestApp?.let {
                                "最大的是 ${it.name}（${formatSize(it.apkSize)}），"
                            } ?: "") +
                            (stats.smallestApp?.let {
                                "最小的是 ${it.name}（${formatSize(it.apkSize)}）。"
                            } ?: "") +
                            "下面按维度看分布，点开任意一条能看到具体 App。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val text = buildString {
                                appendLine(
                                    "TuxunOpen 目录分布 · " +
                                        dimensions[dimension],
                                )
                                appendLine(stats.summary)
                                slices.forEach { slice ->
                                    appendLine(
                                        "· ${slice.label}：" +
                                            slice.countLabel +
                                            "，安装包合计 " +
                                            formatSize(slice.totalBytes),
                                    )
                                }
                                appendLine(
                                    "商店不托管安装包，" +
                                        "全部直连作者官方渠道。",
                                )
                            }
                            sharePlainText(context, "分享目录分布", text)
                            Haptics.tick()
                        },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("分享当前分布")
                    }
                }
            }
            item(key = "viz-dimensions") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    dimensions.forEachIndexed { index, label ->
                        FilterChip(
                            selected = dimension == index,
                            onClick = {
                                dimension = index
                                expandedKey = null
                                Haptics.tick()
                            },
                            label = { Text(label) },
                        )
                    }
                }
            }
            item(key = "viz-dimension-note") {
                AnimatedContent(
                    targetState = dimension,
                    label = "viz-dimension-note",
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                ) { current ->
                    Text(
                        when (current) {
                            0 -> "按开源许可证分组，尾巴太长的" +
                                "合并成「其他」。许可证决定能不能" +
                                "在商店内直连官方源下载。"
                            1 -> "把许可证按传染性归成家族：" +
                                "GPL 一家、宽松的一家，一眼看清。"
                            2 -> "按安装包官方来源分组：" +
                                "GitHub 发布、F-Droid 仓库或作者官网。" +
                                "商店只存目录，不存安装包。"
                            3 -> "精选是人工核过来源的，" +
                                "自动发现是爬虫按开源门槛收的。"
                            4 -> "商店内下载的直接在 TuxunOpen 里装；" +
                                "官方外链的跳到官方页自己下。"
                            5 -> "按用途分类分组，尾巴太长的" +
                                "合并成「其他」，看看哪类还缺货。"
                            6 -> "按安装包体积区间分组，" +
                                "大小未知的单独一档，不冒充小包。"
                            7 -> "爬虫给的质量分分布，" +
                                "没打分的不算差，只是还没评上。"
                            else -> "按最近一次发布距今多久分组，" +
                                "太久没更新的可能已经停更，" +
                                "装之前多看一眼。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
            items(
                slices,
                key = { "viz-" + dimension + "-" + it.key },
            ) { slice ->
                VizSliceCard(
                    slice = slice,
                    apps = if (expandedKey == slice.key) {
                        expandedApps
                    } else {
                        emptyList()
                    },
                    maxCount = maxCount,
                    expanded = expandedKey == slice.key,
                    onToggle = {
                        expandedKey = if (expandedKey == slice.key) {
                            null
                        } else {
                            slice.key
                        }
                        Haptics.tick()
                    },
                    onApp = onApp,
                )
            }
            item(key = "viz-tail") {
                Text(
                    "分布按当前目录实时计算，目录刷新后自动变化。" +
                        "大小未知、时间未知、还没打分都单独成组，" +
                        "不冒充任何一档。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
