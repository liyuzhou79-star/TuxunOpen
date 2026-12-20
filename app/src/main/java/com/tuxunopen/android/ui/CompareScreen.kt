@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import com.tuxunopen.android.data.hasUpdateDirect
import com.tuxunopen.android.data.compareAppsDirect

import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.writeDirect
import com.tuxunopen.android.data.SharedDownloadIdle

import com.tuxunopen.android.data.lastIndexDirect

import com.tuxunopen.android.data.arrayListDirect

import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.secondDirect
import com.tuxunopen.android.data.sizeDirect
import com.tuxunopen.android.data.indicesDirect

import com.tuxunopen.android.data.SharedUtf8
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.createChooserDirect
import com.tuxunopen.android.data.addDirect
import com.tuxunopen.android.data.appendDirect

import com.tuxunopen.android.data.toStringDirect
import com.tuxunopen.android.data.stringBuilderDirect
import androidx.compose.runtime.Immutable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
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
    val picked = rememberEntry(state.apps, state.compareIds) {
        // Perf (v10.32.0): screen and tray share one
        // re-entry cache; same picks, same order.
        comparePickedCachedEntry(state)
    }
    AppColumnFillMaxSize {
        AppTopAppBarEntry(
            title = { AppBoldTextEntry("应用对比") },
            navigationIcon = {
                AppIconButtonEntry( onClick = onBack) {
                    AppDescribedIconEntry(
                        IconMirroredArrowBack,
                        contentDescription = "返回",
                    )
                }
            },
            windowInsets = appTopAppBarWindowInsetsEntry(),
        )
        if (picked.sizeDirect() < 2) {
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
                apps to apps.sizeDirect()
            } else {
                val out = arrayListDirect<CatalogApp>(20)
                for (app in apps) {
                    if (out.sizeDirect() >= 20) break
                    out.addDirect(app)
                }
                out to apps.sizeDirect()
            }
        } else {
            // Collapsed, only the first 20 show:
            // count every match, store the shown
            // head; expanding stores them all.
            val out = arrayListDirect<CatalogApp>(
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
                    if (expanded || out.sizeDirect() < 20) {
                        out.addDirect(app)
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
    var query by rememberSaveableEmptyStringStateEntry()
    // Slim (v5.8.0): first 20 by default whether searching
    // or not (a common search word used to wall the page
    // with every match); expand shows all, changing the
    // query collapses again. Nothing is hidden for good.
    var pickerExpanded by rememberSaveableFalseStateEntry(query)
    val q = query.trimDirect()
    // Perf (v10.17.0): file-local candidate cache;
    // re-entering the picker rescanned the whole
    // catalog for the same query. Same candidates,
    // same order, same total.
    val candidatePair = rememberEntry(
        state.apps, q, pickerExpanded,
    ) {
        compareCandidatesCached(
            state.apps, q, pickerExpanded,
        )
    }
    val candidates = candidatePair.firstDirect()
    val candidateCount = candidatePair.secondDirect()
    AppPageList {
        itemEntry(key = "picker-head", contentType = "picker-head") {
            Column {
                AppHeadlineBoldTextEntry(
                    if (picked.isEmptyDirect()) {
                        "选两个 App 并排比一比"
                    } else {
                        "已选「${picked[0].name}」，再选一个"
                    },
                )
                if (picked.isNotEmptyDirect()) {
                    SpacerH8Entry()
                    AppRowSpaced8 {
                        for (app in picked) {
                            AppAssistChipEntry(
                                onClick = { state.toggleCompareEntry(app) },
                                label = {
                                    AppTextEntry(
                                        app.name,
                                        maxLines = 1,
                                        overflow = SharedOverflowEllipsis,
                                    )
                                },
                                trailingIcon = {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription =
                                            "移出 ${app.name}",
                                        modifier = SharedSize16,
                                    )
                                },
                            )
                        }
                    }
                }
                SpacerH12Entry()
                AppOutlinedTextFieldEntry(
                    value = query,
                    // Query cap (v9.8.0): 100 chars,
                    // same as the main search field.
                    onValueChange = { query = it.takeDirect(100) },
                    modifier = SharedFillMaxWidth,
                    singleLine = true,
                    label = { AppPlainTextEntry("搜 App 名、作者或分类") },
                    leadingIcon = {
                        AppIconEntry(IconSearch)
                    },
                )
            }
        }
        if (candidates.isEmptyDirect()) {
            itemEntry(key = "picker-empty", contentType = "picker-empty") {
                EmptyStateEntry(
                    icon = IconCompareArrows,
                    title = "没搜到",
                    subtitle = "换个词试试，或者清空搜索看全部。",
                    actionLabel = "清空搜索",
                    onAction = { query = "" },
                )
            }
        }
        itemsEntry(
            candidates,
            key = { "pick-" + it.listKey },
            contentType = { "pick" },
        ) { app ->
            val selected = app.id in state.compareIds
            AppCardEntry(
                onClick = { state.toggleCompareEntry(app) },
                modifier = sharedFillAnimateItem(),
                shape = appLargeShapeEntry(),
                containerColor = if (selected) { appPrimaryContainerColorEntry() } else { appSurfaceContainerLowColorEntry() },
            ) {
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidthPadding14,
                ) {
                    AppIconEntry(app)
                    SpacerW14Entry()
                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                        AppTitleSemiBoldTextEntry(
                            app.name,
                            maxLines = 2,
                            overflow = SharedOverflowEllipsis,
                        )
                        if (app.intro.isNotBlankDirect()) {
                            AppBodyTextEntry(
                                app.intro,
                                color = appOnSurfaceVariantColorEntry(),
                                maxLines = 2,
                                overflow = SharedOverflowEllipsis,
                            )
                        }
                        AppTextEntry(
                            "${app.category} · ${formatSizeEntry(app.apkSize)}" +
                                (app.stars?.letDirect {
                                    " · ★ " + formatStarsEntry(it)
                                } ?: ""),
                            style = appLabelMediumStyleEntry(),
                            color = appOnSurfaceVariantColorEntry(),
                            maxLines = 1,
                            overflow = SharedOverflowEllipsis,
                        )
                    }
                    AppCheckboxEntry(
                        checked = selected,
                        onCheckedChange = { state.toggleCompareEntry(app) },
                    )
                }
            }
        }
        if (candidateCount > 20) {
            itemEntry(key = "picker-expand", contentType = "picker-expand") {
                AppTextButtonEntry(
                    onClick = {
                        pickerExpanded = !pickerExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        if (pickerExpanded) {
                            "收起，只看前二十个"
                        } else {
                            "展开全部 ${candidateCount} 个"
                        },
                    )
                    AppIconEntry(
                        if (pickerExpanded) {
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

/** One compare row; winner -1 = left, 1 = right, 0 = no call. */
@Immutable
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
        val info = state.installedEntry(app) ?: return "没装"
        return if (hasUpdateDirect(app, info)) {
            "已装 ${info.versionName ?: ""}，有新版"
        } else {
            "已装 ${info.versionName ?: ""}，是最新"
        }
    }
    // Perf (v6.58.0): filter + map + two concatenations
    // built four lists; build the rows directly in one
    // pass. Same rows, same order.
    val compared = compareAppsDirect(a, b)
    val rows = arrayListDirect<CompareRow>(compared.rows.sizeDirect() + 2)
    rows.addDirect(compareRowEntry("一句话介绍", a.intro, b.intro))
    for (row in compared.rows) {
        if (row.key == "name") continue
        rows.addDirect(
            compareRowEntry(
                label = row.label,
                left = row.left,
                right = row.right,
                winner = -row.better,
            ),
        )
    }
    rows.addDirect(
        compareRowEntry("你手机里", installedText(a), installedText(b)),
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
    val rows = rememberEntry(a, b, state.installedTick) {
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
    AppPageList {
        itemEntry(key = "compare-head", contentType = "compare-head") {
            AppFillRowSpaced10 {
                CompareHeadCard(
                    state, a, onApp,
                    modifier = sharedWeightEntry(1f),
                )
                CompareHeadCard(
                    state, b, onApp,
                    modifier = sharedWeightEntry(1f),
                )
            }
        }
        itemEntry(key = "compare-verdict", contentType = "compare-verdict") {
            AppCardEntry(
                modifier = SharedFillMaxWidth,
                shape = appExtraLargeShapeEntry(),
                containerColor = appSecondaryContainerColorEntry(),
            ) {
                AppColumnPadding18 {
                    AppTitleBoldTextEntry(
                        "小结",
                    )
                    SpacerH4Entry()
                    AppBodyTextEntry(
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
                    )
                }
            }
        }
        itemEntry(key = "compare-table", contentType = "compare-table") {
            GroupCard {
                AppColumnPaddingVertical6 {
                    for (index in rows.indicesDirect()) {
                        CompareRowView(rows[index])
                        if (index < rows.lastIndexDirect()) {
                            SpacerH2Entry()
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
            itemEntry(key = "compare-permissions", contentType = "compare-permissions") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            "权限差在哪",
                        )
                        SpacerH6Entry()
                        fun plainNames(raw: List<String>): String =
                            // Perf (v10.32.0): the three
                            // permission lines are cached
                            // with the diff; same text.
                            comparePlainNamesCached(raw)
                        AppBodyTextEntry(
                            "两边都要的：" +
                                plainNames(
                                    comparison.commonPermissions,
                                ),
                            color = appOnSurfaceVariantColorEntry(),
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "只有 ${a.name} 要的：" +
                                plainNames(
                                    comparison.onlyLeftPermissions,
                                ),
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "只有 ${b.name} 要的：" +
                                plainNames(
                                    comparison.onlyRightPermissions,
                                ),
                        )
                    }
                }
            }
        }
        itemEntry(key = "compare-export", contentType = "compare-export") {
            CompareExportCard(state, a, b)
        }
        itemEntry(key = "compare-actions", contentType = "compare-actions") {
            AppFillRowSpaced10 {
                AppOutlinedButtonEntry(
                    onClick = { state.clearCompareEntry() },
                    modifier = sharedWeightEntry(1f),
                ) { AppPlainTextEntry("清空重选") }
                AppTextButtonEntry(
                    onClick = {
                        // Swap sides: re-pick in reverse order.
                        state.toggleCompareEntry(a)
                        state.toggleCompareEntry(a)
                    },
                    modifier = sharedWeightEntry(1f),
                ) { AppPlainTextEntry("左右互换") }
            }
            SpacerH24Entry()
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
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var note by rememberNullState<String>()
    var includeInstalled by rememberSaveableFalseStateEntry()
    var pendingSave by rememberEmptyStringStateEntry()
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
                    java.io.OutputStreamWriter(out, SharedUtf8)
                        .use { writer -> writer.writeDirect(pendingSave) }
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
            installedLeft = state.installedEntry(a),
            installedRight = state.installedEntry(b),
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
        AppColumnPadding18 {
            AppTitleBoldTextEntry(
                "导出对比",
            )
            SpacerH4Entry()
            AppBodyTextEntry(
                "把这张对比表发给朋友、复制成文本，" +
                    "或存成 Markdown / JSON 文件慢慢看。",
                color = appOnSurfaceVariantColorEntry(),
            )
            SpacerH8Entry()
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .toggleableEntry(
                        value = includeInstalled,
                        role = SharedRoleSwitch,
                    ) { includeInstalled = it }
                    .thenDirect(SharedPaddingVertical6),
            ) {
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppLargeTextEntry(
                        "带上我手机里的版本",
                    )
                    AppBodyTextEntry(
                        "默认不带，免得把你装了什么发给别人。",
                        color = appOnSurfaceVariantColorEntry(),
                    )
                }
                SpacerW12Entry()
                AppSwitchEntry(
                    checked = includeInstalled,
                    onCheckedChange = null,
                )
            }
            SpacerH8Entry()
            AppFillRowSpaced10 {
                AppButtonEntry(
                    onClick = {
                        context.safeStartActivityEntry(
                            createChooserDirect(
                                sendIntentEntry().applyDirect {
                                    type = "text/plain"
                                    putExtra(
                                        SharedIntentExtraSubject,
                                        "应用对比：${a.name} vs ${b.name}",
                                    )
                                    putExtra(
                                        SharedIntentExtraText,
                                        shareText(),
                                    )
                                },
                                "分享对比表",
                            ),
                        )
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconShare,
                        modifier = SharedSize18,
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("分享")
                }
                AppOutlinedButtonEntry(
                    onClick = {
                        note = if (tryCopyTextEntry(
                                clipboard, shareText(),
                            )
                        ) {
                            "对比表已复制，粘贴到聊天或笔记里就行。"
                        } else {
                            "复制失败，文本太长或剪贴板忙，改用分享。"
                        }
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconContentCopy,
                        modifier = SharedSize18,
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("复制")
                }
            }
            SpacerH10Entry()
            AppFillRowSpaced10 {
                AppOutlinedButtonEntry(
                    onClick = {
                        pendingSave =
                            com.tuxunopen.android.data
                                .AppCompareExport.markdown(
                                    a, b,
                                    installedLeft =
                                        state.installedEntry(a),
                                    installedRight =
                                        state.installedEntry(b),
                                    includeInstalled =
                                        includeInstalled,
                                )
                        saveLauncher.launch(fileName(".md"))
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconSave,
                        modifier = SharedSize18,
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("存 Markdown")
                }
                AppOutlinedButtonEntry(
                    onClick = {
                        pendingSave =
                            com.tuxunopen.android.data
                                .AppCompareExport.json(
                                    a, b,
                                    installedLeft =
                                        state.installedEntry(a),
                                    installedRight =
                                        state.installedEntry(b),
                                    includeInstalled =
                                        includeInstalled,
                                )
                        saveLauncher.launch(fileName(".json"))
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconSave,
                        modifier = SharedSize18,
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("存 JSON")
                }
            }
            if (note != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    note.orEmptyDirect(),
                    color = appPrimaryColorEntry(),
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
    AppCardEntry(
        modifier = modifier,
        shape = appExtraLargeShapeEntry(),
        containerColor = appPrimaryContainerColorEntry(),
    ) {
        AppColumnCenteredEntry(modifier = SharedPadding16) {
            AppIconEntry(app, size = 64)
            SpacerH10Entry()
            AppTitleBoldTextEntry(
                app.name,
                textAlign = SharedTextAlignCenter,
                color = appOnPrimaryContainerColorEntry(),
                modifier = Modifier.clickableEntry(role = SharedRoleButton) {
                    onApp(app)
                },
            )
            AppSmallTextEntry(
                app.author,
                textAlign = SharedTextAlignCenter,
                color = appOnPrimaryContainerColorEntry(),
                maxLines = 2,
                overflow = SharedOverflowEllipsis,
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
            AppTextButtonEntry( onClick = { state.toggleCompareEntry(app) }) {
                AppPlainTextEntry("换掉这个")
            }
        }
    }
}

@Composable
private fun CompareRowView(row: CompareRow) {
    AppCenterRowEntry(
        modifier = SharedFillMaxWidthPaddingH14V10,
    ) {
        CompareCell(
            text = row.left,
            winner = row.winner == -1,
            modifier = sharedWeightEntry(1f),
        )
        AppTextEntry(
            row.label,
            style = sharedTextStyleEntry(6, SharedFontWeightBold),
            textAlign = SharedTextAlignCenter,
            color = appOnSurfaceVariantColorEntry(),
            modifier = SharedWidthIn64To96PaddingHorizontal4,
        )
        CompareCell(
            text = row.right,
            winner = row.winner == 1,
            modifier = sharedWeightEntry(1f),
        )
    }
}

@Composable
private fun CompareCell(
    text: String,
    winner: Boolean,
    modifier: Modifier = Modifier,
) {
    AppCenterRowEntry(
        modifier = modifier,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (winner) {
            AppDescribedIconEntry(
                IconCheckCircle,
                contentDescription = "这一项占优",
                tint = appPrimaryColorEntry(),
                modifier = SharedSize16,
            )
            SpacerW4Entry()
        }
        AppBodyTextEntry(
            text,
            fontWeight = if (winner) {
                SharedFontWeightBold
            } else {
                SharedFontWeightNormal
            },
            color = if (winner) {
                appPrimaryColorEntry()
            } else {
                appOnSurfaceColorEntry()
            },
            textAlign = SharedTextAlignCenter,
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
    val picked = rememberEntry(state.apps, state.compareIds) {
        // Perf (v10.32.0): screen and tray share one
        // re-entry cache; same picks, same order.
        comparePickedCachedEntry(state)
    }
    if (picked.isEmptyDirect()) return
    CardEntry(
        modifier = SharedFillMaxWidthPaddingH16V10,
        shape = appExtraLargeShapeEntry(),
        colors = appCardColorsEntry(appInverseSurfaceColor(), appInverseOnSurfaceColor()), elevation = appCardElevationEntry(),
    ) {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidthPaddingH16V10,
        ) {
            AppIconEntry(
                IconCompareArrows,
            )
            SpacerW10Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleSmallBoldTextEntry(// Perf (v6.66.0): joinToString
                    // lambda pass; build directly.
                    "对比：" + buildStringDirect {
                        var first = true
                        for (app in picked) {
                            if (!first) appendDirect(" vs ")
                            first = false
                            appendDirect(app.name)
                        }
                    }, maxLines = 2, overflow = SharedOverflowEllipsis)
                AppSmallTextEntry(
                    if (picked.sizeDirect() < 2) {
                        "再选一个就能并排比"
                    } else {
                        "选好了，点右边看对比表"
                    },
                )
            }
            AppTextButtonEntry( onClick = { state.clearCompareEntry() }) {
                AppPlainTextEntry("清空")
            }
            AppButtonEntry(
                onClick = onOpen,
            ) {
                AppPlainTextEntry(if (picked.sizeDirect() < 2) "去选" else "开始对比")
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
    val byId = state.appsByIdEntry()
    val out = arrayListDirect<CatalogApp>(2)
    for (id in state.compareIds) {
        val app = byId[id]
        if (app != null) out.addDirect(app)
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
    val built = compareAppsDirect(a, b)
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
    val sb = stringBuilderDirect(raw.sizeDirect() * 8 + 16)
    for (group in groupPermissionsEntry(raw)) {
        for (name in group.items) {
            if (sb.isNotEmptyDirect()) {
                sb.appendDirect("、")
            }
            sb.appendDirect(name)
        }
    }
    val built = sb.toStringDirect().ifBlankDirect { "无" }
    plainRawSource = raw
    plainCache = built
    return built
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private fun compareRowDirect(
    label: String,
    left: String,
    right: String,
    winner: Int = 0,
): CompareRow = CompareRow(label = label, left = left, right = right, winner = winner)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private fun comparePickedCachedEntry(
    state: StoreState,
): List<CatalogApp> =
    comparePickedCached(state = state)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private fun compareRowEntry(
    label: String,
    left: String,
    right: String,
    winner: Int = 0,
): CompareRow =
    compareRowDirect(label = label, left = left, right = right, winner = winner)
