@file:OptIn(
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.tuxunopen.android.ui

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.DownloadTrafficEntry
import com.tuxunopen.android.data.DownloadTrafficStore
import com.tuxunopen.android.data.OfflinePackages
import com.tuxunopen.android.data.StorageManager
import com.tuxunopen.android.data.TrafficNetworkKind
import com.tuxunopen.android.data.formatSize
import com.tuxunopen.android.data.formatTrafficSize
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Storage & traffic monthly report (v1.8.0).
 *
 * Traffic numbers come from the real persisted download log
 * ([DownloadTrafficStore.list]) grouped by calendar month;
 * storage numbers are the live itemized usage
 * ([StorageManager.usage]) plus the real offline-package files.
 * Nothing is estimated beyond the per-network split, and that
 * caveat is shown verbatim from the data layer.
 */

private fun monthKey(timeMillis: Long): String =
    SimpleDateFormat("yyyy-MM", Locale.US).format(Date(timeMillis))

private fun monthLabel(key: String): String {
    val parts = key.split("-")
    if (parts.size != 2) return key
    return "${parts[0]} 年 ${parts[1].trimStart('0')} 月"
}

private fun previousMonthKey(key: String): String {
    val parts = key.split("-")
    if (parts.size != 2) return key
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: 1970)
    cal.set(Calendar.MONTH, (parts[1].toIntOrNull() ?: 1) - 1)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, -1)
    return monthKey(cal.timeInMillis)
}

private data class MonthSummary(
    val key: String,
    val entries: List<DownloadTrafficEntry>,
) {
    val totalBytes: Long get() = entries.sumOf { it.bytes }
    val successCount: Int get() = entries.count { it.ok }
    val failedBytes: Long
        get() = entries.filter { !it.ok }.sumOf { it.bytes }
    val mobileBytes: Long
        get() = entries
            .filter { it.networkKind == TrafficNetworkKind.MOBILE }
            .sumOf { it.bytes }
    val wifiBytes: Long
        get() = entries
            .filter { it.networkKind == TrafficNetworkKind.WIFI }
            .sumOf { it.bytes }
}

@Composable
private fun ReportBar(label: String, bytes: Long, maxBytes: Long) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(12.dp))
            Text(
                formatTrafficSize(bytes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = {
                if (maxBytes <= 0L) {
                    0f
                } else {
                    (bytes.toFloat() / maxBytes.toFloat())
                        .coerceIn(0f, 1f)
                }
            },
            modifier = Modifier.fillMaxWidth()
                .height(6.dp)
                .clip(MaterialTheme.shapes.extraSmall),
        )
    }
}

@Composable
private fun ReportCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme
                .surfaceContainerLow,
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) { content() }
    }
}

