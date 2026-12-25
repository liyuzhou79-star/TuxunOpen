package com.tuxunopen.android.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.tuxunopen.android.MainActivity
import com.tuxunopen.android.R

import com.tuxunopen.android.data.cachedPrefsEntry

import com.tuxunopen.android.data.getValueEntry

import com.tuxunopen.android.data.hashMapEntry
import com.tuxunopen.android.data.linkedHashMapEntry
import com.tuxunopen.android.data.linkedHashSetEntry
import com.tuxunopen.android.data.longArrayEntry

import com.tuxunopen.android.data.arrayListEntry
import com.tuxunopen.android.data.hashSetEntry

import com.tuxunopen.android.data.sizeEntry
import com.tuxunopen.android.data.indicesEntry

import com.tuxunopen.android.data.SharedSdkInt
import com.tuxunopen.android.data.SharedVersionCodeO
import com.tuxunopen.android.data.SharedIntMaxValue
import com.tuxunopen.android.data.SharedIntentFlagNewTask
import com.tuxunopen.android.data.SharedPendingFlagUpdateCurrent
import com.tuxunopen.android.data.SharedPendingFlagImmutable
import com.tuxunopen.android.data.SharedNotificationImportanceDefault
import com.tuxunopen.android.data.SharedNotificationService
import com.tuxunopen.android.data.listFilesEntry
import com.tuxunopen.android.data.lastModifiedEntry
import com.tuxunopen.android.data.getSystemServiceEntry
import com.tuxunopen.android.data.addFlagsEntry
import com.tuxunopen.android.data.keysEntry
import com.tuxunopen.android.data.hasNextEntry
import com.tuxunopen.android.data.nextEntry
import com.tuxunopen.android.data.isFileEntry
import com.tuxunopen.android.data.addEntry
import com.tuxunopen.android.data.appendEntry
import com.tuxunopen.android.data.editEntry
import com.tuxunopen.android.data.putStringEntry
import com.tuxunopen.android.data.putBooleanEntry
import com.tuxunopen.android.data.putIntEntry
import com.tuxunopen.android.data.getStringEntry
import com.tuxunopen.android.data.getBooleanEntry
import com.tuxunopen.android.data.getIntEntry
import com.tuxunopen.android.data.toIntEntry
import com.tuxunopen.android.data.toLongEntry

import com.tuxunopen.android.data.putEntry
import com.tuxunopen.android.data.lengthEntry
import com.tuxunopen.android.data.toStringEntry
import com.tuxunopen.android.data.jsonObjectEntry
import com.tuxunopen.android.data.jsonArrayEntry
import com.tuxunopen.android.data.fileEntry

import com.tuxunopen.android.data.nowMillisEntry
import com.tuxunopen.android.data.optStringEntry
import com.tuxunopen.android.data.optJSONArrayEntry

import androidx.compose.runtime.Immutable
import android.content.Context
import com.tuxunopen.android.data.CatalogApp
import com.tuxunopen.android.data.letEntry
import com.tuxunopen.android.data.substringEntry
import java.io.File
import com.tuxunopen.android.data.takeEntry
import com.tuxunopen.android.data.takeLastEntry
import com.tuxunopen.android.data.replaceEntry
import com.tuxunopen.android.data.dropLastEntry
import com.tuxunopen.android.data.joinEntry
import com.tuxunopen.android.data.lastDirectOrNull
import com.tuxunopen.android.data.sortByLongDescendingEntry
import com.tuxunopen.android.data.trimEntry
import com.tuxunopen.android.data.splitEntry
import com.tuxunopen.android.data.indexOfEntry
import com.tuxunopen.android.data.minEntry
import com.tuxunopen.android.data.isBlankEntry
import com.tuxunopen.android.data.isNotBlankEntry
import com.tuxunopen.android.data.isEmptyEntry
import com.tuxunopen.android.data.isNotEmptyEntry
import com.tuxunopen.android.data.endsWithEntry
import com.tuxunopen.android.data.removePrefixEntry
import com.tuxunopen.android.data.removeSuffixEntry
import com.tuxunopen.android.data.substringAfterLastEntry
import com.tuxunopen.android.data.toLongOrNullEntry
import com.tuxunopen.android.data.coerceInDirect
import com.tuxunopen.android.data.coerceInEntry
import com.tuxunopen.android.data.getOrPutEntry
import com.tuxunopen.android.data.firstLineEntry
import com.tuxunopen.android.data.applyEntry
import com.tuxunopen.android.data.sortEntry
import com.tuxunopen.android.data.emptyListEntry
import com.tuxunopen.android.data.emptySetEntry
import com.tuxunopen.android.data.emptyMapEntry
import com.tuxunopen.android.data.listOfEntry
import com.tuxunopen.android.data.mapOfEntry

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
internal object FontScaleStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY = "fontScaleLevel"

    internal val labels = listOfEntry("标准", "大", "特大", "超大", "巨无霸")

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
        cachedLevel?.letEntry { return it }
        val p = context.cachedPrefsEntry(PREFS)
        if (!p.contains(KEY)) return if (legacyLargeFont) 1 else 0
        val level = p.getIntEntry(KEY, 0).coerceInEntry(0, 4)
        cachedLevel = level
        return level
    }

    internal fun save(context: Context, level: Int) {
        val clamped = level.coerceInEntry(0, 4)
        cachedLevel = clamped
        context.cachedPrefsEntry(PREFS).editEntry()
            .putIntEntry(KEY, clamped)
            .applyEntry()
    }
}

/** One catalog-size point for the stats trend chart. */
@Immutable
data class SnapshotPoint(
    val timeMillis: Long,
    val total: Int,
    val curated: Int,
    val auto: Int,
    val external: Int
)

/** One newly-added catalog entry, newest first in the log. */
@Immutable
data class NewlyAddedEntry(
    val timeMillis: Long,
    val appId: String,
    val appName: String
)

/**
 * Local catalog snapshots: remembers which app ids were known last
 * time so genuinely new arrivals can be logged, and records catalog
 * size points over time for the trend chart. The very first record
 * only sets the baseline — existing apps are never claimed as new.
 */
