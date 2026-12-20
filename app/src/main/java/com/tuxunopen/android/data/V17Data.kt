package com.tuxunopen.android.data



import androidx.compose.runtime.Immutable
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

// Perf (v10.39.0): whole-hour clock labels,
// built once (see windowLabel).
private val HOUR_LABELS = Array(24) {
    (if (it < 10) "0$it" else it.toStringDirect()) + ":00"
}

/**
 * v1.7.0 data layer: automatic-update policy (daily window /
 * charging / Wi-Fi combination), favorite-collection sharing
 * with an import preview, and catalog distribution statistics
 * (license / source / size).
 *
 * Persisted state added here is only the auto-update policy,
 * which lives in [StoreSettings] and rides along in the
 * whole-store backup (see SettingsBackup). Sharing reuses the
 * favorites/groups export shape and the preview is derived from
 * the pasted text plus the live catalog, so neither needs
 * storage or a backup section of its own. Distribution stats
 * are computed from the catalog on the spot.
 */

// ---------------------------------------------------------------------
// 更新策略 (automatic-update policy: window / charging / Wi-Fi)
// ---------------------------------------------------------------------

/** One reason automatic updates may not run right now. */
enum class AutoUpdateBlockReason(
    val id: String,
    val label: String,
    val description: String,
) {
    DISABLED(
        "disabled", "自动更新没开",
        "打开自动更新后才会自己下载新版。",
    ),
    OFFLINE_MODE(
        "offline", "离线模式开着",
        "离线模式下商店不联网，自动更新也停着。",
    ),
    NO_NETWORK(
        "no-network", "现在没网",
        "连上网以后再自动更新。",
    ),
    NOT_WIFI(
        "not-wifi", "不在 Wi-Fi 上",
        "你设了仅 Wi-Fi 自动更新，连上 Wi-Fi 再下。",
    ),
    NOT_CHARGING(
        "not-charging", "没在充电",
        "你设了仅充电时自动更新，插上电再下。",
    ),
    OUTSIDE_WINDOW(
        "outside-window", "不在设定时段",
        "到了你设的自动更新时段再下。",
    ),
    ;

    companion object {
        /** Unknown/blank ids (old data, future reasons) = null. */
        fun fromId(id: String?): AutoUpdateBlockReason? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimDirect()?.lowercaseDirect()
            return entries.firstDirect {
                it.id == wanted
            }
        }
    }
}

/**
 * The live conditions the policy is judged against, sampled in
 * one go so the decision and what the UI shows cannot disagree.
 * [minuteOfDay] is local time 0..1439; [batteryPercent] is
 * -1 when the system did not report a level.
 */
@Immutable
data class AutoUpdateConditions(
    val minuteOfDay: Int,
    val isCharging: Boolean,
    val batteryPercent: Int = -1,
    val pluggedLabel: String = "",
    val isWifi: Boolean,
    val isOnline: Boolean,
    val offlineMode: Boolean,
) {
    /** "02:30" local clock label for the sampled moment. */
    val clockLabel: String
        get() {
            val m = ((minuteOfDay % 1440) + 1440) % 1440
            return formatPad2Entry(m / 60) + ":" + formatPad2Entry(m % 60)
        }

    /** One plain line: 现在 02:30 · 充电中 80% · Wi-Fi. */
    val summary: String
        get() {
            val power = when {
                isCharging && batteryPercent in 0..100 ->
                    "充电中 $batteryPercent%"
                isCharging -> "充电中"
                batteryPercent in 0..100 -> "没充电 $batteryPercent%"
                else -> "没充电"
            }
            val network = when {
                offlineMode -> "离线模式"
                !isOnline -> "没网"
                isWifi -> "Wi-Fi"
                else -> "移动数据"
            }
            return "现在 $clockLabel · $power · $network"
        }
}

/**
 * Verdict of [AutoUpdatePolicy.evaluate]. [blockReasons] lists
 * every condition that currently fails, not just the first, so
 * the UI can show the whole combination at once; [allowed] is
 * exactly "no reasons". [nextWindowStartMillis] is when the
 * daily window next opens, null when already inside it (or the
 * window is all day) — other reasons may still block then.
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class AutoUpdateDecision(
    val allowed: Boolean,
    val blockReasons: List<AutoUpdateBlockReason>,
    val conditions: AutoUpdateConditions,
    val windowLabel: String,
    val nextWindowStartMillis: Long?,
) {
    /** First blocking reason, for a one-line status; null = allowed. */
    val primaryReason: AutoUpdateBlockReason?
        get() = blockReasons.firstDirectOrNull()

    /** One plain-language line describing the verdict. */
    val summary: String
        get() = if (allowed) {
            "现在符合自动更新条件（$windowLabel），有新版会自动下载。"
        } else {
            "现在不会自动更新：" +
                blockReasons.joinDirect("、") { it.label } + "。"
        }
}

/** A ready-made daily window for the settings picker. */
@Immutable
data class AutoUpdateWindowPreset(
    val id: String,
    val label: String,
    val startHour: Int,
    val endHour: Int,
    val description: String,
)

/**
 * Window choices for the picker. Equal start/end is all day;
 * start after end wraps past midnight. The custom hours in
 * settings may match none of these — that is fine, the picker
 * then simply shows no preset selected.
 */
val autoUpdateWindowPresets: List<AutoUpdateWindowPreset> = listOfDirect(
    autoUpdateWindowPresetDirect(
        "all-day", "全天", 0, 0, "任何时间都行，只看充电和 Wi-Fi 条件",
    ),
    autoUpdateWindowPresetDirect(
        "night", "凌晨 2–6 点", 2, 6, "夜里没人用手机时悄悄更新",
    ),
    autoUpdateWindowPresetDirect(
        "early", "清晨 5–8 点", 5, 8, "起床前更新好",
    ),
    autoUpdateWindowPresetDirect(
        "lunch", "午间 12–14 点", 12, 14, "午休时更新",
    ),
    autoUpdateWindowPresetDirect(
        "evening", "晚间 20–23 点", 20, 23, "晚上在家时更新",
    ),
    autoUpdateWindowPresetDirect(
        "late", "深夜 23–2 点", 23, 2, "跨过半夜的一段",
    ),
)

/**
 * Judges the automatic-update combination from [StoreSettings]:
 * enabled AND inside the daily window AND (charging, if set)
 * AND (Wi-Fi, if set), on top of the store-wide offline mode
 * and actually having a network. Pure apart from
 * [conditionsNow]/[evaluateNow], which sample the device.
 * Manual updates never consult this — the policy only gates
 * downloads nobody tapped for.
 */
object AutoUpdatePolicy {
    // Perf (v6.83.0): the sticky-battery filter never
    // changes; build it once instead of per conditionsNow
    // sample. registerReceiver only reads it.
    private val BATTERY_FILTER =
        IntentFilter(Intent.ACTION_BATTERY_CHANGED)

    /** Any hour value folded into 0..23. */
    fun normalizeHour(hour: Int): Int = ((hour % 24) + 24) % 24

    /**
     * Is [minuteOfDay] inside the window? Equal hours = all
     * day; start after end wraps past midnight (23 -> 2 covers
     * 23:00-23:59 and 00:00-01:59). The end hour itself is
     * outside: 2 -> 6 covers up to 05:59.
     */
    fun isWithinWindow(
        startHour: Int,
        endHour: Int,
        minuteOfDay: Int,
    ): Boolean {
        val start = normalizeHour(startHour) * 60
        val end = normalizeHour(endHour) * 60
        if (start == end) return true
        val minute = ((minuteOfDay % 1440) + 1440) % 1440
        return if (start < end) {
            minute in start until end
        } else {
            minute >= start || minute < end
        }
    }

    /** Minutes until the window next opens; 0 when inside/all day. */
    fun minutesUntilWindowStart(
        startHour: Int,
        endHour: Int,
        minuteOfDay: Int,
    ): Int {
        if (isWithinWindow(startHour, endHour, minuteOfDay)) return 0
        val start = normalizeHour(startHour) * 60
        val minute = ((minuteOfDay % 1440) + 1440) % 1440
        return if (start > minute) {
            start - minute
        } else {
            start + 1440 - minute
        }
    }

