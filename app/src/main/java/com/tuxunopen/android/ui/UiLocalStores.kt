package com.tuxunopen.android.ui

import com.tuxunopen.android.data.cachedPrefsEntry

import com.tuxunopen.android.data.getValueDirect

import com.tuxunopen.android.data.hashMapDirect
import com.tuxunopen.android.data.linkedHashMapDirect
import com.tuxunopen.android.data.linkedHashSetDirect
import com.tuxunopen.android.data.longArrayDirect

import com.tuxunopen.android.data.arrayListDirect
import com.tuxunopen.android.data.hashSetDirect

import com.tuxunopen.android.data.sizeDirect
import com.tuxunopen.android.data.indicesDirect

import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeO
import com.tuxunopen.android.data.SharedIntMaxValue
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.SharedPendingFlagUpdateCurrent
import com.tuxunopen.android.data.SharedPendingFlagImmutable
import com.tuxunopen.android.data.SharedNotificationImportanceDefault
import com.tuxunopen.android.data.SharedNotificationService
import com.tuxunopen.android.data.listFilesDirect
import com.tuxunopen.android.data.lastModifiedDirect
import com.tuxunopen.android.data.getSystemServiceDirect
import com.tuxunopen.android.data.addFlagsDirect
import com.tuxunopen.android.data.keysDirect
import com.tuxunopen.android.data.hasNextDirect
import com.tuxunopen.android.data.nextDirect
import com.tuxunopen.android.data.isFileDirect
import com.tuxunopen.android.data.addDirect
import com.tuxunopen.android.data.appendDirect
import com.tuxunopen.android.data.editDirect
import com.tuxunopen.android.data.putStringDirect
import com.tuxunopen.android.data.putBooleanDirect
import com.tuxunopen.android.data.putIntDirect
import com.tuxunopen.android.data.getStringDirect
import com.tuxunopen.android.data.getBooleanDirect
import com.tuxunopen.android.data.getIntDirect
import com.tuxunopen.android.data.toIntDirect
import com.tuxunopen.android.data.toLongDirect

import com.tuxunopen.android.data.putDirect
import com.tuxunopen.android.data.lengthDirect
import com.tuxunopen.android.data.toStringDirect
import com.tuxunopen.android.data.jsonObjectDirect
import com.tuxunopen.android.data.jsonArrayDirect
import com.tuxunopen.android.data.stringBuilderDirect
import com.tuxunopen.android.data.fileDirect

import com.tuxunopen.android.data.nowMillisDirect
import com.tuxunopen.android.data.optStringDirect
import com.tuxunopen.android.data.optJSONArrayDirect

import androidx.compose.runtime.Immutable
import android.content.Context
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.cachedPrefs
import com.tuxunopen.android.data.letDirect
import com.tuxunopen.android.data.substringDirect
import java.io.File
import com.tuxunopen.android.data.takeDirect
import com.tuxunopen.android.data.takeLastDirect
import com.tuxunopen.android.data.replaceDirect
import com.tuxunopen.android.data.dropLastDirect
import com.tuxunopen.android.data.joinDirect
import com.tuxunopen.android.data.lastDirectOrNull
import com.tuxunopen.android.data.sortByLongDescendingDirect
import com.tuxunopen.android.data.trimDirect
import com.tuxunopen.android.data.splitDirect
import com.tuxunopen.android.data.indexOfDirect
import com.tuxunopen.android.data.minDirect
import com.tuxunopen.android.data.isBlankDirect
import com.tuxunopen.android.data.isNotBlankDirect
import com.tuxunopen.android.data.isEmptyDirect
import com.tuxunopen.android.data.isNotEmptyDirect
import com.tuxunopen.android.data.endsWithDirect
import com.tuxunopen.android.data.removePrefixDirect
import com.tuxunopen.android.data.removeSuffixDirect
import com.tuxunopen.android.data.substringAfterLastDirect
import com.tuxunopen.android.data.toLongOrNullDirect
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.getOrPutDirect
import com.tuxunopen.android.data.firstLineDirect
import com.tuxunopen.android.data.applyDirect
import com.tuxunopen.android.data.sortDirect
import com.tuxunopen.android.data.emptyListDirect
import com.tuxunopen.android.data.emptySetDirect
import com.tuxunopen.android.data.emptyMapDirect
import com.tuxunopen.android.data.listOfDirect
import com.tuxunopen.android.data.mapOfDirect
import com.tuxunopen.android.data.buildStringDirect

/**
 * UI-local persistence for v0.7.0 features that the data layer does not
 * carry yet: three-step font scale, catalog snapshots (newly-added log
 * + stats trend), offline package scanning, and plain-language
 * permission grouping. Everything here uses existing public APIs and
 * SharedPreferences patterns already present in the UI layer.
 */

/**
 * Five-step accessibility font scale (v1.4.0 大字体专项):
 * 标准 / 大 / 特大 / 超大 / 巨无霸. Levels 0-2 keep their old
 * factors so existing users see no change; 3-4 are new.
 */
object FontScaleStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY = "fontScaleLevel"

    val labels = listOfDirect("标准", "大", "特大", "超大", "巨无霸")

    // Perf (v10.26.0): the stored level is read on
    // every StoreState build; remember it once
    // read/saved. The not-stored-yet migration
    // path below is never cached, so the legacy
    // large-font verdict stays live until a level
    // is actually stored. Same level either way.
    @Volatile
    private var cachedLevel: Int? = null

    fun factor(level: Int): Float = when (level.coerceInDirect(0, 4)) {
        1 -> 1.18f
        2 -> 1.35f
        3 -> 1.55f
        4 -> 1.8f
        else -> 1f
    }

    /** First run migrates the old large-font switch to level 1. */
    fun load(context: Context, legacyLargeFont: Boolean): Int {
        cachedLevel?.letDirect { return it }
        val p = context.cachedPrefsEntry(PREFS)
        if (!p.contains(KEY)) return if (legacyLargeFont) 1 else 0
        val level = p.getIntDirect(KEY, 0).coerceInDirect(0, 4)
        cachedLevel = level
        return level
    }

    fun save(context: Context, level: Int) {
        val clamped = level.coerceInDirect(0, 4)
        cachedLevel = clamped
        context.cachedPrefsEntry(PREFS).editDirect()
            .putIntDirect(KEY, clamped)
            .applyDirect()
    }
}

/** One catalog-size point for the stats trend chart. */
@Immutable
data class SnapshotPoint(
    val timeMillis: Long,
    val total: Int,
    val curated: Int,
    val auto: Int,
    val external: Int,
)

/** One newly-added catalog entry, newest first in the log. */
@Immutable
data class NewlyAddedEntry(
    val timeMillis: Long,
    val appId: String,
    val appName: String,
)