internal object CatalogSnapshotStore {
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
        val ids: Set<String>
    )

    @Volatile
    private var knownCache: KnownCache? = null

    private class LogCache(
        val raw: String,
        val entries: List<NewlyAddedEntry>
    )

    @Volatile
    private var logCache: LogCache? = null

    private class PointsCache(
        val raw: String,
        val points: List<SnapshotPoint>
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
        if (apps.isEmptyEntry()) return log(context) to points(context)
        val p = context.cachedPrefsEntry(PREFS)
        val knownRaw = p.getStringEntry(KEY_IDS, null)
        // Perf (v6.55.0): split + filter + toSet was
        // three passes; fill the set directly.
        val cachedKnown = knownCache
        val known: Set<String> = if (knownRaw == null) {
            emptySetEntry()
        } else if (cachedKnown != null &&
            cachedKnown.raw == knownRaw
        ) {
            cachedKnown.ids
        } else {
            // Perf (v10.34.0): known ids track the
            // catalog size; presized (capped, the
            // scan cap below still guards hostile
            // text) so the set never rehashes.
            val out = linkedHashSetEntry<String>(
                minEntry(apps.sizeEntry() * 2, 8192)
            )
            // Fail-safe (v10.0.0): scan line by line
            // instead of materializing every line, cap
            // at the catalog scan cap, and skip ids
            // longer than any catalog id can be (they
            // can never match). Normal ids unchanged.
            var start = 0
            while (start <= knownRaw.lengthEntry() &&
                out.sizeEntry() < 60_000
            ) {
                val hit = knownRaw.indexOfEntry('\n', start)
                val end = if (hit < 0) knownRaw.lengthEntry() else hit
                if (end > start && end - start <= 200) {
                    val id = knownRaw.substringEntry(start, end)
                    if (id.isNotBlankEntry()) out.addEntry(id)
                }
                if (hit < 0) break
                start = hit + 1
            }
            knownCache = KnownCache(knownRaw, out)
            out
        }
        val now = nowMillisEntry()
        // Fail-safe (v9.1.0): catalog id/name text is
        // mirror-supplied; a SEP/ROW/newline inside
        // would split log rows and known-id lines
        // apart and corrupt both stores. Flatten on
        // write and compare flattened, so dedupe
        // still works. Real ids/names have none.
        fun flat(v: String): String = v
            .replaceEntry(SEP, " ")
            .replaceEntry(ROW, " ")
            .replaceEntry("\n", " ")
            .replaceEntry("\r", " ")
        val editor = p.editEntry()
        // Perf (v10.18.0): recording a refresh used
        // to sweep the whole catalog three times
        // (new-arrival rows, the known-id text, the
        // curated/auto/external counts), flattening
        // every id four replaces at a time on each
        // sweep. One pass now flattens each id once
        // and gathers all three; the log rows (same
        // order), the id text and the trend numbers
        // are byte-for-byte the same.
        val trackNew = knownRaw != null &&
            known.isNotEmptyEntry()
        // newly-log-cap-300 (v10.503.0): the log
        // cap was 80 rows, but one catalog batch
        // often adds more than that (7426 -> 7510
        // netted 84), so the tail of a single
        // batch never entered the log while the
        // known baseline still moved on. Cap is
        // now 300 on write and read alike; old
        // rows stay, the oldest drop past 300.
        // Perf (v10.34.0): rows cap at 300 and the
        // id text runs ~24 chars per app; both
        // presized, same text and rows.
        val rows = arrayListEntry<String>(300)
        val idsText = StringBuilder(apps.sizeEntry() * 24)
        var curatedCount = 0
        var autoCount = 0
        var externalCount = 0
        var firstId = true
        for (app in apps) {
            val flatId = flat(app.id)
            if (!firstId) idsText.appendEntry("\n")
            firstId = false
            idsText.appendEntry(flatId)
            // stats-two-dimensions
            // (v10.486.0): auto counts
            // every auto-origin app,
            // external or not, same as
            // the stats page header.
            if (app.origin == "curated") curatedCount++
            if (app.origin == "auto") autoCount++
            if (app.isExternal) externalCount++
            if (trackNew && rows.sizeEntry() < 300 &&
                flatId !in known
            ) {
                rows.addEntry(
                    "$now$SEP$flatId$SEP${flat(app.name)}"
                )
            }
        }
        if (rows.isNotEmptyEntry()) {
            if (rows.sizeEntry() < 300) {
                for (entry in log(context)) {
                    rows.addEntry(
                        "${entry.timeMillis}$SEP" +
                            "${entry.appId}$SEP${entry.appName}"
                    )
                    if (rows.sizeEntry() >= 300) break
                }
            }
            editor.putStringEntry(KEY_LOG, rows.joinEntry(ROW))
        }
        editor.putStringEntry(KEY_IDS, idsText.toStringEntry())
        val point = snapshotPointEntry(
            timeMillis = now,
            total = apps.sizeEntry(),
            curated = curatedCount,
            auto = autoCount,
            external = externalCount
        )
        val existing = points(context)
        val last = existing.lastDirectOrNull()
        val sameDay = last != null &&
            last.timeMillis / 86_400_000L == now / 86_400_000L
        val updated = when {
            last == null -> listOfEntry(point)
            sameDay && last.total == point.total -> existing
            sameDay -> existing.dropLastEntry(1) + point
            else -> existing + point
        }.takeLastEntry(60)
        editor.putStringEntry(
            KEY_POINTS,
            updated.joinEntry(ROW) {
                "${it.timeMillis},${it.total},${it.curated}," +
                    "${it.auto},${it.external}"
            }
        )
        editor.applyEntry()
        return log(context) to updated
    }

    fun log(context: Context): List<NewlyAddedEntry> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_LOG, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val cached = logCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        // Perf (v6.56.0): split + mapNotNull was two
        // passes; collect once. Same entries, bad rows
        // still skipped.
        // v9.1.0: same cap writes enforce (300 since
        // v10.503.0); negative times are corrupt
        // rows, skip them.
        val out = arrayListEntry<NewlyAddedEntry>(300)
        // Fail-safe (v10.0.0): segment scan stops at
        // 300 entries instead of splitting the whole
        // corrupt string first; id/name clamp to the
        // catalog field cap. Normal rows unchanged.
        var start = 0
        while (start <= raw.lengthEntry() && out.sizeEntry() < 300) {
            val hit = raw.indexOfEntry(ROW, start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            val row = raw.substringEntry(start, end)
            val parts = row.splitEntry(SEP)
            if (parts.sizeEntry() >= 3) {
                val time = parts[0].toLongOrNullEntry()
                if (time != null && time >= 0L) {
                    out.addEntry(
                        NewlyAddedEntry(
                            time,
                            parts[1].takeEntry(200),
                            parts[2].takeEntry(200),
                        )
                    )
                }
            }
            if (hit < 0) break
            start = hit + ROW.lengthEntry()
        }
        logCache = LogCache(raw, out)
        return out
    }

    fun points(context: Context): List<SnapshotPoint> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_POINTS, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val cached = pointsCache
        if (cached != null && cached.raw == raw) {
            return cached.points
        }
        // Perf (v6.56.0): one pass, numbers straight
        // into slots (unparseable fields still dropped,
        // rows under five numbers still skipped).
        val out = arrayListEntry<SnapshotPoint>(60)
        // Fail-safe (v10.0.0): segment scan, keep only
        // the newest 60 in hand instead of collecting
        // every corrupt row then trimming.
        var segStart = 0
        while (segStart <= raw.lengthEntry()) {
            val segHit = raw.indexOfEntry(ROW, segStart)
            val segEnd = if (segHit < 0) raw.lengthEntry() else segHit
            val row = raw.substringEntry(segStart, segEnd)
            val n = longArrayEntry(5)
            var count = 0
            for (field in row.splitEntry(',')) {
                val v = field.toLongOrNullEntry() ?: continue
                if (count < 5) n[count] = v
                count++
            }
            if (count < 5) {
                if (segHit < 0) break
                segStart = segHit + ROW.lengthEntry()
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
                segStart = segHit + ROW.lengthEntry()
                continue
            }
            fun countAt(i: Int): Int = n[i]
                .coerceInEntry(0L, SharedIntMaxValue.toLongEntry())
                .toIntEntry()
            out.addEntry(
                snapshotPointEntry(
                    n[0], countAt(1), countAt(2),
                    countAt(3), countAt(4),
                )
            )
            if (out.sizeEntry() > 60) out.removeAt(0)
            if (segHit < 0) break
            segStart = segHit + ROW.lengthEntry()
        }
        pointsCache = PointsCache(raw, out)
        return out
    }

    // newly-remove-one (v10.456.0):
    // drop exactly one log row (first
    // time+id match, so the same app
    // logged at another time, and an
    // exact duplicate row, both keep
    // their other copy). Only KEY_LOG
    // is rewritten; KEY_IDS (the
    // known baseline) and KEY_POINTS
    // stay untouched, so a removed
    // app never counts as newly
    // added again on the next
    // refresh. Returns the remaining
    // log, newest first as before.
    fun removeLogEntry(
        context: Context,
        timeMillis: Long,
        appId: String,
    ): List<NewlyAddedEntry> {
        val current = log(context)
        val out = arrayListEntry<NewlyAddedEntry>(
            current.sizeEntry()
        )
        var removed = false
        for (entry in current) {
            if (!removed &&
                entry.timeMillis == timeMillis &&
                entry.appId == appId
            ) {
                removed = true
                continue
            }
            out.addEntry(entry)
        }
        if (!removed) return current
        val editor = context.cachedPrefsEntry(PREFS)
            .editEntry()
        if (out.isEmptyEntry()) {
            editor.putStringEntry(KEY_LOG, "")
        } else {
            val rows = arrayListEntry<String>(
                out.sizeEntry()
            )
            for (entry in out) {
                rows.addEntry(
                    "${entry.timeMillis}$SEP" +
                        "${entry.appId}$SEP" +
                        entry.appName
                )
            }
            editor.putStringEntry(
                KEY_LOG, rows.joinEntry(ROW)
            )
        }
        editor.applyEntry()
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
    val partial: Boolean
)

