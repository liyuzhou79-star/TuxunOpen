package com.tuxunopen.android.data

import java.util.concurrent.ConcurrentHashMap

import androidx.compose.runtime.Immutable
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
* v1.8.0 data layer: app-compare export text, storage/traffic
* monthly reports, and the home-screen widget data provider
* (update count + recommendation snapshot).
*
* Persisted state added here:
* - Monthly storage snapshots ([MonthlyStorageSnapshotStore]),
* one row per calendar month, so a monthly report can say how
* much room the store used that month instead of only "now".
* These ride along in the whole-store backup (see
* SettingsBackup, "monthlyStorageSnapshots" section).
* - The last widget snapshot ([WidgetSnapshotStore]), a derived
* cache the AppWidgetProvider can read without parsing the
* catalog or scanning installed packages. It is deliberately
* NOT in the backup: update counts and recommendations are
* facts about this phone and this catalog, and restoring a
* stale copy onto another phone would be a lie. It is rebuilt
* by [WidgetDataProvider.refreshAndStore].
*
* Compare export and the traffic half of the monthly report are
* derived from data that already exists (compareApps, the
* download traffic log, download records), so they need no
* storage of their own.
*/

// ---------------------------------------------------------------------
// 应用对比导出 (app-compare export: share text / Markdown / JSON)
// ---------------------------------------------------------------------

