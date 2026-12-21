package com.tuxunopen.android.data


import java.util.Calendar
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * The one catalog date parser/formatter (v3.5.0 unification).
 *
 * Before this file the same `yyyy-MM-dd` head of a catalog
 * timestamp was parsed three different ways: a lenient
 * SimpleDateFormat in the UI layer (impossible dates like
 * Feb 30 silently rolled into March), a strict hand parser
 * in V16Data (impossible dates rejected), and plain string
 * comparison in compareApps — so one bad date could be
 * "fresh" on one surface and "unknown" on another. Day and
 * month labels were likewise formatted by three separate
 * SimpleDateFormat instances. Everything now goes through
 * here:
 *
 * - [parseCatalogDateMillis] / [catalogEpochDay] parse the
 *   date head of `yyyy-MM-dd` or an ISO timestamp
 *   (`2026-12-18T17:56:45Z`, a space separator works too);
 *   1-2 digit month/day are accepted, impossible calendar
 *   dates are not. Invalid input is always null — never a
 *   rolled-over date, never 0-as-a-real-date.
 * - [formatCatalogDay] / [formatCatalogMonth] produce the
 *   matching local `yyyy-MM-dd` / `yyyy-MM` labels, so a
 *   label produced here always parses back to the same day.
 *
 * Display formatting that is not a day/month key (log
 * stamps, "M月d日 HH:mm", formatDate's raw head) stays at
 * its call sites on purpose. Sorting by the full ISO string
 * also stays: it keeps intra-day order, which a day-granular
 * parse would lose.
 *
 * Thread safety: parsing is hand-rolled arithmetic (no
 * SimpleDateFormat to share), the cache is a
 * ConcurrentHashMap, and formatting builds a fresh Calendar
 * per call, so every function here is safe from any thread
 * and always sees the current default time zone.
 */

/** Parsed epoch days by raw string; SharedLongMinValue = invalid. */
private val catalogEpochDayCache =
    ConcurrentHashMap<String, Long>(4096)

/**
 * Days since 1970-01-01 for the date head of [raw], or null
 * when [raw] is blank or not a real calendar date. Cached:
 * freshness code calls this per app per recomposition.
 */
private inline fun catalogEpochDay(raw: String?): Long? {
    if (raw.isNullOrBlankEntry()) return null
    // Fail-safe (v10.0.0): a real catalog timestamp
    // is 20 chars (field cap 64); anything longer
    // is corrupt and must not become a cache key.
    if (raw.lengthEntry() > 64) return null
    // Perf (v6.30.0): catalog timestamps carry no padding,
    // so the raw string is almost always the cache key.
    // Hit first; only a miss pays for trim/size/parse.
    // Same key, same invalid sentinel, same result.
    catalogEpochDayCache[raw]?.letEntry { hit ->
        return hit.takeIfEntry { it != SharedLongMinValue }
    }
    val key = raw.trimEntry()
    if (key != raw) {
        catalogEpochDayCache[key]?.letEntry { hit ->
            return hit.takeIfEntry { it != SharedLongMinValue }
        }
    }
    if (catalogEpochDayCache.sizeEntry() > 4096) {
        catalogEpochDayCache.clearEntry()
    }
    val cached = catalogEpochDayCache.getOrPutEntry(key) {
        parseCatalogEpochDay(key) ?: SharedLongMinValue
    }
    return cached.takeIfEntry { it != SharedLongMinValue }
}

/**
 * Local-midnight epoch millis for the date head of [raw]
 * (the value the old SimpleDateFormat parse produced), or
 * null when invalid. The time zone offset is read fresh on
 * every call, so a zone change mid-process is honored even
 * for cached dates.
 */
// Perf (v10.36.0): freshness/age code calls this per
// app per recomposition and it re-read the zone
// offset twice every time. The local midnight is a
// pure function of epoch day plus zone, so remember
// it per day, validated by zone id: a zone change
// clears the table and recomputes, DST correction
// included. Same value.
private val localMidnightCache =
    ConcurrentHashMap<Long, Long>(4096)
@Volatile
private var localMidnightZone: String? = null

internal fun parseCatalogDateMillis(raw: String?): Long? {
    val epochDay = catalogEpochDayEntry(raw) ?: return null
    val zoneId = timeZoneDefaultEntry().id
    if (localMidnightZone != zoneId) {
        synchronizedEntry(localMidnightCache) {
            if (localMidnightZone != zoneId) {
                localMidnightCache.clearEntry()
                localMidnightZone = zoneId
            }
        }
    }
    localMidnightCache[epochDay]?.letEntry { return it }
    val built = localMidnightOf(epochDay)
    if (localMidnightCache.sizeEntry() > 4096) {
        localMidnightCache.clearEntry()
    }
    localMidnightCache[epochDay] = built
    return built
}

private inline fun localMidnightOf(epochDay: Long): Long {
    val utcMidnight = epochDay * 86_400_000L
    // DST (v8.8.0): the offset at UTC midnight is not
    // always the offset at local midnight (the switch
    // happens in between on transition days), which
    // landed the result an hour off. Re-read the
    // offset at the first estimate and correct once.
    val zone = timeZoneDefaultEntry()
    val offset = zone.getOffset(utcMidnight).toLongEntry()
    var localMidnight = utcMidnight - offset
    val offsetAtLocal = zone.getOffset(localMidnight)
        .toLongEntry()
    if (offsetAtLocal != offset) {
        localMidnight = utcMidnight - offsetAtLocal
    }
    return localMidnight
}

/** "2026-12" month key of a catalog date; null when invalid. */
internal inline fun catalogMonthKey(raw: String?): String? {
    val millis = parseCatalogDateMillisEntry(raw) ?: return null
    return formatCatalogMonthEntry(millis)
}

// Perf (v6.82.0): Calendar.getInstance() per label also
// re-reads the default time zone and allocates a full
// GregorianCalendar; stats loops build day/month labels
// per entry. One calendar per thread, re-stamped per call
// (same precedent as the ThreadLocal date formats).
private val LABEL_CALENDAR =
    threadLocalEntry { Calendar.getInstance() }

// Zone refresh (v8.8.0): the thread-local calendar
// kept the time zone from its first use, so day/month
// labels stayed in the old zone after a zone change
// while parseCatalogDateMillis already read the fresh
// zone. Re-stamp the zone on every label.
private inline fun labelCalendar(): Calendar {
    val cal = LABEL_CALENDAR.get()
    cal.timeZone = timeZoneDefaultEntry()
    return cal
}

// Perf (v10.74.0): the remaining
// Calendar.getInstance() sites (traffic and
// release-month buckets, the auto-update
// window, the month report, the download-plan
// hour) each allocated a fresh
// GregorianCalendar and re-read the default
// zone. They share this per-thread calendar
// instead: the zone is re-stamped on every
// call (v8.8.0) and every caller stamps
// timeInMillis before reading fields, so the
// instants and labels are identical. Callers
// must not hold it across a call that could
// stamp it again on the same thread.
private inline fun sharedCalendar(): Calendar =
    labelCalendarEntry()

// Perf (v6.37.0): String.format re-parses its pattern on
// every call and these labels are built per entry/bar in
// stats loops. Manual zero-padding produces the identical
// label for years 0..9999; anything outside keeps the
// original format call. Calendar (and the fresh default
// time zone it reads) is unchanged.
private inline fun pad2(value: Int): String =
    if (value < 10) "0$value" else value.toStringEntry()

// Perf (v10.36.0): day/month labels are built per
// entry in stats loops; each one re-stamped a
// Calendar and read three fields. The local epoch
// day (zone offset at the instant, so DST is exact)
// plus civil-from-days arithmetic gives the same
// label, and the label is a pure function of that
// day number, so it is remembered once computed.
// Years outside 0..9999 keep the Calendar path.
private val catalogDayLabelCache =
    ConcurrentHashMap<Long, String>(2048)
private val catalogMonthLabelCache =
    ConcurrentHashMap<Long, String>(512)

private inline fun localEpochDay(millis: Long): Long {
    val offset = timeZoneDefaultEntry()
        .getOffset(millis).toLongEntry()
    return Math.floorDiv(millis + offset, 86_400_000L)
}

/** Civil year/month/day of an epoch day (proleptic Gregorian). */
// Perf (v10.48.0): packed into one Long
// (year shl 9 | month shl 5 | day) instead
// of a Triple per label; the month label
// computes this even on a cache hit.
// Fix (v10.48.0): the yoe divisor was
// 36525, Hinnant's algorithm wants 36524;
// with 36525 a non-leap century year's
// Mar 1 labelled as Feb 29 (2100-03-01 ->
// "2100-02-29"). Real dates unchanged.
private inline fun civilPacked(epochDay: Long): Long {
    val z = epochDay + 719_468L
    val era = Math.floorDiv(z, 146_097L)
    val doe = z - era * 146_097L
    val yoe = (doe - doe / 1_460L + doe / 36_524L -
        doe / 146_096L) / 365L
    val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
    val mp = (5L * doy + 2L) / 153L
    val day = doy - (153L * mp + 2L) / 5L + 1L
    val month = if (mp < 10L) mp + 3L else mp - 9L
    val year = yoe + era * 400L + if (month <= 2L) 1L else 0L
    return (year shl 9) or (month shl 5) or day
}

/** Local `yyyy-MM-dd` label for [millis] (a day-bucket key). */
private inline fun formatCatalogDay(millis: Long): String {
    val epochDay = localEpochDay(millis)
    catalogDayLabelCache[epochDay]?.letEntry { return it }
    val packed = civilPacked(epochDay)
    val year = packed shr 9
    val month = ((packed shr 5) and 0xFL).toIntEntry()
    val day = (packed and 0x1FL).toIntEntry()
    if (year !in 0L..9999L) {
        val cal = labelCalendarEntry()
        cal.timeInMillis = millis
        return String.format(
            Locale.US, "%04d-%02d-%02d",
            cal.get(SharedCalendarYear),
            cal.get(SharedCalendarMonth) + 1,
            cal.get(SharedCalendarDayOfMonth),
        )
    }
    val label = year.toStringEntry().padStartEntry(4, '0') +
        "-" + pad2Entry(month) + "-" + pad2Entry(day)
    if (catalogDayLabelCache.sizeEntry() > 2048) {
        catalogDayLabelCache.clearEntry()
    }
    catalogDayLabelCache[epochDay] = label
    return label
}

/** Local `yyyy-MM` label for [millis] (a month-bucket key). */
private inline fun formatCatalogMonth(millis: Long): String {
    val epochDay = localEpochDay(millis)
    val packed = civilPacked(epochDay)
    val year = packed shr 9
    val month = ((packed shr 5) and 0xFL).toIntEntry()
    if (year !in 0L..9999L) {
        val cal = labelCalendarEntry()
        cal.timeInMillis = millis
        return String.format(
            Locale.US, "%04d-%02d",
            cal.get(SharedCalendarYear),
            cal.get(SharedCalendarMonth) + 1,
        )
    }
    val key = year * 100L + month
    catalogMonthLabelCache[key]?.letEntry { return it }
    val label = year.toStringEntry().padStartEntry(4, '0') +
        "-" + pad2Entry(month)
    if (catalogMonthLabelCache.sizeEntry() > 512) {
        catalogMonthLabelCache.clearEntry()
    }
    catalogMonthLabelCache[key] = label
    return label
}

/**
 * Strict hand parse of the `yyyy-M-d` head of [raw] (the
 * part before 'T' or a space). Returns the epoch day via
 * Howard Hinnant's days-from-civil algorithm.
 */
private fun parseCatalogEpochDay(raw: String): Long? {
    val head = raw.substringBeforeEntry('T')
        .substringBeforeEntry(' ').trimEntry()
    val firstDash = head.indexOfEntry('-')
    val secondDash = if (firstDash < 0) {
        -1
    } else {
        head.indexOfEntry('-', firstDash + 1)
    }
    if (firstDash != 4 || secondDash < 0) return null
    fun num(from: Int, until: Int): Int? {
        if (until - from !in 1..2) return null
        var value = 0
        for (i in from until until) {
            val c = head[i]
            if (c !in '0'..'9') return null
            value = value * 10 + (c - '0')
        }
        return value
    }
    var year = 0
    for (i in 0 until 4) {
        val c = head[i]
        if (c !in '0'..'9') return null
        year = year * 10 + (c - '0')
    }
    val month = num(firstDash + 1, secondDash) ?: return null
    val day = num(secondDash + 1, head.lengthEntry()) ?: return null
    if (month !in 1..12) return null
    val leap = year % 4 == 0 &&
        (year % 100 != 0 || year % 400 == 0)
    val monthDays = when (month) {
        2 -> if (leap) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    if (day !in 1..monthDays) return null
    val y = if (month <= 2) year - 1 else year
    val era = Math.floorDiv(y, 400)
    val yoe = y - era * 400
    val mp = (month + 9) % 12
    val doy = (153 * mp + 2) / 5 + day - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146_097L + doe - 719_468L
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal inline fun catalogEpochDayDirect(raw: String?): Long? =
    catalogEpochDay(raw = raw)

internal inline fun sharedCalendarDirect(): Calendar =
    sharedCalendar()

internal inline fun formatCatalogDayDirect(millis: Long): String =
    formatCatalogDay(millis = millis)

private fun pad2Entry(value: Int): String =
pad2(value = value)

private fun labelCalendarEntry(): Calendar =
labelCalendar()

internal inline fun parseCatalogDateMillisEntry(raw: String?): Long? =
parseCatalogDateMillis(raw = raw)

internal inline fun formatCatalogMonthEntry(millis: Long): String =
formatCatalogMonth(millis = millis)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun catalogEpochDayEntry(raw: String?): Long? =
    catalogEpochDayDirect(raw = raw)

internal inline fun formatCatalogDayEntry(millis: Long): String =
    formatCatalogDayDirect(millis = millis)

internal inline fun sharedCalendarEntry(): Calendar =
    sharedCalendarDirect()