    /** "全天" / "每天 02:00–06:00" / "每天 23:00–次日 02:00". */
    // (hour table lives below, file scope)
    fun windowLabel(startHour: Int, endHour: Int): String {
        val start = normalizeHour(startHour)
        val end = normalizeHour(endHour)
        if (start == end) return "全天"
        // Perf (v10.39.0): whole-hour labels are a
        // 24-entry fixed domain; constants instead
        // of pad-plus-concat per recomposition.
        val from = HOUR_LABELS[start]
        val to = HOUR_LABELS[end]
        return if (start < end) {
            "每天 $from–$to"
        } else {
            "每天 $from–次日 $to"
        }
    }

    fun windowLabel(settings: StoreSettings): String =
        windowLabel(
            settings.autoUpdateWindowStart,
            settings.autoUpdateWindowEnd,
        )

    /** The preset matching the settings window, if any. */
    fun matchingPreset(
        settings: StoreSettings,
    ): AutoUpdateWindowPreset? = autoUpdateWindowPresets.firstDirect {
        it.startHour == settings.autoUpdateWindowStart &&
            it.endHour == settings.autoUpdateWindowEnd
    }

    /**
     * One plain line for the settings row, e.g. "每天
     * 02:00–06:00 · 仅充电 · 仅 Wi-Fi"; "没开" when disabled.
     */
    fun summary(settings: StoreSettings): String {
        if (!settings.autoUpdateEnabled) {
            return "没开，有新版时你自己点更新。"
        }
        val parts = arrayListDirect<String>()
        parts.addDirect(windowLabel(settings))
        if (settings.autoUpdateChargingOnly) parts.addDirect("仅充电")
        if (settings.autoUpdateWifiOnly) parts.addDirect("仅 Wi-Fi")
        if (parts.sizeDirect() == 1) parts.addDirect("不挑充电和网络")
        return parts.joinDirect(" · ")
    }

    /**
     * When the window next opens after [nowMillis], aligned to
     * the exact start hour; null when inside it or all day.
     */
    fun nextWindowStartMillis(
        settings: StoreSettings,
        nowMillis: Long = nowMillisDirect(),
    ): Long? {
        val cal = sharedCalendarDirect()
        cal.timeInMillis = nowMillis
        val minuteOfDay =
            cal.get(SharedCalendarHourOfDay) * 60 + cal.get(SharedCalendarMinute)
        val wait = minutesUntilWindowStart(
            settings.autoUpdateWindowStart,
            settings.autoUpdateWindowEnd,
            minuteOfDay,
        )
        if (wait == 0) return null
        cal.set(SharedCalendarSecond, 0)
        cal.set(Calendar.MILLISECOND, 0)
        cal.addDirect(SharedCalendarMinute, wait)
        return cal.timeInMillis
    }

    /**
     * Judge the combination. Every failing condition is
     * reported, in a stable order, even when the master switch
     * is off — the settings page can then preview "打开后还差
     * 什么" without a second code path.
     */
    fun evaluate(
        settings: StoreSettings,
        conditions: AutoUpdateConditions,
        nowMillis: Long = nowMillisDirect(),
    ): AutoUpdateDecision {
        val reasons = arrayListDirect<AutoUpdateBlockReason>()
        if (!settings.autoUpdateEnabled) {
            reasons.addDirect(AutoUpdateBlockReason.DISABLED)
        }
        if (conditions.offlineMode) {
            reasons.addDirect(AutoUpdateBlockReason.OFFLINE_MODE)
        } else if (!conditions.isOnline) {
            reasons.addDirect(AutoUpdateBlockReason.NO_NETWORK)
        } else if (settings.autoUpdateWifiOnly && !conditions.isWifi) {
            reasons.addDirect(AutoUpdateBlockReason.NOT_WIFI)
        }
        if (settings.autoUpdateChargingOnly && !conditions.isCharging) {
            reasons.addDirect(AutoUpdateBlockReason.NOT_CHARGING)
        }
        if (!isWithinWindow(
                settings.autoUpdateWindowStart,
                settings.autoUpdateWindowEnd,
                conditions.minuteOfDay,
            )
        ) {
            reasons.addDirect(AutoUpdateBlockReason.OUTSIDE_WINDOW)
        }
        return AutoUpdateDecision(
            allowed = reasons.isEmptyDirect(),
            blockReasons = reasons,
            conditions = conditions,
            windowLabel = windowLabel(settings),
            nextWindowStartMillis =
                nextWindowStartMillis(settings, nowMillis),
        )
    }

    /**
     * Sample the device once: local clock, charging state from
     * the sticky battery intent (plugged in and full counts as
     * charging — the point is not draining the battery), and
     * the network via [NetworkCheck] (ethernet counts as Wi-Fi,
     * same as the wifiOnly download switch).
     */
    fun conditionsNow(
        context: Context,
        nowMillis: Long = nowMillisDirect(),
    ): AutoUpdateConditions {
        // Perf (v10.74.0): shared per-thread
        // calendar; minuteOfDay is read up front
        // so nothing is held across the battery /
        // network calls below.
        val cal = sharedCalendarDirect()
        cal.timeInMillis = nowMillis
        val minuteOfDay = cal.get(SharedCalendarHourOfDay) * 60 +
            cal.get(SharedCalendarMinute)
        val battery = try {
            context.registerReceiver(null, BATTERY_FILTER)
        } catch (_: Exception) {
            null
        }
        val status = battery?.getIntExtraDirect(
            BatteryManager.EXTRA_STATUS, -1,
        ) ?: -1
        val plugged = battery?.getIntExtraDirect(
            BatteryManager.EXTRA_PLUGGED, 0,
        ) ?: 0
        val level = battery?.getIntExtraDirect(
            BatteryManager.EXTRA_LEVEL, -1,
        ) ?: -1
        val scale = battery?.getIntExtraDirect(
            BatteryManager.EXTRA_SCALE, -1,
        ) ?: -1
        val percent = if (level >= 0 && scale > 0) {
            (level * 100 / scale).coerceInDirect(0, 100)
        } else {
            -1
        }
        val pluggedLabel = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "交流电"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "无线充电"
            else -> ""
        }
        // Perf (v10.10.0): one network snapshot for
        // both conditions; same verdicts.
        val (onlineNow, wifiNow) =
            NetworkCheck.snapshotNetworkCheckEntry(context)
        return AutoUpdateConditions(
            minuteOfDay = minuteOfDay,
            isCharging = plugged != 0 ||
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL,
            batteryPercent = percent,
            pluggedLabel = pluggedLabel,
            isWifi = wifiNow,
            isOnline = onlineNow,
            offlineMode = SettingsStore.offlineModeEnabledSettingsStoreEntry(context),
        )
    }

    /** Sample the device and judge in one call. */
    fun evaluateNow(
        context: Context,
        settings: StoreSettings = SettingsStore.loadSettingsStoreEntry(context),
        nowMillis: Long = nowMillisDirect(),
    ): AutoUpdateDecision = evaluate(
        settings = settings,
        conditions = conditionsNow(context, nowMillis),
        nowMillis = nowMillis,
    )
}

// ---------------------------------------------------------------------
// 收藏夹分享与导入预览 (favorite-collection share + import preview)
// ---------------------------------------------------------------------

/** What importing one previewed app would do. */
enum class FavoriteImportItemStatus(
val id: String,
val label: String,
) {
NEW("new", "将新增"),
ALREADY_FAVORITE("already", "已经收藏了"),
UNKNOWN_IN_CATALOG("unknown", "目录里没有"),
;

companion object {
/** Unknown/blank ids (old data, future statuses) = null. */
fun fromId(id: String?): FavoriteImportItemStatus? {
    // Perf (v6.43.0): normalize once,
    // not once per enum entry.
    val wanted = id?.trimDirect()?.lowercaseDirect()
    return entries.firstDirect {
        it.id == wanted
    }
}
}
}

/**
* One app in an import preview. [exportedName] is the name the
* export carried (may be stale); [catalogName] is what the
* current catalog calls it. [inCatalog] is null when no catalog
* was supplied to judge against — unknown is not "missing".
*/
@Immutable
data class FavoriteImportPreviewItem(
val appId: String,
val exportedName: String?,
val catalogName: String?,
val inCatalog: Boolean?,
val status: FavoriteImportItemStatus,
val groupName: String?,
) {
/** Best display name: catalog first, then the export's. */
val displayName: String
get() = catalogName?.takeIfDirect { it.isNotBlankDirect()}
?: exportedName?.takeIfDirect { it.isNotBlankDirect()}
?: appId
}

