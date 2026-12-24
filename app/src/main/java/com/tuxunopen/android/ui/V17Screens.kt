@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.AutoUpdateWindowPreset
import com.tuxunopen.android.data.StoreSettings

import com.tuxunopen.android.data.evaluateNowAutoUpdatePolicyEntry
import com.tuxunopen.android.data.matchingPresetAutoUpdatePolicyEntry
import com.tuxunopen.android.data.summaryAutoUpdatePolicyEntry

import com.tuxunopen.android.data.distributionSliceEntry
import com.tuxunopen.android.data.publishedAgeDaysEntry

import com.tuxunopen.android.data.todayEpochDayEntry
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.favGroupCopyFeedbackText
import com.tuxunopen.android.data.vizExtremeTitleText
import com.tuxunopen.android.data.vizExtremeTrailingText
import com.tuxunopen.android.data.vizOtherTailHeadText
import com.tuxunopen.android.data.vizOtherTailHintText
import com.tuxunopen.android.data.vizEmptySliceText
import com.tuxunopen.android.data.vizExpandAllSlicesText
import com.tuxunopen.android.data.dropEntry
import com.tuxunopen.android.data.pendingSizeBreakdownText
import com.tuxunopen.android.data.policyPendingExcludedText
import com.tuxunopen.android.data.policyManualConfirmText
import com.tuxunopen.android.data.policyManualQueuedText
import com.tuxunopen.android.data.policyPendingEmptyText
import com.tuxunopen.android.data.updatesAllConfirmButtonText
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.favGroupCopyFailedText
import com.tuxunopen.android.data.favUngroupedCopyFeedbackText
import com.tuxunopen.android.data.favShareBreakdownText
import com.tuxunopen.android.data.favShareMissingListText
import com.tuxunopen.android.data.favShareFieldOverText
import com.tuxunopen.android.data.favGroupStaleText
import com.tuxunopen.android.data.favShareExpandText
import com.tuxunopen.android.data.qrCodeFavCaption
import com.tuxunopen.android.data.qrCodeFavTooLongText
import com.tuxunopen.android.data.qrScanFilledText
import com.tuxunopen.android.data.qrScanLinkText
import com.tuxunopen.android.data.qrScanNotFoundText
import com.tuxunopen.android.data.qrScanOtherText
import com.tuxunopen.android.data.qrScanUnreadableText
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.tuxunopen.android.data.sortedEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.SharedDownloadIdle

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry

import com.tuxunopen.android.data.arrayListEntry

import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendLineEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.lengthEntry

import com.tuxunopen.android.data.SharedFavoriteImportItemStatusNew
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.mutableStateEntry

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.DividerDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.tuxunopen.android.data.AutoUpdatePolicy
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.DistributionSlice
import com.tuxunopen.android.data.FavoriteImportItemStatus
import com.tuxunopen.android.data.FavoriteImportPreview
import com.tuxunopen.android.data.FavoriteImportPreviewItem
import com.tuxunopen.android.data.FavoritesShare
import com.tuxunopen.android.data.autoUpdateWindowPresets
import com.tuxunopen.android.data.CatalogDistributionStats
import com.tuxunopen.android.data.catalogDistributionStats
import com.tuxunopen.android.data.foldOtherSlices
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.sortByEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.startsWithEntry
import com.tuxunopen.android.data.equalsIgnoreCaseEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.orEmptyEntry
import com.tuxunopen.android.data.forEachEntry
import com.tuxunopen.android.data.forEachIndexedEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.mutableListOfEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.runEntry
import com.tuxunopen.android.data.coerceAtMostEntry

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
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPadding18 { content() }
    }
}

private inline fun sharePlainText(
    context: Context,
    title: String,
    text: String,
) {
    context.safeStartActivityEntry(
        createChooserEntry(
            sendIntentEntry().applyEntry {
                type = "text/plain"
                putExtra(SharedIntentExtraText, text)
            },
            title,
        )
    )
}

