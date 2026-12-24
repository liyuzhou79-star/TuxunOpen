@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.AppCompareExport
import com.tuxunopen.android.data.AppComparison
import java.io.OutputStreamWriter

import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.compareAppsEntry

import com.tuxunopen.android.data.formatStarsEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.writeEntry
import com.tuxunopen.android.data.SharedDownloadIdle

import com.tuxunopen.android.data.lastIndexEntry

import com.tuxunopen.android.data.arrayListEntry

import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedUtf8
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.appendEntry

import com.tuxunopen.android.data.toStringEntry
import androidx.compose.runtime.Immutable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.compareApps
import com.tuxunopen.android.data.replaceCompareUnsafeEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.trimCharsEntry
import com.tuxunopen.android.data.orEmptyEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.compareQuickPickHeadText
import com.tuxunopen.android.data.compareWinNamesText
import com.tuxunopen.android.data.compareFavoriteButtonText
import com.tuxunopen.android.data.compareHistoryButtonText
import com.tuxunopen.android.data.compareHistorySaveFeedbackText
import com.tuxunopen.android.data.compareHistoryHeadText
import com.tuxunopen.android.data.compareHistoryCapText
import com.tuxunopen.android.data.compareHistoryRowText
import com.tuxunopen.android.data.compareHistoryMetaText
import com.tuxunopen.android.data.compareHistoryRemoveButtonText
import com.tuxunopen.android.data.compareHistoryRemoveFeedbackText
import com.tuxunopen.android.data.compareHistoryMissingFeedbackText
import com.tuxunopen.android.data.compareQuickPickMetaText
import com.tuxunopen.android.data.compareQuickPickExpandText
import com.tuxunopen.android.data.hashSetEntry

/**
 * Two-app compare (v1.2.0). Selection comes from the compare
 * button on any list row or the detail page, or from the picker
 * here when fewer than two are picked. The table only compares
 * catalog facts (quality score is record completeness, stars are
 * GitHub stars) and says so; it never claims one app is "better
 * to use" than the other.
 */