/**
* Exporting a two-app comparison as text another person can
* read (share sheet), Markdown (notes/blog), or JSON (machine
* readable, same facts). Everything comes from [compareApps]
* plus the two intros and, when the caller supplies them, the
* installed state on this phone. The verdict counts only rows
* where one side plainly wins; the export says outright that
* this compares catalog facts, not which app is better to use,
* and that the quality score is record completeness.
*/
internal object AppCompareExport {

/** Honest caveat every export format carries. */
private const val CAVEAT =
"比的是目录资料（体积、星标、更新新旧这些），" +
"质量分看的是资料齐不齐，不代表哪个更好用。"

/** Rows where the left / right side plainly wins. */
private fun winCounts(comparison: AppComparison): Pair<Int, Int> {
// Slim (v6.9.0): two count passes over the rows; one
// pass now, numbers unchanged.
var left = 0
var right = 0
for (row in comparison.rows) {
if (row.better == 1) left++
else if (row.better == -1) right++
}
return left to right
}

/** One plain verdict line, same wording as the compare page. */
fun verdict(comparison: AppComparison): String {
val (leftWins, rightWins) = winCountsAppCompareExportEntry(comparison)
val left = comparison.left.name
val right = comparison.right.name
val base = when {
leftWins == 0 && rightWins == 0 ->
"能分高下的几项都打平，或者目录里还没数据，" +
"分不出来。"
leftWins > rightWins ->
"能比的项目里，$left 占优 $leftWins 项，" +
"$right 占优 $rightWins 项。"
rightWins > leftWins ->
"能比的项目里，$right 占优 $rightWins 项，" +
"$left 占优 $leftWins 项。"
else ->
"能比的项目里两边各占优 $leftWins 项，打平。"
}
// compare-win-names (v10.431.0): the
// exported verdict names the winning
// rows too, same sentence as the
// page; rest counts only the rows
// the export actually shows (the
// name row is not in the table).
val leftLabels = arrayListEntry<String>(
comparison.rows.sizeEntry()
)
val rightLabels = arrayListEntry<String>(
comparison.rows.sizeEntry()
)
var shownRows = 0
for (row in comparison.rows) {
if (row.key != "name") shownRows++
if (row.better == 1) {
leftLabels.addEntry(row.label)
} else if (row.better == -1) {
rightLabels.addEntry(row.label)
}
}
return base + compareWinNamesText(
left,
leftLabels,
right,
rightLabels,
shownRows - leftWins - rightWins,
)
}

private fun installedText(
app: CatalogApp,
installed: InstalledInfo?,
): String {
if (installed == null) return "没装"
val version = installed.versionName?.takeIfEntry {
it.isNotBlankEntry()
}?: "版本未知"
return if (hasUpdateEntry(app, installed)) {
"已装 $version，有新版 ${app.versionName}"
} else {
"已装 $version，是最新"
}
}

private fun sourceLine(app: CatalogApp): String {
val where = app.sourceUrl?.takeIfEntry { it.isNotBlankEntry()}
?: app.sourceRepo?.takeIfEntry { it.isNotBlankEntry()}
return if (where == null) {
"${app.sourceLabel}（目录里没给链接）"
} else {
"${app.sourceLabel}：$where"
}
}

/**
* Plain-text export for the share sheet. [installedLeft] /
* [installedRight] are this phone's state when the caller
* knows it; pass [includeInstalled] = false to leave the
* "你手机里" row out entirely (sharing with someone else
* usually should not carry your installed versions).
*/
fun shareText(
left: CatalogApp,
right: CatalogApp,
installedLeft: InstalledInfo? = null,
installedRight: InstalledInfo? = null,
includeInstalled: Boolean = false,
exportedAtMillis: Long = nowMillisEntry(),
): String {
val comparison = compareAppsEntry(left, right)
val sb = StringBuilder()
sb.appendLineEntry("${left.name} vs ${right.name}")
sb.appendLineEntry("导出时间：${formatDateTimeEntry(exportedAtMillis)}")
sb.appendLineEntry()
sb.appendLineEntry("小结：${verdict(comparison)}$CAVEAT")
sb.appendLineEntry()
sb.appendLineEntry("· ${left.name}：${left.intro}")
sb.appendLineEntry("· ${right.name}：${right.intro}")
sb.appendLineEntry()
for (row in comparison.rows) {
if (row.key == "name") continue
val leftMark = if (row.better == 1) " ✓" else ""
val rightMark = if (row.better == -1) " ✓" else ""
sb.appendLineEntry(
"${row.label}：${row.left}$leftMark" +
" | ${row.right}$rightMark"
)
}
if (includeInstalled) {
sb.appendLineEntry(
"你手机里：${installedText(left, installedLeft)}" +
" | ${installedText(right, installedRight)}"
)
}
if (comparison.commonPermissions.isNotEmptyEntry() ||
comparison.onlyLeftPermissions.isNotEmptyEntry() ||
comparison.onlyRightPermissions.isNotEmptyEntry()
) {
sb.appendLineEntry()
sb.appendLineEntry("权限差在哪（目录里登记的原始权限名）：")
sb.appendLineEntry(
"· 两边都要：" +
comparison.commonPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
sb.appendLineEntry(
"· 只有 ${left.name} 要：" +
comparison.onlyLeftPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
sb.appendLineEntry(
"· 只有 ${right.name} 要：" +
comparison.onlyRightPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
} else if (left.permissions.isEmptyEntry() ||
right.permissions.isEmptyEntry()
) {
sb.appendLineEntry()
sb.appendLineEntry(
"权限：有一边目录里还没登记，比不了" +
"（没登记不等于不要权限）。"
)
}
sb.appendLineEntry()
sb.appendLineEntry("来源：")
sb.appendLineEntry("· ${left.name}：${sourceLine(left)}")
sb.appendLineEntry("· ${right.name}：${sourceLine(right)}")
sb.appendLineEntry("（✓ 表示这一项占优；来自 TuxunOpen 应用对比）")
return sb.toStringEntry().trimEndEntry()
}

/** Markdown table export; pipes in values are escaped. */
fun markdown(
left: CatalogApp,
right: CatalogApp,
installedLeft: InstalledInfo? = null,
installedRight: InstalledInfo? = null,
includeInstalled: Boolean = false,
exportedAtMillis: Long = nowMillisEntry(),
): String {
val comparison = compareAppsEntry(left, right)
fun cell(value: String): String =
value.replaceEntry("|", "\\|").replaceEntry("\n", " ")
val sb = StringBuilder()
sb.appendLineEntry("# 应用对比：${left.name} vs ${right.name}")
sb.appendLineEntry()
sb.appendLineEntry(
"导出时间：${formatDateTimeEntry(exportedAtMillis)}" +
"（TuxunOpen）"
)
sb.appendLineEntry()
sb.appendLineEntry("**小结**：${verdict(comparison)}$CAVEAT")
sb.appendLineEntry()
sb.appendLineEntry("- **${left.name}**：${left.intro}")
sb.appendLineEntry("- **${right.name}**：${right.intro}")
sb.appendLineEntry()
sb.appendLineEntry(
"| 项目 | ${cell(left.name)} | ${cell(right.name)} |"
)
sb.appendLineEntry("| --- | --- | --- |")
for (row in comparison.rows) {
if (row.key == "name") continue
val leftCell = cell(row.left) +
if (row.better == 1) " ✓" else ""
val rightCell = cell(row.right) +
if (row.better == -1) " ✓" else ""
sb.appendLineEntry(
"| ${cell(row.label)} | $leftCell | $rightCell |"
)
}
if (includeInstalled) {
sb.appendLineEntry(
"| 你手机里 | " +
"${cell(installedText(left, installedLeft))} | " +
"${cell(installedText(right, installedRight))} |"
)
}
if (comparison.commonPermissions.isNotEmptyEntry() ||
comparison.onlyLeftPermissions.isNotEmptyEntry() ||
comparison.onlyRightPermissions.isNotEmptyEntry()
) {
sb.appendLineEntry()
sb.appendLineEntry("## 权限差在哪")
sb.appendLineEntry()
sb.appendLineEntry(
"- 两边都要：" + comparison.commonPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
sb.appendLineEntry(
"- 只有 ${left.name} 要：" +
comparison.onlyLeftPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
sb.appendLineEntry(
"- 只有 ${right.name} 要：" +
comparison.onlyRightPermissions
.joinEntry("、").ifBlankDirect { "无"}
)
}
sb.appendLineEntry()
sb.appendLineEntry("## 来源")
sb.appendLineEntry()
sb.appendLineEntry("- ${left.name}：${sourceLine(left)}")
sb.appendLineEntry("- ${right.name}：${sourceLine(right)}")
sb.appendLineEntry()
sb.appendLineEntry("✓ 表示这一项占优。$CAVEAT")
return sb.toStringEntry().trimEndEntry()
}

private fun appJson(app: CatalogApp): JSONObject =
jsonObjectEntry()
.putEntry("id", app.id)
.putEntry("name", app.name)
.putEntry("author", app.author)
.putEntry("category", app.category)
.putEntry("intro", app.intro)
.putEntry("packageName", app.packageName)
.putEntry("license", app.license)
.putEntry("licenseName", licenseFullNameEntry(app.license))
.putEntry("sourceType", app.sourceType)
.putEntry("sourceLabel", app.sourceLabel)
.putEntry("sourceRepo", app.sourceRepo?: SharedJsonNull)
.putEntry("sourceUrl", app.sourceUrl?: SharedJsonNull)
.putEntry("version", app.version)
.putEntry("versionName", app.versionName)
.putEntry("versionCode", app.versionCode?: SharedJsonNull)
.putEntry("publishedAt", app.publishedAt?: SharedJsonNull)
.putEntry("apkSize", app.apkSize)
.putEntry("downloadPolicy", app.downloadPolicy)
.putEntry("stars", app.stars?: SharedJsonNull)
.putEntry("forks", app.forks?: SharedJsonNull)
.putEntry("quality", app.quality)
.putEntry("stale", app.stale)
.putEntry("permissions", jsonArrayEntry(app.permissions))

/** Machine-readable export; same facts as the text forms. */
fun json(
left: CatalogApp,
right: CatalogApp,
installedLeft: InstalledInfo? = null,
installedRight: InstalledInfo? = null,
includeInstalled: Boolean = false,
exportedAtMillis: Long = nowMillisEntry(),
): String {
val comparison = compareAppsEntry(left, right)
val (leftWins, rightWins) = winCountsAppCompareExportEntry(comparison)
val rows = jsonArrayOfEntry(comparison.rows) { row ->
jsonObjectEntry()
.putEntry("key", row.key)
.putEntry("label", row.label)
.putEntry("left", row.left)
.putEntry("right", row.right)
.putEntry("differs", row.differs)
.putEntry("better", row.better)
}
val root = jsonObjectEntry()
.putEntry("app", "TuxunOpen")
.putEntry("type", "app-compare")
.putEntry("version", 1)
.putEntry("exportedAt", exportedAtMillis)
.putEntry("caveat", CAVEAT)
.putEntry("verdict", verdict(comparison))
.putEntry("leftWins", leftWins)
.putEntry("rightWins", rightWins)
.putEntry("left", appJsonAppCompareExportEntry(left))
.putEntry("right", appJsonAppCompareExportEntry(right))
.putEntry("rows", rows)
.putEntry(
"permissions",
jsonObjectEntry()
.putEntry(
"common",
jsonArrayEntry(comparison.commonPermissions)
)
.putEntry(
"onlyLeft",
jsonArrayEntry(comparison.onlyLeftPermissions)
)
.putEntry(
"onlyRight",
jsonArrayEntry(comparison.onlyRightPermissions),
)
)
if (includeInstalled) {
root.putEntry(
"installed",
jsonObjectEntry()
.putEntry(
"left",
installedTextAppCompareExportEntry(left, installedLeft)
)
.putEntry(
"right",
installedTextAppCompareExportEntry(right, installedRight),
)
)
}
return root.toString(2)
}

private fun installedTextAppCompareExportEntry(
app: CatalogApp,
installed: InstalledInfo?,
): String =
installedText(app, installed = installed)

private fun appJsonAppCompareExportEntry(app: CatalogApp): JSONObject =
appJson(app)

private fun winCountsAppCompareExportEntry(comparison: AppComparison): Pair<Int, Int> =
winCounts(comparison)
}

// ---------------------------------------------------------------------
// 存储与流量月报 (storage & traffic monthly report)
// ---------------------------------------------------------------------

/** "2026-12" key for the calendar month containing [millis]. */
private inline fun monthKeyOf(millis: Long): String = formatCatalogMonthEntry(millis)

// Perf (v10.36.0): month names repeat across report
// rows and recompositions; remember each once
// computed, bounded, overlong junk never a key.
private val monthLabelCache =
    ConcurrentHashMap<String, String>(128)

private inline fun monthLabel(monthKey: String): String {
    if (monthKey.lengthEntry() > 16) return monthLabelRaw(monthKey)
    monthLabelCache[monthKey]?.letEntry { return it }
    val label = monthLabelRaw(monthKey)
    if (monthLabelCache.sizeEntry() > 128) {
        monthLabelCache.clearEntry()
    }
    monthLabelCache[monthKey] = label
    return label
}

/** "2026-12" -> "2026 年 12 月"; odd keys pass through. */
private inline fun monthLabelRaw(monthKey: String): String {
    val parts = monthKey.splitEntry('-')
    val year = parts.getOrNullEntry(0)?.toIntOrNullEntry()
    val month = parts.getOrNullEntry(1)?.toIntOrNullEntry()
    return if (year != null && month in 1..12) {
        "$year 年 $month 月"
    } else {
        monthKey
    }
}

/**
 * One month's storage footprint, sampled from [StorageUsage]
 * and kept so later months can be compared. [recordedAtMillis]
 * is the latest sample inside that month — for the current
 * month it moves every time a report is generated, for past
 * months it is whatever the last sample that month was. A
 * month with no snapshot honestly has none; the report says
 * so instead of back-filling today's numbers into the past.
 */
@Immutable
data class MonthlyStorageSnapshot(
    val monthKey: String,
    val recordedAtMillis: Long,
    val totalBytes: Long,
    val cacheBytes: Long,
    val offlineBytes: Long,
    val catalogCacheBytes: Long,
    val logBytes: Long,
    val recordsBytes: Long,
    val cleanableBytes: Long,
    val iconCacheCount: Int = 0,
    val offlinePackageCount: Int = 0,
    val partialCount: Int = 0,
    val downloadRecordCount: Int = 0,
) {
    val label get() = monthLabel(monthKey)

    companion object {
        /** Snapshot of a live [StorageUsage] at [nowMillis]. */
        fun fromUsage(
            usage: StorageUsage,
            nowMillis: Long = nowMillisEntry(),
        ): MonthlyStorageSnapshot = monthlyStorageSnapshotEntry(
            monthKey = monthKeyOfEntry(nowMillis),
            recordedAtMillis = nowMillis,
            totalBytes = usage.totalBytes,
            cacheBytes = usage.cacheBytes,
            offlineBytes = usage.offlineBytes,
            catalogCacheBytes = usage.catalogCacheBytes,
            logBytes = usage.logBytes,
            recordsBytes = usage.recordsBytes,
            cleanableBytes = usage.cleanableBytes,
            iconCacheCount = usage.iconCacheCount,
            offlinePackageCount = usage.offlinePackageCount,
            partialCount = usage.partialCount,
            downloadRecordCount = usage.downloadRecordCount
        )
    }
}

/**
 * Persisted monthly storage snapshots (newest month first,
 * capped). Included in the whole-store backup as the
 * "monthlyStorageSnapshots" section; importing merges by
 * month and keeps the newer sample of each month, so
 * re-importing the same backup adds nothing.
 */
internal object MonthlyStorageSnapshotStore {
    private const val PREFS = "tuxunopen-monthly-usage"
    private const val KEY = "storageSnapshots"
    private const val MAX_MONTHS = 24
    private const val MAX_IMPORT = 60

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same snapshots,
    // same order; callers only read the list.
    private class SnapshotsCache(
        val raw: String,
        val day: Long,
        val entries: List<MonthlyStorageSnapshot>
    )

    @Volatile
    private var snapshotsCache: SnapshotsCache? = null

    /** All snapshots, newest month first. */
    fun list(context: Context): List<MonthlyStorageSnapshot> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = snapshotsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            parseJsonArray(jsonArrayEntry(raw))
        } catch (_: Exception) {
            emptyListEntry()
        }
        snapshotsCache = SnapshotsCache(raw, day, parsed)
        return parsed
    }

    /**
     * Sample storage right now and store it under the current
     * month, replacing that month's earlier sample. Cheap
     * enough to call whenever a monthly report is shown; the
     * walk over cache files is the same one the storage page
     * already does.
     */
    internal fun recordNow(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
        liveUsage: StorageUsage? = null,
    ): MonthlyStorageSnapshot {
        // Perf (v10.18.0): the monthly report
        // already measured live storage for the
        // page, then recordNow walked the whole
        // cache again for the snapshot. Callers
        // that hold the live numbers pass them in
        // and the walk happens once; the snapshot
        // and the page now read the same numbers.
        val snapshot = MonthlyStorageSnapshot.fromUsage(
            liveUsage ?: StorageManager.usageStorageManagerEntry(context),
            nowMillis
        )
        // Perf (v6.61.0): concat + filter + sort +
        // take built several lists; collect once,
        // sort in place (stable, new sample first
        // on ties as before), trim. Same months.
        val next = arrayListEntry<MonthlyStorageSnapshot>()
        next.addEntry(snapshot)
        for (old in list(context)) {
            if (old.monthKey != snapshot.monthKey) {
                next.addEntry(old)
            }
        }
        next.sortByDescendingEntry { it.monthKey }
        if (next.sizeEntry() > MAX_MONTHS) {
            next.clearRangeEntry(MAX_MONTHS, next.sizeEntry())
        }
        persistMonthlyStorageSnapshotStoreEntry(context, next)
        return snapshot
    }

    fun clear(context: Context) {
        prefsMonthlyStorageSnapshotStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    private inline fun snapshotToJson(
        snapshot: MonthlyStorageSnapshot,
    ): JSONObject = jsonObjectEntry()
        .putEntry("monthKey", snapshot.monthKey)
        .putEntry("recordedAtMillis", snapshot.recordedAtMillis)
        .putEntry("totalBytes", snapshot.totalBytes)
        .putEntry("cacheBytes", snapshot.cacheBytes)
        .putEntry("offlineBytes", snapshot.offlineBytes)
        .putEntry("catalogCacheBytes", snapshot.catalogCacheBytes)
        .putEntry("logBytes", snapshot.logBytes)
        .putEntry("recordsBytes", snapshot.recordsBytes)
        .putEntry("cleanableBytes", snapshot.cleanableBytes)
        .putEntry("iconCacheCount", snapshot.iconCacheCount)
        .putEntry(
            "offlinePackageCount",
            snapshot.offlinePackageCount
        )
        .putEntry("partialCount", snapshot.partialCount)
        .putEntry("downloadRecordCount", snapshot.downloadRecordCount)

    private inline fun persist(
        context: Context,
        snapshots: List<MonthlyStorageSnapshot>,
    ) {
        if (snapshots.isEmptyEntry()) {
            clear(context)
            return
        }
        val arr = jsonArrayOfEntry(snapshots) { snapshotToJsonMonthlyStorageSnapshotStoreEntry(it) }
        prefsMonthlyStorageSnapshotStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { snapshotToJsonMonthlyStorageSnapshotStoreEntry(it) }
        return arr
    }

    /** Tolerant parse: junk rows dropped, sizes sanity-capped. */
    internal fun parseJsonArray(
        arr: JSONArray?,
    ): List<MonthlyStorageSnapshot> {
        if (arr == null) return emptyListEntry()
        val cap = 64L * 1024 * 1024 * 1024
        fun bytes(obj: JSONObject, key: String): Long =
            obj.optLongEntry(key).coerceInEntry(0L, cap)
        val byMonth = linkedHashMapEntry<String, MonthlyStorageSnapshot>()
        // Fail-safe (v10.1.0): newest sample wins per
        // month, so a far-future recordedAt would
        // block every real sample forever; drop it.
        val maxTime = nowMillisEntry() + 172_800_000L
        for (i in 0 until minEntry(arr.lengthEntry(), MAX_IMPORT)) {
            val obj = arr.optJSONObjectEntry(i) ?: continue
            val monthKey = obj.optStringEntry("monthKey").trimEntry()
            val recordedAt = obj.optLongEntry("recordedAtMillis")
            if (!isMonthKeyEntry(monthKey) ||
                recordedAt <= 0 || recordedAt > maxTime
            ) {
                continue
            }
            val snapshot = monthlyStorageSnapshotEntry(
                monthKey,
                recordedAtMillis = recordedAt,
                totalBytes = bytes(obj, "totalBytes"),
                cacheBytes = bytes(obj, "cacheBytes"),
                offlineBytes = bytes(obj, "offlineBytes"),
                catalogCacheBytes = bytes(obj, "catalogCacheBytes"),
                logBytes = bytes(obj, "logBytes"),
                recordsBytes = bytes(obj, "recordsBytes"),
                cleanableBytes = bytes(obj, "cleanableBytes"),
                iconCacheCount = obj.optIntEntry("iconCacheCount")
                    .coerceInEntry(0, 1_000_000),
                offlinePackageCount =
                    obj.optIntEntry("offlinePackageCount")
                        .coerceInEntry(0, 1_000_000),
                partialCount = obj.optIntEntry("partialCount")
                    .coerceInEntry(0, 1_000_000),
                downloadRecordCount =
                    obj.optIntEntry("downloadRecordCount")
                        .coerceInEntry(0, 1_000_000)
            )
            val existing = byMonth[monthKey]
            if (existing == null ||
                snapshot.recordedAtMillis >
                existing.recordedAtMillis
            ) {
                byMonth[monthKey] = snapshot
            }
        }
        // Perf (v6.61.0): collect, sort in place, trim.
        val months = arrayListEntry(byMonth.valuesEntry())
        months.sortByDescendingEntry { it.monthKey }
        if (months.sizeEntry() > MAX_MONTHS) {
            months.clearRangeEntry(MAX_MONTHS, months.sizeEntry())
        }
        return months
    }

    /**
     * Merge imported snapshots (backup restore) by month,
     * keeping the newer sample of each month. Returns how
     * many months were new or replaced by a newer sample.
     */
    internal fun mergeImported(
        context: Context,
        imported: List<MonthlyStorageSnapshot>,
    ): Int {
        if (imported.isEmptyEntry()) return 0
        // Perf (v6.65.0): associateBy + toMutableMap
        // copied twice; fill the map directly (later
        // duplicate month still wins).
        val byMonth =
            linkedHashMapEntry<String, MonthlyStorageSnapshot>((imported.sizeEntry() * 2).coerceAtMostEntry(512))
        for (snapshot in list(context)) {
            byMonth[snapshot.monthKey] = snapshot
        }
        var changed = 0
        for (snapshot in imported) {
            val existing = byMonth[snapshot.monthKey]
            if (existing == null ||
                snapshot.recordedAtMillis >
                existing.recordedAtMillis
            ) {
                byMonth[snapshot.monthKey] = snapshot
                changed++
            }
        }
        if (changed == 0) return 0
        // Perf (v6.61.0): collect, sort in place, trim.
        val months = arrayListEntry(byMonth.valuesEntry())
        months.sortByDescendingEntry { it.monthKey }
        if (months.sizeEntry() > MAX_MONTHS) {
            months.clearRangeEntry(MAX_MONTHS, months.sizeEntry())
        }
        persistMonthlyStorageSnapshotStoreEntry(context, months)
        return changed
    }

private fun snapshotToJsonMonthlyStorageSnapshotStoreEntry(
        snapshot: MonthlyStorageSnapshot,
    ): JSONObject =
snapshotToJson(snapshot)

private fun prefsMonthlyStorageSnapshotStoreEntry(context: Context) =
prefs(context)

private fun persistMonthlyStorageSnapshotStoreEntry(
        context: Context,
        snapshots: List<MonthlyStorageSnapshot>,
    ) =
persist(context = context, snapshots = snapshots)
}

/** One slice of a storage breakdown, chart-ready. */
@Immutable
data class StorageSlice(
    val key: String,
    val label: String,
    val bytes: Long,
    val count: Int,
    /** 0..100 of the total; slices honestly add up. */
    val percent: Double,
) {
    val percentLabel
        get() = formatPercentLabelEntry(percent)
}

/** Itemized slices of a live [StorageUsage], biggest first. */
private fun storageSlices(usage: StorageUsage): List<StorageSlice> {
    val total = usage.totalBytes
    fun slice(
        key: String,
        label: String,
        bytes: Long,
        count: Int,
    ): StorageSlice = StorageSlice(
        key,
        label,
        bytes = bytes.coerceAtLeastEntry(0L),
        count = count,
        percent = if (total > 0) {
            bytes.coerceAtLeastEntry(0L) * 100.0 / total
        } else {
            0.0
        }
    )
    // Perf (v6.61.0): sort the slice list in place
    // instead of sortedByDescending copying it.
    val slices = mutableListOfEntry(
        slice(
            "icons", "图标缓存",
            usage.iconCacheBytes, usage.iconCacheCount,
        ),
        slice(
            "other-cache", "其他缓存",
            usage.otherCacheBytes, 0,
        ),
        slice(
            "offline", "离线安装包",
            usage.offlinePackageBytes,
            usage.offlinePackageCount,
        ),
        slice(
            "partials", "没下完的包",
            usage.partialBytes, usage.partialCount,
        ),
        slice(
            "catalog", "目录缓存", usage.catalogCacheBytes, 0,
        ),
        slice("log", "日志", usage.logBytes, 0),
        slice(
            "records", "记录（设置/收藏/历史等）",
            usage.recordsBytes, usage.downloadRecordCount,
        )
    )
    slices.sortByLongDescendingEntry { it.bytes }
    return slices
}

/**
 * One calendar month of storage + traffic. Traffic figures
 * come from the download traffic log (real payload bytes,
 * per-network split is an estimate — see
 * [DownloadTrafficStore.ESTIMATE_NOTICE]); storage figures
 * come from that month's [MonthlyStorageSnapshot] when one
 * was sampled, plus the live [StorageUsage] for the current
 * month. [previousTrafficBytes] / [previousStorageBytes] are
 * the month before, for the "比上月" line; null storage means
 * no snapshot exists for that month, never zero.
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class MonthlyUsageReport(
    val monthKey: String,
    val isCurrentMonth: Boolean,
    // Traffic (download payload bytes logged that month).
    val trafficBytes: Long,
    val trafficCount: Int,
    val trafficSuccessCount: Int,
    val trafficSuccessBytes: Long,
    val trafficFailedBytes: Long,
    val wifiBytes: Long,
    val mobileBytes: Long,
    val ethernetBytes: Long,
    val vpnBytes: Long,
    val unknownNetworkBytes: Long,
    val byNetwork: List<TrafficBucket>,
    val byApp: List<TrafficBucket>,
    // traffic-top-rest (v10.491.0):
    // distinct app names behind byApp
    // before the top-10 trim, so the
    // board can state shown vs total
    // and the remainder aggregate.
    val byAppTotalCount: Int,
    /** Every day of the month, oldest first, zeros included. */
    val byDay: List<TrafficBucket>,
    val activeDays: Int,
    val largestDownload: DownloadTrafficEntry?,
    // Download records (the human history list) that month.
    val downloadRecordCount: Int,
    val downloadRecordSuccessCount: Int,
    // Storage: snapshot sampled that month, live usage if current.
    val storageSnapshot: MonthlyStorageSnapshot?,
    val liveStorage: StorageUsage?,
    // Month-before comparison; null = nothing to compare with.
    val previousTrafficBytes: Long?,
    val previousStorageBytes: Long?,
) {
    val label get() = monthLabel(monthKey)
    val isEmpty
        get() = trafficCount == 0 && downloadRecordCount == 0

    /** Storage total to headline: live for now, snapshot else. */
    val storageBytes: Long?
        get() = liveStorage?.totalBytes
            ?: storageSnapshot?.totalBytes

    val averageTrafficBytes
        get() = if (trafficCount > 0) {
            trafficBytes / trafficCount
        } else {
            0L
        }

    /** Traffic change vs last month, signed; null = no base. */
    val trafficDeltaBytes: Long?
        get() = previousTrafficBytes?.letEntry { trafficBytes - it }

    /** Storage change vs last month, signed; null = no base. */
    val storageDeltaBytes: Long?
        get() {
            val now = storageBytes ?: return null
            val before = previousStorageBytes ?: return null
            return now - before
        }

    private inline fun deltaText(delta: Long?): String = when {
        delta == null -> ""
        delta > 0 -> "，比上月多 ${formatTrafficSizeEntry(delta)}"
        delta < 0 ->
            "，比上月少 ${formatTrafficSizeEntry(-delta)}"
        else -> "，和上月一样"
    }

    /** One plain summary paragraph for the report header. */
    val summary: String
        get() {
            val sb = StringBuilder()
            sb.appendEntry(label)
            if (isCurrentMonth) sb.appendEntry("（还没过完）")
            if (trafficCount == 0) {
                sb.appendEntry("没有下载流量记录")
            } else {
                sb.appendEntry(
                    "一共下载了 $trafficCount 次、" +
                        formatTrafficSizeEntry(trafficBytes)
                )
                sb.appendEntry(deltaText(trafficDeltaBytes))
                sb.appendEntry(
                    "（Wi-Fi ${formatTrafficSizeEntry(wifiBytes)}，" +
                        "移动数据 " +
                        "${formatTrafficSizeEntry(mobileBytes)}）"
                )
            }
            sb.appendEntry('。')
            val storage = storageBytes
            if (storage != null) {
                sb.appendEntry(
                    "商店占了 ${formatTrafficSizeEntry(storage)}" +
                        deltaText(storageDeltaBytes) + "。"
                )
            } else {
                sb.appendEntry("这个月没留存储快照，占多少没法回看。")
            }
            if (trafficCount > 0) {
                sb.appendEntry(DownloadTrafficStore.ESTIMATE_NOTICE)
            }
            return sb.toStringEntry()
        }
}

/**
 * Builds monthly reports from the traffic log, download
 * records and storage snapshots. Pure builders take the lists;
 * the context forms read the stores and, for the current
 * month, sample storage first so the report (and later
 * months' comparisons) always have a snapshot to stand on.
 */
internal object MonthlyUsageReports {

    private inline fun monthStartMillis(monthKey: String): Long? =
        // Same strict parser as every other catalog date
        // (CatalogDate.kt): "2026-12" -> local midnight on
        // the 1st, anything malformed -> null.
        parseCatalogDateMillisEntry(monthKey.trimEntry() + "-01")

    /** Month key [monthsAgo] months before [nowMillis]'s month. */
    private fun monthKeyMonthsAgo(
        monthsAgo: Int,
        nowMillis: Long = nowMillisEntry(),
    ): String {
        val cal = sharedCalendarEntry()
        cal.timeInMillis = nowMillis
        cal.set(SharedCalendarDayOfMonth, 1)
        cal.addEntry(SharedCalendarMonth, -monthsAgo.coerceAtLeastEntry(0))
        return monthKeyOfEntry(cal.timeInMillis)
    }

    /**
     * Pure report for one "yyyy-MM" month. Entries outside the
     * month are ignored; the month before is derived from the
     * same lists/snapshots for the comparison line.
     */
    fun report(
        monthKey: String,
        traffic: List<DownloadTrafficEntry>,
        downloadRecords: List<DownloadRecord> = emptyListEntry(),
        snapshots: List<MonthlyStorageSnapshot> = emptyListEntry(),
        liveStorage: StorageUsage? = null,
        nowMillis: Long = nowMillisEntry(),
        topApps: Int = 10,
    ): MonthlyUsageReport {
        val start = monthStartMillis(monthKey)
            ?: throw illegalArgumentEntry(
                "月份不对：${monthKey.takeEntry(40)}"
            )
        val cal = sharedCalendarEntry()
        cal.timeInMillis = start
        val daysInMonth = cal.getActualMaximum(SharedCalendarDayOfMonth)
        cal.addEntry(SharedCalendarMonth, 1)
        val end = cal.timeInMillis
        cal.timeInMillis = start
        cal.addEntry(SharedCalendarMonth, -1)
        val prevStart = cal.timeInMillis
        val prevKey = monthKeyOfEntry(prevStart)

        val byDayMap = linkedHashMapEntry<String, TrafficBucket>()
        for (day in 1..daysInMonth) {
            val label = monthKey + "-${formatPad2Entry(day)}"
            byDayMap[label] = trafficBucketEntry(label, 0L, 0)
        }
        // Perf (v6.42.0): traffic used to be filtered twice
        // (this month + last month) and this month's entries
        // then re-scanned a dozen times (totals, success /
        // failure, five network kinds each filter+sumOf+
        // count, byApp groupBy, maxBy). One pass now splits
        // the months and accumulates everything; the
        // largest entry still keeps the first maximum, and
        // network/app ordering below is unchanged.
        var trafficBytes = 0L
        var trafficCount = 0
        var trafficSuccessCount = 0
        var trafficSuccessBytes = 0L
        var trafficFailedBytes = 0L
        var prevCount = 0
        var prevBytes = 0L
        var largestDownload: DownloadTrafficEntry? = null
        val networkBytes =
            longArrayEntry(TrafficNetworkKind.entries.sizeEntry())
        val networkCounts =
            intArrayEntry(TrafficNetworkKind.entries.sizeEntry())
        val appBuckets =
            linkedHashMapEntry<String, TrafficBucket>((traffic.sizeEntry() * 2).coerceAtMostEntry(512))
        for (entry in traffic) {
            if (entry.timeMillis in prevStart until start) {
                prevCount++
                prevBytes += entry.bytes
                continue
            }
            if (entry.timeMillis !in start until end) {
                continue
            }
            trafficCount++
            trafficBytes += entry.bytes
            if (entry.ok) {
                trafficSuccessCount++
                trafficSuccessBytes += entry.bytes
            } else {
                trafficFailedBytes += entry.bytes
            }
            networkBytes[entry.networkKind.ordinalEntry()] +=
                entry.bytes
            networkCounts[entry.networkKind.ordinalEntry()]++
            val appName = entry.appName.ifBlankDirect { entry.appId }
            val appBucket = appBuckets[appName]
            appBuckets[appName] = trafficBucketEntry(
                appName,
                (appBucket?.bytes ?: 0L) + entry.bytes,
                (appBucket?.count ?: 0) + 1
            )
            if (largestDownload == null ||
                entry.bytes > largestDownload.bytes
            ) {
                largestDownload = entry
            }
            val label = formatCatalogDayEntry(entry.timeMillis)
            val bucket = byDayMap[label] ?: continue
            byDayMap[label] = bucket.copy(
                bytes = bucket.bytes + entry.bytes,
                count = bucket.count + 1
            )
        }
        var recordCount = 0
        var recordSuccessCount = 0
        for (record in downloadRecords) {
            if (record.timeMillis in start until end) {
                recordCount++
                if (record.ok) recordSuccessCount++
            }
        }
        val snapshot = snapshots
            .firstEntry { it.monthKey == monthKey }
        val prevSnapshot = snapshots
            .firstEntry { it.monthKey == prevKey }
        val isCurrent = monthKey == monthKeyOfEntry(nowMillis)
        // Perf (v6.65.0): values.toList() + count{}
        // walked the day buckets twice; build the list
        // and count active days in one pass.
        val byDayList = arrayListEntry<TrafficBucket>(
            byDayMap.sizeEntry()
        )
        var activeDayCount = 0
        for (bucket in byDayMap.valuesEntry()) {
            byDayList.addEntry(bucket)
            if (bucket.count > 0) activeDayCount++
        }
        return MonthlyUsageReport(
            monthKey,
            isCurrentMonth = isCurrent,
            trafficBytes = trafficBytes,
            trafficCount = trafficCount,
            trafficSuccessCount = trafficSuccessCount,
            trafficSuccessBytes = trafficSuccessBytes,
            trafficFailedBytes = trafficFailedBytes,
            wifiBytes =
                networkBytes[SharedTrafficNetworkKindWifi.ordinalEntry()],
            mobileBytes =
                networkBytes[SharedTrafficNetworkKindMobile.ordinalEntry()],
            ethernetBytes = networkBytes[
                SharedTrafficNetworkKindEthernet.ordinalEntry()
            ],
            vpnBytes =
                networkBytes[SharedTrafficNetworkKindVpn.ordinalEntry()],
            unknownNetworkBytes = networkBytes[
                SharedTrafficNetworkKindUnknown.ordinalEntry()
            ],
            // Perf (v6.49.0): only used kinds are
            // collected, sorted in place (stable);
            // same buckets, same order.
            byNetwork = runEntry {
                val buckets = arrayListEntry<TrafficBucket>(TrafficNetworkKind.entries.sizeEntry())
                for (kind in TrafficNetworkKind.entries) {
                    val count = networkCounts[kind.ordinalEntry()]
                    if (count > 0) {
                        buckets.addEntry(
                            trafficBucketEntry(
                                label = kind.label,
                                bytes = networkBytes[
                                    kind.ordinalEntry()
                                ],
                                count = count,
                            )
                        )
                    }
                }
                buckets.sortByLongDescendingEntry { it.bytes }
                buckets
            },
            // Perf (v6.61.0): collect, sort in place,
            // trim. Same buckets.
            byApp = runEntry {
                val buckets = arrayListEntry(appBuckets.valuesEntry())
                buckets.sortWithEntry(
                    trafficBucketComparator
                )
                val cap = topApps.coerceAtLeastEntry(0)
                if (buckets.sizeEntry() > cap) {
                    buckets.clearRangeEntry(cap, buckets.sizeEntry())
                }
                buckets
            },
            byAppTotalCount = appBuckets.sizeEntry(),
            byDay = byDayList,
            activeDays = activeDayCount,
            largestDownload = largestDownload,
            downloadRecordCount = recordCount,
            downloadRecordSuccessCount = recordSuccessCount,
            storageSnapshot = snapshot,
            liveStorage = if (isCurrent) liveStorage else null,
            // No entries last month could mean "no downloads"
            // or "log did not exist yet"; only compare when
            // last month actually has traffic on record.
            previousTrafficBytes = if (prevCount == 0) {
                null
            } else {
                prevBytes
            },
            previousStorageBytes = prevSnapshot?.totalBytes
        )
    }

    /**
     * Report for the month [monthsAgo] back (0 = this month),
     * reading the live stores. The current month's storage is
     * sampled and stored first, so next month has a base.
     */
    fun report(
        context: Context,
        monthsAgo: Int = 0,
        nowMillis: Long = nowMillisEntry(),
    ): MonthlyUsageReport {
        val live = StorageManager.usageStorageManagerEntry(context)
        MonthlyStorageSnapshotStore.recordNowMonthlyStorageSnapshotStoreEntry(
            context, nowMillis, live
        )
        return report(
            monthKey = monthKeyMonthsAgoMonthlyUsageReportsEntry(monthsAgo, nowMillis),
            traffic = DownloadTrafficStore.listDownloadTrafficStoreEntry(context),
            downloadRecords = DownloadRecords.listDownloadRecordsEntry(context),
            snapshots = MonthlyStorageSnapshotStore.listMonthlyStorageSnapshotStoreEntry(context),
            liveStorage = live,
            nowMillis = nowMillis
        )
    }

    /**
     * The last [months] monthly reports, newest first — the
     * month-picker / trend list. Months with no traffic and
     * no snapshot still appear, honestly empty.
     */
    fun reports(
        context: Context,
        months: Int = 6,
        nowMillis: Long = nowMillisEntry(),
    ): List<MonthlyUsageReport> {
        val count = months.coerceInEntry(1, 24)
        val live = StorageManager.usageStorageManagerEntry(context)
        MonthlyStorageSnapshotStore.recordNowMonthlyStorageSnapshotStoreEntry(
            context, nowMillis, live
        )
        val traffic = DownloadTrafficStore.listDownloadTrafficStoreEntry(context)
        val records = DownloadRecords.listDownloadRecordsEntry(context)
        val snapshots = MonthlyStorageSnapshotStore.listMonthlyStorageSnapshotStoreEntry(context)
        // Perf (v6.65.0): range + map copied; build
        // the month reports directly. Same months.
        val out = arrayListEntry<MonthlyUsageReport>(count)
        for (ago in 0 until count) {
            out.addEntry(
                report(
                    monthKey = monthKeyMonthsAgoMonthlyUsageReportsEntry(
                        ago, nowMillis,
                    ),
                    traffic = traffic,
                    downloadRecords = records,
                    snapshots = snapshots,
                    liveStorage = live,
                    nowMillis = nowMillis,
                )
            )
        }
        return out
    }

    /** Plain-text monthly report for the share sheet. */
    internal fun exportText(report: MonthlyUsageReport): String {
        val sb = StringBuilder()
        sb.appendLineEntry("TuxunOpen 月报 · ${report.label}")
        sb.appendLineEntry(report.summary)
        sb.appendLineEntry()
        sb.appendLineEntry("流量（下载包的实际字节，按网络分是估算）")
        if (report.trafficCount == 0) {
            sb.appendLineEntry("  这个月没有下载记录。")
        } else {
            sb.appendLineEntry(
                "  合计：${formatTrafficSizeEntry(report.trafficBytes)}" +
                    "（${report.trafficCount} 次，成功 " +
                    "${report.trafficSuccessCount} 次，" +
                    "平均每次 " +
                    "${formatTrafficSizeEntry(report.averageTrafficBytes)}）"
            )
            for (bucket in report.byNetwork) {
                sb.appendLineEntry(
                    "  ${bucket.label}：" +
                        "${formatTrafficSizeEntry(bucket.bytes)}" +
                        "（${bucket.count} 次）"
                )
            }
            sb.appendLineEntry(
                "  有下载的日子：${report.activeDays} 天"
            )
            report.largestDownload?.letEntry { largest ->
                sb.appendLineEntry(
                    "  最大的一次：${largest.appName} " +
                        "${largest.version}，" +
                        formatTrafficSizeEntry(largest.bytes)
                )
            }
            if (report.byApp.isNotEmptyEntry()) {
                // traffic-top-rest
                // (v10.491.0): the export
                // lists the top 10; say so
                // and aggregate the rest.
                sb.appendLineEntry(
                    "  " + trafficExportTopTitleText(
                        report.byApp.sizeEntry(),
                        report.byAppTotalCount,
                    ) + "："
                )
                var shownBytes = 0L
                var shownTimes = 0
                for (bucket in report.byApp) {
                    shownBytes += bucket.bytes
                    shownTimes += bucket.count
                    sb.appendLineEntry(
                        "    ${bucket.label}：" +
                            "${formatTrafficSizeEntry(bucket.bytes)}" +
                            "（${bucket.count} 次）"
                    )
                }
                if (report.byAppTotalCount >
                    report.byApp.sizeEntry() &&
                    report.trafficBytes > 0L
                ) {
                    val restBytes =
                        report.trafficBytes - shownBytes
                    sb.appendLineEntry(
                        "    " + trafficRestText(
                            report.byAppTotalCount -
                                report.byApp.sizeEntry(),
                            formatTrafficSizeEntry(
                                restBytes
                            ),
                            report.trafficCount -
                                shownTimes,
                            ((restBytes * 100L +
                                report.trafficBytes / 2L) /
                                report.trafficBytes)
                                .toInt(),
                            "本月流量",
                        )
                    )
                }
            }
        }
        sb.appendLineEntry()
        sb.appendLineEntry("存储")
        val live = report.liveStorage
        val snapshot = report.storageSnapshot
        when {
            live != null -> {
                sb.appendLineEntry(
                    "  现在合计：" +
                        formatTrafficSizeEntry(live.totalBytes) +
                        "，一键能清 " +
                        formatTrafficSizeEntry(live.cleanableBytes)
                )
                for (slice in storageSlicesEntry(live)) {
                    if (slice.bytes <= 0) continue
                    sb.appendLineEntry(
                        "  ${slice.label}：" +
                            "${formatTrafficSizeEntry(slice.bytes)}" +
                            "（${slice.percentLabel}）"
                    )
                }
            }
            snapshot != null -> {
                sb.appendLineEntry(
                    "  月内快照合计：" +
                        formatTrafficSizeEntry(snapshot.totalBytes) +
                        "（${formatDateTimeEntry(snapshot.recordedAtMillis)}" +
                        " 采样）"
                )
                sb.appendLineEntry(
                    "  缓存 ${formatTrafficSizeEntry(snapshot.cacheBytes)}" +
                        "，离线包 " +
                        "${formatTrafficSizeEntry(snapshot.offlineBytes)}" +
                        "，目录缓存 " +
                        formatTrafficSizeEntry(
                            snapshot.catalogCacheBytes,
                        ) +
                        "，记录 " +
                        formatTrafficSizeEntry(snapshot.recordsBytes)
                )
            }
            else -> sb.appendLineEntry(
                "  这个月没留存储快照，占多少没法回看。"
            )
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** Machine-readable monthly report; same facts as text. */
    internal fun exportJson(report: MonthlyUsageReport): String {
        fun buckets(list: List<TrafficBucket>): JSONArray {
            val arr = jsonArrayOfEntry(list) { bucket ->
                    jsonObjectEntry()
                        .putEntry("label", bucket.label)
                        .putEntry("bytes", bucket.bytes)
                        .putEntry("count", bucket.count)
            }
            return arr
        }
        val storage = jsonObjectEntry()
        report.liveStorage?.letEntry { live ->
            storage.putEntry("liveTotalBytes", live.totalBytes)
            storage.putEntry("cleanableBytes", live.cleanableBytes)
            val slices = jsonArrayOfEntry(storageSlicesEntry(live)) { slice ->
                    jsonObjectEntry()
                        .putEntry("key", slice.key)
                        .putEntry("label", slice.label)
                        .putEntry("bytes", slice.bytes)
                        .putEntry("count", slice.count)
                        .putEntry("percent", slice.percent)
            }
            storage.putEntry("slices", slices)
        }
        report.storageSnapshot?.letEntry { snapshot ->
            storage.putEntry(
                "snapshot",
                jsonObjectEntry()
                    .putEntry("monthKey", snapshot.monthKey)
                    .putEntry(
                        "recordedAtMillis",
                        snapshot.recordedAtMillis
                    )
                    .putEntry("totalBytes", snapshot.totalBytes)
                    .putEntry("cacheBytes", snapshot.cacheBytes)
                    .putEntry("offlineBytes", snapshot.offlineBytes)
                    .putEntry(
                        "catalogCacheBytes",
                        snapshot.catalogCacheBytes
                    )
                    .putEntry("logBytes", snapshot.logBytes)
                    .putEntry("recordsBytes", snapshot.recordsBytes)
                    .putEntry("cleanableBytes", snapshot.cleanableBytes)
            )
        }
        return jsonObjectEntry()
            .putEntry("app", "TuxunOpen")
            .putEntry("type", "monthly-usage-report")
            .putEntry("version", 1)
            .putEntry("monthKey", report.monthKey)
            .putEntry("label", report.label)
            .putEntry("isCurrentMonth", report.isCurrentMonth)
            .putEntry("summary", report.summary)
            .putEntry(
                "estimateNotice",
                DownloadTrafficStore.ESTIMATE_NOTICE
            )
            .putEntry(
                "traffic",
                jsonObjectEntry()
                    .putEntry("totalBytes", report.trafficBytes)
                    .putEntry("count", report.trafficCount)
                    .putEntry("successCount", report.trafficSuccessCount)
                    .putEntry("successBytes", report.trafficSuccessBytes)
                    .putEntry("failedBytes", report.trafficFailedBytes)
                    .putEntry("wifiBytes", report.wifiBytes)
                    .putEntry("mobileBytes", report.mobileBytes)
                    .putEntry("ethernetBytes", report.ethernetBytes)
                    .putEntry("vpnBytes", report.vpnBytes)
                    .putEntry(
                        "unknownNetworkBytes",
                        report.unknownNetworkBytes
                    )
                    .putEntry("activeDays", report.activeDays)
                    .putEntry(
                        "previousTrafficBytes",
                        report.previousTrafficBytes
                            ?: SharedJsonNull
                    )
                    .putEntry("byNetwork", buckets(report.byNetwork))
                    .putEntry("byApp", buckets(report.byApp))
                    .putEntry("byDay", buckets(report.byDay))
            )
            .putEntry(
                "downloadRecords",
                jsonObjectEntry()
                    .putEntry("count", report.downloadRecordCount)
                    .putEntry(
                        "successCount",
                        report.downloadRecordSuccessCount,
                    )
            )
            .putEntry("storage", storage)
            .toString(2)
    }

private fun monthKeyMonthsAgoMonthlyUsageReportsEntry(
        monthsAgo: Int,
        nowMillis: Long = nowMillisEntry(),
    ): String =
monthKeyMonthsAgo(monthsAgo, nowMillis)
}

// ---------------------------------------------------------------------
// 桌面小部件数据 (home-screen widget: update count + recommendations)
// ---------------------------------------------------------------------

/** One app with an update waiting, widget-row ready. */
@Immutable
data class WidgetUpdateItem(
    val appId: String,
    val name: String,
    val packageName: String,
    val installedVersion: String,
    val catalogVersion: String,
    val apkSize: Long,
    val iconUrl: String?,
    /** User subscribed to this app's updates ("盯着它"). */
    val subscribed: Boolean = false,
) {
    /** "1.2.3 → 1.3.0 · 24.5 MB" row sub-line. */
    val subLabel
        get() = "$installedVersion → $catalogVersion" +
            if (apkSize > 0) " · ${formatSizeEntry(apkSize)}" else ""
}

/** One recommended app, widget-row ready. */
@Immutable
data class WidgetRecommendedItem(
    val appId: String,
    val name: String,
    val intro: String,
    val category: String,
    val versionName: String,
    val apkSize: Long,
    val iconUrl: String?,
    /** Why it was picked, plain words (recommendation engine). */
    val reason: String,
    val score: Int = 0,
) {
    /** "工具系统 · 12.0 MB" row sub-line. */
    val subLabel
        get() = category +
            if (apkSize > 0) " · ${formatSizeEntry(apkSize)}" else ""
}

/**
 * Everything a home-screen widget needs in one read: how many
 * updates are waiting (same rule as the updates-tab badge —
 * in-store, not ignored, catalog newer than installed), the
 * top few of them, and a few local recommendations. Built by
 * [WidgetDataProvider] from the local catalog (never the
 * network: a widget refresh must not spend traffic) and
 * persisted by [WidgetSnapshotStore] so the widget provider
 * can render without rescanning the phone.
 *
 * [catalogFetchedAtMillis] is when the catalog behind this
 * snapshot was fetched (0 = bundled fallback), so the widget
 * can honestly say how fresh its numbers are.
 */
@Immutable
data class WidgetSnapshot(
    val generatedAtMillis: Long,
    val catalogCount: Int,
    val catalogFetchedAtMillis: Long = 0L,
    val catalogOriginLabel: String = "",
    val installedCount: Int = 0,
    val updateCount: Int = 0,
    /** Updates the user chose to ignore; not in [updateCount]. */
    val ignoredUpdateCount: Int = 0,
    /** External-source updates; not counted, they update elsewhere. */
    val externalUpdateCount: Int = 0,
    /** Total bytes of the waiting updates (known sizes only). */
    val updateTotalBytes: Long = 0L,
    val updates: List<WidgetUpdateItem> = emptyListEntry(),
    val recommendations: List<WidgetRecommendedItem> = emptyListEntry(),
) {

    /** Big widget headline: "3 个应用有新版" / "都最新". */
    val headline
        get() = when {
            updateCount > 0 -> "$updateCount 个应用有新版"
            installedCount > 0 -> "都最新"
            else -> "TuxunOpen"
        }

    /** Widget sub-line under the headline. */
    val subHeadline
        get() = when {
            updateCount > 0 && updateTotalBytes > 0 ->
                "更新一共约 ${formatSizeEntry(updateTotalBytes)}，" +
                    "点开看看"
            updateCount > 0 -> "点开看看是哪些"
            recommendations.isNotEmptyEntry() ->
                "给你推荐了 ${recommendations.sizeEntry()} 个应用"
            catalogCount > 0 ->
                "目录里有 $catalogCount 个开源应用"
            else -> "打开商店看看"
        }

    /** Age of this snapshot at [nowMillis], never negative. */
    fun ageMillis(
        nowMillis: Long = nowMillisEntry(),
    ): Long = (nowMillis - generatedAtMillis).coerceAtLeastEntry(0L)

    /**
     * True when the snapshot is older than [maxAgeMillis]
     * (default 6 hours) and the widget should ask the app to
     * rebuild it instead of trusting the numbers blindly.
     */
    fun isStale(
        nowMillis: Long = nowMillisEntry(),
        maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS,
    ): Boolean =
        // Future guard (v10.31.0): a snapshot
        // stamped far in the future (bad
        // restore, clock moved) had age 0
        // forever and never rebuilt. Past the
        // same two-day allowance as other
        // stored times it counts as stale.
        generatedAtMillis - nowMillis >
            172_800_000L ||
            ageMillis(nowMillis) > maxAgeMillis

    companion object {
        const val DEFAULT_MAX_AGE_MILLIS = 6L * 60 * 60 * 1000

        /** Empty snapshot for "never built yet" rendering. */
        fun empty(
            nowMillis: Long = nowMillisEntry(),
        ): WidgetSnapshot = widgetSnapshotEntry(
            generatedAtMillis = nowMillis,
            catalogCount = 0
        )

fun emptyWidgetSnapshotEntry(
            nowMillis: Long = nowMillisEntry(),
        ): WidgetSnapshot =
empty(nowMillis)
}
}

/**
 * Persisted last widget snapshot (one JSON object). Derived
 * cache only — see the file header for why it stays out of
 * the backup. Reading is tolerant: a corrupt or future-shape
 * value reads as null and the widget rebuilds.
 */
internal object WidgetSnapshotStore {
    private const val PREFS = "tuxunopen-widget"
    private const val KEY = "snapshot"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    // Perf (v10.20.0): every read re-parsed the
    // stored snapshot JSON (widget page, widget
    // provider refresh). One cache keyed by the raw
    // string serves repeat reads; saving a fresh
    // snapshot or clearing changes the raw and
    // re-parses. Same snapshot; callers only read.
    private class LoadCache(
        val raw: String,
        val snapshot: WidgetSnapshot?
    )

    @Volatile
    private var loadCache: LoadCache? = null

    /** The stored snapshot, or null when never built/corrupt. */
    fun load(context: Context): WidgetSnapshot? {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return null
        val cached = loadCache
        if (cached != null && cached.raw == raw) {
            return cached.snapshot
        }
        val parsed = try {
            parseJson(jsonObjectEntry(raw))
        } catch (_: Exception) {
            null
        }
        loadCache = LoadCache(raw, parsed)
        return parsed
    }

    internal fun save(context: Context, snapshot: WidgetSnapshot) {
        prefsWidgetSnapshotStoreEntry(context).editEntry()
            .putStringEntry(KEY, toJson(snapshot).toStringEntry())
            .applyEntry()
    }

    fun clear(context: Context) {
        prefsWidgetSnapshotStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    internal fun toJson(snapshot: WidgetSnapshot): JSONObject {
        val updates = jsonArrayOfEntry(snapshot.updates) { item ->
                jsonObjectEntry()
                    .putEntry("appId", item.appId)
                    .putEntry("name", item.name)
                    .putEntry("packageName", item.packageName)
                    .putEntry("installedVersion", item.installedVersion)
                    .putEntry("catalogVersion", item.catalogVersion)
                    .putEntry("apkSize", item.apkSize)
                    .putEntry("iconUrl", item.iconUrl ?: SharedJsonNull)
                    .putEntry("subscribed", item.subscribed)
        }
        val recommendations = jsonArrayOfEntry(snapshot.recommendations) { item ->
                jsonObjectEntry()
                    .putEntry("appId", item.appId)
                    .putEntry("name", item.name)
                    .putEntry("intro", item.intro)
                    .putEntry("category", item.category)
                    .putEntry("versionName", item.versionName)
                    .putEntry("apkSize", item.apkSize)
                    .putEntry("iconUrl", item.iconUrl ?: SharedJsonNull)
                    .putEntry("reason", item.reason)
                    .putEntry("score", item.score)
        }
        return jsonObjectEntry()
            .putEntry("version", 1)
            .putEntry("generatedAtMillis", snapshot.generatedAtMillis)
            .putEntry("catalogCount", snapshot.catalogCount)
            .putEntry(
                "catalogFetchedAtMillis",
                snapshot.catalogFetchedAtMillis
            )
            .putEntry("catalogOriginLabel", snapshot.catalogOriginLabel)
            .putEntry("installedCount", snapshot.installedCount)
            .putEntry("updateCount", snapshot.updateCount)
            .putEntry("ignoredUpdateCount", snapshot.ignoredUpdateCount)
            .putEntry(
                "externalUpdateCount",
                snapshot.externalUpdateCount
            )
            .putEntry("updateTotalBytes", snapshot.updateTotalBytes)
            .putEntry("updates", updates)
            .putEntry("recommendations", recommendations)
    }

    /** Tolerant parse; null when the shape is not a snapshot. */
    internal fun parseJson(root: JSONObject?): WidgetSnapshot? {
        if (root == null) return null
        val generatedAt = root.optLongEntry("generatedAtMillis")
        if (generatedAt <= 0) return null
        // Future clamp (v10.31.0): see
        // isStale; a far-future stamp is a
        // corrupt snapshot, rebuild instead.
        if (generatedAt > nowMillisEntry() +
            172_800_000L
        ) return null
        val updates = arrayListEntry<WidgetUpdateItem>()
        val updatesArr = root.optJSONArrayEntry("updates")
        if (updatesArr != null) {
            for (i in 0 until minEntry(updatesArr.lengthEntry(), 50)) {
                val obj = updatesArr.optJSONObjectEntry(i) ?: continue
                val appId = obj.optStringEntry("appId").trimEntry()
                if (appId.isBlankEntry()) continue
                updates.addEntry(
                    widgetUpdateItemEntry(
                        appId = appId.takeEntry(128),
                        name = obj.optStringEntry("name").takeEntry(200),
                        packageName = obj.optStringEntry("packageName")
                            .takeEntry(200),
                        installedVersion =
                            obj.optStringEntry("installedVersion")
                                .takeEntry(64),
                        catalogVersion =
                            obj.optStringEntry("catalogVersion")
                                .takeEntry(64),
                        apkSize = obj.optLongEntry("apkSize")
                            .coerceInEntry(0L, 8_589_934_592L),
                        iconUrl = obj.optStringEntry("iconUrl")
                            .takeEntry(2048)
                            .takeIfEntry { it.isNotBlankEntry() },
                        subscribed = obj.optBooleanEntry("subscribed"),
                    )
                )
            }
        }
        val recommendations = arrayListEntry<WidgetRecommendedItem>()
        val recArr = root.optJSONArrayEntry("recommendations")
        if (recArr != null) {
            for (i in 0 until minEntry(recArr.lengthEntry(), 50)) {
                val obj = recArr.optJSONObjectEntry(i) ?: continue
                val appId = obj.optStringEntry("appId").trimEntry()
                if (appId.isBlankEntry()) continue
                recommendations.addEntry(
                    widgetRecommendedItemEntry(
                        appId = appId.takeEntry(128),
                        name = obj.optStringEntry("name").takeEntry(200),
                        intro = obj.optStringEntry("intro").takeEntry(300),
                        category = obj.optStringEntry("category")
                            .takeEntry(100),
                        versionName = obj.optStringEntry("versionName")
                            .takeEntry(64),
                        apkSize = obj.optLongEntry("apkSize")
                            .coerceInEntry(0L, 8_589_934_592L),
                        iconUrl = obj.optStringEntry("iconUrl")
                            .takeEntry(2048)
                            .takeIfEntry { it.isNotBlankEntry() },
                        reason = obj.optStringEntry("reason").takeEntry(300),
                        score = obj.optIntEntry("score")
                            .coerceInEntry(-1_000_000, 1_000_000),
                    )
                )
            }
        }
        return widgetSnapshotEntry(
            generatedAtMillis = generatedAt,
            catalogCount = root.optIntEntry("catalogCount")
                .coerceInEntry(0, 1_000_000),
            catalogFetchedAtMillis =
                root.optLongEntry("catalogFetchedAtMillis")
                    .coerceInEntry(
                        0L,
                        nowMillisEntry() +
                            172_800_000L,
                    ),
            catalogOriginLabel =
                root.optStringEntry("catalogOriginLabel").takeEntry(100),
            installedCount = root.optIntEntry("installedCount")
                .coerceInEntry(0, 1_000_000),
            updateCount = root.optIntEntry("updateCount")
                .coerceInEntry(0, 1_000_000),
            ignoredUpdateCount = root.optIntEntry("ignoredUpdateCount")
                .coerceInEntry(0, 1_000_000),
            externalUpdateCount =
                root.optIntEntry("externalUpdateCount")
                    .coerceInEntry(0, 1_000_000),
            updateTotalBytes = root.optLongEntry("updateTotalBytes")
                .coerceInEntry(0L, 429_496_729_600L),
            updates = updates,
            recommendations = recommendations
        )
    }

private fun prefsWidgetSnapshotStoreEntry(context: Context) =
prefs(context)
}

/**
 * Builds [WidgetSnapshot]s. The pure [build] takes the catalog,
 * installed map and recommendations; the context forms read
 * the local catalog (cache or bundled fallback, never the
 * network), scan installed state once, run the local
 * recommendation engine on the user's own signals, and can
 * persist the result for the widget provider.
 */
object WidgetDataProvider {

    /**
     * Pure build. Update counting matches the updates tab:
     * in-store apps only, ignored updates excluded (counted
     * separately), external-source updates counted separately.
     * Waiting updates sort subscribed-first, then newest
     * release, then name. [recommendations] pass through in
     * engine order, capped at [recommendationLimit].
     */
    fun build(
        apps: List<CatalogApp>,
        installed: Map<String, InstalledInfo>,
        ignoredIds: Set<String> = emptySetEntry(),
        subscribedIds: Set<String> = emptySetEntry(),
        recommendations: List<AppRecommendation> = emptyListEntry(),
        catalogFetchedAtMillis: Long = 0L,
        catalogOriginLabel: String = "",
        updateLimit: Int = 5,
        recommendationLimit: Int = 3,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot {
        var ignoredCount = 0
        var externalCount = 0
        val waiting = arrayListEntry<Pair<CatalogApp, InstalledInfo>>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            val info = installed[app.id] ?: continue
            if (!hasUpdateEntry(app, info)) continue
            when {
                app.isExternal -> externalCount++
                app.id in ignoredIds -> ignoredCount++
                else -> waiting.addEntry(app to info)
            }
        }
        // Perf (v6.61.0): waiting is our own list;
        // sort it in place. Same widget order.
        waiting.sortWithEntry(
            compareByDescending<Pair<CatalogApp, InstalledInfo>> {
                it.firstEntry().id in subscribedIds
            }.thenByDescending {
                it.firstEntry().publishedAt ?: ""
            }.thenBy(SharedCaseInsensitiveOrder) {
                it.firstEntry().name
            }.thenBy { it.firstEntry().id }
        )
        return widgetSnapshotEntry(
            generatedAtMillis = nowMillis,
            catalogCount = apps.sizeEntry(),
            catalogFetchedAtMillis = catalogFetchedAtMillis,
            catalogOriginLabel = catalogOriginLabel,
            installedCount = installed.sizeEntry(),
            updateCount = waiting.sizeEntry(),
            ignoredUpdateCount = ignoredCount,
            externalUpdateCount = externalCount,
            updateTotalBytes = runEntry {
                // Perf (v6.65.0): sumOf lambda pass; add
                // directly. Same total.
                var total = 0L
                for (pair in waiting) {
                    total += pair.firstEntry().apkSize
                        .coerceAtLeastEntry(0L)
                }
                total
            },
            // Perf (v6.61.0): take + map copied the
            // widget rows; build capped rows directly.
            updates = runEntry {
                val rows = arrayListEntry<WidgetUpdateItem>(waiting.sizeEntry())
                val cap = updateLimit.coerceAtLeastEntry(0)
                for ((app, info) in waiting) {
                    if (rows.sizeEntry() >= cap) break
                    rows.addEntry(
                        widgetUpdateItemEntry(
                        appId = app.id,
                        name = app.name,
                        packageName = app.packageName,
                        installedVersion =
                            info.versionName?.takeIfEntry {
                                it.isNotBlankEntry()
                            } ?: "版本未知",
                        catalogVersion = app.versionName,
                        apkSize = app.apkSize,
                        iconUrl = app.iconUrl,
                        subscribed = app.id in subscribedIds,
                        )
                    )
                }
                rows
            },
            recommendations = runEntry {
                val rows = arrayListEntry<WidgetRecommendedItem>(recommendations.sizeEntry())
                val cap = recommendationLimit.coerceAtLeastEntry(0)
                for (item in recommendations) {
                    if (rows.sizeEntry() >= cap) break
                    rows.addEntry(
                        widgetRecommendedItemEntry(
                        appId = item.app.id,
                        name = item.app.name,
                        intro = item.app.intro,
                        category = item.app.category,
                        versionName = item.app.versionName,
                        apkSize = item.app.apkSize,
                        iconUrl = item.app.iconUrl,
                        reason = item.primaryReason,
                        score = item.score,
                        )
                    )
                }
                rows
            }
        )
    }

    /**
     * Build from a catalog the caller already has (the app's
     * live state, a fresh fetch...). Scans installed packages
     * once and reuses that scan for the recommendation
     * signals. Does not persist; see [refreshAndStore].
     */
    fun snapshot(
        context: Context,
        apps: List<CatalogApp>,
        catalogFetchedAtMillis: Long = 0L,
        catalogOriginLabel: String = "",
        updateLimit: Int = 5,
        recommendationLimit: Int = 3,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot {
        val installed = AppHealthCheck.installedByIdAppHealthCheckEntry(context, apps)
        val signals = RecommendationSignals(
            favoriteIds = FavoritesStore.loadFavoritesStoreEntry(context),
            ratings = runEntry {
                // Perf (v6.65.0): filter + associate
                // copied twice; fill the map directly
                // (later duplicate id still wins).
                val out = linkedHashMapEntry<String, Int>()
                for (note in PersonalNotesStore
                    .list(context)) {
                    if (note.hasRating) {
                        out[note.appId] = note.rating
                    }
                }
                out
            },
            installedIds = installed.keysEntry(),
            recentlyViewedIds = RecentlyViewedStore.listRecentlyViewedStoreEntry(context)
        )
        val recommendations = LocalRecommendationEngine.recommendLocalRecommendationEngineEntry(
            apps = apps,
            signals = signals,
            limit = recommendationLimit.coerceAtLeastEntry(0),
            nowMillis = nowMillis,
        ).items
        return build(
            apps = apps,
            installed = installed,
            ignoredIds = IgnoredUpdatesStore.listIgnoredUpdatesStoreEntry(context),
            subscribedIds = UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context),
            recommendations = recommendations,
            catalogFetchedAtMillis = catalogFetchedAtMillis,
            catalogOriginLabel = catalogOriginLabel,
            updateLimit = updateLimit,
            recommendationLimit = recommendationLimit,
            nowMillis = nowMillis
        )
    }

    /**
     * Build from the local catalog only (cache, else bundled
     * fallback) — the widget-provider path. Never touches the
     * network, so a widget refresh costs no traffic and works
     * in offline mode; the snapshot carries the catalog's
     * fetch time so staleness stays visible.
     */
    private fun snapshotFromLocalCatalog(
        context: Context,
        updateLimit: Int = 5,
        recommendationLimit: Int = 3,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot {
        val local = CatalogRepository.loadLocalCatalogRepositoryEntry(context)
        return snapshot(
            context,
            apps = local.catalog.apps,
            catalogFetchedAtMillis = local.fetchedAtMillis,
            catalogOriginLabel = local.sourceLabel,
            updateLimit = updateLimit,
            recommendationLimit = recommendationLimit,
            nowMillis = nowMillis
        )
    }

    /**
     * Rebuild from the local catalog and persist for the
     * widget provider. Call after a catalog refresh, after
     * installs/updates finish, and when favorites change;
     * returns the snapshot that was stored.
     */
    // Serialize (v10.31.0): refresh, widget
    // broadcast, installer return and the
    // widget page could all rebuild at once -
    // several whole-catalog scans in parallel
    // and an older snapshot saving after a
    // newer one. Callers are all off the main
    // thread; queueing keeps the last caller
    // reading the newest local catalog.
    private val refreshLock = Any()

    internal fun refreshAndStore(
        context: Context,
        updateLimit: Int = 5,
        recommendationLimit: Int = 3,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot = synchronizedEntry(refreshLock) {
        val snapshot = snapshotFromLocalCatalog(
            context,
            updateLimit,
            recommendationLimit,
            nowMillis
        )
        WidgetSnapshotStore.saveWidgetSnapshotStoreEntry(context, snapshot)
        snapshot
    }

    /**
     * What the widget should render right now: the stored
     * snapshot when it is still fresh, otherwise a rebuild
     * (which is also stored). A stored snapshot from a
     * catalog that has since been refreshed is rebuilt too
     * when the caller passes the newer fetch time.
     */
    fun current(
        context: Context,
        maxAgeMillis: Long = WidgetSnapshot.DEFAULT_MAX_AGE_MILLIS,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot {
        val stored = WidgetSnapshotStore.loadWidgetSnapshotStoreEntry(context)
        if (stored != null &&
            !stored.isStale(nowMillis, maxAgeMillis)
        ) {
            return stored
        }
        return refreshAndStore(context, nowMillis = nowMillis)
    }
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val trafficBucketComparator =
    compareByDescending<TrafficBucket> { it.bytes }
        .thenBy { it.label }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private fun monthlyStorageSnapshotDirect(
    monthKey: String,
    recordedAtMillis: Long,
    totalBytes: Long,
    cacheBytes: Long,
    offlineBytes: Long,
    catalogCacheBytes: Long,
    logBytes: Long,
    recordsBytes: Long,
    cleanableBytes: Long,
    iconCacheCount: Int = 0,
    offlinePackageCount: Int = 0,
    partialCount: Int = 0,
    downloadRecordCount: Int = 0,
): MonthlyStorageSnapshot = MonthlyStorageSnapshot(monthKey, recordedAtMillis, totalBytes, cacheBytes, offlineBytes, catalogCacheBytes, logBytes, recordsBytes, cleanableBytes, iconCacheCount, offlinePackageCount, partialCount, downloadRecordCount)

private fun widgetUpdateItemDirect(
    appId: String,
    name: String,
    packageName: String,
    installedVersion: String,
    catalogVersion: String,
    apkSize: Long,
    iconUrl: String?,
    subscribed: Boolean = false,
): WidgetUpdateItem = WidgetUpdateItem(appId, name, packageName, installedVersion, catalogVersion, apkSize, iconUrl, subscribed)

private inline fun widgetRecommendedItemDirect(
    appId: String,
    name: String,
    intro: String,
    category: String,
    versionName: String,
    apkSize: Long,
    iconUrl: String?,
    reason: String,
    score: Int = 0,
): WidgetRecommendedItem = WidgetRecommendedItem(appId, name, intro, category, versionName, apkSize, iconUrl, reason, score)

private fun widgetSnapshotDirect(
    generatedAtMillis: Long,
    catalogCount: Int,
    catalogFetchedAtMillis: Long = 0L,
    catalogOriginLabel: String = "",
    installedCount: Int = 0,
    updateCount: Int = 0,
    ignoredUpdateCount: Int = 0,
    externalUpdateCount: Int = 0,
    updateTotalBytes: Long = 0L,
    updates: List<WidgetUpdateItem> = emptyListEntry(),
    recommendations: List<WidgetRecommendedItem> = emptyListEntry(),
): WidgetSnapshot = WidgetSnapshot(generatedAtMillis, catalogCount, catalogFetchedAtMillis, catalogOriginLabel, installedCount, updateCount, ignoredUpdateCount, externalUpdateCount, updateTotalBytes, updates, recommendations)

internal inline fun monthKeyOfDirect(millis: Long): String =
    monthKeyOf(millis)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun MonthlyStorageSnapshotStore.listMonthlyStorageSnapshotStoreEntry(context: Context): List<MonthlyStorageSnapshot> =
    list(context = context)

private inline fun MonthlyStorageSnapshotStore.recordNowMonthlyStorageSnapshotStoreEntry(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
        liveUsage: StorageUsage? = null,
    ): MonthlyStorageSnapshot =
    recordNow(context, nowMillis, liveUsage)

internal inline fun MonthlyStorageSnapshotStore.exportJsonArrayMonthlyStorageSnapshotStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun MonthlyStorageSnapshotStore.parseJsonArrayMonthlyStorageSnapshotStoreEntry(
        arr: JSONArray?,
    ): List<MonthlyStorageSnapshot> =
    parseJsonArray(arr)

internal inline fun MonthlyStorageSnapshotStore.mergeImportedMonthlyStorageSnapshotStoreEntry(
        context: Context,
        imported: List<MonthlyStorageSnapshot>,
    ): Int =
    mergeImported(context, imported)

internal inline fun MonthlyUsageReports.reportsMonthlyUsageReportsEntry(
        context: Context,
        months: Int = 6,
        nowMillis: Long = nowMillisEntry(),
    ): List<MonthlyUsageReport> =
    reports(context, months, nowMillis)

internal inline fun MonthlyUsageReports.exportTextMonthlyUsageReportsEntry(report: MonthlyUsageReport): String =
    exportText(report = report)

internal inline fun WidgetSnapshotStore.loadWidgetSnapshotStoreEntry(context: Context): WidgetSnapshot? =
    load(context = context)

private inline fun WidgetSnapshotStore.saveWidgetSnapshotStoreEntry(context: Context, snapshot: WidgetSnapshot) =
    save(context = context, snapshot = snapshot)

internal inline fun WidgetDataProvider.refreshAndStoreWidgetDataProviderEntry(
        context: Context,
        updateLimit: Int = 5,
        recommendationLimit: Int = 3,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot =
    refreshAndStore(context, updateLimit, recommendationLimit, nowMillis)

internal inline fun WidgetDataProvider.currentWidgetDataProviderEntry(
        context: Context,
        maxAgeMillis: Long = WidgetSnapshot.DEFAULT_MAX_AGE_MILLIS,
        nowMillis: Long = nowMillisEntry(),
    ): WidgetSnapshot =
    current(context, maxAgeMillis, nowMillis)

internal inline fun storageSlicesEntry(usage: StorageUsage): List<StorageSlice> =
storageSlices(usage)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun monthKeyOfEntry(millis: Long): String =
    monthKeyOfDirect(millis)

private fun monthlyStorageSnapshotEntry(
    monthKey: String,
    recordedAtMillis: Long,
    totalBytes: Long,
    cacheBytes: Long,
    offlineBytes: Long,
    catalogCacheBytes: Long,
    logBytes: Long,
    recordsBytes: Long,
    cleanableBytes: Long,
    iconCacheCount: Int = 0,
    offlinePackageCount: Int = 0,
    partialCount: Int = 0,
    downloadRecordCount: Int = 0,
): MonthlyStorageSnapshot =
    monthlyStorageSnapshotDirect(monthKey, recordedAtMillis, totalBytes, cacheBytes, offlineBytes, catalogCacheBytes, logBytes, recordsBytes, cleanableBytes, iconCacheCount, offlinePackageCount, partialCount, downloadRecordCount)

private inline fun widgetRecommendedItemEntry(
    appId: String,
    name: String,
    intro: String,
    category: String,
    versionName: String,
    apkSize: Long,
    iconUrl: String?,
    reason: String,
    score: Int = 0,
): WidgetRecommendedItem =
    widgetRecommendedItemDirect(appId, name, intro, category, versionName, apkSize, iconUrl, reason, score)

private fun widgetSnapshotEntry(
    generatedAtMillis: Long,
    catalogCount: Int,
    catalogFetchedAtMillis: Long = 0L,
    catalogOriginLabel: String = "",
    installedCount: Int = 0,
    updateCount: Int = 0,
    ignoredUpdateCount: Int = 0,
    externalUpdateCount: Int = 0,
    updateTotalBytes: Long = 0L,
    updates: List<WidgetUpdateItem> = emptyListEntry(),
    recommendations: List<WidgetRecommendedItem> = emptyListEntry(),
): WidgetSnapshot =
    widgetSnapshotDirect(generatedAtMillis, catalogCount, catalogFetchedAtMillis, catalogOriginLabel, installedCount, updateCount, ignoredUpdateCount, externalUpdateCount, updateTotalBytes, updates, recommendations)

private fun widgetUpdateItemEntry(
    appId: String,
    name: String,
    packageName: String,
    installedVersion: String,
    catalogVersion: String,
    apkSize: Long,
    iconUrl: String?,
    subscribed: Boolean = false,
): WidgetUpdateItem =
    widgetUpdateItemDirect(appId, name, packageName, installedVersion, catalogVersion, apkSize, iconUrl, subscribed)