/** Compact tappable app line used inside preview/chart cards. */
@Composable
private fun CompactAppRow(
    app: CatalogApp,
    trailing: String,
    onApp: (CatalogApp) -> Unit,
) {
    AppCenterRowEntry(
        modifier = SharedFillMaxWidth
            .clickableEntry(role = SharedRoleButton) { onApp(app) }
            .thenEntry(SharedPaddingVertical6),
    ) {
        AppIconEntry(app, size = 36)
        SpacerW12Entry()
        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
            AppTitleSmallTextEntry(app.name, maxLines = 1, overflow = SharedOverflowEllipsis)
            if (app.intro.isNotBlankEntry()) {
                AppSmallTextEntry(
                    app.intro,
                    color = appOnSurfaceVariantColorEntry(),
                    maxLines = 2,
                    overflow = SharedOverflowEllipsis
                )
            }
        }
        SpacerW8Entry()
        AppSmallTextEntry(
            trailing,
            color = appOnSurfaceVariantColorEntry()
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
    val rows = arrayListEntry<Pair<String, CatalogApp>>(apps.sizeEntry().coerceAtMostEntry(512))
    for (app in apps) {
        if (app.id in favorites) {
            rows.addEntry(app.name.lowercaseEntry() to app)
        }
    }
    rows.sortByEntry { it.firstEntry() }
    val sorted = arrayListEntry<CatalogApp>(rows.sizeEntry())
    for (row in rows) sorted.addEntry(row.secondEntry())
    favShareApps = apps
    favShareFavorites = favorites
    favShareCache = sorted
    return sorted
}

@Composable
internal fun FavoritesShareScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    val favoriteApps = rememberEntry(state.apps, state.favorites) {
        favoriteAppsCached(state.apps, state.favorites)
    }
    var shareTitle by rememberSaveableEntry {
        mutableStateEntry("我的收藏")
    }
    var shareNote by rememberSaveableEmptyStringStateEntry()
    var importText by rememberEmptyStringStateEntry()
    var preview by rememberEntry {
        mutableStateEntry<FavoriteImportPreview?>(null)
    }
    var selectedIds by rememberEmptyStringSetStateEntry()
    var error by rememberNullState<String>()
    var note by rememberNullState<String>()
    var confirmReplace by rememberFalseStateEntry()
    // qr-code (v10.529.0): favorites
    // short-code QR dialog.
    var showFavQr by rememberFalseStateEntry()
    // qr-scan-image (v10.535.0): pick a
    // QR image a friend sent and decode
    // it on-device into the import box.
    // Only a favorites short code fills
    // the box; recognizing never imports
    // by itself, preview still decides.
    val qrImageLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts
                .OpenDocument(),
        ) { uri ->
            if (uri != null) {
                val decoded = decodeQrImageText(
                    context, uri
                )
                val text =
                    decoded?.trimEntry() ?: ""
                when {
                    decoded == null -> {
                        error =
                            qrScanUnreadableText()
                        note = null
                    }
                    text.isEmptyEntry() -> {
                        error =
                            qrScanNotFoundText()
                        note = null
                    }
                    text.startsWithEntry(
                        "TUXUNOPEN-FAV1:"
                    ) -> {
                        importText =
                            text.takeEntry(4_000_000)
                        preview = null
                        error = null
                        note = qrScanFilledText()
                    }
                    text.startsWithEntry(
                        "http://"
                    ) || text.startsWithEntry(
                        "https://"
                    ) -> {
                        error = qrScanLinkText()
                        note = null
                    }
                    else -> {
                        error = qrScanOtherText()
                        note = null
                    }
                }
                hapticsTickEntry()
            }
        }
    // fav-group-copy (v10.320.0): feedback
    // shown inside the group card itself,
    // where the copy button was tapped.
    var groupFeedback by rememberNullState<String>()
    // Slim (v5.3.0): favorites list defaults to first 20;
    // share/import still cover every favorite.
    var showAllFavShare by rememberSaveableFalseStateEntry()
    // Slim (v5.5.0): import preview listed every item;
    // new defaults to 15, duplicates to 10. Select-all
    // still covers every new item.
    var showAllImportNew by rememberSaveableFalseStateEntry()
    var showAllImportOther by rememberSaveableFalseStateEntry()
    // Slim (v6.8.0): the import preview's new/other
    // filters ran uncached inside the list scope on
    // every recomposition, and each preview row
    // scanned the whole catalog for its app. One
    // remembered partition plus an id index now serve
    // both; selection and wording unchanged.
    val importPartition = rememberEntry(preview) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the preview identity; same two lists.
        importPartitionCached(preview) ?: runEntry {
        val newItems =
            mutableListOfEntry<FavoriteImportPreviewItem>()
        val otherItems =
            mutableListOfEntry<FavoriteImportPreviewItem>()
        for (item in preview?.items.orEmptyEntry()) {
            if (item.status ==
                SharedFavoriteImportItemStatusNew
            ) {
                newItems.addEntry(item)
            } else {
                otherItems.addEntry(item)
            }
        }
        val builtPartition = newItems to otherItems
        importPartitionStore(preview, builtPartition)
        builtPartition
        }
    }
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    // Perf (v10.34.0): first-twenty cached by
    // the favorites list identity; it used to
    // re-copy on every recomposition. Same rows.
    val shownFavApps = favShareShownCached(
        favoriteApps, showAllFavShare
    )
    // fav-ungrouped-share (v10.413.0):
    // favorites in no group, counted the
    // same way the data layer counts
    // appIdsInGroup(null), so the row
    // count matches the shared list.
    val ungroupedFavCount = rememberEntry(
        state.favorites, state.favoriteGroups
    ) {
        val grouped = linkedHashSetEntry<String>()
        for (group in state.favoriteGroups) {
            for (id in group.appIds) {
                grouped.addEntry(id)
            }
        }
        var count = 0
        for (id in state.favorites) {
            if (id !in grouped) count++
        }
        count
    }
    // fav-share-counts (v10.485.0):
    // header, buttons and short code
    // count every favorite, the same
    // list share/copy send; the rows
    // below list only the found ones.
    val totalFavCount = state.favorites.sizeEntry()
    val foundFavCount = favoriteApps.sizeEntry()
    val missingFavCount = totalFavCount - foundFavCount
    val catalogLoaded = state.apps.isNotEmptyEntry()

    fun buildPreview() {
        error = null
        note = null
        try {
            val result = FavoritesShare.preview(
                context, importText, state.apps
            )
            preview = result
            selectedIds = linkedHashSetEntry(result.newIds)
            hapticsTickEntry()
        } catch (e: IllegalArgumentException) {
            preview = null
            error = e.messageEntry() ?: "导入内容读不懂，请粘贴分享的完整文本。"
            hapticsTickEntry()
        }
    }

    fun applyImport(replace: Boolean) {
        try {
            val result = FavoritesShare.applyImport(
                context = context,
                text = importText,
                catalog = state.apps,
                replace = replace,
                selectedIds = if (replace) null else selectedIds
            )
            state.refreshFavoritesEntry()
            note = result.summary
            preview = null
            importText = ""
            error = null
            hapticsDoubleClickEntry()
        } catch (e: IllegalArgumentException) {
            error = e.messageEntry() ?: "导入没成功，收藏没有被改动。"
            hapticsTickEntry()
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("收藏夹分享", onBack)
        AppPageList {
            itemEntry(key = "fav-share-head", contentType = "fav-share-head") {
                V17Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconFavorite,
                            tint = appPrimaryColorEntry(),
                            modifier = SharedSize28
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            "我的收藏夹 · 共 " +
                                totalFavCount.toString() + " 个"
                        )
                    }
                    SpacerH8Entry()
                    val breakdownText = favShareBreakdownText(
                        totalFavCount,
                        foundFavCount,
                        catalogLoaded,
                    )
                    if (breakdownText != null) {
                        AppBodyTextEntry(
                            breakdownText,
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH8Entry()
                    }
                    AppBodyTextEntry(
                        "分享出去的是收藏清单（App 名字、id" +
                            if (state.favoriteGroups.isEmptyEntry()) {
                                "），不含安装包。"
                            } else {
                                "，加上 ${state.favoriteGroups.sizeEntry()} 个分组），" +
                                    "不含安装包。"
                            },
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH12Entry()
                    AppOutlinedTextFieldEntry(
                        value = shareTitle,
                        // Cap (v10.6.0): rememberSaveable
                        // field; same ceiling as the
                        // other search/title fields.
                        onValueChange = {
                            shareTitle = it.takeEntry(100)
                        },
                        label = { AppPlainTextEntry("收藏夹标题") },
                        singleLine = true,
                        modifier = SharedFillMaxWidth
                    )
                    val titleOverText = favShareFieldOverText(
                        "标题",
                        shareTitle.trimEntry().lengthEntry(),
                        60,
                    )
                    if (titleOverText != null) {
                        SpacerH6Entry()
                        AppSmallTextEntry(
                            titleOverText,
                            color = appErrorColorEntry()
                        )
                    }
                    SpacerH10Entry()
                    AppOutlinedTextFieldEntry(
                        value = shareNote,
                        onValueChange = {
                            shareNote = it.takeEntry(500)
                        },
                        label = { AppPlainTextEntry("给朋友的一句话（可不填）") },
                        modifier = SharedFillMaxWidth
                    )
                    val noteOverText = favShareFieldOverText(
                        "留言",
                        shareNote.trimEntry().lengthEntry(),
                        300,
                    )
                    if (noteOverText != null) {
                        SpacerH6Entry()
                        AppSmallTextEntry(
                            noteOverText,
                            color = appErrorColorEntry()
                        )
                    }
                    SpacerH12Entry()
                    AppRowSpaced10 {
                        AppButtonEntry(
                            onClick = {
                                sharePlainTextEntry(
                                    context,
                                    "分享我的收藏夹",
                                    FavoritesShare.shareTextForAll(
                                        context,
                                        state.apps,
                                        title = shareTitle
                                            .ifBlankDirect { "我的收藏" },
                                        note = shareNote,
                                    )
                                )
                                hapticsTickEntry()
                            },
                            enabled = state.favorites.isNotEmptyEntry(),
                        ) {
                            AppIconEntry(IconShare)
                            SpacerW8Entry()
                            AppPlainTextEntry("分享收藏夹")
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                note = if (tryCopyTextEntry(
                                        clipboard,
                                        FavoritesShare.exportAllJson(
                                            context,
                                            state.apps,
                                            title = shareTitle
                                                .ifBlankDirect { "我的收藏" },
                                            note = shareNote,
                                        )
                                    )
                                ) {
                                    "收藏夹清单已复制，粘贴给朋友就行。"
                                } else {
                                    "复制失败，文本太长或剪贴板忙，改用分享。"
                                }
                                hapticsTickEntry()
                            },
                            enabled = state.favorites.isNotEmptyEntry(), borderEnabled = state.favorites.isNotEmptyEntry(),
                        ) {
                            AppIconEntry(
                                IconContentCopy
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("复制清单")
                        }
                    }
                    SpacerH10Entry()
                    AppOutlinedButtonEntry(
                        onClick = {
                            val copiedCode = tryCopyTextEntry(
                                clipboard,
                                FavoritesShare.compactCodeFavoritesShareEntry(
                                        // fav-share-counts
                                        // (v10.485.0): same
                                        // sorted favorite
                                        // ids share/copy
                                        // send, catalog or
                                        // not.
                                        state.favorites.sortedEntry(),
                                )
                            )
                            note = if (copiedCode) {
                                "短码已复制：一行名单，" +
                                    "朋友粘贴到收藏分享页就能导入，" +
                                    "也能拿去做二维码。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            hapticsTickEntry()
                        },
                        enabled = state.favorites.isNotEmptyEntry(),
                        modifier = SharedFillMaxWidth, borderEnabled = state.favorites.isNotEmptyEntry(),
                    ) {
                        AppIconEntry(
                            IconContentCopy
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("复制收藏短码（一行）")
                    }
                    SpacerH10Entry()
                    // qr-code (v10.529.0):
                    // the copy feedback above
                    // always said the short
                    // code could be turned
                    // into a QR code elsewhere;
                    // now the store encodes
                    // the same sorted-ids code
                    // itself. Over capacity
                    // the dialog refuses in
                    // words, never a blur.
                    AppOutlinedButtonEntry(
                        onClick = {
                            note = null
                            showFavQr = true
                            hapticsTickEntry()
                        },
                        enabled =
                            state.favorites
                                .isNotEmptyEntry(),
                        modifier = SharedFillMaxWidth,
                        borderEnabled =
                            state.favorites
                                .isNotEmptyEntry(),
                    ) {
                        AppIconEntry(IconQrCode)
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            "生成收藏二维码"
                        )
                    }
                    if (showFavQr) {
                        val favCode = FavoritesShare
                            .compactCodeFavoritesShareEntry(
                                state.favorites
                                    .sortedEntry(),
                            )
                        QrCodeDialog(
                            title = "扫码导入我的收藏",
                            content = favCode,
                            caption =
                                qrCodeFavCaption(
                                    totalFavCount
                                ),
                            copyLabel = "复制短码",
                            isLink = false,
                            fileName =
                                "tuxunopen-favorites-qr.png",
                            tooLongText =
                                qrCodeFavTooLongText(
                                    totalFavCount,
                                    favCode.length,
                                ),
                            onDismiss = {
                                showFavQr = false
                            },
                        )
                    }
                }
            }
            if (state.favoriteGroups.isNotEmptyEntry()) {
                itemEntry(key = "fav-share-groups", contentType = "fav-share-groups") {
                    V17Card {
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconFolder,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW10Entry()
                            AppTitleBoldTextEntry(
                                "只分享某一个分组"
                            )
                        }
                        SpacerH8Entry()
                        state.favoriteGroups.forEachEntry { group ->
                            // fav-share-counts
                            // (v10.485.0): row and
                            // feedback count the
                            // members still in
                            // favorites, the same
                            // list the share sends.
                            var effectiveCount = 0
                            for (memberId in group.appIds) {
                                if (memberId in state.favorites) {
                                    effectiveCount++
                                }
                            }
                            val staleText = favGroupStaleText(
                                group.appIds.sizeEntry() -
                                    effectiveCount
                            )
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPaddingV4,
                            ) {
                                AppColumnEntry(
                                    modifier = sharedWeightEntry(1f)
                                ) {
                                    AppBodyTextEntry(
                                        group.name + "（" +
                                            effectiveCount.toString() +
                                            " 个）"
                                    )
                                    if (staleText != null) {
                                        AppSmallTextEntry(
                                            staleText,
                                            color = appOnSurfaceVariantColorEntry()
                                        )
                                    }
                                }
                                // fav-group-copy
                                // (v10.320.0): copy
                                // this group's list
                                // text, the same text
                                // the share button
                                // sends; feedback in
                                // the group card.
                                AppTextButtonEntry(
                                    onClick = {
                                        groupFeedback = try {
                                            if (tryCopyTextEntry(
                                                    clipboard,
                                                    FavoritesShare
                                                        .shareTextForGroup(
                                                            context,
                                                            group.id,
                                                            state.apps,
                                                        )
                                                )
                                            ) {
                                                favGroupCopyFeedbackText(
                                                    group.name,
                                                    effectiveCount,
                                                )
                                            } else {
                                                favGroupCopyFailedText()
                                            }
                                        } catch (
                                            e: IllegalArgumentException
                                        ) {
                                            e.messageEntry()
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconContentCopy,
                                        modifier = SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("复制")
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        try {
                                            sharePlainTextEntry(
                                                context,
                                                "分享分组「${group.name}」",
                                                FavoritesShare
                                                    .shareTextForGroup(
                                                        context,
                                                        group.id,
                                                        state.apps,
                                                    )
                                            )
                                        } catch (
                                            e: IllegalArgumentException
                                        ) {
                                            error = e.messageEntry()
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconShare,
                                        modifier = SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("分享")
                                }
                            }
                        }
                        // fav-ungrouped-share
                        // (v10.413.0): ungrouped
                        // favorites get their own
                        // copy/share row, wired to
                        // the existing
                        // shareTextForGroup(null).
                        // Only when groups exist
                        // and something is actually
                        // ungrouped; with no groups
                        // the whole-favorites share
                        // above already is this list.
                        if (ungroupedFavCount > 0) {
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPaddingV4,
                            ) {
                                AppBodyTextEntry(
                                    "未分组（" +
                                        ungroupedFavCount
                                            .toString() +
                                        " 个）",
                                    modifier = sharedWeightEntry(1f)
                                )
                                AppTextButtonEntry(
                                    onClick = {
                                        groupFeedback = try {
                                            if (tryCopyTextEntry(
                                                    clipboard,
                                                    FavoritesShare
                                                        .shareTextForGroup(
                                                            context,
                                                            null,
                                                            state.apps,
                                                        )
                                                )
                                            ) {
                                                favUngroupedCopyFeedbackText(
                                                    ungroupedFavCount,
                                                )
                                            } else {
                                                favGroupCopyFailedText()
                                            }
                                        } catch (
                                            e: IllegalArgumentException
                                        ) {
                                            e.messageEntry()
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconContentCopy,
                                        modifier = SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("复制")
                                }
                                AppTextButtonEntry(
                                    onClick = {
                                        try {
                                            sharePlainTextEntry(
                                                context,
                                                "分享未分组收藏",
                                                FavoritesShare
                                                    .shareTextForGroup(
                                                        context,
                                                        null,
                                                        state.apps,
                                                    )
                                            )
                                        } catch (
                                            e: IllegalArgumentException
                                        ) {
                                            error = e.messageEntry()
                                        }
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconShare,
                                        modifier = SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry("分享")
                                }
                            }
                        }
                        val currentGroupFeedback =
                            groupFeedback
                        if (currentGroupFeedback != null) {
                            SpacerH8Entry()
                            AppBodyTextEntry(
                                currentGroupFeedback,
                                color = appPrimaryColorEntry()
                            )
                        }
                    }
                }
            }
            if (totalFavCount <= 0) {
                itemEntry(key = "fav-share-empty", contentType = "fav-share-empty") {
                    EmptyStateEntry(
                        icon = IconFavorite,
                        title = "收藏夹还是空的",
                        subtitle = "在 App 详情页点收藏，这里就能把整个" +
                            "收藏夹分享给朋友；也可以直接在下面粘贴" +
                            "朋友分享的清单导入。"
                    )
                }
            } else if (favoriteApps.isEmptyEntry()) {
                itemEntry(key = "fav-share-missing", contentType = "fav-share-missing") {
                    SectionTitleEntry("收藏夹里有什么")
                    V17Card {
                        AppBodyTextEntry(
                            favShareMissingListText(
                                totalFavCount,
                                catalogLoaded,
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
            } else {
                itemEntry(key = "fav-share-list-title", contentType = "fav-share-list-title") {
                    SectionTitleEntry("收藏夹里有什么")
                }
                itemsEntry(shownFavApps, key = { "fav-${it.listKey}" }, contentType = { "app" }) { app ->
                    V17Card {
                        CompactAppRowEntry(
                            app,
                            trailing = app.versionName + " · " +
                                formatSizeEntry(app.apkSize),
                            onApp = onApp
                        )
                    }
                }
            }
            if (favoriteApps.sizeEntry() > 20) {
                itemEntry(key = "fav-share-expand", contentType = "fav-share-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllFavShare = !showAllFavShare
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            favShareExpandText(
                                foundFavCount,
                                missingFavCount,
                                showAllFavShare,
                            )
                        )
                    }
                }
            }
            itemEntry(key = "fav-import", contentType = "fav-import") {
                SectionTitleEntry("导入别人的收藏夹")
                V17Card {
                    AppBodyTextEntry(
                        "把朋友分享的整段文字粘贴进来，先预览再决定" +
                            "导入哪些。合并导入不会动你现在的收藏；" +
                            "目录里没有的 App 会单独列出来并跳过。" +
                            "一次最多导入 10000 个收藏。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH12Entry()
                    AppOutlinedTextFieldEntry(
                        value = importText,
                        onValueChange = {
                            // Paste cap (v10.508.0):
                            // 4M chars, so a share text
                            // carrying up to 10000
                            // favorites fits whole
                            // instead of truncating.
                            importText = it.takeEntry(4_000_000)
                            preview = null
                            error = null
                        },
                        label = { AppPlainTextEntry("粘贴收藏夹分享文本") },
                        modifier = SharedFillMaxWidthHeightIn110To220
                    )
                    SpacerH10Entry()
                    AppFlowRowSpaced8 {
                        AppOutlinedButtonEntry(
                            onClick = {
                                val pasted = clipboard.getText()?.text
                                if (pasted.isNullOrBlankEntry()) {
                                    error = "剪贴板里没有文字，" +
                                        "先复制朋友分享的清单再回来。"
                                } else if (pasted.lengthEntry() > 4_000_000) {
                                    error = "剪贴板里的内容太长了，" +
                                        "不像分享的收藏清单，先确认复制对了。"
                                } else {
                                    importText = pasted
                                    preview = null
                                    error = null
                                }
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconContentPaste
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("从剪贴板粘贴")
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                error = null
                                note = null
                                qrImageLauncher.launch(
                                    arrayOf(
                                        "image/*"
                                    )
                                )
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconQrCode
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                "从图片识别二维码"
                            )
                        }
                        AppButtonEntry(
                            onClick = { buildPreview() },
                            enabled = importText.isNotBlankEntry(),
                        ) {
                            AppPlainTextEntry("预览导入内容")
                        }
                    }
                    val currentError = error
                    if (currentError != null) {
                        SpacerH10Entry()
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconErrorOutline,
                                tint = appErrorColorEntry()
                            )
                            SpacerW8Entry()
                            AppBodyTextEntry(
                                currentError,
                                color = appErrorColorEntry()
                            )
                        }
                    }
                    val currentNote = note
                    if (currentNote != null) {
                        SpacerH10Entry()
                        AppCenterRowEntry() {
                            AppIconEntry(
                                IconCheckCircle,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW8Entry()
                            AppBodyTextEntry(
                                currentNote
                            )
                        }
                    }
                }
            }
            val currentPreview = preview
            if (currentPreview != null) {
                itemEntry(key = "fav-import-preview", contentType = "fav-import-preview") {
                    V17Card {
                        AppTitleBoldTextEntry(
                            currentPreview.title.ifBlankDirect { "导入预览" }
                        )
                        if (currentPreview.note.isNotBlankEntry()) {
                            SpacerH4Entry()
                            AppBodyTextEntry(
                                currentPreview.note
                            )
                        }
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            currentPreview.summary +
                                if (currentPreview.exportedAtMillis != null &&
                                    currentPreview.exportedAtMillis > 0
                                ) {
                                    "。导出于 " + formatDateTimeEntry(
                                        currentPreview.exportedAtMillis,
                                    ) + "。"
                                } else {
                                    "。"
                                },
                            color = appOnSurfaceVariantColorEntry()
                        )
                        if (currentPreview.groups.isNotEmptyEntry()) {
                            SpacerH8Entry()
                            currentPreview.groups.forEachEntry { group ->
                                AppBodyTextEntry(
                                    "· ${group.summary}"
                                )
                            }
                        }
                    }
                }
                val newItems = importPartition.firstEntry()
                if (newItems.isNotEmptyEntry()) {
                    itemEntry(key = "fav-import-new-title", contentType = "fav-import-new-title") {
                        AppCenterRowEntry() {
                            AppTitleBoldTextEntry(
                                "将新增的（勾选才导入）",
                                modifier = sharedWeightEntry(1f)
                            )
                            AppTextButtonEntry(
                                onClick = {
                                    selectedIds = if (
                                        selectedIds.sizeEntry() == newItems.sizeEntry()
                                    ) {
                                        emptySetEntry()
                                    } else {
                                        // Perf (v6.66.0):
                                        // map + toSet copied
                                        // twice; fill directly.
                                        runEntry {
                                            val out =
                                                linkedHashSetEntry<String>(
                                                    newItems.sizeEntry() * 2
                                                )
                                            for (item in newItems) {
                                                out.addEntry(item.appId)
                                            }
                                            out
                                        }
                                    }
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    if (selectedIds.sizeEntry() == newItems.sizeEntry()) {
                                        "全不选"
                                    } else {
                                        "全选"
                                    }
                                )
                            }
                        }
                    }
                    val shownNewItems = if (showAllImportNew) {
                        newItems
                    } else {
                        newItems.takeCachedEntry(15)
                    }
                    itemsIndexedEntry(shownNewItems, key = { index, item -> "import-new-${item.appId}" + "-$index" }, contentType = { _, _ -> "app" }) { _,
                        item ->
                        val app = appById[item.appId]
                        V17Card {
                            AppCenterRowEntry() {
                                AppCheckboxEntry(
                                    checked = item.appId in selectedIds,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked) {
                                            selectedIds + item.appId
                                        } else {
                                            selectedIds - item.appId
                                        }
                                        hapticsTickEntry()
                                    },
                                    modifier = Modifier.semanticsEntry {
                                        contentDescription =
                                            "导入${item.displayName}"
                                    }
                                )
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    if (app != null) {
                                        CompactAppRowEntry(
                                            app,
                                            trailing = listOfNotNull(
                                                item.groupName,
                                                formatSizeEntry(app.apkSize),
                                            ).joinEntry(" · "),
                                            onApp = onApp
                                        )
                                    } else {
                                        AppTitleSmallTextEntry(item.displayName)
                                        AppSmallTextEntry(
                                            item.appId,
                                            color = appOnSurfaceVariantColorEntry()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (newItems.sizeEntry() > 15) {
                    itemEntry(key = "fav-import-new-expand", contentType = "fav-import-new-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllImportNew = !showAllImportNew
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllImportNew) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        newItems.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
                val otherItems = importPartition.secondEntry()
                if (otherItems.isNotEmptyEntry()) {
                    itemEntry(key = "fav-import-other", contentType = "fav-import-other") {
                        V17Card {
                            AppTitleBoldTextEntry(
                                "不会重复导入的 ${otherItems.sizeEntry()} 个"
                            )
                            SpacerH6Entry()
                            val shownOtherItems =
                                if (showAllImportOther) {
                                    otherItems
                                } else {
                                    otherItems.takeCachedEntry(10)
                                }
                            shownOtherItems.forEachEntry { item ->
                                AppCenterRowEntry(
                                    modifier = SharedFillMaxWidthPaddingV4,
                                ) {
                                    AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                        AppBodyTextEntry(
                                            item.displayName
                                        )
                                        if (item.groupName != null) {
                                            AppSmallTextEntry(
                                                "分组：${item.groupName}",
                                                color = appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                    }
                                    AppSmallTextEntry(
                                        item.status.label,
                                        color = if (
                                            item.status ==
                                            FavoriteImportItemStatus
                                                .UNKNOWN_IN_CATALOG
                                        ) {
                                            appErrorColorEntry()
                                        } else {
                                            appOnSurfaceVariantColorEntry()
                                        }
                                    )
                                }
                            }
                            if (otherItems.sizeEntry() > 10) {
                                AppTextButtonEntry(
                                    onClick = {
                                        showAllImportOther =
                                            !showAllImportOther
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppPlainTextEntry(
                                        if (showAllImportOther) {
                                            "收起，只看前十个"
                                        } else {
                                            "展开全部 " +
                                                otherItems.sizeEntry() +
                                                " 个"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                itemEntry(key = "fav-import-actions", contentType = "fav-import-actions") {
                    V17Card {
                        AppBodyTextEntry(
                            "合并导入只加勾选的 ${selectedIds.sizeEntry()} 个，" +
                                "分组随勾选的成员一起进来，" +
                                "不动现在的收藏。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH12Entry()
                        AppRowSpaced10 {
                            AppButtonEntry(
                                onClick = { applyImport(replace = false) },
                                enabled = selectedIds.isNotEmptyEntry(),
                            ) {
                                AppPlainTextEntry("合并导入勾选的")
                            }
                            AppOutlinedButtonEntry(
                                onClick = { confirmReplace = true },
                            ) {
                                AppPlainTextEntry("替换全部收藏")
                            }
                        }
                    }
                }
            }
            itemEntry(key = "fav-share-tail", contentType = "fav-share-tail") {
                SpacerH24Entry()
            }
        }
    }
    if (confirmReplace) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmReplace = false },
            title = { AppPlainTextEntry("替换全部收藏？") },
            text = {
                AppPlainTextEntry(
                    "现在的 ${state.favorites.sizeEntry()} 个收藏和 " +
                        "${state.favoriteGroups.sizeEntry()} 个分组会被这份" +
                        "清单整体替换，勾选状态不算数，" +
                        "目录里没有的会跳过。这个操作不能撤销。"
                )
            },
            confirmButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmReplace = false
                        applyImport(replace = true)
                    },
                ) { AppPlainTextEntry("确认替换") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmReplace = false }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
}

// ---------------------------------------------------------------------
// 更新策略（自动更新组合：时段 / 充电 / Wi-Fi）
// ---------------------------------------------------------------------

@Composable
internal fun UpdatePolicyScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val settings = state.settings
    var checkTick by rememberZeroIntStateEntry()
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val decision = rememberEntry(settings, checkTick) {
        AutoUpdatePolicy.evaluateNowAutoUpdatePolicyEntry(context, settings)
    }
    val pending = rememberEntry(state.apps, state.installedTick, checkTick) {
        state.pendingUpdateAppsEntry()
    }
    // Perf (v6.51.0): re-summed on every recomposition;
    // pending is already remembered, cache on it.
    val pendingBytes = rememberEntry(pending) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the pending list identity; same total.
        pendingBytesCached(pending) ?: runEntry {
        // Perf (v6.66.0): sumOf lambda pass; add
        // directly. Same total.
        var total = 0L
        for (app in pending) {
            total += app.apkSize.coerceAtLeastEntry(0L)
        }
        pendingBytesStore(pending, total)
        total
        }
    }
    // Slim (v5.4.0): pending list defaults to first 15;
    // count and total size still cover every pending app.
    var showAllPending by rememberSaveableFalseStateEntry()
    // policy-manual-update-honest
    // (v10.487.0): manual update-all
    // confirms first and queues only
    // the not-yet-active batch (same
    // idle/none/failed test as the
    // updates tab); already queued /
    // downloading / verifying / ready
    // apps are never re-queued, so a
    // ready package is not downloaded
    // again. External and ignored
    // counts come from the same cached
    // partition the updates tab reads.
    // Feedback is page state, so a
    // stale note never greets a return
    // visit.
    var confirmManualAll by
        rememberFalseStateEntry()
    var manualFeedback by
        rememberNullState<String>()
    val catalogLoaded =
        state.apps.isNotEmptyEntry()
    val policyPartition =
        state.updatesPartitionEntry()
    var externalUpdateCount = 0
    for (app in policyPartition[1]) {
        if (app.isExternal) {
            externalUpdateCount++
        }
    }
    val ignoredUpdateCount =
        policyPartition[2].sizeEntry()
    val manualTarget = rememberEntry(
        pending, state.downloads,
    ) {
        val out = arrayListEntry<CatalogApp>(
            pending.sizeEntry()
        )
        for (app in pending) {
            val dl = state.downloads[app.id]
            if (dl == null ||
                dl == SharedDownloadIdle ||
                dl is DownloadState.Failed
            ) {
                out.addEntry(app)
            }
        }
        out
    }
    val manualActive = pending.sizeEntry() -
        manualTarget.sizeEntry()
    var manualBytes = 0L
    var manualUnknownSize = 0
    for (app in manualTarget) {
        manualBytes +=
            app.apkSize.coerceAtLeastEntry(0L)
        // updates-unknown-size
        // (v10.520.0): same target list,
        // named in the confirm.
        if (app.apkSize <= 0L) {
            manualUnknownSize++
        }
    }
    val matchingPreset = rememberEntry(settings) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the settings identity; same preset.
        matchingPresetCached(settings)
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("更新策略", onBack)
        AppPageList {
            itemEntry(key = "policy-head", contentType = "policy-head") {
                V17Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconSystemUpdate,
                            tint = appPrimaryColorEntry(),
                            modifier = SharedSize28
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            "自动更新，条件你定"
                        )
                    }
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        AutoUpdatePolicy.summaryAutoUpdatePolicyEntry(settings),
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH12Entry()
                    AppBodySemiBoldTextEntry(
                        if (!catalogLoaded) {
                            "目录还没加载出来，" +
                                "待更新先算不出来。"
                        } else {
                            "现在有 ${pending.sizeEntry()} 个更新等着" +
                                if (pending.isEmptyEntry()) {
                                    "。"
                                } else {
                                    "，安装包合计约 ${formatSizeEntry(pendingBytes)}。"
                                }
                        }
                    )
                    // policy-pending-size-breakdown
                    // (v10.401.0): the total above
                    // counts unknown sizes as zero;
                    // this line says how many of the
                    // same pending list carry a size.
                    // Null (nothing pending) shows
                    // nothing, card unchanged.
                    val pendingSizeText =
                        pendingSizeBreakdownText(pending)
                    if (pendingSizeText != null) {
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            pendingSizeText,
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                    }
                    // policy-manual-update-honest
                    // (v10.487.0): name who the
                    // head count leaves out;
                    // catalog-unloaded never
                    // fakes the split.
                    val excludedText =
                        if (catalogLoaded) {
                            policyPendingExcludedText(
                                externalUpdateCount,
                                ignoredUpdateCount,
                            )
                        } else {
                            null
                        }
                    if (excludedText != null) {
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            excludedText,
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                    }
                    if (pending.isNotEmptyEntry() &&
                        manualTarget.isEmptyEntry()
                    ) {
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            "这 " +
                                pending.sizeEntry() +
                                " 个都已经在排队、下载、" +
                                "校验或待安装了，" +
                                "不用再排。",
                            color =
                                appOnSurfaceVariantColorEntry()
                        )
                    }
                    SpacerH10Entry()
                    AppRowSpaced10 {
                        AppButtonEntry(
                            onClick = {
                                manualFeedback = null
                                if (state.offlineMode) {
                                    manualFeedback =
                                        "离线模式开着，" +
                                            "没有开始下载，" +
                                            "也没把它们标成没下成。" +
                                            "去「我的 → 设置」" +
                                            "关掉离线模式再回来点。"
                                } else {
                                    confirmManualAll = true
                                }
                                hapticsTickEntry()
                            },
                            enabled =
                                manualTarget.isNotEmptyEntry(),
                        ) {
                            AppIconEntry(
                                IconSystemUpdate
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("手动更新全部")
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                manualFeedback = null
                                checkTick++
                                hapticsTickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconRefresh
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("重新检测条件")
                        }
                    }
                    if (manualFeedback != null) {
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            manualFeedback ?: "",
                            color = appPrimaryColorEntry()
                        )
                    }
                }
                // policy-manual-update-honest
                // (v10.487.0): confirm covers
                // the whole target batch, not
                // just the fifteen shown.
                if (confirmManualAll) {
                    AppAlertDialogEntry(
                        onDismissRequest = {
                            confirmManualAll = false
                        },
                        title = {
                            AppPlainTextEntry(
                                "手动更新全部？"
                            )
                        },
                        text = {
                            AppPlainTextEntry(
                                policyManualConfirmText(
                                    manualTarget
                                        .sizeEntry(),
                                    formatSizeEntry(
                                        manualBytes
                                    ),
                                    manualActive,
                                    externalUpdateCount,
                                    ignoredUpdateCount,
                                    manualUnknownSize,
                                )
                            )
                        },
                        confirmButton = {
                            AppButtonEntry(
                                onClick = {
                                    for (app in
                                        manualTarget) {
                                        state
                                            .downloadEntry(app)
                                    }
                                    manualFeedback =
                                        policyManualQueuedText(
                                            manualTarget
                                                .sizeEntry(),
                                            manualActive,
                                        )
                                    confirmManualAll =
                                        false
                                    checkTick++
                                    hapticsTickEntry()
                                },
                            ) {
                                AppPlainTextEntry(
                                    updatesAllConfirmButtonText(
                                        manualTarget
                                            .sizeEntry()
                                    )
                                )
                            }
                        },
                        dismissButton = {
                            AppTextButtonEntry(
                                onClick = {
                                    confirmManualAll =
                                        false
                                },
                            ) {
                                AppPlainTextEntry("先不")
                            }
                        }
                    )
                }
            }
            itemEntry(key = "policy-decision", contentType = "policy-decision") {
                SectionTitleEntry("现在会不会自动更新")
                V17Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            if (decision.allowed) {
                                IconCheckCircle
                            } else {
                                IconErrorOutline
                            },
                            tint = if (decision.allowed) {
                                appPrimaryColorEntry()
                            } else {
                                appErrorColorEntry()
                            },
                            modifier = SharedSize26
                        )
                        SpacerW10Entry()
                        AppBodySemiBoldTextEntry(
                            decision.summary,
                            modifier = sharedWeightEntry(1f)
                        )
                    }
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        decision.conditions.summary +
                            " · 自动更新时段 ${decision.windowLabel}",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    if (decision.blockReasons.isNotEmptyEntry()) {
                        SpacerH10Entry()
                        decision.blockReasons.forEachEntry { reason ->
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidthPaddingV4,
                            ) {
                                AppIconEntry(
                                    IconErrorOutline,
                                    tint = appErrorColorEntry(),
                                    modifier = SharedSize20
                                )
                                SpacerW8Entry()
                                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                    AppTitleSmallTextEntry(reason.label)
                                    AppSmallTextEntry(
                                        reason.description,
                                        color = appOnSurfaceVariantColorEntry()
                                    )
                                }
                            }
                        }
                    }
                    if (decision.nextWindowStartMillis != null) {
                        SpacerH8Entry()
                        AppBodyTextEntry(
                            "下一个自动更新时段从 " +
                                formatDateTimeEntry(
                                    decision.nextWindowStartMillis,
                                ) + " 开始（到时还要看充电和 Wi-Fi 条件）。"
                        )
                    }
                }
            }
            itemEntry(key = "policy-switches", contentType = "policy-switches") {
                SectionTitleEntry("策略开关")
                GroupCard {
                    SwitchRowEntry(
                        IconSystemUpdate, "自动下载更新",
                        "刷新目录发现新版、条件都满足时自己下载，" +
                            "安装仍由你点",
                        settings.autoUpdateEnabled,
                    ) { state.setAutoUpdateEnabledEntry(it) }
                    SwitchRowEntry(
                        IconWifi, "自动更新仅 Wi-Fi",
                        "没连 Wi-Fi 时不自动下，省流量；手动更新不受影响",
                        settings.autoUpdateWifiOnly,
                    ) { state.setAutoUpdateWifiOnlyEntry(it) }
                    SwitchRowEntry(
                        IconBatteryChargingFull,
                        "自动更新仅充电时",
                        "没插充电器时不自动下，省电；手动更新不受影响",
                        settings.autoUpdateChargingOnly,
                    ) { state.setAutoUpdateChargingOnlyEntry(it) }
                }
            }
            itemEntry(key = "policy-window", contentType = "policy-window") {
                SectionTitleEntry("自动更新时段")
                V17Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconSchedule,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW10Entry()
                        AppBodySemiBoldTextEntry(
                            "每天 " + AutoUpdatePolicy
                                .windowLabel(settings) +
                                " 可以自动下载" +
                                if (settings.autoUpdateAllDay) {
                                    "（全天）"
                                } else {
                                    "（结束时间不含在内）"
                                }
                        )
                    }
                    SpacerH12Entry()
                    AppFlowRowFillSpaced8 {
                        autoUpdateWindowPresets.forEachEntry { preset ->
                            AppFilterChipEntry(
                                selected = matchingPreset?.id == preset.id,
                                onClick = {
                                    state.setAutoUpdateWindowEntry(
                                        preset.startHour, preset.endHour
                                    )
                                },
                                label = { AppPlainTextEntry(preset.label) }, border = appFilterChipBorderEntry(true, matchingPreset?.id == preset.id)
                            )
                        }
                    }
                    if (matchingPreset != null) {
                        SpacerH8Entry()
                        AppSmallTextEntry(
                            matchingPreset.description,
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    SpacerH14Entry()
                    AppTitleSmallTextEntry("自己定开始时间")
                    SpacerH6Entry()
                    AppFlowRowFillSpaced8 {
                        for (hour in 0..23) {
                            AppFilterChipEntry(
                                selected =
                                    settings.autoUpdateWindowStart == hour,
                                onClick = {
                                    state.setAutoUpdateWindowEntry(
                                        hour,
                                        settings.autoUpdateWindowEnd
                                    )
                                },
                                label = { AppPlainTextEntry("$hour:00") }, border = appFilterChipBorderEntry(true, settings.autoUpdateWindowStart == hour)
                            )
                        }
                    }
                    SpacerH12Entry()
                    AppTitleSmallTextEntry("自己定结束时间（和开始一样就是全天）")
                    SpacerH6Entry()
                    AppFlowRowFillSpaced8 {
                        for (hour in 0..23) {
                            AppFilterChipEntry(
                                selected =
                                    settings.autoUpdateWindowEnd == hour,
                                onClick = {
                                    state.setAutoUpdateWindowEntry(
                                        settings.autoUpdateWindowStart,
                                        hour
                                    )
                                },
                                label = { AppPlainTextEntry("$hour:00") }, border = appFilterChipBorderEntry(true, settings.autoUpdateWindowEnd == hour)
                            )
                        }
                    }
                }
            }
            itemEntry(key = "policy-pending-title", contentType = "policy-pending-title") {
                SectionTitleEntry("等着更新的 App")
            }
            if (pending.isEmptyEntry()) {
                itemEntry(key = "policy-pending-empty", contentType = "policy-pending-empty") {
                    EmptyStateEntry(
                        icon = IconCheckCircle,
                        title = if (!catalogLoaded) {
                            "目录还没加载出来"
                        } else {
                            "没有等着更新的 App"
                        },
                        subtitle = if (!catalogLoaded) {
                            "待更新要拿目录和已装版本比，" +
                                "目录没加载好先算不出来。" +
                                "先回首页等目录加载好，" +
                                "再回来这里看。"
                        } else if (
                            externalUpdateCount > 0 ||
                            ignoredUpdateCount > 0
                        ) {
                            policyPendingEmptyText(
                                externalUpdateCount,
                                ignoredUpdateCount,
                            )
                        } else {
                            "已装的 App 都是目录里的最新版，" +
                                "或者还没装目录里的 App。"
                        }
                    )
                }
            } else {
                val shownPending = if (showAllPending) {
                    pending
                } else {
                    pending.takeCachedEntry(15)
                }
                itemsEntry(shownPending, key = { "pending-${it.listKey}" }, contentType = { "app" }) { app ->
                    AppRowEntry(
                        app = app,
                        installed = state.installedEntry(app),
                        download = state.downloads[app.id]
                            ?: SharedDownloadIdle,
                        favorite = app.id in state.favorites,
                        // row-favorite-rest (v10.517.0)
                        onToggleFavorite = { state.toggleFavoriteEntry(app) },
                        onClick = { onApp(app) },
                        onDownload = { state.downloadEntry(app) },
                        onInstall = { state.installEntry(app) },
                        onOpen = { state.openEntry(app) },
                        onCancel = { state.cancelDownloadEntry(app) }
                    )
                }
                if (pending.sizeEntry() > 15) {
                    itemEntry(key = "pending-expand", contentType = "pending-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllPending = !showAllPending
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllPending) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        pending.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
            }
            itemEntry(key = "policy-tail", contentType = "policy-tail") {
                SpacerH24Entry()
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
            .firstEntry { it.key == slice.key }
    } else {
        null
    }
    val rows = arrayListEntry<Pair<String, CatalogApp>>(apps.sizeEntry().coerceAtMostEntry(512))
    for (app in apps) {
        val ok = when (dimension) {
            0 -> {
                val raw = app.license.trimEntry()
                val key = if (raw.isEmptyEntry() ||
                    raw.equalsIgnoreCaseEntry(
                        "NOASSERTION", ignoreCase = true
                    )
                ) {
                    "unknown"
                } else {
                    raw
                }
                key == slice.key
            }
            1 -> licenseFamilyKey(app) == slice.key
            2 -> app.sourceType.trimEntry().lowercaseEntry()
                .ifBlankDirect { "unknown" } == slice.key
            3 -> app.origin.trimEntry().lowercaseEntry()
                .ifBlankDirect { "curated" } == slice.key
            4 -> app.downloadPolicy.trimEntry().lowercaseEntry()
                .ifBlankDirect { "in-store" } == slice.key
            5 -> app.category.trimEntry()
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
            7 -> qualityBucketLabelEntry(app.quality) ==
                slice.key
            else -> ageBucketLabelEntry(app) == slice.key
        }
        if (ok) rows.addEntry(app.name.lowercaseEntry() to app)
    }
    rows.sortByEntry { it.firstEntry() }
    val sorted = arrayListEntry<CatalogApp>(rows.sizeEntry())
    for (row in rows) sorted.addEntry(row.secondEntry())
    return sorted
}

private inline fun licenseFamilyKey(app: CatalogApp): String {
    val raw = app.license.trimEntry()
    val key = if (raw.isEmptyEntry() ||
        raw.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true)
    ) {
        "unknown"
    } else {
        raw
    }
    // Perf (v6.40.0): case-insensitive checks on the raw
    // license instead of an uppercase copy per app.
    return when {
        key == "unknown" -> "unknown"
        key.startsWithEntry("AGPL", ignoreCase = true) -> "agpl"
        key.startsWithEntry("LGPL", ignoreCase = true) -> "lgpl"
        key.startsWithEntry("GPL", ignoreCase = true) -> "gpl"
        key.startsWithEntry("APACHE", ignoreCase = true) -> "apache"
        key.startsWithEntry("MPL", ignoreCase = true) ||
            key.startsWithEntry("EPL", ignoreCase = true) ||
            key.startsWithEntry("EUPL", ignoreCase = true) ->
            "weak-copyleft"
        key.equalsIgnoreCaseEntry("MIT", ignoreCase = true) ||
            key.startsWithEntry("BSD", ignoreCase = true) ||
            key.equalsIgnoreCaseEntry("ISC", ignoreCase = true) ||
            key.equalsIgnoreCaseEntry("ZLIB", ignoreCase = true) ||
            key.equalsIgnoreCaseEntry("UNLICENSE", ignoreCase = true) ||
            key.startsWithEntry("CC0", ignoreCase = true) ->
            "permissive"
        else -> "other"
    }
}

private inline fun qualityBucketLabel(quality: Int): String = when {
    quality < 0 -> "还没打分"
    quality >= 90 -> "90 分以上"
    quality >= 75 -> "75–89 分"
    quality >= 60 -> "60–74 分"
    quality >= 40 -> "40–59 分"
    else -> "40 分以下"
}

private inline fun ageBucketLabel(app: CatalogApp): String {
    val days = publishedAgeDaysEntry(app.publishedAt) ?: return "时间未知"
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
    if (apps.isEmptyEntry()) return emptyListEntry()
    // Slim (v6.21.0): one pass accumulates count + bytes per
    // label instead of groupBy plus a sumOf per group.
    // Perf (v6.87.0): presized by label count;
    // slices/order unchanged.
    val counts = hashMapEntry<String, Int>(
        labelsInOrder.sizeEntry() * 2
    )
    val byteSums = hashMapEntry<String, Long>(
        labelsInOrder.sizeEntry() * 2
    )
    for (app in apps) {
        val label = labelOf(app)
        counts[label] = (counts[label] ?: 0) + 1
        byteSums[label] = (byteSums[label] ?: 0L) +
            app.apkSize.coerceAtLeastEntry(0L)
    }
    // Perf (v6.62.0): mapNotNull copied the slices;
    // build them directly. Same slices, same order.
    val out = arrayListEntry<DistributionSlice>(
        labelsInOrder.sizeEntry()
    )
    for (label in labelsInOrder) {
        val count = counts[label] ?: continue
        val bytes = byteSums[label] ?: 0L
        out.addEntry(
            distributionSliceEntry(
                key = label,
                label = label,
                count = count,
                percent = count * 100.0 / apps.sizeEntry(),
                totalBytes = bytes,
                averageBytes = bytes / count,
            )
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
    otherTail: List<DistributionSlice> =
        emptyListEntry(),
) {
    V17Card {
        AppColumnEntry(
            modifier = SharedFillMaxWidth
                .clickableEntry(role = SharedRoleButton) { onToggle() }
                .semanticsEntry(mergeDescendants = true) {
                    contentDescription = slice.label + "，" +
                        slice.countLabel +
                        if (expanded) "，已展开" else "，点按展开"
                },
        ) {
            AppCenterRowEntry() {
                AppTitleSemiBoldTextEntry(
                    slice.label,
                    modifier = sharedWeightEntry(1f),
                    maxLines = 1,
                    overflow = SharedOverflowEllipsis
                )
                AppBodySemiBoldTextEntry(
                    slice.countLabel,
                    color = appPrimaryColorEntry()
                )
                SpacerW4Entry()
                AppIconEntry(
                    if (expanded) {
                        IconExpandLess
                    } else {
                        IconExpandMore
                    },
                    tint = appOnSurfaceVariantColorEntry()
                )
            }
            if (slice.subLabel.isNotBlankEntry()) {
                SpacerH2Entry()
                AppSmallTextEntry(
                    slice.subLabel,
                    color = appOnSurfaceVariantColorEntry()
                )
            }
            SpacerH6Entry()
            AppLinearProgressEntry(
                progress = {
                    if (maxCount <= 0) {
                        0f
                    } else {
                        slice.count.toFloatEntry() / maxCount.toFloatEntry()
                    }
                },
                modifier = sharedThenClipEntry(SharedFillMaxWidthHeight8, appExtraSmallShapeEntry())
            )
            SpacerH6Entry()
            AppSmallTextEntry(
                "安装包合计 ${formatSizeEntry(slice.totalBytes)}，" +
                    "平均每个 ${formatSizeEntry(slice.averageBytes)}。" +
                    "点开看是哪些 App。",
                color = appOnSurfaceVariantColorEntry()
            )
        }
        if (expanded) {
            SpacerH8Entry()
            HorizontalDivider(thickness = DividerDefaults.Thickness, color = appDividerColor())
            if (apps.isEmptyEntry()) {
                // viz-other-expand (v10.497.0):
                // the merged card lists the
                // classes folded into it, from
                // the same full slice list the
                // fold came from; a genuinely
                // empty group says so plainly.
                if (otherTail.isNotEmptyEntry()) {
                    AppSmallTextEntry(
                        vizOtherTailHeadText(
                            otherTail.sizeEntry(),
                            slice.count,
                        ),
                        color = appOnSurfaceVariantColorEntry(),
                        modifier = SharedPaddingVertical6
                    )
                    for (tail in otherTail) {
                        AppSmallTextEntry(
                            "· " + tail.label + "：" +
                                tail.countLabel,
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingVertical6
                        )
                    }
                    AppSmallTextEntry(
                        vizOtherTailHintText(),
                        color = appOnSurfaceVariantColorEntry(),
                        modifier = SharedPaddingVertical6
                    )
                } else {
                    AppSmallTextEntry(
                        vizEmptySliceText(),
                        color = appOnSurfaceVariantColorEntry(),
                        modifier = SharedPaddingVertical6
                    )
                }
            } else {
                // Slim (v4.9.0): a big group used to list
                // every app inside the card; default 12
                // with one expand/collapse toggle.
                var showAllApps by rememberFalseStateEntry(slice.key)
                val shownApps = if (showAllApps) {
                    apps
                } else {
                    apps.takeCachedEntry(12)
                }
                shownApps.forEachEntry { app ->
                    CompactAppRowEntry(
                        app,
                        trailing = formatSizeEntry(app.apkSize),
                        onApp = onApp
                    )
                }
                if (apps.sizeEntry() > 12) {
                    AppTextButtonEntry(
                        onClick = { showAllApps = !showAllApps },
                    ) {
                        AppIconEntry(
                            if (showAllApps) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            },
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            if (showAllApps) {
                                "收起，只看前十二个"
                            } else {
                                "展开全部 ${apps.sizeEntry()} 个"
                            }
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
    hashMapEntry<String, List<CatalogApp>>()

private inline fun vizSliceAppsCached(
    apps: List<CatalogApp>,
    dimension: Int,
    slice: DistributionSlice,
): List<CatalogApp> {
    val day = todayEpochDayEntry()
    if (vizSliceAppsSource !== apps ||
        (dimension == 8 && vizSliceAppsDay != day)
    ) {
        vizSliceAppsSource = apps
        vizSliceAppsDay = day
        vizSliceAppsCache.clearEntry()
    }
    val key = dimension.toStringEntry() + "|${slice.key}"
    val cached = vizSliceAppsCache[key]
    if (cached != null) return cached
    val list = appsForSlice(apps, dimension, slice)
    vizSliceAppsCache[key] = list
    return list
}

private inline fun vizStatsCached(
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

private inline fun vizQualitySlicesCached(
    apps: List<CatalogApp>,
): List<DistributionSlice> {
    vizStatsCachedEntry(apps)
    val cached = vizQualitySlices
    if (cached != null) return cached
    val slices = localSlicesEntry(
        apps,
        listOfEntry(
            "90 分以上", "75–89 分", "60–74 分",
            "40–59 分", "40 分以下", "还没打分",
        ),
    ) { qualityBucketLabelEntry(it.quality) }
    vizQualitySlices = slices
    return slices
}

private inline fun vizAgeSlicesCached(
    apps: List<CatalogApp>,
): List<DistributionSlice> {
    vizStatsCachedEntry(apps)
    val day = todayEpochDayEntry()
    val cached = vizAgeSlices
    if (cached != null && vizAgeDay == day) return cached
    val slices = localSlicesEntry(
        apps,
        listOfEntry(
            "近 30 天更新", "近半年更新", "近一年更新",
            "一到两年没更新", "两年以上没更新", "时间未知",
        ),
    ) { ageBucketLabelEntry(it) }
    vizAgeSlices = slices
    vizAgeDay = day
    return slices
}

@Composable
internal fun CatalogVizScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val apps = state.apps
    var dimension by rememberSaveableZeroIntState()
    var expandedKey by rememberSaveableNullState<String>()
    // viz-other-expand (v10.497.0):
    // unfold every class of a folded
    // dimension in place; switching
    // dimension folds back.
    var showAllSlices by
        rememberSaveableFalseStateEntry()
    // Slim (v6.12.0): constant list, remembered.
    val dimensions = rememberEntry {
        listOfEntry(
            "许可证", "许可证家族", "来源", "收录方式",
            "下载方式", "分类", "体积", "质量分", "活跃度"
        )
    }
    val stats = rememberEntry(apps) { vizStatsCachedEntry(apps) }
    // Perf (v10.34.0): slices + max are cached by
    // stats identity + dimension (+ day, so the
    // age dimension still rolls at midnight);
    // leaving and returning no longer re-folds
    // the license/category slices. Same slices,
    // same max. The expanded slice's apps keep
    // their own cache below.
    val vizPair = rememberEntry(apps, dimension, stats) {
        vizSlicesCached(apps, stats, dimension)
    }
    val slices = vizPair.firstEntry()
    val maxCount = vizPair.secondEntry()
    // viz-other-expand (v10.497.0): the
    // two folded dimensions keep their
    // full class list beside the folded
    // one, so the merged tail can be
    // listed and unfolded; every other
    // dimension already shows all.
    val fullSlices = when (dimension) {
        0 -> stats.byLicense
        5 -> stats.byCategory
        else -> slices
    }
    val foldedDimension =
        (dimension == 0 || dimension == 5) &&
            fullSlices.sizeEntry() > 12
    val shownSlices = if (foldedDimension &&
        !showAllSlices
    ) {
        slices
    } else {
        fullSlices
    }
    val tailSlices = if (foldedDimension) {
        fullSlices.dropEntry(11)
    } else {
        emptyListEntry()
    }
    val expandedApps = rememberEntry(
        apps, dimension, expandedKey, shownSlices,
    ) {
        val slice = shownSlices.firstEntry { it.key == expandedKey }
        if (slice == null) {
            emptyListEntry()
        } else {
            vizSliceAppsCached(apps, dimension, slice)
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("目录分布", onBack)
        if (apps.isEmptyEntry()) {
            EmptyStateEntry(
                icon = IconPieChart,
                title = "目录还没加载出来",
                subtitle = "等目录刷新完成，这里就能看许可证、" +
                    "来源、分类、体积等分布。也可以先回首页下拉刷新。",
                actionLabel = "返回我的",
                onAction = onBack
            )
            return@AppColumnFillMaxSize
        }
        AppPageList {
            itemEntry(key = "viz-head", contentType = "viz-head") {
                V17Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconPieChart,
                            tint = appPrimaryColorEntry(),
                            modifier = SharedSize28
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            "目录里都收了些什么"
                        )
                    }
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        stats.summary + "\n" +
                            "已知大小的 ${stats.knownSizeCount} 个" +
                            "（大小未知 ${stats.unknownSizeCount} 个）" +
                            "安装包合计 ${formatSizeEntry(stats.totalKnownBytes)}，" +
                            "平均 ${formatSizeEntry(stats.averageSizeBytes)}，" +
                            "中间大小 ${formatSizeEntry(stats.medianSizeBytes)}，" +
                            "四分之一在 ${formatSizeEntry(stats.p25SizeBytes)} 以下，" +
                            "四分之三在 ${formatSizeEntry(stats.p75SizeBytes)} 以下，" +
                            "九成在 ${formatSizeEntry(stats.p90SizeBytes)} 以下。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    // viz-extreme-rows (v10.398.0):
                    // largest/smallest known-size
                    // apps as tappable rows into
                    // detail, same stats values
                    // the paragraph used to name.
                    val largestApp = stats.largestApp
                    val smallestApp = stats.smallestApp
                    if (largestApp != null ||
                        smallestApp != null
                    ) {
                        SpacerH12Entry()
                        AppSmallTextEntry(
                            vizExtremeTitleText(),
                            color = appOnSurfaceVariantColorEntry()
                        )
                        if (largestApp != null) {
                            CompactAppRowEntry(
                                largestApp,
                                trailing = vizExtremeTrailingText(
                                    true,
                                    smallestApp?.id ==
                                        largestApp.id,
                                    formatSizeEntry(
                                        largestApp.apkSize
                                    )
                                ),
                                onApp = onApp
                            )
                        }
                        if (smallestApp != null &&
                            smallestApp.id != largestApp?.id
                        ) {
                            CompactAppRowEntry(
                                smallestApp,
                                trailing = vizExtremeTrailingText(
                                    false,
                                    false,
                                    formatSizeEntry(
                                        smallestApp.apkSize
                                    )
                                ),
                                onApp = onApp
                            )
                        }
                    }
                    SpacerH12Entry()
                    AppOutlinedButtonEntry(
                        onClick = {
                            val text = buildString(shownSlices.sizeEntry() * 48 + 128) {
                                appendLineEntry(
                                    "TuxunOpen 目录分布 · " +
                                        dimensions[dimension]
                                )
                                appendLineEntry(stats.summary)
                                shownSlices.forEachEntry { slice ->
                                    appendLineEntry(
                                        "· ${slice.label}：" +
                                            slice.countLabel +
                                            "，安装包合计 " +
                                            formatSizeEntry(slice.totalBytes)
                                    )
                                }
                                appendLineEntry(
                                    "商店不托管安装包，" +
                                        "全部直连作者官方渠道。"
                                )
                            }
                            sharePlainTextEntry(context, "分享目录分布", text)
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(IconShare)
                        SpacerW8Entry()
                        AppPlainTextEntry("分享当前分布")
                    }
                }
            }
            itemEntry(key = "viz-dimensions", contentType = "viz-dimensions") {
                AppFlowRowFillSpaced8 {
                    dimensions.forEachIndexedEntry { index, label ->
                        AppFilterChipEntry(
                            selected = dimension == index,
                            onClick = {
                                dimension = index
                                expandedKey = null
                                showAllSlices = false
                                hapticsTickEntry()
                            },
                            label = { AppPlainTextEntry(label) }, border = appFilterChipBorderEntry(true, dimension == index)
                        )
                    }
                }
            }
            // v6.28.0: the folded tail slice uses key
            // "other", which a real category/license named
            // "other" would collide with; index joins.
            itemsIndexedEntry(
                shownSlices,
                key = { index, slice ->
                    "viz-$dimension" + "-${slice.key}" +
                        "-$index"
                },
                contentType = { _, _ -> "viz" },
            ) { _, slice ->
                VizSliceCard(
                    slice,
                    apps = if (expandedKey == slice.key) {
                        expandedApps
                    } else {
                        emptyListEntry()
                    },
                    maxCount = maxCount,
                    expanded = expandedKey == slice.key,
                    onToggle = {
                        expandedKey = if (expandedKey == slice.key) {
                            null
                        } else {
                            slice.key
                        }
                        hapticsTickEntry()
                    },
                    onApp = onApp,
                    otherTail = if (foldedDimension &&
                        !showAllSlices &&
                        slice.key == "other"
                    ) {
                        tailSlices
                    } else {
                        emptyListEntry()
                    }
                )
            }
            if (foldedDimension) {
                itemEntry(
                    key = "viz-expand-all",
                    contentType = "viz-expand-all",
                ) {
                    AppTextButtonEntry(
                        onClick = {
                            if (showAllSlices) {
                                var expandedInTail = false
                                for (tail in tailSlices) {
                                    if (tail.key ==
                                        expandedKey
                                    ) {
                                        expandedInTail = true
                                    }
                                }
                                if (expandedInTail) {
                                    expandedKey = null
                                }
                            }
                            showAllSlices = !showAllSlices
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            if (showAllSlices) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            }
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            vizExpandAllSlicesText(
                                fullSlices.sizeEntry(),
                                tailSlices.sizeEntry(),
                                showAllSlices,
                            )
                        )
                    }
                }
            }
            itemEntry(key = "viz-tail", contentType = "viz-tail") {
                SpacerH24Entry()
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
    FavoriteImportPreview? = null
private var importPartitionCache: Pair<
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    List<com.tuxunopen.android.data
        .FavoriteImportPreviewItem>,
    >? = null
private var pendingBytesSource: List<CatalogApp>? = null
private var pendingBytesCache: Long? = null
private var presetSettingsSource:
    StoreSettings? = null
private var presetCache:
    com.tuxunopen.android.data
        .AutoUpdateWindowPreset? = null
private var presetCacheValid = false

private inline fun importPartitionCached(
    preview:
        FavoriteImportPreview?,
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

private inline fun importPartitionStore(
    preview:
        FavoriteImportPreview?,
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

private inline fun pendingBytesCached(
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

private inline fun pendingBytesStore(
    pending: List<CatalogApp>,
    built: Long,
) {
    pendingBytesSource = pending
    pendingBytesCache = built
}

private inline fun matchingPresetCached(
    settings: StoreSettings,
): AutoUpdateWindowPreset? {
    if (presetCacheValid &&
        presetSettingsSource === settings
    ) {
        return presetCache
    }
    val built = AutoUpdatePolicy.matchingPresetAutoUpdatePolicyEntry(settings)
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

private inline fun vizSlicesCached(
    apps: List<CatalogApp>,
    stats: CatalogDistributionStats,
    dimension: Int,
): Pair<List<DistributionSlice>, Int> {
    val day = todayEpochDayEntry()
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

private inline fun favShareShownCached(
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
    val built = favoriteApps.takeEntry(20)
    favShareShownSource = favoriteApps
    favShareShownCache = built
    return built
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun CompactAppRowDirect(
    app: CatalogApp,
    trailing: String,
    onApp: (CatalogApp) -> Unit,
) {
    CompactAppRow(app, trailing, onApp)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun sharePlainTextEntry(
    context: Context,
    title: String,
    text: String,
) =
    sharePlainText(context, title, text)

private inline fun qualityBucketLabelEntry(quality: Int): String =
    qualityBucketLabel(quality)

private inline fun ageBucketLabelEntry(app: CatalogApp): String =
    ageBucketLabel(app)

private fun localSlicesEntry(
    apps: List<CatalogApp>,
    labelsInOrder: List<String>,
    labelOf: (CatalogApp) -> String,
): List<DistributionSlice> =
    localSlices(apps, labelsInOrder, labelOf)

private inline fun vizStatsCachedEntry(
    apps: List<CatalogApp>,
): CatalogDistributionStats =
    vizStatsCached(apps)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun CompactAppRowEntry(
    app: CatalogApp,
    trailing: String,
    onApp: (CatalogApp) -> Unit,
) =
    CompactAppRowDirect(app, trailing, onApp)