@Composable
internal fun CompareScreen(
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
                        contentDescription = "返回"
                    )
                }
            },
            windowInsets = appTopAppBarWindowInsetsEntry()
        )
        if (picked.sizeEntry() < 2) {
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

private inline fun compareCandidatesCached(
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
        if (q.isEmptyEntry()) {
            if (expanded) {
                apps to apps.sizeEntry()
            } else {
                val out = arrayListEntry<CatalogApp>(20)
                for (app in apps) {
                    if (out.sizeEntry() >= 20) break
                    out.addEntry(app)
                }
                out to apps.sizeEntry()
            }
        } else {
            // Collapsed, only the first 20 show:
            // count every match, store the shown
            // head; expanding stores them all.
            val out = arrayListEntry<CatalogApp>(
                if (expanded) 256 else 20
            )
            var total = 0
            for (app in apps) {
                if (app.name.containsEntry(
                        q, ignoreCase = true,
                    ) ||
                    app.author.containsEntry(
                        q, ignoreCase = true,
                    ) ||
                    app.category.containsEntry(q) ||
                    app.intro.containsEntry(q)
                ) {
                    total++
                    if (expanded || out.sizeEntry() < 20) {
                        out.addEntry(app)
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
    // compare-quick-expand (v10.502.0):
    // shortcut list expands past the
    // first ten; survives searching
    // and returning from the table.
    var quickExpanded by rememberSaveableFalseStateEntry()
    // compare-history (v10.465.0):
    // remove/missing feedback stays
    // above the saved list, so
    // removing the last pair does
    // not lose the message.
    var historyFeedback by
        rememberNullState<String>()
    val historyById = rememberEntry(state.apps) {
        state.appsByIdEntry()
    }
    val q = query.trimEntry()
    // Perf (v10.17.0): file-local candidate cache;
    // re-entering the picker rescanned the whole
    // catalog for the same query. Same candidates,
    // same order, same total.
    val candidatePair = rememberEntry(
        state.apps, q, pickerExpanded,
    ) {
        compareCandidatesCached(
            state.apps, q, pickerExpanded
        )
    }
    val candidates = candidatePair.firstEntry()
    val candidateCount = candidatePair.secondEntry()
    // compare-quick-pick (v10.350.0):
    // favorites first (catalog order),
    // then recently viewed (view order),
    // deduped, picked excluded; first
    // ten shown until expanded, total
    // counted from the same list.
    // compare-quick-expand (v10.502.0):
    // expanded stores them all, and
    // favorites/recently-viewed ids no
    // longer in the catalog are counted
    // (deduped union, picked excluded)
    // so the header can state them.
    val quickPickPair = rememberEntry(
        state.apps, state.favorites,
        state.recentlyViewed, state.compareIds,
        quickExpanded,
    ) {
        val byId = state.appsByIdEntry()
        val out =
            arrayListEntry<Pair<CatalogApp, Int>>(10)
        val seen = hashSetEntry<String>(
            (state.favorites.sizeEntry() +
                state.recentlyViewed.sizeEntry()) * 2
        )
        var total = 0
        for (app in state.apps) {
            if (app.id in state.favorites &&
                app.id !in state.compareIds &&
                seen.addEntry(app.id)
            ) {
                total++
                if (quickExpanded ||
                    out.sizeEntry() < 10
                ) {
                    out.addEntry(app to 0)
                }
            }
        }
        for (id in state.recentlyViewed) {
            if (id in state.compareIds) continue
            if (!seen.addEntry(id)) continue
            val app = byId[id] ?: continue
            total++
            if (quickExpanded ||
                out.sizeEntry() < 10
            ) {
                out.addEntry(app to 1)
            }
        }
        var missing = 0
        val missingSeen = hashSetEntry<String>(
            (state.favorites.sizeEntry() +
                state.recentlyViewed.sizeEntry()) * 2
        )
        for (id in state.favorites) {
            if (id !in state.compareIds &&
                id !in byId &&
                missingSeen.addEntry(id)
            ) {
                missing++
            }
        }
        for (id in state.recentlyViewed) {
            if (id !in state.compareIds &&
                id !in byId &&
                missingSeen.addEntry(id)
            ) {
                missing++
            }
        }
        Triple(out, total, missing)
    }
    AppPageList {
        itemEntry(key = "picker-head", contentType = "picker-head") {
            Column {
                AppHeadlineBoldTextEntry(
                    if (picked.isEmptyEntry()) {
                        "选两个 App 并排比一比"
                    } else {
                        "已选「${picked[0].name}」，再选一个"
                    }
                )
                if (picked.isNotEmptyEntry()) {
                    SpacerH8Entry()
                    AppRowSpaced8 {
                        for (app in picked) {
                            AppAssistChipEntry(
                                onClick = { state.toggleCompareEntry(app) },
                                label = {
                                    AppTextEntry(
                                        app.name,
                                        maxLines = 1,
                                        overflow = SharedOverflowEllipsis
                                    )
                                },
                                trailingIcon = {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription =
                                            "移出 ${app.name}",
                                        modifier = SharedSize16
                                    )
                                }
                            )
                        }
                    }
                }
                SpacerH12Entry()
                AppOutlinedTextFieldEntry(
                    value = query,
                    // Query cap (v9.8.0): 100 chars,
                    // same as the main search field.
                    onValueChange = { query = it.takeEntry(100) },
                    modifier = SharedFillMaxWidth,
                    singleLine = true,
                    label = { AppPlainTextEntry("搜 App 名、作者或分类") },
                    leadingIcon = {
                        AppIconEntry(IconSearch)
                    }
                )
            }
        }
        if (q.isEmptyEntry() &&
            historyFeedback != null
        ) {
            itemEntry(
                key = "picker-history-feedback",
                contentType = "picker-history-feedback",
            ) {
                AppBodySemiBoldTextEntry(
                    historyFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
        }
        if (q.isEmptyEntry() &&
            state.compareHistory.isNotEmptyEntry()
        ) {
            itemEntry(
                key = "picker-history-head",
                contentType = "picker-history-head",
            ) {
                Column {
                    AppBodySemiBoldTextEntry(
                        compareHistoryHeadText(
                            state.compareHistory
                                .sizeEntry(),
                            picked.isNotEmptyEntry(),
                        )
                    )
                    // compare-history-cap
                    // (v10.515.0): the cap is
                    // stated under the head,
                    // not only in the save
                    // feedback after the
                    // oldest pair is gone.
                    AppBodyTextEntry(
                        compareHistoryCapText(),
                        color =
                            appOnSurfaceVariantColorEntry()
                    )
                }
            }
            itemsEntry(
                state.compareHistory,
                key = {
                    "history-" + it[0] + "|" + it[1]
                },
                contentType = { "history" },
            ) { entry ->
                val liveA = historyById[entry[0]]
                val liveB = historyById[entry[1]]
                val shownNameA =
                    liveA?.name ?: entry[2]
                val shownNameB =
                    liveB?.name ?: entry[3]
                AppCardEntry(
                    onClick = {
                        if (liveA != null &&
                            liveB != null
                        ) {
                            state
                                .restoreCompareHistoryPair(
                                    entry[0],
                                    entry[1],
                                )
                        } else {
                            historyFeedback =
                                compareHistoryMissingFeedbackText(
                                    shownNameA,
                                    shownNameB,
                                )
                            hapticsTickEntry()
                        }
                    },
                    modifier = sharedFillAnimateItem(),
                    shape = appLargeShapeEntry(),
                    containerColor =
                        appSurfaceContainerLowColorEntry(),
                ) {
                    AppCenterRowEntry(
                        modifier =
                            SharedFillMaxWidthPadding14,
                    ) {
                        AppColumnEntry(
                            modifier =
                                sharedWeightEntry(1f)
                        ) {
                            AppTitleSemiBoldTextEntry(
                                compareHistoryRowText(
                                    shownNameA,
                                    shownNameB,
                                )
                            )
                            AppBodyTextEntry(
                                compareHistoryMetaText(
                                    liveA?.category
                                        ?: "",
                                    liveB?.category
                                        ?: "",
                                    liveA == null,
                                    liveB == null,
                                ),
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                        }
                        AppTextButtonEntry(
                            onClick = {
                                state
                                    .removeCompareHistoryPair(
                                        entry[0],
                                        entry[1],
                                    )
                                historyFeedback =
                                    compareHistoryRemoveFeedbackText(
                                        shownNameA,
                                        shownNameB,
                                        state.compareHistory
                                            .sizeEntry(),
                                    )
                            },
                        ) {
                            AppPlainTextEntry(
                                compareHistoryRemoveButtonText()
                            )
                        }
                    }
                }
            }
        }
        if (q.isEmptyEntry() &&
            state.apps.isNotEmptyEntry() &&
            (quickPickPair.secondEntry() > 0 ||
                quickPickPair.third > 0)
        ) {
            itemEntry(
                key = "picker-quick-head",
                contentType = "picker-quick-head",
            ) {
                AppBodySemiBoldTextEntry(
                    compareQuickPickHeadText(
                        quickPickPair.secondEntry(),
                        quickPickPair.firstEntry()
                            .sizeEntry(),
                        quickPickPair.third,
                    )
                )
            }
            itemsEntry(
                quickPickPair.firstEntry(),
                key = {
                    "quick-${it.firstEntry().listKey}"
                },
                contentType = { "pick" },
            ) { pair ->
                val app = pair.firstEntry()
                AppCardEntry(
                    onClick = {
                        state.toggleCompareEntry(app)
                    },
                    modifier = sharedFillAnimateItem(),
                    shape = appLargeShapeEntry(),
                    containerColor =
                        appSurfaceContainerLowColorEntry(),
                ) {
                    AppCenterRowEntry(
                        modifier =
                            SharedFillMaxWidthPadding14,
                    ) {
                        AppIconEntry(app)
                        SpacerW14Entry()
                        AppColumnEntry(
                            modifier =
                                sharedWeightEntry(1f)
                        ) {
                            AppTitleSemiBoldTextEntry(
                                app.name,
                                maxLines = 2,
                                overflow =
                                    SharedOverflowEllipsis
                            )
                            if (app.intro
                                    .isNotBlankEntry()
                            ) {
                                AppBodyTextEntry(
                                    app.intro,
                                    color =
                                        appOnSurfaceVariantColorEntry(),
                                    maxLines = 2,
                                    overflow =
                                        SharedOverflowEllipsis
                                )
                            }
                            AppTextEntry(
                                compareQuickPickMetaText(
                                    app.category,
                                    formatSizeEntry(
                                        app.apkSize
                                    ),
                                    app.stars?.letEntry {
                                        formatStarsEntry(it)
                                    } ?: "",
                                    pair.secondEntry(),
                                ),
                                style =
                                    appLabelMediumStyleEntry(),
                                color =
                                    appOnSurfaceVariantColorEntry(),
                                maxLines = 1,
                                overflow =
                                    SharedOverflowEllipsis
                            )
                        }
                        AppCheckboxEntry(
                            checked = false,
                            onCheckedChange = {
                                state.toggleCompareEntry(
                                    app
                                )
                            }
                        )
                    }
                }
            }
        }
        if (q.isEmptyEntry() &&
            quickPickPair.secondEntry() > 10
        ) {
            itemEntry(
                key = "picker-quick-expand",
                contentType = "picker-quick-expand",
            ) {
                AppTextButtonEntry(
                    onClick = {
                        quickExpanded = !quickExpanded
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        compareQuickPickExpandText(
                            quickPickPair.secondEntry(),
                            quickExpanded,
                        )
                    )
                    AppIconEntry(
                        if (quickExpanded) {
                            IconExpandLess
                        } else {
                            IconExpandMore
                        }
                    )
                }
            }
        }
        if (candidates.isEmptyEntry()) {
            itemEntry(key = "picker-empty", contentType = "picker-empty") {
                EmptyStateEntry(
                    icon = IconCompareArrows,
                    title = "没搜到",
                    subtitle = "换个词试试，或者清空搜索看全部。",
                    actionLabel = "清空搜索",
                    onAction = { query = "" }
                )
            }
        }
        itemsEntry(
            candidates,
            key = { "pick-${it.listKey}" },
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
                            overflow = SharedOverflowEllipsis
                        )
                        if (app.intro.isNotBlankEntry()) {
                            AppBodyTextEntry(
                                app.intro,
                                color = appOnSurfaceVariantColorEntry(),
                                maxLines = 2,
                                overflow = SharedOverflowEllipsis
                            )
                        }
                        AppTextEntry(
                            "${app.category} · ${formatSizeEntry(app.apkSize)}" +
                                (app.stars?.letEntry {
                                    " · ★ ${formatStarsEntry(it)}"
                                } ?: ""),
                            style = appLabelMediumStyleEntry(),
                            color = appOnSurfaceVariantColorEntry(),
                            maxLines = 1,
                            overflow = SharedOverflowEllipsis
                        )
                    }
                    AppCheckboxEntry(
                        checked = selected,
                        onCheckedChange = { state.toggleCompareEntry(app) }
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
                            "展开全部 $candidateCount 个"
                        }
                    )
                    AppIconEntry(
                        if (pickerExpanded) {
                            IconExpandLess
                        } else {
                            IconExpandMore
                        }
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
    val winner: Int = 0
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
        return if (hasUpdateEntry(app, info)) {
            "已装 ${info.versionName ?: ""}，有新版"
        } else {
            "已装 ${info.versionName ?: ""}，是最新"
        }
    }
    // Perf (v6.58.0): filter + map + two concatenations
    // built four lists; build the rows directly in one
    // pass. Same rows, same order.
    val compared = compareAppsEntry(a, b)
    val rows = arrayListEntry<CompareRow>(compared.rows.sizeEntry() + 2)
    rows.addEntry(compareRowEntry("一句话介绍", a.intro, b.intro))
    for (row in compared.rows) {
        if (row.key == "name") continue
        rows.addEntry(
            compareRowEntry(
                label = row.label,
                left = row.left,
                right = row.right,
                winner = -row.better,
            )
        )
    }
    rows.addEntry(
        compareRowEntry("你手机里", installedText(a), installedText(b))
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
    // compare-win-names (v10.431.0):
    // winning row labels collected in
    // the same pass as the win counts,
    // so names and numbers cannot
    // disagree; table order kept.
    val leftWinLabels =
        arrayListEntry<String>(rows.sizeEntry())
    val rightWinLabels =
        arrayListEntry<String>(rows.sizeEntry())
    for (row in rows) {
        if (row.winner == -1) {
            leftWins++
            leftWinLabels.addEntry(row.label)
        } else if (row.winner == 1) {
            rightWins++
            rightWinLabels.addEntry(row.label)
        }
    }
    // compare-diff-only (v10.298.0): the switch hides
    // rows whose two sides read the same; the count
    // and the shown list come from the same rows.
    var diffOnly by rememberSaveableFalseStateEntry()
    // compare-history (v10.465.0):
    // save feedback under the save
    // button in the actions area.
    var historyFeedback by
        rememberNullState<String>()
    var historySaved = false
    for (entry in state.compareHistory) {
        if (entry.sizeEntry() >= 2 &&
            entry[0] == a.id &&
            entry[1] == b.id
        ) {
            historySaved = true
            break
        }
    }
    var diffCount = 0
    for (row in rows) {
        if (row.left != row.right) diffCount++
    }
    val shownRows: List<CompareRow> = if (diffOnly) {
        val out = arrayListEntry<CompareRow>(diffCount)
        for (row in rows) {
            if (row.left != row.right) out.addEntry(row)
        }
        out
    } else {
        rows
    }
    AppPageList {
        itemEntry(key = "compare-head", contentType = "compare-head") {
            AppFillRowSpaced10 {
                CompareHeadCard(
                    state, a, onApp,
                    modifier = sharedWeightEntry(1f)
                )
                CompareHeadCard(
                    state, b, onApp,
                    modifier = sharedWeightEntry(1f)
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
                        "小结"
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
                        }
                    )
                    SpacerH4Entry()
                    AppBodyTextEntry(
                        compareWinNamesText(
                            a.name,
                            leftWinLabels,
                            b.name,
                            rightWinLabels,
                            rows.sizeEntry() -
                                leftWins - rightWins,
                        ),
                        color =
                            appOnSurfaceVariantColorEntry()
                    )
                }
            }
        }
        itemEntry(key = "compare-table", contentType = "compare-table") {
            GroupCard {
                AppColumnPaddingVertical6 {
                    // compare-diff-only (v10.298.0)
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidthPaddingH14V10
                            .toggleableEntry(
                                value = diffOnly,
                                role = SharedRoleSwitch,
                            ) {
                                diffOnly = it
                                hapticsTickEntry()
                            },
                    ) {
                        AppColumnEntry(
                            modifier = sharedWeightEntry(1f)
                        ) {
                            AppLargeTextEntry(
                                "只看不一样的"
                            )
                            AppBodyTextEntry(
                                "不一样的有 " + diffCount +
                                    " 项，共 " +
                                    rows.sizeEntry() + " 项",
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerW12Entry()
                        AppSwitchEntry(
                            checked = diffOnly,
                            onCheckedChange = null
                        )
                    }
                    if (shownRows.isEmptyEntry()) {
                        AppBodyTextEntry(
                            "两边每一项都一样，没有不一样的。" +
                                "关掉上面开关看全部。",
                            color =
                                appOnSurfaceVariantColorEntry(),
                            modifier =
                                SharedFillMaxWidthPaddingH14V10
                        )
                    }
                    for (index in shownRows.indicesEntry()) {
                        CompareRowView(shownRows[index])
                        if (index < shownRows.lastIndexEntry()) {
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
        if (comparison.onlyLeftPermissions.isNotEmptyEntry() ||
            comparison.onlyRightPermissions.isNotEmptyEntry()
        ) {
            itemEntry(key = "compare-permissions", contentType = "compare-permissions") {
                GroupCard {
                    AppColumnPadding18 {
                        AppTitleBoldTextEntry(
                            "权限差在哪"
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
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "只有 ${a.name} 要的：" +
                                plainNames(
                                    comparison.onlyLeftPermissions,
                                )
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "只有 ${b.name} 要的：" +
                                plainNames(
                                    comparison.onlyRightPermissions,
                                )
                        )
                    }
                }
            }
        }
        itemEntry(key = "compare-export", contentType = "compare-export") {
            CompareExportCard(state, a, b)
        }
        itemEntry(key = "compare-actions", contentType = "compare-actions") {
            // compare-history (v10.465.0):
            // remember this pair for a
            // one-tap revisit from the
            // picker; an already saved
            // pair says so and cannot be
            // saved twice.
            AppOutlinedButtonEntry(
                onClick = {
                    val dropped =
                        state.saveCompareHistoryPair(
                            a, b,
                        )
                    historyFeedback =
                        compareHistorySaveFeedbackText(
                            a.name,
                            b.name,
                            dropped,
                            state.compareHistory
                                .sizeEntry(),
                        )
                },
                modifier = SharedFillMaxWidth,
                enabled = !historySaved,
                borderEnabled = !historySaved,
            ) {
                AppPlainTextEntry(
                    compareHistoryButtonText(
                        historySaved
                    )
                )
            }
            if (historyFeedback != null) {
                SpacerH8Entry()
                AppBodySemiBoldTextEntry(
                    historyFeedback ?: "",
                    color = appPrimaryColorEntry()
                )
            }
            SpacerH10Entry()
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
                    OutputStreamWriter(out, SharedUtf8)
                        .use { writer -> writer.writeEntry(pendingSave) }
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
        AppCompareExport.shareText(
            a, b,
            installedLeft = state.installedEntry(a),
            installedRight = state.installedEntry(b),
            includeInstalled = includeInstalled
        )
    fun fileName(ext: String): String {
        val safe = { name: String ->
            // Name cap (v10.30.0): two long
            // catalog names could push the
            // export file name past filesystem
            // limits and fail the save. Real
            // names sit far below 60 chars.
            name.replaceCompareUnsafeEntry()
                .trimCharsEntry('-')
                .takeEntry(60)
                .trimCharsEntry('-')
                .ifBlankDirect { "app" }
        }
        return "对比-${safe(a.name)}" + "-vs-${safe(b.name)}" + ext
    }
    GroupCard {
        AppColumnPadding18 {
            AppTitleBoldTextEntry(
                "导出对比"
            )
            SpacerH4Entry()
            AppBodyTextEntry(
                "把这张对比表发给朋友、复制成文本，" +
                    "或存成 Markdown / JSON 文件慢慢看。",
                color = appOnSurfaceVariantColorEntry()
            )
            SpacerH8Entry()
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .toggleableEntry(
                        value = includeInstalled,
                        role = SharedRoleSwitch,
                    ) { includeInstalled = it }
                    .thenEntry(SharedPaddingVertical6),
            ) {
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppLargeTextEntry(
                        "带上我手机里的版本"
                    )
                    AppBodyTextEntry(
                        "默认不带，免得把你装了什么发给别人。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
                SpacerW12Entry()
                AppSwitchEntry(
                    checked = includeInstalled,
                    onCheckedChange = null
                )
            }
            SpacerH8Entry()
            AppFillRowSpaced10 {
                AppButtonEntry(
                    onClick = {
                        context.safeStartActivityEntry(
                            createChooserEntry(
                                sendIntentEntry().applyEntry {
                                    type = "text/plain"
                                    putExtra(
                                        SharedIntentExtraSubject,
                                        "应用对比：${a.name} vs ${b.name}"
                                    )
                                    putExtra(
                                        SharedIntentExtraText,
                                        shareText()
                                    )
                                },
                                "分享对比表",
                            )
                        )
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconShare,
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("分享")
                }
                AppOutlinedButtonEntry(
                    onClick = {
                        note = if (tryCopyTextEntry(
                                clipboard, shareText()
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
                        modifier = SharedSize18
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
                                        includeInstalled
                                )
                        saveLauncher.launch(fileName(".md"))
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconSave,
                        modifier = SharedSize18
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
                                        includeInstalled
                                )
                        saveLauncher.launch(fileName(".json"))
                    },
                    modifier = sharedWeightEntry(1f),
                ) {
                    AppIconEntry(
                        IconSave,
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("存 JSON")
                }
            }
            if (note != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    note.orEmptyEntry(),
                    color = appPrimaryColorEntry()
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
                }
            )
            AppSmallTextEntry(
                app.author,
                textAlign = SharedTextAlignCenter,
                color = appOnPrimaryContainerColorEntry(),
                maxLines = 2,
                overflow = SharedOverflowEllipsis
            )
            SpacerH12Entry()
            InstallButtonEntry(
                app,
                installed = state.installedEntry(app),
                download = state.downloads[app.id]
                    ?: SharedDownloadIdle,
                onDownload = { state.downloadEntry(app) },
                onInstall = { state.installEntry(app) },
                onOpen = { state.openEntry(app) },
                onCancel = { state.cancelDownloadEntry(app) },
                modifier = SharedFillMaxWidth
            )
            // compare-head-favorite
            // (v10.434.0): favorite the
            // winner right on the head
            // card instead of detouring
            // into the detail page; same
            // toggleFavorite switch as
            // detail and lists, label and
            // heart follow the real
            // favorites set.
            SpacerH8Entry()
            AppOutlinedButtonEntry(
                modifier = SharedFillMaxWidth,
                onClick = {
                    state.toggleFavoriteEntry(app)
                },
            ) {
                AppIconEntry(
                    if (app.id in state.favorites) {
                        IconFavorite
                    } else {
                        IconFavoriteBorder
                    }
                )
                SpacerW6Entry()
                AppPlainTextEntry(
                    compareFavoriteButtonText(
                        app.id in state.favorites
                    )
                )
            }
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
            modifier = sharedWeightEntry(1f)
        )
        AppTextEntry(
            row.label,
            style = sharedTextStyleEntry(6, SharedFontWeightBold),
            textAlign = SharedTextAlignCenter,
            color = appOnSurfaceVariantColorEntry(),
            modifier = SharedWidthIn64To96PaddingHorizontal4
        )
        CompareCell(
            text = row.right,
            winner = row.winner == 1,
            modifier = sharedWeightEntry(1f)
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
        modifier,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (winner) {
            AppDescribedIconEntry(
                IconCheckCircle,
                contentDescription = "这一项占优",
                tint = appPrimaryColorEntry(),
                modifier = SharedSize16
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
            textAlign = SharedTextAlignCenter
        )
    }
}

/**
 * Floating compare tray (v1.2.0): shows the current picks over
 * any tab/detail so selecting from a list has visible feedback
 * and a one-tap way into the table. Rendered by MainActivity.
 */
@Composable
internal fun CompareTray(state: StoreState, onOpen: () -> Unit) {
    // Perf (v10.13.0): same central-index lookup as
    // the compare page; the tray recomposes over
    // every tab, so it must not rescan the catalog
    // per pick. Same picks, same order.
    val picked = rememberEntry(state.apps, state.compareIds) {
        // Perf (v10.32.0): screen and tray share one
        // re-entry cache; same picks, same order.
        comparePickedCachedEntry(state)
    }
    if (picked.isEmptyEntry()) return
    CardEntry(
        modifier = SharedFillMaxWidthPaddingH16V10,
        shape = appExtraLargeShapeEntry(),
        colors = appCardColorsEntry(appInverseSurfaceColor(), appInverseOnSurfaceColor()), elevation = appCardElevationEntry(),
    ) {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidthPaddingH16V10,
        ) {
            AppIconEntry(
                IconCompareArrows
            )
            SpacerW10Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleSmallBoldTextEntry(// Perf (v6.66.0): joinToString
                    // lambda pass; build directly.
                    "对比：" + buildString {
                        var first = true
                        for (app in picked) {
                            if (!first) appendEntry(" vs ")
                            first = false
                            appendEntry(app.name)
                        }
                    }, maxLines = 2, overflow = SharedOverflowEllipsis)
                AppSmallTextEntry(
                    if (picked.sizeEntry() < 2) {
                        "再选一个就能并排比"
                    } else {
                        "选好了，点右边看对比表"
                    }
                )
            }
            AppTextButtonEntry( onClick = { state.clearCompareEntry() }) {
                AppPlainTextEntry("清空")
            }
            AppButtonEntry(
                onClick = onOpen,
            ) {
                AppPlainTextEntry(if (picked.sizeEntry() < 2) "去选" else "开始对比")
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

private inline fun compareRowsCached(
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

private inline fun comparePickedCached(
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
    val out = arrayListEntry<CatalogApp>(2)
    for (id in state.compareIds) {
        val app = byId[id]
        if (app != null) out.addEntry(app)
    }
    pickedAppsSource = state.apps
    pickedIdsSource = state.compareIds
    pickedCache = out
    return out
}

private var diffA: CatalogApp? = null
private var diffB: CatalogApp? = null
private var diffCache:
    AppComparison? = null

private inline fun compareDiffCached(
    a: CatalogApp,
    b: CatalogApp,
): AppComparison {
    val cached = diffCache
    if (cached != null && diffA === a && diffB === b) {
        return cached
    }
    val built = compareAppsEntry(a, b)
    diffA = a
    diffB = b
    diffCache = built
    return built
}

private var plainRawSource: List<String>? = null
private var plainCache: String? = null

private inline fun comparePlainNamesCached(
    raw: List<String>,
): String {
    val cached = plainCache
    if (cached != null && plainRawSource === raw) {
        return cached
    }
    // Perf (v6.65.0): flatMap + joinToString
    // copied the names; join directly.
    val sb = StringBuilder(raw.sizeEntry() * 8 + 16)
    for (group in groupPermissionsEntry(raw)) {
        for (name in group.items) {
            if (sb.isNotEmptyEntry()) {
                sb.appendEntry('、')
            }
            sb.appendEntry(name)
        }
    }
    val built = sb.toStringEntry().ifBlankDirect { "无" }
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

private inline fun compareRowDirect(
    label: String,
    left: String,
    right: String,
    winner: Int = 0,
): CompareRow = CompareRow(label, left, right, winner)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun comparePickedCachedEntry(
    state: StoreState,
): List<CatalogApp> =
    comparePickedCached(state)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun compareRowEntry(
    label: String,
    left: String,
    right: String,
    winner: Int = 0,
): CompareRow =
    compareRowDirect(label, left, right, winner)