/**
 * Local catalog snapshots: remembers which app ids were known last
 * time so genuinely new arrivals can be logged, and records catalog
 * size points over time for the trend chart. The very first record
 * only sets the baseline — existing apps are never claimed as new.
 */
object CatalogSnapshotStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_IDS = "knownCatalogIds"
    private const val KEY_LOG = "newlyAddedLog"
    private const val KEY_POINTS = "catalogSnapshots"
    private const val ROW = "\u0002"
    private const val SEP = "\u0001"

    // Perf (v10.20.0): record() re-scanned the
    // stored known-id text (~3000 lines) on every
    // catalog refresh, and log()/points() re-parsed
    // their stored rows on every read. One
    // raw-keyed cache each serves repeats; any
    // record/import changes the raw and re-parses.
    // Single volatile holders, so background
    // recording and UI reads never see a mismatched
    // pair. Same values, same order; callers only
    // read or copy before mutating.
    private class KnownCache(
        val raw: String,
        val ids: Set<String>,
    )

    @Volatile
    private var knownCache: KnownCache? = null

    private class LogCache(
        val raw: String,
        val entries: List<NewlyAddedEntry>,
    )

    @Volatile
    private var logCache: LogCache? = null

    private class PointsCache(
        val raw: String,
        val points: List<SnapshotPoint>,
    )

    @Volatile
    private var pointsCache: PointsCache? = null

    /**
     * Record the current catalog. Returns (newly-added log, trend
     * points) after recording, so the UI can refresh in one go.
     */
    fun record(
        context: Context,
        apps: List<CatalogApp>,
    ): Pair<List<NewlyAddedEntry>, List<SnapshotPoint>> {
        if (apps.isEmptyDirect()) return log(context) to points(context)
        val p = context.cachedPrefsEntry(PREFS)
        val knownRaw = p.getStringDirect(KEY_IDS, null)
        // Perf (v6.55.0): split + filter + toSet was
        // three passes; fill the set directly.
        val cachedKnown = knownCache
        val known: Set<String> = if (knownRaw == null) {
            emptySetDirect()
        } else if (cachedKnown != null &&
            cachedKnown.raw == knownRaw
        ) {
            cachedKnown.ids
        } else {
            // Perf (v10.34.0): known ids track the
            // catalog size; presized (capped, the
            // scan cap below still guards hostile
            // text) so the set never rehashes.
            val out = linkedHashSetDirect<String>(
                minDirect(apps.sizeDirect() * 2, 8192),
            )
            // Fail-safe (v10.0.0): scan line by line
            // instead of materializing every line, cap
            // at the catalog scan cap, and skip ids
            // longer than any catalog id can be (they
            // can never match). Normal ids unchanged.
            var start = 0
            while (start <= knownRaw.lengthDirect() &&
                out.sizeDirect() < 60_000
            ) {
                val hit = knownRaw.indexOfDirect('\n', start)
                val end = if (hit < 0) knownRaw.lengthDirect() else hit
                if (end > start && end - start <= 200) {
                    val id = knownRaw.substringDirect(start, end)
                    if (id.isNotBlankDirect()) out.addDirect(id)
                }
                if (hit < 0) break
                start = hit + 1
            }
            knownCache = KnownCache(knownRaw, out)
            out
        }
        val now = nowMillisDirect()
        // Fail-safe (v9.1.0): catalog id/name text is
        // mirror-supplied; a SEP/ROW/newline inside
        // would split log rows and known-id lines
        // apart and corrupt both stores. Flatten on
        // write and compare flattened, so dedupe
        // still works. Real ids/names have none.
        fun flat(v: String): String = v
            .replaceDirect(SEP, " ")
            .replaceDirect(ROW, " ")
            .replaceDirect("\n", " ")
            .replaceDirect("\r", " ")
        val editor = p.editDirect()
        // Perf (v10.18.0): recording a refresh used
        // to sweep the whole catalog three times
        // (new-arrival rows, the known-id text, the
        // curated/auto/external counts), flattening
        // every id four replaces at a time on each
        // sweep. One pass now flattens each id once
        // and gathers all three; the log rows (same
        // 80 cap, same order), the id text and the
        // trend numbers are byte-for-byte the same.
        val trackNew = knownRaw != null &&
            known.isNotEmptyDirect()
        // Perf (v10.34.0): rows cap at 80 and the
        // id text runs ~24 chars per app; both
        // presized, same text and rows.
        val rows = arrayListDirect<String>(80)
        val idsText = stringBuilderDirect(apps.sizeDirect() * 24)
        var curatedCount = 0
        var autoCount = 0
        var externalCount = 0
        var firstId = true
        for (app in apps) {
            val flatId = flat(app.id)
            if (!firstId) idsText.appendDirect("\n")
            firstId = false
            idsText.appendDirect(flatId)
            if (app.origin == "curated") curatedCount++
            if (app.isExternal) {
                externalCount++
            } else if (app.origin == "auto") {
                autoCount++
            }
            if (trackNew && rows.sizeDirect() < 80 &&
                flatId !in known
            ) {
                rows.addDirect(
                    "$now$SEP$flatId$SEP" + flat(app.name),
                )
            }
        }
        if (rows.isNotEmptyDirect()) {
            if (rows.sizeDirect() < 80) {
                for (entry in log(context)) {
                    rows.addDirect(
                        "${entry.timeMillis}$SEP" +
                            "${entry.appId}$SEP${entry.appName}",
                    )
                    if (rows.sizeDirect() >= 80) break
                }
            }
            editor.putStringDirect(KEY_LOG, rows.joinDirect(ROW))
        }
        editor.putStringDirect(KEY_IDS, idsText.toStringDirect())
        val point = snapshotPointEntry(
            timeMillis = now,
            total = apps.sizeDirect(),
            curated = curatedCount,
            auto = autoCount,
            external = externalCount,
        )
        val existing = points(context)
        val last = existing.lastDirectOrNull()
        val sameDay = last != null &&
            last.timeMillis / 86_400_000L == now / 86_400_000L
        val updated = when {
            last == null -> listOfDirect(point)
            sameDay && last.total == point.total -> existing
            sameDay -> existing.dropLastDirect(1) + point
            else -> existing + point
        }.takeLastDirect(60)
        editor.putStringDirect(
            KEY_POINTS,
            updated.joinDirect(ROW) {
                "${it.timeMillis},${it.total},${it.curated}," +
                    "${it.auto},${it.external}"
            },
        )
        editor.applyDirect()
        return log(context) to updated
    }

    fun log(context: Context): List<NewlyAddedEntry> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringDirect(KEY_LOG, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val cached = logCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        // Perf (v6.56.0): split + mapNotNull was two
        // passes; collect once. Same entries, bad rows
        // still skipped.
        // v9.1.0: same 80 cap writes enforce; negative
        // times are corrupt rows, skip them.
        val out = arrayListDirect<NewlyAddedEntry>(80)
        // Fail-safe (v10.0.0): segment scan stops at
        // 80 entries instead of splitting the whole
        // corrupt string first; id/name clamp to the
        // catalog field cap. Normal rows unchanged.
        var start = 0
        while (start <= raw.lengthDirect() && out.sizeDirect() < 80) {
            val hit = raw.indexOfDirect(ROW, start)
            val end = if (hit < 0) raw.lengthDirect() else hit
            val row = raw.substringDirect(start, end)
            val parts = row.splitDirect(SEP)
            if (parts.sizeDirect() >= 3) {
                val time = parts[0].toLongOrNullDirect()
                if (time != null && time >= 0L) {
                    out.addDirect(
                        NewlyAddedEntry(
                            time,
                            parts[1].takeDirect(200),
                            parts[2].takeDirect(200),
                        ),
                    )
                }
            }
            if (hit < 0) break
            start = hit + ROW.lengthDirect()
        }
        logCache = LogCache(raw, out)
        return out
    }

    fun points(context: Context): List<SnapshotPoint> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringDirect(KEY_POINTS, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val cached = pointsCache
        if (cached != null && cached.raw == raw) {
            return cached.points
        }
        // Perf (v6.56.0): one pass, numbers straight
        // into slots (unparseable fields still dropped,
        // rows under five numbers still skipped).
        val out = arrayListDirect<SnapshotPoint>(60)
        // Fail-safe (v10.0.0): segment scan, keep only
        // the newest 60 in hand instead of collecting
        // every corrupt row then trimming.
        var segStart = 0
        while (segStart <= raw.lengthDirect()) {
            val segHit = raw.indexOfDirect(ROW, segStart)
            val segEnd = if (segHit < 0) raw.lengthDirect() else segHit
            val row = raw.substringDirect(segStart, segEnd)
            val n = longArrayDirect(5)
            var count = 0
            for (field in row.splitDirect(",")) {
                val v = field.toLongOrNullDirect() ?: continue
                if (count < 5) n[count] = v
                count++
            }
            if (count < 5) {
                if (segHit < 0) break
                segStart = segHit + ROW.lengthDirect()
                continue
            }
            // Fail-safe (v9.1.0): counts were Long->Int
            // narrowed raw, so a corrupt huge value
            // wrapped negative and broke the trend
            // chart; clamp to 0..Int.MAX. Non-positive
            // times are corrupt rows. Reads keep only
            // the newest 60, same as writes.
            if (n[0] <= 0L) {
                if (segHit < 0) break
                segStart = segHit + ROW.lengthDirect()
                continue
            }
            fun countAt(i: Int): Int = n[i]
                .coerceInDirect(0L, SharedIntMaxValue.toLongDirect())
                .toIntDirect()
            out.addDirect(
                snapshotPointEntry(
                    n[0], countAt(1), countAt(2),
                    countAt(3), countAt(4),
                ),
            )
            if (out.sizeDirect() > 60) out.removeAt(0)
            if (segHit < 0) break
            segStart = segHit + ROW.lengthDirect()
        }
        pointsCache = PointsCache(raw, out)
        return out
    }
}