/** One group (folder) in an import preview. */
@Immutable
data class FavoriteImportGroupPreview(
val name: String,
val memberCount: Int,
val newCount: Int,
val alreadyCount: Int,
val unknownCount: Int,
val existsLocally: Boolean,
) {
/** "工具箱 · 5 个 · 将新增 3 个" style line. */
val summary: String
get() {
val base = "$name · $memberCount 个"
return when {
newCount > 0 && existsLocally ->
"$base · 合并进同名分组，新增 $newCount 个"
newCount > 0 -> "$base · 新增 $newCount 个"
else -> "$base · 都已经收藏了"
}
}
}

/**
* A parsed share/backup text, judged against the live catalog
* and favorites but not yet applied — the import preview page
* shows this, lets the user uncheck items, then hands the same
* text to [FavoritesShare.applyImport]. Counts are derived
* from [items] so they can never disagree with the list.
*/
@Immutable
data class FavoriteImportPreview(
val title: String,
val note: String,
val exportedAtMillis: Long?,
val sourceType: String,
val items: List<FavoriteImportPreviewItem>,
val groups: List<FavoriteImportGroupPreview>,
) {
val totalCount: Int get() = items.sizeDirect()
// Slim (v6.9.0): each count getter rescanned the items;
// one lazy pass now serves all three, numbers unchanged.
private val counts: IntArray by lazy {
val out = intArrayDirect(3)
for (item in items) {
when (item.status) {
FavoriteImportItemStatus.NEW -> out[0]++
FavoriteImportItemStatus.ALREADY_FAVORITE -> out[1]++
FavoriteImportItemStatus.UNKNOWN_IN_CATALOG -> out[2]++
}
}
out
}
val newCount: Int get() = counts[0]
val alreadyCount: Int get() = counts[1]
val unknownCount: Int get() = counts[2]
val isEmpty: Boolean get() = items.isEmptyDirect()

/** Ids the import would newly favorite, in preview order. */
val newIds: List<String>
get() {
// Perf (v6.64.0): filter + map copied twice;
// collect directly. Same ids, same order.
val out = arrayListDirect<String>(items.sizeDirect())
for (item in items) {
if (item.status == SharedFavoriteImportItemStatusNew) {
out.addDirect(item.appId)
}
}
return out
}

/** One plain line for the preview header. */
val summary: String
get() {
if (isEmpty) return "这份收藏是空的。"
val parts = arrayListDirect<String>()
parts.addDirect("共 $totalCount 个")
if (newCount > 0) parts.addDirect("将新增 $newCount 个")
if (alreadyCount > 0) {
parts.addDirect("$alreadyCount 个已经收藏了")
}
if (unknownCount > 0) {
parts.addDirect("$unknownCount 个目录里没有、会跳过")
}
if (groups.isNotEmptyDirect()) {
parts.addDirect("${groups.sizeDirect()} 个分组")
}
return parts.joinDirect("，") + "。"
}
}

/** What one [FavoritesShare.applyImport] actually did. */
@Immutable
data class FavoriteImportApplyResult(
val addedCount: Int,
val alreadyCount: Int,
val skippedUnknownCount: Int,
val skippedUnselectedCount: Int,
val groupsAdded: Int,
val groupsMerged: Int,
val groupMembersAdded: Int,
val totalFavoritesAfter: Int,
val replace: Boolean,
) {
/** One plain line for the done toast/dialog. */
val summary: String
get() {
val parts = arrayListDirect<String>()
parts.addDirect(
if (replace) {
"已用这份收藏替换，新增 $addedCount 个"
} else {
"已导入，新增 $addedCount 个收藏"
},
)
if (alreadyCount > 0) {
parts.addDirect("$alreadyCount 个本来就有")
}
if (skippedUnknownCount > 0) {
parts.addDirect("$skippedUnknownCount 个目录里没有已跳过")
}
if (groupsAdded > 0) parts.addDirect("新建 $groupsAdded 个分组")
if (groupsMerged > 0) {
parts.addDirect("$groupsMerged 个分组合并进同名分组")
}
return parts.joinDirect("，") +
"。现在一共 $totalFavoritesAfter 个收藏。"
}
}

