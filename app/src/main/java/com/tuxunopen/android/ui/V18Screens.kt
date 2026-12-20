@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstDirect
import com.tuxunopen.android.data.DownloadTrafficStore
import com.tuxunopen.android.data.MonthlyUsageReports
import com.tuxunopen.android.data.OfflinePackages
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatTrafficSize
import com.tuxunopen.android.data.monthKeyOf
import com.tuxunopen.android.data.WidgetSnapshot
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.formatDateTime
import com.tuxunopen.android.data.formatMonthDayTime
import com.tuxunopen.android.data.storageSlices
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.takeCachedDirect
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.sortByLongDescendingDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.orEmptyDirect
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.clearRangeDirect
import com.tuxunopen.android.data.arrayOfDirect

/**
 * Storage & traffic monthly report (v1.8.0).
 *
 * All figures come from the data layer's MonthlyUsageReports
 * (traffic log + download records + monthly storage snapshots;
 * opening this page samples the current month's storage so
 * later months have a base). Export uses its exportText /
 * exportJson verbatim. The per-network split is an estimate
 * and the data layer's caveat is shown next to it.
 */

@Composable
private fun ReportBar(label: String, bytes: Long, maxBytes: Long) {
    Column(modifier = SharedFillMaxWidth) {
        Row(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(SharedWidth12)
            Text(
                formatTrafficSize(bytes),
                style = sharedTextStyle(1, FontWeight.SemiBold),
            )
        }
        Spacer(SharedHeight4)
        LinearProgressIndicator(
            progress = {
                if (maxBytes <= 0L) {
                    0f
                } else {
                    (bytes.toFloat() / maxBytes.toFloat())
                        .coerceInDirect(0f, 1f)
                }
            },
            modifier = SharedFillMaxWidth
                .then(SharedHeight6)
                .then(sharedClipModifier(MaterialTheme.shapes.extraSmall)),
                color = appLinearProgressColor(),
                trackColor = appLinearProgressTrackColor(),
                strokeCap = ProgressIndicatorDefaults.LinearStrokeCap,
                gapSize = ProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
        )
    }
}

@Composable
private fun ReportCard(content: @Composable () -> Unit) {
    Card(
        modifier = SharedFillMaxWidth,
        shape = MaterialTheme.shapes.extraLarge,
        colors = appCardColors(MaterialTheme.colorScheme.surfaceContainerLow), elevation = appCardElevation(),
    ) {
        Column(modifier = SharedPadding18) { content() }
    }
}

// Perf (v10.16.0): each month's download detail
// re-filtered the whole traffic log on every month
// switch and page re-entry. One file-local cache
// keyed by the traffic list's identity (a new
// download record swaps it) plus the month serves
// repeats. Same entries, same order. UI-thread only.
private var monthEntriesSource:
    List<com.tuxunopen.android.data
        .DownloadTrafficEntry>? = null
private val monthEntriesCache = HashMap<
    String,
    List<com.tuxunopen.android.data.DownloadTrafficEntry>,
>()

private fun monthEntriesCached(
    context: android.content.Context,
    monthKey: String,
): List<com.tuxunopen.android.data.DownloadTrafficEntry> {
    val traffic = DownloadTrafficStore.list(context)
    if (monthEntriesSource !== traffic) {
        monthEntriesSource = traffic
        monthEntriesCache.clear()
    }
    val cached = monthEntriesCache[monthKey]
    if (cached != null) return cached
    val out = ArrayList<
        com.tuxunopen.android.data.DownloadTrafficEntry>()
    for (entry in traffic) {
        if (monthKeyOf(entry.timeMillis) == monthKey) {
            out.add(entry)
        }
    }
    monthEntriesCache[monthKey] = out
    return out
}

