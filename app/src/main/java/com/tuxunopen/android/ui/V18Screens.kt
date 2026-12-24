@file:OptIn(
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)

package com.tuxunopen.android.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import com.tuxunopen.android.data.DownloadTrafficEntry
import com.tuxunopen.android.data.MonthlyUsageReport
import com.tuxunopen.android.data.StorageSlice
import com.tuxunopen.android.data.StorageUsage
import com.tuxunopen.android.data.TrafficBucket
import java.io.OutputStreamWriter

import com.tuxunopen.android.data.storageSlicesEntry

import com.tuxunopen.android.data.exportTextMonthlyUsageReportsEntry
import com.tuxunopen.android.data.listDownloadTrafficStoreEntry
import com.tuxunopen.android.data.loadWidgetSnapshotStoreEntry
import com.tuxunopen.android.data.reportsMonthlyUsageReportsEntry

import com.tuxunopen.android.data.monthKeyOfEntry

import com.tuxunopen.android.data.formatTrafficSizeEntry
import com.tuxunopen.android.data.monthlyTopAppSubtitleText
import com.tuxunopen.android.data.widgetPreviewLineText
import com.tuxunopen.android.data.widgetPreviewHintText
import com.tuxunopen.android.data.widgetExcludedUpdatesText
import com.tuxunopen.android.data.widgetRefreshDoneText
import com.tuxunopen.android.data.widgetRefreshFailedText
import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.tileAddManualText
import com.tuxunopen.android.data.tileAddResultText
import com.tuxunopen.android.data.monthlyLargestDownloadText
import com.tuxunopen.android.data.monthlyComparePrevText
import com.tuxunopen.android.data.monthlyOutcomeText
import com.tuxunopen.android.data.monthlyTopTitleText
import com.tuxunopen.android.data.monthlyDaysTitleText
import com.tuxunopen.android.data.monthlyDaysRestText
import com.tuxunopen.android.data.monthlyPackagesTitleText
import com.tuxunopen.android.data.monthlyPackagesSummaryText
import com.tuxunopen.android.data.monthlyPackagesRestText
import com.tuxunopen.android.data.monthlyPackagesExpandText
import com.tuxunopen.android.data.trafficRestText
import com.tuxunopen.android.data.getOrNullEntry
import com.tuxunopen.android.data.indexOfEntry
import com.tuxunopen.android.data.formatDateTimeEntry
import com.tuxunopen.android.data.formatSizeEntry
import com.tuxunopen.android.data.messageEntry
import com.tuxunopen.android.data.writeEntry

import com.tuxunopen.android.data.arrayListEntry

import com.tuxunopen.android.data.secondEntry
import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedUtf8
import com.tuxunopen.android.data.SharedIntentExtraText
import com.tuxunopen.android.data.SharedIntentExtraSubject
import com.tuxunopen.android.data.createChooserEntry
import com.tuxunopen.android.data.absolutePathEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.clearEntry
import com.tuxunopen.android.data.toFloatEntry

import com.tuxunopen.android.data.mutableStateEntry
import com.tuxunopen.android.data.launchEntry
import com.tuxunopen.android.data.withIoEntry

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.firstEntry
import com.tuxunopen.android.data.DownloadTrafficStore
import com.tuxunopen.android.data.MonthlyUsageReports
import com.tuxunopen.android.data.OfflinePackages
import com.tuxunopen.android.data.WidgetSnapshot
import com.tuxunopen.android.data.WidgetSnapshotStore
import com.tuxunopen.android.data.formatMonthDayTime
import kotlinx.coroutines.launch
import com.tuxunopen.android.data.takeCachedEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.maxOfDirectOrNull
import com.tuxunopen.android.data.firstDirectOrNull
import com.tuxunopen.android.data.sortByLongDescendingEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.ifBlankDirect
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.orEmptyEntry
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.clearRangeEntry
import com.tuxunopen.android.data.arrayOfDirect
import com.tuxunopen.android.data.runEntry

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
    AppColumnFillMaxWidth {
        AppCenterRowEntry(
            modifier = SharedFillMaxWidth,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            AppBodyTextEntry(
                label,
                modifier = sharedWeightEntry(1f)
            )
            SpacerW12Entry()
            AppBodySemiBoldTextEntry(
                formatTrafficSizeEntry(bytes)
            )
        }
        SpacerH4Entry()
        AppLinearProgressEntry(
            progress = {
                if (maxBytes <= 0L) {
                    0f
                } else {
                    (bytes.toFloatEntry() / maxBytes.toFloatEntry())
                        .coerceInEntry(0f, 1f)
                }
            },
            modifier = sharedThenClipEntry(SharedFillMaxWidthHeight6, appExtraSmallShapeEntry())
        )
    }
}