/** One downloaded package sitting in the store cache. */
@Immutable
data class OfflinePackage(
    val file: File,
    val app: CatalogApp?,
    val versionLabel: String,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val partial: Boolean,
)

/**
 * Offline packages live in cacheDir/downloads, named
 * "<appId>-<version>.apk" (plus ".part" while downloading) by the
 * downloader. Scan that folder directly; no data-layer help needed.
 */
object OfflinePackages {
    // Perf (v10.18.0): list() rebuilt the
    // "<id>-" prefix table over the whole catalog
    // on every offline-page / monthly-report
    // entry. One cache keyed by the catalog
    // list's identity serves repeats; a refresh
    // swaps the list and it rebuilds once. The
    // first-match owner rule is unchanged.
    // UI-thread callers only (composition).
    private var prefixIndexSource:
        List<CatalogApp>? = null
    private var prefixIndexCache:
        HashMap<String, Int>? = null

    private fun prefixIndexFor(
        apps: List<CatalogApp>,
    ): HashMap<String, Int> {
        val cached = prefixIndexCache
        if (cached != null &&
            prefixIndexSource === apps
        ) {
            return cached
        }
        val out = hashMapDirect<String, Int>(apps.sizeDirect() * 2)
        for (i in apps.indicesDirect()) {
            val prefix = apps[i].id + "-"
            if (prefix !in out) out[prefix] = i
        }
        prefixIndexSource = apps
        prefixIndexCache = out
        return out
    }

    fun dir(context: Context): File =
        fileDirect(context.cacheDir, "downloads")
            .applyDirect { if (!exists()) mkdirs() }

    fun list(context: Context, apps: List<CatalogApp>): List<OfflinePackage> {
        val files = dir(context).listFilesDirect()
            ?: return emptyListDirect()
        // Perf (v6.48.0): every cached file used to
        // rebuild "<id>-" for all 342 apps while
        // scanning for its owner, and the list went
        // through filter + map + a sorting copy.
        // Prefixes are built once for the whole
        // listing, files are collected in one pass
        // and sorted in place (stable). The owner is
        // still the first catalog match, exactly as
        // before; same list, same order.
        // Perf (v6.59.0): direct presized fill, same
        // prefixes in the same order.
        // Perf (v6.81.0): prefix -> first catalog index,
        // so each file checks only its hyphen candidates
        // instead of scanning ~1000 prefixes. First-match
        // owner semantics are unchanged.
        // Perf (v10.18.0): cached table, see
        // prefixIndexFor; same prefixes, same
        // first-match indices.
        val prefixIndex = prefixIndexFor(apps)
        val out = arrayListDirect<OfflinePackage>(files.sizeDirect())
        for (file in files) {
            val name = file.name
            if (!file.isFileDirect() ||
                (!name.endsWithDirect(".apk") &&
                    !name.endsWithDirect(".apk.part"))
            ) {
                continue
            }
            val partial = name.endsWithDirect(".part")
            val base = name.removeSuffixDirect(".part")
                .removeSuffixDirect(".apk")
            var app: CatalogApp? = null
            var version = ""
            var bestIndex = SharedIntMaxValue
            var bestPrefix: String? = null
            for (i in base.indicesDirect()) {
                if (base[i] != '-') continue
                val prefix = base.substringDirect(0, i + 1)
                val index = prefixIndex[prefix] ?: continue
                if (index < bestIndex) {
                    bestIndex = index
                    bestPrefix = prefix
                }
            }
            if (bestPrefix != null) {
                app = apps[bestIndex]
                version = base.removePrefixDirect(bestPrefix)
            }
            if (app == null) {
                version = base.substringAfterLastDirect("-", "")
            }
            out.addDirect(
                OfflinePackage(
                    file = file,
                    app = app,
                    versionLabel = version,
                    sizeBytes = file.lengthDirect(),
                    modifiedMillis = file.lastModifiedDirect(),
                    partial = partial,
                ),
            )
        }
        out.sortByLongDescendingDirect { it.modifiedMillis }
        return out
    }