@Composable
fun MonthlyReportScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var note by remember { mutableStateOf<String?>(null) }
    val entries = remember(state.apps) {
        DownloadTrafficStore.list(context)
    }
    val currentKey = monthKey(System.currentTimeMillis())
    val months = remember(entries) {
        (entries.map { monthKey(it.timeMillis) } + currentKey)
            .distinct().sortedDescending()
    }
    var selected by remember { mutableStateOf(currentKey) }
    if (selected !in months) selected = currentKey
    val summary = MonthSummary(
        selected,
        entries.filter { monthKey(it.timeMillis) == selected },
    )
    val prevKey = previousMonthKey(selected)
    val prevBytes = entries
        .filter { monthKey(it.timeMillis) == prevKey }
        .sumOf { it.bytes }
    val usage = remember(state.apps) { StorageManager.usage(context) }
    val packages = remember(state.apps) {
        OfflinePackages.list(context, state.apps)
    }
    val byNetwork = TrafficNetworkKind.entries.map { kind ->
        kind to summary.entries
            .filter { it.networkKind == kind }
            .sumOf { it.bytes }
    }.filter { it.second > 0L }.sortedByDescending { it.second }
    val topApps = summary.entries
        .groupBy { it.appName.ifBlank { it.appId } }
        .map { (name, group) ->
            Triple(name, group.sumOf { it.bytes }, group.size)
        }
        .sortedByDescending { it.second }
        .take(5)
    val storageRows = listOf(
        "离线安装包（含未下完的）" to usage.offlineBytes,
        "图标和其他缓存" to usage.cacheBytes,
        "目录缓存" to usage.catalogCacheBytes,
        "记录（设置、收藏、历史等）" to usage.recordsBytes,
        "日志" to usage.logBytes,
    ).filter { it.second > 0L }
    val reportText = buildString {
        appendLine("TuxunOpen 存储与流量月报 · ${monthLabel(selected)}")
        appendLine(
            "本月下载 ${summary.entries.size} 次，共 " +
                formatTrafficSize(summary.totalBytes) +
                "（成功 ${summary.successCount} 次）。",
        )
        appendLine(
            "其中 Wi-Fi " + formatTrafficSize(summary.wifiBytes) +
                "，移动数据 " +
                formatTrafficSize(summary.mobileBytes) + "。",
        )
        if (topApps.isNotEmpty()) {
            appendLine("最费流量的 App：")
            for ((name, bytes, count) in topApps) {
                appendLine(
                    "· $name：" + formatTrafficSize(bytes) +
                        "（$count 次）",
                )
            }
        }
        appendLine(
            "商店现在共占 " + formatSize(usage.totalBytes) +
                "，其中离线安装包 " +
                formatSize(usage.offlineBytes) +
                "（${usage.offlinePackageCount} 个完整的、" +
                "${usage.partialCount} 个未下完的）。",
        )
        appendLine(DownloadTrafficStore.ESTIMATE_NOTICE)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("存储与流量月报", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = 16.dp,
                vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "month-picker") {
                Column {
                    Text(
                        "按月看下载流量，再看商店现在占多少存储。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp),
                    ) {
                        for (key in months) {
                            FilterChip(
                                selected = key == selected,
                                onClick = {
                                    selected = key
                                    note = null
                                    Haptics.tick()
                                },
                                label = { Text(monthLabel(key)) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Filled.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }
            item(key = "month-summary") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme
                            .primaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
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
                            Spacer(Modifier.width(10.dp))
                            Text(
                                monthLabel(selected) + "下载了 " +
                                    formatTrafficSize(
                                        summary.totalBytes,
                                    ),
                                style = MaterialTheme.typography
                                    .titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme
                                    .onPrimaryContainer,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (summary.entries.isEmpty()) {
                                "这个月还没有下载记录。" +
                                    "在商店里下完一个 App，" +
                                    "这里就会有统计。"
                            } else {
                                "共 ${summary.entries.size} 次，" +
                                    "成功 ${summary.successCount} 次" +
                                    if (summary.failedBytes > 0L) {
                                        "，失败的传输占了 " +
                                            formatTrafficSize(
                                                summary.failedBytes,
                                            )
                                    } else {
                                        ""
                                    } + "。" +
                                    when {
                                        prevBytes <= 0L ->
                                            "上个月没有记录，没法比。"
                                        summary.totalBytes > prevBytes ->
                                            "比上个月多 " +
                                                formatTrafficSize(
                                                    summary.totalBytes -
                                                        prevBytes,
                                                ) + "。"
                                        summary.totalBytes < prevBytes ->
                                            "比上个月少 " +
                                                formatTrafficSize(
                                                    prevBytes -
                                                        summary.totalBytes,
                                                ) + "。"
                                        else -> "和上个月一样多。"
                                    }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onPrimaryContainer,
                        )
                        if (summary.mobileBytes > 0L) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "其中移动数据 " +
                                    formatTrafficSize(
                                        summary.mobileBytes,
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
            if (summary.entries.isEmpty()) {
                item(key = "month-empty") {
                    EmptyState(
                        icon = Icons.Filled.Download,
                        title = "这个月还没下过东西",
                        subtitle = "换个有记录的月份看看，" +
                            "或者去首页下载一个 App 再回来。",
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
                        Spacer(Modifier.height(10.dp))
                        val maxBytes =
                            byNetwork.maxOfOrNull { it.second } ?: 0L
                        for ((kind, bytes) in byNetwork) {
                            ReportBar(kind.label, bytes, maxBytes)
                            Spacer(Modifier.height(10.dp))
                        }
                        Text(
                            DownloadTrafficStore.ESTIMATE_NOTICE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
                item(key = "month-top") {
                    ReportCard {
                        Text(
                            "这个月最费流量的 App",
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(10.dp))
                        val maxBytes =
                            topApps.maxOfOrNull { it.second } ?: 0L
                        for ((name, bytes, count) in topApps) {
                            ReportBar(
                                "$name（$count 次）",
                                bytes,
                                maxBytes,
                            )
                            Spacer(Modifier.height(10.dp))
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
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "商店现在占 " +
                                formatSize(usage.totalBytes),
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    if (storageRows.isEmpty()) {
                        Text(
                            "现在几乎不占地方，缓存和记录都是空的。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else {
                        val maxBytes =
                            storageRows.maxOfOrNull { it.second } ?: 0L
                        for ((label, bytes) in storageRows) {
                            ReportBar(label, bytes, maxBytes)
                            Spacer(Modifier.height(10.dp))
                        }
                    }
                    Text(
                        "离线安装包 ${usage.offlinePackageCount} 个完整的、" +
                            "${usage.partialCount} 个未下完的；" +
                            "下载记录 ${usage.downloadRecordCount} 条。" +
                            "想清理去「存储占用管理」，" +
                            "那里能分项删。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            if (packages.isNotEmpty()) {
                item(key = "storage-largest-title") {
                    SectionTitle("占地方的离线包")
                }
                items(
                    packages.take(5),
                    key = { "pkg-" + it.file.name },
                ) { pkg ->
                    val app = state.apps.firstOrNull {
                        it.id == pkg.appId
                    }
                    ReportCard {
                        Row(
                            modifier = Modifier.fillMaxWidth()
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
                                    (pkg.version?.let { "版本 $it" }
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
                            Spacer(Modifier.width(12.dp))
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
            if (summary.entries.isNotEmpty()) {
                item(key = "month-detail-title") {
                    SectionTitle("这个月的下载明细")
                }
                items(
                    summary.entries,
                    key = {
                        "entry-" + it.timeMillis + "-" + it.appId +
                            "-" + it.bytes
                    },
                ) { entry ->
                    val app = state.apps.firstOrNull {
                        it.id == entry.appId
                    }
                    ReportCard {
                        Row(
                            modifier = Modifier.fillMaxWidth()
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
                                    entry.appName.ifBlank { entry.appId },
                                    style = MaterialTheme.typography
                                        .titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    SimpleDateFormat(
                                        "M月d日 HH:mm",
                                        Locale.CHINA,
                                    ).format(Date(entry.timeMillis)) +
                                        " · " + entry.networkKind.label +
                                        " · " +
                                        if (entry.ok) {
                                            "下载成功"
                                        } else {
                                            "没下完"
                                        } +
                                        if (entry.version.isNotBlank()) {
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
                            Spacer(Modifier.width(12.dp))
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
            item(key = "month-export") {
                ReportCard {
                    Text(
                        "导出这份月报",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "把 " + monthLabel(selected) +
                            " 的流量和现在的存储占用" +
                            "发给朋友或复制成文本。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                context.startActivity(
                                    Intent.createChooser(
                                        Intent(Intent.ACTION_SEND)
                                            .apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_SUBJECT,
                                                    "存储与流量月报 · " +
                                                        monthLabel(
                                                            selected,
                                                        ),
                                                )
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    reportText,
                                                )
                                            },
                                        "分享月报",
                                    ),
                                )
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("分享月报")
                        }
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(
                                    AnnotatedString(reportText),
                                )
                                note = "月报已复制，" +
                                    "粘贴到聊天或笔记里就行。"
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("复制月报")
                        }
                    }
                    if (note != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            note.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item(key = "month-foot") {
                Text(
                    "流量只统计这个商店里的下载字节，" +
                        "其他 App 用的不算。存储占用是此刻" +
                        "的真实文件大小，不是这个月的平均值。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------
// 桌面小部件 (v1.8.0): preview of the exact snapshot the widget
// renders, manual rebuild, and pin-to-home when the launcher
// supports it. The widget itself is StoreWidgetProvider +
// RemoteViews; this page never fakes a placed widget.
// ---------------------------------------------------------------------

@Composable
fun WidgetScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var snapshot by remember {
        mutableStateOf(
            com.tuxunopen.android.data.WidgetSnapshotStore
                .load(context),
        )
    }
    var note by remember { mutableStateOf<String?>(null) }
    val manager = remember {
        android.appwidget.AppWidgetManager.getInstance(context)
    }
    val provider = remember {
        android.content.ComponentName(
            context,
            com.tuxunopen.android.StoreWidgetProvider::class.java,
        )
    }
    var placedCount by remember {
        mutableStateOf(manager.getAppWidgetIds(provider).size)
    }
    val pinSupported = manager.isRequestPinAppWidgetSupported

    fun rebuild() {
        val fresh = com.tuxunopen.android.data.WidgetDataProvider
            .refreshAndStore(context)
        snapshot = fresh
        com.tuxunopen.android.StoreWidgetProvider
            .refreshAll(context)
        placedCount = manager.getAppWidgetIds(provider).size
        note = "小部件数据已刷新：" + fresh.headline + "。"
        Haptics.doubleClick()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SubTopBar("桌面小部件", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = 16.dp, vertical = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "widget-head") {
                ReportCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "更新与推荐小部件",
                                style = MaterialTheme.typography
                                    .titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                if (placedCount > 0) {
                                    "桌面上已经放了 $placedCount 个"
                                } else {
                                    "桌面上还没放"
                                },
                                style = MaterialTheme.typography
                                    .bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "小部件显示几个应用有新版、前几个待更新，" +
                            "没有更新时显示为你推荐。点它进更新页，" +
                            "点推荐行进推荐页，点刷新立刻重算。" +
                            "数据只读本地目录，不联网、不花流量。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            item(key = "widget-preview") {
                ReportCard {
                    Text(
                        "现在会显示成这样",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(10.dp))
                    val snap = snapshot
                    if (snap == null) {
                        Text(
                            "还没生成过数据，点下面「立即刷新」" +
                                "生成一次，小部件就有内容了。",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    } else {
                        Text(
                            snap.headline,
                            style = MaterialTheme.typography
                                .headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            snap.subHeadline,
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (snap.updates.isNotEmpty()) {
                            snap.updates.take(5).forEach { item ->
                                val app = state.apps.firstOrNull {
                                    it.id == item.appId
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            role = Role.Button,
                                            enabled = app != null,
                                        ) {
                                            if (app != null) {
                                                onApp(app)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f),
                                    ) {
                                        Text(
                                            item.name,
                                            style = MaterialTheme
                                                .typography
                                                .titleSmall,
                                        )
                                        Text(
                                            item.subLabel,
                                            style = MaterialTheme
                                                .typography
                                                .bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                    if (item.subscribed) {
                                        Text(
                                            "盯着它",
                                            style = MaterialTheme
                                                .typography
                                                .bodySmall,
                                            color = MaterialTheme
                                                .colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        } else if (
                            snap.recommendations.isNotEmpty()
                        ) {
                            snap.recommendations.forEach { item ->
                                val app = state.apps.firstOrNull {
                                    it.id == item.appId
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            role = Role.Button,
                                            enabled = app != null,
                                        ) {
                                            if (app != null) {
                                                onApp(app)
                                            }
                                        }
                                        .padding(vertical = 6.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f),
                                    ) {
                                        Text(
                                            item.name,
                                            style = MaterialTheme
                                                .typography
                                                .titleSmall,
                                        )
                                        Text(
                                            item.reason + " · " +
                                                item.subLabel,
                                            style = MaterialTheme
                                                .typography
                                                .bodySmall,
                                            color = MaterialTheme
                                                .colorScheme
                                                .onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "数据生成于 " +
                                com.tuxunopen.android.data
                                    .formatDateTime(
                                        snap.generatedAtMillis,
                                    ) +
                                if (snap.isStale()) {
                                    "，有点旧，刷新一下更准。"
                                } else {
                                    "。"
                                } +
                                "目录共 ${snap.catalogCount} 个应用，" +
                                "已装 ${snap.installedCount} 个" +
                                if (snap.ignoredUpdateCount > 0) {
                                    "，忽略了 " +
                                        "${snap.ignoredUpdateCount} " +
                                        "个更新（不算进数字）"
                                } else {
                                    ""
                                } +
                                if (snap.externalUpdateCount > 0) {
                                    "，官方外链有 " +
                                        "${snap.externalUpdateCount} " +
                                        "个新版（去官方页更新）"
                                } else {
                                    ""
                                } + "。",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                        )
                    }
                }
            }
            item(key = "widget-actions") {
                ReportCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { rebuild() },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("立即刷新")
                        }
                        OutlinedButton(
                            onClick = {
                                if (pinSupported) {
                                    val ok = manager
                                        .requestPinAppWidget(
                                            provider, null, null,
                                        )
                                    note = if (ok) {
                                        "已请桌面添加，看看桌面" +
                                            "有没有弹出确认。"
                                    } else {
                                        "桌面没接受这次添加，" +
                                            "长按桌面空白处，" +
                                            "在小部件里找 TuxunOpen。"
                                    }
                                } else {
                                    note = "这个桌面不支持一键添加。" +
                                        "长按桌面空白处 → 小部件 → " +
                                        "找 TuxunOpen 的" +
                                        "「更新与推荐」拖出来。"
                                }
                                Haptics.tick()
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("添加到桌面")
                        }
                    }
                    if (note != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            note.orEmpty(),
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .primary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "目录刷新、装完应用回来、收藏变化后，" +
                            "小部件会自动重算；系统也会每 6 小时" +
                            "让它刷新一次。数字旧了会写明生成" +
                            "时间，不装新。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                    )
                }
            }
            item(key = "widget-foot") {
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