@Composable
private fun ReportCard(content: @Composable () -> Unit) {
    AppCardEntry(
        modifier = SharedFillMaxWidth,
        shape = appExtraLargeShapeEntry(),
        containerColor = appSurfaceContainerLowColorEntry(),
    ) {
        AppColumnPadding18 { content() }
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
    List<DownloadTrafficEntry>,
>()

private inline fun monthEntriesCached(
    context: Context,
    monthKey: String,
): List<DownloadTrafficEntry> {
    val traffic = DownloadTrafficStore.listDownloadTrafficStoreEntry(context)
    if (monthEntriesSource !== traffic) {
        monthEntriesSource = traffic
        monthEntriesCache.clearEntry()
    }
    val cached = monthEntriesCache[monthKey]
    if (cached != null) return cached
    val out = ArrayList<
        DownloadTrafficEntry>()
    for (entry in traffic) {
        if (monthKeyOfEntry(entry.timeMillis) == monthKey) {
            out.addEntry(entry)
        }
    }
    monthEntriesCache[monthKey] = out
    return out
}

@Composable
internal fun MonthlyReportScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val clipboard = appClipboardManagerEntry()
    var note by rememberNullState<String>()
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
            "月报已存成文件。"
        } else {
            "保存失败，换个位置再试，或先复制文本。"
        }
    }
    // Last 12 months, newest first; sampling the current
    // month's storage snapshot is part of the data call.
    val reports = rememberEntry(state.apps) {
        MonthlyUsageReports.reportsMonthlyUsageReportsEntry(context, months = 12)
    }
    var selectedKey by rememberEntry {
        mutableStateEntry(reports.firstDirectOrNull()?.monthKey ?: "")
    }
    val report = reports.firstEntry { it.monthKey == selectedKey }
        ?: reports.firstEntry()
    val entries = rememberEntry(state.apps, report.monthKey) {
        // Perf (v10.16.0): file-local cache keyed by
        // the traffic list identity; month switches
        // and re-entries no longer re-filter the log.
        monthEntriesCached(context, report.monthKey)
    }
    // Slim (v5.7.0): the whole month's download detail
    // listed in full and buried the export card below;
    // default to first 15, reset on month change. The
    // export still covers the whole month.
    var showAllEntries by rememberFalseStateEntry(selectedKey)
    // monthly-packages-by-size
    // (v10.498.0): expand state for
    // the offline-package section.
    var showAllPackages by
        rememberSaveableFalseStateEntry()
    val packages = rememberEntry(state.apps) {
        OfflinePackages.list(context, state.apps)
    }
    // monthly-packages-by-size
    // (v10.498.0): list() is newest
    // first, so the old first five
    // were the newest, not the
    // biggest. Sort a copy by size
    // (stable: ties keep newest
    // first); the totals and the
    // complete / partial split come
    // from this same list, so the
    // parts sum to the whole.
    val packagesBySize = rememberEntry(packages) {
        val out = arrayListEntry(packages)
        out.sortByLongDescendingEntry { it.sizeBytes }
        out
    }
    var packagesTotalBytes = 0L
    var packagesCompleteCount = 0
    var packagesCompleteBytes = 0L
    var packagesPartialCount = 0
    var packagesPartialBytes = 0L
    for (pkg in packagesBySize) {
        packagesTotalBytes += pkg.sizeBytes
        if (pkg.isPartial) {
            packagesPartialCount++
            packagesPartialBytes += pkg.sizeBytes
        } else {
            packagesCompleteCount++
            packagesCompleteBytes += pkg.sizeBytes
        }
    }
    val shownPackages = if (showAllPackages) {
        packagesBySize
    } else {
        packagesBySize.takeCachedEntry(5)
    }
    var shownPackagesBytes = 0L
    for (pkg in shownPackages) {
        shownPackagesBytes += pkg.sizeBytes
    }
    // Slim (v6.13.0): id index remembered; each list row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    // monthly-top-app-rows (v10.361.0):
    // central name index, same lookup
    // the traffic page's top-apps rows
    // use; bucket labels are app names.
    val byName = state.appsByNameEntry()
    // Slim (v6.8.0): the export text was rebuilt whole
    // on every recomposition, and the busiest-days
    // filter+sort plus its max re-ran inside the list
    // scope. Remember both on the report; wording and
    // order unchanged.
    val exportText = rememberEntry(report) {
        // Perf (v10.25.0): month switch back and
        // re-entry cache; same export text.
        monthExportCached(report)
    }
    val activeDays = rememberEntry(report) {
        monthActiveDaysCached(report) ?: runEntry {
        // Perf (v6.60.0): filter + sortedByDescending +
        // take built three lists; copy once, drop empty
        // days and sort in place, trim to five. Same days.
        val days = arrayListEntry(report.byDay)
        var writeIndex = 0
        for (readIndex in days.indicesEntry()) {
            val day = days[readIndex]
            if (day.bytes > 0L) {
                days[writeIndex++] = day
            }
        }
        if (writeIndex < days.sizeEntry()) {
            days.clearRangeEntry(
                writeIndex, days.sizeEntry()
            )
        }
        days.sortByLongDescendingEntry { it.bytes }
        if (days.sizeEntry() > 5) days.clearRangeEntry(5, days.sizeEntry())
        monthActiveDaysStore(report, days)
        days
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("存储与流量月报", onBack)
        AppPageList {
            itemEntry(key = "month-picker", contentType = "month-picker") {
                Column {
                    AppBodyTextEntry(
                        "按月看下载流量和商店占用。" +
                            "打开这页会自动给本月留一份" +
                            "存储快照，以后回看才有数。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH10Entry()
                    AppFlowRowSpaced8 {
                        for (item in reports) {
                            AppFilterChipEntry(
                                selected =
                                    item.monthKey == report.monthKey,
                                onClick = {
                                    selectedKey = item.monthKey
                                    note = null
                                    hapticsTickEntry()
                                },
                                label = { AppPlainTextEntry(item.label) },
                                leadingIcon = {
                                    AppIconEntry(
                                        IconCalendarMonth,
                                        modifier = SharedSize16
                                    )
                                }, border = appFilterChipBorderEntry(true, item.monthKey == report.monthKey)
                            )
                        }
                    }
                }
            }
            itemEntry(key = "month-summary", contentType = "month-summary") {
                AppCardEntry(
                    modifier = SharedFillMaxWidth,
                    shape = appExtraLargeShapeEntry(),
                    containerColor = appPrimaryContainerColorEntry(),
                ) {
                    AppColumnPadding18 {
                        AppCenterRowEntry(
                        ) {
                            AppIconEntry(
                                IconDataUsage,
                                tint = appOnPrimaryContainerColorEntry()
                            )
                            SpacerW10Entry()
                            AppHeadlineBoldTextEntry(
                                report.label + "下载了 " +
                                    formatTrafficSizeEntry(
                                        report.trafficBytes,
                                    ),
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        SpacerH6Entry()
                        AppBodyTextEntry(
                            report.summary,
                            color = appOnPrimaryContainerColorEntry()
                        )
                        // monthly-outcome (v10.408.0):
                        // success vs wasted traffic,
                        // same report split the data
                        // layer already computed.
                        val outcomeText = monthlyOutcomeText(
                            report.trafficCount,
                            report.trafficSuccessCount,
                            report.trafficSuccessBytes,
                            report.trafficFailedBytes
                        )
                        if (outcomeText != null) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                outcomeText,
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        if (report.mobileBytes > 0L) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                "其中移动数据 " +
                                    formatTrafficSizeEntry(
                                        report.mobileBytes,
                                    ) +
                                    "，想省流量可以在设置里开" +
                                    "「仅 Wi-Fi 下载」。",
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                        // monthly-compare-prev (v10.387.0)
                        val prevReport = reports.getOrNullEntry(
                            reports.indexOfEntry(report) + 1
                        )
                        if (prevReport != null) {
                            SpacerH6Entry()
                            AppBodyTextEntry(
                                monthlyComparePrevText(
                                    prevReport.label,
                                    report.trafficBytes,
                                    prevReport.trafficBytes,
                                    report.trafficCount,
                                    prevReport.trafficCount,
                                    report.isCurrentMonth
                                ),
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                }
            }
            itemEntry(key = "month-trend", contentType = "month-trend") {
                ReportCard {
                    AppTitleBoldTextEntry(
                        "近 12 个月流量趋势"
                    )
                    SpacerH4Entry()
                    AppBodyTextEntry(
                        "点任意一个月看它的月报。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH10Entry()
                    val maxBytes = reports
                        .maxOfDirectOrNull { it.trafficBytes } ?: 0L
                    // Perf (v6.66.0): reversed()
                    // copied the reports; walk the
                    // list backwards directly.
                    for (index in reports.sizeEntry() - 1 downTo 0) {
                        val item = reports[index]
                        AppColumnEntry(
                            modifier = SharedFillMaxWidth
                                .clickableEntry(role = SharedRoleButton) {
                                    selectedKey = item.monthKey
                                    note = null
                                    hapticsTickEntry()
                                }
                                .thenEntry(SharedPaddingV4),
                        ) {
                            ReportBarEntry(
                                item.label +
                                    if (item.monthKey ==
                                        report.monthKey
                                    ) {
                                        "（正在看）"
                                    } else {
                                        ""
                                    },
                                item.trafficBytes,
                                maxBytes
                            )
                        }
                    }
                }
            }
            if (report.trafficCount == 0) {
                itemEntry(key = "month-empty", contentType = "month-empty") {
                    EmptyStateEntry(
                        icon = IconDownload,
                        title = "这个月还没下过东西",
                        subtitle = "换个有记录的月份看看，" +
                            "或者去首页下载一个 App 再回来。" +
                            "存储占用在下面照样能看。"
                    )
                }
            } else {
                itemEntry(key = "month-network", contentType = "month-network") {
                    ReportCard {
                        AppTitleBoldTextEntry(
                            "流量都走的什么网络"
                        )
                        SpacerH10Entry()
                        val maxBytes = report.byNetwork
                            .maxOfDirectOrNull { it.bytes } ?: 0L
                        for (bucket in report.byNetwork) {
                            ReportBarEntry(
                                bucket.label +
                                    "（${bucket.count} 次）",
                                bucket.bytes,
                                maxBytes
                            )
                            SpacerH10Entry()
                        }
                        AppBodyTextEntry(
                            "有下载的日子 ${report.activeDays} 天，" +
                                "平均每次 " +
                                formatTrafficSizeEntry(
                                    report.averageTrafficBytes,
                                ) +
                                (report.largestDownload?.letEntry {
                                    "，最大的一次是 ${it.appName} " +
                                        formatTrafficSizeEntry(it.bytes)
                                } ?: "") + "。"
                        )
                        // monthly-top-app-rows
                        // (v10.361.0): largest
                        // download opens its app
                        // by exact appId; gone
                        // from the catalog, no
                        // row, sentence stands.
                        val largest = report.largestDownload
                        val largestApp = largest?.letEntry {
                            appById[it.appId]
                        }
                        if (largest != null &&
                            largestApp != null
                        ) {
                            SpacerH6Entry()
                            AppCenterRowEntry(
                                modifier = SharedFillMaxWidth
                                    .clickableEntry(
                                        role = SharedRoleButton
                                    ) {
                                        hapticsTickEntry()
                                        onApp(largestApp)
                                    }
                                    .thenEntry(SharedPaddingV4),
                            ) {
                                AppIconEntry(
                                    largestApp, size = 40
                                )
                                SpacerW12Entry()
                                AppBodyTextEntry(
                                    monthlyLargestDownloadText(
                                        largest.appName,
                                        formatTrafficSizeEntry(
                                            largest.bytes
                                        )
                                    ),
                                    modifier =
                                        sharedWeightEntry(1f)
                                )
                                AppIconEntry(
                                    IconMirroredKeyboardArrowRight,
                                    tint =
                                        appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                        SpacerH6Entry()
                        AppSmallTextEntry(
                            DownloadTrafficStore.ESTIMATE_NOTICE,
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                }
                if (report.byApp.isNotEmptyEntry()) {
                    itemEntry(key = "month-top", contentType = "month-top") {
                        ReportCard {
                            AppTitleBoldTextEntry(
                                monthlyTopTitleText(
                                    if (report.byApp
                                            .sizeEntry() > 5
                                    ) {
                                        5
                                    } else {
                                        report.byApp
                                            .sizeEntry()
                                    },
                                    report.byAppTotalCount,
                                )
                            )
                            SpacerH10Entry()
                            val maxBytes = report.byApp
                                .maxOfDirectOrNull { it.bytes } ?: 0L
                            var shownTopBytes = 0L
                            var shownTopTimes = 0
                            for (bucket in report.byApp.takeCachedEntry(5)) {
                                shownTopBytes += bucket.bytes
                                shownTopTimes += bucket.count
                                // monthly-top-app-rows
                                // (v10.361.0): same
                                // top five, same order
                                // and bar; the row now
                                // opens that app's
                                // detail. Gone from
                                // the catalog: row
                                // stays, says so, and
                                // is not tappable.
                                // External apps only
                                // open detail too.
                                val app = byName[bucket.label]
                                AppColumnEntry(
                                    modifier = SharedFillMaxWidth
                                ) {
                                    AppCenterRowEntry(
                                        modifier =
                                            SharedFillMaxWidth
                                                .thenEntry(
                                                    if (app != null) {
                                                        Modifier
                                                            .clickableEntry(
                                                                role =
                                                                    SharedRoleButton
                                                            ) {
                                                                hapticsTickEntry()
                                                                onApp(app)
                                                            }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .thenEntry(
                                                    SharedPaddingV4
                                                ),
                                    ) {
                                        if (app != null) {
                                            AppIconEntry(
                                                app, size = 40
                                            )
                                            SpacerW12Entry()
                                        }
                                        AppColumnEntry(
                                            modifier =
                                                sharedWeightEntry(1f)
                                        ) {
                                            AppTitleSemiBoldTextEntry(
                                                bucket.label
                                            )
                                            AppBodyTextEntry(
                                                monthlyTopAppSubtitleText(
                                                    formatTrafficSizeEntry(
                                                        bucket.bytes
                                                    ),
                                                    bucket.count,
                                                    app != null
                                                ),
                                                color =
                                                    appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                        if (app != null) {
                                            AppIconEntry(
                                                IconMirroredKeyboardArrowRight,
                                                tint =
                                                    appOnSurfaceVariantColorEntry()
                                            )
                                        }
                                    }
                                    SpacerH4Entry()
                                    AppLinearProgressEntry(
                                        progress = {
                                            if (maxBytes <= 0L) {
                                                0f
                                            } else {
                                                (bucket.bytes
                                                    .toFloatEntry() /
                                                    maxBytes
                                                        .toFloatEntry())
                                                    .coerceInEntry(
                                                        0f, 1f
                                                    )
                                            }
                                        },
                                        modifier =
                                            sharedThenClipEntry(
                                                SharedFillMaxWidthHeight6,
                                                appExtraSmallShapeEntry()
                                            )
                                    )
                                }
                                SpacerH10Entry()
                            }
                            if (report.byAppTotalCount > 5 &&
                                report.trafficBytes > 0L
                            ) {
                                // traffic-top-rest
                                // (v10.491.0):
                                // remainder past
                                // the listed five,
                                // month total minus
                                // listed rows.
                                val restBytes =
                                    report.trafficBytes -
                                        shownTopBytes
                                AppBodyTextEntry(
                                    trafficRestText(
                                        report.byAppTotalCount - 5,
                                        formatTrafficSizeEntry(
                                            restBytes
                                        ),
                                        report.trafficCount -
                                            shownTopTimes,
                                        ((restBytes * 100L +
                                            report.trafficBytes /
                                            2L) /
                                            report.trafficBytes)
                                            .toInt(),
                                        "本月流量",
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                }
                if (activeDays.isNotEmptyEntry()) {
                    itemEntry(key = "month-days", contentType = "month-days") {
                        ReportCard {
                            AppTitleBoldTextEntry(
                                monthlyDaysTitleText(
                                    activeDays.sizeEntry(),
                                    report.activeDays,
                                )
                            )
                            SpacerH10Entry()
                            val maxBytes = activeDays
                                .maxOfDirectOrNull { it.bytes } ?: 0L
                            var shownDayBytes = 0L
                            var shownDayTimes = 0
                            for (bucket in activeDays) {
                                shownDayBytes += bucket.bytes
                                shownDayTimes += bucket.count
                                ReportBarEntry(
                                    bucket.label +
                                        "（${bucket.count} 次）",
                                    bucket.bytes,
                                    maxBytes
                                )
                                SpacerH10Entry()
                            }
                            if (report.activeDays >
                                activeDays.sizeEntry() &&
                                report.trafficBytes > 0L
                            ) {
                                // traffic-top-rest
                                // (v10.491.0):
                                // remainder days
                                // past the listed
                                // five, month total
                                // minus listed days.
                                val restBytes =
                                    report.trafficBytes -
                                        shownDayBytes
                                AppBodyTextEntry(
                                    monthlyDaysRestText(
                                        report.activeDays -
                                            activeDays
                                                .sizeEntry(),
                                        formatTrafficSizeEntry(
                                            restBytes
                                        ),
                                        report.trafficCount -
                                            shownDayTimes,
                                        ((restBytes * 100L +
                                            report.trafficBytes /
                                            2L) /
                                            report.trafficBytes)
                                            .toInt(),
                                    ),
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                        }
                    }
                }
            }
            itemEntry(key = "storage-now", contentType = "storage-now") {
                ReportCard {
                    AppCenterRowEntry() {
                        AppIconEntry(
                            IconStorage,
                            tint = appPrimaryColorEntry()
                        )
                        SpacerW10Entry()
                        AppTitleBoldTextEntry(
                            when {
                                report.liveStorage != null ->
                                    "商店现在占 " +
                                        formatSizeEntry(
                                            report.liveStorage
                                                .totalBytes
                                        )
                                report.storageSnapshot != null ->
                                    report.label + "商店占了 " +
                                        formatSizeEntry(
                                            report.storageSnapshot
                                                .totalBytes
                                        )
                                else -> "这个月没留存储快照"
                            }
                        )
                    }
                    SpacerH10Entry()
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
                                rememberEntry(live) {
                                    monthLiveSlicesCached(
                                        live
                                    )
                                }
                            if (slices.isEmptyEntry()) {
                                AppBodyTextEntry(
                                    "现在几乎不占地方，" +
                                        "缓存和记录都是空的。",
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            } else {
                                for (slice in slices) {
                                    ReportBarEntry(
                                        slice.label + " · " +
                                            slice.percentLabel,
                                        slice.bytes,
                                        maxBytes
                                    )
                                    SpacerH10Entry()
                                }
                            }
                            AppSmallTextEntry(
                                "一键能清 " +
                                    formatSizeEntry(live.cleanableBytes) +
                                    "；离线安装包 " +
                                    "${live.offlinePackageCount} 个" +
                                    "完整的、${live.partialCount} 个" +
                                    "未下完的。想清理去" +
                                    "「存储占用管理」，那里能分项删。",
                                color = appOnSurfaceVariantColorEntry()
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
                                    snapshot
                                )
                            for ((label, bytes) in rows) {
                                ReportBarEntry(label, bytes, maxBytes)
                                SpacerH10Entry()
                            }
                            AppSmallTextEntry(
                                "这是 " +
                                    formatMonthDayTime(
                                        snapshot.recordedAtMillis,
                                    ) +
                                    " 采的样，是那个月最后一次" +
                                    "打开月报时的占用。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                        else -> {
                            AppBodyTextEntry(
                                "那个月没打开过月报，没采到样，" +
                                    "占多少没法回看，不拿今天的数" +
                                    "冒充。从这个月起打开月报" +
                                    "就会自动留快照。",
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                }
            }
            if (report.isCurrentMonth && packages.isNotEmptyEntry()) {
                itemEntry(key = "storage-largest-title", contentType = "storage-largest-title") {
                    Column {
                        SectionTitleEntry(
                            monthlyPackagesTitleText(
                                shownPackages.sizeEntry(),
                                packagesBySize.sizeEntry(),
                            )
                        )
                        AppBodyTextEntry(
                            monthlyPackagesSummaryText(
                                packagesBySize.sizeEntry(),
                                formatSizeEntry(
                                    packagesTotalBytes
                                ),
                                packagesCompleteCount,
                                formatSizeEntry(
                                    packagesCompleteBytes
                                ),
                                packagesPartialCount,
                                formatSizeEntry(
                                    packagesPartialBytes
                                ),
                            ),
                            color = appOnSurfaceVariantColorEntry()
                        )
                        if (!showAllPackages &&
                            packagesBySize.sizeEntry() > 5
                        ) {
                            AppBodyTextEntry(
                                monthlyPackagesRestText(
                                    packagesBySize.sizeEntry() - 5,
                                    formatSizeEntry(
                                        packagesTotalBytes -
                                            shownPackagesBytes
                                    ),
                                ),
                                color = appOnSurfaceVariantColorEntry()
                            )
                        }
                    }
                }
                // v6.27.0: file.name alone can repeat across
                // folders; absolutePath is the unique key (same
                // as the offline-packages page).
                itemsEntry(
                    shownPackages,
                    key = { "pkg-${it.file.absolutePathEntry()}" },
                    contentType = { "pkg" },
                ) { pkg ->
                    val app = pkg.appId?.letEntry { appById[it] }
                    ReportCard {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .thenEntry(
                                    if (app != null) {
                                        Modifier.clickableEntry(
                                            role = SharedRoleButton,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    app?.name ?: pkg.appId
                                        ?: pkg.file.name
                                )
                                AppBodyTextEntry(
                                    (pkg.version?.letEntry { "版本 $it" }
                                        ?: "版本未知") +
                                        if (pkg.isPartial) {
                                            " · 还没下完"
                                        } else {
                                            " · 可离线安装"
                                        },
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            SpacerW12Entry()
                            AppTitleSemiBoldTextEntry(
                                formatSizeEntry(pkg.sizeBytes)
                            )
                        }
                    }
                }
            }
            if (report.isCurrentMonth &&
                packagesBySize.sizeEntry() > 5
            ) {
                itemEntry(
                    key = "storage-largest-expand",
                    contentType = "storage-largest-expand",
                ) {
                    AppTextButtonEntry(
                        onClick = {
                            showAllPackages =
                                !showAllPackages
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            monthlyPackagesExpandText(
                                packagesBySize.sizeEntry(),
                                showAllPackages,
                            )
                        )
                    }
                }
            }
            if (entries.isNotEmptyEntry()) {
                itemEntry(key = "month-detail-title", contentType = "month-detail-title") {
                    SectionTitleEntry("这个月的下载明细")
                }
                val shownEntries = if (showAllEntries) {
                    entries
                } else {
                    entries.takeCachedEntry(15)
                }
                // v6.27.0: identical time+app+bytes rows (same
                // package re-downloaded / restored log) would
                // collide; index joins the key.
                itemsIndexedEntry(
                    shownEntries,
                    key = { index, entry ->
                        "entry-${entry.timeMillis}" + "-" +
                            entry.appId + "-${entry.bytes}" +
                            "-$index"
                    },
                    contentType = { _, _ -> "entry" },
                ) { _, entry ->
                    val app = appById[entry.appId]
                    ReportCard {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .thenEntry(
                                    if (app != null) {
                                        Modifier.clickableEntry(
                                            role = SharedRoleButton,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            AppColumnEntry(modifier = sharedWeightEntry(1f)) {
                                AppTitleSemiBoldTextEntry(
                                    entry.appName.ifBlankDirect { entry.appId }
                                )
                                AppBodyTextEntry(
                                    formatMonthDayTime(
                                        entry.timeMillis,
                                    ) +
                                        " · ${entry.networkKind.label}" +
                                        " · " +
                                        if (entry.ok) {
                                            "下载成功"
                                        } else {
                                            "没下完"
                                        } +
                                        if (entry.version.isNotBlankEntry()) {
                                            " · 版本 ${entry.version}"
                                        } else {
                                            ""
                                        },
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            SpacerW12Entry()
                            AppTitleSemiBoldTextEntry(
                                formatTrafficSizeEntry(entry.bytes)
                            )
                        }
                    }
                }
            }
            if (entries.sizeEntry() > 15) {
                itemEntry(key = "month-detail-expand", contentType = "month-detail-expand") {
                    AppTextButtonEntry(
                        onClick = {
                            showAllEntries = !showAllEntries
                            hapticsTickEntry()
                        },
                    ) {
                        AppPlainTextEntry(
                            if (showAllEntries) {
                                "收起，只看前十五条"
                            } else {
                                "展开全部 " +
                                    entries.sizeEntry() + " 条"
                            }
                        )
                    }
                }
            }
            itemEntry(key = "month-export", contentType = "month-export") {
                ReportCard {
                    AppTitleBoldTextEntry(
                        "导出这份月报"
                    )
                    SpacerH4Entry()
                    AppBodyTextEntry(
                        "把 ${report.label}" +
                            " 的流量和存储占用发给朋友、" +
                            "复制成文本，或存成文件。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH12Entry()
                    AppFillRowSpaced10 {
                        AppButtonEntry(
                            onClick = {
                                context.safeStartActivityEntry(
                                    createChooserEntry(
                                        sendIntentEntry()
                                            .applyEntry {
                                                type = "text/plain"
                                                putExtra(
                                                    SharedIntentExtraSubject,
                                                    "存储与流量月报 · " +
                                                        report.label
                                                )
                                                putExtra(
                                                    SharedIntentExtraText,
                                                    exportText
                                                )
                                            },
                                        "分享月报",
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
                                        clipboard, exportText
                                    )
                                ) {
                                    "月报已复制，" +
                                        "粘贴到聊天或笔记里就行。"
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
                                pendingSave = exportText
                                saveLauncher.launch(
                                    "月报-${report.monthKey}" + ".txt"
                                )
                            },
                            modifier = sharedWeightEntry(1f),
                        ) {
                            AppIconEntry(
                                IconSave,
                                modifier = SharedSize18
                            )
                            SpacerW6Entry()
                            AppPlainTextEntry("存文本")
                        }
                        AppOutlinedButtonEntry(
                            onClick = {
                                pendingSave =
                                    MonthlyUsageReports
                                        .exportJson(report)
                                saveLauncher.launch(
                                    "月报-${report.monthKey}" + ".json"
                                )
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
internal fun WidgetScreen(
    state: StoreState,
    onApp: (CatalogApp) -> Unit,
    onBack: () -> Unit,
) {
    val context = appContextEntry()
    val scope = appCoroutineScopeEntry()
    var tick by rememberZeroIntStateEntry()
    var note by rememberNullState<String>()
    var refreshing by rememberFalseStateEntry()
    @Suppress("UNUSED_EXPRESSION")
    tick
    val snapshot = rememberEntry(state.apps, tick) {
        WidgetSnapshotStore.loadWidgetSnapshotStoreEntry(context)
            ?: WidgetSnapshot.emptyWidgetSnapshotEntry()
    }
    // Slim (v6.13.0): id index remembered; each list row
    // used to scan the whole catalog to find its app.
    // Perf (v10.10.0): central id index, see
    // StoreState.appsById; same lookups.
    val appById = state.appsByIdEntry()
    val placedCount = rememberEntry(tick) {
        try {
            AppWidgetManager
                .getInstance(context)
                .getAppWidgetIds(
                    ComponentName(
                        context,
                        com.tuxunopen.android
                            .StoreWidgetProvider::class.java,
                    ),
                ).sizeEntry()
        } catch (_: Exception) {
            0
        }
    }
    val pinSupported = rememberEntry {
        try {
            AppWidgetManager
                .getInstance(context)
                .isRequestPinAppWidgetSupported
        } catch (_: Exception) {
            false
        }
    }

    AppColumnFillMaxSize {
        SubTopBarEntry("桌面小部件", onBack)
        AppPageList {
            itemEntry(key = "widget-preview", contentType = "widget-preview") {
                Column {
                    AppBodyTextEntry(
                        "把更新数和推荐放到桌面上，" +
                            "不用打开商店就知道有没有新版。" +
                            "新放一个时系统会先问这个显示什么" +
                            "（更新优先、只看更新还是只看推荐），" +
                            "每个单独选；下面预览的是" +
                            "「更新优先」的样子。",
                        color = appOnSurfaceVariantColorEntry()
                    )
                    SpacerH12Entry()
                    AppCardEntry(
                        modifier = SharedFillMaxWidth,
                        shape = appExtraLargeShapeEntry(),
                        containerColor = appPrimaryContainerColorEntry(),
                    ) {
                        AppColumnPadding20 {
                            AppCenterRowEntry(
                            ) {
                                AppIconEntry(
                                    IconWidgets,
                                    tint = appOnPrimaryContainerColorEntry()
                                )
                                SpacerW10Entry()
                                AppHeadlineSmallBoldTextEntry(snapshot.headline, color = appOnPrimaryContainerColorEntry())
                            }
                            SpacerH4Entry()
                            AppLargeTextEntry(
                                snapshot.subHeadline,
                                color = appOnPrimaryContainerColorEntry()
                            )
                            // widget-preview-tap
                            // (v10.370.0): preview rows
                            // keep their appId so each
                            // row taps through with the
                            // same appById lookup and
                            // onApp as the lists below;
                            // rows no longer in the
                            // catalog stay plain text
                            // with no arrow. Updates
                            // first, top three, same
                            // words as the old joined
                            // block (widgetPreview*).
                            val previewRows = runEntry {
                                val out =
                                    arrayListEntry<Pair<String, String>>(3)
                                if (snapshot.updates
                                        .isNotEmptyEntry()
                                ) {
                                    for (item in
                                        snapshot.updates) {
                                        if (out.sizeEntry() >= 3) break
                                        out.addEntry(
                                            item.appId to
                                                widgetPreviewLineText(
                                                    true,
                                                    item.name,
                                                    item.subLabel,
                                                )
                                        )
                                    }
                                } else {
                                    for (item in snapshot
                                        .recommendations) {
                                        if (out.sizeEntry() >= 3) break
                                        out.addEntry(
                                            item.appId to
                                                widgetPreviewLineText(
                                                    false,
                                                    item.name,
                                                    item.subLabel,
                                                )
                                        )
                                    }
                                }
                                out
                            }
                            SpacerH10Entry()
                            if (previewRows.isEmptyEntry()) {
                                AppBodyTextEntry(
                                    "打开 TuxunOpen 看看开源应用",
                                    color = appOnPrimaryContainerColorEntry()
                                )
                            } else {
                                var tappableCount = 0
                                for (row in previewRows) {
                                    if (appById[row.firstEntry()] != null) {
                                        tappableCount++
                                    }
                                }
                                for (row in previewRows) {
                                    val previewApp =
                                        appById[row.firstEntry()]
                                    AppCenterRowEntry(
                                        modifier = SharedFillMaxWidth
                                            .thenEntry(
                                                if (previewApp != null) {
                                                    Modifier.clickableEntry(
                                                        role = SharedRoleButton,
                                                    ) {
                                                        hapticsTickEntry()
                                                        onApp(previewApp)
                                                    }
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                    ) {
                                        AppBodyTextEntry(
                                            row.secondEntry(),
                                            modifier =
                                                sharedWeightEntry(1f),
                                            color = appOnPrimaryContainerColorEntry()
                                        )
                                        if (previewApp != null) {
                                            AppIconEntry(
                                                IconMirroredKeyboardArrowRight,
                                                tint = appOnPrimaryContainerColorEntry()
                                            )
                                        }
                                    }
                                }
                                val previewHint =
                                    widgetPreviewHintText(
                                        tappableCount
                                    )
                                if (previewHint.isNotEmptyEntry()) {
                                    SpacerH4Entry()
                                    AppSmallTextEntry(
                                        previewHint,
                                        color = appOnPrimaryContainerColorEntry()
                                    )
                                }
                            }
                            SpacerH10Entry()
                            AppSmallTextEntry(
                                if (snapshot.catalogCount > 0) {
                                    "更新于 " +
                                        formatDateTimeEntry(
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
                                color = appOnPrimaryContainerColorEntry()
                            )
                        }
                    }
                    // widget-excluded-updates
                    // (v10.409.0): ignored and
                    // external updates are counted
                    // in the same snapshot but not
                    // in the headline number; say
                    // so under the preview card
                    // (the card itself stays exactly
                    // what the widget shows).
                    val excludedText =
                        widgetExcludedUpdatesText(
                            snapshot.ignoredUpdateCount,
                            snapshot.externalUpdateCount
                        )
                    if (excludedText != null) {
                        SpacerH10Entry()
                        AppBodyTextEntry(
                            excludedText,
                            color = appOnSurfaceVariantColorEntry()
                        )
                    }
                    SpacerH10Entry()
                    AppBodyTextEntry(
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
                        color = appOnSurfaceVariantColorEntry()
                    )
                }
            }
            itemEntry(key = "widget-actions", contentType = "widget-actions") {
                AppFillRowSpaced10 {
                    AppButtonEntry(
                        onClick = {
                            if (refreshing) {
                                return@AppButtonEntry
                            }
                            refreshing = true
                            note = null
                            // widget-refresh-honest
                            // (v10.484.0): the old
                            // snapshot on screen
                            // before the tap, so a
                            // failure can name the
                            // copy that stayed.
                            val oldCatalogCount =
                                snapshot.catalogCount
                            val oldGeneratedAtText =
                                formatDateTimeEntry(
                                    snapshot
                                        .generatedAtMillis
                                )
                            val placedNow = placedCount
                            scope.launchEntry {
                                try {
                                    val stored =
                                        withIoEntry {
                                            com.tuxunopen.android
                                                .StoreWidgetProvider
                                                .rebuildAndRefresh(context)
                                        }
                                    note = if (stored) {
                                        val fresh =
                                            withIoEntry {
                                                WidgetSnapshotStore
                                                    .loadWidgetSnapshotStoreEntry(
                                                        context
                                                    )
                                            }
                                        if (fresh != null) {
                                            widgetRefreshDoneText(
                                                fresh.updateCount,
                                                fresh.recommendations
                                                    .sizeEntry(),
                                                fresh.catalogCount,
                                                formatDateTimeEntry(
                                                    fresh.generatedAtMillis
                                                ),
                                                placedNow,
                                            )
                                        } else {
                                            widgetRefreshFailedText(
                                                oldCatalogCount > 0,
                                                oldGeneratedAtText,
                                            )
                                        }
                                    } else {
                                        widgetRefreshFailedText(
                                            oldCatalogCount > 0,
                                            oldGeneratedAtText,
                                        )
                                    }
                                } catch (_: Exception) {
                                    note =
                                        widgetRefreshFailedText(
                                            oldCatalogCount > 0,
                                            oldGeneratedAtText,
                                        )
                                } finally {
                                    refreshing = false
                                    tick++
                                }
                            }
                        },
                        enabled = !refreshing,
                        modifier = sharedWeightEntry(1f),
                    ) {
                        AppIconEntry(
                            IconRefresh,
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry(
                            if (refreshing) {
                                "刷新中…"
                            } else {
                                "立即刷新"
                            }
                        )
                    }
                    AppOutlinedButtonEntry(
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
                                        null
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
                        modifier = sharedWeightEntry(1f), borderEnabled = pinSupported,
                    ) {
                        AppIconEntry(
                            IconWidgets,
                            modifier = SharedSize18
                        )
                        SpacerW6Entry()
                        AppPlainTextEntry("添加到桌面")
                    }
                }
                if (note != null) {
                    SpacerH8Entry()
                    AppBodyTextEntry(
                        note.orEmptyEntry(),
                        color = appPrimaryColorEntry()
                    )
                }
                // qs-tile (v10.525.0): the same
                // update count can also live in
                // the quick-settings shade.
                // Android 13+ gets the system
                // add-tile prompt and the real
                // result lands in the note
                // above; older systems get the
                // manual steps instead of a
                // dead button. The old note is
                // cleared before the tap so a
                // stale result never poses as
                // this tap's answer.
                SpacerH12Entry()
                AppBodyTextEntry(
                    "下拉栏也能放一个磁贴：" +
                        "下拉打开快捷设置就看见" +
                        "几个应用有新版，点它" +
                        "直达更新页。数字和上面" +
                        "小部件同一个数，只读" +
                        "本机快照，不联网。",
                    color = appOnSurfaceVariantColorEntry()
                )
                SpacerH10Entry()
                AppOutlinedButtonEntry(
                    onClick = {
                        note = null
                        if (SharedSdkInt >= 33) {
                            try {
                                val manager = context
                                    .getSystemService(
                                        android.app
                                            .StatusBarManager
                                            ::class.java
                                    )
                                if (manager == null) {
                                    note =
                                        tileAddManualText()
                                } else {
                                    manager
                                        .requestAddTileService(
                                            ComponentName(
                                                context,
                                                com.tuxunopen
                                                    .android
                                                    .StoreTileService
                                                    ::class.java,
                                            ),
                                            "TuxunOpen 更新",
                                            android.graphics
                                                .drawable.Icon
                                                .createWithResource(
                                                    context,
                                                    android.R
                                                        .drawable
                                                        .stat_notify_sync,
                                                ),
                                            context.mainExecutor,
                                        ) { result ->
                                            note =
                                                tileAddResultText(
                                                    when (result) {
                                                        android.app
                                                            .StatusBarManager
                                                            .TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                                                            2
                                                        android.app
                                                            .StatusBarManager
                                                            .TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                                                            1
                                                        else -> 0
                                                    }
                                                )
                                        }
                                }
                            } catch (_: Exception) {
                                note = tileAddManualText()
                            }
                        } else {
                            note = tileAddManualText()
                        }
                    },
                    modifier = SharedFillMaxWidth,
                ) {
                    AppIconEntry(
                        IconSystemUpdate,
                        modifier = SharedSize18
                    )
                    SpacerW6Entry()
                    AppPlainTextEntry("加到下拉栏")
                }
            }
            if (snapshot.updates.isNotEmptyEntry()) {
                itemEntry(key = "widget-updates-title", contentType = "widget-updates-title") {
                    SectionTitleEntry("小部件里的待更新")
                }
                itemsIndexedEntry(
                    snapshot.updates,
                    key = { index, item ->
                        "wu-${item.appId}" + "-$index"
                    },
                    contentType = { _, _ -> "report" },
                ) { _, item ->
                    val app = appById[item.appId]
                    ReportCard {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .thenEntry(
                                    if (app != null) {
                                        Modifier.clickableEntry(
                                            role = SharedRoleButton,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            AppIconEntry(
                                IconSystemUpdate,
                                tint = appPrimaryColorEntry()
                            )
                            SpacerW12Entry()
                            AppColumnEntry(
                                modifier = sharedWeightEntry(1f),
                            ) {
                                AppTitleSemiBoldTextEntry(
                                    item.name
                                )
                                AppBodyTextEntry(
                                    item.subLabel +
                                        if (item.subscribed) {
                                            " · 已订阅提醒"
                                        } else {
                                            ""
                                        },
                                    color = appOnSurfaceVariantColorEntry()
                                )
                            }
                            SpacerW12Entry()
                            AppBodySemiBoldTextEntry(
                                formatSizeEntry(item.apkSize)
                            )
                        }
                    }
                }
            }
            if (snapshot.recommendations.isNotEmptyEntry()) {
                itemEntry(key = "widget-rec-title", contentType = "widget-rec-title") {
                    SectionTitleEntry("小部件里的推荐")
                }
                itemsIndexedEntry(
                    snapshot.recommendations,
                    key = { index, item ->
                        "wr-${item.appId}" + "-$index"
                    },
                    contentType = { _, _ -> "report" },
                ) { _, item ->
                    val app = appById[item.appId]
                    ReportCard {
                        AppCenterRowEntry(
                            modifier = SharedFillMaxWidth
                                .thenEntry(
                                    if (app != null) {
                                        Modifier.clickableEntry(
                                            role = SharedRoleButton,
                                        ) { onApp(app) }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            AppColumnEntry(
                                modifier = sharedWeightEntry(1f),
                            ) {
                                AppTitleSemiBoldTextEntry(
                                    item.name
                                )
                                AppBodyTextEntry(
                                    item.intro,
                                    color = appOnSurfaceVariantColorEntry()
                                )
                                AppSmallTextEntry(
                                    item.subLabel + " · " +
                                        item.reason,
                                    color = appPrimaryColorEntry()
                                )
                            }
                        }
                    }
                }
            }
            if (snapshot.updates.isEmptyEntry() &&
                snapshot.recommendations.isEmptyEntry()
            ) {
                itemEntry(key = "widget-empty", contentType = "widget-empty") {
                    EmptyStateEntry(
                        icon = IconWidgets,
                        title = "暂时没什么可放桌面的",
                        subtitle = "目录加载好、收藏几个 App " +
                            "之后，这里会有更新数和推荐。" +
                            "点上面「立即刷新」再看看。"
                    )
                }
            }
            itemEntry(key = "widget-foot", contentType = "widget-foot") {
                SpacerH24Entry()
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
    List<TrafficBucket>? =
    null

private inline fun monthExportCached(report: Any): String {
    val cached = monthExportCache
    if (cached != null &&
        monthExportSource === report
    ) {
        return cached
    }
    val built = MonthlyUsageReports.exportTextMonthlyUsageReportsEntry(
        report as
            MonthlyUsageReport
    )
    monthExportSource = report
    monthExportCache = built
    return built
}

private inline fun monthActiveDaysCached(
    report: Any,
): List<TrafficBucket>? {
    val cached = monthDaysCache
    return if (cached != null &&
        monthDaysSource === report
    ) {
        cached
    } else {
        null
    }
}

private inline fun monthActiveDaysStore(
    report: Any,
    built: List<TrafficBucket>,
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
    StorageUsage? = null
private var monthLiveCache: Pair<
    List<StorageSlice>,
    Long,
    >? = null

private inline fun monthLiveSlicesCached(
    live: StorageUsage,
): Pair<
    List<StorageSlice>,
    Long,
    > {
    val cached = monthLiveCache
    if (cached != null && monthLiveSource === live) {
        return cached
    }
    // Keep + max in one pass, exactly as before.
    val kept = ArrayList<
        StorageSlice>(8)
    var maxBytes = 0L
    for (slice in storageSlicesEntry(live)) {
        if (slice.bytes > 0L) {
            kept.addEntry(slice)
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
    val rows = arrayListEntry<Pair<String, Long>>(5)
    var maxBytes = 0L
    for (row in arrayOfDirect(
        "缓存" to snapshot.cacheBytes,
        "离线安装包" to snapshot.offlineBytes,
        "目录缓存" to snapshot.catalogCacheBytes,
        "记录" to snapshot.recordsBytes,
        "日志" to snapshot.logBytes,
    )) {
        if (row.secondEntry() > 0L) {
            rows.addEntry(row)
            if (row.secondEntry() > maxBytes) {
                maxBytes = row.secondEntry()
            }
        }
    }
    val built = rows to maxBytes
    monthSnapshotSource = snapshot
    monthSnapshotCache = built
    return built
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

@Composable
private fun ReportBarDirect(label: String, bytes: Long, maxBytes: Long) {
    ReportBar(label, bytes, maxBytes)
}

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

@Composable
private fun ReportBarEntry(label: String, bytes: Long, maxBytes: Long) =
    ReportBarDirect(label, bytes, maxBytes)