    // Perf (v10.15.0): count + bytes only, for rows
    // that show just those two numbers. list() builds
    // a prefix table over the whole catalog, matches
    // every file to its owner and sorts; none of that
    // changes the count or the byte total, which use
    // the same file filter as list().
    fun totals(context: Context): Pair<Int, Long> {
        val files = dir(context).listFilesDirect()
            ?: return 0 to 0L
        var count = 0
        var bytes = 0L
        for (file in files) {
            val name = file.name
            if (!file.isFileDirect() ||
                (!name.endsWithDirect(".apk") &&
                    !name.endsWithDirect(".apk.part"))
            ) {
                continue
            }
            count++
            bytes += file.lengthDirect()
        }
        return count to bytes
    }
}

/** Plain-language permission group for the detail page. */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class PermissionGroup(
    val title: String,
    val explanation: String,
    val items: List<String>,
)

// Perf (v6.42.0): these tables used to be rebuilt on
// every groupPermissions call (every detail-page
// open); they are built once at file level now.
private val PERMISSION_PLAIN = mapOfDirect(
    "INTERNET" to "上网",
    "ACCESS_NETWORK_STATE" to "看网络状态",
    "ACCESS_WIFI_STATE" to "看 Wi-Fi 状态",
    "CHANGE_WIFI_STATE" to "开关 Wi-Fi",
    "CHANGE_NETWORK_STATE" to "切换网络",
    "READ_EXTERNAL_STORAGE" to "读文件",
    "WRITE_EXTERNAL_STORAGE" to "写文件",
    "READ_MEDIA_IMAGES" to "读相册图片",
    "READ_MEDIA_VIDEO" to "读相册视频",
    "READ_MEDIA_AUDIO" to "读音乐文件",
    "MANAGE_EXTERNAL_STORAGE" to "管理全部文件",
    "CAMERA" to "用相机",
    "RECORD_AUDIO" to "用麦克风录音",
    "ACCESS_FINE_LOCATION" to "精确位置",
    "ACCESS_COARSE_LOCATION" to "大概位置",
    "ACCESS_BACKGROUND_LOCATION" to "后台位置",
    "POST_NOTIFICATIONS" to "发通知",
    "VIBRATE" to "震动",
    "WAKE_LOCK" to "保持唤醒",
    "FOREGROUND_SERVICE" to "前台服务",
    "RECEIVE_BOOT_COMPLETED" to "开机自启",
    "REQUEST_INSTALL_PACKAGES" to "安装应用",
    "QUERY_ALL_PACKAGES" to "查看已装应用",
    "READ_CONTACTS" to "读通讯录",
    "WRITE_CONTACTS" to "改通讯录",
    "READ_CALENDAR" to "读日历",
    "WRITE_CALENDAR" to "改日历",
    "READ_SMS" to "读短信",
    "SEND_SMS" to "发短信",
    "CALL_PHONE" to "打电话",
    "READ_PHONE_STATE" to "看电话状态",
    "BLUETOOTH" to "蓝牙",
    "BLUETOOTH_CONNECT" to "连接蓝牙设备",
    "BLUETOOTH_SCAN" to "扫描蓝牙设备",
    "NFC" to "NFC 近场通信",
    "USE_BIOMETRIC" to "指纹/人脸解锁",
    "USE_FINGERPRINT" to "指纹解锁",
    "SCHEDULE_EXACT_ALARM" to "精确闹钟",
    "USE_EXACT_ALARM" to "精确闹钟",
    "SYSTEM_ALERT_WINDOW" to "悬浮窗",
    "FLASHLIGHT" to "手电筒",
    "BODY_SENSORS" to "身体传感器",
    "ACTIVITY_RECOGNITION" to "识别运动状态",
)
private fun permissionBucket(name: String): String = when (name) {
    "INTERNET", "ACCESS_NETWORK_STATE", "ACCESS_WIFI_STATE",
    "CHANGE_WIFI_STATE", "CHANGE_NETWORK_STATE" -> "网络"
    "READ_EXTERNAL_STORAGE", "WRITE_EXTERNAL_STORAGE",
    "READ_MEDIA_IMAGES", "READ_MEDIA_VIDEO", "READ_MEDIA_AUDIO",
    "MANAGE_EXTERNAL_STORAGE" -> "存储"
    "CAMERA", "RECORD_AUDIO" -> "相机麦克风"
    "ACCESS_FINE_LOCATION", "ACCESS_COARSE_LOCATION",
    "ACCESS_BACKGROUND_LOCATION" -> "位置"
    "POST_NOTIFICATIONS" -> "通知"
    else -> "其他"
}
private val PERMISSION_EXPLANATIONS = mapOfDirect(
    "网络" to "能上网、能看当前连的是 Wi-Fi 还是流量。" +
        "绝大多数 App 都需要这一组；没有它就没法联网更新内容。",
    "存储" to "能读或写手机里的文件，比如相册、下载目录。" +
        "管文件、看图、听歌类 App 常见；如果一个小工具要读全部文件，" +
        "可以多留个心眼。",
    "相机麦克风" to "能打开相机或麦克风。扫码、拍照、语音类功能需要；" +
        "系统会在真正使用时再问你一次，可以拒绝。",
    "位置" to "能知道你在哪。精确位置能定位到街道，" +
        "大概位置只能知道城市范围；后台位置是关掉 App 也能定位，" +
        "最值得留意。",
    "通知" to "能给你发通知。关掉它不影响 App 本身使用，" +
        "只是收不到提醒。",
    "其他" to "上面几组之外的权限。震动、保持唤醒这类很常见；" +
        "读通讯录、读短信、安装应用这类比较敏感，" +
        "想想这个 App 的功能到底需不需要。",
)
private val PERMISSION_GROUP_ORDER = listOfDirect("网络", "存储", "相机麦克风", "位置", "通知", "其他")

/**
 * Group raw permission names (already stripped of the
 * "android.permission." prefix by the data layer) into plain-language
 * buckets. Unknown permissions keep their raw name under 其他 so
 * nothing is hidden.
 */