/**
 * Offline packages live in cacheDir/downloads, named
 * "<appId>-<version>.apk" (plus ".part" while downloading) by the
 * downloader. Scan that folder directly; no data-layer help needed.
 */
internal object OfflinePackages {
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

    private inline fun prefixIndexFor(
        apps: List<CatalogApp>,
    ): HashMap<String, Int> {
        val cached = prefixIndexCache
        if (cached != null &&
            prefixIndexSource === apps
        ) {
            return cached
        }
        val out = hashMapEntry<String, Int>(apps.sizeEntry() * 2)
        for (i in apps.indicesEntry()) {
            val prefix = apps[i].id + "-"
            if (prefix !in out) out[prefix] = i
        }
        prefixIndexSource = apps
        prefixIndexCache = out
        return out
    }

    fun dir(context: Context): File =
        fileEntry(context.cacheDir, "downloads")
            .applyEntry { if (!exists()) mkdirs() }

    fun list(context: Context, apps: List<CatalogApp>): List<OfflinePackage> {
        val files = dir(context).listFilesEntry()
            ?: return emptyListEntry()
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
        val out = arrayListEntry<OfflinePackage>(files.sizeEntry())
        for (file in files) {
            val name = file.name
            if (!file.isFileEntry() ||
                (!name.endsWithEntry(".apk") &&
                    !name.endsWithEntry(".apk.part"))
            ) {
                continue
            }
            val partial = name.endsWithEntry(".part")
            val base = name.removeSuffixEntry(".part")
                .removeSuffixEntry(".apk")
            var app: CatalogApp? = null
            var version = ""
            var bestIndex = SharedIntMaxValue
            var bestPrefix: String? = null
            for (i in base.indicesEntry()) {
                if (base[i] != '-') continue
                val prefix = base.substringEntry(0, i + 1)
                val index = prefixIndex[prefix] ?: continue
                if (index < bestIndex) {
                    bestIndex = index
                    bestPrefix = prefix
                }
            }
            if (bestPrefix != null) {
                app = apps[bestIndex]
                version = base.removePrefixEntry(bestPrefix)
            }
            if (app == null) {
                version = base.substringAfterLastEntry("-", "")
            }
            out.addEntry(
                OfflinePackage(
                    file,
                    app,
                    versionLabel = version,
                    sizeBytes = file.lengthEntry(),
                    modifiedMillis = file.lastModifiedEntry(),
                    partial = partial,
                )
            )
        }
        out.sortByLongDescendingEntry { it.modifiedMillis }
        return out
    }

