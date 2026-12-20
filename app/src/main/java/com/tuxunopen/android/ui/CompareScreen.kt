@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatStars
import com.tuxunopen.android.data.compareApps
import com.tuxunopen.android.data.hasUpdate
import com.tuxunopen.android.data.replaceCompareUnsafeDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.containsDirect
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.trimCharsDirect
import com.tuxunopen.android.data.orEmptyDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.buildStringDirect
import com.tuxunopen.android.data.takeDirect


/**
 * Two-app compare (v1.2.0). Selection comes from the compare
 * button on any list row or the detail page, or from the picker
 * here when fewer than two are picked. The table only compares
 * catalog facts (quality score is record completeness, stars are
 * GitHub stars) and says so; it never claims one app is "better
 * to use" than the other.
 */
@Composable
fun CompareScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    // Perf (v10.13.0): at most two picks, but each
    // used to linear-scan the whole 3000-app catalog
    // for its id. The central id index (v10.10.0)
    // answers directly; catalog ids are deduped at
    // parse, so the hit is the same app. Same picks,
    // same order.
    val picked = remember(state.apps, state.compareIds) {
        // Perf (v10.32.0): screen and tray share one
        // re-entry cache; same picks, same order.
        comparePickedCached(state)
    }
    Column(modifier = SharedFillMaxSize) {
        TopAppBar(
            colors = appTopAppBarColors(),
            title = { Text("应用对比", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(colors = appIconButtonColors(), onClick = onBack, shapes = appIconButtonShapes()) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                    )
                }
            },
            windowInsets = appTopAppBarWindowInsets(),
        )
        if (picked.size < 2) {
            ComparePicker(state, picked)
        } else {
            CompareTable(state, picked[0], picked[1], onApp)
        }
    }
}

// Perf (v10.17.0): the picker kept its candidates
// in a page remember, so leaving and returning (or
// picking two, then changing one) rescanned the
// whole catalog for the same query. One file-local
// cache keyed by catalog / query / expanded serves
// re-entry; an empty query reads the catalog head
// (or the catalog itself when expanded) and its
// size directly. Same candidates, order and total.
// UI-thread callers only (composition).
private var pickerApps: List<CatalogApp>? = null
private var pickerQuery: String? = null
private var pickerExpandedCache = false
private var pickerCache:
    Pair<List<CatalogApp>, Int>? = null

private fun compareCandidatesCached(
    apps: List<CatalogApp>,
    q: String,
    expanded: Boolean,
): Pair<List<CatalogApp>, Int> {
    val cached = pickerCache
    if (cached != null && pickerApps === apps &&
        pickerQuery == q &&
        pickerExpandedCache == expanded
    ) {
        return cached
    }
    val built: Pair<List<CatalogApp>, Int> =
        if (q.isEmptyDirect()) {
            if (expanded) {
                apps to apps.size
            } else {
                val out = ArrayList<CatalogApp>(20)
                for (app in apps) {
                    if (out.size >= 20) break
                    out.add(app)
                }
                out to apps.size
            }
        } else {
            // Collapsed, only the first 20 show:
            // count every match, store the shown
            // head; expanding stores them all.
            val out = ArrayList<CatalogApp>(
                if (expanded) 256 else 20,
            )
            var total = 0
            for (app in apps) {
                if (app.name.containsDirect(
                        q, ignoreCase = true,
                    ) ||
                    app.author.containsDirect(
                        q, ignoreCase = true,
                    ) ||
                    app.category.containsDirect(q) ||
                    app.intro.containsDirect(q)
                ) {
                    total++
                    if (expanded || out.size < 20) {
                        out.add(app)
                    }
                }
            }
            out to total
        }
    pickerApps = apps
    pickerQuery = q
    pickerExpandedCache = expanded
    pickerCache = built
    return built
}