fun groupPermissions(raw: List<String>): List<PermissionGroup> {
    // One pass: dedupe (first occurrence wins, as
    // distinct() did) straight into the buckets.
    // Perf (v10.34.0): presized to the raw list
    // (capped) and the six buckets; same groups.
    val seen = hashSetDirect<String>(
        minDirect(raw.sizeDirect() * 2, 512),
    )
    val grouped =
        hashMapDirect<String, ArrayList<String>>(16)
    for (name in raw) {
        if (seen.addDirect(name)) {
            grouped.getOrPutDirect(permissionBucket(name)) {
                arrayListDirect()
            }.addDirect(name)
        }
    }
    // Perf (v6.57.0): mapNotNull + map + sorted was
    // three passes; collect groups directly and sort
    // plain names in place. Same groups and order.
    val groups = arrayListDirect<PermissionGroup>(6)
    for (title in PERMISSION_GROUP_ORDER) {
        val names = grouped[title] ?: continue
        val items = arrayListDirect<String>(names.sizeDirect())
        for (name in names) {
            items.addDirect(PERMISSION_PLAIN[name] ?: name)
        }
        items.sortDirect()
        groups.addDirect(
            PermissionGroup(
                title = title,
                explanation =
                    PERMISSION_EXPLANATIONS.getValueDirect(title),
                items = items,
            ),
        )
    }
    return groups
}


/**
 * v0.8.0 UI-local switches the data layer does not carry yet:
 * download-finished auto-install and AMOLED pure-black dark.
 * Same "tuxunopen-ui" prefs file as the font scale.
 */
object UiPrefsStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_AUTO_INSTALL = "autoInstall"
    private const val KEY_AMOLED = "amoledDark"
    private const val KEY_UPDATE_NOTIFY = "updateNotify"
    private const val KEY_NOTIFIED_UPDATES = "notifiedUpdates"
    private const val KEY_ONBOARDING_DONE = "onboardingDone"

    fun autoInstall(context: Context): Boolean =
        context.cachedPrefsEntry(PREFS)
            .getBooleanDirect(KEY_AUTO_INSTALL, false)

    fun saveAutoInstall(context: Context, value: Boolean) {
        context.cachedPrefsEntry(PREFS).editDirect()
            .putBooleanDirect(KEY_AUTO_INSTALL, value)
            .applyDirect()
    }

    // Perf (v10.26.0): these three switches are
    // re-read on every StoreState build; rememberDirect
    // each once read/saved. Writes only happen
    // through the save functions below (backup
    // restore included), so the remembered value
    // can never go stale. autoInstall is NOT
    // cached: SettingsStore.save mirrors it into
    // this same prefs file behind our back.
    @Volatile
    private var cachedAmoledDark: Boolean? = null

    @Volatile
    private var cachedUpdateNotify: Boolean? = null

    @Volatile
    private var cachedOnboardingDone: Boolean? = null

    fun amoledDark(context: Context): Boolean {
        cachedAmoledDark?.letDirect { return it }
        val value = context.cachedPrefsEntry(PREFS)
            .getBooleanDirect(KEY_AMOLED, false)
        cachedAmoledDark = value
        return value
    }

    fun saveAmoledDark(context: Context, value: Boolean) {
        cachedAmoledDark = value
        context.cachedPrefsEntry(PREFS).editDirect()
            .putBooleanDirect(KEY_AMOLED, value)
            .applyDirect()
    }

    /** Update-available notification (v0.9.0, UI-local pref).
     *  Default on, like the download-finished reminder; the
     *  last-notified set below keeps it from repeating. */
    fun updateNotify(context: Context): Boolean {
        cachedUpdateNotify?.letDirect { return it }
        val value = context.cachedPrefsEntry(PREFS)
            .getBooleanDirect(KEY_UPDATE_NOTIFY, true)
        cachedUpdateNotify = value
        return value
    }

    fun saveUpdateNotify(context: Context, value: Boolean) {
        cachedUpdateNotify = value
        context.cachedPrefsEntry(PREFS).editDirect()
            .putBooleanDirect(KEY_UPDATE_NOTIFY, value)
            .applyDirect()
    }

    // Perf (v10.20.0): raw parse cache, same shape
    // as the snapshot caches above. Same keys, same
    // order; callers only read or add into a copy.
    private class NotifiedCache(
        val raw: String,
        val keys: Set<String>,
    )

    @Volatile
    private var notifiedCache: NotifiedCache? = null

    /** "appId@version" keys already notified about, so a refresh
     *  that finds the same updates again stays quiet. */
    fun notifiedUpdates(context: Context): Set<String> {
        // Perf (v6.55.0): one pass, as above.
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringDirect(KEY_NOTIFIED_UPDATES, "") ?: return emptySetDirect()
        val cached = notifiedCache
        if (cached != null && cached.raw == raw) {
            return cached.keys
        }
        // Perf (v10.34.0): presized; the scan cap
        // below still guards hostile text.
        val out = linkedHashSetDirect<String>(64)
        // Fail-safe (v10.0.0): line scan capped at
        // 10000 keys / 512 chars (a real key is
        // appId@version, far shorter).
        var start = 0
        while (start <= raw.lengthDirect() && out.sizeDirect() < 10_000) {
            val hit = raw.indexOfDirect('\n', start)
            val end = if (hit < 0) raw.lengthDirect() else hit
            if (end > start && end - start <= 512) {
                val key = raw.substringDirect(start, end)
                if (key.isNotBlankDirect()) out.addDirect(key)
            }
            if (hit < 0) break
            start = hit + 1
        }
        notifiedCache = NotifiedCache(raw, out)
        return out
    }

    /** First-launch onboarding (v1.0.0). Existing users who
     *  already dismissed the old welcome card count as done, so
     *  an upgrade never replays the intro at them. */
    fun onboardingDone(context: Context): Boolean {
        cachedOnboardingDone?.letDirect { return it }
        val prefs = context.cachedPrefsEntry(PREFS)
        val value = prefs.getBooleanDirect(KEY_ONBOARDING_DONE, false) ||
            prefs.getBooleanDirect("welcomeSeen", false)
        cachedOnboardingDone = value
        return value
    }

    fun saveOnboardingDone(context: Context, value: Boolean) {
        // Saving false does not by itself make the
        // verdict false (the legacy welcomeSeen key
        // may still say done), so only a true save
        // is remembered; false clears the memo and
        // the next read recomputes exactly as
        // before.
        cachedOnboardingDone = if (value) true else null
        context.cachedPrefsEntry(PREFS)
            .editDirect().putBooleanDirect(KEY_ONBOARDING_DONE, value).applyDirect()
    }

    fun saveNotifiedUpdates(context: Context, keys: Set<String>) {
        // Perf (v6.66.0): sorted() + joinToString
        // copied twice; sort the copy in place and
        // build the text directly. Same text.
        val sorted = arrayListDirect(keys)
        sorted.sortDirect()
        val text = buildStringDirect(
            if (sorted.sizeDirect() > 10_000) 240_000
            else sorted.sizeDirect() * 24,
        ) {
            var first = true
            var written = 0
            for (key in sorted) {
                if (written >= 10_000) break
                if (key.isBlankDirect() ||
                    key.lengthDirect() > 512
                ) {
                    continue
                }
                if (!first) appendDirect("\n")
                first = false
                appendDirect(key)
                written++
            }
        }
        context.cachedPrefsEntry(PREFS).editDirect()
            .putStringDirect(KEY_NOTIFIED_UPDATES, text)
            .applyDirect()
    }
}