    // Perf (v10.15.0): count + bytes only, for rows
    // that show just those two numbers. list() builds
    // a prefix table over the whole catalog, matches
    // every file to its owner and sorts; none of that
    // changes the count or the byte total, which use
    // the same file filter as list().
    fun totals(context: Context): Pair<Int, Long> {
        val files = dir(context).listFilesEntry()
            ?: return 0 to 0L
        var count = 0
        var bytes = 0L
        for (file in files) {
            val name = file.name
            if (!file.isFileEntry() ||
                (!name.endsWithEntry(".apk") &&
                    !name.endsWithEntry(".apk.part"))
            ) {
                continue
            }
            count++
            bytes += file.lengthEntry()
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
    val items: List<String>
)

// Perf (v6.42.0): these tables used to be rebuilt on
// every groupPermissions call (every detail-page
// open); they are built once at file level now.
private val PERMISSION_PLAIN = mapOfEntry(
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
    "ACTIVITY_RECOGNITION" to "识别运动状态"
)
private inline fun permissionBucket(name: String): String = when (name) {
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
private val PERMISSION_EXPLANATIONS = mapOfEntry(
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
        "想想这个 App 的功能到底需不需要。"
)
private val PERMISSION_GROUP_ORDER = listOfEntry("网络", "存储", "相机麦克风", "位置", "通知", "其他")

/**
 * Group raw permission names (already stripped of the
 * "android.permission." prefix by the data layer) into plain-language
 * buckets. Unknown permissions keep their raw name under 其他 so
 * nothing is hidden.
 */
private inline fun groupPermissions(raw: List<String>): List<PermissionGroup> {
    // One pass: dedupe (first occurrence wins, as
    // distinct() did) straight into the buckets.
    // Perf (v10.34.0): presized to the raw list
    // (capped) and the six buckets; same groups.
    val seen = hashSetEntry<String>(
        minEntry(raw.sizeEntry() * 2, 512)
    )
    val grouped =
        hashMapEntry<String, ArrayList<String>>(16)
    for (name in raw) {
        if (seen.addEntry(name)) {
            grouped.getOrPutEntry(permissionBucket(name)) {
                arrayListEntry()
            }.addEntry(name)
        }
    }
    // Perf (v6.57.0): mapNotNull + map + sorted was
    // three passes; collect groups directly and sort
    // plain names in place. Same groups and order.
    val groups = arrayListEntry<PermissionGroup>(6)
    for (title in PERMISSION_GROUP_ORDER) {
        val names = grouped[title] ?: continue
        val items = arrayListEntry<String>(names.sizeEntry())
        for (name in names) {
            items.addEntry(PERMISSION_PLAIN[name] ?: name)
        }
        items.sortEntry()
        groups.addEntry(
            PermissionGroup(
                title,
                explanation =
                    PERMISSION_EXPLANATIONS.getValueEntry(title),
                items = items,
            )
        )
    }
    return groups
}

/**
 * v0.8.0 UI-local switches the data layer does not carry yet:
 * download-finished auto-install and AMOLED pure-black dark.
 * Same "tuxunopen-ui" prefs file as the font scale.
 */
internal object UiPrefsStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_AUTO_INSTALL = "autoInstall"
    private const val KEY_AMOLED = "amoledDark"
    private const val KEY_UPDATE_NOTIFY = "updateNotify"
    private const val KEY_NOTIFIED_UPDATES = "notifiedUpdates"
    private const val KEY_ONBOARDING_DONE = "onboardingDone"
    private const val KEY_LAST_SEEN_VERSION = "lastSeenVersionCode"

    internal fun autoInstall(context: Context): Boolean =
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_AUTO_INSTALL, false)

    internal fun saveAutoInstall(context: Context, value: Boolean) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_AUTO_INSTALL, value)
            .applyEntry()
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

