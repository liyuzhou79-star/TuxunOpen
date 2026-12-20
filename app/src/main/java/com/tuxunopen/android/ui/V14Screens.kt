@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.NetworkCheck
import com.tuxunopen.android.data.PersonalAppNote
import com.tuxunopen.android.data.PersonalNotesStore
import com.tuxunopen.android.data.downloadRetryBackoffSecondPresets
import com.tuxunopen.android.data.downloadRetryCountPresets
import com.tuxunopen.android.data.downloadRetrySummary
import com.tuxunopen.android.data.personalRatingLabel
import com.tuxunopen.android.data.formatDate
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatFixed
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.takeLastDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.maxOfDirect
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.lastDirect
import com.tuxunopen.android.data.indexOfDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.isNullOrEmptyDirect
import com.tuxunopen.android.data.repeatDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceAtLeastDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.sortWithDirect
import com.tuxunopen.android.data.subListDirect
import com.tuxunopen.android.data.buildStringDirect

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

fun starsText(stars: Int): String =
    // Perf (v10.39.0): six fixed rows; constants
    // instead of two repeats plus concatenation.
    when (stars.coerceInDirect(0, 5)) {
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
fun RatingNoteCard(state: StoreState, app: CatalogApp) {
    val saved = state.ratingNoteOf(app)
    var stars by remember(app.id, saved?.updatedAtMillis) {
        mutableIntStateOf(saved?.rating ?: 0)
    }
    var draft by remember(app.id, saved?.updatedAtMillis) {
        mutableStateOf(saved?.note ?: "")
    }
    var confirmClear by rememberFalseState()
    var justSaved by rememberFalseState(app.id)
    var saveError by rememberNullState<String>(app.id)
    val dirty = stars != (saved?.rating ?: 0) ||
        draft.trimDirect() != (saved?.note ?: "")

    GroupCard {
        Column(modifier = SharedPaddingH18V14) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.EditNote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(SharedWidth16)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "我的评分和笔记",
                        style = sharedTextStyle(0, FontWeight.SemiBold),
                    )
                    Text(
                        PersonalNotesStore.LOCAL_ONLY_NOTICE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(SharedHeight10)
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy4,
                verticalArrangement = SpacedBy8,
            ) {
                for (value in 1..5) {
                    IconButton(
                        colors = appIconButtonColors(),
                        onClick = {
                            stars = if (stars == value) 0 else value
                            justSaved = false
                            Haptics.tick()
                        },
                        modifier = SharedSize48.semantics {
                            contentDescription =
                                "给 ${app.name} 打 $value 星" +
                                    if (stars == value) {
                                        "，再点一次取消评分"
                                    } else {
                                        ""
                                    }
                            selected = stars >= value
                        },
                        shapes = appIconButtonShapes(),
                    ) {
                        Icon(
                            if (stars >= value) {
                                Icons.Filled.Star
                            } else {
                                Icons.Filled.StarBorder
                            },
                            contentDescription = null,
                            tint = if (stars >= value) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Spacer(SharedWidth8)
                Text(
                    if (stars > 0) {
                        "$stars 星 · " + personalRatingLabel(stars)
                    } else {
                        "还没打分"
                    },
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
            }
            Spacer(SharedHeight10)
            OutlinedTextField(
                colors = appOutlinedTextFieldColors(),
                value = draft,
                onValueChange = {
                    draft = it.takeDirect(MAX_NOTE_LENGTH)
                    justSaved = false
                },
                label = { Text("笔记") },
                supportingText = if (draft.isNotEmptyDirect()) {
                    {
                        Text(
                            "${draft.length} / $MAX_NOTE_LENGTH 字",
                        )
                    }
                } else {
                    null
                },
                minLines = if (draft.isEmptyDirect() &&
                    saved?.note.isNullOrEmptyDirect()
                ) {
                    1
                } else {
                    2
                },
                modifier = SharedFillMaxWidth,
                shape = appOutlinedTextFieldShape(),
            )
            Spacer(SharedHeight10)
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = PageSpacedBy10,
                verticalArrangement = SpacedBy8,
            ) {
                Button(
                    colors = appButtonColors(),
                    onClick = {
                        saveError =
                            state.saveRatingNote(app, stars, draft)
                        justSaved = saveError == null
                    },
                    enabled = dirty,
                    shapes = appButtonShapes(), elevation = appButtonElevation(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("保存") }
                if (saved != null) {
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = { confirmClear = true },
                        shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                        contentPadding = SharedButtonContentPadding,
                    ) { Text("删掉") }
                }
                AnimatedContent(
                    targetState = when {
                        justSaved && !dirty -> "已保存"
                        dirty -> "还没保存"
                        saved != null ->
                            "上次编辑 " +
                                formatDateTime(saved.updatedAtMillis)
                        else -> ""
                    },
                    label = "rating-note-status",
                transitionSpec = { SharedFadeEnter togetherWith SharedFadeExit using null },
                ) { status ->
                    if (status.isNotEmptyDirect()) {
                        Text(
                            status,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            if (saveError != null) {
                Spacer(SharedHeight8)
                Text(
                    saveError ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("删掉评分和笔记？") },
            text = {
                Text(
                    "「${app.name}」的 ${saved?.rating ?: 0} 星评分和" +
                        "笔记会被删掉，删了找不回来。",
                )
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        state.clearRatingNote(app.id)
                        stars = 0
                        draft = ""
                        justSaved = false
                        confirmClear = false
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("删掉") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { confirmClear = false }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("先留着")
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

/** All personal ratings/notes, best first, tap through to detail. */
@Composable
fun RatingsScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    var deleteTarget by rememberNullState<PersonalAppNote>()
    // Slim (v6.21.0): sort chips and the notes-only filter
    // deleted; fixed best-first order (the old default).
    // Default to the first fifteen entries with an expand
    // toggle; per-row app lookup uses an id index.
    var ratingsExpanded by rememberSaveable {
        mutableStateOf(false)
    }
    // Perf (v6.61.0): associateBy and sortedWith built
    // extra tables/lists and take(15) copied on every
    // recomposition; build directly, sort a copy in
    // place, cache the shown slice. Same order.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    val sorted = remember(state.ratingNotes) {
        // Perf (v10.22.0): re-entry cache keyed
        // by the notes list identity; leaving
        // and returning no longer re-sorts.
        // Same order.
        ratingsSortedCached(state.ratingNotes)
    }
    val shownRatings = remember(sorted, ratingsExpanded) {
        if (ratingsExpanded || sorted.size <= 15) {
            sorted
        } else {
            sorted.subListDirect(0, 15)
        }
    }
    // Slim (v6.8.0): the rated list, the noted count
    // and the average below were three uncached passes
    // over the notes on every recomposition. One
    // remembered pass now serves all three; wording
    // and the average are unchanged.
    val ratingSummary = remember(state.ratingNotes) {
        // Perf (v10.22.0): same re-entry cache
        // family as the sorted list above.
        // Same three numbers.
        ratingSummaryCached(state.ratingNotes)
    }
    val ratedCount = ratingSummary.first
    val noted = ratingSummary.second

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("我的评分", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "summary") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Text(
                            if (state.ratingNotes.isEmptyDirect()) {
                                "还没给任何 App 打过分"
                            } else {
                                "打过分 $ratedCount 个 · " +
                                    "写了笔记 $noted 个"
                            },
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Text(
                            if (ratedCount == 0) {
                                "打开任意 App 的详情页，" +
                                    "在「我的评分和笔记」里打星写字，" +
                                    "就会出现在这里。"
                            } else {
                                "平均 " +
                                    formatFixed(
                                        ratingSummary.third
                                            .toDouble() / ratedCount,
                                        1,
                                    ) +
                                    " 星。评分和笔记只存在这台手机上。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                    }
                }
            }
            if (sorted.isEmptyDirect()) {
                item(key = "empty") {
                    EmptyState(
                        icon = Icons.Filled.StarBorder,
                        title = "这里还空着",
                        subtitle = "去任意 App 详情页打个分、写句笔记，" +
                            "就会出现在这里，星高的排前面。",
                    )
                }
            }
            itemsIndexed(shownRatings, key = { index, entry -> "rating-" + entry.appId + "-" + index }, contentType = { _, _ -> "app" }) { _, entry ->
                val app = appById[entry.appId]
                Card(
                    onClick = { app?.letDirect(onApp) },
                    enabled = app != null,
                    modifier = SharedFillMaxWidth.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                    shape = MaterialTheme.shapes.large,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    Row(
                        modifier = SharedFillMaxWidth
                            .then(SharedPaddingH14V12),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (app != null) {
                            AppIcon(app, size = 48)
                            Spacer(SharedWidth14)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                app?.name
                                    ?: (entry.appId + "（已不在目录里）"),
                                style = sharedTextStyle(0, FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (entry.hasRating) {
                                    starsText(entry.rating) +
                                        " ${entry.rating} 星 · " +
                                        personalRatingLabel(entry.rating)
                                } else {
                                    "没打分，只写了笔记"
                                } + " · " +
                                    formatDateTime(entry.updatedAtMillis),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.semantics {
                                    contentDescription =
                                        if (entry.hasRating) {
                                            "评分 ${entry.rating} 星"
                                        } else {
                                            "没有评分"
                                        }
                                },
                            )
                            if (entry.note.isNotBlankDirect()) {
                                Spacer(SharedHeight4)
                                Text(
                                    entry.note,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (app == null) {
                                Text(
                                    "这个 App 已经不在当前目录里了，" +
                                        "笔记还留着，可以删掉。",
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                        }
                        IconButton(
                            colors = appIconButtonColors(),
                            onClick = { deleteTarget = entry },
                            modifier = SharedSize48,
                            shapes = appIconButtonShapes(),
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription =
                                    "删掉 ${app?.name ?: entry.appId} " +
                                        "的评分和笔记",
                                tint = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (sorted.size > 15) {
                item(key = "ratings-toggle") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            ratingsExpanded = !ratingsExpanded
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            if (ratingsExpanded) {
                                Icons.Filled.ExpandLess
                            } else {
                                Icons.Filled.ExpandMore
                            },
                            contentDescription = null,
                            modifier = SharedSize18,
                        )
                        Spacer(SharedWidth6)
                        Text(
                            if (ratingsExpanded) {
                                "收起，只看前十五条"
                            } else {
                                "展开全部 ${sorted.size} 条"
                            },
                        )
                    }
                }
            }
            item(key = "footer") { Spacer(SharedHeight24) }
        }
    }
    val target = deleteTarget
    if (target != null) {
        val targetName = appById[target.appId]?.name ?: target.appId
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("删掉评分和笔记？") },
            text = {
                Text("「$targetName」的评分和笔记会被删掉，删了找不回来。")
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        state.clearRatingNote(target.appId)
                        deleteTarget = null
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("删掉") }
            },
            dismissButton = {
                TextButton(colors = appTextButtonColors(), onClick = { deleteTarget = null }, shapes = appButtonShapes(), contentPadding = SharedButtonContentPadding) {
                    Text("先留着")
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

/**
 * Download plan settings card （下载计划） for the settings page.
 * The gate itself lives in StoreState.download; this card only
 * edits the plan and reports the current network honestly.
 */
@Composable
fun DownloadPlanCard(state: StoreState) {
    val plan = state.downloadPlan
    val context = LocalContext.current
    var networkTick by remember { mutableIntStateOf(0) }
    // Perf (v10.10.0): one network snapshot,
    // remembered until 重新检测; before this every
    // recomposition asked the system twice.
    val (isOnline, isWifi) = remember(networkTick) {
        NetworkCheck.snapshot(context)
    }
    Column(modifier = SharedPaddingH18V10) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "下载计划",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "大安装包只在 Wi-Fi 下，还可以限定每天的时段。" +
                        "被计划拦下的下载会写明原因，不会偷偷用流量。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                colors = appSwitchColors(),
                checked = plan.enabled,
                onCheckedChange = {
                    state.updateDownloadPlan(plan.copy(enabled = it))
                },
                modifier = Modifier.semantics {
                    contentDescription = "下载计划开关"
                },
            )
        }
        Spacer(SharedHeight8)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = SharedFillMaxWidth,
        ) {
            Icon(
                Icons.Filled.Wifi,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = SharedSize20,
            )
            Spacer(SharedWidth8)
            Text(
                when {
                    isWifi -> "现在连的是 Wi-Fi，大包可以下。"
                    isOnline -> "现在用的是移动数据（或非 Wi-Fi 网络）。"
                    else -> "现在没网。"
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                colors = appTextButtonColors(),
                onClick = {
                    networkTick++
                    Haptics.tick()
                },
                shapes = appButtonShapes(),
                contentPadding = SharedButtonContentPadding,
            ) { Text("重新检测") }
        }
        Spacer(SharedHeight6)
        Text(
            "多大的包算大包（大小不明的也按大包算）",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(SharedHeight6)
        FlowRow(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (mb in DownloadPlanStore.thresholdPresetsMb) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = plan.thresholdMb == mb,
                    enabled = plan.enabled,
                    onClick = {
                        state.updateDownloadPlan(
                            plan.copy(thresholdMb = mb),
                        )
                    },
                    label = {
                        Text(if (mb <= 0) "全部下载" else "${mb}MB 以上")
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(plan.enabled, plan.thresholdMb == mb),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        Spacer(SharedHeight10)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "只在每天某个时段下载大包",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    if (plan.windowEnabled) {
                        "时段 ${plan.startHour}:00–${plan.endHour}:00，" +
                            "时段外点下载会被拦下并写明原因。" +
                            "开始和结束选同一个点 = 全天不限。"
                    } else {
                        "比如夜里流量便宜时再下大包。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                colors = appSwitchColors(),
                checked = plan.windowEnabled,
                enabled = plan.enabled,
                onCheckedChange = {
                    state.updateDownloadPlan(
                        plan.copy(windowEnabled = it),
                    )
                },
                modifier = Modifier.semantics {
                    contentDescription = "下载时段开关"
                },
            )
        }
        if (plan.windowEnabled) {
            Spacer(SharedHeight8)
            Text(
                "开始时间",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                for (hour in 0..23) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = plan.startHour == hour,
                        enabled = plan.enabled,
                        onClick = {
                            state.updateDownloadPlan(
                                plan.copy(startHour = hour),
                            )
                        },
                        label = { Text("$hour 点") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(plan.enabled, plan.startHour == hour),
                        shapes = appFilterChipShapes(),
                    )
                }
            }
            Spacer(SharedHeight6)
            Text(
                "结束时间",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                modifier = SharedFillMaxWidth,
                horizontalArrangement = SpacedBy8,
                verticalArrangement = SpacedBy8,
            ) {
                for (hour in 0..23) {
                    FilterChip(
                        colors = appFilterChipColors(),
                        selected = plan.endHour == hour,
                        enabled = plan.enabled,
                        onClick = {
                            state.updateDownloadPlan(
                                plan.copy(endHour = hour),
                            )
                        },
                        label = { Text("$hour 点") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(plan.enabled, plan.endHour == hour),
                        shapes = appFilterChipShapes(),
                    )
                }
            }
        }
        if (plan.enabled) {
            Spacer(SharedHeight8)
            Text(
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
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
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
    Card(
        onClick = { onApp(app) },
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.large,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Row(
            modifier = SharedFillMaxWidth
                .then(SharedPaddingH14V10),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(app, size = 44)
            Spacer(SharedWidth12)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.name,
                    style = sharedTextStyle(0, FontWeight.SemiBold),
                )
                Text(
                    "${app.versionName} · ${formatSize(app.apkSize)} · " +
                        app.category,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                badge,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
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
fun CatalogChangesScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val catalog = state.catalogState?.catalog
    val changelog = catalog?.changelog
    var expandedHistory by rememberSaveableNullState<String>()
    var confirmClearHistory by rememberFalseState()
    // Slim (v5.6.0): added/updated/removed and the up-to-50
    // history all listed in full; defaults 15/15/10/15.
    // Clear-history still clears everything.
    var showAllAdded by rememberSaveableFalseState()
    var showAllUpdated by rememberSaveableFalseState()
    var showAllRemoved by rememberSaveableFalseState()
    var showAllHistory by rememberSaveableFalseState()
    // Slim (v6.14.0): every row scanned the whole catalog
    // by id; one remembered index serves them all.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appsById = state.appsById()
    fun appOf(id: String): CatalogApp? = appsById[id]

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("目录变更中心", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "summary") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Text(
                            "目录里现在有 ${state.apps.size} 个 App",
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Text(
                            when {
                                catalog == null ->
                                    "目录还没加载出来，联网刷新后这里" +
                                        "会显示最近的增删和更新。"
                                changelog == null ->
                                    "当前目录生成于 " +
                                        formatDate(catalog.generatedAt) +
                                        "，但没带变更清单，" +
                                        "所以说不清这次具体变了什么。" +
                                        "下面的新收录日志和规模趋势" +
                                        "是这台手机自己记的。"
                                changelog.isEmpty ->
                                    "当前目录生成于 " +
                                        formatDate(catalog.generatedAt) +
                                        "，和上一版比没有增删，" +
                                        "也没有 App 发新版。"
                                else ->
                                    "当前目录生成于 " +
                                        formatDate(catalog.generatedAt) +
                                        "：新增 ${changelog.addedIds.size} 个" +
                                        " · 更新 ${changelog.updatedIds.size} 个" +
                                        " · 下架 ${changelog.removedIds.size} 个。"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Spacer(SharedHeight10)
                        Button(
                            colors = appButtonColors(),
                            onClick = { state.refresh() },
                            enabled = !state.refreshing,
                            shapes = appButtonShapes(), elevation = appButtonElevation(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Icon(
                                Icons.Filled.Refresh,
                                contentDescription = null,
                                modifier = SharedSize18,
                            )
                            Spacer(SharedWidth8)
                            Text(
                                if (state.refreshing) {
                                    "正在刷新…"
                                } else {
                                    "刷新目录"
                                },
                            )
                        }
                    }
                }
            }
            if (changelog != null && !changelog.isEmpty) {
                if (changelog.addedIds.isNotEmptyDirect()) {
                    item(key = "title-added") {
                        SectionTitle("这次新增（${changelog.addedIds.size}）")
                    }
                    val shownAdded = if (showAllAdded) {
                        changelog.addedIds
                    } else {
                        changelog.addedIds.takeCachedDirect(15)
                    }
                    // v6.28.0: restored/imported id lists can
                    // repeat an id; index joins the key.
                    itemsIndexed(
                        shownAdded,
                        key = { index, id -> "chg-add-$id-$index" },
                        contentType = { _, _ -> "chg" },
                    ) { _, id ->
                        val app = appOf(id)
                        if (app != null) {
                            ChangeAppRow(app, "新增", onApp)
                        } else {
                            Text(
                                "$id（新增，但当前目录里找不到它）",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = SharedPaddingH4V6,
                            )
                        }
                    }
                }
                if (changelog.addedIds.size > 15) {
                    item(key = "chg-added-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllAdded = !showAllAdded
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllAdded) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        changelog.addedIds.size + " 个"
                                },
                            )
                        }
                    }
                }
                if (changelog.updatedIds.isNotEmptyDirect()) {
                    item(key = "title-updated") {
                        SectionTitle("这次更新（${changelog.updatedIds.size}）")
                    }
                    val shownUpdated = if (showAllUpdated) {
                        changelog.updatedIds
                    } else {
                        changelog.updatedIds.takeCachedDirect(15)
                    }
                    itemsIndexed(
                        shownUpdated,
                        key = { index, id -> "chg-upd-$id-$index" },
                        contentType = { _, _ -> "chg" },
                    ) { _, id ->
                        val app = appOf(id)
                        if (app != null) {
                            ChangeAppRow(app, "已更新", onApp)
                        } else {
                            Text(
                                "$id（已更新，但当前目录里找不到它）",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = SharedPaddingH4V6,
                            )
                        }
                    }
                }
                if (changelog.updatedIds.size > 15) {
                    item(key = "chg-updated-expand") {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = {
                                showAllUpdated = !showAllUpdated
                                Haptics.tick()
                            },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) {
                            Text(
                                if (showAllUpdated) {
                                    "收起，只看前十五个"
                                } else {
                                    "展开全部 " +
                                        changelog.updatedIds.size + " 个"
                                },
                            )
                        }
                    }
                }
                if (changelog.removedIds.isNotEmptyDirect()) {
                    item(key = "title-removed") {
                        SectionTitle("这次下架（${changelog.removedIds.size}）")
                    }
                    item(key = "removed-list") {
                        GroupCard {
                            Column(
                                modifier = SharedPaddingH18V12,
                                verticalArrangement =
                                    SpacedBy6,
                            ) {
                                Text(
                                    "下架的 App 已经不在目录里，" +
                                        "点不进去；已经装在手机上的" +
                                        "不受影响，只是商店里不再更新它。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                                val shownRemoved =
                                    if (showAllRemoved) {
                                        changelog.removedIds
                                    } else {
                                        changelog.removedIds.takeCachedDirect(10)
                                    }
                                for (id in shownRemoved) {
                                    Text(
                                        "· $id",
                                        style = MaterialTheme.typography
                                            .bodyMedium,
                                    )
                                }
                                if (changelog.removedIds.size > 10) {
                                    TextButton(
                                        colors = appTextButtonColors(),
                                        onClick = {
                                            showAllRemoved =
                                                !showAllRemoved
                                            Haptics.tick()
                                        },
                                        shapes =
                                            appButtonShapes(),
                                            contentPadding = SharedButtonContentPadding,
                                    ) {
                                        Text(
                                            if (showAllRemoved) {
                                                "收起，只看前十个"
                                            } else {
                                                "展开全部 " +
                                                    changelog
                                                        .removedIds
                                                        .size + " 个"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item(key = "title-history") {
                Row(
                    modifier = SharedFillMaxWidth,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SectionTitle(
                            "变更历史（记了 ${state.changeHistory.size} 次）",
                        )
                    }
                    if (state.changeHistory.isNotEmptyDirect()) {
                        TextButton(
                            colors = appTextButtonColors(),
                            onClick = { confirmClearHistory = true },
                            shapes = appButtonShapes(),
                            contentPadding = SharedButtonContentPadding,
                        ) { Text("清空历史") }
                    }
                }
            }
            if (state.changeHistory.isEmptyDirect()) {
                item(key = "history-empty") {
                    EmptyState(
                        icon = Icons.Filled.History,
                        title = "还没有记下变更",
                        subtitle = "以后每次目录刷新带出增删或更新，" +
                            "都会按时间记在这里，最多留最近 50 次。",
                    )
                }
            }
            val shownHistory = if (showAllHistory) {
                state.changeHistory
            } else {
                state.changeHistory.takeCachedDirect(15)
            }
            // v6.27.0: two records can share timeMillis +
            // totalCount (restore/import); duplicate LazyColumn
            // keys crash, so the index joins the key.
            itemsIndexed(
                shownHistory,
                key = { index, record ->
                    "hist-" + record.timeMillis + "-" +
                        record.totalCount + "-" + index
                },
                contentType = { _, _ -> "hist" },
            ) { _, record ->
                val recordKey = record.timeMillis.toString() +
                    "-" + record.addedIds.joinDirect(",") +
                    "-" + record.updatedIds.joinDirect(",") +
                    "-" + record.removedIds.joinDirect(",")
                val expanded = expandedHistory == recordKey
                Card(
                    modifier = SharedFillMaxWidth.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                    shape = MaterialTheme.shapes.large,
                    colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding16) {
                        Row(
                            modifier = SharedFillMaxWidth
                                .clickable(role = Role.Button) {
                                    expandedHistory =
                                        if (expanded) null else recordKey
                                    Haptics.tick()
                                }
                                .semantics {
                                    contentDescription =
                                        "目录变更记录，" +
                                            "新增 ${record.addedIds.size}，" +
                                            "更新 ${record.updatedIds.size}，" +
                                            "下架 ${record.removedIds.size}，" +
                                            if (expanded) {
                                                "点按收起"
                                            } else {
                                                "点按展开"
                                            }
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.NewReleases,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(SharedWidth12)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    record.summary(),
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "记于 " +
                                        formatDateTime(record.timeMillis) +
                                        (if (record.currentCount > 0) {
                                            " · 当时目录 " +
                                                "${record.currentCount} 个"
                                        } else {
                                            ""
                                        }) +
                                        (record.generatedAt?.letDirect {
                                            " · 目录生成于 " + formatDate(it)
                                        } ?: ""),
                                    style = MaterialTheme.typography
                                        .bodyMedium,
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
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        if (expanded) {
                            Spacer(SharedHeight10)
                            // Perf (v6.66.0):
                            // joinToString lambda pass;
                            // build directly.
                            fun nameLine(
                                prefix: String,
                                ids: List<String>,
                            ): String = buildStringDirect {
                                append(prefix)
                                var first = true
                                for (id in ids) {
                                    if (!first) append("、")
                                    first = false
                                    append(appOf(id)?.name ?: id)
                                }
                            }
                            if (record.addedIds.isNotEmptyDirect()) {
                                Text(
                                    nameLine("新增：", record.addedIds),
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                )
                            }
                            if (record.updatedIds.isNotEmptyDirect()) {
                                Text(
                                    nameLine("更新：", record.updatedIds),
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                )
                            }
                            if (record.removedIds.isNotEmptyDirect()) {
                                Text(
                                    nameLine("下架：", record.removedIds),
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                )
                            }
                        }
                    }
                }
            }
            if (state.changeHistory.size > 15) {
                item(key = "chg-history-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllHistory = !showAllHistory
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllHistory) {
                                "收起，只看前十五次"
                            } else {
                                "展开全部 " +
                                    state.changeHistory.size + " 次"
                            },
                        )
                    }
                }
            }
            if (state.dataNewlyAddedIds.isNotEmptyDirect()) {
                item(key = "title-newly-log") {
                    SectionTitle("这台手机见证的新收录")
                }
                itemsIndexed(
                    state.dataNewlyAddedIds.takeCachedDirect(10),
                    key = { index, id -> "newlog-$id-$index" },
                    contentType = { _, _ -> "chg" },
                ) { _, id ->
                    val app = appOf(id)
                    if (app != null) {
                        ChangeAppRow(app, "新收录", onApp)
                    } else {
                        Text(
                            "$id（已不在目录里）",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = SharedPaddingH4V6,
                        )
                    }
                }
            }
            if (state.catalogCountSnapshots.size >= 2) {
                item(key = "title-trend") { SectionTitle("目录规模趋势") }
                item(key = "trend") {
                    // Slim (v6.12.0): remembered.
                    val points = remember(
                        state.catalogCountSnapshots,
                    ) {
                        // Perf (v10.28.0): re-entry
                        // cache; same record points.
                        trendPointsCached(
                            state.catalogCountSnapshots,
                        )
                    }
                    val maxTotal = remember(points) {
                        // Perf (v10.28.0): same cache
                        // family; same peak.
                        trendMaxCached(points)
                    }
                    GroupCard {
                        Column(
                            modifier = SharedPaddingH18V14,
                        ) {
                            Text(
                                "最近 ${points.size} 个记录点，" +
                                    "目录从 ${points.firstDirect().count} 个" +
                                    "变到 ${points.lastDirect().count} 个 App。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                            Spacer(SharedHeight12)
                            Row(
                                modifier = SharedFillMaxWidth
                                    .horizontalScrollWithScrollbar(),
                                horizontalArrangement =
                                    PageSpacedBy10,
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                for (point in points) {
                                    Column(
                                        horizontalAlignment =
                                            Alignment.CenterHorizontally,
                                        modifier = Modifier.semantics {
                                            contentDescription =
                                                formatDateTime(
                                                    point.dateMillis,
                                                ) + "，目录共 " +
                                                "${point.count} 个 App"
                                        },
                                    ) {
                                        Text(
                                            point.count.toString(),
                                            style = MaterialTheme.typography
                                                .labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(SharedHeight4)
                                        Box(
                                            modifier = Modifier.width(22.dp)
                                                .height(
                                                    (24 + 72 * point.count /
                                                        maxTotal).dp,
                                                )
                                                .then(sharedClipModifier(
                                                    MaterialTheme.shapes
                                                        .small))
                                                .then(sharedBackgroundModifier(
                                                    MaterialTheme
                                                        .colorScheme.primary)),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item(key = "footer") { Spacer(SharedHeight24) }
        }
    }
    if (confirmClearHistory) {
        AlertDialog(
            onDismissRequest = { confirmClearHistory = false },
            title = { Text("清空变更历史？") },
            text = {
                Text(
                    "记下的 ${state.changeHistory.size} 次目录变更" +
                        "会被删掉，当前目录本身不受影响。",
                )
            },
            confirmButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = {
                        state.clearChangeHistory()
                        confirmClearHistory = false
                    },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("清空") }
            },
            dismissButton = {
                TextButton(
                    colors = appTextButtonColors(),
                    onClick = { confirmClearHistory = false },
                    shapes = appButtonShapes(),
                    contentPadding = SharedButtonContentPadding,
                ) { Text("先留着") }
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

/**
 * Home-section customization （首页区块自定义）: reorder with
 * up/down buttons (works with large fonts and screen readers,
 * unlike drag handles) and hide sections, backed by the data
 * layer's HomeSectionsStore. Welcome, freshness, the offline
 * banner and the footer are fixed on purpose.
 */
@Composable
fun HomeLayoutScreen(state: StoreState, onBack: () -> Unit) {
    val layout = state.homeLayout
    // Slim (v6.11.0): counted on every recomposition.
    val visibleCount = remember(layout) {
        // Perf (v10.33.0): re-entry cache keyed by
        // the layout identity; same number.
        layoutVisibleCached(layout) ?: run {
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
    Column(modifier = SharedFillMaxSize) {
        SubTopBar("首页区块", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "intro") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Text(
                            "首页现在显示 $visibleCount / " +
                                "${layout.size} 个区块",
                            style = sharedTextStyle(2, FontWeight.Bold),
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        Text(
                            "用上下箭头排顺序，用开关藏起不看的区块，" +
                                "改完回首页立刻生效。目录状态、" +
                                "离线提示和页脚是固定项，藏不掉，" +
                                "免得把重要状态藏没了。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        if (visibleCount == 0) {
                            Spacer(SharedHeight8)
                            Text(
                                "注意：区块全藏起来了，首页只剩目录状态。" +
                                    "打开任意一个开关就能恢复。",
                                style = sharedTextStyle(1, FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Spacer(SharedHeight10)
                        OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = { state.resetHomeLayout() },
                            shapes = appButtonShapes(), border = appOutlinedButtonBorder(true),
                            contentPadding = SharedButtonContentPadding,
                        ) { Text("恢复默认顺序和显示") }
                    }
                }
            }
            items(
                layout,
                key = { "home-section-" + it.section.id },
                // Sections are big and unlike each
                // other; never reuse one for another.
                contentType = {
                    "home-section-" + it.section.id
                },
            ) { setting ->
                val section = setting.section
                val index = layout.indexOfDirect(setting)
                val hidden = !setting.visible
                Card(
                    modifier = SharedFillMaxWidth.animateItem(SharedItemFadeSpec, SharedItemPlacementSpec, SharedItemFadeSpec),
                    shape = MaterialTheme.shapes.large,
                    colors = appCardColors(if (hidden) {
                            MaterialTheme.colorScheme.surfaceContainerLowest
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        }), elevation = appCardElevation(),
                ) {
                    Row(
                        modifier = SharedFillMaxWidth
                            .then(SharedPaddingH14V10),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${index + 1}",
                            style = sharedTextStyle(0, FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = SharedWidth28,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                section.label +
                                    if (hidden) "（已隐藏）" else "",
                                style = sharedTextStyle(0, FontWeight.SemiBold),
                                color = if (hidden) {
                                    MaterialTheme.colorScheme
                                        .onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                            Text(
                                section.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        Column {
                            IconButton(
                                colors = appIconButtonColors(),
                                onClick = {
                                    state.moveHomeSection(section, -1)
                                },
                                enabled = index > 0,
                                modifier = SharedSize48,
                                shapes = appIconButtonShapes(),
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowUp,
                                    contentDescription =
                                        "把「${section.label}」往上移",
                                )
                            }
                            IconButton(
                                colors = appIconButtonColors(),
                                onClick = {
                                    state.moveHomeSection(section, 1)
                                },
                                enabled = index < layout.lastIndex,
                                modifier = SharedSize48,
                                shapes = appIconButtonShapes(),
                            ) {
                                Icon(
                                    Icons.Filled.KeyboardArrowDown,
                                    contentDescription =
                                        "把「${section.label}」往下移",
                                )
                            }
                        }
                        Switch(
                            colors = appSwitchColors(),
                            checked = !hidden,
                            onCheckedChange = {
                                state.toggleHomeSection(section)
                            },
                            modifier = Modifier.semantics {
                                contentDescription =
                                    "在首页显示「${section.label}」"
                            },
                        )
                    }
                }
            }
            item(key = "footer") { Spacer(SharedHeight24) }
        }
    }
}

/**
 * Accessibility large-font card （无障碍大字体专项）: five steps
 * up to 1.8x on top of the system font scale, with a live
 * multi-size preview. Replaces the old three-step picker.
 */
@Composable
fun AccessibilityFontCard(state: StoreState) {
    val factor = FontScaleStore.factor(state.fontScaleLevel)
    val systemScale = LocalDensity.current.fontScale / factor
    Column(modifier = SharedPaddingH18V10) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.FormatSize,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "字体大小",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "整个商店的字一起变大，立即生效。" +
                        "现在是「${FontScaleStore.labels[state.fontScaleLevel]}」" +
                        "（商店内放大到 " +
                        "${(factor * 100).toInt()}%），" +
                        "叠加在系统字体（约 " +
                        "${(systemScale * 100).toInt()}%）之上。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight10)
        FlowRow(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for ((level, label) in FontScaleStore.labels.withIndex()) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = state.fontScaleLevel == level,
                    onClick = { state.updateFontScaleLevel(level) },
                    label = { Text(label) },
                    modifier = Modifier.semantics {
                        contentDescription = "字体大小 $label"
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, state.fontScaleLevel == level),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        Spacer(SharedHeight12)
        Card(
            modifier = SharedFillMaxWidth,
            shape = MaterialTheme.shapes.large,
            colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
        ) {
            Column(
                modifier = SharedPadding16,
                verticalArrangement = SpacedBy6,
            ) {
                Text(
                    "预览标题：开源 App 精选",
                    style = sharedTextStyle(2, FontWeight.Bold),
                )
                Text(
                    "预览正文：下载直连作者官方渠道，安装前核对" +
                        "包名和校验值。长文字会自动换行，" +
                        "不会被截断，也不用横着滑才能读完。",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "预览小字：版本、大小、更新时间这类信息" +
                        "也会跟着一起变大。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight8)
        Text(
            "字调到最大时，列表名称和介绍会换行显示，" +
                "按钮和开关保持至少 48dp 的可点范围；" +
                "如果某一页还是挤，把字调小一档或横屏看。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
fun DownloadRetryCard(state: StoreState) {
    val settings = state.settings
    Column(modifier = SharedPaddingH18V10) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.Refresh,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(SharedWidth16)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "下载失败自动重试",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    downloadRetrySummary(settings) +
                        "已下载的部分会保留，重试是接着下，不是重头来。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(SharedHeight8)
        Text(
            "自动重试几次",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(SharedHeight6)
        FlowRow(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (count in downloadRetryCountPresets) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected = settings.downloadRetryCount == count,
                    onClick = {
                        state.updateDownloadRetry(
                            count,
                            settings.downloadRetryBackoffSeconds,
                        )
                    },
                    label = {
                        Text(if (count == 0) "不自动重试" else "$count 次")
                    }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, settings.downloadRetryCount == count),
                    shapes = appFilterChipShapes(),
                )
            }
        }
        Spacer(SharedHeight8)
        Text(
            "第一次重试前等多久（之后每次翻倍，最多 60 秒）",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(SharedHeight6)
        FlowRow(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = SpacedBy8,
            verticalArrangement = SpacedBy8,
        ) {
            for (seconds in downloadRetryBackoffSecondPresets) {
                FilterChip(
                    colors = appFilterChipColors(),
                    selected =
                        settings.downloadRetryBackoffSeconds == seconds,
                    enabled = settings.downloadRetryCount > 0,
                    onClick = {
                        state.updateDownloadRetry(
                            settings.downloadRetryCount,
                            seconds,
                        )
                    },
                    label = { Text("$seconds 秒") }, elevation = appFilterChipElevation(), border = appFilterChipBorder(settings.downloadRetryCount > 0, settings.downloadRetryBackoffSeconds == seconds),
                    shapes = appFilterChipShapes(),
                )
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

private fun ratingsSortedCached(
    notes: List<PersonalAppNote>,
): List<PersonalAppNote> {
    val cached = ratingsSortedCache
    if (cached != null &&
        ratingsSortedSource === notes
    ) {
        return cached
    }
    val list = ArrayList(notes)
    list.sortWithDirect(
        ratingNoteComparator,
    )
    ratingsSortedSource = notes
    ratingsSortedCache = list
    return list
}

private fun ratingSummaryCached(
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
    val built = Triple(ratedCount, notedCount, ratingSum)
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

private fun trendPointsCached(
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
    val built = snapshots.takeLastDirect(14)
    trendSnapshotsSource = snapshots
    trendPointsCache = built
    return built
}

private fun trendMaxCached(
    points: List<
        com.tuxunopen.android.data
            .CatalogCountSnapshot>,
): Int {
    val cached = trendMaxCache
    if (cached != null && trendMaxSource === points) {
        return cached
    }
    val built = points.maxOfDirect { it.count }
        .coerceAtLeastDirect(1)
    trendMaxSource = points
    trendMaxCache = built
    return built
}

// Perf (v10.33.0): re-entry cache for the home
// layout visible-section count, keyed by the layout
// identity; same number. UI thread only.
private var layoutVisibleSource: Any? = null
private var layoutVisibleCache: Int? = null

private fun layoutVisibleCached(layout: Any): Int? {
    val cached = layoutVisibleCache
    return if (cached != null &&
        layoutVisibleSource === layout
    ) {
        cached
    } else {
        null
    }
}

private fun layoutVisibleStore(layout: Any, built: Int) {
    layoutVisibleSource = layout
    layoutVisibleCache = built
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val ratingNoteComparator: Comparator<PersonalAppNote> =
    compareByDescending<PersonalAppNote> { it.rating }
        .thenByDescending { it.updatedAtMillis }