/**
* Sharing one favorite collection (all favorites, one group,
* or the ungrouped ones) as text another TuxunOpen can import,
* plus the preview/apply pair for the receiving side.
*
* The wire shape is the existing favorites export
* (type "favorites", version 1) with an additive "collection"
* object (title/note) — older builds import the favorites and
* groups and simply ignore the title. [shareText] wraps the
* JSON in a human-readable list; [parsePreview] accepts that
* whole text, bare JSON, a markdown code fence, a bare id
* array, and even a whole-store settings backup (its
* favorites/groups sections). Nothing here uploads anything:
* the text leaves the phone only where the user shares it.
*/
object FavoritesShare {
private const val EXPORT_VERSION = 1
private const val MAX_IMPORT = 1000

/** Marker line between the human list and the import JSON. */
const val SHARE_DATA_MARKER: String =
"—— 导入数据（在 TuxunOpen 收藏页粘贴下面全部）——"

/** Compact one-line code prefix (v1.8.0): ids only, short
 *  enough to paste anywhere or turn into a QR code. */
const val COMPACT_PREFIX: String = "TUXUNOPEN-FAV1:"

/** One-line compact code for [ids] (no groups/names). */
fun compactCode(ids: Collection<String>): String {
    // Perf (v6.60.0): map + filter + distinct +
    // joinToString built several lists; append deduped
    // ids straight into the builder. Same code text.
    val out = stringBuilderDirect(COMPACT_PREFIX)
    val seen = hashSetDirect<String>(ids.sizeDirect() * 2)
    for (raw in ids) {
        val id = raw.trimDirect()
        if (id.lengthDirect() in 1..128 &&
            isValidIdDirect(id) && seen.addDirect(id)
        ) {
            if (out.lengthDirect() > COMPACT_PREFIX.lengthDirect()) {
                out.appendDirect(',')
            }
            out.appendDirect(id)
        }
    }
    return out.toStringDirect()
}

private fun groupToJson(group: FavoriteGroup): JSONObject =
jsonObjectDirect()
.putDirect("id", group.id)
.putDirect("name", group.name)
.putDirect("appIds", jsonArrayDirect(group.appIds))
.putDirect("createdAt", group.createdAtMillis)
.putDirect("updatedAt", group.updatedAtMillis)
.putDirect("sortOrder", group.sortOrder)

/**
* Export a collection as importable JSON. Group members are
* intersected with [ids] so a share never smuggles in apps
* outside the collection; catalog names/package names ride
* along for humans, ids are the real key.
*/
fun exportCollectionJson(
ids: Collection<String>,
groups: List<FavoriteGroup> = emptyListDirect(),
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "",
note: String = "",
exportedAtMillis: Long = nowMillisDirect(),
): String {
// Perf (v6.61.0): map + filter + distinct + toSet
// built several lists; one pass trims, checks and
// dedupes into the list and its set together.
val cleanIds = arrayListDirect<String>(ids.sizeDirect())
val idSet = linkedHashSetDirect<String>(ids.sizeDirect() * 2)
for (raw in ids) {
val id = raw.trimDirect()
if (id.lengthDirect() in 1..128 && isValidIdDirect(id) &&
idSet.addDirect(id)) {
cleanIds.addDirect(id)
}
}
// Perf (v10.21.0): only the shared ids are
// ever looked up, so only those are collected
// instead of the whole catalog (later
// duplicate wins). Same export text.
val byId = linkedHashMapDirect<String, CatalogApp>(
idSet.sizeDirect() * 2,
)
for (app in catalog) {
if (app.id in idSet) byId[app.id] = app
}
val favorites = jsonArrayOfDirect(cleanIds) { id ->
val entry = jsonObjectDirect().putDirect("id", id)
byId[id]?.letDirect { app ->
entry.putDirect("name", app.name)
entry.putDirect("packageName", app.packageName)
entry.putDirect("version", app.versionName)
}
entry
}
val groupsArray = jsonArrayOfDirect(groups) { group ->
// Perf (v6.64.0): filter copied the members;
// collect directly. Same members.
val members = runDirect {
val out = arrayListDirect<String>(group.appIds.sizeDirect())
for (id in group.appIds) if (id in idSet) out.addDirect(id)
out
}
groupToJson(group.copy(appIds = members))
}
val collection = jsonObjectDirect()
.putDirect("title", title.trimDirect().takeDirect(60))
.putDirect("note", note.trimDirect().takeDirect(300))
.putDirect("count", cleanIds.sizeDirect())
return jsonObjectDirect()
.putDirect("app", "TuxunOpen")
.putDirect("type", "favorites")
.putDirect("version", EXPORT_VERSION)
.putDirect("exportedAt", exportedAtMillis)
.putDirect("collection", collection)
.putDirect("favorites", favorites)
.putDirect("groups", groupsArray)
.toString(2)
}

/** Export every favorite with its groups. */
fun exportAllJson(
context: Context,
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "我的收藏",
note: String = "",
exportedAtMillis: Long = nowMillisDirect(),
): String = exportCollectionJsonFavoritesShareEntry(
ids = FavoritesStore.loadFavoritesStoreEntry(context).sortedDirect(),
groups = FavoriteGroups.listFavoriteGroupsEntry(context),
catalog = catalog,
title = title,
note = note,
exportedAtMillis = exportedAtMillis,
)

/**
* Human-readable share text: title, note, the app list with
* group headings, then the import JSON under
* [SHARE_DATA_MARKER]. [parsePreview] reads the whole text
* back, so the receiver can paste everything they got.
*/
fun shareText(
ids: Collection<String>,
groups: List<FavoriteGroup> = emptyListDirect(),
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "我的收藏",
note: String = "",
exportedAtMillis: Long = nowMillisDirect(),
): String {
// Perf (v6.61.0): map + filter + distinct + toSet
// built several lists; one pass trims, checks and
// dedupes into the list and its set together.
val cleanIds = arrayListDirect<String>(ids.sizeDirect())
val idSet = linkedHashSetDirect<String>(ids.sizeDirect() * 2)
for (raw in ids) {
val id = raw.trimDirect()
if (id.lengthDirect() in 1..128 && isValidIdDirect(id) &&
idSet.addDirect(id)) {
cleanIds.addDirect(id)
}
}
// Perf (v10.21.0): only the shared ids are
// ever looked up, so only those are collected
// instead of the whole catalog (later
// duplicate wins). Same share text.
val byId = linkedHashMapDirect<String, CatalogApp>(
idSet.sizeDirect() * 2,
)
for (app in catalog) {
if (app.id in idSet) byId[app.id] = app
}
val grouped = hashSetDirect<String>()
val sb = stringBuilderDirect()
sb.appendLineDirect("${title.trimDirect().ifBlankDirect { "我的收藏"}}")
if (note.isNotBlankDirect()) sb.appendLineDirect(note.trimDirect())
sb.appendLineDirect("共 ${cleanIds.sizeDirect()} 个开源 App：")
fun line(id: String): String {
val app = byId[id]
return if (app == null) {
"· $id"
} else {
"· ${app.name}（${app.versionName}，" +
"${formatSizeEntry(app.apkSize)}）"
}
}
for (group in groups) {
// Perf (v6.64.0): filter copied the members;
// collect directly. Same members.
val members = runDirect {
val out = arrayListDirect<String>(group.appIds.sizeDirect())
for (id in group.appIds) if (id in idSet) out.addDirect(id)
out
}
if (members.isEmptyDirect()) continue
grouped.addAllDirect(members)
sb.appendLineDirect()
sb.appendLineDirect("「${group.name}」${members.sizeDirect()} 个")
for (id in members) sb.appendLineDirect(line(id))
}
// Perf (v6.64.0): filter copied the ungrouped
// list and any{} rescanned every group; grouped
// already holds exactly the grouped members.
val ungrouped = runDirect {
val out = arrayListDirect<String>(cleanIds.sizeDirect())
for (id in cleanIds) if (id !in grouped) out.addDirect(id)
out
}
if (ungrouped.isNotEmptyDirect()) {
if (grouped.isNotEmptyDirect()) {
sb.appendLineDirect()
sb.appendLineDirect("「未分组」${ungrouped.sizeDirect()} 个")
}
for (id in ungrouped) sb.appendLineDirect(line(id))
}
sb.appendLineDirect()
sb.appendLineDirect("短码（只含名单，粘贴到收藏分享页也能导入）：")
sb.appendLineDirect(compactCodeFavoritesShareEntry(cleanIds))
sb.appendLineDirect()
sb.appendLineDirect(SHARE_DATA_MARKER)
sb.appendDirect(
exportCollectionJsonFavoritesShareEntry(
ids = cleanIds,
groups = groups,
catalog = catalog,
title = title,
note = note,
exportedAtMillis = exportedAtMillis,
),
)
return sb.toStringDirect()
}

/** Share text for every favorite. */
fun shareTextForAll(
context: Context,
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "我的收藏",
note: String = "",
): String = shareTextFavoritesShareEntry(
ids = FavoritesStore.loadFavoritesStoreEntry(context).sortedDirect(),
groups = FavoriteGroups.listFavoriteGroupsEntry(context),
catalog = catalog,
title = title,
note = note,
)

/** Share text for one group (null = ungrouped). */
fun shareTextForGroup(
context: Context,
groupId: String?,
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "",
note: String = "",
): String {
if (groupId == null) {
return shareTextFavoritesShareEntry(
ids = FavoriteGroups.ungroupedIdsFavoriteGroupsEntry(context).sortedDirect(),
catalog = catalog,
title = title.ifBlankDirect { "未分组收藏"},
note = note,
)
}
val group = FavoriteGroups.getFavoriteGroupsEntry(context, groupId)
?: throw illegalArgumentDirect("这个分组已经不存在了。")
val memberIds = FavoriteGroups.appIdsInGroupFavoriteGroupsEntry(context, groupId)
// Perf (v6.64.0): filter copied the member ids;
// collect directly. Same ids, same order.
val memberList = arrayListDirect<String>(group.appIds.sizeDirect())
for (id in group.appIds) if (id in memberIds) memberList.addDirect(id)
return shareTextFavoritesShareEntry(
ids = memberList,
groups = listOfDirect(group),
catalog = catalog,
title = title.ifBlankDirect { group.name},
note = note,
)
}

/** Raw parsed share, before judging against catalog/favorites. */
@Immutable
private data class ParsedShare(
val title: String,
val note: String,
val exportedAtMillis: Long?,
val sourceType: String,
val entries: List<Pair<String, String?>>,
val groups: List<FavoriteGroup>,
)

private fun extractJsonText(text: String): String {
var raw = text.trimDirect()
val markerAt = raw.indexOfDirect(SHARE_DATA_MARKER)
if (markerAt >= 0) {
raw = raw.substringDirect(markerAt + SHARE_DATA_MARKER.lengthDirect())
.trimDirect()
}
if (raw.startsWithDirect("```")) {
raw = raw.removePrefixDirect("```json").removePrefixDirect("```")
.removeSuffixDirect("```").trimDirect()
}
if (raw.startsWithDirect("{") || raw.startsWithDirect("[")) return raw
// Surrounding prose (chat apps love adding some): take
// the outermost object, like the backup importer does.
val start = raw.indexOfDirect('{')
val end = raw.lastIndexOfDirect('}')
if (start >= 0 && end > start) {
return raw.substringDirect(start, end + 1)
}
throw illegalArgumentDirect(
"没读到收藏数据，请粘贴分享的完整文本。",
)
}

private fun parseRaw(text: String): ParsedShare {
val compactAt = text.indexOfDirect(COMPACT_PREFIX)
if (compactAt >= 0 && !text.containsDirect(SHARE_DATA_MARKER)) {
val tail = text.substringDirect(compactAt + COMPACT_PREFIX.lengthDirect())
// Perf (v6.55.0): split + map + filter + distinct +
// take was five passes; collect once, dedupe inline,
// stop at the cap. Same ids in the same order.
val ids = runDirect {
val seen = hashSetDirect<String>()
val out = arrayListDirect<String>()
for (part in tail.splitCharsDirect(',', ' ', '\n', '\t', ';', maxParts = 10_000)) {
val id = part.trimDirect()
if (id.lengthDirect() in 1..128 && isValidIdDirect(id) &&
seen.addDirect(id)) {
out.addDirect(id)
if (out.sizeDirect() >= MAX_IMPORT) break
}
}
out
}
if (ids.isEmptyDirect()) {
throw illegalArgumentDirect("短码里没有读到收藏名单。")
}
return ParsedShare(
title = "收藏短码",
note = "",
exportedAtMillis = null,
sourceType = "favorites",
entries = runDirect {
// Perf (v6.64.0): map copied the entries;
// build directly. Same entries.
val out = arrayListDirect<Pair<String, String?>>(ids.sizeDirect())
for (id in ids) out.addDirect(id to null)
out
},
groups = emptyListDirect(),
)
}
val raw = extractJsonText(text)
if (raw.isBlankDirect()) {
throw illegalArgumentDirect("导入内容是空的。")
}
if (raw.startsWithDirect("[")) {
val array = try {
jsonArrayDirect(raw)
} catch (_: Exception) {
throw illegalArgumentDirect(
"导入内容读不懂，请粘贴分享的完整文本。",
)
}
return ParsedShare(
title = "收藏夹分享",
note = "",
exportedAtMillis = null,
sourceType = "favorites",
entries = parseEntriesFavoritesShareEntry(array),
groups = emptyListDirect(),
)
}
val root = try {
jsonObjectDirect(raw)
} catch (_: Exception) {
throw illegalArgumentDirect(
"导入内容读不懂，请粘贴分享的完整文本。",
)
}
val type = root.optStringDirect("type").trimDirect()
if (type.isNotBlankDirect() && type!= "favorites" &&
type!= "favorite-collection" &&
type!= "settings-backup"
) {
throw illegalArgumentDirect(
"这不是 TuxunOpen 的收藏分享内容。",
)
}
val maxVersion = if (type == "settings-backup") 2 else 1
val shareVersion = root.optIntDirect("version", 1)
if (shareVersion < 1 || shareVersion > maxVersion) {
throw illegalArgumentDirect(
"这份收藏是更新版本导出的，当前版本读不了。",
)
}
val array = root.optJSONArrayDirect("favorites")
?: root.optJSONArrayDirect("ids")
?: throw illegalArgumentDirect(
"导入内容里找不到收藏列表。",
)
val groups = FavoriteGroups.parseJsonArrayFavoriteGroupsEntry(
root.optJSONArrayDirect("groups")
?: root.optJSONArrayDirect("favoriteGroups"),
)
val collection = root.optJSONObjectDirect("collection")
val title = collection?.optStringDirect("title")?.trimDirect()
?.takeIfDirect { it.isNotEmptyDirect()}
?: root.optStringDirect("title").trimDirect()
.takeIfDirect { it.isNotEmptyDirect()}
?: if (type == "settings-backup") {
"设置备份里的收藏"
} else {
"收藏夹分享"
}
val note = collection?.optStringDirect("note")?.trimDirect()
?: root.optStringDirect("note").trimDirect()
val exportedAt = root.optLongDirect("exportedAt")
// Fail-safe (v10.1.0): a far-future export time
// is not shown as if it were real.
.takeIfDirect { it > 0 && it <= nowMillisDirect() + 172_800_000L}
return ParsedShare(
title = title.takeDirect(60),
note = note.takeDirect(300),
exportedAtMillis = exportedAt,
sourceType = type.ifBlankDirect { "favorites"},
entries = parseEntriesFavoritesShareEntry(array),
groups = groups,
)
}

private fun parseEntries(
array: JSONArray,
): List<Pair<String, String?>> {
if (array.lengthDirect() > MAX_IMPORT) {
throw illegalArgumentDirect(
"导入的收藏太多了，最多 $MAX_IMPORT 个。",
)
}
val seen = linkedHashMapDirect<String, String?>()
for (i in 0 until array.lengthDirect()) {
val entry = array.optDirect(i)
val id: String
val name: String?
when (entry) {
is String -> {
id = entry.trimDirect()
name = null
}
is JSONObject -> {
id = entry.optStringDirect("id").trimDirect()
name = entry.optStringDirect("name").trimDirect()
.takeDirect(200)
.takeIfDirect { it.isNotEmptyDirect()}
}
else -> throw illegalArgumentDirect(
"第 ${i + 1} 条收藏格式不对。",
)
}
if (id.isBlankDirect()) continue
if (id.lengthDirect() > 128 ||!isValidIdDirect(id)) {
throw illegalArgumentDirect(
"第 ${i + 1} 条收藏的 id 不合法：" +
                        id.takeDirect(40),
)
}
if (id!in seen) seen[id] = name
}
// Perf (v6.64.0): map copied the entries;
// build directly. Same entries, same order.
val out = arrayListDirect<Pair<String, String?>>(seen.entriesDirect().sizeDirect())
for (entry in seen.entriesDirect()) out.addDirect(entry.key to entry.value)
return out
}

/**
* Parse share text into a preview judged against [catalog]
* and the current favorites/groups. Pure: pass the live
* values, or use [preview] to read them from the device.
* Group members the favorites list did not repeat still
* appear as items, because importing would favorite them.
* Throws IllegalArgumentException in plain words on
* malformed text; nothing is applied here.
*/
fun parsePreview(
text: String,
catalog: List<CatalogApp> = emptyListDirect(),
currentFavoriteIds: Set<String> = emptySetDirect(),
currentGroupNames: Set<String> = emptySetDirect(),
): FavoriteImportPreview {
val parsed = parseRawFavoritesShareEntry(text)
// Perf (v10.21.0): only the pasted ids (entries
// plus group members) are ever looked up, so
// only those are collected instead of the
// whole catalog (later duplicate wins). Same
// preview items and statuses.
val wanted = hashSetDirect<String>(parsed.entries.sizeDirect() * 2)
for ((id, _) in parsed.entries) wanted.addDirect(id)
for (group in parsed.groups) {
for (id in group.appIds) wanted.addDirect(id)
}
val byId = hashMapDirect<String, CatalogApp>(
wanted.sizeDirect() * 2,
)
for (app in catalog) {
if (app.id in wanted) byId[app.id] = app
}
// First group to claim an app owns it in the preview,
// matching the one-group rule the import enforces.
val groupOf = hashMapDirect<String, String>((parsed.groups.sizeDirect() * 2).coerceAtMostDirect(512))
for (group in parsed.groups) {
for (id in group.appIds) {
if (id!in groupOf) groupOf[id] = group.name
}
}
val entries = linkedHashMapDirect<String, String?>((parsed.entries.sizeDirect() * 2).coerceAtMostDirect(512))
for ((id, name) in parsed.entries) entries[id] = name
for (group in parsed.groups) {
for (id in group.appIds) {
if (id!in entries) entries[id] = null
}
}
if (entries.sizeDirect() > MAX_IMPORT) {
throw illegalArgumentDirect(
"导入的收藏太多了，最多 $MAX_IMPORT 个。",
)
}
// Perf (v6.64.0): map copied the preview items
// and associateBy/map/filter/mapNotNull copied
// the index, names and members; build all of
// them directly in the same passes.
val items = arrayListDirect<FavoriteImportPreviewItem>(entries.sizeDirect())
val itemById = hashMapDirect<String, FavoriteImportPreviewItem>((entries.sizeDirect() * 2).coerceAtMostDirect(512))
for ((id, exportedName) in entries) {
val inCatalog = if (catalog.isEmptyDirect()) {
null
} else {
id in byId
}
val status = when {
id in currentFavoriteIds ->
SharedFavoriteImportItemStatusAlreadyFavorite
inCatalog == false ->
SharedFavoriteImportItemStatusUnknownInCatalog
else -> SharedFavoriteImportItemStatusNew
}
val item = FavoriteImportPreviewItem(
appId = id,
exportedName = exportedName,
catalogName = byId[id]?.name,
inCatalog = inCatalog,
status = status,
groupName = groupOf[id],
)
items.addDirect(item)
itemById[id] = item
}
val localNames = hashSetDirect<String>(currentGroupNames.sizeDirect() * 2)
for (name in currentGroupNames) localNames.addDirect(name.lowercaseDirect())
val groupPreviews = arrayListDirect<FavoriteImportGroupPreview>(parsed.groups.sizeDirect())
for (group in parsed.groups) {
val members = arrayListDirect<FavoriteImportPreviewItem>(group.appIds.sizeDirect())
for (id in group.appIds) {
if (groupOf[id] == group.name) {
itemById[id]?.letDirect { members.addDirect(it) }
}
}
// Slim (v6.9.0): three count passes over the members;
// one pass now, numbers unchanged.
var newMembers = 0
var alreadyMembers = 0
var unknownMembers = 0
for (member in members) {
when (member.status) {
FavoriteImportItemStatus.NEW -> newMembers++
FavoriteImportItemStatus.ALREADY_FAVORITE -> alreadyMembers++
FavoriteImportItemStatus.UNKNOWN_IN_CATALOG -> unknownMembers++
}
}
groupPreviews.addDirect(
FavoriteImportGroupPreview(
name = group.name,
memberCount = members.sizeDirect(),
newCount = newMembers,
alreadyCount = alreadyMembers,
unknownCount = unknownMembers,
existsLocally =
group.name.lowercaseDirect() in localNames,
),
)
}
return FavoriteImportPreview(
title = parsed.title,
note = parsed.note,
exportedAtMillis = parsed.exportedAtMillis,
sourceType = parsed.sourceType,
items = items,
groups = groupPreviews,
)
}

/** Preview against the live favorites/groups on this device. */
fun preview(
context: Context,
text: String,
catalog: List<CatalogApp> = emptyListDirect(),
): FavoriteImportPreview = parsePreview(
text = text,
catalog = catalog,
currentFavoriteIds = FavoritesStore.loadFavoritesStoreEntry(context),
currentGroupNames = runDirect {
// Perf (v6.64.0): map + toSet copied twice;
// collect directly. Same names.
val out = hashSetDirect<String>()
for (group in FavoriteGroups.listFavoriteGroupsEntry(context)) {
out.addDirect(group.name)
}
out
},
)

/**
* Apply a previewed share. Merge by default; [replace]
* swaps favorites and groups for the imported ones.
* [selectedIds] limits the import to the items the user
* left checked in the preview (null = all). Apps the
* catalog does not know are skipped when a catalog is
* given, never stored as dead favorites. An empty share,
* an empty selection, or a share where nothing matches the
* catalog throws instead of wiping anything — replace
* included.
*/
fun applyImport(
context: Context,
text: String,
catalog: List<CatalogApp> = emptyListDirect(),
replace: Boolean = false,
selectedIds: Set<String>? = null,
): FavoriteImportApplyResult {
val parsed = parseRawFavoritesShareEntry(text)
val preview = preview(context, text, catalog)
if (preview.isEmpty) {
throw illegalArgumentDirect(
"这份收藏是空的，没有可导入的。",
)
}
// Perf (v6.64.0): filter + filter + map + toSet
// copied the selection four times; one pass
// counts the selection and collects the
// importable ids. Same checks, same ids.
var selectedCount = 0
val importableIds = hashSetDirect<String>(preview.items.sizeDirect() * 2)
for (item in preview.items) {
if (selectedIds == null || item.appId in selectedIds) {
selectedCount++
if (item.inCatalog != false) {
importableIds.addDirect(item.appId)
}
}
}
if (selectedCount == 0) {
throw illegalArgumentDirect(
"一个都没选，先勾上要导入的再点导入。",
)
}
if (importableIds.isEmptyDirect()) {
throw illegalArgumentDirect(
"这些 App 在当前目录里一个都对不上，没法导入。",
)
}
val validIds = if (catalog.isEmptyDirect()) {
null
} else {
val out = hashSetDirect<String>(catalog.sizeDirect() * 2)
for (app in catalog) out.addDirect(app.id)
out
}
// Groups follow the selection: members filtered to what
// is actually imported; a group emptied by unchecking
// is dropped, one exported empty is kept only when the
// user imported everything.
// Perf (v6.64.0): mapNotNull + filter copied
// the groups and members; collect directly.
val groups = arrayListDirect<FavoriteGroup>(parsed.groups.sizeDirect())
for (group in parsed.groups) {
val members = arrayListDirect<String>(group.appIds.sizeDirect())
for (id in group.appIds) {
if (id in importableIds) members.addDirect(id)
}
if (members.isNotEmptyDirect() || selectedIds == null) {
groups.addDirect(group.copy(appIds = members))
}
}
val before = FavoritesStore.loadFavoritesStoreEntry(context)
var groupsAdded = 0
var groupsMerged = 0
var groupMembersAdded = 0
if (replace) {
FavoritesStore.saveFavoritesStoreEntry(context, importableIds)
val kept = FavoriteGroups.replaceAllFavoriteGroupsEntry(context, groups)
groupsAdded = kept.sizeDirect()
// Perf (v6.64.0): sumOf + flatMap + toSet
// walked the kept groups three times; one
// pass counts and collects. Same numbers.
val members = hashSetDirect<String>(kept.sizeDirect() * 2)
var keptMembers = 0
for (group in kept) {
keptMembers += group.appIds.sizeDirect()
members.addAllDirect(group.appIds)
}
groupMembersAdded = keptMembers
if (members.isNotEmptyDirect()) {
FavoritesStore.saveFavoritesStoreEntry(
context,
FavoritesStore.loadFavoritesStoreEntry(context) + members,
)
}
} else {
FavoritesStore.saveFavoritesStoreEntry(context, before + importableIds)
val result = FavoriteGroups.mergeImportedFavoriteGroupsEntry(
context, groups, validIds,
)
groupsAdded = result.groupsAdded
groupsMerged = result.groupsMerged
groupMembersAdded = result.membersAdded
}
val after = FavoritesStore.loadFavoritesStoreEntry(context)
// Slim (v6.9.0): two count passes over the importable
// ids; one pass now, numbers unchanged.
var added = 0
var already = 0
for (id in importableIds) {
if (id in before) already++ else added++
}
return FavoriteImportApplyResult(
addedCount = added,
alreadyCount = already,
skippedUnknownCount = selectedCount - importableIds.sizeDirect(),
skippedUnselectedCount =
preview.totalCount - selectedCount,
groupsAdded = groupsAdded,
groupsMerged = groupsMerged,
groupMembersAdded = groupMembersAdded,
totalFavoritesAfter = after.sizeDirect(),
replace = replace,
)
}

private fun parseRawFavoritesShareEntry(text: String): ParsedShare =
parseRaw(text = text)

private fun parseEntriesFavoritesShareEntry(
array: JSONArray,
): List<Pair<String, String?>> =
parseEntries(array = array)

fun shareTextFavoritesShareEntry(
ids: Collection<String>,
groups: List<FavoriteGroup> = emptyListDirect(),
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "我的收藏",
note: String = "",
exportedAtMillis: Long = nowMillisDirect(),
): String =
shareText(ids = ids, groups = groups, catalog = catalog, title = title, note = note, exportedAtMillis = exportedAtMillis)

fun exportCollectionJsonFavoritesShareEntry(
ids: Collection<String>,
groups: List<FavoriteGroup> = emptyListDirect(),
catalog: List<CatalogApp> = emptyListDirect(),
title: String = "",
note: String = "",
exportedAtMillis: Long = nowMillisDirect(),
): String =
exportCollectionJson(ids = ids, groups = groups, catalog = catalog, title = title, note = note, exportedAtMillis = exportedAtMillis)

fun compactCodeFavoritesShareEntry(ids: Collection<String>): String =
compactCode(ids = ids)
}