    internal fun amoledDark(context: Context): Boolean {
        cachedAmoledDark?.letEntry { return it }
        val value = context.cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_AMOLED, false)
        cachedAmoledDark = value
        return value
    }

    internal fun saveAmoledDark(context: Context, value: Boolean) {
        cachedAmoledDark = value
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_AMOLED, value)
            .applyEntry()
    }

    /** Update-available notification (v0.9.0, UI-local pref).
     *  Default on, like the download-finished reminder; the
     *  last-notified set below keeps it from repeating. */
    internal fun updateNotify(context: Context): Boolean {
        cachedUpdateNotify?.letEntry { return it }
        val value = context.cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_UPDATE_NOTIFY, true)
        cachedUpdateNotify = value
        return value
    }

    internal fun saveUpdateNotify(context: Context, value: Boolean) {
        cachedUpdateNotify = value
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_UPDATE_NOTIFY, value)
            .applyEntry()
    }

    // Perf (v10.20.0): raw parse cache, same shape
    // as the snapshot caches above. Same keys, same
    // order; callers only read or add into a copy.
    private class NotifiedCache(
        val raw: String,
        val keys: Set<String>
    )

    @Volatile
    private var notifiedCache: NotifiedCache? = null

    /** "appId@version" keys already notified about, so a refresh
     *  that finds the same updates again stays quiet. */
    internal fun notifiedUpdates(context: Context): Set<String> {
        // Perf (v6.55.0): one pass, as above.
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_NOTIFIED_UPDATES, "") ?: return emptySetEntry()
        val cached = notifiedCache
        if (cached != null && cached.raw == raw) {
            return cached.keys
        }
        // Perf (v10.34.0): presized; the scan cap
        // below still guards hostile text.
        val out = linkedHashSetEntry<String>(64)
        // Fail-safe (v10.0.0): line scan capped at
        // 10000 keys / 512 chars (a real key is
        // appId@version, far shorter).
        var start = 0
        while (start <= raw.lengthEntry() && out.sizeEntry() < 10_000) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 512) {
                val key = raw.substringEntry(start, end)
                if (key.isNotBlankEntry()) out.addEntry(key)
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
    internal fun onboardingDone(context: Context): Boolean {
        cachedOnboardingDone?.letEntry { return it }
        val prefs = context.cachedPrefsEntry(PREFS)
        val value = prefs.getBooleanEntry(KEY_ONBOARDING_DONE, false) ||
            prefs.getBooleanEntry("welcomeSeen", false)
        cachedOnboardingDone = value
        return value
    }

    // whats-new (v10.552.0): the version code
    // whose "what changed" note was last
    // shown and dismissed on this phone.
    // Zero means never recorded: a fresh
    // install (onboarding not done) stays
    // quiet and records the current code
    // when onboarding finishes, while an
    // existing user from before this record
    // existed counts as upgraded and sees
    // the note once. Local only, never in
    // the settings backup.
    internal fun lastSeenVersionCode(context: Context): Int =
        context.cachedPrefsEntry(PREFS)
            .getIntEntry(KEY_LAST_SEEN_VERSION, 0)

    internal fun saveLastSeenVersionCode(
        context: Context,
        value: Int,
    ) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putIntEntry(KEY_LAST_SEEN_VERSION, value)
            .applyEntry()
    }

    internal fun saveOnboardingDone(context: Context, value: Boolean) {
        // Saving false does not by itself make the
        // verdict false (the legacy welcomeSeen key
        // may still say done), so only a true save
        // is remembered; false clears the memo and
        // the next read recomputes exactly as
        // before.
        cachedOnboardingDone = if (value) true else null
        context.cachedPrefsEntry(PREFS)
            .editEntry().putBooleanEntry(KEY_ONBOARDING_DONE, value).applyEntry()
    }

    internal fun saveNotifiedUpdates(context: Context, keys: Set<String>) {
        // Perf (v6.66.0): sorted() + joinToString
        // copied twice; sort the copy in place and
        // build the text directly. Same text.
        val sorted = arrayListEntry(keys)
        sorted.sortEntry()
        val text = buildString(
            if (sorted.sizeEntry() > 10_000) 240_000
            else sorted.sizeEntry() * 24,
        ) {
            var first = true
            var written = 0
            for (key in sorted) {
                if (written >= 10_000) break
                if (key.isBlankEntry() ||
                    key.lengthEntry() > 512
                ) {
                    continue
                }
                if (!first) appendEntry("\n")
                first = false
                appendEntry(key)
                written++
            }
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(KEY_NOTIFIED_UPDATES, text)
            .applyEntry()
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
    NotificationManager? = null

private inline fun notificationManager(
    context: Context,
): NotificationManager {
    cachedNotificationManager?.letEntry { return it }
    val manager = context.applicationContext
        .getSystemServiceEntry(SharedNotificationService)
        as NotificationManager
    cachedNotificationManager = manager
    return manager
}

/**
 * Posts the "updates available" notification when a catalog refresh
 * finds newer versions of installed apps (v0.9.0). UI-layer because
 * the toggle is a UI-local pref; channel and icon follow the
 * download-finished notification in the data layer.
 */
internal object UpdateNotifier {
    private const val CHANNEL_ID = "updates"
    private const val NOTIFICATION_ID = 9101

    fun notifyUpdates(context: Context, apps: List<CatalogApp>) {
        if (apps.isEmptyEntry()) return
        try {
            val manager = notificationManager(context)
            if (SharedSdkInt >=
                SharedVersionCodeO
            ) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "更新提醒",
                        SharedNotificationImportanceDefault,
                    )
                )
            }
            val launch = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
            // notification-landing (v10.522.0):
            // the body already says to open the
            // updates page; carry that target so
            // the tap lands there, same road as
            // the long-press shortcut and widget.
            launch?.putExtra(
                MainActivity.EXTRA_SHORTCUT, "updates",
            )
            val pending = if (launch == null) {
                null
            } else {
                PendingIntent.getActivity(
                    context,
                    NOTIFICATION_ID,
                    launch.addFlagsEntry(
                        SharedIntentFlagNewTask or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    ),
                    SharedPendingFlagUpdateCurrent or
                        SharedPendingFlagImmutable
                )
            }
            // Perf (v6.66.0): joinToString lambda
            // pass; build directly. Same text.
            // Cap (v10.6.0): every updated app name
            // used to ride into the notification
            // body; with many updates the text blew
            // past what a notification can carry and
            // the reminder silently never posted.
            val names = buildString(1024) {
                var shown = 0
                for (app in apps) {
                    if (shown >= 20) break
                    if (shown > 0) appendEntry('、')
                    appendEntry(app.name)
                    appendEntry(' ')
                    appendEntry(app.versionName)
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
                if (apps.sizeEntry() > shown) {
                    appendEntry(" 等 ${apps.sizeEntry()} 个")
                }
            }.takeEntry(4000)
            val builder = NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("有 ${apps.sizeEntry()} 个 App 出了新版")
                .setContentText(names)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(names + "\n打开 TuxunOpen 的「更新」页就能装。")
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
internal object SubscriptionNotifier {
    private const val CHANNEL_ID = "subscriptions"
    private const val NOTIFICATION_ID = 9102

    internal fun notifyAlerts(
        context: Context,
        alerts: List<com.tuxunopen.android.data
            .CatalogSubscriptionAlert>,
    ) {
        // Perf (v6.59.0): direct collect, same alerts.
        val real =
            ArrayList<com.tuxunopen.android.data
                .CatalogSubscriptionAlert>()
        for (alert in alerts) {
            if (!alert.isEmpty) real.addEntry(alert)
        }
        if (real.isEmptyEntry()) return
        try {
            val manager = notificationManager(context)
            if (SharedSdkInt >=
                SharedVersionCodeO
            ) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "订阅提醒",
                        NotificationManager
                            .IMPORTANCE_DEFAULT,
                    )
                )
            }
            val launch = context.packageManager
                .getLaunchIntentForPackage(context.packageName)
            // notification-landing (v10.522.0):
            // the body already says to open the
            // notification center; carry that
            // target so the tap lands there
            // instead of the start page.
            launch?.putExtra(
                MainActivity.EXTRA_SHORTCUT,
                "notifications",
            )
            val pending = if (launch == null) {
                null
            } else {
                PendingIntent.getActivity(
                    context,
                    NOTIFICATION_ID,
                    launch.addFlagsEntry(
                        SharedIntentFlagNewTask or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP,
                    ),
                    SharedPendingFlagUpdateCurrent or
                        SharedPendingFlagImmutable
                )
            }
            val headline = com.tuxunopen.android.data
                .CatalogSubscriptionAlerts.batchSummary(real)
            // Perf (v6.66.0): joinToString lambda
            // pass; build directly. Same text.
            // Cap (v10.6.0): same notification-body
            // ceiling as the update reminder above;
            // at most 20 alert lines, 4000 chars.
            val lines = buildString(1024) {
                var shown = 0
                for (alert in real) {
                    if (shown >= 20) break
                    if (shown > 0) appendEntry("\n")
                    appendEntry(alert.summary())
                    appendEntry('：')
                    appendEntry(alert.appNamesLine())
                    shown++
                    // Early stop (v10.30.0): same
                    // 4000 cap as below; truncated
                    // text byte-identical.
                    if (length >= 4000) break
                }
                if (real.sizeEntry() > shown) {
                    appendEntry("\n等 ${real.sizeEntry()} 条订阅提醒")
                }
            }.takeEntry(4000)
            val builder = NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(
                    R.mipmap.ic_launcher
                )
                .setContentTitle(headline)
                .setContentText(lines.firstLineEntry() ?: "")
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(
                            lines +
                                "\n打开 TuxunOpen 的通知中心就能看详情。",
                        )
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
internal object FavoriteTagsStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY = "favoriteTags"
    private const val MAX_TAGS_PER_APP = 12
    private const val MAX_TAG_LENGTH = 20

    fun clean(tags: Collection<String>): List<String> {
        // Perf (v6.54.0): map + filter + map + distinct
        // + take was five passes; collect once, dedupe
        // after truncating, stop at the cap. Same tags.
        val out = arrayListEntry<String>(MAX_TAGS_PER_APP)
        val seen = hashSetEntry<String>(16)
        for (raw in tags) {
            val tag = raw.trimEntry().takeEntry(MAX_TAG_LENGTH)
            if (tag.isEmptyEntry() || !seen.addEntry(tag)) continue
            out.addEntry(tag)
            if (out.sizeEntry() >= MAX_TAGS_PER_APP) break
        }
        return out
    }

    // Perf (v10.19.0): raw parse cache (this parse
    // never looks at the clock, so no day key).
    // Same tags; callers copy before mutating.
    private class TagsCache(
        val raw: String,
        val entries: Map<String, List<String>>
    )

    @Volatile
    private var tagsCache: TagsCache? = null

    fun load(context: Context): Map<String, List<String>> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringEntry(KEY, null) ?: return emptyMapEntry()
        val cached = tagsCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        val parsed = try {
            val root = jsonObjectEntry(raw)
            val out = linkedHashMapEntry<String, List<String>>()
            val keys = root.keysEntry()
            // Fail-safe (v10.0.0): cap keys scanned,
            // skip over-long ids, and never presize or
            // collect a corrupt giant tag array whole
            // (clean keeps at most 12). Normal tags
            // unchanged.
            var scanned = 0
            while (keys.hasNextEntry() && scanned < 10_000) {
                scanned++
                val id = keys.nextEntry()
                if (id.isBlankEntry() ||
                    id.lengthEntry() > 200
                ) {
                    continue
                }
                val arr = root.optJSONArrayEntry(id) ?: continue
                val rawTags =
                    arrayListEntry<String>(MAX_TAGS_PER_APP)
                val scan = minEntry(arr.lengthEntry(), 100)
                for (i in 0 until scan) {
                    rawTags.addEntry(arr.optStringEntry(i))
                }
                val tags = clean(rawTags)
                if (tags.isNotEmptyEntry()) out[id] = tags
            }
            out
        } catch (_: Exception) {
            emptyMapEntry()
        }
        tagsCache = TagsCache(raw, parsed)
        return parsed
    }

    internal fun save(context: Context, tagsById: Map<String, List<String>>) {
        val root = jsonObjectEntry()
        var written = 0
        for ((id, tags) in tagsById) {
            if (written >= 10_000) break
            if (id.isBlankEntry() || id.lengthEntry() > 200) {
                continue
            }
            val cleaned = clean(tags)
            if (cleaned.isEmptyEntry()) continue
            root.putEntry(id, jsonArrayEntry(cleaned))
            written++
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(KEY, root.toStringEntry())
            .applyEntry()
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
internal object V12Prefs {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_COMPARE_IDS = "compareIds"
    private const val KEY_HIDDEN_RECOMMEND =
        "hiddenRecommendIds"
    private const val KEY_DISMISSED_HITS =
        "dismissedSubscriptionHitIds"
    private const val KEY_PINNED_FAVORITES =
        "pinnedFavoriteIds"
    private const val KEY_COMPARE_HISTORY =
        "compareHistoryPairs"
    private const val KEY_TRAFFIC_BUDGET_MB =
        "trafficBudgetMb"
    private const val KEY_RECORD_HISTORY =
        "recordHistory"
    private const val KEY_START_TAB =
        "startTab"
    private const val KEY_KEEP_AWAKE =
        "keepAwakeWhileDownloading"
    private const val KEY_UPDATE_BADGE =
        "showUpdateBadge"
    private const val KEY_ROW_STARS =
        "showRowStars"

    // Perf (v10.20.0): raw parse cache, same shape
    // as above. Same ids, same order.
    private class CompareCache(
        val raw: String,
        val ids: List<String>
    )

    @Volatile
    private var compareCache: CompareCache? = null

    internal fun compareIds(context: Context): List<String> {
        // Perf (v6.54.0): split + filter + distinct +
        // take was four passes; collect once, stop at
        // two. Same ids in the same order.
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_COMPARE_IDS, "") ?: return emptyListEntry()
        val cached = compareCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        val out = arrayListEntry<String>(2)
        // Fail-safe (v10.0.0): line scan stops at two
        // picks instead of splitting a corrupt giant
        // string whole; over-long ids never match a
        // catalog app. Normal picks unchanged.
        var start = 0
        while (start <= raw.lengthEntry() && out.sizeEntry() < 2) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 200) {
                val id = raw.substringEntry(start, end)
                if (id.isNotBlankEntry() && id !in out) {
                    out.addEntry(id)
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        compareCache = CompareCache(raw, out)
        return out
    }

    internal fun saveCompareIds(context: Context, ids: List<String>) {
        // Perf (v6.54.0): distinct + take + join was
        // three passes; collect the first two distinct
        // ids once. Same stored value.
        val out = arrayListEntry<String>(2)
        for (id in ids) {
            if (id in out) continue
            out.addEntry(id)
            if (out.sizeEntry() >= 2) break
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(KEY_COMPARE_IDS, out.joinEntry("\n"))
            .applyEntry()
    }

    // recommend-hide (v10.372.0): ids the
    // user hid from recommendations, same
    // newline shape as the compare picks.
    // Corrupt or over-long lines never match
    // a catalog app; the list is capped so a
    // damaged prefs value cannot grow it
    // without bound.
    internal fun hiddenRecommendIds(
        context: Context,
    ): Set<String> {
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_HIDDEN_RECOMMEND, "")
            ?: return emptySetEntry()
        val out = linkedHashSetEntry<String>(64)
        var start = 0
        while (start <= raw.lengthEntry() &&
            out.sizeEntry() < 5000
        ) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 200) {
                val id = raw.substringEntry(start, end)
                if (id.isNotBlankEntry()) {
                    out.addEntry(id)
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        return out
    }

    internal fun saveHiddenRecommendIds(
        context: Context,
        ids: Set<String>,
    ) {
        val out = arrayListEntry<String>(64)
        for (id in ids) {
            if (id.isBlankEntry() || id in out) continue
            out.addEntry(id)
            if (out.sizeEntry() >= 5000) break
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(
                KEY_HIDDEN_RECOMMEND, out.joinEntry("\n")
            )
            .applyEntry()
    }

    // subscription-hit-remove (v10.463.0):
    // ids dismissed from the recent
    // subscription hits, same newline
    // shape and caps as hiddenRecommendIds.
    internal fun dismissedHitIds(
        context: Context,
    ): Set<String> {
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_DISMISSED_HITS, "")
            ?: return emptySetEntry()
        val out = linkedHashSetEntry<String>(64)
        var start = 0
        while (start <= raw.lengthEntry() &&
            out.sizeEntry() < 5000
        ) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 200) {
                val id = raw.substringEntry(start, end)
                if (id.isNotBlankEntry()) {
                    out.addEntry(id)
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        return out
    }

    internal fun saveDismissedHitIds(
        context: Context,
        ids: Set<String>,
    ) {
        val out = arrayListEntry<String>(64)
        for (id in ids) {
            if (id.isBlankEntry() || id in out) continue
            out.addEntry(id)
            if (out.sizeEntry() >= 5000) break
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(
                KEY_DISMISSED_HITS, out.joinEntry("\n")
            )
            .applyEntry()
    }

    // favorites-pin-row (v10.464.0):
    // pinned favorite ids in pin order
    // (newest pin first), same newline
    // shape and caps as dismissedHitIds;
    // order is kept, duplicates dropped.
    internal fun pinnedFavoriteIds(
        context: Context,
    ): List<String> {
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_PINNED_FAVORITES, "")
            ?: return emptyListEntry()
        val out = arrayListEntry<String>(64)
        var start = 0
        while (start <= raw.lengthEntry() &&
            out.sizeEntry() < 5000
        ) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 200) {
                val id = raw.substringEntry(start, end)
                if (id.isNotBlankEntry() && id !in out) {
                    out.addEntry(id)
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        return out
    }

    internal fun savePinnedFavoriteIds(
        context: Context,
        ids: List<String>,
    ) {
        val out = arrayListEntry<String>(64)
        for (id in ids) {
            if (id.isBlankEntry() || id in out) continue
            out.addEntry(id)
            if (out.sizeEntry() >= 5000) break
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(
                KEY_PINNED_FAVORITES, out.joinEntry("\n")
            )
            .applyEntry()
    }

    // compare-history (v10.465.0):
    // saved compare pairs, newest
    // first, one pair per line as
    // idA tab idB tab nameA tab nameB.
    // Names ride along so a delisted
    // pair can still be shown and
    // removed; order is the saved
    // left/right order, duplicates
    // dropped, capped at 100 pairs
    // since v10.515.0 (was 20).
    internal fun compareHistory(
        context: Context,
    ): List<List<String>> {
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_COMPARE_HISTORY, "")
            ?: return emptyListEntry()
        val out = arrayListEntry<List<String>>(100)
        var start = 0
        while (start <= raw.lengthEntry() &&
            out.sizeEntry() < 100
        ) {
            val hit = raw.indexOfEntry('\n', start)
            val end = if (hit < 0) raw.lengthEntry() else hit
            if (end > start && end - start <= 600) {
                val parts = raw
                    .substringEntry(start, end)
                    .splitEntry('\t')
                if (parts.sizeEntry() >= 4) {
                    val idA = parts[0]
                    val idB = parts[1]
                    var seen = false
                    for (entry in out) {
                        if (entry[0] == idA &&
                            entry[1] == idB
                        ) {
                            seen = true
                            break
                        }
                    }
                    if (!seen &&
                        idA.isNotBlankEntry() &&
                        idB.isNotBlankEntry() &&
                        idA != idB &&
                        idA.lengthEntry() <= 200 &&
                        idB.lengthEntry() <= 200
                    ) {
                        out.addEntry(
                            listOfEntry(
                                idA,
                                idB,
                                parts[2].takeEntry(80),
                                parts[3].takeEntry(80),
                            )
                        )
                    }
                }
            }
            if (hit < 0) break
            start = hit + 1
        }
        return out
    }

    internal fun saveCompareHistory(
        context: Context,
        entries: List<List<String>>,
    ) {
        val lines = arrayListEntry<String>(100)
        for (entry in entries) {
            if (entry.sizeEntry() < 4) continue
            val idA = entry[0]
            val idB = entry[1]
            if (idA.isBlankEntry() ||
                idB.isBlankEntry() ||
                idA == idB ||
                idA.lengthEntry() > 200 ||
                idB.lengthEntry() > 200
            ) {
                continue
            }
            var seen = false
            for (line in lines) {
                val parts = line.splitEntry('\t')
                if (parts.sizeEntry() >= 2 &&
                    parts[0] == idA &&
                    parts[1] == idB
                ) {
                    seen = true
                    break
                }
            }
            if (seen) continue
            val nameA = entry[2]
                .replaceEntry("\t", " ")
                .replaceEntry("\n", " ")
                .replaceEntry("\r", " ")
                .takeEntry(80)
            val nameB = entry[3]
                .replaceEntry("\t", " ")
                .replaceEntry("\n", " ")
                .replaceEntry("\r", " ")
                .takeEntry(80)
            lines.addEntry(
                idA + "\t" + idB + "\t" +
                    nameA + "\t" + nameB
            )
            if (lines.sizeEntry() >= 100) break
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(
                KEY_COMPARE_HISTORY,
                lines.joinEntry("\n"),
            )
            .applyEntry()
    }

    // traffic-budget (v10.466.0): the
    // last-30-days download traffic
    // limit in MB, 0 = no limit. Only
    // the five offered steps are ever
    // read back; anything else (a
    // damaged or hand-edited value)
    // reads as no limit instead of a
    // made-up cap.
    internal fun trafficBudgetMb(
        context: Context,
    ): Int {
        val value = context
            .cachedPrefsEntry(PREFS)
            .getIntEntry(KEY_TRAFFIC_BUDGET_MB, 0)
        return if (
            value == 500 || value == 1024 ||
            value == 2048 || value == 5120
        ) {
            value
        } else {
            0
        }
    }

    internal fun saveTrafficBudgetMb(
        context: Context,
        limitMb: Int,
    ) {
        val value = if (
            limitMb == 500 || limitMb == 1024 ||
            limitMb == 2048 || limitMb == 5120
        ) {
            limitMb
        } else {
            0
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putIntEntry(KEY_TRAFFIC_BUDGET_MB, value)
            .applyEntry()
    }

    // record-history (v10.467.0):
    // whether search words and
    // recently viewed apps get
    // recorded on this device.
    // Default on, exactly as
    // before; off only stops new
    // writes, old records stay.
    internal fun recordHistory(
        context: Context,
    ): Boolean {
        return context
            .cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_RECORD_HISTORY, true)
    }

    internal fun saveRecordHistory(
        context: Context,
        value: Boolean,
    ) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_RECORD_HISTORY, value)
            .applyEntry()
    }

    // start-tab (v10.468.0): the
    // bottom page a plain launch
    // lands on. Default home,
    // exactly as before; only the
    // four known keys stick, any
    // other stored value reads
    // back as home.
    internal fun startTab(
        context: Context,
    ): String {
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry(KEY_START_TAB, "home")
        if (raw == "category" || raw == "updates" ||
            raw == "my"
        ) {
            return raw
        }
        return "home"
    }

    internal fun saveStartTab(
        context: Context,
        value: String,
    ) {
        val safe = if (value == "category" ||
            value == "updates" || value == "my"
        ) {
            value
        } else {
            "home"
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry(KEY_START_TAB, safe)
            .applyEntry()
    }

    // keep-awake-while-downloading
    // (v10.469.0): keep the screen
    // on while a download runs.
    // Default off, exactly as
    // before.
    internal fun keepAwakeWhileDownloading(
        context: Context,
    ): Boolean {
        return context
            .cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_KEEP_AWAKE, false)
    }

    internal fun saveKeepAwakeWhileDownloading(
        context: Context,
        value: Boolean,
    ) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_KEEP_AWAKE, value)
            .applyEntry()
    }

    // update-badge (v10.472.0):
    // whether the bottom-bar
    // updates icon carries the
    // updatable-count badge.
    // Default on, exactly as
    // before; off hides only
    // that badge.
    internal fun showUpdateBadge(
        context: Context,
    ): Boolean {
        return context
            .cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_UPDATE_BADGE, true)
    }

    internal fun saveShowUpdateBadge(
        context: Context,
        value: Boolean,
    ) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_UPDATE_BADGE, value)
            .applyEntry()
    }

    // row-stars (v10.473.0):
    // whether the standard list
    // row's version line ends
    // with the star count.
    // Default on, exactly as
    // before; off hides only
    // that tail.
    internal fun showRowStars(
        context: Context,
    ): Boolean {
        return context
            .cachedPrefsEntry(PREFS)
            .getBooleanEntry(KEY_ROW_STARS, true)
    }

    internal fun saveShowRowStars(
        context: Context,
        value: Boolean,
    ) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_ROW_STARS, value)
            .applyEntry()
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
        val start = startHour.coerceInEntry(0, 23)
        val end = endHour.coerceInEntry(0, 23)
        if (start == end) return true
        return if (start < end) {
            hour in start until end
        } else {
            hour >= start || hour < end
        }
    }

    fun isBig(apkSizeBytes: Long): Boolean =
        thresholdMb <= 0 || apkSizeBytes <= 0 ||
            apkSizeBytes >= thresholdMb.toLongEntry() * 1024L * 1024L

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
                "${startHour.coerceInEntry(0, 23)}:00–" +
                "${endHour.coerceInEntry(0, 23)}:00 下载。" +
                "等到了时段再下，或去「我的 → 设置 → 下载计划」改规则。"
        }
        return null
    }
}

