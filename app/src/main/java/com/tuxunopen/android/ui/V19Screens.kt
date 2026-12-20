@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import com.tuxunopen.android.data.AppShareCard
import com.tuxunopen.android.data.AppShareCards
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
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatPerfMillis
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.imagePreloadCountPresets
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.minOfDirectOrNull
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.lowercaseDirect
import com.tuxunopen.android.data.isBlankDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isNullOrBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.maxDirect
import com.tuxunopen.android.data.containsDirect
import com.tuxunopen.android.data.getOrPutDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.sortWithDirect
import com.tuxunopen.android.data.buildStringDirect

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
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(if (primary) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding18) { content() }
    }
}

@Composable
private fun V19SectionTitle(text: String) {
    Text(
        text,
        style = sharedTextStyle(2, FontWeight.Bold),
        modifier = Modifier.padding(start = 4.dp, top = 14.dp),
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

private fun singleAppsCached(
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
    val out = ArrayList<CatalogApp>(subscriptions.size)
    for (app in apps) {
        if (app.id in subscriptions) out.add(app)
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
    val counts = HashMap<String, Int>(16)
    val seenCategories = LinkedHashSet<String>(16)
    val byAuthor =
        LinkedHashMap<String, ArrayList<CatalogApp>>(
            apps.size,
        )
    for (app in apps) {
        counts[app.category] =
            (counts[app.category] ?: 0) + 1
        seenCategories.add(app.category)
        byAuthor.getOrPutDirect(app.author) { ArrayList() }
            .add(app)
    }
    // Perf (v10.34.0): a handful of categories;
    // presized so neither table rehashes.
    val categoryList = ArrayList<String>(16)
    val seenCategoryList = HashSet<String>(32)
    for (category in CATEGORIES) {
        if (category.isBlankDirect() || category == "全部") {
            continue
        }
        if (seenCategoryList.add(category)) {
            categoryList.add(category)
        }
    }
    for (category in seenCategories) {
        if (category.isBlankDirect() || category == "全部") {
            continue
        }
        if (seenCategoryList.add(category)) {
            categoryList.add(category)
        }
    }
    val authorList =
        ArrayList<Triple<String, List<CatalogApp>, String>>(
            byAuthor.size,
        )
    for ((author, authorApps) in byAuthor) {
        if (author.isBlankDirect()) continue
        authorList.add(
            Triple(
                author, authorApps,
                author.lowercaseDirect(),
            ),
        )
    }
    authorList.sortWithDirect(
        authorTripleComparator,
    )
    val built = Triple(counts, categoryList, authorList)
    subIndexApps = apps
    subIndexCache = built
    return built
}

private var subMatchApps: List<CatalogApp>? = null
private val subMatchCache =
    HashMap<String, List<CatalogApp>>()

private fun subMatchingCached(
    apps: List<CatalogApp>,
    sub: CatalogSubscription,
): List<CatalogApp> {
    if (subMatchApps !== apps) {
        subMatchApps = apps
        subMatchCache.clear()
    }
    val cached = subMatchCache[sub.key]
    if (cached != null) return cached
    val out = ArrayList<CatalogApp>(16)
    for (app in apps) {
        if (sub.matches(app)) out.add(app)
    }
    subMatchCache[sub.key] = out
    return out
}

@Composable
fun SubscriptionManageScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val subs = state.catalogSubscriptions
    // Slim (v5.4.0): my subscriptions default to first 15
    // and recent hits to first 10, so the category/author
    // sections below are not buried; clear still clears all.
    var showAllSubs by rememberSaveableFalseState()
    var showAllHits by rememberSaveableFalseState()
    // Slim (v6.5.0): two uncached filters re-ran on every
    // recompose; one remembered partition pass now, same
    // lists in the same order.
    val (categorySubs, authorSubs) = remember(subs) {
        // Perf (v10.28.0): re-entry cache keyed by
        // the subscription list identity; same
        // two lists in the same order.
        subsPartitionCached(subs) ?: run {
        val byCategory =
            ArrayList<CatalogSubscription>(subs.size)
        val byAuthor =
            ArrayList<CatalogSubscription>(subs.size)
        for (sub in subs) {
            when (sub.kind) {
                CatalogSubscriptionKind.CATEGORY ->
                    byCategory.add(sub)
                CatalogSubscriptionKind.AUTHOR ->
                    byAuthor.add(sub)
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
    val checkedCategories = remember(categorySubs) {
        // Perf (v10.28.0): re-entry cache; same set.
        checkedCatsCached(categorySubs) ?: run {
        // Perf (v6.66.0): mapTo lambda pass; fill
        // the checked set directly. Same values.
        val out = HashSet<String>(categorySubs.size * 2)
        for (sub in categorySubs) {
            out.add(sub.value.lowercaseDirect())
        }
        checkedCatsStore(categorySubs, out)
        out
        }
    }
    val checkedAuthors = remember(authorSubs) {
        // Perf (v10.28.0): re-entry cache; same set.
        checkedAuthorsCached(authorSubs) ?: run {
        val out = HashSet<String>(authorSubs.size * 2)
        for (sub in authorSubs) {
            out.add(sub.value.lowercaseDirect())
        }
        checkedAuthorsStore(authorSubs, out)
        out
        }
    }
    val singleApps = remember(state.apps, state.subscriptions) {
        singleAppsCached(state.apps, state.subscriptions)
    }
    // Slim (v6.5.0): category counts, the category table and
    // the author table below each scanned the whole catalog
    // in their own remember. One pass now builds all three;
    // first-appearance order is kept exactly as groupBy /
    // distinct produced it.
    val subIndex = remember(state.apps) {
        subIndexCached(state.apps)
    }
    val categoryCounts = subIndex.first
    var authorsExpanded by rememberSaveableFalseState()
    var authorQuery by rememberSaveableEmptyStringState()
    var expandedKey by rememberSaveableNullState<String>()
    var confirmClear by rememberFalseState()
    var note by rememberNullState<String>()

    val categories = subIndex.second
    val authors = subIndex.third
    val matchedAuthors = remember(authors, authorQuery) {
        // Perf (v10.28.0): re-entry cache keyed by
        // author table identity + query; same hits.
        matchedAuthorsCached(authors, authorQuery)
            ?: run {
        val builtMatched =
        if (authorQuery.isBlankDirect()) {
            authors
        } else {
            // Perf (v6.37.0): trim once, not per author.
            val needle = authorQuery.trimDirect()
            // Perf (v6.63.0): filter copied; collect directly.
            val out = ArrayList<
                Triple<String, List<CatalogApp>, String>>()
            for (author in authors) {
                if (author.first.containsDirect(
                        needle, ignoreCase = true,
                    )
                ) {
                    out.add(author)
                }
            }
            out
        }
        matchedAuthorsStore(
            authors, authorQuery, builtMatched,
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
    val shownAuthors = remember(
        matchedAuthors, authorQuery, authorsExpanded,
    ) {
        // Perf (v10.34.0): first-twelve cached by
        // the author table identity; re-entry no
        // longer re-collects. Searching/expanded
        // still shows the whole table itself.
        shownAuthorsCached(
            matchedAuthors,
            authorQuery.isNotBlankDirect() ||
                authorsExpanded,
        )
    }
    // Recent hits: replay stored change-history entries through
    // the data detector, only entries after each subscription
    // was created count (same guard as the notifier).
    val recentHits = remember(subs, state.changeHistory, state.apps) {
        // Perf (v10.28.0): re-entry cache keyed by
        // subscriptions + history + catalog
        // identities; same hits, same order.
        recentHitsCached(state, subs)
    }

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("订阅管理", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "sub-summary") {
                V19Card(primary = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Spacer(SharedWidth10)
                        Text(
                            "订阅了 ${categorySubs.size} 个分类、" +
                                "${authorSubs.size} 位作者、" +
                                "${state.subscriptions.size} 个单应用更新",
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (recentHits.isNotEmptyDirect()) {
                        Spacer(SharedHeight6)
                        Text(
                            "最近命中 ${recentHits.size} 个，往下翻就能看。",
                            style = sharedTextStyle(1, FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                    }
                }
            }
            item(key = "sub-gate") {
                GroupCard {
                    SwitchRow(
                        Icons.Filled.Notifications,
                        "目录变更提醒",
                        if (state.settings.notifyCatalogChanges) {
                            "开着：订阅命中会发通知，也会记进通知中心"
                        } else {
                            "关着：订阅命中不会提醒，打开后才提醒"
                        },
                        state.settings.notifyCatalogChanges,
                    ) { value ->
                        state.updateSettings(
                            state.settings.copy(
                                notifyCatalogChanges = value,
                            ),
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
                item(key = "sub-note") {
                    Text(
                        note ?: "",
                        style = sharedTextStyle(1, FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = SharedPaddingHorizontal4,
                    )
                }
            }

            if (subs.isNotEmptyDirect()) {
                item(key = "sub-mine-title") {
                    V19SectionTitle("我的分类与作者订阅")
                }
                val shownSubs = if (showAllSubs) {
                    subs
                } else {
                    subs.takeCachedDirect(15)
                }
                items(shownSubs, key = { "mine-" + it.key }, contentType = { "app" }) { sub ->
                    SubscriptionRow(
                        state = state,
                        sub = sub,
                        expanded = expandedKey == sub.key,
                        onToggleExpand = {
                            expandedKey = if (expandedKey == sub.key) {
                                null
                            } else {
                                sub.key
                            }
                            Haptics.tick()
                        },
                        onApp = onApp,
                        onNote = { note = it },
                    )
                }
                if (subs.size > 15) {
                    item(key = "subs-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllSubs = !showAllSubs
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllSubs) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        subs.size + " 个"
                                },
                            )
                        }
                    }
                }
                item(key = "sub-clear") {
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = { confirmClear = true },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("清空分类与作者订阅")
                    }
                }
            }

            if (recentHits.isNotEmptyDirect()) {
                item(key = "sub-hits-title") {
                    V19SectionTitle("最近命中的新应用")
                }
                val shownHits = if (showAllHits) {
                    recentHits
                } else {
                    recentHits.takeCachedDirect(10)
                }
                items(shownHits, key = { "hit-" + it.first.listKey }, contentType = { "app" }) { hit ->
                    val app = hit.first
                    Card(
                        onClick = { onApp(app) },
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.large,
                        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                    ) {
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(SharedPadding14),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app)
                            Spacer(SharedWidth14)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${app.author} · ${app.category} · " +
                                        formatDateTime(hit.second) +
                                        " 发现",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                                Text(
                                    app.intro,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 3,
                                )
                            }
                            Icon(
                                Icons.Filled.NewReleases,
                                contentDescription = "订阅命中",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

                if (recentHits.size > 10) {
                    item(key = "hits-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllHits = !showAllHits
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllHits) {
                                    "收起，只看前十个"
                                } else {
                                    "展开全部 " +
                                        recentHits.size + " 个"
                                },
                            )
                        }
                    }
                }
            item(key = "sub-categories-title") {
                V19SectionTitle("订阅分类")
            }
            item(key = "sub-categories") {
                GroupCard {
                    if (state.apps.isEmptyDirect()) {
                        Text(
                            "目录还没加载好，分类先列出来，" +
                                "订阅开关照样能开。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = SharedPaddingH18V12,
                        )
                    }
                    for (category in categories) {
                        val count = categoryCounts[category] ?: 0
                        val checked =
                            category.lowercaseDirect() in checkedCategories
                        SwitchRow(
                            categoryIcon(category),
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
                                state.toggleCatalogSubscription(
                                    CatalogSubscriptionKind.CATEGORY,
                                    category,
                                )
                            note = if (nowOn) {
                                "已订阅分类「$category」，有新收录就提醒你。"
                            } else {
                                "已取消订阅分类「$category」。"
                            }
                        }
                    }
                }
            }

            item(key = "sub-authors-title") {
                V19SectionTitle("订阅作者")
            }
            item(key = "sub-author-search") {
                Column {
                    OutlinedTextField(
                        colors = appOutlinedTextFieldColors(),
                        value = authorQuery,
                        // Query cap (v9.8.0): 100 chars,
                        // same as the main search field.
                        onValueChange = {
                            authorQuery = it.takeDirect(100)
                        },
                        label = { Text("搜作者名") },
                        placeholder = { Text("比如作者的 GitHub 名") },
                        leadingIcon = {
                            Icon(
                                Icons.Filled.Search,
                                contentDescription = null,
                            )
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.large,
                        modifier = SharedFillMaxWidth,
                    )
                    Spacer(SharedHeight6)
                    Text(
                        if (authors.isEmptyDirect()) {
                            "目录还没加载好，作者列表等目录出来再看。"
                        } else {
                            "目录里共 ${authors.size} 位作者，" +
                                "按收录数量排。订阅后这位作者有" +
                                "新 App 收录就提醒你。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            if (authors.isNotEmptyDirect() && shownAuthors.isEmptyDirect()) {
                item(key = "sub-author-empty") {
                    EmptyState(
                        icon = Icons.Filled.Search,
                        title = "没找到这位作者",
                        subtitle = "换个写法再搜，或清空搜索看全部作者。",
                        actionLabel = "清空搜索",
                        onAction = { authorQuery = "" },
                    )
                }
            }
            // v6.28.0: authors are grouped by exact name, so
            // "Foo" and "foo" are two rows whose lowercased
            // keys collided and crashed; index joins the key.
            itemsIndexed(
                shownAuthors,
                key = { index, entry ->
                    // Perf (v6.37.0): precomputed lowercase
                    // (entry.third), same key as before.
                    "author-" + entry.third + "-" + index
                },
                contentType = { _, _ -> "author" },
            ) { _, (author, apps, authorKey) ->
                val checked = authorKey in checkedAuthors
                GroupCard {
                    SwitchRow(
                        Icons.Filled.Person,
                        author,
                        "收录了 ${apps.size} 个：" +
                            // Perf (v6.66.0): take +
                            // joinToString copied; build
                            // the first three directly.
                            buildStringDirect {
                                var shown = 0
                                for (app in apps) {
                                    if (shown >= 3) break
                                    if (shown > 0) append("、")
                                    append(app.name)
                                    shown++
                                }
                            } +
                            if (apps.size > 3) {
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
                        val nowOn = state.toggleCatalogSubscription(
                            CatalogSubscriptionKind.AUTHOR, author,
                        )
                        note = if (nowOn) {
                            "已订阅作者「$author」，有新收录就提醒你。"
                        } else {
                            "已取消订阅作者「$author」。"
                        }
                    }
                }
            }

            if (authorQuery.isBlankDirect() && authors.size > 12) {
                item(key = "sub-authors-toggle") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            authorsExpanded = !authorsExpanded
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            if (authorsExpanded) {
                                Icons.Filled.ExpandLess
                            } else {
                                Icons.Filled.ExpandMore
                            },
                            contentDescription = null,
                            modifier = SharedSize18,
                        )
                        Spacer(SharedWidth6)
                        Text(
                            if (authorsExpanded) {
                                "收起，只看前十二位"
                            } else {
                                "展开全部 ${authors.size} 位"
                            },
                        )
                    }
                }
            }

            item(key = "sub-single-title") {
                V19SectionTitle("单应用更新订阅")
            }
            item(key = "sub-single") {
                GroupCard {
                    if (singleApps.isEmptyDirect()) {
                        Text(
                            "还没订阅单个 App。在任意 App 详情页打开" +
                                "「更新提醒订阅」，装着的它有新版就" +
                                "发通知。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = SharedPaddingH18V14,
                        )
                    }
                    for (app in singleApps) {
                        Row(
                            modifier = SharedFillMaxWidth
                                .clickable(role = Role.Button) {
                                    onApp(app)
                                }
                                .then(SharedPaddingH18V10),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, size = 44)
                            Spacer(SharedWidth14)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "目录版本 ${app.versionName} · " +
                                        "有新版就提醒，点开看详情",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Switch(
                                colors = appSwitchColors(),
                                checked = true,
                                onCheckedChange = {
                                    state.toggleSubscription(app)
                                    note = "已取消「${app.name}」的更新订阅。"
                                },
                            )
                        }
                    }
                }
            }
            item(key = "sub-how") {
                V19Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(SharedWidth10)
                        Text(
                            "提醒是怎么工作的",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                    }
                    Spacer(SharedHeight6)
                    Text(
                        "每次目录刷新成功后，商店把这次新收录的 " +
                            "App 和你的订阅比对：命中的发一条通知，" +
                            "同时记进通知中心，点开能直达详情。" +
                            "订阅时目录里已经有的 App 不会补提醒；" +
                            "每个订阅还能单独打开「更新也提醒」。" +
                            "订阅会跟着设置备份一起导出恢复。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            item(key = "sub-bottom") { Spacer(SharedHeight24) }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("清空分类与作者订阅？") },
            text = {
                Text(
                    "共 ${subs.size} 个订阅会被取消，之后有新收录" +
                        "不再提醒。单应用更新订阅不受影响。" +
                        "想恢复只能重新一个个订阅。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        state.clearCatalogSubscriptions()
                        expandedKey = null
                        confirmClear = false
                        note = "分类与作者订阅已清空。"
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirmClear = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("取消")
                }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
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
    val matching = remember(state.apps, sub.key) {
        subMatchingCached(state.apps, sub)
    }
    // Slim (v4.8.0): default 12, expandable to every match
    // (previously the rest were only a count, names hidden).
    var showAllMatching by remember(sub.key) {
        mutableStateOf(false)
    }
    GroupCard {
        Column(modifier = Modifier.padding(horizontal = 18.dp)) {
            Row(
                modifier = SharedFillMaxWidth
                    .clickable(role = Role.Button) { onToggleExpand() }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    if (sub.kind == CatalogSubscriptionKind.CATEGORY) {
                        categoryIcon(sub.value)
                    } else {
                        Icons.Filled.Person
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(SharedWidth16)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        sub.displayLabel,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "现在收录 ${matching.size} 个" +
                            if (sub.createdAtMillis > 0) {
                                " · " + formatDateTime(
                                    sub.createdAtMillis,
                                ) + " 订阅"
                            } else {
                                ""
                            } +
                            if (sub.lastAlertAtMillis > 0) {
                                " · 上次提醒 " + formatDateTime(
                                    sub.lastAlertAtMillis,
                                )
                            } else {
                                " · 还没提醒过"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
                Icon(
                    if (expanded) {
                        Icons.Filled.ExpandLess
                    } else {
                        Icons.Filled.ExpandMore
                    },
                    contentDescription = if (expanded) {
                        "收起"
                    } else {
                        "展开看收录的 App"
                    },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(
visible = expanded,
enter = SharedFadeEnter,
exit = SharedFadeExit,
) {
                Column {
                    Row(
                        modifier = SharedFillMaxWidth
                            .then(SharedPaddingVertical6),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "更新也提醒",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "这个订阅下的 App 出新版时也提醒，" +
                                    "不只是新收录",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        Spacer(SharedWidth12)
                        Switch(
                            colors = appSwitchColors(),
                            checked = sub.notifyUpdates,
                            onCheckedChange = { value ->
                                state.setCatalogSubscriptionNotifyUpdates(
                                    sub, value,
                                )
                                onNote(
                                    if (value) {
                                        sub.displayLabel +
                                            "已打开更新提醒。"
                                    } else {
                                        sub.displayLabel +
                                            "已关更新提醒，只提醒新收录。"
                                    },
                                )
                            },
                        )
                    }
                    if (matching.isEmptyDirect()) {
                        Text(
                            "目录里现在还没有这个订阅下的 App，" +
                                "有新收录会第一时间提醒你。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = Modifier.then(SharedPaddingV8),
                        )
                    }
                    val shownMatching = if (showAllMatching) {
                        matching
                    } else {
                        // Perf (v6.63.0): take copied per
                        // recomposition; cap-stop collect.
                        val out = ArrayList<CatalogApp>(12)
                        for (app in matching) {
                            if (out.size >= 12) break
                            out.add(app)
                        }
                        out
                    }
                    for (app in shownMatching) {
                        Row(
                            modifier = SharedFillMaxWidth
                                .clickable(role = Role.Button) {
                                    onApp(app)
                                }
                                .then(SharedPaddingV8),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppIcon(app, size = 40)
                            Spacer(SharedWidth12)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app.name,
                                    style = MaterialTheme.typography
                                        .bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${app.versionName} · ${app.category}" +
                                        " · ${app.author}",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (matching.size > 12) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllMatching = !showAllMatching
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllMatching) {
                                    "收起，只看前十二个"
                                } else {
                                    "展开全部 ${matching.size} 个"
                                },
                            )
                            Icon(
                                if (showAllMatching) {
                                    Icons.Filled.ExpandLess
                                } else {
                                    Icons.Filled.ExpandMore
                                },
                                contentDescription = null,
                            )
                        }
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            state.toggleCatalogSubscription(
                                sub.kind, sub.value,
                            )
                            onNote("已取消订阅${sub.displayLabel}。")
                        },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth
                            .padding(vertical = 10.dp), border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("取消这个订阅")
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 性能与内存 (performance audit + real controls)
// ---------------------------------------------------------------------

private data class MemorySnapshot(
    val heapUsedBytes: Long,
    val heapMaxBytes: Long,
    val deviceAvailBytes: Long,
    val deviceTotalBytes: Long,
    val lowMemory: Boolean,
    val processPssKb: Long,
)

private fun readMemorySnapshot(context: Context): MemorySnapshot {
    val runtime = Runtime.getRuntime()
    val heapUsed = runtime.totalMemory() - runtime.freeMemory()
    val manager = context.getSystemService(
        Context.ACTIVITY_SERVICE,
    ) as? android.app.ActivityManager
    val info = android.app.ActivityManager.MemoryInfo()
    manager?.getMemoryInfo(info)
    val debugInfo = android.os.Debug.MemoryInfo()
    android.os.Debug.getMemoryInfo(debugInfo)
    return MemorySnapshot(
        heapUsedBytes = heapUsed,
        heapMaxBytes = runtime.maxMemory(),
        deviceAvailBytes = info.availMem,
        deviceTotalBytes = info.totalMem,
        lowMemory = info.lowMemory,
        processPssKb = debugInfo.totalPss.toLong(),
    )
}

@Composable
private fun PerfBar(
    label: String,
    valueText: String,
    fraction: Float,
    over: Boolean = false,
) {
    Column(modifier = SharedFillMaxWidth) {
        Row(
            modifier = SharedFillMaxWidth,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(SharedWidth12)
            Text(
                valueText,
                style = sharedTextStyle(1, FontWeight.SemiBold),
                color = if (over) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
        Spacer(SharedHeight4)
        LinearProgressIndicator(
            progress = { fraction.coerceInDirect(0f, 1f) },
            modifier = SharedFillMaxWidth
                .then(SharedHeight6)
                .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
            color = if (over) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.primary
            },
            trackColor = appLinearProgressTrackColor(),
            strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
            gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
        )
    }
}

@Composable
private fun PerfKindCard(summary: PerfKindSummary) {
    val kind = summary.kind
    V19Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (summary.isEmpty) {
                    Icons.Filled.Info
                } else if (summary.withinReference == true) {
                    Icons.Filled.CheckCircle
                } else {
                    Icons.Filled.ErrorOutline
                },
                contentDescription = null,
                tint = when {
                    summary.isEmpty ->
                        MaterialTheme.colorScheme.onSurfaceVariant
                    summary.withinReference == true ->
                        MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.error
                },
            )
            Spacer(SharedWidth10)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    kind.label,
                    style = sharedTextStyle(0, FontWeight.Bold),
                )
                Text(
                    kind.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight10)
        if (summary.isEmpty) {
            Text(
                "还没记录过。用几次商店、刷新几次目录后，" +
                    "这里会自己有数。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val median = summary.medianMillis
            if (median != null) {
                PerfBar(
                    label = "中位耗时（参考线 " +
                        formatPerfMillis(kind.referenceMillis) + "）",
                    valueText = formatPerfMillis(median),
                    fraction = median.toFloat() /
                        (kind.referenceMillis * 2f),
                    over = median > kind.referenceMillis,
                )
                Spacer(SharedHeight8)
            }
            Text(
                summary.verdict(),
                style = sharedTextStyle(1, FontWeight.SemiBold),
            )
            if (summary.sampleCount > 0) {
                Spacer(SharedHeight4)
                Text(
                    "样本 ${summary.sampleCount} 条 · 最近 " +
                        formatPerfMillis(summary.lastMillis ?: -1) +
                        " · 平均 " +
                        formatPerfMillis(summary.averageMillis ?: -1) +
                        " · p95 " +
                        formatPerfMillis(summary.p95Millis ?: -1) +
                        " · 最快 " +
                        formatPerfMillis(summary.minMillis ?: -1) +
                        " · 最慢 " +
                        formatPerfMillis(summary.maxMillis ?: -1) +
                        if (summary.lastAtMillis > 0) {
                            " · 上次 " +
                                formatDateTime(summary.lastAtMillis)
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun PerformanceScreen(
    state: StoreState,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var tick by rememberZeroIntState()
    var note by rememberNullState<String>()
    var confirmClearPerf by rememberFalseState()
    var confirmCleanIcons by rememberFalseState()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val report = remember(tick) { PerfAuditStore.report(context) }
    val usage = remember(tick) { StorageManager.usage(context) }
    val memory = remember(tick) { readMemorySnapshot(context) }
    var iconCoverage by remember {
        mutableStateOf<Pair<Int, Int>?>(null)
    }
    LaunchedEffect(state.apps, tick) {
        val apps = state.apps
        iconCoverage = withContext(Dispatchers.IO) {
            // Slim (v6.21.0): one pass instead of map+filter+count.
            // Perf (v10.7.0): cached count from one
            // directory listing, not a stat per app;
            // numbers unchanged.
            var total = 0
            for (app in apps) {
                if (!app.iconUrl.isNullOrBlankDirect()) {
                    total++
                }
            }
            val cached = IconPreloader.countCachedIcons(
                context, apps, countBlankUrls = false,
            )
            cached to total
        }
    }
    val settings = state.settings

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("性能与内存", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "perf-summary") {
                V19Card(primary = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Speed,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Spacer(SharedWidth10)
                        Text(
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
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(colors = appIconButtonColors(), onClick = {
                            tick++
                            note = "已重新读取内存、缓存和耗时记录。"
                            Haptics.tick()
                        }, shapes = appIconButtonShapes()) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = "重新读取",
                                tint = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                    if (memory.lowMemory) {
                        Spacer(SharedHeight6)
                        Text(
                            "系统现在报内存紧张，滑列表和打开详情" +
                                "可能变慢；关掉几个后台 App 会好些。",
                            style = sharedTextStyle(1, FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            if (note != null) {
                item(key = "perf-note") {
                    Text(
                        note ?: "",
                        style = sharedTextStyle(1, FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = SharedPaddingHorizontal4,
                    )
                }
            }

            item(key = "perf-kinds-title") {
                V19SectionTitle("启动与目录耗时")
            }
            items(
                report.summaries,
                key = { "perf-" + it.kind.id },
                contentType = { "perf" },
            ) { summary ->
                PerfKindCard(summary)
            }
            if (report.recentSamples.isNotEmptyDirect()) {
                item(key = "perf-recent") {
                    V19Card {
                        Text(
                            "最近记录",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Spacer(SharedHeight6)
                        for (sample in report.recentSamples) {
                            Text(
                                formatDateTime(sample.timeMillis) +
                                    " · " + sample.summaryLine(),
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = if (sample.ok) {
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                modifier = Modifier.padding(
                                    vertical = 3.dp,
                                ),
                            )
                        }
                    }
                }
            }
            item(key = "perf-report-actions") {
                FlowRow(
                    horizontalArrangement = SpacedBy8,
                    verticalArrangement = SpacedBy8,
                ) {
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            note = if (tryCopyText(
                                    clipboard,
                                    report.toShareText(),
                                )
                            ) {
                                "性能审计报告已复制，" +
                                    "可以粘贴到反馈里。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("复制审计报告")
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            try {
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND)
                                            .applyDirect {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    report.toShareText(),
                                                )
                                            },
                                        "分享性能审计报告",
                                    ),
                                )
                            } catch (e: Exception) {
                                note = "调起分享失败：${e.message}"
                            }
                        },
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("分享报告")
                    }
                    if (!report.isEmpty) {
                        OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = { confirmClearPerf = true },
                            shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = null,
                            )
                            Spacer(SharedWidth8)
                            Text("清空耗时记录")
                        }
                    }
                }
            }

            item(key = "perf-memory-title") {
                V19SectionTitle("内存与图片缓存")
            }
            item(key = "perf-memory") {
                V19Card {
                    PerfBar(
                        label = "商店进程堆内存",
                        valueText = formatSize(memory.heapUsedBytes) +
                            " / 上限 " +
                            formatSize(memory.heapMaxBytes),
                        fraction = if (memory.heapMaxBytes > 0) {
                            memory.heapUsedBytes.toFloat() /
                                memory.heapMaxBytes.toFloat()
                        } else {
                            0f
                        },
                        over = memory.heapMaxBytes > 0 &&
                            memory.heapUsedBytes >
                            memory.heapMaxBytes * 3 / 4,
                    )
                    Spacer(SharedHeight12)
                    PerfBar(
                        label = "手机可用内存",
                        valueText = formatSize(
                            memory.deviceAvailBytes,
                        ) + " / 共 " +
                            formatSize(memory.deviceTotalBytes),
                        fraction = if (memory.deviceTotalBytes > 0) {
                            memory.deviceAvailBytes.toFloat() /
                                memory.deviceTotalBytes.toFloat()
                        } else {
                            0f
                        },
                        over = memory.lowMemory,
                    )
                    Spacer(SharedHeight10)
                    Text(
                        "商店进程实际占用约 " +
                            formatSize(memory.processPssKb * 1024) +
                            "（含图片和系统库）。图标缓存 " +
                            formatSize(usage.iconCacheBytes) +
                            "，共 ${usage.iconCacheCount} 个文件；" +
                            "目录缓存 " +
                            formatSize(usage.catalogCacheBytes) +
                            "，目录里现在 ${state.apps.size} 个 App。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    val coverage = iconCoverage
                    if (coverage != null && coverage.second > 0) {
                        Spacer(SharedHeight12)
                        PerfBar(
                            label = "目录图标已缓存",
                            valueText = "${coverage.first} / " +
                                "${coverage.second} 个",
                            fraction = coverage.first.toFloat() /
                                coverage.second.toFloat(),
                        )
                        Spacer(SharedHeight6)
                        Text(
                            if (coverage.first >= coverage.second) {
                                "图标都缓存好了，滑列表不用等网络。"
                            } else {
                                "还没缓存的图标滑到时才加载；" +
                                    "打开下面的预加载能提前拉好。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                    Spacer(SharedHeight12)
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = { confirmCleanIcons = true },
                        shapes = appButtonShapes(),
                        modifier = SharedFillMaxWidth, border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.CleaningServices,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text(
                            "清理图标缓存（" +
                                formatSize(usage.iconCacheBytes) + "）",
                        )
                    }
                }
            }

            item(key = "perf-presets-title") {
                V19SectionTitle("流畅与省流量")
            }
            item(key = "perf-presets") {
                V19Card {
                    Text(
                        "一键档位",
                        style = sharedTextStyle(0, FontWeight.Bold),
                    )
                    Spacer(SharedHeight4)
                    Text(
                        "流畅优先：打开商店就预加载图标，滑列表" +
                            "直接显示。省流量：不预加载，滑到哪" +
                            "加载到哪。两个档位改的都是下面这组" +
                            "真实设置，随时能再改。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight12)
                    FlowRow(
                        horizontalArrangement =
                            SpacedBy8,
                        verticalArrangement = SpacedBy8,
                    ) {
                        Button(
                            colors = appButtonColors(),
                            onClick = {
                                state.updateImagePreloadPolicy(
                                    ImagePreloadPolicy.ALWAYS,
                                )
                                state.updateImagePreloadCount(120)
                                note = "已切到流畅优先：总是预加载，" +
                                    "每次最多 120 张。"
                                Haptics.doubleClick()
                            },
                            shapes = appButtonShapes(), elevation = appButtonElevation(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                Icons.Filled.Speed,
                                contentDescription = null,
                            )
                            Spacer(SharedWidth8)
                            Text("流畅优先")
                        }
                        OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = {
                                state.updateImagePreloadPolicy(
                                    ImagePreloadPolicy.OFF,
                                )
                                state.updatePreloadScreenshots(false)
                                note = "已切到省流量：不预加载图片，" +
                                    "滑到哪加载到哪。"
                                Haptics.doubleClick()
                            },
                            shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = null,
                            )
                            Spacer(SharedWidth8)
                            Text("省流量")
                        }
                    }
                }
            }
            item(key = "perf-preload") {
                GroupCard {
                    Column(
                        modifier = SharedPaddingH18V12,
                    ) {
                        Text(
                            "图片预加载",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Spacer(SharedHeight4)
                        Text(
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
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight10)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            verticalArrangement =
                                SpacedBy8,
                        ) {
                            for (policy in ImagePreloadPolicy.entries) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected =
                                        settings.imagePreloadPolicyOption ==
                                        policy,
                                    onClick = {
                                        state.updateImagePreloadPolicy(
                                            policy,
                                        )
                                        note = "图片预加载已改成「" +
                                            policy.label + "」。"
                                    },
                                    label = { Text(policy.label) }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, settings.imagePreloadPolicyOption ==
                                        policy),
                                        shapes = appFilterChipShapes(),
                                )
                            }
                        }
                        Spacer(SharedHeight10)
                        Text(
                            "每次预加载张数",
                            style = sharedTextStyle(4, FontWeight.SemiBold),
                        )
                        Spacer(SharedHeight6)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            verticalArrangement =
                                SpacedBy8,
                        ) {
                            for (count in imagePreloadCountPresets) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected =
                                        settings.imagePreloadCount ==
                                        count,
                                    onClick = {
                                        state.updateImagePreloadCount(
                                            count,
                                        )
                                        note = if (count == 0) {
                                            "每次预加载 0 张，" +
                                                "等于不预加载。"
                                        } else {
                                            "每次最多预加载 $count 张图片。"
                                        }
                                    },
                                    label = {
                                        Text(
                                            if (count == 0) {
                                                "0 张"
                                            } else {
                                                "$count 张"
                                            },
                                        )
                                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, settings.imagePreloadCount ==
                                        count),
                                        shapes = appFilterChipShapes(),
                                )
                            }
                        }
                    }
                    SwitchRow(
                        Icons.Filled.Apps,
                        "预加载截图",
                        "连详情页截图一起提前拉好，占流量和缓存更多",
                        settings.preloadScreenshots,
                    ) { value ->
                        state.updatePreloadScreenshots(value)
                        note = if (value) {
                            "已打开截图预加载。"
                        } else {
                            "已关截图预加载，只预加载图标。"
                        }
                    }
                    Column(
                        modifier = SharedPaddingH18V12,
                    ) {
                        Button(
                            colors = appButtonColors(),
                            onClick = { state.runPreloadNow() },
                            enabled = !state.preloadRunning,
                            shapes = appButtonShapes(),
                            modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            if (state.preloadRunning) {
                                LoadingIndicator(
                                    modifier = SharedSize20,
                                )
                                Spacer(SharedWidth8)
                                Text("正在预加载…")
                            } else {
                                Icon(
                                    Icons.Filled.Download,
                                    contentDescription = null,
                                )
                                Spacer(SharedWidth8)
                                Text("立即预加载图片")
                            }
                        }
                        val preloadNote = state.preloadNote
                        if (preloadNote != null) {
                            Spacer(SharedHeight8)
                            Text(
                                preloadNote,
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item(key = "perf-download") {
                GroupCard {
                    Column(
                        modifier = SharedPaddingH18V12,
                    ) {
                        Text(
                            "同时下载个数",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                        Spacer(SharedHeight4)
                        Text(
                            "现在同时下 ${settings.downloadConcurrency} " +
                                "个。个数多总速度可能更快，但每个" +
                                "都慢、也更吃内存；网络差时 1 个" +
                                "更稳。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(SharedHeight10)
                        FlowRow(
                            horizontalArrangement =
                                SpacedBy8,
                            verticalArrangement =
                                SpacedBy8,
                        ) {
                            for (count in 1..3) {
                                FilterChip(
                                    colors = appFilterChipColors(),
                                    selected =
                                        settings.downloadConcurrency ==
                                        count,
                                    onClick = {
                                        state.updateSettings(
                                            settings.copy(
                                                downloadConcurrency =
                                                count,
                                            ),
                                        )
                                        note = "同时下载已改成 $count 个，" +
                                            "排队中的会按新个数走。"
                                    },
                                    label = { Text("$count 个") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, settings.downloadConcurrency ==
                                        count),
                                        shapes = appFilterChipShapes(),
                                )
                            }
                        }
                    }
                    SwitchRow(
                        Icons.Filled.Refresh,
                        "打开商店自动刷新目录",
                        "关掉后启动更快、更省流量，目录要手动刷新",
                        settings.autoRefresh,
                    ) { value ->
                        state.updateSettings(
                            settings.copy(autoRefresh = value),
                        )
                        note = if (value) {
                            "已打开自动刷新目录。"
                        } else {
                            "已关自动刷新，目录靠手动刷新。"
                        }
                    }
                }
            }
            item(key = "perf-how") {
                V19Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(SharedWidth10)
                        Text(
                            "这些数字哪来的",
                            style = sharedTextStyle(0, FontWeight.Bold),
                        )
                    }
                    Spacer(SharedHeight6)
                    Text(
                        "耗时是商店每次启动、读本地目录、联网" +
                            "刷新时自己掐表记的；内存和缓存是点开" +
                            "这页时现读的系统数字。列表滑起来卡" +
                            "不卡没有单独测——图标缓存覆盖率和" +
                            "预加载设置就是最直接的影响，上面都能改。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            item(key = "perf-bottom") { Spacer(SharedHeight24) }
        }
    }

    if (confirmClearPerf) {
        AlertDialog(
            onDismissRequest = { confirmClearPerf = false },
            title = { Text("清空耗时记录？") },
            text = {
                Text(
                    "共 ${report.totalSamples + report.totalFailures} " +
                        "条记录会被删掉，之后重新积累。" +
                        "设置和缓存不受影响。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        PerfAuditStore.clear(context)
                        confirmClearPerf = false
                        tick++
                        note = "耗时记录已清空。"
                        Haptics.tick()
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirmClearPerf = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("取消")
                }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
        )
    }
    if (confirmCleanIcons) {
        AlertDialog(
            onDismissRequest = { confirmCleanIcons = false },
            title = { Text("清理图标缓存？") },
            text = {
                Text(
                    "会删掉 " + formatSize(usage.iconCacheBytes) +
                        " 的图标和截图缓存。之后滑到时重新加载，" +
                        "没网时图标会先显示占位图。",
                )
            },
            confirmButton = {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        val freed = StorageCleaner.cleanIcons(context)
                        confirmCleanIcons = false
                        tick++
                        note = "图标缓存已清理，腾出 " +
                            formatSize(freed) + "。"
                        Haptics.doubleClick()
                    },
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清理") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirmCleanIcons = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("取消")
                }
            },
            shape = appAlertDialogShape(),
            containerColor = appAlertDialogContainerColor(),
            iconContentColor = appAlertDialogIconColor(),
            titleContentColor = appAlertDialogTitleColor(),
            textContentColor = appAlertDialogTextColor(),
            tonalElevation = AlertDialogDefaults.TonalElevation,
            properties = SharedDialogProperties,
        )
    }
}

// ---------------------------------------------------------------------
// 详情分享卡图片导出 (share-card image export)
// ---------------------------------------------------------------------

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
    val onPersonalBox: Int,
)

private fun textPaint(
    sizePx: Float,
    color: Int,
    bold: Boolean = false,
): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).applyDirect {
    textSize = sizePx
    this.color = color
    typeface = if (bold) {
        Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    } else {
        Typeface.DEFAULT
    }
}

private fun wrappedLayout(
    text: String,
    paint: TextPaint,
    widthPx: Int,
    maxLines: Int,
): StaticLayout = StaticLayout.Builder
    .obtain(text, 0, text.length, paint, widthPx.coerceAtLeastDirect(1))
    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
    .setLineSpacing(0f, 1.18f)
    .setMaxLines(maxLines)
    .setEllipsize(TextUtils.TruncateAt.END)
    .build()

private fun drawWrapped(
    canvas: Canvas,
    text: String,
    paint: TextPaint,
    x: Float,
    y: Float,
    widthPx: Int,
    maxLines: Int,
): Float = drawLayout(
    canvas,
    wrappedLayout(text, paint, widthPx, maxLines),
    x, y,
)

// Perf (v10.27.0): every card section was laid
// out twice -- once to measure its height for
// the bitmap size, once again to draw it. The
// measured layout is now drawn directly; the
// card pixels are unchanged.
private fun drawLayout(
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

private fun drawRoundedBitmap(
    canvas: Canvas,
    bitmap: Bitmap,
    dest: RectF,
    radius: Float,
) {
    val path = android.graphics.Path().applyDirect {
        addRoundRect(dest, radius, radius, android.graphics.Path.Direction.CW)
    }
    canvas.save()
    canvas.clipPath(path)
    // Center-crop the source into dest.
    val scale = maxDirect(
        dest.width() / bitmap.width.toFloat(),
        dest.height() / bitmap.height.toFloat(),
    )
    val srcW = (dest.width() / scale).toInt().coerceInDirect(1, bitmap.width)
    val srcH = (dest.height() / scale).toInt().coerceInDirect(1, bitmap.height)
    val srcX = ((bitmap.width - srcW) / 2).coerceAtLeastDirect(0)
    val srcY = ((bitmap.height - srcH) / 2).coerceAtLeastDirect(0)
    canvas.drawBitmap(
        bitmap,
        Rect(srcX, srcY, srcX + srcW, srcY + srcH),
        dest,
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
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
    val contentWidth = (width - margin * 2).toInt()
    val titlePaint = textPaint(64f, colors.onHeader, bold = true)
    val authorPaint = textPaint(40f, colors.onHeader)
    val badgePaint = textPaint(34f, colors.onBadge, bold = true)
    val introPaint = textPaint(42f, colors.onSurface)
    val factLabelPaint = textPaint(38f, colors.onSurfaceVariant)
    val factValuePaint = textPaint(38f, colors.onSurface)
    val personalPaint = textPaint(38f, colors.onPersonalBox)
    val footerPaint = textPaint(32f, colors.onSurfaceVariant)
    val linkPaint = textPaint(32f, colors.primary)

    val iconSize = 200f
    val titleWidth = (contentWidth - iconSize - 36).toInt()
    val titleLayout = wrappedLayout(
        card.title, titlePaint, titleWidth, 2,
    )
    val titleHeight = titleLayout.height
    val authorText = "作者：${card.author} · ${card.category}"
    val authorLayout = wrappedLayout(
        authorText, authorPaint, titleWidth, 2,
    )
    val authorHeight = authorLayout.height
    val headerHeight = margin + maxDirect(
        iconSize, titleHeight + 14f + authorHeight,
    ) + 56f
    val introLayout = if (card.intro.isBlankDirect()) {
        null
    } else {
        wrappedLayout(card.intro, introPaint, contentWidth, 4)
    }
    val introHeight = introLayout?.height ?: 0
    val screenshotHeight = if (screenshot != null) 420f else 0f
    val personalLayout =
        if (card.personalLine.isNullOrBlankDirect()) {
            null
        } else {
            wrappedLayout(
                card.personalLine, personalPaint,
                contentWidth - 64, 3,
            )
        }
    val personalHeight = personalLayout?.letDirect {
        it.height + 48
    } ?: 0
    // Fail-safe (v10.6.0): badge/fact counts and
    // card height were unbounded, so corrupt card
    // data could draw pills off-card or allocate
    // a bitmap tall enough to exhaust memory.
    // Real cards carry <=5 badges and <=8 facts.
    val shownBadges = card.badges.takeDirect(8)
    val shownFacts = card.facts.takeDirect(12)
    var factsHeight = 0f
    val factLayouts = ArrayList<StaticLayout>(shownFacts.size)
    for (fact in shownFacts) {
        val layout = wrappedLayout(
            fact.value, factValuePaint, 600, 2,
        )
        factLayouts.add(layout)
        factsHeight += maxDirect(58f, layout.height + 14f)
    }
    val linkLayout =
        if (card.officialUrl.isNullOrBlankDirect()) {
            null
        } else {
            wrappedLayout(
                card.officialUrl, linkPaint, contentWidth, 2,
            )
        }
    val linkHeight = linkLayout?.letDirect {
        it.height + 10
    } ?: 0
    val footerLayout = wrappedLayout(
        card.footer, footerPaint, contentWidth, 2,
    )
    val footerHeight = footerLayout.height
    val totalHeight = (
        headerHeight + 44f + 64f + 36f +
            (if (introHeight > 0) introHeight + 36f else 0f) +
            (if (screenshotHeight > 0) screenshotHeight + 36f else 0f) +
            (if (personalHeight > 0) personalHeight + 36f else 0f) +
            factsHeight + 36f + linkHeight + footerHeight + margin
        ).toInt().coerceInDirect(900, 4200)

    val bitmap = Bitmap.createBitmap(
        width, totalHeight, Bitmap.Config.ARGB_8888,
    )
    val canvas = Canvas(bitmap)
    canvas.drawColor(colors.surface)
    // Header band with rounded bottom corners.
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyDirect {
        color = colors.header
    }
    canvas.drawRoundRect(
        RectF(0f, -80f, width.toFloat(), headerHeight),
        64f, 64f, headerPaint,
    )
    // Icon, or an honest letter tile when there is none.
    val iconRect = RectF(
        margin, margin, margin + iconSize, margin + iconSize,
    )
    if (icon != null) {
        drawRoundedBitmap(canvas, icon, iconRect, 44f)
    } else {
        val tilePaint = Paint(Paint.ANTI_ALIAS_FLAG).applyDirect {
            color = colors.primary
        }
        canvas.drawRoundRect(iconRect, 44f, 44f, tilePaint)
        val letter = card.title.trimDirect().firstDirectOrNull()
            ?.toString() ?: "?"
        val letterPaint = textPaint(96f, colors.surface, bold = true)
        letterPaint.textAlign = Paint.Align.CENTER
        val metrics = letterPaint.fontMetrics
        canvas.drawText(
            letter,
            iconRect.centerX(),
            iconRect.centerY() -
                (metrics.ascent + metrics.descent) / 2f,
            letterPaint,
        )
    }
    var y = drawLayout(
        canvas, titleLayout,
        margin + iconSize + 36f, margin,
    )
    drawLayout(
        canvas, authorLayout,
        margin + iconSize + 36f, y + 14f,
    )

    y = headerHeight + 44f
    // Badges as pills, wrapping to a second row if needed.
    var badgeX = margin
    val badgeRowTop = y
    for (badge in shownBadges) {
        val badgeText = android.text.TextUtils.ellipsize(
            badge, badgePaint, contentWidth - 44f,
            android.text.TextUtils.TruncateAt.END,
        ).toString()
        val textWidth = badgePaint.measureText(badgeText)
        val pillWidth = (textWidth + 44f)
            .coerceInDirect(0f, contentWidth.toFloat())
        if (badgeX + pillWidth > width - margin &&
            badgeX > margin
        ) {
            badgeX = margin
            y += 76f
        }
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyDirect {
            color = colors.badge
        }
        canvas.drawRoundRect(
            RectF(badgeX, y, badgeX + pillWidth, y + 60f),
            30f, 30f, pillPaint,
        )
        val metrics = badgePaint.fontMetrics
        canvas.drawText(
            badgeText,
            badgeX + 22f,
            y + 30f - (metrics.ascent + metrics.descent) / 2f,
            badgePaint,
        )
        badgeX += pillWidth + 18f
    }
    y = maxDirect(y, badgeRowTop) + 60f + 36f

    if (introLayout != null) {
        y = drawLayout(
            canvas, introLayout, margin, y,
        ) + 36f
    }
    if (screenshot != null) {
        drawRoundedBitmap(
            canvas, screenshot,
            RectF(
                margin, y, width - margin, y + screenshotHeight,
            ),
            36f,
        )
        y += screenshotHeight + 36f
    }
    if (!card.personalLine.isNullOrBlankDirect()) {
        val boxHeight = personalHeight.toFloat()
        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).applyDirect {
            color = colors.personalBox
        }
        canvas.drawRoundRect(
            RectF(margin, y, width - margin, y + boxHeight),
            32f, 32f, boxPaint,
        )
        if (personalLayout != null) {
            drawLayout(
                canvas, personalLayout,
                margin + 32f, y + 24f,
            )
        }
        y += boxHeight + 36f
    }
    for (index in shownFacts.indices) {
        val fact = shownFacts[index]
        val layout = factLayouts[index]
        canvas.drawText(
            fact.label, margin,
            y + 42f, factLabelPaint,
        )
        drawLayout(
            canvas, layout, margin + 300f, y,
        )
        y += maxDirect(58f, layout.height + 14f)
    }
    y += 36f
    if (linkLayout != null) {
        y = drawLayout(
            canvas, linkLayout, margin, y,
        ) + 10f
    }
    drawLayout(
        canvas, footerLayout, margin, y,
    )
    return bitmap
}

private fun shareCardCaption(card: AppShareCard): String {
    val text = card.shareText()
    return if (text.containsDirect(card.title)) {
        text
    } else {
        "【" + card.title + "】\n" + text
    }
}

private fun saveShareCardToGallery(
    context: Context,
    card: AppShareCard,
    bitmap: Bitmap,
): Boolean {
    return try {
        val resolver = context.contentResolver
        val collection = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        ) {
            MediaStore.Images.Media.getContentUri(
                MediaStore.VOLUME_EXTERNAL_PRIMARY,
            )
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().applyDirect {
            put(MediaStore.Images.Media.DISPLAY_NAME, card.imageFileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "Pictures/TuxunOpen",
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val done = ContentValues().applyDirect {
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
fun ShareCardDialog(
    state: StoreState,
    app: CatalogApp,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val personal = state.ratingNoteOf(app)
    val hasPersonal = personal != null && !personal.isEmpty
    var includePersonal by rememberFalseState(app.id)
    var bitmap by rememberNullState<Bitmap>(app.id)
    var busy by remember(app.id) { mutableStateOf(true) }
    var note by rememberNullState<String>(app.id)
    val card = remember(app, includePersonal, state.installedTick) {
        AppShareCards.build(
            app = app,
            context = context,
            installed = state.installed(app),
            includePersonal = includePersonal && hasPersonal,
        )
    }
    val scheme = MaterialTheme.colorScheme
    val colors = ShareCardColors(
        surface = scheme.surface.toArgb(),
        header = scheme.primaryContainer.toArgb(),
        onHeader = scheme.onPrimaryContainer.toArgb(),
        onSurface = scheme.onSurface.toArgb(),
        onSurfaceVariant = scheme.onSurfaceVariant.toArgb(),
        badge = scheme.secondaryContainer.toArgb(),
        onBadge = scheme.onSecondaryContainer.toArgb(),
        primary = scheme.primary.toArgb(),
        personalBox = scheme.tertiaryContainer.toArgb(),
        onPersonalBox = scheme.onTertiaryContainer.toArgb(),
    )
    LaunchedEffect(card) {
        busy = true
        note = null
        bitmap = try {
            // Perf (v10.7.0): icon and screenshot
            // load in parallel instead of one after
            // the other; same images, same card.
            val (icon, shot) = coroutineScope {
                val iconJob = async {
                    card.iconUrl?.letDirect { url ->
                        loadImageCached(context, url)
                            ?.asAndroidBitmap()
                    }
                }
                val shotJob = async {
                    card.screenshotUrl?.letDirect { url ->
                        loadImageCached(context, url)
                            ?.asAndroidBitmap()
                    }
                }
                iconJob.await() to shotJob.await()
            }
            withContext(Dispatchers.Default) {
                renderShareCardBitmap(card, icon, shot, colors)
            }
        } catch (e: Exception) {
            note = "分享卡生成失败：${e.message ?: "未知错误"}。" +
                "可以先用文字分享。"
            null
        }
        busy = false
    }

    Dialog(onDismissRequest = onDismiss, properties = SharedDialogProperties) {
        Card(
            modifier = SharedFillMaxWidthHeightInMax760,
            shape = MaterialTheme.shapes.extraLarge,
            colors = appCardColors(MaterialTheme.colorScheme.surface), elevation = appCardElevation(),
        ) {
            Column(
                modifier = SharedFillMaxWidth
                    .verticalScrollWithScrollbar()
                    .padding(20.dp),
                verticalArrangement = SpacedBy12,
            ) {
                Text(
                    "分享卡片",
                    style = sharedTextStyle(2, FontWeight.Bold),
                )
                Text(
                    "生成一张图发给朋友，图里是这个 App 的" +
                        "介绍和官方链接。预览就是发出去的样子。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val bmp = bitmap
                if (busy) {
                    Column(
                        modifier = SharedFillMaxWidth
                            .aspectRatio(0.8f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        LoadingIndicator(
                            modifier = SharedSize48,
                        )
                        Spacer(SharedHeight12)
                        Text(
                            "正在生成分享卡…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                } else if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = app.name + " 分享卡预览",
                        modifier = SharedFillMaxWidth
                            .then(sharedClipModifier(MaterialTheme.shapes.large)),
                        contentScale = ContentScale.FillWidth,
                    )
                } else {
                    EmptyState(
                        icon = Icons.Filled.ErrorOutline,
                        title = "分享卡没生成出来",
                        subtitle = note
                            ?: "可以先用下面的文字分享。",
                    )
                }
                if (hasPersonal) {
                    Row(
                        modifier = SharedFillMaxWidth,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "带上我的评分和笔记",
                                style = MaterialTheme.typography
                                    .titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                "默认不带。打开后卡片和配文里会" +
                                    "出现你的评分与笔记，发之前" +
                                    "看一眼预览。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        Spacer(SharedWidth12)
                        Switch(
                            colors = appSwitchColors(),
                            checked = includePersonal,
                            onCheckedChange = {
                                includePersonal = it
                                Haptics.tick()
                            },
                        )
                    }
                } else {
                    Text(
                        "你还没给这个 App 评分或写笔记，" +
                            "卡片只带目录资料。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
                if (note != null && bmp != null) {
                    Text(
                        note ?: "",
                        style = sharedTextStyle(1, FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        val ready = bitmap ?: return@Button
                        scope.launch {
                            try {
                                val file = withContext(Dispatchers.IO) {
                                    val dir = File(
                                        context.filesDir, "share-cards",
                                    ).applyDirect {
                                        if (!exists()) mkdirs()
                                    }
                                    File(dir, card.imageFileName).applyDirect {
                                        outputStream().use { out ->
                                            ready.compress(
                                                Bitmap.CompressFormat.PNG,
                                                100, out,
                                            )
                                        }
                                    }
                                }
                                val uri = FileProvider.getUriForFile(
                                    context,
                                    context.packageName +
                                        ".fileprovider",
                                    file,
                                )
                                val intent = Intent(Intent.ACTION_SEND)
                                    .applyDirect {
                                        type = "image/png"
                                        putExtra(
                                            Intent.EXTRA_STREAM, uri,
                                        )
                                        putExtra(
                                            Intent.EXTRA_SUBJECT,
                                            card.title + " · 开源 App",
                                        )
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            shareCardCaption(card),
                                        )
                                        addFlags(
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION,
                                        )
                                    }
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        intent,
                                        "分享 " + card.title + " 卡片",
                                    ),
                                )
                                Haptics.tick()
                            } catch (e: Exception) {
                                note = "调起图片分享失败：" +
                                    (e.message ?: "未知错误") +
                                    "。可以先保存到相册再发。"
                            }
                        }
                    },
                    enabled = !busy && bitmap != null,
                    shapes = appButtonShapes(),
                    modifier = SharedFillMaxWidth, elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(SharedWidth8)
                    Text("分享图片")
                }
                FlowRow(
                    horizontalArrangement = SpacedBy8,
                    verticalArrangement = SpacedBy8,
                ) {
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            val ready = bitmap
                                ?: return@OutlinedButton
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    saveShareCardToGallery(
                                        context, card, ready,
                                    )
                                }
                                note = if (ok) {
                                    "已保存到相册的 TuxunOpen 文件夹。"
                                } else {
                                    "保存到相册失败，换分享图片试试。"
                                }
                                if (ok) Haptics.doubleClick()
                            }
                        },
                        enabled = !busy && bitmap != null,
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(!busy && bitmap != null),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Save,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("保存到相册")
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            note = if (tryCopyText(
                                    clipboard,
                                    shareCardCaption(card),
                                )
                            ) {
                                "分享文字已复制。"
                            } else {
                                "复制失败，文本太长或剪贴板忙，改用分享。"
                            }
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.ContentCopy,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("复制文字")
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            try {
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND).applyDirect {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                card.title +
                                                    " · 开源 App",
                                            )
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                shareCardCaption(card),
                                            )
                                        },
                                        "分享 " + card.title,
                                    ),
                                )
                                Haptics.tick()
                            } catch (e: Exception) {
                                note = "调起文字分享失败：" +
                                    (e.message ?: "未知错误")
                            }
                        },
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Share,
                            contentDescription = null,
                        )
                        Spacer(SharedWidth8)
                        Text("分享文字")
                    }
                }
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = onDismiss,
                    modifier = SharedFillMaxWidth,
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("关闭") }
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
    com.tuxunopen.android.data.CatalogChangeEntry>? = null
private var recentHitsAppsSource: List<CatalogApp>? = null
private var recentHitsCache:
    List<Pair<CatalogApp, Long>>? = null

private fun subsPartitionCached(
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

private fun subsPartitionStore(
    subs: List<CatalogSubscription>,
    built: Pair<
        List<CatalogSubscription>,
        List<CatalogSubscription>,
        >,
) {
    subsPartitionSource = subs
    subsPartitionCache = built
}

private fun checkedCatsCached(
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

private fun checkedCatsStore(
    subs: List<CatalogSubscription>,
    built: Set<String>,
) {
    checkedCatsSource = subs
    checkedCatsCache = built
}

private fun checkedAuthorsCached(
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

private fun checkedAuthorsStore(
    subs: List<CatalogSubscription>,
    built: Set<String>,
) {
    checkedAuthorsSource = subs
    checkedAuthorsCache = built
}

private fun matchedAuthorsCached(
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

private fun matchedAuthorsStore(
    authors: List<Triple<String, List<CatalogApp>, String>>,
    query: String,
    built: List<Triple<String, List<CatalogApp>, String>>,
) {
    matchedAuthorsSource = authors
    matchedAuthorsQuery = query
    matchedAuthorsCache = built
}

private fun recentHitsCached(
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
    val seen = HashSet<String>(40)
    val hits = ArrayList<Pair<CatalogApp, Long>>(20)
    val earliestSub =
        subs.minOfDirectOrNull { it.createdAtMillis }
    if (earliestSub != null) {
        val byId = state.appsById()
        for (entry in state.changeHistory) {
            if (entry.timeMillis <= earliestSub) continue
            val eligible =
                ArrayList<CatalogSubscription>(subs.size)
            for (sub in subs) {
                if (entry.timeMillis > sub.createdAtMillis) {
                    eligible.add(sub)
                }
            }
            if (eligible.isEmptyDirect()) continue
            val alerts = CatalogSubscriptionAlerts.detect(
                eligible, byId, entry,
            )
            for (app in CatalogSubscriptionAlerts
                .allAlertedApps(alerts)) {
                if (hits.size >= 20) break
                if (seen.add(app.id)) {
                    hits.add(app to entry.timeMillis)
                }
            }
            if (hits.size >= 20) break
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

private fun shownAuthorsCached(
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
        if (out.size >= 12) break
        out.add(author)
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
        it.second.size
    }.thenBy { it.third }