// Perf (v10.26.0): the notification service is
// the same app-scoped object every time; asking
// the system for it again per notification was
// a service lookup for nothing. The channel is
// still created on every post exactly as
// before, so a user-deleted channel still
// comes back.
@Volatile
private var cachedNotificationManager:
    android.app.NotificationManager? = null

private fun notificationManager(
    context: Context,
): android.app.NotificationManager {
    cachedNotificationManager?.letDirect { return it }
    val manager = context.applicationContext
        .getSystemServiceDirect(SharedNotificationService)
        as android.app.NotificationManager
    cachedNotificationManager = manager
    return manager
}

/**
 * Posts the "updates available" notification when a catalog refresh
 * finds newer versions of installed apps (v0.9.0). UI-layer because
 * the toggle is a UI-local pref; channel and icon follow the
 * download-finished notification in the data layer.
 */
object UpdateNotifier {
    private const val CHANNEL_ID = "updates"
    private const val NOTIFICATION_ID = 9101

    fun notifyUpdates(context: Context, apps: List<CatalogApp>) {
        if (apps.isEmptyDirect()) return
        try {
            val manager = notificationManager(context)
            if (SharedSdkInt >=
                SharedVersionCodeO
            ) {
                manager.createNotificationChannel(
                    android.app.NotificationChannel(
                        CHANNEL_ID,
                        "更新提醒",
                        SharedNotificationImportanceDefault,
                    ),
                )
            }
            val launch = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
            val pending = if (launch == null) {
                null
            } else {
                android.app.PendingIntent.getActivity(
                    context,
                    NOTIFICATION_ID,
                    launch.addFlagsDirect(
                        SharedIntentFlagNewTask or
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    ),
                    SharedPendingFlagUpdateCurrent or
                        SharedPendingFlagImmutable,
                )
            }
            // Perf (v6.66.0): joinToString lambda
            // pass; build directly. Same text.
            // Cap (v10.6.0): every updated app name
            // used to ride into the notification
            // body; with many updates the text blew
            // past what a notification can carry and
            // the reminder silently never posted.
            val names = buildStringDirect(1024) {
                var shown = 0
                for (app in apps) {
                    if (shown >= 20) break
                    if (shown > 0) appendDirect("、")
                    appendDirect(app.name)
                    appendDirect(" ")
                    appendDirect(app.versionName)
                    shown++
                    // Early stop (v10.30.0): the
                    // body caps at 4000 below;
                    // building past it only to
                    // truncate was wasted work.
                    // The truncated text (and
                    // the 等 N 个 suffix position)
                    // is byte-identical.
                    if (length >= 4000) break
                }
                if (apps.sizeDirect() > shown) {
                    appendDirect(" 等 ${apps.sizeDirect()} 个")
                }
            }.takeDirect(4000)
            val builder = androidx.core.app.NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(com.tuxunopen.android.R.mipmap.ic_launcher)
                .setContentTitle("有 ${apps.sizeDirect()} 个 App 出了新版")
                .setContentText(names)
                .setStyle(
                    androidx.core.app.NotificationCompat.BigTextStyle()
                        .bigText(names + "\n打开 TuxunOpen 的「更新」页就能装。"),
                )
                .setAutoCancel(true)
            if (pending != null) builder.setContentIntent(pending)
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
            // A failed reminder must never break a catalog refresh.
        }
    }
}

/**
 * Posts the "your subscribed category/author has new apps"
 * notification (v1.9.0). The inbox entries themselves are
 * written by the data layer (CatalogSubscriptionStore
 * .recordAlerts); this only raises the system notification,
 * on its own channel so it can be muted separately from
 * update reminders.
 */
object SubscriptionNotifier {
    private const val CHANNEL_ID = "subscriptions"
    private const val NOTIFICATION_ID = 9102

    fun notifyAlerts(
        context: Context,
        alerts: List<com.tuxunopen.android.data
            .CatalogSubscriptionAlert>,
    ) {
        // Perf (v6.59.0): direct collect, same alerts.
        val real =
            ArrayList<com.tuxunopen.android.data
                .CatalogSubscriptionAlert>()
        for (alert in alerts) {
            if (!alert.isEmpty) real.addDirect(alert)
        }
        if (real.isEmptyDirect()) return
        try {
            val manager = notificationManager(context)
            if (SharedSdkInt >=
                SharedVersionCodeO
            ) {
                manager.createNotificationChannel(
                    android.app.NotificationChannel(
                        CHANNEL_ID,
                        "订阅提醒",
                        android.app.NotificationManager
                            .IMPORTANCE_DEFAULT,
                    ),
                )
            }
            val launch = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
            val pending = if (launch == null) {
                null
            } else {
                android.app.PendingIntent.getActivity(
                    context,
                    NOTIFICATION_ID,
                    launch.addFlagsDirect(
                        SharedIntentFlagNewTask or
                            android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    ),
                    SharedPendingFlagUpdateCurrent or
                        SharedPendingFlagImmutable,
                )
            }
            val headline = com.tuxunopen.android.data
                .CatalogSubscriptionAlerts.batchSummary(real)
            // Perf (v6.66.0): joinToString lambda
            // pass; build directly. Same text.
            // Cap (v10.6.0): same notification-body
            // ceiling as the update reminder above;
            // at most 20 alert lines, 4000 chars.
            val lines = buildStringDirect(1024) {
                var shown = 0
                for (alert in real) {
                    if (shown >= 20) break
                    if (shown > 0) appendDirect("\n")
                    appendDirect(alert.summary())
                    appendDirect("：")
                    appendDirect(alert.appNamesLine())
                    shown++
                    // Early stop (v10.30.0): same
                    // 4000 cap as below; truncated
                    // text byte-identical.
                    if (length >= 4000) break
                }
                if (real.sizeDirect() > shown) {
                    appendDirect("\n等 ${real.sizeDirect()} 条订阅提醒")
                }
            }.takeDirect(4000)
            val builder = androidx.core.app.NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(
                    com.tuxunopen.android.R.mipmap.ic_launcher,
                )
                .setContentTitle(headline)
                .setContentText(lines.firstLineDirect() ?: "")
                .setStyle(
                    androidx.core.app.NotificationCompat.BigTextStyle()
                        .bigText(
                            lines +
                                "\n打开 TuxunOpen 的通知中心就能看详情。",
                        ),
                )
                .setAutoCancel(true)
            if (pending != null) builder.setContentIntent(pending)
            manager.notify(NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
            // A failed reminder must never break a catalog refresh.
        }
    }
}

/**
 * Favorite tags (分组标签), UI-local until the data layer carries
 * them: appId -> tag set, stored as one JSON object string.
 * Tags are user words; cap count/length so a paste accident cannot
 * bloat prefs.
 */
object FavoriteTagsStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY = "favoriteTags"
    const val MAX_TAGS_PER_APP = 6
    const val MAX_TAG_LENGTH = 12