/** Pick the (second) app: search + tap rows, max two selected. */
@Composable
private fun ComparePicker(state: StoreState, picked: List<CatalogApp>) {
    var query by rememberSaveableEmptyStringState()
    // Slim (v5.8.0): first 20 by default whether searching
    // or not (a common search word used to wall the page
    // with every match); expand shows all, changing the
    // query collapses again. Nothing is hidden for good.
    var pickerExpanded by rememberSaveable(query) {
        mutableStateOf(false)
    }
    val q = query.trimDirect()
    // Perf (v10.17.0): file-local candidate cache;
    // re-entering the picker rescanned the whole
    // catalog for the same query. Same candidates,
    // same order, same total.
    val candidatePair = remember(
        state.apps, q, pickerExpanded,
    ) {
        compareCandidatesCached(
            state.apps, q, pickerExpanded,
        )
    }
    val candidates = candidatePair.first
    val candidateCount = candidatePair.second
    ScrollbarLazyColumn(
        modifier = SharedFillMaxSize,
        contentPadding = PageContentPadding,
        verticalArrangement = PageSpacedBy10,
    ) {
        item(key = "picker-head") {
            Column {
                Text(
                    if (picked.isEmptyDirect()) {
                        "选两个 App 并排比一比"
                    } else {
                        "已选「${picked[0].name}」，再选一个"
                    },
                    style = sharedTextStyle(2, FontWeight.Bold),
                )
                if (picked.isNotEmptyDirect()) {
                    Spacer(SharedHeight8)
                    Row(horizontalArrangement = SpacedBy8) {
                        for (app in picked) {
                            AssistChip(
                                colors = appAssistChipColors(),
                                onClick = { state.toggleCompare(app) },
                                label = {
                                    Text(
                                        app.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription =
                                            "移出 ${app.name}",
                                        modifier = SharedSize16,
                                    )
                                }, elevation = appAssistChipElevation(), border = appAssistChipBorder(true),
                                shape = appAssistChipShape(),
                            )
                        }
                    }
                }
                Spacer(SharedHeight12)
                OutlinedTextField(
                    colors = appOutlinedTextFieldColors(),
                    value = query,
                    // Query cap (v9.8.0): 100 chars,
                    // same as the main search field.
                    onValueChange = { query = it.takeDirect(100) },
                    modifier = SharedFillMaxWidth,
                    singleLine = true,
                    label = { Text("搜 App 名、作者或分类") },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    shape = appOutlinedTextFieldShape(),
                )
            }
        }
        if (candidates.isEmptyDirect()) {
            item(key = "picker-empty") {
                EmptyState(
                    icon = Icons.Filled.CompareArrows,
                    title = "没搜到",
                    subtitle = "换个词试试，或者清空搜索看全部。",
                    actionLabel = "清空搜索",
                    onAction = { query = "" },
                )
            }
        }
        items(
            candidates,
            key = { "pick-" + it.listKey },
            contentType = { "pick" },
        ) { app ->
            val selected = app.id in state.compareIds
            Card(
                onClick = { state.toggleCompare(app) },
                modifier = SharedFillMaxWidth.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                shape = MaterialTheme.shapes.large,
                colors = appCardColors(if (selected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    }), elevation = appCardElevation(),
            ) {
                Row(
                    modifier = SharedFillMaxWidthPadding14,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(app)
                    Spacer(SharedWidth14)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            app.name,
                            style = sharedTextStyle(0, FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (app.intro.isNotBlankDirect()) {
                            Text(
                                app.intro,
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            "${app.category} · ${formatSize(app.apkSize)}" +
                                (app.stars?.letDirect {
                                    " · ★ " + formatStars(it)
                                } ?: ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Checkbox(
                        colors = appCheckboxColors(),
                        checked = selected,
                        onCheckedChange = { state.toggleCompare(app) },
                    )
                }
            }
        }
        if (candidateCount > 20) {
            item(key = "picker-expand") {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        pickerExpanded = !pickerExpanded
                        Haptics.tick()
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Text(
                        if (pickerExpanded) {
                            "收起，只看前二十个"
                        } else {
                            "展开全部 ${candidateCount} 个"
                        },
                    )
                    Icon(
                        if (pickerExpanded) {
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

/** One compare row; winner -1 = left, 1 = right, 0 = no call. */
private data class CompareRow(
    val label: String,
    val left: String,
    val right: String,
    val winner: Int = 0,
)

/**
 * Rows come from the data layer's compareApps (better: 1 = left,
 * -1 = right), plus two UI-only rows it cannot know: the
 * one-line intro and whether each app is installed here.
 */
private fun compareRows(
    state: StoreState,
    a: CatalogApp,
    b: CatalogApp,
): List<CompareRow> {
    fun installedText(app: CatalogApp): String {
        val info = state.installed(app) ?: return "没装"
        return if (hasUpdate(app, info)) {
            "已装 ${info.versionName ?: ""}，有新版"
        } else {
            "已装 ${info.versionName ?: ""}，是最新"
        }
    }
    // Perf (v6.58.0): filter + map + two concatenations
    // built four lists; build the rows directly in one
    // pass. Same rows, same order.
    val compared = compareApps(a, b)
    val rows = ArrayList<CompareRow>(compared.rows.size + 2)
    rows.add(CompareRow("一句话介绍", a.intro, b.intro))
    for (row in compared.rows) {
        if (row.key == "name") continue
        rows.add(
            CompareRow(
                label = row.label,
                left = row.left,
                right = row.right,
                winner = -row.better,
            ),
        )
    }
    rows.add(
        CompareRow("你手机里", installedText(a), installedText(b)),
    )
    return rows
}

@Composable
private fun CompareTable(
    state: StoreState,
    a: CatalogApp,
    b: CatalogApp,
    onApp: (CatalogApp) -> Unit,
) {
    // Slim (v6.8.0): the compare rows (incl. installed
    // lookups) rebuilt uncached on every
    // recomposition; remember them on the two apps and
    // the installed state, verdict unchanged.
    val rows = remember(a, b, state.installedTick) {
        // Perf (v10.25.0): re-entry cache keyed
        // by both apps + installed tick; same
        // rows. Wins counted from the same rows.
        compareRowsCached(state, a, b)
    }
    // Slim (v6.7.0): two count passes over the rows; one
    // loop counts both sides, numbers unchanged.
    var leftWins = 0
    var rightWins = 0
    for (row in rows) {
        if (row.winner == -1) leftWins++
        else if (row.winner == 1) rightWins++
    }
    ScrollbarLazyColumn(
        modifier = SharedFillMaxSize,
        contentPadding = PageContentPadding,
        verticalArrangement = PageSpacedBy10,
    ) {
        item(key = "compare-head") {
            Row(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = PageSpacedBy10,
            ) {
                CompareHeadCard(
                    state, a, onApp,
                    modifier = Modifier.weight(1f),
                )
                CompareHeadCard(
                    state, b, onApp,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item(key = "compare-verdict") {
            Card(
                modifier = SharedFillMaxWidth,
                shape = MaterialTheme.shapes.extraLarge,
                colors = appCardColors(MaterialTheme.colorScheme.secondaryContainer), elevation = appCardElevation(),
            ) {
                Column(modifier = SharedPadding18) {
                    Text(
                        "小结",
                        style = sharedTextStyle(0, FontWeight.Bold),
                    )
                    Spacer(SharedHeight4)
                    Text(
                        when {
                            leftWins == 0 && rightWins == 0 ->
                                "能分高下的几项都打平，或者目录里" +
                                    "还没数据，分不出来。"
                            leftWins > rightWins ->
                                "能比的项目里，${a.name} 占优 $leftWins 项，" +
                                    "${b.name} 占优 $rightWins 项。"
                            rightWins > leftWins ->
                                "能比的项目里，${b.name} 占优 $rightWins 项，" +
                                    "${a.name} 占优 $leftWins 项。"
                            else ->
                                "能比的项目里两边各占优 $leftWins 项，打平。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item(key = "compare-table") {
            GroupCard {
                Column(modifier = SharedPaddingVertical6) {
                    for ((index, row) in rows.withIndex()) {
                        CompareRowView(row)
                        if (index < rows.lastIndex) {
                            Spacer(SharedHeight2)
                        }
                    }
                }
            }
        }
        // Perf (v10.32.0): this used to re-run the
        // whole compareApps diff on every
        // recomposition (the rows above already had
        // a cache, this section did not). Cached by
        // both app identities; same permission sets.
        val comparison = compareDiffCached(a, b)
        if (comparison.onlyLeftPermissions.isNotEmptyDirect() ||
            comparison.onlyRightPermissions.isNotEmptyDirect()
        ) {
            item(key = "compare-permissions") {
                GroupCard {
                    Column(modifier = SharedPadding18) {
                        Text(
                            "权限差在哪",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Spacer(SharedHeight6)
                        fun plainNames(raw: List<String>): String =
                            // Perf (v10.32.0): the three
                            // permission lines are cached
                            // with the diff; same text.
                            comparePlainNamesCached(raw)
                        Text(
                            "两边都要的：" +
                                plainNames(
                                    comparison.commonPermissions,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight4)
                        Text(
                            "只有 ${a.name} 要的：" +
                                plainNames(
                                    comparison.onlyLeftPermissions,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight4)
                        Text(
                            "只有 ${b.name} 要的：" +
                                plainNames(
                                    comparison.onlyRightPermissions,
                                ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
        item(key = "compare-export") {
            CompareExportCard(state, a, b)
        }
        item(key = "compare-actions") {
            Row(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = PageSpacedBy10,
            ) {
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = { state.clearCompare() },
                    shapes = appButtonShapes(),
                    modifier = Modifier.weight(1f), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清空重选") }
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        // Swap sides: re-pick in reverse order.
                        state.toggleCompare(a)
                        state.toggleCompare(a)
                    },
                    modifier = Modifier.weight(1f),
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("左右互换") }
            }
            Spacer(SharedHeight24)
        }
    }
}


/**
 * Share / copy / save-as-file for the compare table (v1.8.0).
 * Text comes from the data layer's AppCompareExport so the
 * export always matches compareApps; the installed-state row
 * is opt-in because sharing usually should not carry your own
 * installed versions.
 */
@Composable
private fun CompareExportCard(
    state: StoreState,
    a: CatalogApp,
    b: CatalogApp,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var note by rememberNullState<String>()
    var includeInstalled by rememberSaveableFalseState()
    var pendingSave by rememberEmptyStringState()
    val saveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        if (uri == null) {
            note = "没选保存位置，文件没导出。"
            return@rememberLauncherForActivityResult
        }
        val ok = try {
            context.contentResolver.openOutputStream(uri)
                ?.use { out ->
                    // Perf (v6.79.0): stream instead of copying
                    // the whole export into a byte array.
                    java.io.OutputStreamWriter(out, Charsets.UTF_8)
                        .use { writer -> writer.write(pendingSave) }
                } != null
        } catch (_: Exception) {
            false
        }
        note = if (ok) {
            "对比表已存成文件。"
        } else {
            "保存失败，换个位置再试，或先复制文本。"
        }
    }
    fun shareText(): String =
        com.tuxunopen.android.data.AppCompareExport.shareText(
            a, b,
            installedLeft = state.installed(a),
            installedRight = state.installed(b),
            includeInstalled = includeInstalled,
        )
    fun fileName(ext: String): String {
        val safe = { name: String ->
            // Name cap (v10.30.0): two long
            // catalog names could push the
            // export file name past filesystem
            // limits and fail the save. Real
            // names sit far below 60 chars.
            name.replaceCompareUnsafeDirect()
                .trimCharsDirect('-')
                .takeDirect(60)
                .trimCharsDirect('-')
                .ifBlankDirect { "app" }
        }
        return "对比-" + safe(a.name) + "-vs-" + safe(b.name) + ext
    }
    GroupCard {
        Column(modifier = SharedPadding18) {
            Text(
                "导出对比",
                style = sharedTextStyle(0, FontWeight.Bold),
            )
            Spacer(SharedHeight4)
            Text(
                "把这张对比表发给朋友、复制成文本，" +
                    "或存成 Markdown / JSON 文件慢慢看。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(SharedHeight8)
            Row(
                modifier = SharedFillMaxWidth
                    .toggleable(
                        value = includeInstalled,
                        role = Role.Switch,
                    ) { includeInstalled = it }
                    .then(SharedPaddingVertical6),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "带上我手机里的版本",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        "默认不带，免得把你装了什么发给别人。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
                Spacer(SharedWidth12)
                Switch(
                    colors = appSwitchColors(),
                    checked = includeInstalled,
                    onCheckedChange = null,
                )
            }
            Spacer(SharedHeight8)
            Row(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = PageSpacedBy10,
            ) {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        context.safeStartActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).applyDirect {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_SUBJECT,
                                        "应用对比：${a.name} vs ${b.name}",
                                    )
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        shareText(),
                                    )
                                },
                                "分享对比表",
                            ),
                        )
                    },
                    shapes = appButtonShapes(),
                    modifier = Modifier.weight(1f), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(
                        Icons.Filled.Share,
                        contentDescription = null,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text("分享")
                }
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = {
                        note = if (tryCopyText(
                                clipboard, shareText(),
                            )
                        ) {
                            "对比表已复制，粘贴到聊天或笔记里就行。"
                        } else {
                            "复制失败，文本太长或剪贴板忙，改用分享。"
                        }
                    },
                    shapes = appButtonShapes(),
                    modifier = Modifier.weight(1f), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(
                        Icons.Filled.ContentCopy,
                        contentDescription = null,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text("复制")
                }
            }
            Spacer(SharedHeight10)
            Row(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = PageSpacedBy10,
            ) {
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = {
                        pendingSave =
                            com.tuxunopen.android.data
                                .AppCompareExport.markdown(
                                    a, b,
                                    installedLeft =
                                        state.installed(a),
                                    installedRight =
                                        state.installed(b),
                                    includeInstalled =
                                        includeInstalled,
                                )
                        saveLauncher.launch(fileName(".md"))
                    },
                    shapes = appButtonShapes(),
                    modifier = Modifier.weight(1f), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(
                        Icons.Filled.Save,
                        contentDescription = null,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text("存 Markdown")
                }
                OutlinedButton(
                    colors = appOutlinedButtonColors(),
                    onClick = {
                        pendingSave =
                            com.tuxunopen.android.data
                                .AppCompareExport.json(
                                    a, b,
                                    installedLeft =
                                        state.installed(a),
                                    installedRight =
                                        state.installed(b),
                                    includeInstalled =
                                        includeInstalled,
                                )
                        saveLauncher.launch(fileName(".json"))
                    },
                    shapes = appButtonShapes(),
                    modifier = Modifier.weight(1f), border = appOutlinedButtonBorder(true),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(
                        Icons.Filled.Save,
                        contentDescription = null,
                        modifier = SharedSize18,
                    )
                    Spacer(SharedWidth6)
                    Text("存 JSON")
                }
            }
            if (note != null) {
                Spacer(SharedHeight8)
                Text(
                    note.orEmptyDirect(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun CompareHeadCard(
    state: StoreState,
    app: CatalogApp,
    onApp: (CatalogApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
    ) {
        Column(
            modifier = SharedPadding16,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AppIcon(app, size = 64)
            Spacer(SharedHeight10)
            Text(
                app.name,
                style = sharedTextStyle(0, FontWeight.Bold),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.clickable(role = Role.Button) {
                    onApp(app)
                },
            )
            Text(
                app.author,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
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
            TextButton(colors = appTextButtonColors(), onClick = { state.toggleCompare(app) }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                Text("换掉这个")
            }
        }
    }
}

@Composable
private fun CompareRowView(row: CompareRow) {
    Row(
        modifier = SharedFillMaxWidth
            .then(SharedPaddingH14V10),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompareCell(
            text = row.left,
            winner = row.winner == -1,
            modifier = Modifier.weight(1f),
        )
        Text(
            row.label,
            style = sharedTextStyle(6, FontWeight.Bold),
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = SharedWidthIn64To96
                .then(SharedPaddingHorizontal4),
        )
        CompareCell(
            text = row.right,
            winner = row.winner == 1,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CompareCell(
    text: String,
    winner: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (winner) {
            Icon(
                Icons.Filled.CheckCircle,
                contentDescription = "这一项占优",
                tint = MaterialTheme.colorScheme.primary,
                modifier = SharedSize16,
            )
            Spacer(SharedWidth4)
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (winner) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = if (winner) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Floating compare tray (v1.2.0): shows the current picks over
 * any tab/detail so selecting from a list has visible feedback
 * and a one-tap way into the table. Rendered by MainActivity.
 */
@Composable
fun CompareTray(state: StoreState, onOpen: () -> Unit) {
    // Perf (v10.13.0): same central-index lookup as
    // the compare page; the tray recomposes over
    // every tab, so it must not rescan the catalog
    // per pick. Same picks, same order.
    val picked = remember(state.apps, state.compareIds) {
        // Perf (v10.32.0): screen and tray share one
        // re-entry cache; same picks, same order.
        comparePickedCached(state)
    }
    if (picked.isEmptyDirect()) return
    Card(
        modifier = SharedFillMaxWidth
            .then(SharedPaddingH16V10),
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.inverseSurface, MaterialTheme.colorScheme.inverseOnSurface), elevation = appCardElevation(),
    ) {
        Row(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH16V10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Filled.CompareArrows,
                contentDescription = null,
            )
            Spacer(SharedWidth10)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    // Perf (v6.66.0): joinToString
                    // lambda pass; build directly.
                    "对比：" + buildStringDirect {
                        var first = true
                        for (app in picked) {
                            if (!first) append(" vs ")
                            first = false
                            append(app.name)
                        }
                    },
                    style = sharedTextStyle(4, FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (picked.size < 2) {
                        "再选一个就能并排比"
                    } else {
                        "选好了，点右边看对比表"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(colors = appTextButtonColors(), onClick = { state.clearCompare() }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                Text("清空")
            }
            Button(
                colors = appButtonColors(),
                onClick = onOpen,
                shapes = appButtonShapes(), elevation = appButtonElevation(),
                contentPadding = SharedButtonContentPadding,
            ) {
                Text(if (picked.size < 2) "去选" else "开始对比")
            }
        }
    }
}

// Perf (v10.25.0): re-entry cache for the
// compare table, keyed by both app identities
// plus the installed tick (install changes
// bump it). Same rows, same order.
// UI-thread callers only (composition).
private var compareA: CatalogApp? = null
private var compareB: CatalogApp? = null
private var compareTick = -1
private var compareRowsCache: List<CompareRow>? = null

private fun compareRowsCached(
    state: StoreState,
    a: CatalogApp,
    b: CatalogApp,
): List<CompareRow> {
    val cached = compareRowsCache
    if (cached != null && compareA === a &&
        compareB === b &&
        compareTick == state.installedTick
    ) {
        return cached
    }
    val built = compareRows(state, a, b)
    compareA = a
    compareB = b
    compareTick = state.installedTick
    compareRowsCache = built
    return built
}

// Perf (v10.32.0): re-entry caches for the
// compare picks (shared by the compare page and
// the floating tray), the permission diff and its
// three plain-name lines, keyed by catalog /
// compare-id list / app / raw-list identity.
// Same picks, sets and text, same order.
// UI-thread callers only (composition).
private var pickedAppsSource: List<CatalogApp>? = null
private var pickedIdsSource: List<String>? = null
private var pickedCache: List<CatalogApp>? = null

private fun comparePickedCached(
    state: StoreState,
): List<CatalogApp> {
    val cached = pickedCache
    if (cached != null &&
        pickedAppsSource === state.apps &&
        pickedIdsSource === state.compareIds
    ) {
        return cached
    }
    val byId = state.appsById()
    val out = ArrayList<CatalogApp>(2)
    for (id in state.compareIds) {
        val app = byId[id]
        if (app != null) out.add(app)
    }
    pickedAppsSource = state.apps
    pickedIdsSource = state.compareIds
    pickedCache = out
    return out
}

private var diffA: CatalogApp? = null
private var diffB: CatalogApp? = null
private var diffCache:
    com.tuxunopen.android.data.AppComparison? = null

private fun compareDiffCached(
    a: CatalogApp,
    b: CatalogApp,
): com.tuxunopen.android.data.AppComparison {
    val cached = diffCache
    if (cached != null && diffA === a && diffB === b) {
        return cached
    }
    val built = compareApps(a, b)
    diffA = a
    diffB = b
    diffCache = built
    return built
}

private var plainRawSource: List<String>? = null
private var plainCache: String? = null

private fun comparePlainNamesCached(
    raw: List<String>,
): String {
    val cached = plainCache
    if (cached != null && plainRawSource === raw) {
        return cached
    }
    // Perf (v6.65.0): flatMap + joinToString
    // copied the names; join directly.
    val sb = StringBuilder()
    for (group in groupPermissions(raw)) {
        for (name in group.items) {
            if (sb.isNotEmptyDirect()) {
                sb.append("、")
            }
            sb.append(name)
        }
    }
    val built = sb.toString().ifBlankDirect { "无" }
    plainRawSource = raw
    plainCache = built
    return built
}
