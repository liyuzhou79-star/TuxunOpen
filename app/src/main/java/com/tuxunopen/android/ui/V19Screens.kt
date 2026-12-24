@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.app.ActivityManager
import android.graphics.Path
import android.os.Debug
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.CatalogChangeEntry

import com.tuxunopen.android.data.cleanIconsStorageCleanerEntry
import com.tuxunopen.android.data.countCachedIconsIconPreloaderEntry
import com.tuxunopen.android.data.detectCatalogSubscriptionAlertsEntry
import com.tuxunopen.android.data.usageStorageManagerEntry

import com.tuxunopen.android.data.formatPerfMillisEntry

import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.DownloadState
import com.tuxunopen.android.data.hasUpdateEntry
import com.tuxunopen.android.data.subSingleSummaryText
import com.tuxunopen.android.data.orphanSubButtonText
import com.tuxunopen.android.data.orphanSubDialogText
import com.tuxunopen.android.data.orphanSubFeedbackText
import com.tuxunopen.android.data.singleSubClearButtonText
import com.tuxunopen.android.data.singleSubClearTitleText
import com.tuxunopen.android.data.singleSubClearDialogText
import com.tuxunopen.android.data.catalogSubCapText
import com.tuxunopen.android.data.catalogSubFullText
import com.tuxunopen.android.data.singleSubClearFeedbackText
import com.tuxunopen.android.data.subSingleRowStatusText
import com.tuxunopen.android.data.subSingleQueuedText
import com.tuxunopen.android.data.subSingleOfflineText
import com.tuxunopen.android.data.perfPresetCode
import com.tuxunopen.android.data.perfPresetCurrentText
import com.tuxunopen.android.data.perfTrendText
import com.tuxunopen.android.data.perfPresetButtonText
import com.tuxunopen.android.data.perfPresetBalancedFeedbackText
import com.tuxunopen.android.data.authorAppsButtonText
import com.tuxunopen.android.data.authorAppsExpandAllText
import com.tuxunopen.android.data.authorAppRowStatusText
import com.tuxunopen.android.data.hitsFavoriteButtonText
import com.tuxunopen.android.data.hitsFavoriteConfirmButtonText
import com.tuxunopen.android.data.hitsFavoriteConfirmText
import com.tuxunopen.android.data.hitsFavoriteConfirmTitleText
import com.tuxunopen.android.data.hitsFavoriteFeedbackText
import com.tuxunopen.android.data.subscriptionHitRemoveButtonText
import com.tuxunopen.android.data.subscriptionHitRemoveFeedbackText
import com.tuxunopen.android.data.SharedDownloadIdle
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.messageEntry

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.hashSetEntry
import com.tuxunopen.android.data.tripleEntry

import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedCatalogSubscriptionKindCategory
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeQ
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.SharedIntentFlagGrantRead
import com.tuxunopen.android.data.SharedPaintAntiAliasFlag
import com.tuxunopen.android.data.SharedActivityService
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.getSystemServiceEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toLongEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.fileEntry
import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchEntry
import com.tuxunopen.android.data.withIoEntry
import com.tuxunopen.android.data.withDefaultEntry

import androidx.compose.runtime.Immutable
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.tuxunopen.android.data.AppShareCard
import com.tuxunopen.android.data.AppShareCards
import com.tuxunopen.android.data.qrCodeCopyFeedbackText
import com.tuxunopen.android.data.qrCodeSaveFeedbackText
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.CatalogSubscription
import com.tuxunopen.android.data.CatalogSubscriptionAlerts
import com.tuxunopen.android.data.CatalogSubscriptionKind
import com.tuxunopen.android.data.IconPreloader
import com.tuxunopen.android.data.ImagePreloadPolicy
import com.tuxunopen.android.data.PerfAuditStore
import com.tuxunopen.android.data.PerfKindSummary
import com.tuxunopen.android.data.StorageCleaner
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.imagePreloadCountPresets
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.minOfDirectOrNull
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.lowercaseEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isNullOrBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.coerceAtLeastEntry
import com.tuxunopen.android.data.maxEntry
import com.tuxunopen.android.data.containsEntry
import com.tuxunopen.android.data.getOrPutEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.sortWithEntry
import com.tuxunopen.android.data.runEntry
import android.content.ComponentName
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import com.tuxunopen.android.data.Downloader
import com.tuxunopen.android.data.InstalledApps
import com.tuxunopen.android.data.SharedVersionCodeP
import com.tuxunopen.android.data.apkOpenCatalogText
import com.tuxunopen.android.data.apkOpenCertMismatchText
import com.tuxunopen.android.data.apkOpenErrorText
import com.tuxunopen.android.data.apkOpenInstallFeedbackText
import com.tuxunopen.android.data.apkOpenInstalledText
import com.tuxunopen.android.data.apkOpenLoadingText
import com.tuxunopen.android.data.apkOpenPermissionsText
import com.tuxunopen.android.data.apkOpenSdkText
import com.tuxunopen.android.data.apkOpenVersionText
import com.tuxunopen.android.data.arrayOfDirect
import com.tuxunopen.android.data.canInstallDownloaderEntry
import com.tuxunopen.android.data.infoInstalledAppsEntry
import com.tuxunopen.android.data.signingCertSha256InstalledAppsEntry

/**
 * v1.9.0 screens: catalog subscription management (category /
 * author new-app alerts on the data layer's
 * CatalogSubscriptionStore), the performance audit page
 * (PerfAuditStore timings + real memory/cache figures + the
 * preload controls that actually change behaviour), and the
 * detail share-card image export (AppShareCards data rendered
 * to a PNG the user can share or save).
 *
 * Every switch and button here writes through StoreState or a
 * data store; nothing is a placeholder. Each page is one
 * LazyColumn that scrolls to the bottom, long names wrap.
 */

@Composable
private fun V19Card(
    primary: Boolean = false,
    content: @Composable () -> Unit,
) {
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = if (primary) { appPrimaryContainerColorEntry() } else { appSurfaceContainerLowColorEntry() },
    ) {
        AppColumnPadding18 { content() }
    }
}

@Composable
private fun V19SectionTitle(text: String) {
    AppHeadlineBoldTextEntry(
        text,
        modifier = SharedPaddingStart4Top14
    )
}

// ---------------------------------------------------------------------
// 订阅管理 (subscription management)
// ---------------------------------------------------------------------

// Perf (v10.14.0): the subscription page rebuilt
// its author table (nearly one group per catalog
// app, sorted), its single-app list and every
// row's matching list over the whole catalog on
// every page entry. File-local caches keyed by
// the catalog list's identity (plus the
// subscriptions set's for single apps, the
// subscription key for matching) serve re-entry;
// a catalog refresh swaps the list and each
// rebuilds once. Same lists and order.
// UI-thread callers only (composition).
private var subSingleApps: List<CatalogApp>? = null
private var subSingleSubs: Set<String>? = null
private var subSingleCache: List<CatalogApp>? = null

private inline fun singleAppsCached(
    apps: List<CatalogApp>,
    subscriptions: Set<String>,
): List<CatalogApp> {
    val cached = subSingleCache
    if (cached != null && subSingleApps === apps &&
        subSingleSubs === subscriptions
    ) {
        return cached
    }
    // Perf (v10.34.0): matches cannot exceed the
    // subscription set; presize to it, no growth.
    val out = arrayListEntry<CatalogApp>(subscriptions.sizeEntry())
    for (app in apps) {
        if (app.id in subscriptions) out.addEntry(app)
    }
    subSingleApps = apps
    subSingleSubs = subscriptions
    subSingleCache = out
    return out
}

private var subIndexApps: List<CatalogApp>? = null
private var subIndexCache: Triple<
    Map<String, Int>, List<String>,
    List<Triple<String, List<CatalogApp>, String>>,
    >? = null

private fun subIndexCached(
    apps: List<CatalogApp>,
): Triple<
    Map<String, Int>, List<String>,
    List<Triple<String, List<CatalogApp>, String>>,
    > {
    val cached = subIndexCache
    if (cached != null && subIndexApps === apps) {
        return cached
    }
    // One pass builds category counts, the category
    // list and the author table; first-appearance
    // order kept exactly as before.
    val counts = hashMapEntry<String, Int>(16)
    val seenCategories = linkedHashSetEntry<String>(16)
    val byAuthor =
        linkedHashMapEntry<String, ArrayList<CatalogApp>>(
            apps.sizeEntry()
        )
    for (app in apps) {
        counts[app.category] =
            (counts[app.category] ?: 0) + 1
        seenCategories.addEntry(app.category)
        byAuthor.getOrPutEntry(app.author) { arrayListEntry() }
            .addEntry(app)
    }
    // Perf (v10.34.0): a handful of categories;
    // presized so neither table rehashes.
    val categoryList = arrayListEntry<String>(16)
    val seenCategoryList = hashSetEntry<String>(32)
    for (category in CATEGORIES) {
        if (category.isBlankEntry() || category == "全部") {
            continue
        }
        if (seenCategoryList.addEntry(category)) {
            categoryList.addEntry(category)
        }
    }
    for (category in seenCategories) {
        if (category.isBlankEntry() || category == "全部") {
            continue
        }
        if (seenCategoryList.addEntry(category)) {
            categoryList.addEntry(category)
        }
    }
    val authorList =
        arrayListEntry<Triple<String, List<CatalogApp>, String>>(
            byAuthor.sizeEntry()
        )
    for ((author, authorApps) in byAuthor) {
        if (author.isBlankEntry()) continue
        authorList.addEntry(
            tripleEntry(
                author, authorApps,
                author.lowercaseEntry(),
            )
        )
    }
    authorList.sortWithEntry(
        authorTripleComparator
    )
    val built = tripleEntry(counts, categoryList, authorList)
    subIndexApps = apps
    subIndexCache = built
    return built
}

private var subMatchApps: List<CatalogApp>? = null
private val subMatchCache =
    hashMapEntry<String, List<CatalogApp>>()

private inline fun subMatchingCached(
    apps: List<CatalogApp>,
    sub: CatalogSubscription,
): List<CatalogApp> {
    if (subMatchApps !== apps) {
        subMatchApps = apps
        subMatchCache.clearEntry()
    }
    val cached = subMatchCache[sub.key]
    if (cached != null) return cached
    val out = arrayListEntry<CatalogApp>(16)
    for (app in apps) {
        if (sub.matches(app)) out.addEntry(app)
    }
    subMatchCache[sub.key] = out
    return out
}