    fun clean(tags: Collection<String>): List<String> {
        // Perf (v6.54.0): map + filter + map + distinct
        // + take was five passes; collect once, dedupe
        // after truncating, stop at the cap. Same tags.
        val out = arrayListDirect<String>(MAX_TAGS_PER_APP)
        val seen = hashSetDirect<String>(16)
        for (raw in tags) {
            val tag = raw.trimDirect().takeDirect(MAX_TAG_LENGTH)
            if (tag.isEmptyDirect() || !seen.addDirect(tag)) continue
            out.addDirect(tag)
            if (out.sizeDirect() >= MAX_TAGS_PER_APP) break
        }
        return out
    }

    // Perf (v10.19.0): raw parse cache (this parse
    // never looks at the clock, so no day key).
    // Same tags; callers copy before mutating.
    private class TagsCache(
        val raw: String,
        val entries: Map<String, List<String>>,
    )

    @Volatile
    private var tagsCache: TagsCache? = null

    fun load(context: Context): Map<String, List<String>> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringDirect(KEY, null) ?: return emptyMapDirect()
        val cached = tagsCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        val parsed = try {
            val root = jsonObjectDirect(raw)
            val out = linkedHashMapDirect<String, List<String>>()
            val keys = root.keysDirect()
            // Fail-safe (v10.0.0): cap keys scanned,
            // skip over-long ids, and never presize or
            // collect a corrupt giant tag array whole
            // (clean keeps at most 6). Normal tags
            // unchanged.
            var scanned = 0
            while (keys.hasNextDirect() && scanned < 10_000) {
                scanned++
                val id = keys.nextDirect()
                if (id.isBlankDirect() ||
                    id.lengthDirect() > 200
                ) {
                    continue
                }
                val arr = root.optJSONArrayDirect(id) ?: continue
                val rawTags =
                    arrayListDirect<String>(MAX_TAGS_PER_APP)
                val scan = minDirect(arr.lengthDirect(), 100)
                for (i in 0 until scan) {
                    rawTags.addDirect(arr.optStringDirect(i))
                }
                val tags = clean(rawTags)
                if (tags.isNotEmptyDirect()) out[id] = tags
            }
            out
        } catch (_: Exception) {
            emptyMapDirect()
        }
        tagsCache = TagsCache(raw, parsed)
        return parsed
    }

    fun save(context: Context, tagsById: Map<String, List<String>>) {
        val root = jsonObjectDirect()
        var written = 0
        for ((id, tags) in tagsById) {
            if (written >= 10_000) break
            if (id.isBlankDirect() || id.lengthDirect() > 200) {
                continue
            }
            val cleaned = clean(tags)
            if (cleaned.isEmptyDirect()) continue
            root.putDirect(id, jsonArrayDirect(cleaned))
            written++
        }
        context.cachedPrefsEntry(PREFS).editDirect()
            .putStringDirect(KEY, root.toStringDirect())
            .applyDirect()
    }
}

/**
 * v1.2.0 compare selection, the one v1.2.0 pref the data layer
 * does not carry: at most two app ids, newline-joined in pick
 * order, in the same "tuxunopen-ui" prefs file. Speed limit,
 * offline mode and update subscriptions live in the data layer
 * (StoreSettings / UpdateSubscriptionStore) and are NOT
 * duplicated here.
 */
object V12Prefs {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_COMPARE_IDS = "compareIds"

    // Perf (v10.20.0): raw parse cache, same shape
    // as above. Same ids, same order.
    private class CompareCache(
        val raw: String,
        val ids: List<String>,
    )

    @Volatile
    private var compareCache: CompareCache? = null