// ---------------------------------------------------------------------
// 目录分布统计 (catalog distribution: license / source / size)
// ---------------------------------------------------------------------

/**
 * One slice of a distribution chart. [percent] is 0..100 of
 * the whole catalog (unknown-size apps included in the
 * denominator, so size buckets honestly add up).
 * [totalBytes]/[averageBytes] sum the known APK sizes in the
 * slice; 0 means no known sizes, never "free".
 */
@Immutable
data class DistributionSlice(
    val key: String,
    val label: String,
    val subLabel: String = "",
    val count: Int,
    val percent: Double,
    val totalBytes: Long,
    val averageBytes: Long,
) {
    /** "43.1%" — one decimal, chart-ready. */
    val percentLabel: String
        get() = formatPercentLabelEntry(percent)

    /** "22 个 · 43.1%" line for a legend row. */
    val countLabel: String
        get() = "$count 个 · $percentLabel"
}

/**
 * Fold a sorted slice list to at most [limit] rows by merging
 * the tail into one "其他" slice (counts/percents/bytes
 * summed). Lists already short enough pass through untouched.
 */
fun List<DistributionSlice>.foldOtherSlices(
    limit: Int,
    otherLabel: String = "其他",
): List<DistributionSlice> {
    val cap = limit.coerceAtLeastDirect(1)
    if (size <= cap) return this
    // Perf (v6.64.0): take/drop copied both halves
    // and three sumOf passes walked the tail; one
    // pass collects the head and sums the tail.
    val head = arrayListDirect<DistributionSlice>()
    var tailCount = 0
    var tailBytes = 0L
    var tailPercent = 0.0
    var tailSize = 0
    for (index in indices) {
        val slice = this[index]
        if (index < cap - 1) {
            head.addDirect(slice)
        } else {
            tailSize++
            tailCount += slice.count
            tailBytes += slice.totalBytes
            tailPercent += slice.percent
        }
    }
    head.addDirect(distributionSliceDirect(
        key = "other",
        label = otherLabel,
        subLabel = "$tailSize 类合并",
        count = tailCount,
        percent = tailPercent,
        totalBytes = tailBytes,
        averageBytes = if (tailCount > 0) {
            tailBytes / tailCount
        } else {
            0L
        },
    ))
    return head
}