@Composable
internal fun SubscriptionManageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    // hits-download (v10.440.0): hit-card
    // buttons read installed state, so
    // install / uninstall refreshes them.
    @Suppress("UNUSED_EXPRESSION")
    state.installedTick
    val subs = state.catalogSubscriptions
    // Slim (v5.4.0): my subscriptions default to first 15
    // and recent hits to first 10, so the category/author
    // sections below are not buried; clear still clears all.
    var showAllSubs by rememberSaveableFalseStateEntry()
    var showAllHits by rememberSaveableFalseStateEntry()
    // Slim (v6.5.0): two uncached filters re-ran on every
    // recompose; one remembered partition pass now, same
    // lists in the same order.
    val (categorySubs, authorSubs) = rememberEntry(subs) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the subscription list identity; same
        // two lists in the same order.
        subsPartitionCached(subs) ?: runEntry {
        val byCategory =
            arrayListEntry<CatalogSubscription>(subs.sizeEntry())
        val byAuthor =
            arrayListEntry<CatalogSubscription>(subs.sizeEntry())
        for (sub in subs) {
            when (sub.kind) {
                CatalogSubscriptionKind.CATEGORY ->
                    byCategory.addEntry(sub)
                CatalogSubscriptionKind.AUTHOR ->
                    byAuthor.addEntry(sub)
            }
        }
        val builtPartition = byCategory to byAuthor
        subsPartitionStore(subs, builtPartition)
        builtPartition
        }
    }
    // Slim (v6.28.0): every category/author row used to
    // linearly scan the subscription list for its checked
    // state (100+ author rows when expanded); lowercase
    // sets are built once, rows just look up. Matching
    // stays case-insensitive, exactly as before.
    val checkedCategories = rememberEntry(categorySubs) {
        // Perf (v10.28.0): re-entry cache; same set.
        checkedCatsCached(categorySubs) ?: runEntry {
        // Perf (v6.66.0): mapTo lambda pass; fill
        // the checked set directly. Same values.
        val out = hashSetEntry<String>(categorySubs.sizeEntry() * 2)
        for (sub in categorySubs) {
            out.addEntry(sub.value.lowercaseEntry())
        }
        checkedCatsStore(categorySubs, out)
        out
        }
    }
    val checkedAuthors = rememberEntry(authorSubs) {
        // Perf (v10.28.0): re-entry cache; same set.
        checkedAuthorsCached(authorSubs) ?: runEntry {
        val out = hashSetEntry<String>(authorSubs.sizeEntry() * 2)
        for (sub in authorSubs) {
            out.addEntry(sub.value.lowercaseEntry())
        }
        checkedAuthorsStore(authorSubs, out)
        out
        }
    }
    val singleApps = rememberEntry(state.apps, state.subscriptions) {
        singleAppsCached(state.apps, state.subscriptions)
    }
    // Slim (v6.5.0): category counts, the category table and
    // the author table below each scanned the whole catalog
    // in their own remember. One pass now builds all three;
    // first-appearance order is kept exactly as groupBy /
    // distinct produced it.
    val subIndex = rememberEntry(state.apps) {
        subIndexCached(state.apps)
    }
    val categoryCounts = subIndex.firstEntry()
    var authorsExpanded by rememberSaveableFalseStateEntry()
    var authorsSubscribedOnly by
        rememberSaveableFalseStateEntry()
    var authorQuery by rememberSaveableEmptyStringStateEntry()
    var expandedKey by rememberSaveableNullState<String>()
    // author-apps-expand (v10.366.0):
    // which author's full list is open
    // (exact name) and whether it shows
    // past the first fifteen.
    var expandedAuthor by rememberSaveableNullState<String>()
    var authorAppsShowAll by
        rememberSaveableFalseStateEntry()
    var confirmClear by rememberFalseStateEntry()
    var confirmOrphan by rememberFalseStateEntry()
    // single-sub-clear (v10.452.0)
    var confirmClearSingle by rememberFalseStateEntry()
    var singleSubFeedback by rememberNullState<String>()
    // hits-favorite-all (v10.375.0)
    var confirmHitsFavorite by
        rememberFalseStateEntry()
    var hitsFavoriteFeedback by
        rememberNullState<String>()
    // subscription-hit-remove (v10.463.0)
    var hitRemoveFeedback by
        rememberNullState<String>()
    var note by rememberNullState<String>()

    val categories = subIndex.secondEntry()
    val authors = subIndex.third
    // orphan-subscriptions (v10.342.0):
    // single subs not in the catalog (same
    // subtraction as the 318 summary) plus
    // author subs whose author is not in
    // the author table. An empty catalog is
    // "not loaded yet", never orphans.
    val orphanSingleCount =
        if (state.apps.isEmptyEntry()) {
            0
        } else {
            state.subscriptions.sizeEntry() -
                singleApps.sizeEntry()
        }
    val orphanAuthors = rememberEntry(
        authorSubs, authors, state.apps,
    ) {
        val out = arrayListEntry<String>()
        if (state.apps.isNotEmptyEntry()) {
            val known = hashSetEntry<String>(
                authors.sizeEntry() * 2 + 2
            )
            for (author in authors) {
                known.addEntry(author.third)
            }
            for (sub in authorSubs) {
                if (sub.value.lowercaseEntry()
                        !in known
                ) {
                    out.addEntry(sub.value)
                }
            }
        }
        out
    }
    val orphanTotal = orphanSingleCount +
        orphanAuthors.sizeEntry()
    val matchedAuthors = rememberEntry(authors, authorQuery) {
        // Perf (v10.28.0): re-entry cache keyed by
        // author table identity + query; same hits.
        matchedAuthorsCached(authors, authorQuery)
            ?: runEntry {
        val builtMatched =
        if (authorQuery.isBlankEntry()) {
            authors
        } else {
            // Perf (v6.37.0): trim once, not per author.
            val needle = authorQuery.trimEntry()
            // Perf (v6.63.0): filter copied; collect directly.
            val out = ArrayList<
                Triple<String, List<CatalogApp>, String>>()
            for (author in authors) {
                if (author.firstEntry().containsEntry(
                        needle, ignoreCase = true
                    )
                ) {
                    out.addEntry(author)
                }
            }
            out
        }
        matchedAuthorsStore(
            authors, authorQuery, builtMatched
        )
        builtMatched
        }
    }
    // Slim (v5.2.0): every author in the catalog used to
    // render as a switch card (and the catalog keeps
    // growing); browsing shows the top 12 until expanded,
    // searching always shows every match.
    // Perf (v6.37.0): take(12) copied on every
    // recomposition; cache it on its inputs.
    val subscribedAuthorRows = rememberEntry(
        authors, checkedAuthors,
    ) {
        val out = ArrayList<
            Triple<String, List<CatalogApp>, String>>()
        for (author in authors) {
            if (author.third in checkedAuthors) {
                out.addEntry(author)
            }
        }
        out
    }
    val visibleAuthors = if (!authorsSubscribedOnly) {
        matchedAuthors
    } else if (authorQuery.isBlankEntry()) {
        subscribedAuthorRows
    } else {
        val needle = authorQuery.trimEntry()
        val out = ArrayList<
            Triple<String, List<CatalogApp>, String>>()
        for (author in subscribedAuthorRows) {
            if (author.firstEntry().containsEntry(
                    needle, ignoreCase = true
                )
            ) {
                out.addEntry(author)
            }
        }
        out
    }
    val shownAuthors = rememberEntry(
        visibleAuthors, authorQuery, authorsExpanded,
        authorsSubscribedOnly,
    ) {
        // Perf (v10.34.0): first-twelve cached by
        // the author table identity; re-entry no
        // longer re-collects. Searching/expanded
        // still shows the whole table itself.
        shownAuthorsCached(
            visibleAuthors,
            authorQuery.isNotBlankEntry() ||
                authorsExpanded ||
                authorsSubscribedOnly
        )
    }
    // Recent hits: replay stored change-history entries through
    // the data detector, only entries after each subscription
    // was created count (same guard as the notifier).
    val allRecentHits = rememberEntry(subs, state.changeHistory, state.apps) {
        // Perf (v10.28.0): re-entry cache keyed by
        // subscriptions + history + catalog
        // identities; same hits, same order.
        recentHitsCached(state, subs)
    }
    // subscription-hit-remove (v10.463.0):
    // dismissed hits leave the list, the
    // header count and the favorite-all
    // counts together; they all read
    // this same filtered list.
    val recentHits = if (state.dismissedHitIds.isEmptyEntry()) {
        allRecentHits
    } else {
        val kept = arrayListEntry<Pair<CatalogApp, Long>>(
            allRecentHits.sizeEntry()
        )
        for (hit in allRecentHits) {
            if (hit.firstEntry().id !in state.dismissedHitIds) {
                kept.addEntry(hit)
            }
        }
        kept
    }
    // hits-favorite-all (v10.375.0): one
    // partition of the whole recent-hits
    // list; button count, confirm count
    // and the merge-only import share the
    // same id set, already-favorited
    // counted apart. Collapsing the list
    // to the first ten never shrinks it.
    val hitsFavMissingIds =
        linkedHashSetEntry<String>(
            recentHits.sizeEntry() * 2 + 2
        )
    var hitsFavAlready = 0
    for (hit in recentHits) {
        val hitApp = hit.firstEntry()
        if (hitApp.id in state.favorites) {
            hitsFavAlready++
        } else {
            hitsFavMissingIds.addEntry(hitApp.id)
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("订阅管理", onBack)
        AppPageList {
            itemEntry(key = "sub-summary", contentType = "sub-summary") {
                V19Card(primary = true) {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconNotificationsActive,
                            tint = appOnPrimaryContainerColorEntry()
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            "订阅了 ${categorySubs.sizeEntry()} 个分类、" +
                                "${authorSubs.sizeEntry()} 位作者、" +
                                "${state.subscriptions.sizeEntry()} 个单应用更新",
                            color = appOnPrimaryContainerColorEntry(),
                            modifier = sharedWeightEntry(1f)
                        )
                    }
                    if (recentHits.isNotEmptyEntry()) {
                        SpacerH6Entry()
                        AppBodySemiBoldTextEntry(
                            "最近命中 ${recentHits.sizeEntry()} 个，往下翻就能看。",
                            color = appOnPrimaryContainerColorEntry()
                        )
                    }
                    // catalog-sub-cap-1000
                    // (v10.507.0): state the
                    // shared category+author
                    // cap on the summary card.
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        catalogSubCapText(),
                        color = appOnPrimaryContainerColorEntry()
                    )
                }
            }
            if (orphanTotal > 0) {
                itemEntry(key = "sub-orphan", contentType = "sub-orphan") {
                    AppOutlinedButtonEntry(
                        onClick = { confirmOrphan = true },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconDelete
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            orphanSubButtonText(orphanTotal)
                        )
                    }
                }
            }
            itemEntry(key = "sub-gate", contentType = "sub-gate") {
                GroupCard {
                    SwitchRowEntry(
                        IconNotifications,
                        "目录变更提醒",
                        if (state.settings.notifyCatalogChanges) {
                            "开着：订阅命中会发通知，也会记进通知中心"
                        } else {
                            "关着：订阅命中不会提醒，打开后才提醒"
                        },
                        state.settings.notifyCatalogChanges,
                    ) { value ->
                        state.updateSettingsEntry(
                            state.settings.copy(
                                notifyCatalogChanges = value,
                            )
                        )
                        note = if (value) {
                            "目录变更提醒已打开，订阅命中会提醒你。"
                        } else {
                            "目录变更提醒已关，订阅命中暂时不会提醒。"
                        }
                    }
                }
            }
            if (note != null) {
                itemEntry(key = "sub-note", contentType = "sub-note") {
                    AppBodySemiBoldTextEntry(
                        note ?: "",
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingHorizontal4
                    )
                }
            }

            if (subs.isNotEmptyEntry()) {
                itemEntry(key = "sub-mine-title", contentType = "sub-mine-title") {
                    V19SectionTitleEntry("我的分类与作者订阅")
                }
                val shownSubs = if (showAllSubs) {
                    subs
                } else {
                    subs.takeCachedEntry(15)
                }
                itemsEntry(shownSubs, key = { "mine-${it.key}" }, contentType = { "app" }) { sub ->
                    SubscriptionRow(
                        state,
                        sub,
                        expanded = expandedKey == sub.key,
                        onToggleExpand = {
                            expandedKey = if (expandedKey == sub.key) {
                                null
                            } else {
                                sub.key
                            }
                            hapticsTickEntry()
                        },
                        onApp = onApp,
                        onNote = { note = it }
                    )
                }
                if (subs.sizeEntry() > 15) {
                    itemEntry(key = "subs-expand", contentType = "subs-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllSubs = !showAllSubs
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllSubs) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        subs.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
                itemEntry(key = "sub-clear", contentType = "sub-clear") {
                    AppOutlinedButtonEntry(
                        onClick = { confirmClear = true },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconDelete
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("清空分类与作者订阅")
                    }
                }
            }

            if (hitRemoveFeedback != null) {
                itemEntry(key = "sub-hit-remove-feedback", contentType = "sub-hit-remove-feedback") {
                    AppBodySemiBoldTextEntry(
                        hitRemoveFeedback ?: "",
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingHorizontal4
                    )
                }
            }
            if (recentHits.isNotEmptyEntry()) {
                itemEntry(key = "sub-hits-title", contentType = "sub-hits-title") {
                    V19SectionTitleEntry("最近命中的新应用")
                }
                // hits-favorite-all (v10.375.0)
                if (hitsFavMissingIds
                        .isNotEmptyEntry() ||
                    hitsFavoriteFeedback != null
                ) {
                    itemEntry(key = "hits-favorite-all", contentType = "hits-favorite-all") {
                        AppColumnEntry(
                            modifier = SharedFillMaxWidth
                        ) {
                            if (hitsFavMissingIds
                                    .isNotEmptyEntry()
                            ) {
                                AppOutlinedButtonFullEntry(
                                    onClick = {
                                        confirmHitsFavorite =
                                            true
                                        hapticsTickEntry()
                                    },
                                ) {
                                    AppIconEntry(
                                        IconFavorite,
                                        modifier =
                                            SharedSize18
                                    )
                                    SpacerW6Entry()
                                    AppPlainTextEntry(
                                        hitsFavoriteButtonText(
                                            hitsFavMissingIds
                                                .sizeEntry()
                                        )
                                    )
                                }
                            }
                            val hitsFb =
                                hitsFavoriteFeedback
                            if (hitsFb != null) {
                                SpacerH6Entry()
                                AppBodyTextEntry(
                                    hitsFb,
                                    color = appPrimaryColorEntry()
                                )
                            }
                        }
                        if (confirmHitsFavorite) {
                            AppAlertDialogEntry(
                                onDismissRequest = {
                                    confirmHitsFavorite =
                                        false
                                },
                                title = {
                                    AppPlainTextEntry(
                                        hitsFavoriteConfirmTitleText()
                                    )
                                },
                                text = {
                                    AppPlainTextEntry(
                                        hitsFavoriteConfirmText(
                                            hitsFavMissingIds
                                                .sizeEntry(),
                                            hitsFavAlready,
                                        )
                                    )
                                },
                                confirmButton = {
                                    AppButtonEntry(
                                        onClick = {
                                            confirmHitsFavorite =
                                                false
                                            val added =
                                                state.importFavoritesEntry(
                                                    hitsFavMissingIds
                                                )
                                            hitsFavoriteFeedback =
                                                hitsFavoriteFeedbackText(
                                                    added,
                                                    hitsFavAlready,
                                                )
                                            hapticsTickEntry()
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            hitsFavoriteConfirmButtonText(
                                                hitsFavMissingIds
                                                    .sizeEntry()
                                            )
                                        )
                                    }
                                },
                                dismissButton = {
                                    AppTextButtonEntry(
                                        onClick = {
                                            confirmHitsFavorite =
                                                false
                                        },
                                    ) {
                                        AppPlainTextEntry(
                                            "先不"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                val shownHits = if (showAllHits) {
                    recentHits
                } else {
                    recentHits.takeCachedEntry(10)
                }
                itemsEntry(shownHits, key = { "hit-${it.firstEntry().listKey}" }, contentType = { "app" }) { hit ->
                    val app = hit.firstEntry()
                    AppCardEntry(
                        onClick = { onApp(app) },
                        modifier = SharedFillMaxWidth,
                        shape = appLargeShapeEntry(),
                        containerColor = appSurfaceContainerLowColorEntry(),
                    ) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidthPadding14,
                        ) {
                            AppIconEntry(app)
                            SpacerW14Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    app.name
                                )
                                AppBodyTextEntry(
                                    "${app.author} · ${app.category} · " +
                                        formatDateTimeEntry(hit.secondEntry()) +
                                        " 发现",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                AppBodyTextEntry(
                                    app.intro,
                                    color = appOnSurfaceVariantColorEntry(),
                                    maxLines = 3
                                )
                                // hits-download
                                // (v10.440.0): the
                                // same install
                                // button as the
                                // catalog rows.
                                // External goes
                                // to the official
                                // page, offline
                                // disables it,
                                // busy states
                                // show as-is and
                                // never re-queue.
                                SpacerH10Entry()
                                InstallButtonEntry(
                                    app = app,
                                    installed = state
                                        .installedEntry(app),
                                    download = state
                                        .downloads[app.id]
                                        ?: SharedDownloadIdle,
                                    onDownload = {
                                        state.downloadEntry(
                                            app
                                        )
                                    },
                                    onInstall = {
                                        state.installEntry(
                                            app
                                        )
                                    },
                                    onOpen = {
                                        state.openEntry(app)
                                    },
                                    onCancel = {
                                        state
                                            .cancelDownloadEntry(
                                                app
                                            )
                                    },
                                    modifier =
                                        SharedFillMaxWidth,
                                )
                                // subscription-hit-remove
                                // (v10.463.0): dismiss
                                // this hit only; the
                                // subscription, favorite
                                // and any download stay.
                                AppTextButtonEntry(
                                    onClick = {
                                        val remaining =
                                            if (state.dismissSubscriptionHit(app)) {
                                                recentHits.sizeEntry() - 1
                                            } else {
                                                recentHits.sizeEntry()
                                            }
                                        hitRemoveFeedback =
                                            subscriptionHitRemoveFeedbackText(
                                                app.name,
                                                remaining,
                                            )
                                    },
                                    modifier =
                                        SharedFillMaxWidth,
                                ) {
                                    AppPlainTextEntry(
                                        subscriptionHitRemoveButtonText()
                                    )
                                }
                            }
                            AppDescribedIconEntry(
                                IconNewReleases,
                                contentDescription = "订阅命中",
                                tint = appPrimaryColorEntry()
                            )
                        }
                    }
                }
            }

                if (recentHits.sizeEntry() > 10) {
                    itemEntry(key = "hits-expand", contentType = "hits-expand") {
                        AppTextButtonEntry(
                            onClick = {
                                showAllHits = !showAllHits
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllHits) {
                                    "收起，只看前十个"
                                } else {
                                    "展开全部 " +
                                        recentHits.sizeEntry() + " 个"
                                }
                            )
                        }
                    }
                }
            itemEntry(key = "sub-categories-title", contentType = "sub-categories-title") {
                V19SectionTitleEntry("订阅分类")
            }
            itemEntry(key = "sub-categories", contentType = "sub-categories") {
                GroupCard {
                    if (state.apps.isEmptyEntry()) {
                        AppBodyTextEntry(
                            "目录还没加载好，分类先列出来，" +
                                "订阅开关照样能开。",
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingH18V12
                        )
                    }
                    for (category in categories) {
                        val count = categoryCounts[category] ?: 0
                        val checked =
                            category.lowercaseEntry() in checkedCategories
                        SwitchRowEntry(
                            categoryIconEntry(category),
                            category,
                            (CATEGORY_INTROS[category] ?: "") +
                                if (count > 0) {
                                    " 现在收录 $count 个。"
                                } else {
                                    " 现在还没有收录。"
                                } +
                                if (checked) {
                                    " 已订阅，有新收录就提醒。"
                                } else {
                                    ""
                                },
                            checked,
                        ) {
                            val nowOn =
                                state.toggleCatalogSubscriptionEntry(
                                    CatalogSubscriptionKind.CATEGORY,
                                    category
                                )
                            note = if (nowOn) {
                                "已订阅分类「$category」，有新收录就提醒你。"
                            } else if (!checked) {
                                // catalog-sub-cap-1000
                                // (v10.507.0): off->off
                                // is a full store.
                                catalogSubFullText(
                                    "分类", category,
                                )
                            } else {
                                "已取消订阅分类「$category」。"
                            }
                        }
                    }
                }
            }

            itemEntry(key = "sub-authors-title", contentType = "sub-authors-title") {
                V19SectionTitleEntry("订阅作者")
            }
            itemEntry(key = "sub-authors-subscribed-only", contentType = "sub-author-search") {
                AppColumnBareEntry {
                    AppOutlinedTextFieldEntry(
                        value = authorQuery,
                        // Query cap (v9.8.0): 100 chars,
                        // same as the main search field.
                        onValueChange = {
                            authorQuery = it.takeEntry(100)
                        },
                        label = { AppPlainTextEntry("搜作者名") },
                        placeholder = { AppPlainTextEntry("比如作者的 GitHub 名") },
                        leadingIcon = {
                            AppIconEntry(
                                IconSearch
                            )
                        },
                        singleLine = true,
                        shape = appLargeShapeEntry(),
                        modifier = SharedFillMaxWidth
                    )
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        if (authors.isEmptyEntry()) {
                            "目录还没加载好，作者列表等目录出来再看。"
                        } else {
                            "目录里共 ${authors.sizeEntry()} 位作者，" +
                                "按收录数量排。订阅后这位作者有" +
                                "新 App 收录就提醒你。"
                        },
                        color = appOnSurfaceVariantColorEntry()
                    )
                    if (subscribedAuthorRows.isNotEmptyEntry() ||
                        authorsSubscribedOnly
                    ) {
                        SpacerH8Entry()
                        if (authorsSubscribedOnly) {
                            AppButtonEntry(
                                onClick = {
                                    authorsSubscribedOnly = false
                                    hapticsTickEntry()
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppIconEntry(
                                    IconPerson
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("看全部作者")
                            }
                        } else {
                            AppOutlinedButtonEntry(
                                onClick = {
                                    authorsSubscribedOnly = true
                                    hapticsTickEntry()
                                },
                                modifier = SharedFillMaxWidth,
                            ) {
                                AppIconEntry(
                                    IconPerson
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry(
                                    "只看已订阅的（" +
                                        subscribedAuthorRows
                                            .sizeEntry() + "）"
                                )
                            }
                        }
                    }
                }
            }
            if (authors.isNotEmptyEntry() && shownAuthors.isEmptyEntry()) {
                itemEntry(key = "sub-author-empty", contentType = "sub-author-empty") {
                    EmptyStateEntry(
                        icon = IconSearch,
                        title = if (authorsSubscribedOnly &&
                            authorQuery.isBlankEntry()
                        ) {
                            "还没有订阅的作者"
                        } else if (authorsSubscribedOnly) {
                            "已订阅里没搜到这位作者"
                        } else {
                            "没找到这位作者"
                        },
                        subtitle = if (authorsSubscribedOnly) {
                            "点下面看全部作者，订阅后这里就能只看已订阅的。"
                        } else {
                            "换个写法再搜，或清空搜索看全部作者。"
                        },
                        actionLabel = if (authorsSubscribedOnly) {
                            "看全部作者"
                        } else {
                            "清空搜索"
                        },
                        onAction = {
                            authorsSubscribedOnly = false
                            authorQuery = ""
                        }
                    )
                }
            }
            // v6.28.0: authors are grouped by exact name, so
            // "Foo" and "foo" are two rows whose lowercased
            // keys collided and crashed; index joins the key.
            itemsIndexedEntry(
                shownAuthors,
                key = { index, entry ->
                    // Perf (v6.37.0): precomputed lowercase
                    // (entry.third), same key as before.
                    "author-${entry.third}" + "-$index"
                },
                contentType = { _, _ -> "author" },
            ) { _, (author, apps, authorKey) ->
                val checked = authorKey in checkedAuthors
                GroupCard {
                    SwitchRowEntry(
                        IconPerson,
                        author,
                        "收录了 ${apps.sizeEntry()} 个：" +
                            // Perf (v6.66.0): take +
                            // joinToString copied; build
                            // the first three directly.
                            buildString {
                                var shown = 0
                                for (app in apps) {
                                    if (shown >= 3) break
                                    if (shown > 0) appendEntry('、')
                                    appendEntry(app.name)
                                    shown++
                                }
                            } +
                            if (apps.sizeEntry() > 3) {
                                " 等"
                            } else {
                                ""
                            } +
                            if (checked) {
                                "。已订阅，有新收录就提醒。"
                            } else {
                                ""
                            },
                        checked,
                    ) {
                        val nowOn = state.toggleCatalogSubscriptionEntry(
                            CatalogSubscriptionKind.AUTHOR, author
                        )
                        note = if (nowOn) {
                            "已订阅作者「$author」，有新收录就提醒你。"
                        } else if (!checked) {
                            // catalog-sub-cap-1000
                            // (v10.507.0): off->off
                            // is a full store.
                            catalogSubFullText(
                                "作者", author,
                            )
                        } else {
                            "已取消订阅作者「$author」。"
                        }
                    }
                    // author-apps-expand
                    // (v10.366.0): browse this
                    // author's whole in-catalog
                    // list in place; the switch
                    // above stays subscribe-only.
                    val authorExpanded =
                        expandedAuthor == author
                    AppTextButtonEntry(
                        onClick = {
                            expandedAuthor =
                                if (authorExpanded) {
                                    null
                                } else {
                                    author
                                }
                            authorAppsShowAll = false
                            note = null
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            if (authorExpanded) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            },
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            authorAppsButtonText(
                                apps.sizeEntry(),
                                authorExpanded,
                            )
                        )
                    }
                    if (authorExpanded) {
                        val shownAuthorApps =
                            if (authorAppsShowAll) {
                                apps
                            } else {
                                apps.takeCachedEntry(15)
                            }
                        for (app in shownAuthorApps) {
                            val authorAppInfo =
                                state.installedEntry(app)
                            val authorAppUpdate =
                                authorAppInfo != null &&
                                    hasUpdateEntry(
                                        app, authorAppInfo
                                    )
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .clickableEntry(
                                        role = SharedRoleButton
                                    ) {
                                        onApp(app)
                                    }
                                    .thenEntry(
                                        SharedPaddingH18V10
                                    ),
                            ) {
                                AppIconEntry(app, size = 44)
                                SpacerW14Entry()
                                AppColumnEntry(
                                    modifier =
                                        sharedWeightEntry(1f)
                                ) {
                                    AppTitleTextEntry(
                                        app.name,
                                        maxLines = 1,
                                        overflow =
                                            SharedOverflowEllipsis
                                    )
                                    AppBodyTextEntry(
                                        authorAppRowStatusText(
                                            app.category,
                                            app.versionName,
                                            authorAppInfo
                                                ?.versionName,
                                            authorAppInfo != null,
                                            authorAppUpdate,
                                            app.isExternal,
                                        ),
                                        color =
                                            if (authorAppUpdate) {
                                                appPrimaryColorEntry()
                                            } else {
                                                appOnSurfaceVariantColorEntry()
                                            }
                                    )
                                }
                            }
                        }
                        if (apps.sizeEntry() > 15) {
                            AppTextButtonEntry(
                                onClick = {
                                    authorAppsShowAll =
                                        !authorAppsShowAll
                                    hapticsTickEntry()
                                },
                            ) {
                                AppIconEntry(
                                    if (authorAppsShowAll) {
                                        IconExpandLess
                                    } else {
                                        IconExpandMore
                                    },
                                    modifier = SharedSize18
                                )
                                SpacerW6Entry()
                                AppPlainTextEntry(
                                    authorAppsExpandAllText(
                                        apps.sizeEntry(),
                                        authorAppsShowAll,
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (authorQuery.isBlankEntry() &&
                !authorsSubscribedOnly &&
                authors.sizeEntry() > 12
            ) {
                itemEntry(key = "sub-authors-toggle", contentType = "sub-authors-toggle") {
                    AppTextButtonEntry(
                        onClick = {
                            authorsExpanded = !authorsExpanded
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            if (authorsExpanded) {
                                IconExpandLess
                            } else {
                                IconExpandMore
                            },
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            if (authorsExpanded) {
                                "收起，只看前十二位"
                            } else {
                                "展开全部 ${authors.sizeEntry()} 位"
                            }
                        )
                    }
                }
            }

            itemEntry(key = "sub-single-title", contentType = "sub-single-title") {
                V19SectionTitleEntry("单应用更新订阅")
            }
            itemEntry(key = "sub-single", contentType = "sub-single") {
                // sub-single-status (v10.318.0):
                // mutually exclusive buckets summing
                // to the in-catalog subscriptions.
                var subUpdateCount = 0
                var subLatestCount = 0
                var subMissingCount = 0
                for (app in singleApps) {
                    val subInfo = state.installedEntry(app)
                    when {
                        subInfo == null -> subMissingCount++
                        hasUpdateEntry(app, subInfo) ->
                            subUpdateCount++
                        else -> subLatestCount++
                    }
                }
                GroupCard {
                    if (singleApps.isEmptyEntry()) {
                        AppBodyTextEntry(
                            "还没订阅单个 App。在任意 App 详情页打开" +
                                "「更新提醒订阅」，装着的它有新版就" +
                                "发通知。",
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingH18V14
                        )
                    } else {
                        AppBodyTextEntry(
                            subSingleSummaryText(
                                singleApps.sizeEntry(),
                                subUpdateCount,
                                subLatestCount,
                                subMissingCount,
                                if (state.apps.isNotEmptyEntry()) {
                                    state.subscriptions.sizeEntry() -
                                        singleApps.sizeEntry()
                                } else {
                                    0
                                },
                            ),
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingH18V10
                        )
                    }
                    for (app in singleApps) {
                        val subRowInfo = state.installedEntry(app)
                        val subRowUpdate = subRowInfo != null &&
                            hasUpdateEntry(app, subRowInfo)
                        val subRowDl = state.downloads[app.id]
                        val subRowKind = when (subRowDl) {
                            is DownloadState.Downloading -> 1
                            DownloadState.Queued -> 2
                            DownloadState.Verifying -> 3
                            is DownloadState.ReadyToInstall -> 4
                            else -> 0
                        }
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleButton) {
                                    onApp(app)
                                }
                                .thenEntry(SharedPaddingH18V10),
                        ) {
                            AppIconEntry(app, size = 44)
                            SpacerW14Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleTextEntry(
                                    app.name,
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppBodyTextEntry(
                                    subSingleRowStatusText(
                                        subRowInfo?.versionName,
                                        subRowInfo != null,
                                        subRowUpdate,
                                        app.isExternal,
                                        app.id in
                                            state.ignoredUpdates,
                                        subRowKind,
                                        app.versionName,
                                    ),
                                    color = if (subRowUpdate) {
                                        appPrimaryColorEntry()
                                    } else {
                                        appOnSurfaceVariantColorEntry()
                                    }
                                )
                                if (subRowUpdate &&
                                    !app.isExternal &&
                                    subRowKind == 0
                                ) {
                                    AppOutlinedButtonEntry(
                                        onClick = {
                                            if (state.offlineMode) {
                                                note =
                                                    subSingleOfflineText()
                                            } else {
                                                state.downloadEntry(app)
                                                note =
                                                    subSingleQueuedText(
                                                        app.name
                                                    )
                                            }
                                        }
                                    ) {
                                        AppPlainTextEntry("下载新版")
                                    }
                                }
                            }
                            AppSwitchEntry(
                                checked = true,
                                onCheckedChange = {
                                    state.toggleSubscriptionEntry(app)
                                    note = "已取消「${app.name}」的更新订阅。"
                                }
                            )
                        }
                    }
                }
            }
            // single-sub-clear (v10.452.0):
            // category/author subs had a clear
            // button, single-app subs only had
            // per-row switches (and no row at
            // all once out of the catalog).
            // Count is the whole subscription
            // set, same as the summary above.
            if (state.subscriptions.isNotEmptyEntry()) {
                itemEntry(key = "sub-single-clear", contentType = "sub-single-clear") {
                    AppOutlinedButtonEntry(
                        onClick = {
                            confirmClearSingle = true
                            hapticsTickEntry()
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconDelete
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            singleSubClearButtonText(
                                state.subscriptions
                                    .sizeEntry()
                            )
                        )
                    }
                }
            }
            val singleClearFb = singleSubFeedback
            if (singleClearFb != null &&
                state.subscriptions.isEmptyEntry()
            ) {
                itemEntry(key = "sub-single-clear-feedback", contentType = "sub-single-clear-feedback") {
                    AppBodySemiBoldTextEntry(
                        singleClearFb,
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingHorizontal4
                    )
                }
            }
            itemEntry(key = "sub-how", contentType = "sub-how") {
                V19Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconInfo,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW10Entry()
                        AppTitleBoldTextEntry(
                            "提醒是怎么工作的"
                        )
                    }
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        "每次目录刷新成功后，商店把这次新收录的 " +
                            "App 和你的订阅比对：命中的发一条通知，" +
                            "同时记进通知中心，点开能直达详情。" +
                            "订阅时目录里已经有的 App 不会补提醒；" +
                            "每个订阅还能单独打开「更新也提醒」。" +
                            "订阅会跟着设置备份一起导出恢复。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            itemEntry(key = "sub-bottom", contentType = "sub-bottom") { SpacerH24Entry() }
        }
    }

    if (confirmOrphan) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmOrphan = false },
            title = { AppPlainTextEntry("清理失效订阅？") },
            text = {
                AppPlainTextEntry(
                    orphanSubDialogText(
                        orphanSingleCount,
                        orphanAuthors.sizeEntry(),
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val validIds =
                            hashSetEntry<String>(
                                singleApps.sizeEntry() * 2 + 2
                            )
                        for (app in singleApps) {
                            validIds.addEntry(app.id)
                        }
                        val removed = state
                            .pruneOrphanSubscriptions(
                                validIds, orphanAuthors,
                            )
                        confirmOrphan = false
                        note = orphanSubFeedbackText(
                            removed.firstEntry(),
                            removed.secondEntry(),
                        )
                    },
                ) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = { confirmOrphan = false }
                ) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }

    if (confirmClear) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClear = false },
            title = { AppPlainTextEntry("清空分类与作者订阅？") },
            text = {
                AppPlainTextEntry(
                    "共 ${subs.sizeEntry()} 个订阅会被取消，之后有新收录" +
                        "不再提醒。单应用更新订阅不受影响。" +
                        "想恢复只能重新一个个订阅。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        state.clearCatalogSubscriptionsEntry()
                        expandedKey = null
                        confirmClear = false
                        note = "分类与作者订阅已清空。"
                    },
                ) { AppPlainTextEntry("清空") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmClear = false }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }

    // single-sub-clear (v10.452.0): confirm
    // names the real total and, once the
    // catalog has loaded, the in-catalog /
    // not-in-catalog split summing to it.
    if (confirmClearSingle) {
        AppAlertDialogEntry(
            onDismissRequest = {
                confirmClearSingle = false
            },
            title = {
                AppPlainTextEntry(
                    singleSubClearTitleText()
                )
            },
            text = {
                AppPlainTextEntry(
                    singleSubClearDialogText(
                        state.subscriptions
                            .sizeEntry(),
                        singleApps.sizeEntry(),
                        orphanSingleCount,
                        state.apps.isNotEmptyEntry(),
                    )
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val removed = state
                            .clearSingleSubscriptions()
                        confirmClearSingle = false
                        singleSubFeedback =
                            singleSubClearFeedbackText(
                                removed
                            )
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("清空") }
            },
            dismissButton = {
                AppTextButtonEntry(
                    onClick = {
                        confirmClearSingle = false
                    }
                ) {
                    AppPlainTextEntry("先留着")
                }
            }
        )
    }
}

@Composable
private fun SubscriptionRow(
    state: StoreState,
    sub: CatalogSubscription,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onApp: (CatalogApp) -> Unit,
    onNote: (String) -> Unit,
) {
    val matching = rememberEntry(state.apps, sub.key) {
        subMatchingCached(state.apps, sub)
    }
    // Slim (v4.8.0): default 12, expandable to every match
    // (previously the rest were only a count, names hidden).
    var showAllMatching by rememberFalseStateEntry(sub.key)
    GroupCard {
        AppColumnPaddingH18 {
            AppCenterRowEntry(
                modifier = SharedFillMaxWidth
                    .clickableEntry(role = SharedRoleButton) { onToggleExpand() }
                    .thenEntry(SharedPaddingV12),
            ) {
                AppIconEntry(
                    if (sub.kind == SharedCatalogSubscriptionKindCategory) {
                        categoryIconEntry(sub.value)
                    } else {
                        IconPerson
                    },
                    tint = appPrimaryColorEntry()
                )
                SpacerW16Entry()
                AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                    AppTitleTextEntry(
                        sub.displayLabel
                    )
                    AppBodyTextEntry(
                        "现在收录 ${matching.sizeEntry()} 个" +
                            if (sub.createdAtMillis > 0) {
                                " · " + formatDateTimeEntry(
                                    sub.createdAtMillis,
                                ) + " 订阅"
                            } else {
                                ""
                            } +
                            if (sub.lastAlertAtMillis > 0) {
                                " · 上次提醒 " + formatDateTimeEntry(
                                    sub.lastAlertAtMillis
                                )
                            } else {
                                " · 还没提醒过"
                            },
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
                AppDescribedIconEntry(
                    if (expanded) {
                        IconExpandLess
                    } else {
                        IconExpandMore
                    },
                    contentDescription = if (expanded) {
                        "收起"
                    } else {
                        "展开看收录的 App"
                    },
                    tint = appOnSurfaceVariantColorEntry()
                )
            }
            AppFadeVisibilityEntry(expanded) {
                AppColumnBareEntry {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidthPaddingVertical6,
                    ) {
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSmallSemiBoldTextEntry("更新也提醒")
                            AppBodyTextEntry(
                                "这个订阅下的 App 出新版时也提醒，" +
                                    "不只是新收录",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerW12Entry()
                        AppSwitchEntry(
                            checked = sub.notifyUpdates,
                            onCheckedChange = { value ->
                                state.setCatalogSubscriptionNotifyUpdatesEntry(
                                    sub, value
                                )
                                onNote(
                                    if (value) {
                                        sub.displayLabel +
                                            "已打开更新提醒。"
                                    } else {
                                        sub.displayLabel +
                                            "已关更新提醒，只提醒新收录。"
                                    }
                                )
                            }
                        )
                    }
                    if (matching.isEmptyEntry()) {
                        AppBodyTextEntry(
                            "目录里现在还没有这个订阅下的 App，" +
                                "有新收录会第一时间提醒你。",
                            color = appOnSurfaceVariantColorEntry(),
                            modifier = SharedPaddingV8
                        )
                    }
                    val shownMatching = if (showAllMatching) {
                        matching
                    } else {
                        // Perf (v6.63.0): take copied per
                        // recomposition; cap-stop collect.
                        val out = arrayListEntry<CatalogApp>(12)
                        for (app in matching) {
                            if (out.sizeEntry() >= 12) break
                            out.addEntry(app)
                        }
                        out
                    }
                    for (app in shownMatching) {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleButton) {
                                    onApp(app)
                                }
                                .thenEntry(SharedPaddingV8),
                        ) {
                            AppIconEntry(app, size = 40)
                            SpacerW12Entry()
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTextEntry(
                                    app.name,
                                    style = sharedTextStyleEntry(9, SharedFontWeightSemiBold),
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                                AppBodyTextEntry(
                                    "${app.versionName} · ${app.category}" +
                                        " · ${app.author}",
                                    color = appOnSurfaceVariantColorEntry(),
                                    maxLines = 1,
                                    overflow = SharedOverflowEllipsis
                                )
                            }
                        }
                    }
                    if (matching.sizeEntry() > 12) {
                        AppTextButtonEntry(
                            onClick = {
                                showAllMatching = !showAllMatching
                                hapticsTickEntry()
                            },
                        ) {
                            AppPlainTextEntry(
                                if (showAllMatching) {
                                    "收起，只看前十二个"
                                } else {
                                    "展开全部 ${matching.sizeEntry()} 个"
                                }
                            )
                            AppIconEntry(
                                if (showAllMatching) {
                                    IconExpandLess
                                } else {
                                    IconExpandMore
                                }
                            )
                        }
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            state.toggleCatalogSubscriptionEntry(
                                sub.kind, sub.value
                            )
                            onNote("已取消订阅${sub.displayLabel}。")
                        },
                        modifier = SharedFillMaxWidthPaddingV10,
                    ) {
                        AppIconEntry(
                            IconDelete
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("取消这个订阅")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 性能与内存 (performance audit + real controls)
// ---------------------------------------------------------------------

@Immutable
private data class MemorySnapshot(
    val heapUsedBytes: Long,
    val heapMaxBytes: Long,
    val deviceAvailBytes: Long,
    val deviceTotalBytes: Long,
    val lowMemory: Boolean,
    val processPssKb: Long
)

private inline fun readMemorySnapshot(context: Context): MemorySnapshot {
    val runtime = Runtime.getRuntime()
    val heapUsed = runtime.totalMemory() - runtime.freeMemory()
    val manager = context.getSystemServiceEntry(
        SharedActivityService,
    ) as? ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager?.getMemoryInfo(info)
    val debugInfo = Debug.MemoryInfo()
    Debug.getMemoryInfo(debugInfo)
    return MemorySnapshot(
        heapUsedBytes = heapUsed,
        heapMaxBytes = runtime.maxMemory(),
        deviceAvailBytes = info.availMem,
        deviceTotalBytes = info.totalMem,
        lowMemory = info.lowMemory,
        processPssKb = debugInfo.totalPss.toLongEntry()
    )
}

@Composable
private fun PerfBar(
    label: String,
    valueText: String,
    fraction: Float,
    over: Boolean = false,
) {
    AppColumnFillMaxWidth {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
        ) {
            AppBodyTextEntry(
                label,
                modifier = sharedWeightEntry(1f)
            )
            SpacerW12Entry()
            AppBodySemiBoldTextEntry(
                valueText,
                color = if (over) {
                    appErrorColorEntry()
                } else {
                    appOnSurfaceColorEntry()
                }
            )
        }
        SpacerH4Entry()
        AppLinearProgressEntry(
            progress = { fraction.coerceInEntry(0f, 1f) },
            modifier = sharedThenClipEntry(SharedFillMaxWidthHeight6, appExtraSmallShapeEntry()),
            color = if (over) { appErrorColorEntry() } else { appPrimaryColorEntry() }
        )
    }
}

@Composable
private fun PerfKindCard(summary: PerfKindSummary) {
    val kind = summary.kind
    V19Card {
        AppCenterRowEntry() {
            AppIconEntry(
                if (summary.isEmpty) {
                    IconInfo
                } else if (summary.withinReference == true) {
                    IconCheckCircle
                } else {
                    IconErrorOutline
                },
                tint = when {
                    summary.isEmpty ->
                        appOnSurfaceVariantColorEntry()
                    summary.withinReference == true ->
                        appPrimaryColorEntry()
                    else -> appErrorColorEntry()
                }
            )
            SpacerW10Entry()
            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                AppTitleBoldTextEntry(
                    kind.label
                )
                AppBodyTextEntry(
                    kind.description,
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
        SpacerH10Entry()
        if (summary.isEmpty) {
            AppBodyTextEntry(
                "还没记录过。用几次商店、刷新几次目录后，" +
                    "这里会自己有数。",
                color = appOnSurfaceVariantColorEntry()
            )
        } else {
            val median = summary.medianMillis
            if (median != null) {
                PerfBarEntry(
                    label = "中位耗时（参考线 " +
                        formatPerfMillisEntry(kind.referenceMillis) + "）",
                    valueText = formatPerfMillisEntry(median),
                    fraction = median.toFloatEntry() /
                        (kind.referenceMillis * 2f),
                    over = median > kind.referenceMillis
                )
                SpacerH8Entry()
            }
            AppBodySemiBoldTextEntry(
                summary.verdict()
            )
            // perf-trend-exact (v10.410.0):
            // exact trend percent under the
            // verdict; too few samples says
            // why, no successful samples
            // shows no row.
            val trendPercent = summary.trendPercent
            val trendText = perfTrendText(
                trendPercent,
                summary.sampleCount
            )
            if (trendText != null) {
                SpacerH4Entry()
                AppBodyTextEntry(
                    trendText,
                    color = when {
                        summary.trendPercent != null &&
                            summary.trendPercent < 0 ->
                            appPrimaryColorEntry()
                        summary.trendPercent != null &&
                            summary.trendPercent > 0 ->
                            appErrorColorEntry()
                        else ->
                            appOnSurfaceVariantColorEntry()
                    }
                )
            }
            if (summary.sampleCount > 0) {
                SpacerH4Entry()
                AppBodyTextEntry(
                    "样本 ${summary.sampleCount} 条 · 最近 " +
                        formatPerfMillisEntry(summary.lastMillis ?: -1) +
                        " · 平均 " +
                        formatPerfMillisEntry(summary.averageMillis ?: -1) +
                        " · p95 " +
                        formatPerfMillisEntry(summary.p95Millis ?: -1) +
                        " · 最快 " +
                        formatPerfMillisEntry(summary.minMillis ?: -1) +
                        " · 最慢 " +
                        formatPerfMillisEntry(summary.maxMillis ?: -1) +
                        if (summary.lastAtMillis > 0) {
                            " · 上次 " +
                                formatDateTimeEntry(summary.lastAtMillis)
                        } else {
                            ""
                        },
                    color = appOnSurfaceVariantColorEntry()
                )
            }
        }
    }
}

@Composable
internal fun PerformanceScreen(
    state: StoreState,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var tick by rememberZeroIntStateEntry()
    var note by rememberNullState<String>()
    var confirmClearPerf by rememberFalseStateEntry()
    var confirmCleanIcons by rememberFalseStateEntry()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val report = rememberEntry(tick) { PerfAuditStore.report(context) }
    val usage = rememberEntry(tick) { StorageManager.usageStorageManagerEntry(context) }
    val memory = rememberEntry(tick) { readMemorySnapshot(context) }
    var iconCoverage by rememberEntry {
        mutableStateEntry<Pair<Int, Int>?>(null)
    }
    launchedEffectEntry(state.apps, tick) {
        val apps = state.apps
        iconCoverage = withIoEntry {
            // Slim (v6.21.0): one pass instead of map+filter+count.
            // Perf (v10.7.0): cached count from one
            // directory listing, not a stat per app;
            // numbers unchanged.
            var total = 0
            for (app in apps) {
                if (!app.iconUrl.isNullOrBlankEntry()) {
                    total++
                }
            }
            val cached = IconPreloader.countCachedIconsIconPreloaderEntry(
                context, apps, countBlankUrls = false
            )
            cached to total
        }
    }
    val settings = state.settings

    AppColumnFillMaxSize {
        SubTopBarEntry("性能与内存", onBack)
        AppPageList {
            itemEntry(key = "perf-summary", contentType = "perf-summary") {
                V19Card(primary = true) {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconSpeed,
                            tint = appOnPrimaryContainerColorEntry()
                        )
                        SpacerW10Entry()
                        AppHeadlineBoldTextEntry(
                            if (report.isEmpty) {
                                "还没有耗时记录"
                            } else {
                                "已记录 ${report.totalSamples} 条耗时" +
                                    if (report.totalFailures > 0) {
                                        "，${report.totalFailures} 条失败"
                                    } else {
                                        ""
                                    }
                            },
                            color = appOnPrimaryContainerColorEntry(),
                            modifier = sharedWeightEntry(1f)
                        )
                        AppIconButtonEntry( onClick = {
                            tick++
                            note = "已重新读取内存、缓存和耗时记录。"
                            hapticsTickEntry()
                        }) {
                            AppDescribedIconEntry(
                                IconRefresh,
                                contentDescription = "重新读取",
                                tint = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                    if (memory.lowMemory) {
                        SpacerH6Entry()
                        AppBodySemiBoldTextEntry(
                            "系统现在报内存紧张，滑列表和打开详情" +
                                "可能变慢；关掉几个后台 App 会好些。",
                            color = appErrorColorEntry()
                        )
                    }
                }
            }
            if (note != null) {
                itemEntry(key = "perf-note", contentType = "perf-note") {
                    AppBodySemiBoldTextEntry(
                        note ?: "",
                        color = appPrimaryColorEntry(),
                        modifier = SharedPaddingHorizontal4
                    )
                }
            }

            itemEntry(key = "perf-kinds-title", contentType = "perf-kinds-title") {
                V19SectionTitleEntry("启动与目录耗时")
            }
            itemsEntry(
                report.summaries,
                key = { "perf-${it.kind.id}" },
                contentType = { "perf" },
            ) { summary ->
                PerfKindCard(summary)
            }
            if (report.recentSamples.isNotEmptyEntry()) {
                itemEntry(key = "perf-recent", contentType = "perf-recent") {
                    V19Card {
                        AppTitleBoldTextEntry(
                            "最近记录"
                        )
                        SpacerH6Entry()
                        for (sample in report.recentSamples) {
                            AppBodyTextEntry(
                                formatDateTimeEntry(sample.timeMillis) +
                                    " · ${sample.summaryLine()}",
                                color = if (sample.ok) {
                                    appOnSurfaceVariantColorEntry()
                                } else {
                                    appErrorColorEntry()
                                },
                                modifier = SharedPaddingV3
                            )
                        }
                    }
                }
            }
            itemEntry(key = "perf-report-actions", contentType = "perf-report-actions") {
                AppFlowRowSpaced8 {
                    AppOutlinedButtonEntry(
                        onClick = {
                            note = if (tryCopyTextEntry(
                                    clipboard,
                                    report.toShareText()
                                )
                            ) {
                                "性能审计报告已复制，" +
                                    "可以粘贴到反馈里。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            IconContentCopy
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("复制审计报告")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            try {
                                context.safeStartActivityEntry(
                                    createChooserEntry(
                                        sendIntentEntry()
                                            .applyEntry {
                                                type = "text/plain"
                                                putExtra(
                                                    SharedIntentExtraText,
                                                    report.toShareText()
                                                )
                                            },
                                        "分享性能审计报告",
                                    )
                                )
                            } catch (e: Exception) {
                                note = "调起分享失败：${e.messageEntry()}"
                            }
                        },
                    ) {
                        AppIconEntry(
                            IconShare
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("分享报告")
                    }
                    if (!report.isEmpty) {
                        AppOutlinedButtonEntry(
                            onClick = { confirmClearPerf = true },
                        ) {
                            AppIconEntry(
                                IconDelete
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry("清空耗时记录")
                        }
                    }
                }
            }

            itemEntry(key = "perf-memory-title", contentType = "perf-memory-title") {
                V19SectionTitleEntry("内存与图片缓存")
            }
            itemEntry(key = "perf-memory", contentType = "perf-memory") {
                V19Card {
                    PerfBarEntry(
                        label = "商店进程堆内存",
                        valueText = formatSizeEntry(memory.heapUsedBytes) +
                            " / 上限 " +
                            formatSizeEntry(memory.heapMaxBytes),
                        fraction = if (memory.heapMaxBytes > 0) {
                            memory.heapUsedBytes.toFloatEntry() /
                                memory.heapMaxBytes.toFloatEntry()
                        } else {
                            0f
                        },
                        over = memory.heapMaxBytes > 0 &&
                            memory.heapUsedBytes >
                            memory.heapMaxBytes * 3 / 4
                    )
                    SpacerH12Entry()
                    PerfBarEntry(
                        label = "手机可用内存",
                        valueText = formatSizeEntry(
                            memory.deviceAvailBytes,
                        ) + " / 共 " +
                            formatSizeEntry(memory.deviceTotalBytes),
                        fraction = if (memory.deviceTotalBytes > 0) {
                            memory.deviceAvailBytes.toFloatEntry() /
                                memory.deviceTotalBytes.toFloatEntry()
                        } else {
                            0f
                        },
                        over = memory.lowMemory
                    )
                    SpacerH10Entry()
                    AppBodyTextEntry(
                        "商店进程实际占用约 " +
                            formatSizeEntry(memory.processPssKb * 1024) +
                            "（含图片和系统库）。图标缓存 " +
                            formatSizeEntry(usage.iconCacheBytes) +
                            "，共 ${usage.iconCacheCount} 个文件；" +
                            "目录缓存 " +
                            formatSizeEntry(usage.catalogCacheBytes) +
                            "，目录里现在 ${state.apps.sizeEntry()} 个 App。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    val coverage = iconCoverage
                    if (coverage != null && coverage.secondEntry() > 0) {
                        SpacerH12Entry()
                        PerfBarEntry(
                            label = "目录图标已缓存",
                            valueText = "${coverage.firstEntry()} / " +
                                "${coverage.secondEntry()} 个",
                            fraction = coverage.firstEntry().toFloatEntry() /
                                coverage.secondEntry().toFloatEntry()
                        )
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            if (coverage.firstEntry() >= coverage.secondEntry()) {
                                "图标都缓存好了，滑列表不用等网络。"
                            } else {
                                "还没缓存的图标滑到时才加载；" +
                                    "打开下面的预加载能提前拉好。"
                            },
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    SpacerH12Entry()
                    AppOutlinedButtonEntry(
                        onClick = { confirmCleanIcons = true },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(
                            IconCleaningServices
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry(
                            "清理图标缓存（" +
                                formatSizeEntry(usage.iconCacheBytes) + "）"
                        )
                    }
                }
            }

            itemEntry(key = "perf-presets-title", contentType = "perf-presets-title") {
                V19SectionTitleEntry("流畅与省流量")
            }
            itemEntry(key = "perf-presets", contentType = "perf-presets") {
                V19Card {
                    AppTitleBoldTextEntry(
                        "一键档位"
                    )
                    SpacerH4Entry()
                    AppBodyTextEntry(
                        "流畅优先：打开商店就预加载图标，滑列表" +
                            "直接显示。均衡：仅 Wi-Fi 时预加载，" +
                            "每次最多 60 张。省流量：不预加载，" +
                            "滑到哪加载到哪。三个档位改的都是" +
                            "下面这组真实设置，随时能再改。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    // perf-preset-balanced (v10.389.0)
                    val presetCode = perfPresetCode(
                        settings.imagePreloadPolicyOption,
                        settings.imagePreloadCount,
                        settings.preloadScreenshots,
                    )
                    SpacerH6Entry()
                    AppBodySemiBoldTextEntry(
                        perfPresetCurrentText(presetCode),
                        color = appPrimaryColorEntry()
                    )
                    SpacerH12Entry()
                    AppFlowRowSpaced8 {
                        AppButtonEntry(
                            onClick = {
                                state.updateImagePreloadPolicyEntry(
                                    ImagePreloadPolicy.ALWAYS
                                )
                                state.updateImagePreloadCountEntry(120)
                                note = "已切到流畅优先：总是预加载，" +
                                    "每次最多 120 张。"
                                hapticsDoubleClickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconSpeed
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                perfPresetButtonText(presetCode, 1)
                            )
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                state.updateImagePreloadPolicyEntry(
                                    ImagePreloadPolicy.WIFI_ONLY
                                )
                                state.updateImagePreloadCountEntry(60)
                                state.updatePreloadScreenshotsEntry(false)
                                note =
                                    perfPresetBalancedFeedbackText()
                                hapticsDoubleClickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconTune
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                perfPresetButtonText(presetCode, 2)
                            )
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                state.updateImagePreloadPolicyEntry(
                                    ImagePreloadPolicy.OFF
                                )
                                state.updatePreloadScreenshotsEntry(false)
                                note = "已切到省流量：不预加载图片，" +
                                    "滑到哪加载到哪。"
                                hapticsDoubleClickEntry()
                            },
                        ) {
                            AppIconEntry(
                                IconTune
                            )
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                perfPresetButtonText(presetCode, 3)
                            )
                        }
                    }
                }
            }
            itemEntry(key = "perf-preload", contentType = "perf-preload") {
                GroupCard {
                    AppColumnPaddingH18V12 {
                        AppTitleBoldTextEntry(
                            "图片预加载"
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "现在：" +
                                settings.imagePreloadPolicyOption.label +
                                "，" +
                                settings.imagePreloadPolicyOption
                                    .description +
                                "。每次最多 " +
                                settings.imagePreloadCount + " 张" +
                                if (state.offlineMode) {
                                    "。离线模式开着，预加载暂停。"
                                } else {
                                    "。"
                                },
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH10Entry()
                        AppFlowRowSpaced8 {
                            for (policy in ImagePreloadPolicy.entries) {
                                AppFilterChipEntry(
                                    selected =
                                        settings.imagePreloadPolicyOption ==
                                        policy,
                                    onClick = {
                                        state.updateImagePreloadPolicyEntry(
                                            policy
                                        )
                                        note = "图片预加载已改成「" +
                                            policy.label + "」。"
                                    },
                                    label = { AppPlainTextEntry(policy.label) }, border = appFilterChipBorderEntry(true, settings.imagePreloadPolicyOption ==
                                        policy)
                                )
                            }
                        }
                        SpacerH10Entry()
                        AppTitleSmallSemiBoldTextEntry("每次预加载张数")
                        SpacerH6Entry()
                        AppFlowRowSpaced8 {
                            for (count in imagePreloadCountPresets) {
                                AppFilterChipEntry(
                                    selected =
                                        settings.imagePreloadCount ==
                                        count,
                                    onClick = {
                                        state.updateImagePreloadCountEntry(
                                            count
                                        )
                                        note = if (count == 0) {
                                            "每次预加载 0 张，" +
                                                "等于不预加载。"
                                        } else {
                                            "每次最多预加载 $count 张图片。"
                                        }
                                    },
                                    label = {
                                        AppPlainTextEntry(
                                            if (count == 0) {
                                                "0 张"
                                            } else {
                                                "$count 张"
                                            }
                                        )
                                    }, border = appFilterChipBorderEntry(true, settings.imagePreloadCount ==
                                        count)
                                )
                            }
                        }
                    }
                    SwitchRowEntry(
                        IconApps,
                        "预加载截图",
                        "连详情页截图一起提前拉好，占流量和缓存更多",
                        settings.preloadScreenshots,
                    ) { value ->
                        state.updatePreloadScreenshotsEntry(value)
                        note = if (value) {
                            "已打开截图预加载。"
                        } else {
                            "已关截图预加载，只预加载图标。"
                        }
                    }
                    AppColumnPaddingH18V12 {
                        AppButtonEntry(
                            onClick = { state.runPreloadNowEntry() },
                            enabled = !state.preloadRunning,
                            modifier = SharedFillMaxWidth,
                        ) {
                            if (state.preloadRunning) {
                                AppLoading20Entry()
                                SpacerW8Entry()
                                AppPlainTextEntry("正在预加载…")
                            } else {
                                AppIconEntry(
                                    IconDownload
                                )
                                SpacerW8Entry()
                                AppPlainTextEntry("立即预加载图片")
                            }
                        }
                        val preloadNote = state.preloadNote
                        if (preloadNote != null) {
                            SpacerH8Entry()
                            AppBodyTextEntry(
                                preloadNote,
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                }
            }
            itemEntry(key = "perf-download", contentType = "perf-download") {
                GroupCard {
                    AppColumnPaddingH18V12 {
                        AppTitleBoldTextEntry(
                            "同时下载个数"
                        )
                        SpacerH4Entry()
                        AppBodyTextEntry(
                            "现在同时下 ${settings.downloadConcurrency} " +
                                "个。个数多总速度可能更快，但每个" +
                                "都慢、也更吃内存；网络差时 1 个" +
                                "更稳。",
                            color = appOnSurfaceVariantColorEntry()
                        )
                        SpacerH10Entry()
                        AppFlowRowSpaced8 {
                            for (count in 1..3) {
                                AppFilterChipEntry(
                                    selected =
                                        settings.downloadConcurrency ==
                                        count,
                                    onClick = {
                                        state.updateSettingsEntry(
                                            settings.copy(
                                                downloadConcurrency =
                                                count,
                                            )
                                        )
                                        note = "同时下载已改成 $count 个，" +
                                            "排队中的会按新个数走。"
                                    },
                                    label = { AppPlainTextEntry("$count 个") }, border = appFilterChipBorderEntry(true, settings.downloadConcurrency ==
                                        count)
                                )
                            }
                        }
                    }
                    SwitchRowEntry(
                        IconRefresh,
                        "打开商店自动刷新目录",
                        "关掉后启动更快、更省流量，目录要手动刷新",
                        settings.autoRefresh,
                    ) { value ->
                        state.updateSettingsEntry(
                            settings.copy(autoRefresh = value)
                        )
                        note = if (value) {
                            "已打开自动刷新目录。"
                        } else {
                            "已关自动刷新，目录靠手动刷新。"
                        }
                    }
                }
            }
            itemEntry(key = "perf-how", contentType = "perf-how") {
                V19Card {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconStorage,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW10Entry()
                        AppTitleBoldTextEntry(
                            "这些数字哪来的"
                        )
                    }
                    SpacerH6Entry()
                    AppBodyTextEntry(
                        "耗时是商店每次启动、读本地目录、联网" +
                            "刷新时自己掐表记的；内存和缓存是点开" +
                            "这页时现读的系统数字。列表滑起来卡" +
                            "不卡没有单独测——图标缓存覆盖率和" +
                            "预加载设置就是最直接的影响，上面都能改。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            itemEntry(key = "perf-bottom", contentType = "perf-bottom") { SpacerH24Entry() }
        }
    }

    if (confirmClearPerf) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmClearPerf = false },
            title = { AppPlainTextEntry("清空耗时记录？") },
            text = {
                AppPlainTextEntry(
                    "共 ${report.totalSamples + report.totalFailures} " +
                        "条记录会被删掉，之后重新积累。" +
                        "设置和缓存不受影响。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        PerfAuditStore.clear(context)
                        confirmClearPerf = false
                        tick++
                        note = "耗时记录已清空。"
                        hapticsTickEntry()
                    },
                ) { AppPlainTextEntry("清空") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmClearPerf = false }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
    if (confirmCleanIcons) {
        AppAlertDialogEntry(
            onDismissRequest = { confirmCleanIcons = false },
            title = { AppPlainTextEntry("清理图标缓存？") },
            text = {
                AppPlainTextEntry(
                    "会删掉 ${formatSizeEntry(usage.iconCacheBytes)}" +
                        " 的图标和截图缓存。之后滑到时重新加载，" +
                        "没网时图标会先显示占位图。"
                )
            },
            confirmButton = {
                AppButtonEntry(
                    onClick = {
                        val freed = StorageCleaner.cleanIconsStorageCleanerEntry(context)
                        confirmCleanIcons = false
                        tick++
                        note = "图标缓存已清理，腾出 " +
                            formatSizeEntry(freed) + "。"
                        hapticsDoubleClickEntry()
                    },
                ) { AppPlainTextEntry("清理") }
            },
            dismissButton = {
                AppTextButtonEntry( onClick = { confirmCleanIcons = false }) {
                    AppPlainTextEntry("取消")
                }
            }
        )
    }
}

// ---------------------------------------------------------------------
// 详情分享卡图片导出 (share-card image export)
// ---------------------------------------------------------------------

@Immutable
private data class ShareCardColors(
    val surface: Int,
    val header: Int,
    val onHeader: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val badge: Int,
    val onBadge: Int,
    val primary: Int,
    val personalBox: Int,
    val onPersonalBox: Int
)

private inline fun textPaint(
    sizePx: Float,
    color: Int,
    bold: Boolean = false,
): TextPaint = TextPaint(SharedPaintAntiAliasFlag).applyEntry {
    textSize = sizePx
    this.color = color
    typeface = if (bold) {
        Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    } else {
        Typeface.DEFAULT
    }
}

private inline fun wrappedLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int,
    maxLines: Int,
): StaticLayout = StaticLayout.Builder
    .obtain(text, 0, text.lengthEntry(), paint, widthPx.coerceAtLeastEntry(1))
    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
    .setLineSpacing(0f, 1.18f)
    .setMaxLines(maxLines)
    .setEllipsize(TextUtils.TruncateAt.END)
    .build()

// Perf (v10.27.0): every card section was laid
// out twice -- once to measure its height for
// the bitmap size, once again to draw it. The
// measured layout is now drawn directly; the
// card pixels are unchanged.
private inline fun drawLayout(
    canvas: Canvas,
    layout: StaticLayout,
    x: Float,
    y: Float,
): Float {
    canvas.save()
    canvas.translate(x, y)
    layout.draw(canvas)
    canvas.restore()
    return y + layout.height
}

private inline fun drawRoundedBitmap(
    canvas: Canvas,
    bitmap: Bitmap,
    dest: RectF,
    radius: Float,
) {
    val path = Path().applyEntry {
        addRoundRect(dest, radius, radius, Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(path)
    // Center-crop the source into dest.
    val scale = maxEntry(
        dest.width() / bitmap.width.toFloatEntry(),
        dest.height() / bitmap.height.toFloatEntry()
    )
    val srcW = (dest.width() / scale).toIntEntry().coerceInEntry(1, bitmap.width)
    val srcH = (dest.height() / scale).toIntEntry().coerceInEntry(1, bitmap.height)
    val srcX = ((bitmap.width - srcW) / 2).coerceAtLeastEntry(0)
    val srcY = ((bitmap.height - srcH) / 2).coerceAtLeastEntry(0)
    canvas.drawBitmap(
        bitmap,
        Rect(srcX, srcY, srcX + srcW, srcY + srcH),
        dest,
        paintEntry(SharedPaintAntiAliasFlag or Paint.FILTER_BITMAP_FLAG)
    )
    canvas.restore()
}

/**
 * Render [card] to a PNG-ready bitmap (1080 wide). Only facts
 * the data layer put on the card are drawn; a missing icon
 * becomes an honest letter tile, a missing screenshot simply
 * leaves the section out. Colors come from the live M3E theme
 * so the card matches the store's current look.
 */
private fun renderShareCardBitmap(
    card: AppShareCard,
    icon: Bitmap?,
    screenshot: Bitmap?,
    colors: ShareCardColors,
): Bitmap {
    val width = 1080
    val margin = 72f
    val contentWidth = (width - margin * 2).toIntEntry()
    val titlePaint = textPaintEntry(64f, colors.onHeader, bold = true)
    val authorPaint = textPaintEntry(40f, colors.onHeader)
    val badgePaint = textPaintEntry(34f, colors.onBadge, bold = true)
    val introPaint = textPaintEntry(42f, colors.onSurface)
    val factLabelPaint = textPaintEntry(38f, colors.onSurfaceVariant)
    val factValuePaint = textPaintEntry(38f, colors.onSurface)
    val personalPaint = textPaintEntry(38f, colors.onPersonalBox)
    val footerPaint = textPaintEntry(32f, colors.onSurfaceVariant)
    val linkPaint = textPaintEntry(32f, colors.primary)

    val iconSize = 200f
    val titleWidth = (contentWidth - iconSize - 36).toIntEntry()
    val titleLayout = wrappedLayoutEntry(
        card.title, titlePaint, titleWidth, 2
    )
    val titleHeight = titleLayout.height
    val authorText = "作者：${card.author} · ${card.category}"
    val authorLayout = wrappedLayoutEntry(
        authorText, authorPaint, titleWidth, 2
    )
    val authorHeight = authorLayout.height
    val headerHeight = margin + maxEntry(
        iconSize, titleHeight + 14f + authorHeight,
    ) + 56f
    val introLayout = if (card.intro.isBlankEntry()) {
        null
    } else {
        wrappedLayoutEntry(card.intro, introPaint, contentWidth, 4)
    }
    val introHeight = introLayout?.height ?: 0
    val screenshotHeight = if (screenshot != null) 420f else 0f
    val personalLayout =
        if (card.personalLine.isNullOrBlankEntry()) {
            null
        } else {
            wrappedLayoutEntry(
                card.personalLine, personalPaint,
                contentWidth - 64, 3
            )
        }
    val personalHeight = personalLayout?.letEntry {
        it.height + 48
    } ?: 0
    // Fail-safe (v10.6.0): badge/fact counts and
    // card height were unbounded, so corrupt card
    // data could draw pills off-card or allocate
    // a bitmap tall enough to exhaust memory.
    // Real cards carry <=5 badges and <=8 facts.
    val shownBadges = card.badges.takeEntry(8)
    val shownFacts = card.facts.takeEntry(12)
    var factsHeight = 0f
    val factLayouts = arrayListEntry<StaticLayout>(shownFacts.sizeEntry())
    for (fact in shownFacts) {
        val layout = wrappedLayoutEntry(
            fact.value, factValuePaint, 600, 2
        )
        factLayouts.addEntry(layout)
        factsHeight += maxEntry(58f, layout.height + 14f)
    }
    val linkLayout =
        if (card.officialUrl.isNullOrBlankEntry()) {
            null
        } else {
            wrappedLayoutEntry(
                card.officialUrl, linkPaint, contentWidth, 2
            )
        }
    val linkHeight = linkLayout?.letEntry {
        it.height + 10
    } ?: 0
    val footerLayout = wrappedLayoutEntry(
        card.footer, footerPaint, contentWidth, 2
    )
    val footerHeight = footerLayout.height
    val totalHeight = (
        headerHeight + 44f + 64f + 36f +
            (if (introHeight > 0) introHeight + 36f else 0f) +
            (if (screenshotHeight > 0) screenshotHeight + 36f else 0f) +
            (if (personalHeight > 0) personalHeight + 36f else 0f) +
            factsHeight + 36f + linkHeight + footerHeight + margin
        ).toIntEntry().coerceInEntry(900, 4200)

    val bitmap = Bitmap.createBitmap(
        width, totalHeight, Bitmap.Config.ARGB_8888
    )
    val canvas = Canvas(bitmap)
    canvas.drawColor(colors.surface)
    // Header band with rounded bottom corners.
    val headerPaint = paintEntry(SharedPaintAntiAliasFlag).applyEntry {
        color = colors.header
    }
    canvas.drawRoundRect(
        rectFEntry(0f, -80f, width.toFloatEntry(), headerHeight),
        64f, 64f, headerPaint
    )
    // Icon, or an honest letter tile when there is none.
    val iconRect = rectFEntry(
        margin, margin, margin + iconSize, margin + iconSize
    )
    if (icon != null) {
        drawRoundedBitmapEntry(canvas, icon, iconRect, 44f)
    } else {
        val tilePaint = paintEntry(SharedPaintAntiAliasFlag).applyEntry {
            color = colors.primary
        }
        canvas.drawRoundRect(iconRect, 44f, 44f, tilePaint)
        val letter = card.title.trimEntry().firstDirectOrNull()
            ?.toStringEntry() ?: "?"
        val letterPaint = textPaintEntry(96f, colors.surface, bold = true)
        letterPaint.textAlign = Paint.Align.CENTER
        val metrics = letterPaint.fontMetrics
        canvas.drawText(
            letter,
            iconRect.centerX(),
            iconRect.centerY() -
                (metrics.ascent + metrics.descent) / 2f,
            letterPaint
        )
    }
    var y = drawLayoutEntry(
        canvas, titleLayout,
        margin + iconSize + 36f, margin
    )
    drawLayoutEntry(
        canvas, authorLayout,
        margin + iconSize + 36f, y + 14f
    )

    y = headerHeight + 44f
    // Badges as pills, wrapping to a second row if needed.
    var badgeX = margin
    val badgeRowTop = y
    for (badge in shownBadges) {
        val badgeText = TextUtils.ellipsize(
            badge, badgePaint, contentWidth - 44f,
            TextUtils.TruncateAt.END,
        ).toStringEntry()
        val textWidth = badgePaint.measureText(badgeText)
        val pillWidth = (textWidth + 44f)
            .coerceInEntry(0f, contentWidth.toFloatEntry())
        if (badgeX + pillWidth > width - margin &&
            badgeX > margin
        ) {
            badgeX = margin
            y += 76f
        }
        val pillPaint = paintEntry(SharedPaintAntiAliasFlag).applyEntry {
            color = colors.badge
        }
        canvas.drawRoundRect(
            rectFEntry(badgeX, y, badgeX + pillWidth, y + 60f),
            30f, 30f, pillPaint
        )
        val metrics = badgePaint.fontMetrics
        canvas.drawText(
            badgeText,
            badgeX + 22f,
            y + 30f - (metrics.ascent + metrics.descent) / 2f,
            badgePaint
        )
        badgeX += pillWidth + 18f
    }
    y = maxEntry(y, badgeRowTop) + 60f + 36f

    if (introLayout != null) {
        y = drawLayoutEntry(
            canvas, introLayout, margin, y,
        ) + 36f
    }
    if (screenshot != null) {
        drawRoundedBitmapEntry(
            canvas, screenshot,
            rectFEntry(
                margin, y, width - margin, y + screenshotHeight,
            ),
            36f
        )
        y += screenshotHeight + 36f
    }
    if (!card.personalLine.isNullOrBlankEntry()) {
        val boxHeight = personalHeight.toFloatEntry()
        val boxPaint = paintEntry(SharedPaintAntiAliasFlag).applyEntry {
            color = colors.personalBox
        }
        canvas.drawRoundRect(
            rectFEntry(margin, y, width - margin, y + boxHeight),
            32f, 32f, boxPaint
        )
        if (personalLayout != null) {
            drawLayoutEntry(
                canvas, personalLayout,
                margin + 32f, y + 24f
            )
        }
        y += boxHeight + 36f
    }
    for (index in shownFacts.indicesEntry()) {
        val fact = shownFacts[index]
        val layout = factLayouts[index]
        canvas.drawText(
            fact.label, margin,
            y + 42f, factLabelPaint
        )
        drawLayoutEntry(
            canvas, layout, margin + 300f, y
        )
        y += maxEntry(58f, layout.height + 14f)
    }
    y += 36f
    if (linkLayout != null) {
        y = drawLayoutEntry(
            canvas, linkLayout, margin, y,
        ) + 10f
    }
    drawLayoutEntry(
        canvas, footerLayout, margin, y
    )
    return bitmap
}

private fun shareCardCaption(card: AppShareCard): String {
    val text = card.shareText()
    return if (text.containsEntry(card.title)) {
        text
    } else {
        "【${card.title}" + "】\n$text"
    }
}

private inline fun saveShareCardToGallery(
    context: Context,
    card: AppShareCard,
    bitmap: Bitmap,
): Boolean {
    return try {
        val resolver = context.contentResolver
        val collection = if (
            SharedSdkInt >= SharedVersionCodeQ
        ) {
            MediaStore.Images.Media.getContentUri(
                MediaStore.VOLUME_EXTERNAL_PRIMARY
            )
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().applyEntry {
            put(MediaStore.Images.Media.DISPLAY_NAME, card.imageFileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (SharedSdkInt >= SharedVersionCodeQ) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/TuxunOpen"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(collection, values) ?: return false
        val written = resolver.openOutputStream(uri)?.use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }
        if (SharedSdkInt >= SharedVersionCodeQ) {
            val done = ContentValues().applyEntry {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, done, null, null)
        }
        true
    } catch (_: Exception) {
        false
    }
}

/**
 * Share-card preview + export. The personal rating/note only
 * enters the card when the user flips the switch here (data
 * layer rule); the default card is catalog facts only.
 */
@Composable
internal fun ShareCardDialog(
    state: StoreState,
    app: CatalogApp,
    onDismiss: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    val scope = appCoroutineScopeEntry()
    val personal = state.ratingNoteOfEntry(app)
    val hasPersonal = personal != null && !personal.isEmpty
    var includePersonal by rememberFalseStateEntry(app.id)
    var bitmap by rememberNullState<Bitmap>(app.id)
    var busy by rememberTrueState(app.id)
    var note by rememberNullState<String>(app.id)
    val card = rememberEntry(app, includePersonal, state.installedTick) {
        AppShareCards.build(
            app = app,
            context = context,
            installed = state.installedEntry(app),
            includePersonal = includePersonal && hasPersonal
        )
    }
    val scheme = appColorSchemeEntry()
    // Perf (v10.68.0): ten toArgb conversions
    // and the colors object were rebuilt on
    // every recomposition; remembered by
    // scheme identity, same values.
    val colors = rememberEntry(scheme) {
        ShareCardColors(
        surface = scheme.surface.toArgbEntry(),
        header = scheme.primaryContainer.toArgbEntry(),
        onHeader = scheme.onPrimaryContainer.toArgbEntry(),
        onSurface = scheme.onSurface.toArgbEntry(),
        onSurfaceVariant = scheme.onSurfaceVariant.toArgbEntry(),
        badge = scheme.secondaryContainer.toArgbEntry(),
        onBadge = scheme.onSecondaryContainer.toArgbEntry(),
        primary = scheme.primary.toArgbEntry(),
        personalBox = scheme.tertiaryContainer.toArgbEntry(),
        onPersonalBox = scheme.onTertiaryContainer.toArgbEntry()
        )
    }
    launchedEffectEntry(card) {
        busy = true
        note = null
        bitmap = try {
            // Perf (v10.7.0): icon and screenshot
            // load in parallel instead of one after
            // the other; same images, same card.
            val (icon, shot) = coroutineScope {
                val iconJob = async {
                    card.iconUrl?.letEntry { url ->
                        loadImageCachedEntry(context, url)
                            ?.asAndroidBitmap()
                    }
                }
                val shotJob = async {
                    card.screenshotUrl?.letEntry { url ->
                        loadImageCachedEntry(context, url)
                            ?.asAndroidBitmap()
                    }
                }
                iconJob.await() to shotJob.await()
            }
            withDefaultEntry {
                renderShareCardBitmap(card, icon, shot, colors)
            }
        } catch (e: Exception) {
            note = "分享卡生成失败：${e.messageEntry() ?: "未知错误"}。" +
                "可以先用文字分享。"
            null
        }
        busy = false
    }

    Dialog(onDismissRequest = onDismiss, properties = SharedDialogProperties) {
        AppCardEntry(
            modifier = SharedFillMaxWidthHeightInMax760,
            shape = appExtraLargeShapeEntry(),
            containerColor = appSurfaceColor(),
        ) {
            AppColumnSpaced12Entry(modifier = SharedFillMaxWidth
                    .verticalScrollWithScrollbarEntry()
                    .thenEntry(SharedPadding20)) {
                AppHeadlineBoldTextEntry(
                    "分享卡片"
                )
                AppBodyTextEntry(
                    "生成一张图发给朋友，图里是这个 App 的" +
                        "介绍和官方链接。预览就是发出去的样子。",
                    color = appOnSurfaceVariantColorEntry()
                )
                val bmp = bitmap
                if (busy) {
                    AppColumnCenterBoth(modifier = SharedFillMaxWidth
                            .aspectRatioEntry(0.8f)) {
                        LoadingIndicator(
                            modifier = SharedSize48
                        )
                        SpacerH12Entry()
                        AppBodyTextEntry(
                            "正在生成分享卡…",
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                } else if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = app.name + " 分享卡预览",
                        modifier = sharedThenClipEntry(SharedFillMaxWidth, appLargeShapeEntry()),
                        contentScale = ContentScale.FillWidth
                    )
                } else {
                    EmptyStateEntry(
                        icon = IconErrorOutline,
                        title = "分享卡没生成出来",
                        subtitle = note
                            ?: "可以先用下面的文字分享。"
                    )
                }
                if (hasPersonal) {
                    AppCenterRowEntry(
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                            AppTitleSmallSemiBoldTextEntry("带上我的评分和笔记")
                            AppBodyTextEntry(
                                "默认不带。打开后卡片和配文里会" +
                                    "出现你的评分与笔记，发之前" +
                                    "看一眼预览。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        SpacerW12Entry()
                        AppSwitchEntry(
                            checked = includePersonal,
                            onCheckedChange = {
                                includePersonal = it
                                hapticsTickEntry()
                            }
                        )
                    }
                } else {
                    AppBodyTextEntry(
                        "你还没给这个 App 评分或写笔记，" +
                            "卡片只带目录资料。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
                if (note != null && bmp != null) {
                    AppBodySemiBoldTextEntry(
                        note ?: "",
                        color = appPrimaryColorEntry()
                    )
                }
                AppButtonEntry(
                    onClick = {
                        val ready = bitmap ?: return@AppButtonEntry
                        scope.launchEntry {
                            try {
                                val file = withIoEntry {
                                    val dir = fileEntry(
                                        context.filesDir, "share-cards",
                                    ).applyEntry {
                                        if (!exists()) mkdirs()
                                    }
                                    fileEntry(dir, card.imageFileName).applyEntry {
                                        outputStream().use { out ->
                                            ready.compress(
                                                Bitmap.CompressFormat.PNG,
                                                100, out
                                            )
                                        }
                                    }
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    context.packageName +
                                        ".fileprovider",
                                    file
                                )
                                val intent = sendIntentEntry()
                                    .applyEntry {
                                        type = "image/png"
                                        putExtra(
                                            Intent.EXTRA_STREAM, uri
                                        )
                                        putExtra(
                                            SharedIntentExtraSubject,
                                            card.title + " · 开源 App"
                                        )
                                        putExtra(
                                            SharedIntentExtraText,
                                            shareCardCaptionEntry(card)
                                        )
                                        addFlags(
                                            SharedIntentFlagGrantRead
                                        )
                                    }
                                context.safeStartActivityEntry(
                                    createChooserEntry(
                                        intent,
                                        "分享 ${card.title}" + " 卡片",
                                    )
                                )
                                hapticsTickEntry()
                            } catch (e: Exception) {
                                note = "调起图片分享失败：" +
                                    (e.messageEntry() ?: "未知错误") +
                                    "。可以先保存到相册再发。"
                            }
                        }
                    },
                    enabled = !busy && bitmap != null,
                    modifier = SharedFillMaxWidth,
                ) {
                    AppIconEntry(IconShare)
                    SpacerW8Entry()
                    AppPlainTextEntry("分享图片")
                }
                AppFlowRowSpaced8 {
                    AppOutlinedButtonEntry(
                        onClick = {
                            val ready = bitmap
                                ?: return@AppOutlinedButtonEntry
                            scope.launchEntry {
                                val ok = withIoEntry {
                                    saveShareCardToGallery(
                                        context, card, ready
                                    )
                                }
                                note = if (ok) {
                                    "已保存到相册的 TuxunOpen 文件夹。"
                                } else {
                                    "保存到相册失败，换分享图片试试。"
                                }
                                if (ok) hapticsDoubleClickEntry()
                            }
                        },
                        enabled = !busy && bitmap != null, borderEnabled = !busy && bitmap != null,
                    ) {
                        AppIconEntry(
                            IconSave
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("保存到相册")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            note = if (tryCopyTextEntry(
                                    clipboard,
                                    shareCardCaptionEntry(card)
                                )
                            ) {
                                "分享文字已复制。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(
                            IconContentCopy
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("复制文字")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            try {
                                context.safeStartActivityEntry(
                                    createChooserEntry(
                                        sendIntentEntry().applyEntry {
                                            type = "text/plain"
                                            putExtra(
                                                SharedIntentExtraSubject,
                                                card.title +
                                                    " · 开源 App"
                                            )
                                            putExtra(
                                                SharedIntentExtraText,
                                                shareCardCaptionEntry(card)
                                            )
                                        },
                                        "分享 ${card.title}",
                                    )
                                )
                                hapticsTickEntry()
                            } catch (e: Exception) {
                                note = "调起文字分享失败：" +
                                    (e.messageEntry() ?: "未知错误")
                            }
                        },
                    ) {
                        AppIconEntry(
                            IconShare
                        )
                        SpacerW8Entry()
                        AppPlainTextEntry("分享文字")
                    }
                }
                AppTextButtonEntry(
                    onClick = onDismiss,
                    modifier = SharedFillMaxWidth,
                ) { AppPlainTextEntry("关闭") }
            }
        }
    }
}

// Perf (v10.28.0): re-entry caches for the
// subscription page, keyed by source identities
// (subscribing, a history refresh or a catalog
// refresh swaps them). Same lists, sets, hits
// and order. UI-thread callers only.
private var subsPartitionSource:
    List<CatalogSubscription>? = null
private var subsPartitionCache: Pair<
    List<CatalogSubscription>,
    List<CatalogSubscription>,
    >? = null
private var checkedCatsSource:
    List<CatalogSubscription>? = null
private var checkedCatsCache: Set<String>? = null
private var checkedAuthorsSource:
    List<CatalogSubscription>? = null
private var checkedAuthorsCache: Set<String>? = null
private var matchedAuthorsSource: List<
    Triple<String, List<CatalogApp>, String>>? = null
private var matchedAuthorsQuery: String? = null
private var matchedAuthorsCache: List<
    Triple<String, List<CatalogApp>, String>>? = null
private var recentHitsSubsSource:
    List<CatalogSubscription>? = null
private var recentHitsHistorySource: List<
    CatalogChangeEntry>? = null
private var recentHitsAppsSource: List<CatalogApp>? = null
private var recentHitsCache:
    List<Pair<CatalogApp, Long>>? = null

private inline fun subsPartitionCached(
    subs: List<CatalogSubscription>,
): Pair<
    List<CatalogSubscription>,
    List<CatalogSubscription>,
    >? {
    val cached = subsPartitionCache
    return if (cached != null &&
        subsPartitionSource === subs
    ) {
        cached
    } else {
        null
    }
}

private inline fun subsPartitionStore(
    subs: List<CatalogSubscription>,
    built: Pair<
        List<CatalogSubscription>,
        List<CatalogSubscription>,
        >,
) {
    subsPartitionSource = subs
    subsPartitionCache = built
}

private inline fun checkedCatsCached(
    subs: List<CatalogSubscription>,
): Set<String>? {
    val cached = checkedCatsCache
    return if (cached != null &&
        checkedCatsSource === subs
    ) {
        cached
    } else {
        null
    }
}

private inline fun checkedCatsStore(
    subs: List<CatalogSubscription>,
    built: Set<String>,
) {
    checkedCatsSource = subs
    checkedCatsCache = built
}

private inline fun checkedAuthorsCached(
    subs: List<CatalogSubscription>,
): Set<String>? {
    val cached = checkedAuthorsCache
    return if (cached != null &&
        checkedAuthorsSource === subs
    ) {
        cached
    } else {
        null
    }
}

private inline fun checkedAuthorsStore(
    subs: List<CatalogSubscription>,
    built: Set<String>,
) {
    checkedAuthorsSource = subs
    checkedAuthorsCache = built
}

private inline fun matchedAuthorsCached(
    authors: List<Triple<String, List<CatalogApp>, String>>,
    query: String,
): List<Triple<String, List<CatalogApp>, String>>? {
    val cached = matchedAuthorsCache
    return if (cached != null &&
        matchedAuthorsSource === authors &&
        matchedAuthorsQuery == query
    ) {
        cached
    } else {
        null
    }
}

private inline fun matchedAuthorsStore(
    authors: List<Triple<String, List<CatalogApp>, String>>,
    query: String,
    built: List<Triple<String, List<CatalogApp>, String>>,
) {
    matchedAuthorsSource = authors
    matchedAuthorsQuery = query
    matchedAuthorsCache = built
}

private inline fun recentHitsCached(
    state: StoreState,
    subs: List<CatalogSubscription>,
): List<Pair<CatalogApp, Long>> {
    val cached = recentHitsCache
    if (cached != null &&
        recentHitsSubsSource === subs &&
        recentHitsHistorySource === state.changeHistory &&
        recentHitsAppsSource === state.apps
    ) {
        return cached
    }
    val seen = hashSetEntry<String>(40)
    val hits = arrayListEntry<Pair<CatalogApp, Long>>(20)
    val earliestSub =
        subs.minOfDirectOrNull { it.createdAtMillis }
    if (earliestSub != null) {
        val byId = state.appsByIdEntry()
        for (entry in state.changeHistory) {
            if (entry.timeMillis <= earliestSub) continue
            val eligible =
                arrayListEntry<CatalogSubscription>(subs.sizeEntry())
            for (sub in subs) {
                if (entry.timeMillis > sub.createdAtMillis) {
                    eligible.addEntry(sub)
                }
            }
            if (eligible.isEmptyEntry()) continue
            val alerts = CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
                eligible, byId, entry
            )
            for (app in CatalogSubscriptionAlerts
                .allAlertedApps(alerts)) {
                if (hits.sizeEntry() >= 20) break
                if (seen.addEntry(app.id)) {
                    hits.addEntry(app to entry.timeMillis)
                }
            }
            if (hits.sizeEntry() >= 20) break
        }
    }
    recentHitsSubsSource = subs
    recentHitsHistorySource = state.changeHistory
    recentHitsAppsSource = state.apps
    recentHitsCache = hits
    return hits
}

// Perf (v10.34.0): first-twelve cache for the
// subscription author table, keyed by table
// identity. Same rows, same order.
// UI-thread callers only (composition).
private var shownAuthorsSource:
    List<Triple<String, List<CatalogApp>, String>>? = null
private var shownAuthorsCache:
    List<Triple<String, List<CatalogApp>, String>>? = null

private inline fun shownAuthorsCached(
    matchedAuthors:
        List<Triple<String, List<CatalogApp>, String>>,
    showAll: Boolean,
): List<Triple<String, List<CatalogApp>, String>> {
    if (showAll) return matchedAuthors
    val cached = shownAuthorsCache
    if (cached != null &&
        shownAuthorsSource === matchedAuthors
    ) {
        return cached
    }
    // Cap-stop collect, exactly as before.
    val out = ArrayList<
        Triple<String, List<CatalogApp>, String>>(12)
    for (author in matchedAuthors) {
        if (out.sizeEntry() >= 12) break
        out.addEntry(author)
    }
    shownAuthorsSource = matchedAuthors
    shownAuthorsCache = out
    return out
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val authorTripleComparator:
    Comparator<Triple<String, List<CatalogApp>, String>> =
    compareByDescending<
        Triple<String, List<CatalogApp>, String>,
        > {
        it.secondEntry().sizeEntry()
    }.thenBy { it.third }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun V19SectionTitleEntry(text: String) {
    V19SectionTitle(text)
}

@Composable
private fun PerfBarEntry(
    label: String,
    valueText: String,
    fraction: Float,
    over: Boolean = false,
) {
    PerfBar(label, valueText, fraction, over)
}

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun textPaintEntry(
    sizePx: Float,
    color: Int,
    bold: Boolean = false,
): TextPaint =
    textPaint(sizePx, color, bold)

private inline fun wrappedLayoutEntry(
    text: String,
    paint: TextPaint,
    widthPx: Int,
    maxLines: Int,
): StaticLayout =
    wrappedLayout(text, paint, widthPx, maxLines)

private inline fun drawLayoutEntry(
    canvas: Canvas,
    layout: StaticLayout,
    x: Float,
    y: Float,
): Float =
    drawLayout(canvas, layout, x, y)

private inline fun drawRoundedBitmapEntry(
    canvas: Canvas,
    bitmap: Bitmap,
    dest: RectF,
    radius: Float,
) =
    drawRoundedBitmap(canvas, bitmap, dest, radius)

private inline fun shareCardCaptionEntry(card: AppShareCard): String =
    shareCardCaption(card)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.


// qr-code (v10.529.0): one shared QR
// dialog for the detail official link
// and the favorites short code. Encoding
// is local (ZXing core, Apache-2.0);
// black on white with a quiet margin in
// both themes, because scanners need
// the contrast. Content over capacity
// comes back null and the dialog says
// so with the caller's words instead of
// showing an unscannable blur.
private fun qrCodeBitmap(
    content: String,
): Bitmap? {
    return try {
        val hints = java.util.EnumMap<
            EncodeHintType, Any>(
            EncodeHintType::class.java
        )
        hints[EncodeHintType.CHARACTER_SET] =
            "UTF-8"
        hints[EncodeHintType.ERROR_CORRECTION] =
            ErrorCorrectionLevel.M
        hints[EncodeHintType.MARGIN] = 2
        val matrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            720,
            720,
            hints,
        )
        val width = matrix.width
        val height = matrix.height
        val pixels = IntArray(width * height)
        var index = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                pixels[index] =
                    if (matrix.get(x, y)) {
                        android.graphics.Color.BLACK
                    } else {
                        android.graphics.Color.WHITE
                    }
                index++
            }
        }
        Bitmap.createBitmap(
            pixels,
            width,
            height,
            Bitmap.Config.ARGB_8888,
        )
    } catch (_: Exception) {
        null
    }
}

// qr-scan-image (v10.535.0): decode a
// QR code from a picked image, fully
// on-device with the same ZXing core
// that encodes. Returns the decoded
// text, "" when the image loaded but
// held no readable QR code, and null
// when the image itself could not be
// read, so the caller can say which
// happened instead of one vague
// failure. Oversized images are
// sampled down first; an inverted
// code (light on dark) gets a second
// try. Nothing is uploaded.
internal fun decodeQrImageText(
    context: Context,
    uri: Uri,
): String? {
    val bitmap = try {
        val resolver = context.contentResolver
        val bounds =
            android.graphics.BitmapFactory
                .Options()
        bounds.inJustDecodeBounds = true
        val sized = resolver
            .openInputStream(uri)?.use { input ->
                android.graphics.BitmapFactory
                    .decodeStream(
                        input, null, bounds
                    )
                true
            } ?: false
        if (!sized || bounds.outWidth <= 0 ||
            bounds.outHeight <= 0
        ) {
            null
        } else {
            var sample = 1
            while (
                bounds.outWidth / sample > 2048 ||
                bounds.outHeight / sample > 2048
            ) {
                sample *= 2
            }
            val options =
                android.graphics.BitmapFactory
                    .Options()
            options.inSampleSize = sample
            resolver.openInputStream(uri)
                ?.use { input ->
                    android.graphics
                        .BitmapFactory
                        .decodeStream(
                            input, null, options
                        )
                }
        }
    } catch (_: Exception) {
        null
    } ?: return null
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return ""
    val pixels = IntArray(width * height)
    bitmap.getPixels(
        pixels, 0, width, 0, 0, width, height
    )
    val source = RGBLuminanceSource(
        width, height, pixels
    )
    val formats =
        java.util.ArrayList<BarcodeFormat>()
    formats.add(BarcodeFormat.QR_CODE)
    val hints = java.util.EnumMap<
        DecodeHintType, Any>(
        DecodeHintType::class.java
    )
    hints[DecodeHintType.TRY_HARDER] = true
    hints[DecodeHintType.POSSIBLE_FORMATS] =
        formats
    val reader = MultiFormatReader()
    try {
        return reader.decode(
            BinaryBitmap(
                HybridBinarizer(source)
            ),
            hints,
        ).text
    } catch (_: Exception) {
    }
    try {
        return reader.decode(
            BinaryBitmap(
                HybridBinarizer(source.invert())
            ),
            hints,
        ).text
    } catch (_: Exception) {
    }
    return ""
}

private fun saveQrCodeToGallery(
    context: Context,
    fileName: String,
    bitmap: Bitmap,
): Boolean {
    return try {
        val resolver = context.contentResolver
        val collection = if (
            SharedSdkInt >= SharedVersionCodeQ
        ) {
            MediaStore.Images.Media.getContentUri(
                MediaStore.VOLUME_EXTERNAL_PRIMARY
            )
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().applyEntry {
            put(
                MediaStore.Images.Media.DISPLAY_NAME,
                fileName,
            )
            put(
                MediaStore.Images.Media.MIME_TYPE,
                "image/png",
            )
            if (SharedSdkInt >= SharedVersionCodeQ) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/TuxunOpen",
                )
                put(
                    MediaStore.Images.Media.IS_PENDING,
                    1,
                )
            }
        }
        val uri = resolver.insert(
            collection, values
        ) ?: return false
        val written = resolver
            .openOutputStream(uri)?.use { out ->
                bitmap.compress(
                    Bitmap.CompressFormat.PNG,
                    100,
                    out,
                )
            } ?: false
        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }
        if (SharedSdkInt >= SharedVersionCodeQ) {
            val done = ContentValues().applyEntry {
                put(
                    MediaStore.Images.Media.IS_PENDING,
                    0,
                )
            }
            resolver.update(uri, done, null, null)
        }
        true
    } catch (_: Exception) {
        false
    }
}

@Composable
internal fun QrCodeDialog(
    title: String,
    content: String,
    caption: String,
    copyLabel: String,
    isLink: Boolean,
    fileName: String,
    tooLongText: String,
    onDismiss: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var note by rememberNullState<String>(content)
    val bitmap = rememberEntry(content) {
        qrCodeBitmap(content)
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = SharedDialogProperties,
    ) {
        AppCardEntry(
            modifier = SharedFillMaxWidthHeightInMax760,
            shape = appExtraLargeShapeEntry(),
            containerColor = appSurfaceColor(),
        ) {
            AppColumnSpaced12Entry(
                modifier = SharedFillMaxWidth
                    .verticalScrollWithScrollbarEntry()
                    .thenEntry(SharedPadding20)
            ) {
                AppHeadlineBoldTextEntry(title)
                AppBodyTextEntry(
                    caption,
                    color =
                        appOnSurfaceVariantColorEntry(),
                )
                val bmp = bitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = title,
                        modifier = SharedFillMaxWidth,
                        contentScale =
                            ContentScale.FillWidth,
                    )
                } else {
                    EmptyStateEntry(
                        icon = IconErrorOutline,
                        title = "二维码生成不了",
                        subtitle = tooLongText,
                    )
                }
                AppSelectableTextEntry {
                    AppBodyTextEntry(
                        content,
                        color =
                            appOnSurfaceVariantColorEntry(),
                    )
                }
                if (note != null) {
                    AppBodySemiBoldTextEntry(
                        note ?: "",
                        color = appPrimaryColorEntry(),
                    )
                }
                AppFlowRowSpaced8 {
                    AppOutlinedButtonEntry(
                        onClick = {
                            val ready = bitmap
                                ?: return@AppOutlinedButtonEntry
                            note = null
                            val ok = saveQrCodeToGallery(
                                context,
                                fileName,
                                ready,
                            )
                            note =
                                qrCodeSaveFeedbackText(ok)
                            if (ok) {
                                hapticsDoubleClickEntry()
                            } else {
                                hapticsTickEntry()
                            }
                        },
                        enabled = bitmap != null,
                        borderEnabled = bitmap != null,
                    ) {
                        AppIconEntry(IconSave)
                        SpacerW8Entry()
                        AppPlainTextEntry("保存到相册")
                    }
                    AppOutlinedButtonEntry(
                        onClick = {
                            note = null
                            note = qrCodeCopyFeedbackText(
                                tryCopyTextEntry(
                                    clipboard,
                                    content,
                                ),
                                isLink,
                            )
                            hapticsTickEntry()
                        },
                    ) {
                        AppIconEntry(IconContentCopy)
                        SpacerW8Entry()
                        AppPlainTextEntry(copyLabel)
                    }
                }
                AppTextButtonEntry(
                    onClick = onDismiss,
                    modifier = SharedFillMaxWidth,
                ) { AppPlainTextEntry("关闭") }
            }
        }
    }
}

// apk-open (v10.530.0): a package opened
// from a file manager or a chat download
// lands here first. The file is copied
// into the store cache (only the latest
// opened copy is kept, clearing cache
// removes it) and parsed locally: what
// it is, how it compares with the
// installed version and the catalog,
// and the refusals the system would
// give, said before the install tap.
// Installing hands the cached copy to
// the system installer with the store
// itself excluded, so it never opens
// itself in a loop.
private class ApkOpenInfo(
    val label: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val sizeBytes: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val permissionCount: Int,
    val permissionNames: String,
    val icon: Bitmap?,
    val installedName: String,
    val installedCode: Long,
    val certMismatch: Boolean,
    val file: File,
)

private class ApkOpenResult(
    val info: ApkOpenInfo?,
    val errorKind: Int,
)

private fun loadApkOpen(
    context: Context,
    uriString: String,
): ApkOpenResult {
    return try {
        val dir = File(
            File(context.cacheDir, "downloads"),
            "apk-open",
        )
        dir.mkdirs()
        val old = dir.listFiles()
        if (old != null) {
            for (entry in old) {
                entry.delete()
            }
        }
        val target = File(dir, "opened.apk")
        val input = context.contentResolver
            .openInputStream(Uri.parse(uriString))
            ?: return ApkOpenResult(null, 2)
        var total = 0L
        input.use { stream ->
            target.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = stream.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    total += read.toLong()
                }
            }
        }
        if (total <= 0L) {
            target.delete()
            return ApkOpenResult(null, 0)
        }
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or
            if (SharedSdkInt >= SharedVersionCodeP) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
        val archive = pm.getPackageArchiveInfo(
            target.absolutePath, flags
        )
        if (archive == null) {
            target.delete()
            return ApkOpenResult(null, 1)
        }
        val appInfo = archive.applicationInfo
        if (appInfo != null) {
            appInfo.sourceDir = target.absolutePath
            appInfo.publicSourceDir =
                target.absolutePath
        }
        val label = try {
            appInfo?.loadLabel(pm)?.toString()
                ?: archive.packageName
        } catch (_: Exception) {
            archive.packageName
        }
        val icon = try {
            val drawable = appInfo?.loadIcon(pm)
            if (drawable == null) {
                null
            } else {
                val bitmap = Bitmap.createBitmap(
                    144, 144, Bitmap.Config.ARGB_8888
                )
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, 144, 144)
                drawable.draw(canvas)
                bitmap
            }
        } catch (_: Exception) {
            null
        }
        val code = if (
            SharedSdkInt >= SharedVersionCodeP
        ) {
            archive.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            archive.versionCode.toLong()
        }
        var permissionCount = 0
        var permissionNames = ""
        val requested = archive.requestedPermissions
        if (requested != null) {
            for (permission in requested) {
                permissionCount++
                if (permissionNames.isNotEmpty()) {
                    permissionNames += "、"
                }
                permissionNames += permission
                    .removePrefix("android.permission.")
            }
        }
        val installed = InstalledApps
            .infoInstalledAppsEntry(
                context, archive.packageName
            )
        val archiveCert = InstalledApps
            .signingCertSha256InstalledAppsEntry(
                archive
            )
        val certMismatch =
            installed?.certSha256 != null &&
                archiveCert != null &&
                installed.certSha256 != archiveCert
        ApkOpenResult(
            ApkOpenInfo(
                label = label,
                packageName = archive.packageName,
                versionName = archive.versionName ?: "",
                versionCode = code,
                sizeBytes = total,
                minSdk = appInfo?.minSdkVersion ?: 0,
                targetSdk =
                    appInfo?.targetSdkVersion ?: 0,
                permissionCount = permissionCount,
                permissionNames = permissionNames,
                icon = icon,
                installedName =
                    installed?.versionName ?: "",
                installedCode =
                    installed?.versionCode ?: -1L,
                certMismatch = certMismatch,
                file = target,
            ),
            -1,
        )
    } catch (_: Exception) {
        ApkOpenResult(null, 2)
    }
}

private fun startApkOpenInstall(
    context: Context,
    info: ApkOpenInfo,
): Int {
    return try {
        if (!Downloader.canInstallDownloaderEntry(
                context
            )
        ) {
            val settings = Intent(
                Settings
                    .ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse(
                    "package:" + context.packageName
                ),
            )
            settings.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
            context.startActivity(settings)
            1
        } else {
            val uri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                info.file,
            )
            val view = Intent(Intent.ACTION_VIEW)
            view.setDataAndType(
                uri,
                "application/vnd.android" +
                    ".package-archive",
            )
            view.addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
            val chooser = Intent.createChooser(
                view, "安装这个包"
            )
            chooser.putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOfDirect(
                    ComponentName(
                        context.packageName,
                        "com.tuxunopen.android" +
                            ".MainActivity",
                    )
                ),
            )
            chooser.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
            )
            context.startActivity(chooser)
            0
        }
    } catch (_: Exception) {
        2
    }
}

@Composable
internal fun ApkOpenScreen(
    state: StoreState,
    uriString: String,
    onApp: (CatalogApp) -> Unit,
    onClose: () -> Unit,
) {
    val context = appContextEntry()
    var result by rememberNullState<ApkOpenResult>(
        uriString
    )
    var note by rememberNullState<String>(uriString)
    launchedEffectEntry(uriString) {
        result = withIoEntry {
            loadApkOpen(context, uriString)
        }
    }
    val info = result?.info
    var match: CatalogApp? = null
    var matchCount = 0
    if (info != null) {
        for (app in state.apps) {
            if (app.packageName == info.packageName) {
                matchCount++
                if (match == null) {
                    match = app
                }
            }
        }
    }
    AppPageList {
        itemEntry(
            key = "apk-open-head",
            contentType = "apk-open",
        ) {
            AppColumnSpaced6 {
                AppHeadlineBoldTextEntry("打开的安装包")
                AppBodyTextEntry(
                    "先看清这个包是什么、" +
                        "和手机里已装的差多少，" +
                        "再决定装不装。",
                    color =
                        appOnSurfaceVariantColorEntry(),
                )
            }
        }
        val res = result
        if (res == null) {
            itemEntry(
                key = "apk-open-loading",
                contentType = "apk-open",
            ) {
                V19Card {
                    AppBodyTextEntry(
                        apkOpenLoadingText()
                    )
                }
            }
        } else if (info == null) {
            itemEntry(
                key = "apk-open-error",
                contentType = "apk-open",
            ) {
                EmptyStateEntry(
                    icon = IconErrorOutline,
                    title = "这个安装包没打开成",
                    subtitle = apkOpenErrorText(
                        res.errorKind
                    ),
                    actionLabel = "关闭",
                    onAction = onClose,
                )
            }
        } else {
            itemEntry(
                key = "apk-open-info",
                contentType = "apk-open",
            ) {
                V19Card(primary = true) {
                    AppCenterRowEntry {
                        val bmp = info.icon
                        if (bmp != null) {
                            Image(
                                bitmap =
                                    bmp.asImageBitmap(),
                                contentDescription =
                                    info.label,
                                modifier = SharedSize52,
                                contentScale =
                                    ContentScale.Fit,
                            )
                        } else {
                            AppIconEntry(IconDownload)
                        }
                        SpacerW10Entry()
                        AppColumnSpaced6 {
                            AppTitleBoldTextEntry(
                                info.label
                            )
                            AppBodyTextEntry(
                                apkOpenVersionText(
                                    info.versionName,
                                    info.versionCode,
                                )
                            )
                        }
                    }
                    SpacerH10Entry()
                    AppBodyTextEntry(
                        "包名 " + info.packageName
                    )
                    AppBodyTextEntry(
                        "文件大小 " +
                            formatSizeEntry(
                                info.sizeBytes
                            ) + "，" +
                            apkOpenSdkText(
                                info.minSdk,
                                info.targetSdk,
                            )
                    )
                    AppBodyTextEntry(
                        apkOpenPermissionsText(
                            info.permissionCount,
                            info.permissionNames,
                        )
                    )
                }
            }
            itemEntry(
                key = "apk-open-compare",
                contentType = "apk-open",
            ) {
                V19Card {
                    AppBodyTextEntry(
                        apkOpenInstalledText(
                            info.installedName,
                            info.installedCode,
                            info.versionCode,
                        )
                    )
                    if (info.certMismatch) {
                        SpacerH10Entry()
                        AppBodySemiBoldTextEntry(
                            apkOpenCertMismatchText(),
                            color =
                                appPrimaryColorEntry(),
                        )
                    }
                    SpacerH10Entry()
                    AppBodyTextEntry(
                        apkOpenCatalogText(
                            state.apps.isNotEmpty(),
                            match?.name ?: "",
                            match?.versionName ?: "",
                            match?.versionCode ?: -1L,
                            info.versionCode,
                            matchCount,
                            match?.isExternal == true,
                        )
                    )
                }
            }
            itemEntry(
                key = "apk-open-actions",
                contentType = "apk-open",
            ) {
                AppColumnSpaced10 {
                    if (note != null) {
                        AppBodySemiBoldTextEntry(
                            note ?: "",
                            color =
                                appPrimaryColorEntry(),
                        )
                    }
                    AppButtonEntry(
                        onClick = {
                            note = null
                            val code =
                                startApkOpenInstall(
                                    context, info
                                )
                            note =
                                apkOpenInstallFeedbackText(
                                    code
                                )
                            if (code == 0) {
                                hapticsDoubleClickEntry()
                            } else {
                                hapticsTickEntry()
                            }
                        },
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppIconEntry(IconDownload)
                        SpacerW8Entry()
                        AppPlainTextEntry("安装这个包")
                    }
                    val found = match
                    if (found != null) {
                        AppOutlinedButtonEntry(
                            onClick = {
                                hapticsTickEntry()
                                onApp(found)
                            },
                            modifier = SharedFillMaxWidth,
                        ) {
                            AppIconEntry(IconInfo)
                            SpacerW8Entry()
                            AppPlainTextEntry(
                                "看目录详情"
                            )
                        }
                    }
                    AppTextButtonEntry(
                        onClick = onClose,
                        modifier = SharedFillMaxWidth,
                    ) {
                        AppPlainTextEntry("关闭")
                    }
                }
            }
        }
    }
}
