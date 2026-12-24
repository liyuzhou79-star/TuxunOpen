@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

import com.tuxunopen.android.data.snapshotNetworkCheckEntry

import com.tuxunopen.android.data.formatFixedEntry

import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.formatDateEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.lastIndexEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.dpEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toDoubleEntry

import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.mutableStateEntry

import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.PersonalAppNote
import com.tuxunopen.android.data.PersonalNotesStore
import com.tuxunopen.android.data.downloadRetryBackoffSecondPresets
import com.tuxunopen.android.data.downloadRetryCountPresets
import com.tuxunopen.android.data.downloadRetrySummary
import com.tuxunopen.android.data.retryWaitSeconds
import com.tuxunopen.android.data.retryWaitPreviewTitleText
import com.tuxunopen.android.data.retryWaitRowLabelText
import com.tuxunopen.android.data.removedMineMarkText
import com.tuxunopen.android.data.removedMineSummaryText
import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.ratingsUpdateSummaryText
import com.tuxunopen.android.data.ratingsUpdateRowText
import com.tuxunopen.android.data.ratingsUpdateButtonText
import com.tuxunopen.android.data.ratingsUpdateFeedbackText
import com.tuxunopen.android.data.ratingsRestarHintText
import com.tuxunopen.android.data.ratingsRestarFeedbackText
import com.tuxunopen.android.data.ratingsRestarFailedText
import com.tuxunopen.android.data.ratingsNoteEditButtonText
import com.tuxunopen.android.data.ratingsNoteEditTitleText
import com.tuxunopen.android.data.ratingsNoteEditDialogText
import com.tuxunopen.android.data.ratingsNoteEditFeedbackText
import com.tuxunopen.android.data.unratedInstalledTitleText
import com.tuxunopen.android.data.unratedInstalledHintText
import com.tuxunopen.android.data.unratedInstalledRowSubText
import com.tuxunopen.android.data.unratedInstalledMoreButtonText
import com.tuxunopen.android.data.unratedInstalledFeedbackText
import com.tuxunopen.android.data.unratedInstalledFailedText
import com.tuxunopen.android.data.witnessedNewlyTitleText
import com.tuxunopen.android.data.witnessedNewlyGoneText
import com.tuxunopen.android.data.changeHistoryCapText
import com.tuxunopen.android.data.witnessedNewlyExpandText
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.retryWaitRowValueText
import com.tuxunopen.android.data.retryWaitTotalText
import com.tuxunopen.android.data.retryWaitOffText
import com.tuxunopen.android.data.personalRatingLabel
import com.tuxunopen.android.data.ratingClearOneButtonText
import com.tuxunopen.android.data.ratingClearOneDialogTitleText
import com.tuxunopen.android.data.ratingClearOneDialogText
import com.tuxunopen.android.data.ratingClearOneFeedbackText
import com.tuxunopen.android.data.ratingClearOneFailedText
import com.tuxunopen.android.data.ratingsDistributionTitleText
import com.tuxunopen.android.data.ratingsCapText
import com.tuxunopen.android.data.ratingsDistributionHintText
import com.tuxunopen.android.data.ratingsDistributionRowLabelText
import com.tuxunopen.android.data.ratingsDistributionRowValueText
import com.tuxunopen.android.data.ratingsDistributionFoundText
import com.tuxunopen.android.data.ratingsDistributionEmptyTitleText
import com.tuxunopen.android.data.ratingsDistributionEmptySubtitleText
import com.tuxunopen.android.data.ratingsDistributionEmptyActionText
import com.tuxunopen.android.data.staleRatingButtonText
import com.tuxunopen.android.data.staleRatingConfirmButtonText
import com.tuxunopen.android.data.staleRatingConfirmText
import com.tuxunopen.android.data.staleRatingConfirmTitleText
import com.tuxunopen.android.data.staleRatingFeedbackText
import com.tuxunopen.android.data.staleRatingHintText
import com.tuxunopen.android.data.staleRatingListText
import com.tuxunopen.android.data.staleRatingTitleText
import com.tuxunopen.android.data.homeLayoutResetConfirmText
import com.tuxunopen.android.data.homeLayoutResetFeedbackText
import com.tuxunopen.android.data.homeHideAllButtonText
import com.tuxunopen.android.data.homeHideAllConfirmText
import com.tuxunopen.android.data.homeHideAllFeedbackText
import com.tuxunopen.android.data.homeSectionEdgeTopText
import com.tuxunopen.android.data.homeSectionEdgeBottomText
import com.tuxunopen.android.data.homeSectionEdgeFeedbackText
import com.tuxunopen.android.data.changesFavoriteNewButtonText
import com.tuxunopen.android.data.changesUpdateButtonText
import com.tuxunopen.android.data.changesUpdateConfirmText
import com.tuxunopen.android.data.changesUpdateFeedbackText
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.changesFavoriteNewFeedbackText
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.takeLastEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.maxOfEntry
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.lastEntry
import com.tuxunopen.android.data.indexOfEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.isNullOrEmptyEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.sortWithEntry
import com.tuxunopen.android.data.subListEntry
import com.tuxunopen.android.data.runEntry

/**
 * v1.4.0 screens: personal rating notes (detail card + list),
 * download plan settings, catalog change center, home-section
 * customization and the accessibility large-font card. Rating
 * notes / home sections / change history / retry policy use the
 * data layer's real stores; only the download plan is UI-local.
 * Every control writes through StoreState, no look-alike rows.
 */

/** Data store caps notes at 2000 chars; mirror it in the UI. */
private const val MAX_NOTE_LENGTH = 2000

private inline fun starsText(stars: Int): String =
    // Perf (v10.39.0): six fixed rows; constants
    // instead of two repeats plus concatenation.
    when (stars.coerceInEntry(0, 5)) {
        0 -> "☆☆☆☆☆"
        1 -> "★☆☆☆☆"
        2 -> "★★☆☆☆"
        3 -> "★★★☆☆"
        4 -> "★★★★☆"
        else -> "★★★★★"
    }

/**
 * Detail-page rating + note card. Stars apply on save together
 * with the note, so half-typed text is never silently stored;
 * clearing asks first because the note text would be lost.
 */