internal object DownloadPlanStore {
    private const val PREFS = "tuxunopen-ui"
    private const val KEY_ENABLED = "downloadPlanEnabled"
    private const val KEY_THRESHOLD = "downloadPlanThresholdMb"
    private const val KEY_WINDOW = "downloadPlanWindow"
    private const val KEY_START = "downloadPlanStartHour"
    private const val KEY_END = "downloadPlanEndHour"

    internal val thresholdPresetsMb = listOfEntry(0, 10, 50, 100, 200)

    // Perf (v10.26.0): the whole plan is re-read on
    // every StoreState build; remember it once
    // loaded/saved. Save refreshes the memo with
    // exactly the clamps load() would read back,
    // and writes only happen here, so a changed
    // plan applies at once. Same plan either way.
    @Volatile
    private var cachedPlan: DownloadPlan? = null

    fun load(context: Context): DownloadPlan {
        cachedPlan?.letEntry { return it }
        val p = context.cachedPrefsEntry(PREFS)
        val plan = DownloadPlan(
            enabled = p.getBooleanEntry(KEY_ENABLED, false),
            thresholdMb = p.getIntEntry(KEY_THRESHOLD, 50)
                .coerceInEntry(0, 10_000),
            windowEnabled = p.getBooleanEntry(KEY_WINDOW, false),
            startHour = p.getIntEntry(KEY_START, 0).coerceInEntry(0, 23),
            endHour = p.getIntEntry(KEY_END, 7).coerceInEntry(0, 23)
        )
        cachedPlan = plan
        return plan
    }