    fun compareIds(context: Context): List<String> {
        // Perf (v6.54.0): split + filter + distinct +
        // take was four passes; collect once, stop at
        // two. Same ids in the same order.
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringDirect(KEY_COMPARE_IDS, "") ?: return emptyListDirect()
        val cached = compareCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        val out = arrayListDirect<String>(2)
        // Fail-safe (v10.0.0): line scan stops at two
        // picks instead of splitting a corrupt giant
        // string whole; over-long ids never match a
        // catalog app. Normal picks unchanged.
        var start = 0
        while (start <= raw.lengthDirect() && out.sizeDirect() < 2) {
            val hit = raw.indexOfDirect('\n', start)
            val end = if (hit < 0) raw.lengthDirect() else hit
            if (end > start && end - start <= 200) {
                val id = raw.substringDirect(start, end)
                if (id.isNotBlankDirect() && id !in out) {
                    out.addDirect(id)
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        compareCache = CompareCache(raw, out)
        return out
    }

    fun saveCompareIds(context: Context, ids: List<String>) {
        // Perf (v6.54.0): distinct + take + join was
        // three passes; collect the first two distinct
        // ids once. Same stored value.
        val out = arrayListDirect<String>(2)
        for (id in ids) {
            if (id in out) continue
            out.addDirect(id)
            if (out.sizeDirect() >= 2) break
        }
        context.cachedPrefsEntry(PREFS).editDirect()
            .putStringDirect(KEY_COMPARE_IDS, out.joinDirect("\n"))
            .applyDirect()
    }
}

/**
 * v1.4.0 download plan, the one v1.4.0 store the data layer
 * does not carry: rating notes, home sections and catalog
 * change history live in the data layer (PersonalNotesStore /
 * HomeSectionsStore / CatalogSnapshotStore.history) and are
 * NOT duplicated here. Same "tuxunopen-ui" prefs file.
 */

/**
 * Download plan （下载计划）: big packages only on Wi-Fi, optionally
 * only inside a daily time window. Enforced in
 * [StoreState.download] before any transfer starts, so a blocked
 * download says why instead of silently eating mobile data.
 * thresholdMb 0 = every download counts as "big". An unknown
 * package size also counts as big (never guess it is small).
 */
@Immutable
data class DownloadPlan(
    val enabled: Boolean = false,
    val thresholdMb: Int = 50,
    val windowEnabled: Boolean = false,
    val startHour: Int = 0,
    val endHour: Int = 7,
) {
    /** True when [hour] (0-23) is inside the window; wraps midnight. */
    fun inWindow(hour: Int): Boolean {
        val start = startHour.coerceInDirect(0, 23)
        val end = endHour.coerceInDirect(0, 23)
        if (start == end) return true
        return if (start < end) {
            hour in start until end
        } else {
            hour >= start || hour < end
        }
    }

    fun isBig(apkSizeBytes: Long): Boolean =
        thresholdMb <= 0 || apkSizeBytes <= 0 ||
            apkSizeBytes >= thresholdMb.toLongDirect() * 1024L * 1024L

    /**
     * Plain-language reason this download must wait, or null when
     * it may start now.
     */
    fun blockReason(
        apkSizeBytes: Long,
        isWifi: Boolean,
        hourOfDay: Int,
    ): String? {
        if (!enabled || !isBig(apkSizeBytes)) return null
        val sizeText = if (thresholdMb <= 0) {
            "所有下载"
        } else {
            "${thresholdMb}MB 以上的下载"
        }
        if (!isWifi) {
            return "下载计划开着：$sizeText 只在 Wi-Fi 下。" +
                "现在不是 Wi-Fi，连上 Wi-Fi 再下，" +
                "或去「我的 → 设置 → 下载计划」改规则。"
        }
        if (windowEnabled && !inWindow(hourOfDay)) {
            return "下载计划开着：$sizeText 只在每天 " +
                "${startHour.coerceInDirect(0, 23)}:00–" +
                "${endHour.coerceInDirect(0, 23)}:00 下载。" +
                "等到了时段再下，或去「我的 → 设置 → 下载计划」改规则。"
        }
        return null
    }
}

object DownloadPlanStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_ENABLED = "downloadPlanEnabled"
    private const val KEY_THRESHOLD = "downloadPlanThresholdMb"
    private const val KEY_WINDOW = "downloadPlanWindow"
    private const val KEY_START = "downloadPlanStartHour"
    private const val KEY_END = "downloadPlanEndHour"

    val thresholdPresetsMb = listOfDirect(0, 10, 50, 100, 200)

    // Perf (v10.26.0): the whole plan is re-read on
    // every StoreState build; remember it once
    // loaded/saved. Save refreshes the memo with
    // exactly the clamps load() would read back,
    // and writes only happen here, so a changed
    // plan applies at once. Same plan either way.
    @Volatile
    private var cachedPlan: DownloadPlan? = null

    fun load(context: Context): DownloadPlan {
        cachedPlan?.letDirect { return it }
        val p = context.cachedPrefsEntry(PREFS)
        val plan = DownloadPlan(
            enabled = p.getBooleanDirect(KEY_ENABLED, false),
            thresholdMb = p.getIntDirect(KEY_THRESHOLD, 50)
                .coerceInDirect(0, 10_000),
            windowEnabled = p.getBooleanDirect(KEY_WINDOW, false),
            startHour = p.getIntDirect(KEY_START, 0).coerceInDirect(0, 23),
            endHour = p.getIntDirect(KEY_END, 7).coerceInDirect(0, 23),
        )
        cachedPlan = plan
        return plan
    }

    fun save(context: Context, plan: DownloadPlan) {
        val clamped = plan.copy(
            thresholdMb = plan.thresholdMb
                .coerceInDirect(0, 10_000),
            startHour = plan.startHour.coerceInDirect(0, 23),
            endHour = plan.endHour.coerceInDirect(0, 23),
        )
        cachedPlan = clamped
        context.cachedPrefsEntry(PREFS).editDirect()
            .putBooleanDirect(KEY_ENABLED, clamped.enabled)
            .putIntDirect(KEY_THRESHOLD, clamped.thresholdMb)
            .putBooleanDirect(KEY_WINDOW, clamped.windowEnabled)
            .putIntDirect(KEY_START, clamped.startHour)
            .putIntDirect(KEY_END, clamped.endHour)
            .applyDirect()
    }
}




// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal fun snapshotPointDirect(
    timeMillis: Long,
    total: Int,
    curated: Int,
    auto: Int,
    external: Int,
): SnapshotPoint = SnapshotPoint(timeMillis = timeMillis, total = total, curated = curated, auto = auto, external = external)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun FontScaleStore.factorFontScaleStoreEntry(level: Int): Float =
    factor(level = level)

internal fun FontScaleStore.loadFontScaleStoreEntry(context: Context, legacyLargeFont: Boolean): Int =
    load(context = context, legacyLargeFont = legacyLargeFont)

internal fun FontScaleStore.saveFontScaleStoreEntry(context: Context, level: Int) =
    save(context = context, level = level)

internal fun UiPrefsStore.autoInstallUiPrefsStoreEntry(context: Context): Boolean =
    autoInstall(context = context)

internal fun UiPrefsStore.saveAutoInstallUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveAutoInstall(context = context, value = value)

internal fun UiPrefsStore.amoledDarkUiPrefsStoreEntry(context: Context): Boolean =
    amoledDark(context = context)

internal fun UiPrefsStore.saveAmoledDarkUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveAmoledDark(context = context, value = value)

internal fun UiPrefsStore.updateNotifyUiPrefsStoreEntry(context: Context): Boolean =
    updateNotify(context = context)

internal fun UiPrefsStore.saveUpdateNotifyUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveUpdateNotify(context = context, value = value)

internal fun UiPrefsStore.notifiedUpdatesUiPrefsStoreEntry(context: Context): Set<String> =
    notifiedUpdates(context = context)

internal fun UiPrefsStore.onboardingDoneUiPrefsStoreEntry(context: Context): Boolean =
    onboardingDone(context = context)

internal fun UiPrefsStore.saveOnboardingDoneUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveOnboardingDone(context = context, value = value)

internal fun UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(context: Context, keys: Set<String>) =
    saveNotifiedUpdates(context = context, keys = keys)

internal fun UpdateNotifier.notifyUpdatesUpdateNotifierEntry(context: Context, apps: List<CatalogApp>) =
    notifyUpdates(context = context, apps = apps)

internal fun SubscriptionNotifier.notifyAlertsSubscriptionNotifierEntry(
        context: Context,
        alerts: List<com.tuxunopen.android.data
            .CatalogSubscriptionAlert>,
    ) =
    notifyAlerts(context = context, alerts = alerts)

internal fun FavoriteTagsStore.cleanFavoriteTagsStoreEntry(tags: Collection<String>): List<String> =
    clean(tags = tags)

internal fun FavoriteTagsStore.loadFavoriteTagsStoreEntry(context: Context): Map<String, List<String>> =
    load(context = context)

internal fun V12Prefs.compareIdsV12PrefsEntry(context: Context): List<String> =
    compareIds(context = context)

internal fun V12Prefs.saveCompareIdsV12PrefsEntry(context: Context, ids: List<String>) =
    saveCompareIds(context = context, ids = ids)

internal fun DownloadPlanStore.loadDownloadPlanStoreEntry(context: Context): DownloadPlan =
    load(context = context)

internal fun DownloadPlanStore.saveDownloadPlanStoreEntry(context: Context, plan: DownloadPlan) =
    save(context = context, plan = plan)

internal fun groupPermissionsEntry(raw: List<String>): List<PermissionGroup> =
    groupPermissions(raw = raw)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun snapshotPointEntry(
    timeMillis: Long,
    total: Int,
    curated: Int,
    auto: Int,
    external: Int,
): SnapshotPoint =
    snapshotPointDirect(timeMillis = timeMillis, total = total, curated = curated, auto = auto, external = external)