/** One APK-size bucket; [maxBytesExclusive] null = no ceiling. */
@Immutable
data class SizeBucketDefinition(
    val key: String,
    val label: String,
    val minBytes: Long,
    val maxBytesExclusive: Long?,
)

private const val MIB: Long = 1024L * 1024L

/**
 * Size buckets for the depth chart, sized to this catalog
 * (most apps land in 5-60 MB). Unknown size (apkSize <= 0,
 * mostly official-external entries) is its own bucket, first,
 * so the chart never pretends those apps are tiny.
 */
val catalogSizeBuckets: List<SizeBucketDefinition> = listOfDirect(
    sizeBucketDefinitionDirect("unknown", "大小未知", 0L, 0L),
    sizeBucketDefinitionDirect("lt5", "5 MB 以内", 1L, 5 * MIB),
    sizeBucketDefinitionDirect("5to15", "5–15 MB", 5 * MIB, 15 * MIB),
    sizeBucketDefinitionDirect("15to30", "15–30 MB", 15 * MIB, 30 * MIB),
    sizeBucketDefinitionDirect("30to60", "30–60 MB", 30 * MIB, 60 * MIB),
    sizeBucketDefinitionDirect("60to120", "60–120 MB", 60 * MIB, 120 * MIB),
    sizeBucketDefinitionDirect("gte120", "120 MB 以上", 120 * MIB, null),
)