@Composable
fun MonthlyReportScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var note by rememberNullState<String>()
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
            "月报已存成文件。"
        } else {
            "保存失败，换个位置再试，或先复制文本。"
        }
    }
    // Last 12 months, newest first; sampling the current
    // month's storage snapshot is part of the data call.
    val reports = remember(state.apps) {
        MonthlyUsageReports.reports(context, months = 12)
    }
    var selectedKey by remember {
        mutableStateOf(reports.firstDirectOrNull()?.monthKey ?: "")
    }
    val report = reports.firstDirect { it.monthKey == selectedKey }
        ?: reports.firstDirect()
    val entries = remember(state.apps, report.monthKey) {
        // Perf (v10.16.0): file-local cache keyed by
        // the traffic list identity; month switches
        // and re-entries no longer re-filter the log.
        monthEntriesCached(context, report.monthKey)
    }
    // Slim (v5.7.0): the whole month's download detail
    // listed in full and buried the export card below;
    // default to first 15, reset on month change. The
    // export still covers the whole month.
    var showAllEntries by remember(selectedKey) {
        mutableStateOf(false)
    }
    val packages = remember(state.apps) {
        OfflinePackages.list(context, state.apps)
    }
    // Slim (v6.13.0): id index remembered; each list row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    // Slim (v6.8.0): the export text was rebuilt whole
    // on every recomposition, and the busiest-days
    // filter+sort plus its max re-ran inside the list
    // scope. Remember both on the report; wording and
    // order unchanged.
    val exportText = remember(report) {
        // Perf (v10.25.0): month switch back and
        // re-entry cache; same export text.
        monthExportCached(report)
    }
    val activeDays = remember(report) {
        monthActiveDaysCached(report) ?: run {
        // Perf (v6.60.0): filter + sortedByDescending +
        // take built three lists; copy once, drop empty
        // days and sort in place, trim to five. Same days.
        val days = ArrayList(report.byDay)
        days.removeAll { it.bytes <= 0L }
        days.sortByLongDescendingDirect { it.bytes }
        if (days.size > 5) days.clearRangeDirect(5, days.size)
        monthActiveDaysStore(report, days)
        days
        }
    }

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("存储与流量月报", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "month-picker") {
                Column {
                    Text(
                        "按月看下载流量和商店占用。" +
                            "打开这页会自动给本月留一份" +
                            "存储快照，以后回看才有数。",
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
                        for (item in reports) {
                            FilterChip(
                                colors = appFilterChipColors(),
                                selected =
                                    item.monthKey == report.monthKey,
                                onClick = {
                                    selectedKey = item.monthKey
                                    note = null
                                    Haptics.tick()
                                },
                                label = { Text(item.label) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        modifier = SharedSize16,
                                    )
                                }, elevation = appFilterChipElevation(), border = appFilterChipBorder(true, item.monthKey == report.monthKey),
                                shapes = appFilterChipShapes(),
                            )
                        }
                    }
                }
            }
            item(key = "month-summary") {
                Card(
                    modifier = SharedFillMaxWidth,
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                ) {
                    Column(modifier = SharedPadding18) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.DataUsage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                            Spacer(SharedWidth10)
                            Text(
                                report.label + "下载了 " +
                                    formatTrafficSize(
                                        report.trafficBytes,
                                    ),
                                style = MaterialTheme.typography
                                    .titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(SharedHeight6)
                        Text(
                            report.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        if (report.mobileBytes > 0L) {
                            Spacer(SharedHeight6)
                            Text(
                                "其中移动数据 " +
                                    formatTrafficSize(
                                        report.mobileBytes,
                                    ) +
                                    "，想省流量可以在设置里开" +
                                    "「仅 Wi-Fi 下载」。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                }
            }
            item(key = "month-trend") {
                ReportCard {
                    Text(
                        "近 12 个月流量趋势",
                        style = sharedTextStyle(0, FontWeight.Bold),
                    )
                    Spacer(SharedHeight4)
                    Text(
                        "点任意一个月看它的月报。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight10)
                    val maxBytes = reports
                        .maxOfDirectOrNull { it.trafficBytes } ?: 0L
                    // Perf (v6.66.0): reversed()
                    // copied the reports; walk the
                    // list backwards directly.
                    for (index in reports.size - 1 downTo 0) {
                        val item = reports[index]
                        Column(
                            modifier = SharedFillMaxWidth
                                .clickable(role = Role.Button) {
                                    selectedKey = item.monthKey
                                    note = null
                                    Haptics.tick()
                                }
                                .then(SharedPaddingV4),
                        ) {
                            ReportBar(
                                item.label +
                                    if (item.monthKey ==
                                        report.monthKey
                                    ) {
                                        "（正在看）"
                                    } else {
                                        ""
                                    },
                                item.trafficBytes,
                                maxBytes,
                            )
                        }
                    }
                }
            }
            if (report.trafficCount == 0) {
                item(key = "month-empty") {
                    EmptyState(
                        icon = Icons.Filled.Download,
                        title = "这个月还没下过东西",
                        subtitle = "换个有记录的月份看看，" +
                            "或者去首页下载一个 App 再回来。" +
                            "存储占用在下面照样能看。",
                    )
                }
            } else {
                item(key = "month-network") {
                    ReportCard {
                        Text(
                            "流量都走的什么网络",
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(SharedHeight10)
                        val maxBytes = report.byNetwork
                            .maxOfDirectOrNull { it.bytes } ?: 0L
                        for (bucket in report.byNetwork) {
                            ReportBar(
                                bucket.label +
                                    "（${bucket.count} 次）",
                                bucket.bytes,
                                maxBytes,
                            )
                            Spacer(SharedHeight10)
                        }
                        Text(
                            "有下载的日子 ${report.activeDays} 天，" +
                                "平均每次 " +
                                formatTrafficSize(
                                    report.averageTrafficBytes,
                                ) +
                                (report.largestDownload?.letDirect {
                                    "，最大的一次是 ${it.appName} " +
                                        formatTrafficSize(it.bytes)
                                } ?: "") + "。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(SharedHeight6)
                        Text(
                            DownloadTrafficStore.ESTIMATE_NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
                if (report.byApp.isNotEmptyDirect()) {
                    item(key = "month-top") {
                        ReportCard {
                            Text(
                                "这个月最费流量的 App",
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(SharedHeight10)
                            val maxBytes = report.byApp
                                .maxOfDirectOrNull { it.bytes } ?: 0L
                            for (bucket in report.byApp.takeCachedDirect(5)) {
                                ReportBar(
                                    bucket.label +
                                        "（${bucket.count} 次）",
                                    bucket.bytes,
                                    maxBytes,
                                )
                                Spacer(SharedHeight10)
                            }
                        }
                    }
                }
                if (activeDays.isNotEmptyDirect()) {
                    item(key = "month-days") {
                        ReportCard {
                            Text(
                                "下得最多的日子",
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(SharedHeight10)
                            val maxBytes = activeDays
                                .maxOfDirectOrNull { it.bytes } ?: 0L
                            for (bucket in activeDays) {
                                ReportBar(
                                    bucket.label +
                                        "（${bucket.count} 次）",
                                    bucket.bytes,
                                    maxBytes,
                                )
                                Spacer(SharedHeight10)
                            }
                        }
                    }
                }
            }
            item(key = "storage-now") {
                ReportCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Storage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(SharedWidth10)
                        Text(
                            when {
                                report.liveStorage != null ->
                                    "商店现在占 " +
                                        formatSize(
                                            report.liveStorage
                                                .totalBytes,
                                        )
                                report.storageSnapshot != null ->
                                    report.label + "商店占了 " +
                                        formatSize(
                                            report.storageSnapshot
                                                .totalBytes,
                                        )
                                else -> "这个月没留存储快照"
                            },
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(SharedHeight10)
                    val live = report.liveStorage
                    val snapshot = report.storageSnapshot
                    when {
                        live != null -> {
                            // Slim (v6.16.0): slices and
                            // their max rebuilt on every
                            // recomposition; remember both.
                            // Perf (v10.34.0): slices +
                            // max cached by the live
                            // usage identity; month
                            // switches back and
                            // re-entry reuse them.
                            // Same rows, same max.
                            val (slices, maxBytes) =
                                remember(live) {
                                    monthLiveSlicesCached(
                                        live,
                                    )
                                }
                            if (slices.isEmptyDirect()) {
                                Text(
                                    "现在几乎不占地方，" +
                                        "缓存和记录都是空的。",
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            } else {
                                for (slice in slices) {
                                    ReportBar(
                                        slice.label + " · " +
                                            slice.percentLabel,
                                        slice.bytes,
                                        maxBytes,
                                    )
                                    Spacer(SharedHeight10)
                                }
                            }
                            Text(
                                "一键能清 " +
                                    formatSize(live.cleanableBytes) +
                                    "；离线安装包 " +
                                    "${live.offlinePackageCount} 个" +
                                    "完整的、${live.partialCount} 个" +
                                    "未下完的。想清理去" +
                                    "「存储占用管理」，那里能分项删。",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        snapshot != null -> {
                            // Perf (v6.65.0): listOf +
                            // filter + maxOfOrNull walked
                            // the rows three times; keep
                            // the positive rows and the
                            // max in one pass.
                            // Perf (v10.34.0): rows +
                            // max cached by snapshot
                            // identity; this rebuilt
                            // uncached on every
                            // recomposition. Same
                            // rows, same max.
                            val (rows, maxBytes) =
                                monthSnapshotRowsCached(
                                    snapshot,
                                )
                            for ((label, bytes) in rows) {
                                ReportBar(label, bytes, maxBytes)
                                Spacer(SharedHeight10)
                            }
                            Text(
                                "这是 " +
                                    formatMonthDayTime(
                                        snapshot.recordedAtMillis,
                                    ) +
                                    " 采的样，是那个月最后一次" +
                                    "打开月报时的占用。",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                        else -> {
                            Text(
                                "那个月没打开过月报，没采到样，" +
                                    "占多少没法回看，不拿今天的数" +
                                    "冒充。从这个月起打开月报" +
                                    "就会自动留快照。",
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (report.isCurrentMonth && packages.isNotEmptyDirect()) {
                item(key = "storage-largest-title") {
                    SectionTitle("占地方的离线包")
                }
                // v6.27.0: file.name alone can repeat across
                // folders; absolutePath is the unique key (same
                // as the offline-packages page).
                items(
                    packages.takeCachedDirect(5),
                    key = { "pkg-" + it.file.absolutePath },
                    contentType = { "pkg" },
                ) { pkg ->
                    val app = pkg.appId?.letDirect { appById[it] }
                    ReportCard {
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(
                                    if (app != null) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    app?.name ?: pkg.appId
                                        ?: pkg.file.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    (pkg.version?.letDirect { "版本 $it" }
                                        ?: "版本未知") +
                                        if (pkg.isPartial) {
                                            " · 还没下完"
                                        } else {
                                            " · 可离线安装"
                                        },
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(SharedWidth12)
                            Text(
                                formatSize(pkg.sizeBytes),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (entries.isNotEmptyDirect()) {
                item(key = "month-detail-title") {
                    SectionTitle("这个月的下载明细")
                }
                val shownEntries = if (showAllEntries) {
                    entries
                } else {
                    entries.takeCachedDirect(15)
                }
                // v6.27.0: identical time+app+bytes rows (same
                // package re-downloaded / restored log) would
                // collide; index joins the key.
                itemsIndexed(
                    shownEntries,
                    key = { index, entry ->
                        "entry-" + entry.timeMillis + "-" +
                            entry.appId + "-" + entry.bytes +
                            "-" + index
                    },
                    contentType = { _, _ -> "entry" },
                ) { _, entry ->
                    val app = appById[entry.appId]
                    ReportCard {
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(
                                    if (app != null) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.appName.ifBlankDirect { entry.appId },
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    formatMonthDayTime(
                                        entry.timeMillis,
                                    ) +
                                        " · " + entry.networkKind.label +
                                        " · " +
                                        if (entry.ok) {
                                            "下载成功"
                                        } else {
                                            "没下完"
                                        } +
                                        if (entry.version.isNotBlankDirect()) {
                                            " · 版本 " + entry.version
                                        } else {
                                            ""
                                        },
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(SharedWidth12)
                            Text(
                                formatTrafficSize(entry.bytes),
                                style = MaterialTheme.typography
                                    .titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (entries.size > 15) {
                item(key = "month-detail-expand") {
                    TextButton(
                        colors = appTextButtonColors(),
                        onClick = {
                            showAllEntries = !showAllEntries
                            Haptics.tick()
                        },
                        shapes = appButtonShapes(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Text(
                            if (showAllEntries) {
                                "收起，只看前十五条"
                            } else {
                                "展开全部 " +
                                    entries.size + " 条"
                            },
                        )
                    }
                }
            }
            item(key = "month-export") {
                ReportCard {
                    Text(
                        "导出这份月报",
                        style = sharedTextStyle(0, FontWeight.Bold),
                    )
                    Spacer(SharedHeight4)
                    Text(
                        "把 " + report.label +
                            " 的流量和存储占用发给朋友、" +
                            "复制成文本，或存成文件。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight12)
                    Row(
                        modifier = SharedFillMaxWidth,
                        horizontalArrangement =
                            PageSpacedBy10,
                    ) {
                        Button(
                            colors = appButtonColors(),
                            onClick = {
                                context.safeStartActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND)
                                            .applyDirect {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_SUBJECT,
                                                    "存储与流量月报 · " +
                                                        report.label,
                                                )
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    exportText,
                                                )
                                            },
                                        "分享月报",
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
                                        clipboard, exportText,
                                    )
                                ) {
                                    "月报已复制，" +
                                        "粘贴到聊天或笔记里就行。"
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
                        horizontalArrangement =
                            PageSpacedBy10,
                    ) {
                        OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = {
                                pendingSave = exportText
                                saveLauncher.launch(
                                    "月报-" + report.monthKey + ".txt",
                                )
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
                            Text("存文本")
                        }
                        OutlinedButton(
                            colors = appOutlinedButtonColors(),
                            onClick = {
                                pendingSave =
                                    MonthlyUsageReports
                                        .exportJson(report)
                                saveLauncher.launch(
                                    "月报-" + report.monthKey + ".json",
                                )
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
    }
}

/**
 * Home-screen widget page (v1.8.0): live preview of exactly
 * what the widget renders (the stored WidgetSnapshot), a real
 * rebuild+refresh, pin-to-home where the launcher supports it,
 * and tappable update/recommendation rows. The widget itself
 * (StoreWidgetProvider + res) is integrated by the main
 * controller; this page only reads/drives the same snapshot.
 */
@Composable
fun WidgetScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tick by rememberZeroIntState()
    var note by rememberNullState<String>()
    var refreshing by rememberFalseState()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val snapshot = remember(state.apps, tick) {
        WidgetSnapshotStore.load(context)
            ?: WidgetSnapshot.empty()
    }
    // Slim (v6.13.0): id index remembered; each list row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsById()
    val placedCount = remember(tick) {
        try {
            android.appwidget.AppWidgetManager
                .getInstance(context)
                .getAppWidgetIds(
                    android.content.ComponentName(
                        context,
                        com.tuxunopen.android
                            .StoreWidgetProvider::class.java,
                    ),
                ).size
        } catch (_: Exception) {
            0
        }
    }
    val pinSupported = remember {
        try {
            android.appwidget.AppWidgetManager
                .getInstance(context)
                .isRequestPinAppWidgetSupported
        } catch (_: Exception) {
            false
        }
    }

    Column(modifier = SharedFillMaxSize) {
        SubTopBar("桌面小部件", onBack)
        ScrollbarLazyColumn(
            modifier = SharedFillMaxSize,
            contentPadding = PageContentPadding,
            verticalArrangement = PageSpacedBy10,
        ) {
            item(key = "widget-preview") {
                Column {
                    Text(
                        "把更新数和推荐放到桌面上，" +
                            "不用打开商店就知道有没有新版。" +
                            "下面是小部件现在显示的样子。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(SharedHeight12)
                    Card(
                        modifier = SharedFillMaxWidth,
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = appCardColors(MaterialTheme.colorScheme.primaryContainer), elevation = appCardElevation(),
                    ) {
                        Column(
                            modifier = SharedPadding20,
                        ) {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Filled.Widgets,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                                Spacer(SharedWidth10)
                                Text(
                                    snapshot.headline,
                                    style = MaterialTheme.typography
                                        .headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme
                                        .onPrimaryContainer,
                                )
                            }
                            Spacer(SharedHeight4)
                            Text(
                                snapshot.subHeadline,
                                style = MaterialTheme.typography
                                    .bodyLarge,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                            // Perf (v6.65.0): take + map
                            // copied the preview lines;
                            // build capped lines directly.
                            val lines = run {
                                val out = ArrayList<String>(3)
                                if (snapshot.updates
                                        .isNotEmptyDirect()
                                ) {
                                    for (item in
                                        snapshot.updates) {
                                        if (out.size >= 3) break
                                        out.add(
                                            "↑ " + item.name +
                                                "  " +
                                                item.subLabel,
                                        )
                                    }
                                } else {
                                    for (item in snapshot
                                        .recommendations) {
                                        if (out.size >= 3) break
                                        out.add(
                                            "★ " + item.name +
                                                "  " +
                                                item.subLabel,
                                        )
                                    }
                                }
                                out
                            }
                            Spacer(SharedHeight10)
                            Text(
                                if (lines.isEmptyDirect()) {
                                    "打开 TuxunOpen 看看开源应用"
                                } else {
                                    lines.joinDirect("\n")
                                },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                            Spacer(SharedHeight10)
                            Text(
                                if (snapshot.catalogCount > 0) {
                                    "更新于 " +
                                        formatDateTime(
                                            snapshot
                                                .generatedAtMillis,
                                        ) +
                                        if (snapshot.isStale()) {
                                            "（有点旧，点下面刷新）"
                                        } else {
                                            ""
                                        }
                                } else {
                                    "还没生成过，点下面刷新生成。"
                                },
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                    }
                    Spacer(SharedHeight10)
                    Text(
                        when {
                            placedCount > 0 ->
                                "桌面上已经放了 $placedCount 个" +
                                    "这个小部件。"
                            pinSupported ->
                                "桌面上还没放。点「添加到桌面」" +
                                    "就能放一个。"
                            else ->
                                "桌面上还没放。这个启动器不支持" +
                                    "一键添加：长按桌面空白处，" +
                                    "选「小部件」，找到 TuxunOpen " +
                                    "拖出来就行。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            item(key = "widget-actions") {
                Row(
                    modifier = SharedFillMaxWidth,
                    horizontalArrangement =
                        PageSpacedBy10,
                ) {
                    Button(
                        colors = appButtonColors(),
                        onClick = {
                            if (refreshing) {
                                return@Button
                            }
                            refreshing = true
                            note = null
                            scope.launch {
                                try {
                                    kotlinx.coroutines.withContext(
                                        kotlinx.coroutines
                                            .Dispatchers.IO,
                                    ) {
                                        com.tuxunopen.android
                                            .StoreWidgetProvider
                                            .rebuildAndRefresh(context)
                                    }
                                    note = "小部件已刷新，" +
                                        "桌面上显示的就是最新数。"
                                } catch (e: Exception) {
                                    note = "刷新没成功：" +
                                        (e.message ?: "再试一次。")
                                } finally {
                                    refreshing = false
                                    tick++
                                }
                            }
                        },
                        enabled = !refreshing,
                        shapes = appButtonShapes(),
                        modifier = Modifier.weight(1f), elevation = appButtonElevation(),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = SharedSize18,
                        )
                        Spacer(SharedWidth6)
                        Text(
                            if (refreshing) {
                                "刷新中…"
                            } else {
                                "立即刷新"
                            },
                        )
                    }
                    OutlinedButton(
                        colors = appOutlinedButtonColors(),
                        onClick = {
                            val ok = try {
                                android.appwidget
                                    .AppWidgetManager
                                    .getInstance(context)
                                    .requestPinAppWidget(
                                        android.content
                                            .ComponentName(
                                                context,
                                                com.tuxunopen
                                                    .android
                                                    .StoreWidgetProvider
                                                    ::class.java,
                                            ),
                                        null,
                                        null,
                                    )
                            } catch (_: Exception) {
                                false
                            }
                            note = if (ok) {
                                "已请启动器添加，" +
                                    "按它弹的确认放好就行。"
                            } else {
                                "这个启动器不支持一键添加：" +
                                    "长按桌面空白处，选「小部件」，" +
                                    "找到 TuxunOpen 拖出来。"
                            }
                            tick++
                        },
                        enabled = pinSupported,
                        shapes = appButtonShapes(),
                        modifier = Modifier.weight(1f), border = appOutlinedButtonBorder(pinSupported),
                        contentPadding = SharedButtonContentPadding,
                    ) {
                        Icon(
                            Icons.Filled.Widgets,
                            contentDescription = null,
                            modifier = SharedSize18,
                        )
                        Spacer(SharedWidth6)
                        Text("添加到桌面")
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
            if (snapshot.updates.isNotEmptyDirect()) {
                item(key = "widget-updates-title") {
                    SectionTitle("小部件里的待更新")
                }
                itemsIndexed(
                    snapshot.updates,
                    key = { index, item ->
                        "wu-" + item.appId + "-" + index
                    },
                    contentType = { _, _ -> "report" },
                ) { _, item ->
                    val app = appById[item.appId]
                    ReportCard {
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(
                                    if (app != null) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme
                                    .primary,
                            )
                            Spacer(SharedWidth12)
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    item.subLabel +
                                        if (item.subscribed) {
                                            " · 已订阅提醒"
                                        } else {
                                            ""
                                        },
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                            }
                            Spacer(SharedWidth12)
                            Text(
                                formatSize(item.apkSize),
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (snapshot.recommendations.isNotEmptyDirect()) {
                item(key = "widget-rec-title") {
                    SectionTitle("小部件里的推荐")
                }
                itemsIndexed(
                    snapshot.recommendations,
                    key = { index, item ->
                        "wr-" + item.appId + "-" + index
                    },
                    contentType = { _, _ -> "report" },
                ) { _, item ->
                    val app = appById[item.appId]
                    ReportCard {
                        Row(
                            modifier = SharedFillMaxWidth
                                .then(
                                    if (app != null) {
                                        Modifier.clickable(
                                            role = Role.Button,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                            verticalAlignment =
                                Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    item.intro,
                                    style = MaterialTheme.typography
                                        .bodyMedium,
                                    color = MaterialTheme.colorScheme
                                        .onSurfaceVariant,
                                )
                                Text(
                                    item.subLabel + " · " +
                                        item.reason,
                                    style = MaterialTheme.typography
                                        .bodySmall,
                                    color = MaterialTheme.colorScheme
                                        .primary,
                                )
                            }
                        }
                    }
                }
            }
            if (snapshot.updates.isEmptyDirect() &&
                snapshot.recommendations.isEmptyDirect()
            ) {
                item(key = "widget-empty") {
                    EmptyState(
                        icon = Icons.Filled.Widgets,
                        title = "暂时没什么可放桌面的",
                        subtitle = "目录加载好、收藏几个 App " +
                            "之后，这里会有更新数和推荐。" +
                            "点上面「立即刷新」再看看。",
                    )
                }
            }
            item(key = "widget-foot") {
                Spacer(SharedHeight24)
            }
        }
    }
}

// Perf (v10.25.0): caches for the monthly
// report page, keyed by the report identity
// (switching months away and back reuses
// them). Same text, same busiest days.
// UI-thread callers only (composition).
private var monthExportSource: Any? = null
private var monthExportCache: String? = null
private var monthDaysSource: Any? = null
private var monthDaysCache:
    List<com.tuxunopen.android.data.TrafficBucket>? =
    null

private fun monthExportCached(report: Any): String {
    val cached = monthExportCache
    if (cached != null &&
        monthExportSource === report
    ) {
        return cached
    }
    val built = MonthlyUsageReports.exportText(
        report as
            com.tuxunopen.android.data.MonthlyUsageReport,
    )
    monthExportSource = report
    monthExportCache = built
    return built
}

private fun monthActiveDaysCached(
    report: Any,
): List<com.tuxunopen.android.data.TrafficBucket>? {
    val cached = monthDaysCache
    return if (cached != null &&
        monthDaysSource === report
    ) {
        cached
    } else {
        null
    }
}

private fun monthActiveDaysStore(
    report: Any,
    built: List<com.tuxunopen.android.data.TrafficBucket>,
) {
    monthDaysSource = report
    monthDaysCache = built
}

// Perf (v10.34.0): re-entry caches for the
// monthly report's live-storage slices and
// snapshot rows, each with its max, keyed by
// source identity. Same rows, same order, same
// max. UI-thread callers only (composition).
private var monthLiveSource:
    com.tuxunopen.android.data.StorageUsage? = null
private var monthLiveCache: Pair<
    List<com.tuxunopen.android.data.StorageSlice>,
    Long,
    >? = null

private fun monthLiveSlicesCached(
    live: com.tuxunopen.android.data.StorageUsage,
): Pair<
    List<com.tuxunopen.android.data.StorageSlice>,
    Long,
    > {
    val cached = monthLiveCache
    if (cached != null && monthLiveSource === live) {
        return cached
    }
    // Keep + max in one pass, exactly as before.
    val kept = ArrayList<
        com.tuxunopen.android.data.StorageSlice>(8)
    var maxBytes = 0L
    for (slice in storageSlices(live)) {
        if (slice.bytes > 0L) {
            kept.add(slice)
            if (slice.bytes > maxBytes) {
                maxBytes = slice.bytes
            }
        }
    }
    val built = kept to maxBytes
    monthLiveSource = live
    monthLiveCache = built
    return built
}

private var monthSnapshotSource:
    com.tuxunopen.android.data
        .MonthlyStorageSnapshot? = null
private var monthSnapshotCache:
    Pair<List<Pair<String, Long>>, Long>? = null

private fun monthSnapshotRowsCached(
    snapshot: com.tuxunopen.android.data
        .MonthlyStorageSnapshot,
): Pair<List<Pair<String, Long>>, Long> {
    val cached = monthSnapshotCache
    if (cached != null &&
        monthSnapshotSource === snapshot
    ) {
        return cached
    }
    // Positive rows + max in one pass, as before.
    val rows = ArrayList<Pair<String, Long>>(5)
    var maxBytes = 0L
    for (row in arrayOfDirect(
        "缓存" to snapshot.cacheBytes,
        "离线安装包" to snapshot.offlineBytes,
        "目录缓存" to snapshot.catalogCacheBytes,
        "记录" to snapshot.recordsBytes,
        "日志" to snapshot.logBytes,
    )) {
        if (row.second > 0L) {
            rows.add(row)
            if (row.second > maxBytes) {
                maxBytes = row.second
            }
        }
    }
    val built = rows to maxBytes
    monthSnapshotSource = snapshot
    monthSnapshotCache = built
    return built
}
