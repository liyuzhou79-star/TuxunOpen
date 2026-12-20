@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.AutoUpdatePolicy
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.DistributionSlice
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.FavoriteImportItemStatus
import com.tuxunopen.android.data.FavoriteImportPreview
import com.tuxunopen.android.data.FavoriteImportPreviewItem
import com.tuxunopen.android.data.FavoritesShare
import com.tuxunopen.android.data.autoUpdateWindowPresets
import com.tuxunopen.android.data.CatalogDistributionStats
import com.tuxunopen.android.data.catalogDistributionStats
import com.tuxunopen.android.data.foldOtherSlices
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.publishedAgeDays
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.sortByDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.lowercaseDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isNullOrBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.startsWithDirect
import com.tuxunopen.android.data.equalsIgnoreCaseDirect
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.orEmptyDirect
import com.tuxunopen.android.data.forEachDirect
import com.tuxunopen.android.data.forEachIndexedDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.emptySetDirect
import com.tuxunopen.android.data.mutableListOfDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.buildStringDirect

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
            Intent(Intent.ACTION_SEND).applyDirect {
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
            if (app.intro.isNotBlankDirect()) {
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

// Perf (v10.13.0): the favorites-share list was
// rebuilt on every page entry (scan the whole
// catalog for favorites, sort by lowercase name).
// One file-local cache keyed by the catalog list's
// and the favorites set's identity serves re-entry;
// a catalog refresh or a favorites change swaps
// either identity and it rebuilds once. Same list,
// same order. UI-thread callers only (composition).
private var favShareApps: List<CatalogApp>? = null
private var favShareFavorites: Set<String>? = null
private var favShareCache: List<CatalogApp>? = null

private fun favoriteAppsCached(
    apps: List<CatalogApp>,
    favorites: Set<String>,
): List<CatalogApp> {
    val cached = favShareCache
    if (cached != null && favShareApps === apps &&
        favShareFavorites === favorites
    ) {
        return cached
    }
    // Slim (v6.12.0): lowercase precomputed once.
    // Perf (v6.52.0): filter + map + sorted + map
    // was four passes; collect (lowercase name to
    // app) in one, sort in place (stable), then
    // take the apps. Same list and order.
    val rows = ArrayList<Pair<String, CatalogApp>>()
    for (app in apps) {
        if (app.id in favorites) {
            rows.add(app.name.lowercaseDirect() to app)
        }
    }
    rows.sortByDirect { it.first }
    val sorted = ArrayList<CatalogApp>(rows.size)
    for (row in rows) sorted.add(row.second)
    favShareApps = apps
    favShareFavorites = favorites
    favShareCache = sorted
    return sorted
}

@Composable
fun FavoritesShareScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val favoriteApps = remember(state.apps, state.favorites) {
        favoriteAppsCached(state.apps, state.favorites)
    }
    var shareTitle by rememberSaveable {
        mutableStateOf("我的收藏")
    }
    var shareNote by rememberSaveable { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }
    var preview by remember {
        mutableStateOf<FavoriteImportPreview?>(null)
    }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySetDirect()) }
    var error by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var confirmReplace by remember { mutableStateOf(false) }
    // Slim (v5.3.0): favorites list defaults to first 20;
    // share/import still cover every favorite.
    var showAllFavShare by rememberSaveable { mutableStateOf(false) }
    // Slim (v5.5.0): import preview listed every item;
    // new defaults to 15, duplicates to 10. Select-all
    // still covers every new item.
    var showAllImportNew by rememberSaveable { mutableStateOf(false) }
    var showAllImportOther by rememberSaveable {
        mutableStateOf(false)
    }
    // Slim (v6.8.0): the import preview's new/other
    // filters ran uncached inside the list scope on
    // every recomposition, and each preview row
    // scanned the whole catalog for its app. One
    // remembered partition plus an id index now serve
    // both; selection and wording unchanged.
    val importPartition = remember(preview) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the preview identity; same two lists.
        importPartitionCached(preview) ?: run {
        val newItems =
            mutableListOfDirect<FavoriteImportPreviewItem>()
        val otherItems =
            mutableListOfDirect<FavoriteImportPreviewItem>()
        for (item in preview?.items.orEmptyDirect()) {
            if (item.status ==
                FavoriteImportItemStatus.NEW
            ) {
                newItems.add(item)
            } else {
                otherItems.add(item)
            }
        }
        val builtPartition = newItems to otherItems
        importPartitionStore(preview, builtPartition)
        builtPartition
        }
    }
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    // Perf (v10.34.0): first-twenty cached by
    // the favorites list identity; it used to
    // re-copy on every recomposition. Same rows.
    val shownFavApps = favShareShownCached(
        favoriteApps, showAllFavShare,
    )

    fun buildPreview() {
        error = null
        note = null
        try {
            val result = FavoritesShare.preview(
                context, importText, state.apps,
            )
            preview = result
            selectedIds = LinkedHashSet(result.newIds)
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
                            if (state.favoriteGroups.isEmptyDirect()) {
                                "），不含安装包。"
                            } else {
                                "，加上 ${state.favoriteGroups.size} 个分组），" +
                                    "不含安装包。"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = shareTitle,
                        // Cap (v10.6.0): rememberSaveable
                        // field; same ceiling as the
                        // other search/title fields.
                        onValueChange = {
                            shareTitle = it.takeDirect(100)
                        },
                        label = { Text("收藏夹标题") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = shareNote,
                        onValueChange = {
                            shareNote = it.takeDirect(500)
                        },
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
                                            .ifBlankDirect { "我的收藏" },
                                        note = shareNote,
                                    ),
                                )
                                Haptics.tick()
                            },
                            enabled = favoriteApps.isNotEmptyDirect(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("分享收藏夹")
                        }
                        OutlinedButton(
                            onClick = {
                                note = if (tryCopyText(
                                        clipboard,
                                        FavoritesShare.exportAllJson(
                                            context,
                                            state.apps,
                                            title = shareTitle
                                                .ifBlankDirect { "我的收藏" },
                                            note = shareNote,
                                        ),
                                    )
                                ) {
                                    "收藏夹清单已复制，粘贴给朋友就行。"
                                } else {
                                    "复制失败，文本太长或剪贴板忙，改用分享。"
                                }
                                Haptics.tick()
                            },
                            enabled = favoriteApps.isNotEmptyDirect(),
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
                            val copiedCode = tryCopyText(
                                clipboard,
                                FavoritesShare.compactCode(
                                        // Perf (v6.66.0):
                                        // map copied; collect
                                        // ids directly.
                                        run {
                                            val out =
                                                ArrayList<String>(
                                                    favoriteApps.size,
                                                )
                                            for (app in favoriteApps) {
                                                out.add(app.id)
                                            }
                                            out
                                        },
                                ),
                            )
                            note = if (copiedCode) {
                                "短码已复制：一行名单，" +
                                    "朋友粘贴到收藏分享页就能导入，" +
                                    "也能拿去做二维码。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            Haptics.tick()
                        },
                        enabled = favoriteApps.isNotEmptyDirect(),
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
            if (state.favoriteGroups.isNotEmptyDirect()) {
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
                        state.favoriteGroups.forEachDirect { group ->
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
            if (favoriteApps.isEmptyDirect()) {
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
                items(shownFavApps, key = { "fav-" + it.listKey }, contentType = { "app" }) { app ->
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
                            // Paste cap (v9.8.0): same
                            // one-million-char ceiling as
                            // the other import fields.
                            importText = it.takeDirect(1_000_000)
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
                                if (pasted.isNullOrBlankDirect()) {
                                    error = "剪贴板里没有文字，" +
                                        "先复制朋友分享的清单再回来。"
                                } else if (pasted.length > 1_000_000) {
                                    error = "剪贴板里的内容太长了，" +
                                        "不像分享的收藏清单，先确认复制对了。"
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
                            enabled = importText.isNotBlankDirect(),
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text("预览导入内容")
                        }
                    }
                    val currentError = error
                    if (currentError != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                currentError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    val currentNote = note
                    if (currentNote != null) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                currentNote,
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
                            currentPreview.title.ifBlankDirect { "导入预览" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (currentPreview.note.isNotBlankDirect()) {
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
                        if (currentPreview.groups.isNotEmptyDirect()) {
                            Spacer(Modifier.height(8.dp))
                            currentPreview.groups.forEachDirect { group ->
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
                if (newItems.isNotEmptyDirect()) {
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
                                        emptySetDirect()
                                    } else {
                                        // Perf (v6.66.0):
                                        // map + toSet copied
                                        // twice; fill directly.
                                        run {
                                            val out =
                                                LinkedHashSet<String>(
                                                    newItems.size * 2,
                                                )
                                            for (item in newItems) {
                                                out.add(item.appId)
                                            }
                                            out
                                        }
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
                        newItems.takeCachedDirect(15)
                    }
                    itemsIndexed(shownNewItems, key = { index, item -> "import-new-" + item.appId + "-" + index }, contentType = { _, _ -> "app" }) { _,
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
                                            ).joinDirect(" · "),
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
                if (otherItems.isNotEmptyDirect()) {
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
                                    otherItems.takeCachedDirect(10)
                                }
                            shownOtherItems.forEachDirect { item ->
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
                                enabled = selectedIds.isNotEmptyDirect(),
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
    // Perf (v6.51.0): re-summed on every recomposition;
    // pending is already remembered, cache on it.
    val pendingBytes = remember(pending) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the pending list identity; same total.
        pendingBytesCached(pending) ?: run {
        // Perf (v6.66.0): sumOf lambda pass; add
        // directly. Same total.
        var total = 0L
        for (app in pending) {
            total += app.apkSize.coerceAtLeastDirect(0L)
        }
        pendingBytesStore(pending, total)
        total
        }
    }
    // Slim (v5.4.0): pending list defaults to first 15;
    // count and total size still cover every pending app.
    var showAllPending by rememberSaveable { mutableStateOf(false) }
    val matchingPreset = remember(settings) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the settings identity; same preset.
        matchingPresetCached(settings)
    }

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
                        AutoUpdatePolicy.summary(settings),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "现在有 ${pending.size} 个更新等着" +
                            if (pending.isEmptyDirect()) {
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
                            enabled = pending.isNotEmptyDirect(),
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
                    val policyNote = state.lastPolicyNote
                    if (policyNote != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            policyNote,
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
                    if (decision.blockReasons.isNotEmptyDirect()) {
                        Spacer(Modifier.height(10.dp))
                        decision.blockReasons.forEachDirect { reason ->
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
                        autoUpdateWindowPresets.forEachDirect { preset ->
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
                        for (hour in 0..23) {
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
                        for (hour in 0..23) {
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
            if (pending.isEmptyDirect()) {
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
                    pending.takeCachedDirect(15)
                }
                items(shownPending, key = { "pending-" + it.listKey }, contentType = { "app" }) { app ->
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
    // Perf (v6.62.0): filter built a matched list and
    // a second pass built the sort rows; judge each app
    // and collect its row in one pass. Same list/order.
    val bucket = if (dimension == 6) {
        com.tuxunopen.android.data
            .catalogSizeBuckets
            .firstDirect { it.key == slice.key }
    } else {
        null
    }
    val rows = ArrayList<Pair<String, CatalogApp>>()
    for (app in apps) {
        val ok = when (dimension) {
            0 -> {
                val raw = app.license.trimDirect()
                val key = if (raw.isEmptyDirect() ||
                    raw.equalsIgnoreCaseDirect(
                        "NOASSERTION", ignoreCase = true,
                    )
                ) {
                    "unknown"
                } else {
                    raw
                }
                key == slice.key
            }
            1 -> licenseFamilyKey(app) == slice.key
            2 -> app.sourceType.trimDirect().lowercaseDirect()
                .ifBlankDirect { "unknown" } == slice.key
            3 -> app.origin.trimDirect().lowercaseDirect()
                .ifBlankDirect { "curated" } == slice.key
            4 -> app.downloadPolicy.trimDirect().lowercaseDirect()
                .ifBlankDirect { "in-store" } == slice.key
            5 -> app.category.trimDirect()
                .ifBlankDirect { "未分类" } == slice.key
            6 -> bucket != null &&
                if (bucket.key == "unknown") {
                    app.apkSize <= 0
                } else {
                    app.apkSize >= bucket.minBytes &&
                        (bucket.maxBytesExclusive == null ||
                            app.apkSize <
                            bucket.maxBytesExclusive)
                }
            7 -> qualityBucketLabel(app.quality) ==
                slice.key
            else -> ageBucketLabel(app) == slice.key
        }
        if (ok) rows.add(app.name.lowercaseDirect() to app)
    }
    rows.sortByDirect { it.first }
    val sorted = ArrayList<CatalogApp>(rows.size)
    for (row in rows) sorted.add(row.second)
    return sorted
}

private fun licenseFamilyKey(app: CatalogApp): String {
    val raw = app.license.trimDirect()
    val key = if (raw.isEmptyDirect() ||
        raw.equalsIgnoreCaseDirect("NOASSERTION", ignoreCase = true)
    ) {
        "unknown"
    } else {
        raw
    }
    // Perf (v6.40.0): case-insensitive checks on the raw
    // license instead of an uppercase copy per app.
    return when {
        key == "unknown" -> "unknown"
        key.startsWithDirect("AGPL", ignoreCase = true) -> "agpl"
        key.startsWithDirect("LGPL", ignoreCase = true) -> "lgpl"
        key.startsWithDirect("GPL", ignoreCase = true) -> "gpl"
        key.startsWithDirect("APACHE", ignoreCase = true) -> "apache"
        key.startsWithDirect("MPL", ignoreCase = true) ||
            key.startsWithDirect("EPL", ignoreCase = true) ||
            key.startsWithDirect("EUPL", ignoreCase = true) ->
            "weak-copyleft"
        key.equalsIgnoreCaseDirect("MIT", ignoreCase = true) ||
            key.startsWithDirect("BSD", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("ISC", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("ZLIB", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("UNLICENSE", ignoreCase = true) ||
            key.startsWithDirect("CC0", ignoreCase = true) ->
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
    if (apps.isEmptyDirect()) return emptyListDirect()
    // Slim (v6.21.0): one pass accumulates count + bytes per
    // label instead of groupBy plus a sumOf per group.
    // Perf (v6.87.0): presized by label count;
    // slices/order unchanged.
    val counts = HashMap<String, Int>(
        labelsInOrder.size * 2,
    )
    val byteSums = HashMap<String, Long>(
        labelsInOrder.size * 2,
    )
    for (app in apps) {
        val label = labelOf(app)
        counts[label] = (counts[label] ?: 0) + 1
        byteSums[label] = (byteSums[label] ?: 0L) +
            app.apkSize.coerceAtLeastDirect(0L)
    }
    // Perf (v6.62.0): mapNotNull copied the slices;
    // build them directly. Same slices, same order.
    val out = ArrayList<DistributionSlice>(
        labelsInOrder.size,
    )
    for (label in labelsInOrder) {
        val count = counts[label] ?: continue
        val bytes = byteSums[label] ?: 0L
        out.add(
            DistributionSlice(
                key = label,
                label = label,
                count = count,
                percent = count * 100.0 / apps.size,
                totalBytes = bytes,
                averageBytes = bytes / count,
            ),
        )
    }
    return out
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
            if (slice.subLabel.isNotBlankDirect()) {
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
            if (apps.isEmptyDirect()) {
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
                    apps.takeCachedDirect(12)
                }
                shownApps.forEachDirect { app ->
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

// Perf (v10.13.0): the distribution stats and the
// two local slice sets (quality / activity) were
// rebuilt over the whole catalog on every page
// re-entry and dimension switch back. File-local
// caches keyed by the catalog list's identity serve
// them; a catalog refresh swaps the list and each
// rebuilds once. Activity buckets depend on today,
// so that one also expires with the day. Same
// slices, counts and order. UI-thread only.
private var vizApps: List<CatalogApp>? = null
private var vizStats: CatalogDistributionStats? = null
private var vizQualitySlices: List<DistributionSlice>? =
    null
private var vizAgeSlices: List<DistributionSlice>? = null
private var vizAgeDay = -1L

// Perf (v10.16.0): expanding a distribution slice
// filtered the whole catalog, and switching
// dimension away and back (or re-entering the page)
// filtered it again. One file-local cache keyed by
// catalog identity + dimension + slice key serves
// repeats; the activity dimension also expires
// with the day. Same list, same order.
private var vizSliceAppsSource: List<CatalogApp>? = null
private var vizSliceAppsDay = -1L
private val vizSliceAppsCache =
    HashMap<String, List<CatalogApp>>()

private fun vizSliceAppsCached(
    apps: List<CatalogApp>,
    dimension: Int,
    slice: DistributionSlice,
): List<CatalogApp> {
    val day = System.currentTimeMillis() / 86_400_000L
    if (vizSliceAppsSource !== apps ||
        (dimension == 8 && vizSliceAppsDay != day)
    ) {
        vizSliceAppsSource = apps
        vizSliceAppsDay = day
        vizSliceAppsCache.clear()
    }
    val key = dimension.toString() + "|" + slice.key
    val cached = vizSliceAppsCache[key]
    if (cached != null) return cached
    val list = appsForSlice(apps, dimension, slice)
    vizSliceAppsCache[key] = list
    return list
}

private fun vizStatsCached(
    apps: List<CatalogApp>,
): CatalogDistributionStats {
    val cached = vizStats
    if (cached != null && vizApps === apps) return cached
    val stats = catalogDistributionStats(apps)
    vizApps = apps
    vizStats = stats
    vizQualitySlices = null
    vizAgeSlices = null
    vizAgeDay = -1L
    return stats
}

private fun vizQualitySlicesCached(
    apps: List<CatalogApp>,
): List<DistributionSlice> {
    vizStatsCached(apps)
    val cached = vizQualitySlices
    if (cached != null) return cached
    val slices = localSlices(
        apps,
        listOfDirect(
            "90 分以上", "75–89 分", "60–74 分",
            "40–59 分", "40 分以下", "还没打分",
        ),
    ) { qualityBucketLabel(it.quality) }
    vizQualitySlices = slices
    return slices
}

private fun vizAgeSlicesCached(
    apps: List<CatalogApp>,
): List<DistributionSlice> {
    vizStatsCached(apps)
    val day = System.currentTimeMillis() / 86_400_000L
    val cached = vizAgeSlices
    if (cached != null && vizAgeDay == day) return cached
    val slices = localSlices(
        apps,
        listOfDirect(
            "近 30 天更新", "近半年更新", "近一年更新",
            "一到两年没更新", "两年以上没更新", "时间未知",
        ),
    ) { ageBucketLabel(it) }
    vizAgeSlices = slices
    vizAgeDay = day
    return slices
}

@Composable
fun CatalogVizScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val apps = state.apps
    var dimension by rememberSaveable { mutableStateOf(0) }
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }
    // Slim (v6.12.0): constant list, remembered.
    val dimensions = remember {
        listOfDirect(
            "许可证", "许可证家族", "来源", "收录方式",
            "下载方式", "分类", "体积", "质量分", "活跃度",
        )
    }
    val stats = remember(apps) { vizStatsCached(apps) }
    // Perf (v10.34.0): slices + max are cached by
    // stats identity + dimension (+ day, so the
    // age dimension still rolls at midnight);
    // leaving and returning no longer re-folds
    // the license/category slices. Same slices,
    // same max. The expanded slice's apps keep
    // their own cache below.
    val vizPair = remember(apps, dimension, stats) {
        vizSlicesCached(apps, stats, dimension)
    }
    val slices = vizPair.first
    val maxCount = vizPair.second
    val expandedApps = remember(
        apps, dimension, expandedKey, slices,
    ) {
        val slice = slices.firstDirect { it.key == expandedKey }
        if (slice == null) {
            emptyListDirect()
        } else {
            vizSliceAppsCached(apps, dimension, slice)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("目录分布", onBack)
        if (apps.isEmptyDirect()) {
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
                            (stats.largestApp?.letDirect {
                                "最大的是 ${it.name}（${formatSize(it.apkSize)}），"
                            } ?: "") +
                            (stats.smallestApp?.letDirect {
                                "最小的是 ${it.name}（${formatSize(it.apkSize)}）。"
                            } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val text = buildStringDirect {
                                appendLine(
                                    "TuxunOpen 目录分布 · " +
                                        dimensions[dimension],
                                )
                                appendLine(stats.summary)
                                slices.forEachDirect { slice ->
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
                    dimensions.forEachIndexedDirect { index, label ->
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
            // v6.28.0: the folded tail slice uses key
            // "other", which a real category/license named
            // "other" would collide with; index joins.
            itemsIndexed(
                slices,
                key = { index, slice ->
                    "viz-" + dimension + "-" + slice.key +
                        "-" + index
                },
                contentType = { _, _ -> "viz" },
            ) { _, slice ->
                VizSliceCard(
                    slice = slice,
                    apps = if (expandedKey == slice.key) {
                        expandedApps
                    } else {
                        emptyListDirect()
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
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// Perf (v10.28.0): re-entry caches for the
// favorites-import partition, pending-update
// bytes and matching auto-update preset, keyed
// by source identities. Same lists, total and
// preset. UI-thread callers only.
private var importPreviewSource:
    com.tuxunopen.android.data.FavoriteImportPreview? = null
private var importPartitionCache: Pair<
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    >? = null
private var pendingBytesSource: List<CatalogApp>? = null
private var pendingBytesCache: Long? = null
private var presetSettingsSource:
    com.tuxunopen.android.data.StoreSettings? = null
private var presetCache:
    com.tuxunopen.android.data
        .AutoUpdateWindowPreset? = null
private var presetCacheValid: Boolean = false

private fun importPartitionCached(
    preview:
        com.tuxunopen.android.data.FavoriteImportPreview?,
): Pair<
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    >? {
    val cached = importPartitionCache
    return if (cached != null &&
        importPreviewSource === preview
    ) {
        cached
    } else {
        null
    }
}

private fun importPartitionStore(
    preview:
        com.tuxunopen.android.data.FavoriteImportPreview?,
    built: Pair<
        List<com.tuxunopen.android.data
            .FavoriteImportPreviewItem>,
        List<com.tuxunopen.android.data
            .FavoriteImportPreviewItem>,
        >,
) {
    importPreviewSource = preview
    importPartitionCache = built
}

private fun pendingBytesCached(
    pending: List<CatalogApp>,
): Long? {
    val cached = pendingBytesCache
    return if (cached != null &&
        pendingBytesSource === pending
    ) {
        cached
    } else {
        null
    }
}

private fun pendingBytesStore(
    pending: List<CatalogApp>,
    built: Long,
) {
    pendingBytesSource = pending
    pendingBytesCache = built
}

private fun matchingPresetCached(
    settings: com.tuxunopen.android.data.StoreSettings,
): com.tuxunopen.android.data.AutoUpdateWindowPreset? {
    if (presetCacheValid &&
        presetSettingsSource === settings
    ) {
        return presetCache
    }
    val built = AutoUpdatePolicy.matchingPreset(settings)
    presetSettingsSource = settings
    presetCache = built
    presetCacheValid = true
    return built
}

// Perf (v10.34.0): re-entry cache for the
// distribution slices + their max count, keyed
// by stats identity + dimension + day (the age
// dimension is day-sensitive, the rest rebuild
// once a day at most). Same slices, same order,
// same max. UI-thread callers only.
private var vizSlicesStats: CatalogDistributionStats? =
    null
private var vizSlicesDimension = -1
private var vizSlicesDay = -1L
private var vizSlicesCache:
    Pair<List<DistributionSlice>, Int>? = null

private fun vizSlicesCached(
    apps: List<CatalogApp>,
    stats: CatalogDistributionStats,
    dimension: Int,
): Pair<List<DistributionSlice>, Int> {
    val day = System.currentTimeMillis() / 86_400_000L
    val cached = vizSlicesCache
    if (cached != null &&
        vizSlicesStats === stats &&
        vizSlicesDimension == dimension &&
        vizSlicesDay == day
    ) {
        return cached
    }
    val slices = when (dimension) {
        0 -> stats.byLicense.foldOtherSlices(12)
        1 -> stats.byLicenseFamily
        2 -> stats.bySource
        3 -> stats.byOrigin
        4 -> stats.byDownloadPolicy
        5 -> stats.byCategory.foldOtherSlices(12)
        6 -> stats.bySizeBucket
        7 -> vizQualitySlicesCached(apps)
        else -> vizAgeSlicesCached(apps)
    }
    val built = slices to
        (slices.maxOfDirectOrNull { it.count } ?: 0)
    vizSlicesStats = stats
    vizSlicesDimension = dimension
    vizSlicesDay = day
    vizSlicesCache = built
    return built
}

// Perf (v10.34.0): first-twenty cache for the
// favorites-share list, keyed by list identity.
// Expanded returns the list itself, as before.
// UI-thread callers only (composition).
private var favShareShownSource: List<CatalogApp>? = null
private var favShareShownCache: List<CatalogApp>? = null

private fun favShareShownCached(
    favoriteApps: List<CatalogApp>,
    showAll: Boolean,
): List<CatalogApp> {
    if (showAll) return favoriteApps
    val cached = favShareShownCache
    if (cached != null &&
        favShareShownSource === favoriteApps
    ) {
        return cached
    }
    val built = favoriteApps.takeDirect(20)
    favShareShownSource = favoriteApps
    favShareShownCache = built
    return built
}