    internal fun save(context: Context, plan: DownloadPlan) {
        val clamped = plan.copy(
            thresholdMb = plan.thresholdMb
                .coerceInEntry(0, 10_000),
            startHour = plan.startHour.coerceInEntry(0, 23),
            endHour = plan.endHour.coerceInEntry(0, 23)
        )
        cachedPlan = clamped
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry(KEY_ENABLED, clamped.enabled)
            .putIntEntry(KEY_THRESHOLD, clamped.thresholdMb)
            .putBooleanEntry(KEY_WINDOW, clamped.windowEnabled)
            .putIntEntry(KEY_START, clamped.startHour)
            .putIntEntry(KEY_END, clamped.endHour)
            .applyEntry()
    }
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun snapshotPointDirect(
    timeMillis: Long,
    total: Int,
    curated: Int,
    auto: Int,
    external: Int,
): SnapshotPoint = SnapshotPoint(timeMillis, total, curated, auto, external)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun FontScaleStore.factorFontScaleStoreEntry(level: Int): Float =
    factor(level)

internal inline fun FontScaleStore.loadFontScaleStoreEntry(context: Context, legacyLargeFont: Boolean): Int =
    load(context = context, legacyLargeFont = legacyLargeFont)

internal inline fun FontScaleStore.saveFontScaleStoreEntry(context: Context, level: Int) =
    save(context = context, level = level)

internal inline fun UiPrefsStore.autoInstallUiPrefsStoreEntry(context: Context): Boolean =
    autoInstall(context)

internal inline fun UiPrefsStore.saveAutoInstallUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveAutoInstall(context, value)

internal inline fun UiPrefsStore.amoledDarkUiPrefsStoreEntry(context: Context): Boolean =
    amoledDark(context)

internal inline fun UiPrefsStore.saveAmoledDarkUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveAmoledDark(context, value)

internal inline fun UiPrefsStore.updateNotifyUiPrefsStoreEntry(context: Context): Boolean =
    updateNotify(context)

internal inline fun UiPrefsStore.saveUpdateNotifyUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveUpdateNotify(context, value)

internal inline fun UiPrefsStore.notifiedUpdatesUiPrefsStoreEntry(context: Context): Set<String> =
    notifiedUpdates(context)

internal inline fun UiPrefsStore.onboardingDoneUiPrefsStoreEntry(context: Context): Boolean =
    onboardingDone(context)

internal inline fun UiPrefsStore.saveOnboardingDoneUiPrefsStoreEntry(context: Context, value: Boolean) =
    saveOnboardingDone(context, value)

internal inline fun UiPrefsStore.saveNotifiedUpdatesUiPrefsStoreEntry(context: Context, keys: Set<String>) =
    saveNotifiedUpdates(context, keys)

internal inline fun UpdateNotifier.notifyUpdatesUpdateNotifierEntry(context: Context, apps: List<CatalogApp>) =
    notifyUpdates(context, apps)

internal inline fun SubscriptionNotifier.notifyAlertsSubscriptionNotifierEntry(
        context: Context,
        alerts: List<com.tuxunopen.android.data
            .CatalogSubscriptionAlert>,
    ) =
    notifyAlerts(context, alerts)

internal fun FavoriteTagsStore.cleanFavoriteTagsStoreEntry(tags: Collection<String>): List<String> =
    clean(tags = tags)

internal inline fun FavoriteTagsStore.loadFavoriteTagsStoreEntry(context: Context): Map<String, List<String>> =
    load(context = context)

internal inline fun V12Prefs.compareIdsV12PrefsEntry(context: Context): List<String> =
    compareIds(context)

internal inline fun V12Prefs.saveCompareIdsV12PrefsEntry(context: Context, ids: List<String>) =
    saveCompareIds(context, ids)

internal inline fun DownloadPlanStore.loadDownloadPlanStoreEntry(context: Context): DownloadPlan =
    load(context = context)

internal inline fun DownloadPlanStore.saveDownloadPlanStoreEntry(context: Context, plan: DownloadPlan) =
    save(context = context, plan = plan)

internal inline fun groupPermissionsEntry(raw: List<String>): List<PermissionGroup> =
    groupPermissions(raw)

// v10.109.0 shared entries: UI direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun snapshotPointEntry(
    timeMillis: Long,
    total: Int,
    curated: Int,
    auto: Int,
    external: Int,
): SnapshotPoint =
    snapshotPointDirect(timeMillis, total, curated, auto, external)