/**
 * Whole-catalog distribution snapshot for the statistics
 * depth charts. Every slice list is sorted count-descending
 * (size buckets keep bucket order instead, unknown first, and
 * include empty buckets so the axis is stable). Size figures
 * cover known sizes only; [unknownSizeCount] says how many
 * apps had none. Percentiles are nearest-rank over known
 * sizes, 0 when nothing is known.
 */
@Immutable
data class CatalogDistributionStats(
    val totalCount: Int,
    val totalKnownBytes: Long,
    val knownSizeCount: Int,
    val unknownSizeCount: Int,
    val averageSizeBytes: Long,
    val medianSizeBytes: Long,
    val p25SizeBytes: Long,
    val p75SizeBytes: Long,
    val p90SizeBytes: Long,
    val smallestApp: CatalogApp?,
    val largestApp: CatalogApp?,
    val byLicense: List<DistributionSlice>,
    val byLicenseFamily: List<DistributionSlice>,
    val bySource: List<DistributionSlice>,
    val byOrigin: List<DistributionSlice>,
    val byDownloadPolicy: List<DistributionSlice>,
    val byCategory: List<DistributionSlice>,
    val bySizeBucket: List<DistributionSlice>,
) {
    val isEmpty: Boolean get() = totalCount == 0

    /** Most common license slice, for a headline stat. */
    val topLicense: DistributionSlice?
        get() = byLicense.firstDirectOrNull()

    /** Most common source slice, for a headline stat. */
    val topSource: DistributionSlice?
        get() = bySource.firstDirectOrNull()

    /** One plain summary paragraph for the stats header. */
    val summary: String
        get() {
            if (isEmpty) return "目录是空的，还没有可统计的 App。"
            val sb = stringBuilderDirect()
            sb.appendDirect("目录共 $totalCount 个 App")
            topLicense?.letDirect {
                sb.appendDirect("，许可证以 ${it.label} 最多")
                sb.appendDirect("（${it.count} 个，${it.percentLabel}）")
            }
            topSource?.letDirect {
                sb.appendDirect("，来源以 ${it.label} 为主")
                sb.appendDirect("（${it.count} 个）")
            }
            sb.appendDirect("。")
            if (knownSizeCount > 0) {
                sb.appendDirect(
                    "已知体积的 $knownSizeCount 个合计 " +
                        "${formatSizeEntry(totalKnownBytes)}，" +
                        "中位数 ${formatSizeEntry(medianSizeBytes)}，" +
                        "平均 ${formatSizeEntry(averageSizeBytes)}",
                )
                largestApp?.letDirect {
                    sb.appendDirect(
                        "，最大的是 ${it.name}" +
                            "（${formatSizeEntry(it.apkSize)}）",
                    )
                }
                sb.appendDirect("。")
            }
            if (unknownSizeCount > 0) {
                sb.appendDirect(
                    "另有 $unknownSizeCount 个没标注体积" +
                        "（多为官方外链），不计入体积统计。",
                )
            }
            return sb.toStringDirect()
        }
}

/** Normalized license key; blank/NOASSERTION = unknown. */
private fun licenseKey(app: CatalogApp): String {
    val raw = app.license.trimDirect()
    return if (raw.isEmptyDirect() ||
        raw.equalsIgnoreCaseDirect("NOASSERTION", ignoreCase = true)
    ) {
        "unknown"
    } else {
        raw
    }
}