@Composable
internal fun RatingNoteCard(state: StoreState, app: CatalogApp) {
    val saved = state.ratingNoteOfEntry(app)
    var stars by rememberEntry(app.id, saved?.updatedAtMillis) {
        mutableIntStateOf(saved?.rating ?: 0)
    }
    var draft by rememberEntry(app.id, saved?.updatedAtMillis) {
        mutableStateEntry(saved?.note ?: "")
    }
    var confirmClear by rememberFalseStateEntry()
    var justSaved by rememberFalseStateEntry(app.id)
    var saveError by rememberNullState<String>(app.id)
    val dirty = stars != (saved?.rating ?: 0) ||
        draft.trimEntry() != (saved?.note ?: "")

    GroupCard {
        AppColumnPaddingH18V14 {
            AppCenterRowEntry() {
                AppIconEntry(
                    IconEditNote,
                    tint = appPrimaryColorEntry()
                )
                SpacerW16Entry()
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppTitleSemiBoldTextEntry(
                        "我的评分和笔记"
                    )
                    AppBodyTextEntry(
                        PersonalNotesStore.LOCAL_ONLY_NOTICE,
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            SpacerH10Entry()
            AppFlowRowEntry(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy4,
                verticalArrangement = SpacedBy8,
            ) {
                for (value in 1..5) {
                    AppIconButtonEntry(
                        onClick = {
                            stars = if (stars == value) 0 else value
                            justSaved = false
                            hapticsTickEntry()
                        },
                        modifier = SharedSize48.semanticsEntry {
                            contentDescription =
                                "给 ${app.name} 打 $value 星" +
                                    if (stars == value) {
                                        "，再点一次取消评分"
                                    } else {
                                        ""
                                    }
                            selected = stars >= value
                        },
                    ) {
                        AppIconEntry(
                            if (stars >= value) {
                                IconStar
                            } else {
                                IconStarBorder
                            },
                            tint = if (stars >= value) {
                                appPrimaryColorEntry()
                            } else {
                                appOnSurfaceVariantColorEntry()
                            },
                            modifier = SharedSize32
                        )
                    }
                }
                SpacerW8Entry()
                AppTitleSemiBoldTextEntry(
                    if (stars > 0) {
                        "$stars 星 · ${personalRatingLabel(stars)}"
                    } else {
                        "还没打分"
                    }
                )
            }
            SpacerH10Entry()
            AppOutlinedTextFieldEntry(
                value = draft,
                onValueChange = {
                    draft = it.takeEntry(MAX_NOTE_LENGTH)
                    justSaved = false
                },
                label = { AppPlainTextEntry("笔记") },
                supportingText = if (draft.isNotEmptyEntry()) {
                    {
                        AppPlainTextEntry(
                            "${draft.lengthEntry()} / $MAX_NOTE_LENGTH 字"
                        )
                    }
                } else {
                    null
                },
                minLines = if (draft.isEmptyEntry() &&
                    saved?.note.isNullOrEmptyEntry()
                ) {
                    1
                } else {
                    2
                },
                modifier = SharedFillMaxWidth
            )
            SpacerH10Entry()
            AppFlowRowSpaced10V8(modifier = SharedFillMaxWidth) {
                AppButtonEntry(
                    onClick = {
                        saveError =
                            state.saveRatingNoteEntry(app, stars, draft)
                        justSaved = saveError == null
                    },
                    enabled = dirty,
                ) { AppPlainTextEntry("保存") }
                if (saved != null) {
                    AppOutlinedButtonEntry(
                        onClick = { confirmClear = true },
                    ) { AppPlainTextEntry("删掉") }
                }
                AnimatedContentEntry(
                    targetState = when {
                        justSaved && !dirty -> "已保存"
                        dirty -> "还没保存"
                        saved != null ->
                            "上次编辑 " +
                                formatDateTimeEntry(saved.updatedAtMillis)
                        else -> ""
                    },
                    label = "rating-note-status",
                transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
                ) { status ->
                    if (status.isNotEmptyEntry()) {
                        AppBodyTextEntry(
                            status,
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
            }
            if (saveError != null) {
                SpacerH8Entry()
                AppBodyTextEntry(
                    saveError ?: "",
                    color = appErrorColorEntry()
                )
            }
        }
    }
    if (confirmClear) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClear = false },
            title = { AppPlainTextEntry("删掉评分和笔记？") },
            text = {
                AppPlainTextEntry(
                    "「${app.name}」的 ${saved?.rating ?: 0} 星评分和" +
                        "笔记会被删掉，删了找不回来。"
                )
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        state.clearRatingNoteEntry(app.id)
                        stars = 0
                        draft = ""
                        justSaved = false
                        confirmClear = false
                    },
                ) { AppPlainTextEntry("删掉") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmClear = false }) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }
}

/** All personal ratings/notes, best first, tap through to detail. */
@Composable
internal fun RatingsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val ratingsContext = appContextEntry()
    val ratingsClipboard = appClipboardManagerEntry()
    var deleteTarget by rememberNullState<PersonalAppNote>()
    // rating-clear-one (v10.321.0): clear-one
    // confirm target, which field, and the
    // feedback shown under the summary card.
    var clearTarget by rememberNullState<PersonalAppNote>()
    var clearRatingOnly by rememberFalseStateEntry()
    var clearFeedback by rememberNullState<String>()
    // ratings-note-edit-row
    // (v10.459.0): the row whose note
    // is being edited and its draft;
    // the draft is seeded from the
    // full stored note on tap.
    var editNoteTarget by
        rememberNullState<PersonalAppNote>()
    var editNoteDraft by rememberEntry {
        mutableStateEntry("")
    }
    // ratings-stale-cleanup (v10.377.0)
    var confirmStaleRating by
        rememberFalseStateEntry()
    // Slim (v6.21.0): sort chips and the notes-only filter
    // deleted; fixed best-first order (the old default).
    // Default to the first fifteen entries with an expand
    // toggle; per-row app lookup uses an id index.
    var ratingsExpanded by rememberSaveableFalseStateEntry()
    // ratings-unrated-installed
    // (v10.454.0): expand state for the
    // installed-but-unrated section.
    var unratedExpanded by
        rememberSaveableFalseStateEntry()
    // ratings-search (v10.276.0): filter the same
    // best-first list by app name / app id / note
    // text; summary numbers stay whole-list.
    var ratingsQuery by rememberSaveableEmptyStringStateEntry()
    // ratings-distribution (v10.364.0):
    // 0 = all, 1..5 = that many stars,
    // 6 = note-only. Stacks with search.
    var ratingsStar by rememberSaveableZeroIntState()
    // Perf (v6.61.0): associateBy and sortedWith built
    // extra tables/lists and take(15) copied on every
    // recomposition; build directly, sort a copy in
    // place, cache the shown slice. Same order.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    val sorted = rememberEntry(state.ratingNotes) {
        // Perf (v10.22.0): re-entry cache keyed
        // by the notes list identity; leaving
        // and returning no longer re-sorts.
        // Same order.
        ratingsSortedCached(state.ratingNotes)
    }
    // ratings-stale-cleanup (v10.377.0):
    // ratings the current catalog cannot
    // find; card count, confirm count and
    // the cleanup share this one id set,
    // kept + stale = ratings total. An
    // empty catalog (not loaded yet) never
    // reports stale.
    val staleRatingIds =
        arrayListEntry<String>()
    if (state.apps.isNotEmptyEntry()) {
        for (entry in sorted) {
            if (appById[entry.appId] == null) {
                staleRatingIds.addEntry(entry.appId)
            }
        }
    }
    val keptRatingCount =
        sorted.sizeEntry() - staleRatingIds.sizeEntry()
    val filteredRatings = rememberEntry(
        sorted, ratingsQuery, appById, ratingsStar,
    ) {
        val q = ratingsQuery.trimEntry()
        if (q.isEmptyEntry() && ratingsStar == 0) {
            sorted
        } else {
            val out = arrayListEntry<PersonalAppNote>(
                sorted.sizeEntry()
            )
            for (entry in sorted) {
                // ratings-distribution
                // (v10.364.0): bucket test
                // shares the card encoding;
                // note-only is rating 0.
                val starOk = ratingsStar == 0 ||
                    (ratingsStar == 6 &&
                        !entry.hasRating) ||
                    entry.rating == ratingsStar
                if (!starOk) continue
                val name = appById[entry.appId]?.name
                if (q.isEmptyEntry() ||
                    (name != null &&
                        name.containsEntry(q, ignoreCase = true)) ||
                    entry.appId.containsEntry(q, ignoreCase = true) ||
                    entry.note.containsEntry(q, ignoreCase = true)
                ) {
                    out.addEntry(entry)
                }
            }
            out
        }
    }
    // ratings-distribution (v10.364.0): one
    // pass over the whole list into six
    // mutually exclusive buckets indexed by
    // the shared encoding (1..5 stars,
    // 6 note-only; index 0 stays unused).
    // Sum of the six is the whole list,
    // not-in-catalog entries included.
    val ratingsDistributionCounts =
        rememberEntry(sorted) {
            val counts = arrayListEntry<Int>(7)
            for (i in 0..6) {
                counts.addEntry(0)
            }
            for (entry in sorted) {
                val bucket = if (entry.hasRating) {
                    entry.rating
                } else {
                    6
                }
                counts[bucket] = counts[bucket] + 1
            }
            counts
        }
    var ratingsDistributionMax = 0
    for (bucket in 1..6) {
        val c = ratingsDistributionCounts[bucket]
        if (c > ratingsDistributionMax) {
            ratingsDistributionMax = c
        }
    }
    val shownRatings = rememberEntry(
        filteredRatings, ratingsExpanded,
    ) {
        if (ratingsExpanded || filteredRatings.sizeEntry() <= 15) {
            filteredRatings
        } else {
            filteredRatings.subListEntry(0, 15)
        }
    }
    // Slim (v6.8.0): the rated list, the noted count
    // and the average below were three uncached passes
    // over the notes on every recomposition. One
    // remembered pass now serves all three; wording
    // and the average are unchanged.
    val ratingSummary = rememberEntry(state.ratingNotes) {
        // Perf (v10.22.0): same re-entry cache
        // family as the sorted list above.
        // Same three numbers.
        ratingSummaryCached(state.ratingNotes)
    }
    val ratedCount = ratingSummary.firstEntry()
    val noted = ratingSummary.secondEntry()

    // ratings-update (v10.439.0): rated /
    // noted apps that can update in-store
    // right from this list. One eligible
    // set serves the head count and every
    // row button, de-duped by entry id;
    // external, ignored, not installed,
    // already latest and already busy
    // (queued / downloading / verifying /
    // ready) never enter. Search and
    // star filters only change what is
    // shown, never this count.
    val ratingsUpdateIds =
        linkedHashSetEntry<String>(
            sorted.sizeEntry() * 2 + 2
        )
    for (entry in sorted) {
        val ratedApp = appById[entry.appId]
            ?: continue
        if (ratedApp.isExternal) continue
        if (ratedApp.id in state.ignoredUpdates) {
            continue
        }
        val ratedInfo =
            state.installedEntry(ratedApp)
                ?: continue
        if (!hasUpdateEntry(ratedApp, ratedInfo)) {
            continue
        }
        val ratedDownload =
            state.downloads[ratedApp.id]
        if (ratedDownload != null &&
            ratedDownload != SharedDownloadIdle &&
            ratedDownload !is DownloadState.Failed
        ) {
            continue
        }
        ratingsUpdateIds.addEntry(entry.appId)
    }

    // ratings-unrated-installed
    // (v10.454.0): catalog apps really
    // installed on this phone with no
    // stars yet (no record at all, or a
    // note without stars). One list
    // serves the title count, the
    // no-record / note-only split and
    // the rows; the two split counts
    // sum to the list size. An empty
    // catalog (not loaded yet) yields
    // an empty list, never a fake zero
    // section. Name order, stable to
    // find. Search and star filters
    // never shrink this list.
    val unratedPair = rememberEntry(
        state.apps, sorted, state.installedTick,
    ) {
        val out = arrayListEntry<CatalogApp>()
        var noteOnly = 0
        if (state.apps.isNotEmptyEntry()) {
            val ratedIds =
                linkedHashSetEntry<String>(
                    sorted.sizeEntry() * 2 + 2
                )
            val noteOnlyIds =
                linkedHashSetEntry<String>(
                    sorted.sizeEntry() * 2 + 2
                )
            for (entry in sorted) {
                if (entry.hasRating) {
                    ratedIds.addEntry(entry.appId)
                } else {
                    noteOnlyIds.addEntry(entry.appId)
                }
            }
            for (app in state.apps) {
                if (app.id in ratedIds) continue
                if (state.installedEntry(app) ==
                    null
                ) {
                    continue
                }
                out.addEntry(app)
                if (app.id in noteOnlyIds) {
                    noteOnly++
                }
            }
            out.sortByEntry { it.name }
        }
        out to noteOnly
    }
    val unratedInstalled = unratedPair.firstEntry()
    val unratedNoteOnly = unratedPair.secondEntry()
    val shownUnrated = if (
        unratedExpanded ||
        unratedInstalled.sizeEntry() <= 10
    ) {
        unratedInstalled
    } else {
        unratedInstalled.subListEntry(0, 10)
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("我的评分", onBack)
        AppPageList {
            itemEntry(key = "summary", contentType = "summary") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppHeadlineBoldTextEntry(
                            if (state.ratingNotes.isEmptyEntry()) {
                                "还没给任何 App 打过分"
                            } else {
                                "打过分 $ratedCount 个 · " +
                                    "写了笔记 $noted 个"
                            },
                            color = appOnPrimaryContainerColorEntry()
                        )
                        AppBodyTextEntry(
                            if (ratedCount == 0) {
                                "打开任意 App 的详情页，" +
                                    "在「我的评分和笔记」里打星写字，" +
                                    "就会出现在这里。"
                            } else {
                                "平均 " +
                                    formatFixedEntry(
                                        ratingSummary.third
                                            .toDoubleEntry() / ratedCount,
                                        1,
                                    ) +
                                    " 星。评分和笔记只存在这台手机上。"
                            },
                            color = appOnPrimaryContainerColorEntry()
                        )
                        if (state.ratingNotes
                                .isNotEmptyEntry()
                        ) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                ratingsCapText(),
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        if (ratingsUpdateIds
                                .isNotEmptyEntry()
                        ) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                ratingsUpdateSummaryText(
                                    ratingsUpdateIds
                                        .sizeEntry()
                                ),
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                }
            }
            if (sorted.isNotEmptyEntry()) {
                itemEntry(key = "ratings-distribution", contentType = "ratings-distribution") {
                    // ratings-distribution
                    // (v10.364.0): six tappable
                    // bucket rows with official
                    // M3 progress bars, fullest
                    // bucket as full scale; zero
                    // rows stay visible but do
                    // not respond.
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding18 {
                            AppTitleBoldTextEntry(
                                ratingsDistributionTitleText()
                            )
                            SpacerH4Entry()
                            AppBodyTextEntry(
                                ratingsDistributionHintText(
                                    ratingsStar
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                            for (bucket in listOf(5, 4, 3, 2, 1, 6)) {
                                val bucketCount =
                                    ratingsDistributionCounts[bucket]
                                val bucketSelected =
                                    ratingsStar == bucket
                                SpacerH10Entry()
                                AppColumnEntry(
                                    modifier = SharedFillMaxWidth
                                        .clickableEntry(
                                            enabled = bucketCount > 0,
                                            role = SharedRoleButton,
                                        ) {
                                            ratingsStar =
                                                if (bucketSelected) {
                                                    0
                                                } else {
                                                    bucket
                                                }
                                            hapticsTickEntry()
                                        }
                                        .semanticsEntry {
                                            selected =
                                                bucketSelected
                                            contentDescription =
                                                ratingsDistributionRowLabelText(bucket) +
                                                    "，" +
                                                    ratingsDistributionRowValueText(bucketCount) +
                                                    if (bucketSelected) {
                                                        "，正在看这一档，点按恢复全部"
                                                    } else if (bucketCount > 0) {
                                                        "，点按只看这一档"
                                                    } else {
                                                        "，这一档暂时没有"
                                                    }
                                        },
                                ) {
                                    AppCenterRowEntry() {
                                        AppBodyTextEntry(
                                            ratingsDistributionRowLabelText(bucket),
                                            color = if (bucketSelected) {
                                                appPrimaryColorEntry()
                                            } else {
                                                appOnSurfaceColorEntry()
                                            },
                                            modifier = sharedWeightEntry(1f)
                                        )
                                        AppBodySemiBoldTextEntry(
                                            ratingsDistributionRowValueText(bucketCount),
                                            color = appPrimaryColorEntry()
                                        )
                                    }
                                    SpacerH4Entry()
                                    AppLinearProgressEntry(
                                        progress = {
                                            if (ratingsDistributionMax > 0) {
                                                (bucketCount.toFloat() /
                                                    ratingsDistributionMax.toFloat())
                                                    .coerceInEntry(0f, 1f)
                                            } else {
                                                0f
                                            }
                                        },
                                        modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val currentClearFeedback = clearFeedback
            if (currentClearFeedback != null) {
                itemEntry(key = "ratings-clear-feedback", contentType = "ratings-clear-feedback") {
                    AppBodyTextEntry(
                        currentClearFeedback,
                        color = appPrimaryColorEntry()
                    )
                }
            }
            // ratings-unrated-installed
            // (v10.454.0): installed but
            // never rated, star row right
            // on the card (same five stars
            // as the detail card and the
            // v10.442 restar row). Tapping
            // a star saves at once with any
            // existing note untouched; the
            // row then leaves this list and
            // joins the ratings below. The
            // feedback rides the clear-
            // feedback slot above, so it
            // survives rating the last one.
            if (unratedInstalled.isNotEmptyEntry()) {
                itemEntry(key = "ratings-unrated-head", contentType = "ratings-unrated-head") {
                    Column {
                        SectionTitleEntry(
                            unratedInstalledTitleText(
                                unratedInstalled
                                    .sizeEntry()
                            )
                        )
                        AppBodyTextEntry(
                            unratedInstalledHintText(
                                unratedInstalled
                                    .sizeEntry() -
                                    unratedNoteOnly,
                                unratedNoteOnly,
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                itemsIndexedEntry(shownUnrated, key = { index, app -> "unrated-${app.listKey}" + "-$index" }, contentType = { _, _ -> "app" }) { _, app ->
                    val unratedInfo =
                        state.installedEntry(app)
                    var existingNote = ""
                    var noteOnlyRow = false
                    for (entry in sorted) {
                        if (entry.appId == app.id) {
                            existingNote = entry.note
                            noteOnlyRow =
                                !entry.hasRating
                            break
                        }
                    }
                    AppCardEntry(
                        onClick = { onApp(app) },
                        modifier = sharedFillAnimateItem(),
                        shape = appLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidthPaddingH14V12,
                        ) {
                            AppIconEntry(app, size = 48)
                            SpacerW14Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    app.name,
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppBodyTextEntry(
                                    unratedInstalledRowSubText(
                                        app.category,
                                        unratedInfo
                                            ?.versionName,
                                        noteOnlyRow,
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                AppFlowRowEntry(
                                    modifier = SharedFillMaxWidth,
                                    horizontalArrangement = SpacedBy4,
                                    verticalArrangement = SpacedBy8,
                                ) {
                                    for (value in 1..5) {
                                        AppIconButtonEntry(
                                            onClick = {
                                                val rateError =
                                                    state.saveRatingNoteEntry(
                                                        app,
                                                        value,
                                                        existingNote,
                                                    )
                                                clearFeedback =
                                                    if (rateError == null) {
                                                        unratedInstalledFeedbackText(
                                                            app.name,
                                                            value,
                                                            unratedInstalled
                                                                .sizeEntry() - 1,
                                                        )
                                                    } else {
                                                        unratedInstalledFailedText(
                                                            app.name
                                                        )
                                                    }
                                            },
                                            modifier = SharedSize48.semanticsEntry {
                                                contentDescription =
                                                    "给 ${app.name} 打 $value 星"
                                                selected = false
                                            },
                                        ) {
                                            AppIconEntry(
                                                IconStarBorder,
                                                tint = appOnSurfaceVariantColorEntry(),
                                                modifier = SharedSize32
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (unratedInstalled.sizeEntry() > 10) {
                    itemEntry(key = "ratings-unrated-more", contentType = "ratings-unrated-more") {
                        AppOutlinedButtonFullEntry(
                            onClick = {
                                unratedExpanded =
                                    !unratedExpanded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                unratedInstalledMoreButtonText(
                                    unratedInstalled
                                        .sizeEntry(),
                                    unratedExpanded,
                                )
                            )
                        }
                    }
                }
            }
            // ratings-stale-cleanup (v10.377.0)
            if (staleRatingIds.isNotEmptyEntry()) {
                itemEntry(key = "ratings-stale-cleanup", contentType = "ratings-stale-cleanup") {
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppColumnPadding18 {
                            AppTitleBoldTextEntry(
                                staleRatingTitleText(
                                    staleRatingIds
                                        .sizeEntry()
                                )
                            )
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                staleRatingHintText(),
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                staleRatingListText(
                                    staleRatingIds
                                ),
                                color =
                                    appOnSurfaceVariantColorEntry()
                            )
                            SpacerH10Entry()
                            AppOutlinedButtonFullEntry(
                                onClick = {
                                    confirmStaleRating =
                                        true
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    IconDeleteSweep,
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    staleRatingButtonText(
                                        staleRatingIds
                                            .sizeEntry()
                                    )
                                )
                            }
                        }
                    }
                }
            }
            if (sorted.isNotEmptyEntry()) {
                itemEntry(key = "ratings-copy-all", contentType = "ratings-copy-all") {
                    // ratings-copy-all (v10.283.0):
                    // copy every rating and note in
                    // list order as plain text; the
                    // count is the whole list, the
                    // search filter never shrinks it,
                    // and the guarded copy never
                    // truncates or claims success.
                    AppOutlinedButtonFullEntry(
                        onClick = {
                            val lines =
                                arrayListEntry<String>(
                                    sorted.sizeEntry() * 2 + 1
                                )
                            lines.addEntry(
                                "我的评分（" +
                                    sorted.sizeEntry() +
                                    " 条）"
                            )
                            for (entry in sorted) {
                                val app = appById[entry.appId]
                                val name = app?.name
                                    ?: (entry.appId +
                                        "（已不在目录里）")
                                lines.addEntry(
                                    "· " + name + " — " +
                                        if (entry.hasRating) {
                                            entry.rating
                                                .toStringEntry() +
                                                " 星（" +
                                                personalRatingLabel(
                                                    entry.rating
                                                ) + "）"
                                        } else {
                                            "没打分，只写了笔记"
                                        }
                                )
                                if (entry.note
                                        .isNotBlankEntry()
                                ) {
                                    lines.addEntry(
                                        "  " + entry.note
                                    )
                                }
                            }
                            ratingsContext.safeCopyText(
                                ratingsClipboard,
                                lines.joinEntry("\n"),
                                "全部评分已复制，" +
                                    "粘贴到笔记或聊天里就行。"
                            )
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            IconContentCopy,
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            "复制全部评分（" +
                                sorted.sizeEntry() +
                                " 条）"
                        )
                    }
                }
                itemEntry(key = "ratings-search", contentType = "ratings-search") {
                    AppOutlinedTextFieldEntry(
                        value = ratingsQuery,
                        onValueChange = {
                            ratingsQuery = it.takeEntry(100)
                        },
                        modifier = SharedFillMaxWidth,
                        placeholder = {
                            AppPlainTextEntry("在评分里搜名称或笔记")
                        },
                        leadingIcon = { AppIconEntry(IconSearch) },
                        trailingIcon = if (ratingsQuery.isNotEmptyEntry()) {
                            {
                                AppIconButtonEntry(
                                    onClick = {
                                        ratingsQuery = ""
                                        hapticsTickEntry()
                                    }
                                ) {
                                    AppDescribedIconEntry(
                                        IconClose,
                                        contentDescription = "清空搜索"
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        singleLine = true,
                        shape = appExtraLargeShapeEntry()
                    )
                }
                if (ratingsQuery.trimEntry().isNotEmptyEntry() ||
                    ratingsStar != 0
                ) {
                    itemEntry(key = "ratings-found", contentType = "ratings-found") {
                        AppBodyTextEntry(
                            ratingsDistributionFoundText(
                                filteredRatings.sizeEntry(),
                                ratingsStar,
                                ratingsQuery.trimEntry()
                                    .isNotEmptyEntry(),
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (filteredRatings.isEmptyEntry()) {
                    itemEntry(key = "ratings-search-empty", contentType = "ratings-search-empty") {
                        EmptyStateEntry(
                            icon = IconSearchOff,
                            title = ratingsDistributionEmptyTitleText(
                                ratingsStar
                            ),
                            subtitle = ratingsDistributionEmptySubtitleText(
                                ratingsStar
                            ),
                            actionLabel = ratingsDistributionEmptyActionText(
                                ratingsStar
                            ),
                            onAction = {
                                ratingsQuery = ""
                                ratingsStar = 0
                            }
                        )
                    }
                }
            }
            if (sorted.isEmptyEntry()) {
                itemEntry(key = "empty", contentType = "empty") {
                    EmptyStateEntry(
                        icon = IconStarBorder,
                        title = "这里还空着",
                        subtitle = "去任意 App 详情页打个分、写句笔记，" +
                            "就会出现在这里，星高的排前面。"
                    )
                }
            }
            itemsIndexedEntry(shownRatings, key = { index, entry -> "rating-${entry.appId}" + "-$index" }, contentType = { _, _ -> "app" }) { _, entry ->
                val app = appById[entry.appId]
                AppCardEntry(
                    onClick = { app?.letEntry(onApp) },
                    enabled = app != null,
                    modifier = sharedFillAnimateItem(),
                    shape = appLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidthPaddingH14V12,
                    ) {
                        if (app != null) {
                            AppIconEntry(app, size = 48)
                            SpacerW14Entry()
                        }
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSemiBoldTextEntry(
                                app?.name
                                    ?: (entry.appId + "（已不在目录里）"),
                                maxLines = 1,
                                overflow = SharedOverflowEllipsis
                            )
                            AppBodyTextEntry(
                                if (entry.hasRating) {
                                    starsText(entry.rating) +
                                        " ${entry.rating} 星 · " +
                                        personalRatingLabel(entry.rating)
                                } else {
                                    "没打分，只写了笔记"
                                } + " · " +
                                    formatDateTimeEntry(entry.updatedAtMillis),
                                color = appPrimaryColorEntry(),
                                modifier = Modifier.semanticsEntry {
                                    contentDescription =
                                        if (entry.hasRating) {
                                            "评分 ${entry.rating} 星"
                                        } else {
                                            "没有评分"
                                        }
                                }
                            )
                            if (app != null) {
                                // ratings-restar
                                // (v10.442.0): same
                                // five-star row as
                                // the detail rating
                                // card; tapping a
                                // different star
                                // saves at once with
                                // the note untouched,
                                // tapping the current
                                // star saves nothing
                                // (clearing stays on
                                // the clear/delete
                                // actions, so a
                                // note-less row never
                                // vanishes under the
                                // finger). Rows no
                                // longer in the
                                // catalog get no row.
                                AppFlowRowEntry(
                                    modifier = SharedFillMaxWidth,
                                    horizontalArrangement = SpacedBy4,
                                    verticalArrangement = SpacedBy8,
                                ) {
                                    for (value in 1..5) {
                                        AppIconButtonEntry(
                                            onClick = {
                                                if (value != entry.rating) {
                                                    val restarError =
                                                        state.saveRatingNoteEntry(
                                                            app,
                                                            value,
                                                            entry.note,
                                                        )
                                                    clearFeedback =
                                                        if (restarError == null) {
                                                            ratingsRestarFeedbackText(
                                                                app.name,
                                                                entry.rating,
                                                                value,
                                                            )
                                                        } else {
                                                            ratingsRestarFailedText(
                                                                app.name
                                                            )
                                                        }
                                                }
                                            },
                                            modifier = SharedSize48.semanticsEntry {
                                                contentDescription =
                                                    "给 ${app.name} 打 $value 星"
                                                selected =
                                                    entry.rating >= value
                                            },
                                        ) {
                                            AppIconEntry(
                                                if (entry.rating >= value) {
                                                    IconStar
                                                } else {
                                                    IconStarBorder
                                                },
                                                tint = if (entry.rating >= value) {
                                                    appPrimaryColorEntry()
                                                } else {
                                                    appOnSurfaceVariantColorEntry()
                                                },
                                                modifier = SharedSize32
                                            )
                                        }
                                    }
                                    AppSmallTextEntry(
                                        ratingsRestarHintText(),
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                            if (entry.note.isNotBlankEntry()) {
                                SpacerH4Entry()
                                AppBodyTextEntry(
                                    entry.note,
                                    color = appOnSurfaceVariantColorEntry(),
                                    maxLines = 3,
                                    overflow = SharedOverflowEllipsis
                                )
                            }
                            // ratings-note-edit-row
                            // (v10.459.0): edit or
                            // write the note right
                            // here; rows no longer
                            // in the catalog get it
                            // too, since they have
                            // no detail page.
                            AppTextButtonEntry(
                                onClick = {
                                    editNoteTarget = entry
                                    editNoteDraft =
                                        entry.note
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    ratingsNoteEditButtonText(
                                        entry.hasNote
                                    )
                                )
                            }
                            if (app == null) {
                                AppSmallTextEntry(
                                    "这个 App 已经不在当前目录里了，" +
                                        "笔记还留着，可以删掉。",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            if (app != null &&
                                entry.appId in
                                ratingsUpdateIds
                            ) {
                                SpacerH6Entry()
                                AppBodyTextEntry(
                                    ratingsUpdateRowText(
                                        state.installedEntry(
                                            app
                                        )?.versionName ?: "",
                                        app.versionName,
                                        if (app.apkSize > 0) {
                                            formatSizeEntry(
                                                app.apkSize
                                            )
                                        } else {
                                            ""
                                        },
                                    ),
                                    color = appPrimaryColorEntry()
                                )
                                SpacerH6Entry()
                                AppButtonEntry(
                                    onClick = {
                                        state.downloadEntry(
                                            app
                                        )
                                        clearFeedback =
                                            ratingsUpdateFeedbackText(
                                                app.name,
                                                app.versionName,
                                            )
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        ratingsUpdateButtonText(
                                            app.versionName
                                        )
                                    )
                                }
                            }
                            if (entry.hasRating &&
                                entry.hasNote
                            ) {
                                // rating-clear-one
                                // (v10.321.0): clear
                                // one field, keep
                                // the other; the
                                // trash icon still
                                // deletes both.
                                AppFlowRowEntry(
                                    modifier = SharedFillMaxWidth,
                                    horizontalArrangement = SpacedBy4,
                                    verticalArrangement = SpacedBy8,
                                ) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            clearTarget = entry
                                            clearRatingOnly = true
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            ratingClearOneButtonText(
                                                true
                                            )
                                        )
                                    }
                                    AppTextButtonEntry(
                                        onClick = {
                                            clearTarget = entry
                                            clearRatingOnly = false
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            ratingClearOneButtonText(
                                                false
                                            )
                                        )
                                    }
                                }
                            }
                        }
                        AppIconButtonEntry(
                            onClick = { deleteTarget = entry },
                            modifier = SharedSize48,
                        ) {
                            AppDescribedIconEntry(
                                IconDelete,
                                contentDescription =
                                    "删掉 ${app?.name ?: entry.appId} " +
                                        "的评分和笔记",
                                tint = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                }
            }
            if (filteredRatings.sizeEntry() > 15) {
                itemEntry(key = "ratings-toggle", contentType = "ratings-toggle") {
                    AppTextButtonEntry(
                        onClick = {
                            ratingsExpanded = !ratingsExpanded
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            if (ratingsExpanded) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            },
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            if (ratingsExpanded) {
                                "收起，只看前十五条"
                            } else {
                                "展开全部 ${filteredRatings.sizeEntry()} 条"
                            }
                        )
                    }
                }
            }
            itemEntry(key = "footer", contentType = "footer") { SpacerH24Entry() }
        }
    }
    val target = deleteTarget
    if (target != null) {
        val targetName = appById[target.appId]?.name ?: target.appId
        AppAlertDialogEntry(
            onDismissRequest = { deleteTarget = null },
            title = { AppPlainTextEntry("删掉评分和笔记？") },
            text = {
                AppPlainTextEntry("「$targetName」的评分和笔记会被删掉，删了找不回来。")
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        state.clearRatingNoteEntry(target.appId)
                        deleteTarget = null
                    },
                ) { AppPlainTextEntry("删掉") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { deleteTarget = null }) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }
    val clearOneTarget = clearTarget
    if (clearOneTarget != null) {
        val clearOneName =
            appById[clearOneTarget.appId]?.name
                ?: clearOneTarget.appId
        AppAlertDialogEntry(
            onDismissRequest = { clearTarget = null },
            title = {
                AppPlainTextEntry(
                    ratingClearOneDialogTitleText(
                        clearRatingOnly
                    )
                )
            },
            text = {
                AppPlainTextEntry(
                    ratingClearOneDialogText(
                        clearOneName,
                        clearRatingOnly,
                    )
                )
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        clearFeedback = if (
                            state.clearRatingOrNote(
                                clearOneTarget.appId,
                                clearRatingOnly,
                            )
                        ) {
                            ratingClearOneFeedbackText(
                                clearOneName,
                                clearRatingOnly,
                            )
                        } else {
                            ratingClearOneFailedText()
                        }
                        clearTarget = null
                    },
                ) {
                    AppPlainTextEntry(
                        ratingClearOneButtonText(
                            clearRatingOnly
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { clearTarget = null }
                ) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }
    // ratings-note-edit-row (v10.459.0):
    // full-note editor, same field and
    // 2000-char cap as the detail
    // rating card. Save stays disabled
    // until the trimmed draft differs,
    // so an unchanged note is never
    // reported as saved. Feedback
    // lands in the summary feedback
    // line and survives the row
    // leaving a search/star filter.
    val editTarget = editNoteTarget
    if (editTarget != null) {
        val editName =
            appById[editTarget.appId]?.name
                ?: editTarget.appId
        AppAlertDialogEntry(
            onDismissRequest = {
                editNoteTarget = null
            },
            title = {
                AppPlainTextEntry(
                    ratingsNoteEditTitleText(
                        editTarget.hasNote
                    )
                )
            },
            text = {
                AppColumnEntry(
                    modifier = SharedFillMaxWidth
                ) {
                    AppPlainTextEntry(
                        ratingsNoteEditDialogText(
                            editName,
                            editTarget.rating,
                        )
                    )
                    SpacerH10Entry()
                    AppOutlinedTextFieldEntry(
                        value = editNoteDraft,
                        onValueChange = {
                            editNoteDraft =
                                it.takeEntry(
                                    MAX_NOTE_LENGTH
                                )
                        },
                        label = {
                            AppPlainTextEntry("笔记")
                        },
                        supportingText = if (
                            editNoteDraft
                                .isNotEmptyEntry()
                        ) {
                            {
                                AppPlainTextEntry(
                                    "${editNoteDraft.lengthEntry()} / $MAX_NOTE_LENGTH 字"
                                )
                            }
                        } else {
                            null
                        },
                        minLines = 2,
                        modifier = SharedFillMaxWidth
                    )
                }
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val result =
                            state.saveNoteOnly(
                                editTarget.appId,
                                editNoteDraft,
                            )
                        clearFeedback =
                            ratingsNoteEditFeedbackText(
                                editName,
                                result,
                            )
                        editNoteTarget = null
                        hapticsTickEntry()
                    },
                    enabled =
                        editNoteDraft.trimEntry() !=
                            editTarget.note,
                ) {
                    AppPlainTextEntry("保存笔记")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        editNoteTarget = null
                    },
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
    // ratings-stale-cleanup (v10.377.0)
    if (confirmStaleRating &&
        staleRatingIds.isNotEmptyEntry()
    ) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmStaleRating = false
            },
            title = {
                AppPlainTextEntry(
                    staleRatingConfirmTitleText()
                )
            },
            text = {
                AppPlainTextEntry(
                    staleRatingConfirmText(
                        staleRatingIds.sizeEntry(),
                        keptRatingCount,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        confirmStaleRating = false
                        val removed =
                            state.removeRatingNoteIds(
                                staleRatingIds
                            )
                        clearFeedback =
                            staleRatingFeedbackText(
                                removed
                            )
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry(
                        staleRatingConfirmButtonText(
                            staleRatingIds.sizeEntry()
                        )
                    )
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmStaleRating = false
                    },
                ) {
                    AppPlainTextEntry("先不")
                }
            }
        )
    }
}

/**
 * Download plan settings card （下载计划） for the settings page.
 * The gate itself lives in StoreState.download; this card only
 * edits the plan and reports the current network honestly.
 */
@Composable
internal fun DownloadPlanCard(state: StoreState) {
    val plan = state.downloadPlan
    val context = appContextEntry()
    var networkTick by rememberEntry { mutableIntStateOf(0) }
    // Perf (v10.10.0): one network snapshot,
    // remembered until 重新检测; before this every
    // recomposition asked the system twice.
    val (isOnline, isWifi) = rememberEntry(networkTick) {
        NetworkCheck.snapshotNetworkCheckEntry(context)
    }
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconSchedule,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "下载计划"
                )
                AppBodyTextEntry(
                    "大安装包只在 Wi-Fi 下，还可以限定每天的时段。" +
                        "被计划拦下的下载会写明原因，不会偷偷用流量。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            AppSwitchEntry(
                checked = plan.enabled,
                onCheckedChange = {
                    state.updateDownloadPlanEntry(plan.copy(enabled = it))
                },
                modifier = Modifier.semanticsEntry {
                    contentDescription = "下载计划开关"
                }
            )
        }
        SpacerH8Entry()
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppIconEntry(
                IconWifi,
                tint = appPrimaryColorEntry(),
                modifier = SharedSize20
            )
            SpacerW8Entry()
            AppBodyTextEntry(
                when {
                    isWifi -> "现在连的是 Wi-Fi，大包可以下。"
                    isOnline -> "现在用的是移动数据（或非 Wi-Fi 网络）。"
                    else -> "现在没网。"
                },
                modifier = sharedWeightEntry(1f)
            )
            AppTextButtonEntry(
                onClick = {
                    networkTick++
                    hapticsTickEntry()
                },
            ) { AppPlainTextEntry("重新检测") }
        }
        SpacerH6Entry()
        AppBodyTextEntry(
            "多大的包算大包（大小不明的也按大包算）",
            color = appOnSurfaceVariantColorEntry()
        )
        SpacerH6Entry()
        AppFlowRowFillSpaced8 {
            for (mb in DownloadPlanStore.thresholdPresetsMb) {
                AppFilterChipEntry(
                    selected = plan.thresholdMb == mb,
                    enabled = plan.enabled,
                    onClick = {
                        state.updateDownloadPlanEntry(
                            plan.copy(thresholdMb = mb)
                        )
                    },
                    label = {
                        AppPlainTextEntry(if (mb <= 0) "全部下载" else "${mb}MB 以上")
                    }, border = appFilterChipBorderEntry(plan.enabled, plan.thresholdMb == mb)
                )
            }
        }
        SpacerH10Entry()
        AppCenterRowEntry() {
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleSmallTextEntry("只在每天某个时段下载大包")
                AppBodyTextEntry(
                    if (plan.windowEnabled) {
                        "时段 ${plan.startHour}:00–${plan.endHour}:00，" +
                            "时段外点下载会被拦下并写明原因。" +
                            "开始和结束选同一个点 = 全天不限。"
                    } else {
                        "比如夜里流量便宜时再下大包。"
                    },
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            AppSwitchEntry(
                checked = plan.windowEnabled,
                enabled = plan.enabled,
                onCheckedChange = {
                    state.updateDownloadPlanEntry(
                        plan.copy(windowEnabled = it)
                    )
                },
                modifier = Modifier.semanticsEntry {
                    contentDescription = "下载时段开关"
                }
            )
        }
        if (plan.windowEnabled) {
            SpacerH8Entry()
            AppBodyTextEntry(
                "开始时间",
                color = appOnSurfaceVariantColorEntry()
            )
            AppFlowRowFillSpaced8 {
                for (hour in 0..23) {
                    AppFilterChipEntry(
                        selected = plan.startHour == hour,
                        enabled = plan.enabled,
                        onClick = {
                            state.updateDownloadPlanEntry(
                                plan.copy(startHour = hour)
                            )
                        },
                        label = { AppPlainTextEntry("$hour 点") }, border = appFilterChipBorderEntry(plan.enabled, plan.startHour == hour)
                    )
                }
            }
            SpacerH6Entry()
            AppBodyTextEntry(
                "结束时间",
                color = appOnSurfaceVariantColorEntry()
            )
            AppFlowRowFillSpaced8 {
                for (hour in 0..23) {
                    AppFilterChipEntry(
                        selected = plan.endHour == hour,
                        enabled = plan.enabled,
                        onClick = {
                            state.updateDownloadPlanEntry(
                                plan.copy(endHour = hour)
                            )
                        },
                        label = { AppPlainTextEntry("$hour 点") }, border = appFilterChipBorderEntry(plan.enabled, plan.endHour == hour)
                    )
                }
            }
        }
        if (plan.enabled) {
            SpacerH8Entry()
            AppBodySemiBoldTextEntry(
                "当前规则：" +
                    (if (plan.thresholdMb <= 0) {
                        "所有下载"
                    } else {
                        "${plan.thresholdMb}MB 以上的下载"
                    }) +
                    "只在 Wi-Fi 下" +
                    if (plan.windowEnabled) {
                        "，且只在每天 ${plan.startHour}:00–" +
                            "${plan.endHour}:00。"
                    } else {
                        "。"
                    } +
                    "小包和已经下好的安装包不受影响。",
                color = appPrimaryColorEntry()
            )
        }
    }
}

/** One mini app row inside the change center. */
@Composable
private fun ChangeAppRow(
    app: CatalogApp,
    badge: String,
    onApp: (CatalogApp) -> Unit,
) {
    AppCardEntry(
        onClick = { onApp(app) },
        modifier = SharedFillMaxWidth,
        shape = appLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidthPaddingH14V10,
        ) {
            AppIconEntry(app, size = 44)
            SpacerW12Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleSemiBoldTextEntry(
                    app.name
                )
                AppBodyTextEntry(
                    "${app.versionName} · ${formatSizeEntry(app.apkSize)} · " +
                        app.category,
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            AppTextEntry(
                badge,
                style = sharedTextStyleEntry(7, SharedFontWeightBold),
                color = appPrimaryColorEntry()
            )
        }
    }
}

/**
 * Catalog change center （目录变更中心）: the latest embedded
 * changelog, remembered change history, newly-added log and the
 * catalog-size trend, all from real local records. When the
 * catalog carries no changelog it says so instead of inventing
 * one.
 */
@Composable
internal fun CatalogChangesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val catalog = state.catalogState?.catalog
    val changelog = catalog?.changelog
    var expandedHistory by rememberSaveableNullState<String>()
    var confirmClearHistory by rememberFalseStateEntry()
    // refresh-note-subpages
    // (v10.481.0): only show the
    // refresh result after this
    // page's own refresh tap.
    var tappedRefresh by rememberFalseStateEntry()
    // Slim (v5.6.0): added/updated/removed and the up-to-50
    // history all listed in full; defaults 15/15/10/15.
    // Clear-history still clears everything.
    var showAllAdded by rememberSaveableFalseStateEntry()
    var showAllUpdated by rememberSaveableFalseStateEntry()
    var showAllRemoved by rememberSaveableFalseStateEntry()
    var showAllHistory by rememberSaveableFalseStateEntry()
    // witnessed-newly-expand
    // (v10.495.0): expand state for
    // the witnessed-newly section,
    // saveable like its siblings so a
    // detail round-trip keeps it.
    var showAllWitnessed by
        rememberSaveableFalseStateEntry()
    // Slim (v6.14.0): every row scanned the whole catalog
    // by id; one remembered index serves them all.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsByIdEntry()
    fun appOf(id: String): CatalogApp? = appsById[id]
    // changes-favorite-new (v10.334.0):
    // de-duplicated added ids split into
    // not-yet-favorited / already
    // favorited / not in catalog; the
    // three buckets sum to the distinct
    // added total. Favoriting reuses the
    // merge-only importFavorites road, so
    // nothing is ever removed.
    var changesFavoriteFeedback by rememberNullState<String>()
    val addedNewIds = linkedHashSetEntry<String>(
        (changelog?.addedIds?.sizeEntry() ?: 0) * 2 + 2
    )
    var addedAlreadyFavorite = 0
    var addedMissing = 0
    if (changelog != null) {
        val seenAddedIds = linkedHashSetEntry<String>(
            changelog.addedIds.sizeEntry() * 2 + 2
        )
        for (id in changelog.addedIds) {
            if (!seenAddedIds.addEntry(id)) {
                continue
            }
            if (appOf(id) == null) {
                addedMissing++
            } else if (id in state.favorites) {
                addedAlreadyFavorite++
            } else {
                addedNewIds.addEntry(id)
            }
        }
    }

    // changes-update-installed
    // (v10.359.0): deduped updated ids
    // split into updatable (pending-
    // update road, not active), active
    // and rest; buckets sum to the
    // distinct updated total.
    var confirmChangesUpdate by
        rememberFalseStateEntry()
    var changesUpdateFeedback by
        rememberNullState<String>()
    val changesUpdatable =
        arrayListEntry<CatalogApp>(16)
    var changesUpdateActive = 0
    var changesUpdateRest = 0
    var changesUpdateBytes = 0L
    if (changelog != null &&
        changelog.updatedIds.isNotEmptyEntry()
    ) {
        val pendingById =
            linkedHashSetEntry<String>(64)
        for (pendingApp in
            state.pendingUpdateAppsEntry()) {
            pendingById.addEntry(pendingApp.id)
        }
        val seenUpdatedIds =
            linkedHashSetEntry<String>(
                changelog.updatedIds.sizeEntry() * 2 + 2
            )
        for (id in changelog.updatedIds) {
            if (!seenUpdatedIds.addEntry(id)) {
                continue
            }
            val app = appOf(id)
            if (app == null ||
                app.id !in pendingById
            ) {
                changesUpdateRest++
            } else {
                val dl = state.downloads[app.id]
                if (dl == null ||
                    dl == SharedDownloadIdle ||
                    dl is DownloadState.Failed
                ) {
                    changesUpdatable.addEntry(app)
                    if (app.apkSize > 0) {
                        changesUpdateBytes +=
                            app.apkSize
                    }
                } else {
                    changesUpdateActive++
                }
            }
        }
    }
    if (confirmChangesUpdate) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmChangesUpdate = false
            },
            title = {
                AppPlainTextEntry(
                    "更新这次更新里已装的？"
                )
            },
            text = {
                AppPlainTextEntry(
                    changesUpdateConfirmText(
                        changesUpdatable.sizeEntry(),
                        formatSizeEntry(
                            changesUpdateBytes
                        ),
                        changesUpdateActive,
                        changesUpdateRest,
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        confirmChangesUpdate = false
                        val targets = changesUpdatable
                        for (app in targets) {
                            state.downloadEntry(app)
                        }
                        changesUpdateFeedback =
                            changesUpdateFeedbackText(
                                targets.sizeEntry()
                            )
                        hapticsTickEntry()
                    },
                ) {
                    AppPlainTextEntry("开始更新")
                }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmChangesUpdate = false
                    },
                ) { AppPlainTextEntry("先不") }
            }
        )
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("目录变更中心", onBack)
        AppPageList {
            itemEntry(key = "summary", contentType = "summary") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppHeadlineBoldTextEntry(
                            "目录里现在有 ${state.apps.sizeEntry()} 个 App",
                            color = appOnPrimaryContainerColorEntry()
                        )
                        AppBodyTextEntry(
                            when {
                                catalog == null ->
                                    "目录还没加载出来，联网刷新后这里" +
                                        "会显示最近的增删和更新。"
                                changelog == null ->
                                    "当前目录生成于 " +
                                        formatDateEntry(catalog.generatedAt) +
                                        "，但没带变更清单，" +
                                        "所以说不清这次具体变了什么。" +
                                        "下面的新收录日志和规模趋势" +
                                        "是这台手机自己记的。"
                                changelog.isEmpty ->
                                    "当前目录生成于 " +
                                        formatDateEntry(catalog.generatedAt) +
                                        "，和上一版比没有增删，" +
                                        "也没有 App 发新版。"
                                else ->
                                    "当前目录生成于 " +
                                        formatDateEntry(catalog.generatedAt) +
                                        "：新增 ${changelog.addedIds.sizeEntry()} 个" +
                                        " · 更新 ${changelog.updatedIds.sizeEntry()} 个" +
                                        " · 下架 ${changelog.removedIds.sizeEntry()} 个。"
                            },
                            color = appOnPrimaryContainerColorEntry()
                        )
                        SpacerH10Entry()
                        AppButtonEntry(
                            onClick = {
                                // refresh-note-subpages
                                // (v10.481.0): clear the
                                // old result first so a
                                // stale note from another
                                // page never poses as
                                // this tap's result.
                                tappedRefresh = true
                                state.dismissRefreshNoteEntry()
                                state.refreshEntry()
                            },
                            enabled = !state.refreshing,
                        ) {
                            AppIconEntry(
                                IconRefresh,
                                modifier = SharedSize18
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                if (state.refreshing) {
                                    "正在刷新…"
                                } else {
                                    "刷新目录"
                                }
                            )
                        }
                        val refreshNote = state.refreshNote
                        if (tappedRefresh &&
                            refreshNote != null &&
                            refreshNote.isNotBlankEntry()
                        ) {
                            SpacerH8Entry()
                            AppBodySemiBoldTextEntry(
                                refreshNote,
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                }
            }
            if (changelog != null && !changelog.isEmpty) {
                if (changelog.addedIds.isNotEmptyEntry()) {
                    itemEntry(key = "title-added", contentType = "title-added") {
                        Column {
                            SectionTitleEntry("这次新增（${changelog.addedIds.sizeEntry()}）")
                            // changes-favorite-new
                            // (v10.334.0)
                            AppOutlinedButtonEntry(
                                onClick = {
                                    val addedCount =
                                        state.importFavoritesEntry(
                                            addedNewIds
                                        )
                                    changesFavoriteFeedback =
                                        changesFavoriteNewFeedbackText(
                                            addedCount,
                                            addedAlreadyFavorite,
                                            addedMissing,
                                        )
                                    hapticsTickEntry()
                                },
                                modifier = SharedFillMaxWidth,
                                enabled = addedNewIds.isNotEmptyEntry(),
                                borderEnabled = addedNewIds.isNotEmptyEntry(),
                            ) {
                                AppIconEntry(
                                    IconFavorite
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    changesFavoriteNewButtonText(
                                        addedNewIds.sizeEntry(),
                                        addedAlreadyFavorite,
                                        addedMissing,
                                    )
                                )
                            }
                            val favoriteFeedback =
                                changesFavoriteFeedback
                            if (favoriteFeedback != null) {
                                SpacerH6Entry()
                                AppBodyTextEntry(
                                    favoriteFeedback,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                    val shownAdded = if (showAllAdded) {
                        changelog.addedIds
                    } else {
                        changelog.addedIds.takeCachedEntry(15)
                    }
                    // v6.28.0: restored/imported id lists can
                    // repeat an id; index joins the key.
                    itemsIndexedEntry(
                        shownAdded,
                        key = { index, id -> "chg-add-$id-$index" },
                        contentType = { _, _ -> "chg" },
                    ) { _, id ->
                        val app = appOf(id)
                        if (app != null) {
                            ChangeAppRowEntry(app, "新增", onApp)
                        } else {
                            AppBodyTextEntry(
                                "$id（新增，但当前目录里找不到它）",
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH4V6
                            )
                        }
                    }
                }
                if (changelog.addedIds.sizeEntry() > 15) {
                    itemEntry(key = "chg-added-expand", contentType = "chg-added-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllAdded = !showAllAdded
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllAdded) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        changelog.addedIds.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
                if (changelog.updatedIds.isNotEmptyEntry()) {
                    itemEntry(key = "title-updated", contentType = "title-updated") {
                        Column {
                            SectionTitleEntry("这次更新（${changelog.updatedIds.sizeEntry()}）")
                            // changes-update-
                            // installed (v10.359.0)
                            if (changesUpdatable.isNotEmptyEntry()) {
                                AppButtonEntry(
                                    onClick = {
                                        confirmChangesUpdate =
                                            true
                                        hapticsTickEntry()
                                    },
                                    modifier =
                                        SharedFillMaxWidth,
                                ) {
                                    AppIconEntry(
                                        IconSystemUpdate
                                    )
                                    SpacerW8Entry()
                                    AppPlainTextEntry(
                                        changesUpdateButtonText(
                                            changesUpdatable
                                                .sizeEntry()
                                        )
                                    )
                                }
                            }
                            val updateFeedback =
                                changesUpdateFeedback
                            if (updateFeedback != null) {
                                SpacerH6Entry()
                                AppBodyTextEntry(
                                    updateFeedback,
                                    color =
                                        appPrimaryColorEntry()
                                )
                            }
                        }
                    }
                    val shownUpdated = if (showAllUpdated) {
                        changelog.updatedIds
                    } else {
                        changelog.updatedIds.takeCachedEntry(15)
                    }
                    itemsIndexedEntry(
                        shownUpdated,
                        key = { index, id -> "chg-upd-$id-$index" },
                        contentType = { _, _ -> "chg" },
                    ) { _, id ->
                        val app = appOf(id)
                        if (app != null) {
                            ChangeAppRowEntry(app, "已更新", onApp)
                        } else {
                            AppBodyTextEntry(
                                "$id（已更新，但当前目录里找不到它）",
                                color = appOnSurfaceVariantColorEntry(),
                                modifier = SharedPaddingH4V6
                            )
                        }
                    }
                }
                if (changelog.updatedIds.sizeEntry() > 15) {
                    itemEntry(key = "chg-updated-expand", contentType = "chg-updated-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllUpdated = !showAllUpdated
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllUpdated) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        changelog.updatedIds.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
                if (changelog.removedIds.isNotEmptyEntry()) {
                    itemEntry(key = "title-removed", contentType = "title-removed") {
                        SectionTitleEntry("这次下架（${changelog.removedIds.sizeEntry()}）")
                    }
                    itemEntry(key = "removed-list", contentType = "removed-list") {
                        GroupCard {
                            AppColumnSpaced6(modifier = SharedPaddingH18V12) {
                                // changes-removed-mine
                                // (v10.438.0): removed
                                // entries the user had
                                // favorited, subscribed
                                // to, or rated / noted
                                // are marked in place;
                                // the count de-dupes
                                // removed ids and reads
                                // the same three lists
                                // as the row marks.
                                // Read-only: nothing is
                                // unfavorited, unsub-
                                // scribed or cleared.
                                val notedRemovedIds =
                                    linkedHashSetEntry<String>(16)
                                for (note in state.ratingNotes) {
                                    if (note.hasRating ||
                                        note.hasNote
                                    ) {
                                        notedRemovedIds.addEntry(
                                            note.appId
                                        )
                                    }
                                }
                                var removedMineCount = 0
                                val seenRemovedIds =
                                    linkedHashSetEntry<String>(
                                        changelog.removedIds
                                            .sizeEntry() * 2 + 2
                                    )
                                for (id in changelog.removedIds) {
                                    if (!seenRemovedIds.addEntry(id)) {
                                        continue
                                    }
                                    if (id in state.favorites ||
                                        id in state.subscriptions ||
                                        id in notedRemovedIds
                                    ) {
                                        removedMineCount++
                                    }
                                }
                                AppBodyTextEntry(
                                    "下架的 App 已经不在目录里，" +
                                        "点不进去；已经装在手机上的" +
                                        "不受影响，只是商店里不再更新它。" +
                                        removedMineSummaryText(
                                            removedMineCount
                                        ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                val shownRemoved =
                                    if (showAllRemoved) {
                                        changelog.removedIds
                                    } else {
                                        changelog.removedIds.takeCachedEntry(10)
                                    }
                                for (id in shownRemoved) {
                                    AppBodyTextEntry(
                                        "· $id" +
                                            removedMineMarkText(
                                                id in state.favorites,
                                                id in state.subscriptions,
                                                id in notedRemovedIds,
                                            )
                                    )
                                }
                                if (changelog.removedIds.sizeEntry() > 10) {
                                    AppTextButtonEntry(
                                        onClick = {
                                            showAllRemoved =
                                                !showAllRemoved
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            if (showAllRemoved) {
                                                "收起，只看前十个"
                                            } else {
                                                "展开全部 " +
                                                    changelog
                                                        .removedIds
                                                        .sizeEntry() + " 个"
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            itemEntry(key = "title-history", contentType = "title-history") {
                AppCenterRowEntry(
                    modifier = SharedFillMaxWidth,
                ) {
                    AppBoxEntry(modifier = sharedWeightEntry(1f)) {
                        SectionTitleEntry(
                            "变更历史（记了 ${state.changeHistory.sizeEntry()} 次）"
                        )
                    }
                    if (state.changeHistory.isNotEmptyEntry()) {
                        AppTextButtonEntry(
                            onClick = { confirmClearHistory = true },
                        ) { AppPlainTextEntry("清空历史") }
                    }
                }
            }
            // change-history-cap-200 (v10.506.0):
            // state the cap under the title;
            // empty history keeps its empty
            // state (which states it too).
            if (state.changeHistory.isNotEmptyEntry()) {
                itemEntry(key = "history-cap", contentType = "history-cap") {
                    AppBodyTextEntry(
                        changeHistoryCapText(),
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            if (state.changeHistory.isEmptyEntry()) {
                itemEntry(key = "history-empty", contentType = "history-empty") {
                    EmptyStateEntry(
                        icon = IconHistory,
                        title = "还没有记下变更",
                        subtitle = "以后每次目录刷新带出增删或更新，" +
                            "都会按时间记在这里，最多留最近 200 次。"
                    )
                }
            }
            val shownHistory = if (showAllHistory) {
                state.changeHistory
            } else {
                state.changeHistory.takeCachedEntry(15)
            }
            // v6.27.0: two records can share timeMillis +
            // totalCount (restore/import); duplicate LazyColumn
            // keys crash, so the index joins the key.
            itemsIndexedEntry(
                shownHistory,
                key = { index, record ->
                    "hist-${record.timeMillis}" + "-" +
                        record.totalCount + "-$index"
                },
                contentType = { _, _ -> "hist" },
            ) { _, record ->
                val recordKey = record.timeMillis.toStringEntry() +
                    "-${record.addedIds.joinEntry(",")}" +
                    "-${record.updatedIds.joinEntry(",")}" +
                    "-${record.removedIds.joinEntry(",")}"
                val expanded = expandedHistory == recordKey
                AppCardEntry(
                    modifier = sharedFillAnimateItem(),
                    shape = appLargeShapeEntry(),
                    containerColor = appSurfaceContainerLowColorEntry(),
                ) {
                    AppColumnPadding16 {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleButton) {
                                    expandedHistory =
                                        if (expanded) null else recordKey
                                    hapticsTickEntry()
                                }
                                .semanticsEntry {
                                    contentDescription =
                                        "目录变更记录，" +
                                            "新增 ${record.addedIds.sizeEntry()}，" +
                                            "更新 ${record.updatedIds.sizeEntry()}，" +
                                            "下架 ${record.removedIds.sizeEntry()}，" +
                                            if (expanded) {
                                                "点按收起"
                                            } else {
                                                "点按展开"
                                            }
                                },
                        ) {
                            AppIconEntry(
                                IconNewReleases,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    record.summary()
                                )
                                AppBodyTextEntry(
                                    "记于 " +
                                        formatDateTimeEntry(record.timeMillis) +
                                        (if (record.currentCount > 0) {
                                            " · 当时目录 " +
                                                "${record.currentCount} 个"
                                        } else {
                                            ""
                                        }) +
                                        (record.generatedAt?.letEntry {
                                            " · 目录生成于 ${formatDateEntry(it)}"
                                        } ?: ""),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            AppIconEntry(
                                if (expanded) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                },
                                tint = appOnSurfaceVariantColorEntry()
                            )
                        }
                        if (expanded) {
                            SpacerH10Entry()
                            // Perf (v6.66.0):
                            // joinToString lambda pass;
                            // build directly.
                            fun nameLine(
                                prefix: String,
                                ids: List<String>,
                            ): String = buildString {
                                appendEntry(prefix)
                                var first = true
                                for (id in ids) {
                                    if (!first) appendEntry('、')
                                    first = false
                                    appendEntry(appOf(id)?.name ?: id)
                                }
                            }
                            if (record.addedIds.isNotEmptyEntry()) {
                                AppBodyTextEntry(
                                    nameLine("新增：", record.addedIds)
                                )
                            }
                            if (record.updatedIds.isNotEmptyEntry()) {
                                AppBodyTextEntry(
                                    nameLine("更新：", record.updatedIds)
                                )
                            }
                            if (record.removedIds.isNotEmptyEntry()) {
                                AppBodyTextEntry(
                                    nameLine("下架：", record.removedIds)
                                )
                            }
                        }
                    }
                }
            }
            if (state.changeHistory.sizeEntry() > 15) {
                itemEntry(key = "chg-history-expand", contentType = "chg-history-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllHistory = !showAllHistory
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllHistory) {
                                "收起，只看前十五次"
                            } else {
                                "展开全部 " +
                                    state.changeHistory.sizeEntry() + " 次"
                            }
                        )
                    }
                }
            }
            if (state.dataNewlyAddedIds.isNotEmptyEntry()) {
                // witnessed-newly-expand
                // (v10.495.0): title states
                // the batch total, rows past
                // ten expand like every
                // sibling section here; the
                // gone split is only counted
                // once the catalog is loaded,
                // never faked from an empty
                // catalog. In-catalog plus
                // gone sums to the total.
                var witnessedGone = 0
                if (state.apps.isNotEmptyEntry()) {
                    for (id in state.dataNewlyAddedIds) {
                        if (appOf(id) == null) {
                            witnessedGone++
                        }
                    }
                }
                itemEntry(key = "title-newly-log", contentType = "title-newly-log") {
                    SectionTitleEntry(
                        witnessedNewlyTitleText(
                            state.dataNewlyAddedIds
                                .sizeEntry(),
                            showAllWitnessed,
                        )
                    )
                    if (witnessedGone > 0) {
                        AppBodyTextEntry(
                            witnessedNewlyGoneText(
                                witnessedGone
                            ),
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingH4V6
                        )
                    }
                }
                itemsIndexedEntry(
                    if (showAllWitnessed) {
                        state.dataNewlyAddedIds
                    } else {
                        state.dataNewlyAddedIds
                            .takeCachedEntry(10)
                    },
                    key = { index, id -> "newlog-$id-$index" },
                    contentType = { _, _ -> "chg" },
                ) { _, id ->
                    val app = appOf(id)
                    if (app != null) {
                        ChangeAppRowEntry(app, "新收录", onApp)
                    } else {
                        AppBodyTextEntry(
                            "$id（已不在目录里）",
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingH4V6
                        )
                    }
                }
                if (state.dataNewlyAddedIds.sizeEntry() > 10) {
                    itemEntry(key = "newly-log-expand", contentType = "newly-log-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllWitnessed =
                                    !showAllWitnessed
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                if (showAllWitnessed) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                },
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry(
                                witnessedNewlyExpandText(
                                    state.dataNewlyAddedIds
                                        .sizeEntry(),
                                    showAllWitnessed,
                                )
                            )
                        }
                    }
                }
            }
            if (state.catalogCountSnapshots.sizeEntry() >= 2) {
                itemEntry(key = "title-trend", contentType = "title-trend") { SectionTitleEntry("目录规模趋势") }
                itemEntry(key = "trend", contentType = "trend") {
                    // Slim (v6.12.0): remembered.
                    val points = rememberEntry(
                        state.catalogCountSnapshots,
                    ) {
                        // Perf (v10.28.0): re-entry
                        // cache; same record points.
                        trendPointsCached(
                            state.catalogCountSnapshots
                        )
                    }
                    val maxTotal = rememberEntry(points) {
                        // Perf (v10.28.0): same cache
                        // family; same peak.
                        trendMaxCached(points)
                    }
                    GroupCard {
                        AppColumnPaddingH18V14 {
                            AppBodyTextEntry(
                                "最近 ${points.sizeEntry()} 个记录点，" +
                                    "目录从 ${points.firstEntry().count} 个" +
                                    "变到 ${points.lastEntry().count} 个 App。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                            SpacerH12Entry()
                            AppRowSpaced10Bottom(modifier = SharedFillMaxWidth
                                    .horizontalScrollWithScrollbar()) {
                                for (point in points) {
                                    AppColumnCenteredEntry(modifier = Modifier.semanticsEntry {
                                            contentDescription =
                                                formatDateTimeEntry(
                                                    point.dateMillis,
                                                ) + "，目录共 " +
                                                "${point.count} 个 App"
                                        }) {
                                        AppTextEntry(
                                            point.count.toStringEntry(),
                                            style = sharedTextStyleEntry(6, SharedFontWeightBold)
                                        )
                                        SpacerH4Entry()
                                        AppBoxEntry(
                                            modifier = SharedWidth22
                                                .heightEntry(
                                                    (24 + 72 * point.count /
                                                        maxTotal).dpEntry()
                                                )
                                                .thenEntry(sharedClipModifierEntry(
                                                    appSmallShapeEntry()))
                                                .thenEntry(sharedBackgroundModifierEntry(
                                                    appPrimaryColorEntry()))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            itemEntry(key = "footer", contentType = "footer") { SpacerH24Entry() }
        }
    }
    if (confirmClearHistory) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClearHistory = false },
            title = { AppPlainTextEntry("清空变更历史？") },
            text = {
                AppPlainTextEntry(
                    "记下的 ${state.changeHistory.sizeEntry()} 次目录变更" +
                        "会被删掉，当前目录本身不受影响。"
                )
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        state.clearChangeHistoryEntry()
                        confirmClearHistory = false
                    },
                ) { AppPlainTextEntry("清空") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { confirmClearHistory = false },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }
}

/**
 * Home-section customization （首页区块自定义）: reorder with
 * up/down buttons (works with large fonts and screen readers,
 * unlike drag handles) and hide sections, backed by the data
 * layer's HomeSectionsStore. Welcome, freshness, the offline
 * banner and the footer are fixed on purpose.
 */
@Composable
internal fun HomeLayoutScreen(state: StoreState, onBack: () -> Unit) {
    val layout = state.homeLayout
    // home-layout-reset-confirm (v10.330.0)
    var confirmResetLayout by rememberFalseStateEntry()
    // home-hide-all (v10.426.0)
    var confirmHideAllLayout by
        rememberFalseStateEntry()
    var layoutFeedback by rememberNullState<String>()
    // Slim (v6.11.0): counted on every recomposition.
    val visibleCount = rememberEntry(layout) {
        // Perf (v10.33.0): re-entry cache keyed by
        // the layout identity; same number.
        layoutVisibleCached(layout) ?: runEntry {
        // Perf (v6.66.0): count{} lambda pass;
        // count directly. Same number.
        var count = 0
        for (entry in layout) {
            if (entry.visible) count++
        }
        layoutVisibleStore(layout, count)
        count
        }
    }
    AppColumnFillMaxSize {
        SubTopBarEntry("首页区块", onBack)
        AppPageList {
            itemEntry(key = "intro", contentType = "intro") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppHeadlineBoldTextEntry(
                            "首页现在显示 $visibleCount / " +
                                "${layout.sizeEntry()} 个区块",
                            color = appOnPrimaryContainerColorEntry()
                        )
                        AppBodyTextEntry(
                            "用上下箭头一格一格排，或者点「置顶」「置底」一次到位；" +
                                "用开关藏起不看的区块，" +
                                "改完回首页立刻生效。目录状态、" +
                                "离线提示和页脚是固定项，藏不掉，" +
                                "免得把重要状态藏没了。",
                            color = appOnPrimaryContainerColorEntry()
                        )
                        if (visibleCount == 0) {
                            SpacerH8Entry()
                            AppTextEntry(
                                "注意：区块全藏起来了，首页只剩目录状态。" +
                                    "打开任意一个开关就能恢复。",
                                style = sharedTextStyleEntry(1, SharedFontWeightBold),
                                color = appErrorColorEntry()
                            )
                        }
                        // home-show-all (v10.296.0)
                        if (visibleCount <
                            layout.sizeEntry()
                        ) {
                            SpacerH10Entry()
                            AppOutlinedButtonEntry(
                                onClick = {
                                    state.showAllHomeSections()
                                },
                            ) {
                                AppPlainTextEntry(
                                    "全部显示（还有 " +
                                        (layout.sizeEntry() -
                                            visibleCount) +
                                        " 个藏着）"
                                )
                            }
                        }
                        // home-hide-all
                        // (v10.426.0): mirror of
                        // show-all above; only
                        // while something shows,
                        // asks first like reset.
                        if (visibleCount > 0) {
                            SpacerH10Entry()
                            AppOutlinedButtonEntry(
                                onClick = {
                                    confirmHideAllLayout =
                                        true
                                },
                            ) {
                                AppPlainTextEntry(
                                    homeHideAllButtonText(
                                        visibleCount
                                    )
                                )
                            }
                        }
                        // home-layout-reset-confirm
                        // (v10.330.0): reset asks
                        // first with visible/hidden
                        // counts; feedback shows
                        // after the reset lands.
                        if (layoutFeedback != null) {
                            SpacerH8Entry()
                            AppBodySemiBoldTextEntry(
                                layoutFeedback ?: "",
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        SpacerH10Entry()
                        AppOutlinedButtonEntry(
                            onClick = {
                                confirmResetLayout = true
                            },
                        ) { AppPlainTextEntry("恢复默认顺序和显示") }
                    }
                }
            }
            itemsEntry(
                layout,
                key = { "home-section-${it.section.id}" },
                // Sections are big and unlike each
                // other; never reuse one for another.
                contentType = {
                    "home-section-${it.section.id}"
                },
            ) { setting ->
                val section = setting.section
                val index = layout.indexOfEntry(setting)
                val hidden = !setting.visible
                AppCardEntry(
                    modifier = sharedFillAnimateItem(),
                    shape = appLargeShapeEntry(),
                    containerColor = if (hidden) { appSurfaceContainerLowestColor() } else { appSurfaceContainerLowColorEntry() },
                ) {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidthPaddingH14V10,
                    ) {
                        AppTitleBoldTextEntry(
                            "${index + 1}",
                            color = appPrimaryColorEntry(),
                            modifier = SharedWidth28
                        )
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSemiBoldTextEntry(
                                section.label +
                                    if (hidden) "（已隐藏）" else "",
                                color = if (hidden) {
                                    appOnSurfaceVariantColorEntry()
                                } else {
                                    appOnSurfaceColorEntry()
                                }
                            )
                            AppBodyTextEntry(
                                section.description,
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        Column {
                            AppIconButtonEntry(
                                onClick = {
                                    state.moveHomeSectionEntry(section, -1)
                                },
                                enabled = index > 0,
                                modifier = SharedSize48,
                            ) {
                                AppDescribedIconEntry(
                                    IconKeyboardArrowUp,
                                    contentDescription =
                                        "把「${section.label}」往上移"
                                )
                            }
                            AppIconButtonEntry(
                                onClick = {
                                    state.moveHomeSectionEntry(section, 1)
                                },
                                enabled = index < layout.lastIndexEntry(),
                                modifier = SharedSize48,
                            ) {
                                AppDescribedIconEntry(
                                    IconKeyboardArrowDown,
                                    contentDescription =
                                        "把「${section.label}」往下移"
                                )
                            }
                        }
                        AppSwitchEntry(
                            checked = !hidden,
                            onCheckedChange = {
                                state.toggleHomeSectionEntry(section)
                            },
                            modifier = Modifier.semanticsEntry {
                                contentDescription =
                                    "在首页显示「${section.label}」"
                            }
                        )
                    }
                    // home-section-edge
                    // (v10.385.0): pin to the
                    // very top/bottom in one
                    // tap; a side already one
                    // arrow-tap away shows no
                    // button, so head/tail rows
                    // look exactly as before.
                    if (index > 1 ||
                        index <
                        layout.lastIndexEntry() - 1
                    ) {
                        AppRowEntry(
                            modifier =
                                SharedFillMaxWidthPaddingH14V10
                        ) {
                            if (index > 1) {
                                AppTextButtonEntry(
                                    onClick = {
                                        state.moveHomeSectionToEdge(
                                            section, true
                                        )
                                        layoutFeedback =
                                            homeSectionEdgeFeedbackText(
                                                section.label,
                                                true,
                                            )
                                    },
                                    modifier = Modifier
                                        .heightInEntry(
                                            min = 48.dpEntry()
                                        ),
                                ) {
                                    AppIconEntry(
                                        IconKeyboardDoubleArrowUp,
                                        modifier =
                                            SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry(
                                        homeSectionEdgeTopText()
                                    )
                                }
                            }
                            if (index <
                                layout.lastIndexEntry() - 1
                            ) {
                                AppTextButtonEntry(
                                    onClick = {
                                        state.moveHomeSectionToEdge(
                                            section, false
                                        )
                                        layoutFeedback =
                                            homeSectionEdgeFeedbackText(
                                                section.label,
                                                false,
                                            )
                                    },
                                    modifier = Modifier
                                        .heightInEntry(
                                            min = 48.dpEntry()
                                        ),
                                ) {
                                    AppIconEntry(
                                        IconKeyboardDoubleArrowDown,
                                        modifier =
                                            SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry(
                                        homeSectionEdgeBottomText()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            itemEntry(key = "footer", contentType = "footer") { SpacerH24Entry() }
        }
    }

    // home-hide-all (v10.426.0): counts
    // before hiding everything shown;
    // cancel changes nothing, order kept.
    if (confirmHideAllLayout) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmHideAllLayout = false
            },
            title = {
                AppPlainTextEntry("全部隐藏首页区块？")
            },
            text = {
                AppPlainTextEntry(
                    homeHideAllConfirmText(
                        visibleCount,
                        layout.sizeEntry(),
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val shownBefore = visibleCount
                        state.hideAllHomeSections()
                        var shownAfter = 0
                        for (entry in state.homeLayout) {
                            if (entry.visible) {
                                shownAfter++
                            }
                        }
                        layoutFeedback =
                            homeHideAllFeedbackText(
                                shownBefore - shownAfter,
                                shownAfter,
                            )
                        confirmHideAllLayout = false
                    },
                ) { AppPlainTextEntry("全部隐藏") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmHideAllLayout = false
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }
    // home-layout-reset-confirm (v10.330.0):
    // counts before wiping the arranged
    // order; cancel changes nothing.
    if (confirmResetLayout) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmResetLayout = false
            },
            title = {
                AppPlainTextEntry("恢复默认顺序和显示？")
            },
            text = {
                AppPlainTextEntry(
                    homeLayoutResetConfirmText(
                        visibleCount,
                        layout.sizeEntry(),
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        state.resetHomeLayoutEntry()
                        var shownAfterReset = 0
                        for (entry in state.homeLayout) {
                            if (entry.visible) {
                                shownAfterReset++
                            }
                        }
                        layoutFeedback =
                            homeLayoutResetFeedbackText(
                                shownAfterReset
                            )
                        confirmResetLayout = false
                    },
                ) { AppPlainTextEntry("恢复默认") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmResetLayout = false
                    },
                ) { AppPlainTextEntry("先留着") }
            }
        )
    }
}

/**
 * Accessibility large-font card （无障碍大字体专项）: five steps
 * up to 1.8x on top of the system font scale, with a live
 * multi-size preview. Replaces the old three-step picker.
 */
@Composable
internal fun AccessibilityFontCard(state: StoreState) {
    val factor = FontScaleStore.factorFontScaleStoreEntry(state.fontScaleLevel)
    val systemScale = appDensity().fontScale / factor
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconFormatSize,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "字体大小"
                )
                AppBodyTextEntry(
                    "整个商店的字一起变大，立即生效。" +
                        "现在是「${FontScaleStore.labels[state.fontScaleLevel]}」" +
                        "（商店内放大到 " +
                        "${(factor * 100).toIntEntry()}%），" +
                        "叠加在系统字体（约 " +
                        "${(systemScale * 100).toIntEntry()}%）之上。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH10Entry()
        AppFlowRowFillSpaced8 {
            for (level in FontScaleStore.labels.indicesEntry()) {
                val label =
                    FontScaleStore.labels[level]
                AppFilterChipEntry(
                    selected = state.fontScaleLevel == level,
                    onClick = { state.updateFontScaleLevelEntry(level) },
                    label = { AppPlainTextEntry(label) },
                    modifier = Modifier.semanticsEntry {
                        contentDescription = "字体大小 $label"
                    }, border = appFilterChipBorderEntry(true, state.fontScaleLevel == level)
                )
            }
        }
        SpacerH12Entry()
        AppCardEntry(
            modifier = SharedFillMaxWidth,
            shape = appLargeShapeEntry(),
            containerColor = appSurfaceContainerLowColorEntry(),
        ) {
            AppColumnSpaced6(modifier = SharedPadding16) {
                AppHeadlineBoldTextEntry(
                    "预览标题：开源 App 精选"
                )
                AppLargeTextEntry(
                    "预览正文：下载直连作者官方渠道，安装前核对" +
                        "包名和校验值。长文字会自动换行，" +
                        "不会被截断，也不用横着滑才能读完。"
                )
                AppSmallTextEntry(
                    "预览小字：版本、大小、更新时间这类信息" +
                        "也会跟着一起变大。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH8Entry()
        AppBodyTextEntry(
            "字调到最大时，列表名称和介绍会换行显示，" +
                "按钮和开关保持至少 48dp 的可点范围；" +
                "如果某一页还是挤，把字调小一档或横屏看。",
            color = appOnSurfaceVariantColorEntry()
        )
    }
}

/**
 * Download retry policy card （下载重试） for the settings page,
 * backed by data settings the Downloader enforces: retry count
 * and first backoff (doubling, capped at 60s). Changing it
 * applies to the next retry decision, even mid-download.
 */
@Composable
internal fun DownloadRetryCard(state: StoreState) {
    val settings = state.settings
    AppColumnPaddingH18V10 {
        AppCenterRowEntry() {
            AppIconEntry(
                IconRefresh,
                tint = appPrimaryColorEntry()
            )
            SpacerW16Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleTextEntry(
                    "下载失败自动重试"
                )
                AppBodyTextEntry(
                    downloadRetrySummary(settings) +
                        "已下载的部分会保留，重试是接着下，不是重头来。",
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH8Entry()
        AppBodyTextEntry(
            "自动重试几次",
            color = appOnSurfaceVariantColorEntry()
        )
        SpacerH6Entry()
        AppFlowRowFillSpaced8 {
            for (count in downloadRetryCountPresets) {
                AppFilterChipEntry(
                    selected = settings.downloadRetryCount == count,
                    onClick = {
                        state.updateDownloadRetryEntry(
                            count,
                            settings.downloadRetryBackoffSeconds
                        )
                    },
                    label = {
                        AppPlainTextEntry(if (count == 0) "不自动重试" else "$count 次")
                    }, border = appFilterChipBorderEntry(true, settings.downloadRetryCount == count)
                )
            }
        }
        SpacerH8Entry()
        AppBodyTextEntry(
            "第一次重试前等多久（之后每次翻倍，最多 60 秒）",
            color = appOnSurfaceVariantColorEntry()
        )
        SpacerH6Entry()
        AppFlowRowFillSpaced8 {
            for (seconds in downloadRetryBackoffSecondPresets) {
                AppFilterChipEntry(
                    selected =
                        settings.downloadRetryBackoffSeconds == seconds,
                    enabled = settings.downloadRetryCount > 0,
                    onClick = {
                        state.updateDownloadRetryEntry(
                            settings.downloadRetryCount,
                            seconds
                        )
                    },
                    label = { AppPlainTextEntry("$seconds 秒") }, border = appFilterChipBorderEntry(settings.downloadRetryCount > 0, settings.downloadRetryBackoffSeconds == seconds)
                )
            }
        }
        // retry-wait-preview (v10.390.0)
        SpacerH12Entry()
        AppCardEntry(
            modifier = SharedFillMaxWidth,
            shape = appLargeShapeEntry(),
            containerColor = appSurfaceContainerLowColorEntry(),
        ) {
            AppColumnSpaced6(modifier = SharedPadding16) {
                AppTitleSemiBoldTextEntry(
                    retryWaitPreviewTitleText()
                )
                if (settings.downloadRetryCount <= 0) {
                    AppBodyTextEntry(
                        retryWaitOffText(),
                        color = appOnSurfaceVariantColorEntry()
                    )
                } else {
                    for (index in 1..settings.downloadRetryCount
                        .coerceInEntry(0, 5)) {
                        val waitSeconds = retryWaitSeconds(
                            settings.downloadRetryBackoffSeconds,
                            index,
                        )
                        AppCenterRowEntry() {
                            AppBodyTextEntry(
                                retryWaitRowLabelText(index),
                                modifier = sharedWeightEntry(1f)
                            )
                            AppBodySemiBoldTextEntry(
                                retryWaitRowValueText(waitSeconds),
                                color = appPrimaryColorEntry()
                            )
                        }
                        AppLinearProgressEntry(
                            progress = {
                                waitSeconds.toFloat() / 60f
                            },
                            modifier = sharedThenClipEntry(
                                SharedFillMaxWidthHeight8,
                                appExtraSmallShapeEntry()
                            )
                        )
                    }
                    AppBodyTextEntry(
                        retryWaitTotalText(
                            settings.downloadRetryCount,
                            settings.downloadRetryBackoffSeconds,
                        ),
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
        }
    }
}

// Perf (v10.22.0): re-entry caches for the
// ratings page, keyed by the notes list
// identity (any rating/note edit swaps the
// list). UI-thread callers only (composition).
private var ratingsSortedSource:
    List<PersonalAppNote>? = null
private var ratingsSortedCache:
    List<PersonalAppNote>? = null
private var ratingSummarySource:
    List<PersonalAppNote>? = null
private var ratingSummaryCache:
    Triple<Int, Int, Int>? = null

private inline fun ratingsSortedCached(
    notes: List<PersonalAppNote>,
): List<PersonalAppNote> {
    val cached = ratingsSortedCache
    if (cached != null &&
        ratingsSortedSource === notes
    ) {
        return cached
    }
    val list = arrayListEntry(notes)
    list.sortWithEntry(
        ratingNoteComparator
    )
    ratingsSortedSource = notes
    ratingsSortedCache = list
    return list
}

private inline fun ratingSummaryCached(
    notes: List<PersonalAppNote>,
): Triple<Int, Int, Int> {
    val cached = ratingSummaryCache
    if (cached != null &&
        ratingSummarySource === notes
    ) {
        return cached
    }
    var ratedCount = 0
    var notedCount = 0
    var ratingSum = 0
    for (note in notes) {
        if (note.hasRating) {
            ratedCount++
            ratingSum += note.rating
        }
        if (note.hasNote) notedCount++
    }
    val built = tripleEntry(ratedCount, notedCount, ratingSum)
    ratingSummarySource = notes
    ratingSummaryCache = built
    return built
}

// Perf (v10.28.0): re-entry caches for the
// catalog-size trend points and peak, keyed by
// the snapshot list identity. Same points and
// peak. UI-thread callers only (composition).
private var trendSnapshotsSource: List<
    com.tuxunopen.android.data
        .CatalogCountSnapshot>? = null
private var trendPointsCache: List<
    com.tuxunopen.android.data
        .CatalogCountSnapshot>? = null
private var trendMaxSource: List<
    com.tuxunopen.android.data
        .CatalogCountSnapshot>? = null
private var trendMaxCache: Int? = null

private inline fun trendPointsCached(
    snapshots: List<
        com.tuxunopen.android.data
            .CatalogCountSnapshot>,
): List<com.tuxunopen.android.data
    .CatalogCountSnapshot> {
    val cached = trendPointsCache
    if (cached != null &&
        trendSnapshotsSource === snapshots
    ) {
        return cached
    }
    val built = snapshots.takeLastEntry(14)
    trendSnapshotsSource = snapshots
    trendPointsCache = built
    return built
}

private inline fun trendMaxCached(
    points: List<
        com.tuxunopen.android.data
            .CatalogCountSnapshot>,
): Int {
    val cached = trendMaxCache
    if (cached != null && trendMaxSource === points) {
        return cached
    }
    val built = points.maxOfEntry { it.count }
        .coerceAtLeastEntry(1)
    trendMaxSource = points
    trendMaxCache = built
    return built
}

// Perf (v10.33.0): re-entry cache for the home
// layout visible-section count, keyed by the layout
// identity; same number. UI thread only.
private var layoutVisibleSource: Any? = null
private var layoutVisibleCache: Int? = null

private inline fun layoutVisibleCached(layout: Any): Int? {
    val cached = layoutVisibleCache
    return if (cached != null &&
        layoutVisibleSource === layout
    ) {
        cached
    } else {
        null
    }
}

private inline fun layoutVisibleStore(layout: Any, built: Int) {
    layoutVisibleSource = layout
    layoutVisibleCache = built
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val ratingNoteComparator =
    compareByDescending<PersonalAppNote> { it.rating }
        .thenByDescending { it.updatedAtMillis }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun ChangeAppRowDirect(
    app: CatalogApp,
    badge: String,
    onApp: (CatalogApp) -> Unit,
) {
    ChangeAppRow(app, badge, onApp)
}

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun ChangeAppRowEntry(
    app: CatalogApp,
    badge: String,
    onApp: (CatalogApp) -> Unit,
) =
    ChangeAppRowDirect(app, badge, onApp)