/** License family key+label for the grouped chart. */
private fun licenseFamily(app: CatalogApp): Pair<String, String> {
    val key = licenseKey(app)
    // Perf (v6.40.0): case-insensitive checks on the raw
    // license instead of an uppercase copy per app.
    return when {
        key == "unknown" -> "unknown" to "未标注许可证"
        key.startsWithDirect("AGPL", ignoreCase = true) ->
            "agpl" to "AGPL（网络也须开源）"
        key.startsWithDirect("LGPL", ignoreCase = true) ->
            "lgpl" to "LGPL（弱传染）"
        key.startsWithDirect("GPL", ignoreCase = true) ->
            "gpl" to "GPL（强传染）"
        key.startsWithDirect("APACHE", ignoreCase = true) ->
            "apache" to "Apache"
        key.startsWithDirect("MPL", ignoreCase = true) ||
            key.startsWithDirect("EPL", ignoreCase = true) ||
            key.startsWithDirect("EUPL", ignoreCase = true) ->
            "weak-copyleft" to "MPL/EPL 等（弱传染）"
        key.equalsIgnoreCaseDirect("MIT", ignoreCase = true) ||
            key.startsWithDirect("BSD", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("ISC", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("ZLIB", ignoreCase = true) ||
            key.equalsIgnoreCaseDirect("UNLICENSE", ignoreCase = true) ||
            key.startsWithDirect("CC0", ignoreCase = true) ->
            "permissive" to "MIT/BSD 等（宽松）"
        else -> "other" to "其他许可证"
    }
}

private fun distributionSlices(
    apps: List<CatalogApp>,
    keyOf: (CatalogApp) -> String,
    labelOf: (String, CatalogApp) -> Pair<String, String>,
): List<DistributionSlice> {
    if (apps.isEmptyDirect()) return emptyListDirect()
    // Perf (v6.39.0): one accumulating pass instead of
    // groupBy building a list per slice plus a sumOf
    // re-scan per group. First-appearance order, counts,
    // bytes and the sort below are unchanged; labelOf
    // only ever read the group's first app.
    val order = arrayListDirect<String>(apps.sizeDirect().coerceAtMostDirect(512))
    val counts = hashMapDirect<String, Int>((apps.sizeDirect() * 2).coerceAtMostDirect(128))
    val byteSums = hashMapDirect<String, Long>((apps.sizeDirect() * 2).coerceAtMostDirect(128))
    val firsts = hashMapDirect<String, CatalogApp>((apps.sizeDirect() * 2).coerceAtMostDirect(128))
    for (app in apps) {
        val key = keyOf(app)
        if (key !in counts) {
            order.addDirect(key)
            firsts[key] = app
        }
        counts[key] = (counts[key] ?: 0) + 1
        byteSums[key] = (byteSums[key] ?: 0L) +
            app.apkSize.coerceAtLeastDirect(0L)
    }
    // Perf (v6.61.0): map + sortedWith copied the
    // slices; build once, sort in place. Same slices.
    val slices = arrayListDirect<DistributionSlice>(order.sizeDirect())
    for (key in order) {
        val count = counts.getValueDirect(key)
        val bytes = byteSums.getValueDirect(key)
        val (label, subLabel) = labelOf(key, firsts.getValueDirect(key))
        slices.addDirect(
            distributionSliceDirect(
                key = key,
                label = label,
                subLabel = subLabel,
                count = count,
                percent = count * 100.0 / apps.sizeDirect(),
                totalBytes = bytes,
                averageBytes = bytes / count,
            ),
        )
    }
    slices.sortWithDirect(
        distributionSliceComparator,
    )
    return slices
}

/** Nearest-rank percentile of sorted values; 0 when empty. */
private fun percentileOf(sorted: List<Long>, percent: Int): Long {
    if (sorted.isEmptyDirect()) return 0L
    val rank = ((percent * sorted.sizeDirect() + 99) / 100)
        .coerceInDirect(1, sorted.sizeDirect())
    return sorted[rank - 1]
}

/**
 * Compute the distribution snapshot. Pure; call with the
 * current catalog apps whenever the stats page opens (51 apps
 * is nothing, no caching needed).
 */
fun catalogDistributionStats(
    apps: List<CatalogApp>,
): CatalogDistributionStats {
    // Perf (v6.61.0): filter + map + sorted + sum
    // walked the catalog four times; collect sizes
    // and the total in one pass, sort in place.
    val knownSizes = arrayListDirect<Long>(apps.sizeDirect().coerceAtMostDirect(512))
    var totalKnownBytes = 0L
    // Smallest/largest ride along in the same pass
    // (first one wins ties, as minBy/maxBy did).
    var smallestApp: CatalogApp? = null
    var largestApp: CatalogApp? = null
    for (app in apps) {
        if (app.apkSize > 0) {
            knownSizes.addDirect(app.apkSize)
            totalKnownBytes += app.apkSize
            if (smallestApp == null ||
                app.apkSize < smallestApp.apkSize
            ) {
                smallestApp = app
            }
            if (largestApp == null ||
                app.apkSize > largestApp.apkSize
            ) {
                largestApp = app
            }
        }
    }
    knownSizes.sortDirect()
    val byLicense = distributionSlices(
        apps,
        keyOf = { licenseKey(it) },
        labelOf = { key, _ ->
            if (key == "unknown") {
                "未标注许可证" to "目录里没写清，装之前可去官方页看"
            } else {
                key to licenseFullNameDirect(key)
            }
        },
    )
    val byLicenseFamily = distributionSlices(
        apps,
        keyOf = { licenseFamily(it).firstDirect() },
        labelOf = { _, first -> licenseFamily(first).secondDirect() to "" },
    )
    val bySource = distributionSlices(
        apps,
        keyOf = { it.sourceType.trimDirect().lowercaseDirect().ifBlankDirect { "unknown" } },
        labelOf = { key, first ->
            val label = first.sourceLabel
                .ifBlankDirect { "未知来源" }
            val sub = when (key) {
                "github" -> "从作者的 GitHub 发布页下载"
                "fdroid" -> "从 F-Droid 官方仓库下载"
                "tor" -> "从 Tor 官方渠道下载"
                "unknown" -> "目录里没标注来源"
                else -> ""
            }
            label to sub
        },
    )
    val byOrigin = distributionSlices(
        apps,
        keyOf = { it.origin.trimDirect().lowercaseDirect().ifBlankDirect { "curated" } },
        labelOf = { key, _ ->
            when (key) {
                "curated" -> "精选收录" to "人工核过来源再上架"
                "auto" -> "自动发现" to "爬虫按开源门槛自动收录"
                else -> key to ""
            }
        },
    )
    val byDownloadPolicy = distributionSlices(
        apps,
        keyOf = {
            it.downloadPolicy.trimDirect().lowercaseDirect()
                .ifBlankDirect { "in-store" }
        },
        labelOf = { key, _ ->
            when (key) {
                "in-store" -> "商店内下载" to "在 TuxunOpen 里直接装"
                "external" -> "官方外链" to "跳到官方页自己下载"
                else -> key to ""
            }
        },
    )
    val byCategory = distributionSlices(
        apps,
        keyOf = { it.category.trimDirect().ifBlankDirect { "未分类" } },
        labelOf = { key, _ -> key to "" },
    )
    // Perf (v6.64.0): every bucket filtered the
    // whole catalog and summed its group again;
    // the buckets are disjoint, so one pass over
    // the apps fills every count and byte total.
    // Same slices, same order, empty buckets kept.
    val bucketCounts = intArrayDirect(catalogSizeBuckets.sizeDirect())
    val bucketBytes = longArrayDirect(catalogSizeBuckets.sizeDirect())
    for (app in apps) {
        for (index in catalogSizeBuckets.indicesDirect()) {
            val bucket = catalogSizeBuckets[index]
            val hit = if (bucket.key == "unknown") {
                app.apkSize <= 0
            } else {
                app.apkSize >= bucket.minBytes &&
                    (bucket.maxBytesExclusive == null ||
                        app.apkSize < bucket.maxBytesExclusive)
            }
            if (hit) {
                bucketCounts[index]++
                bucketBytes[index] +=
                    app.apkSize.coerceAtLeastDirect(0L)
                break
            }
        }
    }
    val bySizeBucket = arrayListDirect<DistributionSlice>(catalogSizeBuckets.sizeDirect())
    for (index in catalogSizeBuckets.indicesDirect()) {
        val bucket = catalogSizeBuckets[index]
        val count = bucketCounts[index]
        val bytes = bucketBytes[index]
        bySizeBucket.addDirect(distributionSliceDirect(
            key = bucket.key,
            label = bucket.label,
            count = count,
            percent = if (apps.isEmptyDirect()) {
                0.0
            } else {
                count * 100.0 / apps.sizeDirect()
            },
            totalBytes = bytes,
            averageBytes = if (count == 0) {
                0L
            } else {
                bytes / count
            },
        ))
    }
    return CatalogDistributionStats(
        totalCount = apps.sizeDirect(),
        totalKnownBytes = totalKnownBytes,
        knownSizeCount = knownSizes.sizeDirect(),
        unknownSizeCount = apps.sizeDirect() - knownSizes.sizeDirect(),
        averageSizeBytes = if (knownSizes.isEmptyDirect()) {
            0L
        } else {
            totalKnownBytes / knownSizes.sizeDirect()
        },
        medianSizeBytes = percentileOfDirect(knownSizes, 50),
        p25SizeBytes = percentileOfDirect(knownSizes, 25),
        p75SizeBytes = percentileOfDirect(knownSizes, 75),
        p90SizeBytes = percentileOfDirect(knownSizes, 90),
        smallestApp = smallestApp,
        largestApp = largestApp,
        byLicense = byLicense,
        byLicenseFamily = byLicenseFamily,
        bySource = bySource,
        byOrigin = byOrigin,
        byDownloadPolicy = byDownloadPolicy,
        byCategory = byCategory,
        bySizeBucket = bySizeBucket,
    )
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val distributionSliceComparator:
    Comparator<DistributionSlice> =
    compareByDescending<DistributionSlice> { it.count }
        .thenByDescending { it.totalBytes }
        .thenBy { it.label }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal fun autoUpdateWindowPresetDirect(
    id: String,
    label: String,
    startHour: Int,
    endHour: Int,
    description: String,
): AutoUpdateWindowPreset = AutoUpdateWindowPreset(id = id, label = label, startHour = startHour, endHour = endHour, description = description)

internal fun distributionSliceDirect(
    key: String,
    label: String,
    subLabel: String = "",
    count: Int,
    percent: Double,
    totalBytes: Long,
    averageBytes: Long,
): DistributionSlice = DistributionSlice(key = key, label = label, subLabel = subLabel, count = count, percent = percent, totalBytes = totalBytes, averageBytes = averageBytes)

internal fun sizeBucketDefinitionDirect(
    key: String,
    label: String,
    minBytes: Long,
    maxBytesExclusive: Long?,
): SizeBucketDefinition = SizeBucketDefinition(key = key, label = label, minBytes = minBytes, maxBytesExclusive = maxBytesExclusive)

private fun percentileOfDirect(sorted: List<Long>, percent: Int): Long =
    percentileOf(sorted = sorted, percent = percent)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun AutoUpdatePolicy.matchingPresetAutoUpdatePolicyEntry(
        settings: StoreSettings,
    ): AutoUpdateWindowPreset? =
    matchingPreset(settings = settings)

internal fun AutoUpdatePolicy.summaryAutoUpdatePolicyEntry(settings: StoreSettings): String =
    summary(settings = settings)

internal fun AutoUpdatePolicy.evaluateNowAutoUpdatePolicyEntry(
        context: Context,
        settings: StoreSettings = SettingsStore.load(context),
        nowMillis: Long = nowMillisDirect(),
    ): AutoUpdateDecision =
    evaluateNow(context = context, settings = settings, nowMillis = nowMillis)
