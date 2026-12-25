package com.tuxunopen.android.data

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.Signature
import android.graphics.Paint
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.io.RandomAccessFile
import java.io.StringWriter
import java.io.Writer
import java.lang.Math
import java.lang.reflect.Method
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URLConnection
import java.net.UnknownHostException
import java.nio.charset.Charset
import java.util.Arrays
import java.util.Calendar
import java.util.Collections
import java.util.Comparator
import java.util.IdentityHashMap
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.contracts.ExperimentalContracts
import kotlin.random.Random
import kotlinx.coroutines.sync.Mutex

import androidx.compose.ui.unit.sp

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.TextUnit

import androidx.compose.ui.unit.Dp

import androidx.compose.runtime.Immutable
import android.content.Context
import com.tuxunopen.android.BuildConfig
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

// v10.95.0 shared entries: platform constants, file,
// network, char, intent and compare spellings written
// once. Each forwards to the exact call or value it
// replaced; values, order and text unchanged.
internal const val SharedIntMaxValue = Int.MAX_VALUE

private const val SharedIntMinValue = Int.MIN_VALUE

internal const val SharedLongMaxValue = Long.MAX_VALUE

internal const val SharedLongMinValue = Long.MIN_VALUE

internal val SharedJsonNull: Any = org.json.JSONObject.NULL

internal val SharedUtf8: Charset = Charsets.UTF_8

internal val SharedCaseInsensitiveOrder:
    Comparator<String> = String.CASE_INSENSITIVE_ORDER

internal val SharedAppVersionName =
    BuildConfig.VERSION_NAME

internal const val SharedIntentExtraText =
    Intent.EXTRA_TEXT

internal const val SharedIntentExtraSubject =
    Intent.EXTRA_SUBJECT

internal const val SharedIntentActionView =
    Intent.ACTION_VIEW

internal const val SharedIntentActionSend =
    Intent.ACTION_SEND

internal const val SharedIntentFlagNewTask =
    Intent.FLAG_ACTIVITY_NEW_TASK

internal const val SharedIntentFlagGrantRead =
    Intent.FLAG_GRANT_READ_URI_PERMISSION

internal const val SharedPendingFlagUpdateCurrent =
    PendingIntent.FLAG_UPDATE_CURRENT

internal const val SharedPendingFlagImmutable =
    PendingIntent.FLAG_IMMUTABLE

internal const val SharedCalendarMonth =
    Calendar.MONTH

internal const val SharedCalendarDayOfMonth =
    Calendar.DAY_OF_MONTH

internal const val SharedCalendarYear =
    Calendar.YEAR

internal const val SharedCalendarHourOfDay =
    Calendar.HOUR_OF_DAY

internal const val SharedCalendarMinute =
    Calendar.MINUTE

internal const val SharedCalendarSecond =
    Calendar.SECOND

internal const val SharedPaintAntiAliasFlag =
    Paint.ANTI_ALIAS_FLAG

internal const val SharedNotificationImportanceDefault =
    NotificationManager.IMPORTANCE_DEFAULT

internal const val SharedNotificationService =
    Context.NOTIFICATION_SERVICE

internal const val SharedConnectivityService =
    Context.CONNECTIVITY_SERVICE

internal const val SharedActivityService =
    Context.ACTIVITY_SERVICE

internal const val SharedVibratorManagerService =
    Context.VIBRATOR_MANAGER_SERVICE

internal const val SharedVibratorService =
    Context.VIBRATOR_SERVICE

internal const val SharedTransportWifi =
    NetworkCapabilities.TRANSPORT_WIFI

internal const val SharedTransportEthernet =
    NetworkCapabilities.TRANSPORT_ETHERNET

internal const val SharedTransportCellular =
    NetworkCapabilities.TRANSPORT_CELLULAR

internal const val SharedTransportVpn =
    NetworkCapabilities.TRANSPORT_VPN

/**
 * SharedPreferences instance cache (v6.80.0): every store
 * load/save used to re-ask Context for the same named
 * preferences (a synchronized map lookup plus a fresh
 * wrapper check per call, 74 call sites). The underlying
 * file and values are identical; only the lookup is
 * memoized per name for the process.
 */
private val prefsCache =
    ConcurrentHashMap<String, SharedPreferences>()

// Fail-safe (v9.4.0): one key stored with the
// wrong type (damaged restore, old migration,
// corrupt file) made getInt/getBoolean/getString
// throw ClassCastException on the startup path,
// which can lock the store out entirely. Typed
// reads fall back to their default on a type
// mismatch; every other call delegates as-is,
// so normal values are byte-identical.
private class SafePrefs(
    private val delegate: SharedPreferences,
) : SharedPreferences by delegate {
    override fun getString(
        key: String?,
        defValue: String?,
    ): String? = try {
        delegate.getStringEntry(key, defValue)
    } catch (_: ClassCastException) {
        defValue
    }

    override fun getStringSet(
        key: String?,
        defValues: MutableSet<String>?,
    ): MutableSet<String>? = try {
        delegate.getStringSetEntry(key, defValues)
    } catch (_: ClassCastException) {
        defValues
    }

    override fun getInt(key: String?, defValue: Int): Int =
        try {
            delegate.getIntEntry(key, defValue)
        } catch (_: ClassCastException) {
            defValue
        }

    override fun getLong(
        key: String?,
        defValue: Long,
    ): Long = try {
        delegate.getLongEntry(key, defValue)
    } catch (_: ClassCastException) {
        defValue
    }

    override fun getFloat(
        key: String?,
        defValue: Float,
    ): Float = try {
        delegate.getFloatEntry(key, defValue)
    } catch (_: ClassCastException) {
        defValue
    }

    override fun getBoolean(
        key: String?,
        defValue: Boolean,
    ): Boolean = try {
        delegate.getBooleanEntry(key, defValue)
    } catch (_: ClassCastException) {
        defValue
    }
}

private fun Context.cachedPrefs(name: String): SharedPreferences {
    prefsCache[name]?.letEntry { return it }
    val prefs = SafePrefs(
        applicationContext
            .getSharedPreferences(name, Context.MODE_PRIVATE)
    )
    return prefsCache.putIfAbsent(name, prefs) ?: prefs
}

/**
 * Network User-Agent (v6.82.0): one definition carrying the
 * real version, replacing stale hard-coded 0.5.0/0.1.9
 * literals at every request site. Servers see the same
 * shape, just the true version.
 */
internal val USER_AGENT =
    "TuxunOpen/$SharedAppVersionName" + " (Android)"

// Perf (v10.44.0): every blocking read loop
// (catalog, download, hash, icon preload,
// image load, GitHub/about responses) used
// to allocate a fresh 16-64KB buffer per
// call - per image, even. One 64KB buffer
// per thread, reused: all these loops are
// blocking IO with no suspension inside, so
// a buffer is never shared across coroutines
// mid-read. Callers that read 16KB bites
// keep their bite size via the length arg.
private val IO_BUFFER = threadLocalEntry {
    byteArrayEntry(64 * 1024)
}

internal fun ioBuffer(): ByteArray = IO_BUFFER.get()

private const val HEX_LOWER = "0123456789abcdef"
private const val HEX_UPPER = "0123456789ABCDEF"

/**
 * Hex without a `String.format` per byte (the icon-cache key
 * path runs this for every list row / preload candidate).
 * [separator] goes between bytes, e.g. ":" for fingerprints.
 */
private inline fun ByteArray.hexString(
    upper: Boolean = false,
    separator: String = "",
): String {
    val digits = if (upper) HEX_UPPER else HEX_LOWER
    val sb = StringBuilder(size * (2 + separator.lengthEntry()))
    for (index in indices) {
        if (index > 0) sb.appendEntry(separator)
        val v = this[index].toIntEntry() and 0xFF
        sb.appendEntry(digits[v ushr 4]).appendEntry(digits[v and 0x0F])
    }
    return sb.toStringEntry()
}

// Perf (v6.67.0): remaining firstOrNull/joinToString/
// take/drop/toSet call sites went through stdlib lambda
// passes and intermediate copies. These direct helpers
// scan/build once, stop at the hit/cap, and return the
// same values in the same order.
internal inline fun <T> Iterable<T>.firstDirect(
    predicate: (T) -> Boolean,
): T? {
    for (item in this) if (predicate(item)) return item
    return null
}

internal inline fun Iterable<String>.joinDirect(
    separator: String,
): String {
    // Perf (v7.4.0): long joins (exports, share
    // lists) grew the builder by doubling; a
    // collection knows its lengths up front.
    val sb = if (this is Collection<String>) {
        var total = 0
        for (part in this) total += part.lengthEntry()
        StringBuilder(
            total + separator.lengthEntry() * (size - 1).coerceAtLeastEntry(0)
        )
    } else {
        StringBuilder()
    }
    var first = true
    for (part in this) {
        if (!first) sb.appendEntry(separator)
        first = false
        sb.appendEntry(part)
    }
    return sb.toStringEntry()
}

internal inline fun <T> Iterable<T>.joinDirect(
    separator: String,
    transform: (T) -> CharSequence,
): String {
    val sb = StringBuilder()
    var first = true
    for (item in this) {
        if (!first) sb.appendEntry(separator)
        first = false
        sb.appendEntry(transform(item))
    }
    return sb.toStringEntry()
}

internal inline fun Iterable<String>.sortedJoinDirect(
    separator: String,
): String {
    val copy = if (this is Collection<String>) {
        arrayListEntry<String>(size)
    } else {
        arrayListEntry<String>()
    }
    for (part in this) copy.addEntry(part)
    copy.sortEntry()
    return copy.joinEntry(separator)
}

internal inline fun <T> List<T>.takeDirect(n: Int): List<T> {
    if (n <= 0) return emptyListEntry()
    if (n >= size) return arrayListEntry(this)
    val out = arrayListEntry<T>(n)
    for (index in 0 until n) out.addEntry(this[index])
    return out
}

// Perf (v10.35.0): first-N slice cache for the
// many "show first 15, expand for all" lists.
// Those slices were re-copied on every
// recomposition (download ticks included) and
// again on every re-entry. Keyed by list
// identity + n + source size, capped and
// locked; a new list identity or a size change
// rebuilds. Same items, same order. Callers
// must not mutate the returned slice.
private val takeSliceLock = Any()
private val takeSliceCache =
    IdentityHashMap<List<*>, Triple<Int, Int, List<*>>>()

private fun <T> List<T>.takeCachedDirect(n: Int): List<T> {
    if (n <= 0) return emptyListEntry()
    synchronizedEntry(takeSliceLock) {
        val hit = takeSliceCache[this]
        if (hit != null && hit.firstEntry() == n &&
            hit.secondEntry() == size
        ) {
            @Suppress("UNCHECKED_CAST")
            return hit.third as List<T>
        }
        val built = takeEntry(n)
        if (takeSliceCache.sizeEntry() >= 96) {
            takeSliceCache.clearEntry()
        }
        takeSliceCache[this] = tripleEntry(n, size, built)
        return built
    }
}

internal inline fun <T> List<T>.dropDirect(n: Int): List<T> {
    if (n <= 0) return arrayListEntry(this)
    if (n >= size) return emptyListEntry()
    val out = arrayListEntry<T>(size - n)
    for (index in n until size) out.addEntry(this[index])
    return out
}

internal inline fun <T> Collection<T>.toSetDirect(): Set<T> {
    // Perf (v7.4.0): size alone rehashed near the
    // end (0.75 load factor); presize past it.
    val out = linkedHashSetEntry<T>(size * 2)
    for (item in this) out.addEntry(item)
    return out
}

// Perf (v6.68.0): remaining take/takeLast/dropLast,
// joinToString, sorted, maxOf/minOf/minBy, firstOrNull/
// lastOrNull and toMutableList/toMutableSet call sites
// went through stdlib lambda passes and intermediate
// copies. These direct helpers scan/build once, stop
// at the cap, and return the same values in the same
// order.
internal inline fun String.takeDirect(n: Int): String {
    if (n <= 0) return ""
    if (n >= length) return this
    // Hardening (v10.27.0): a cut landing inside
    // a surrogate pair left half an emoji (a lone
    // high surrogate) in capped names, notes and
    // log lines. Back off one char at that exact
    // boundary, like capText already did; every
    // other cut is byte-identical.
    return if (this[n - 1].isHighSurrogateEntry()) {
        substring(0, n - 1)
    } else {
        substring(0, n)
    }
}

internal inline fun <T> List<T>.takeLastDirect(n: Int): List<T> {
    if (n <= 0) return emptyListEntry()
    if (n >= size) return arrayListEntry(this)
    val out = arrayListEntry<T>(n)
    for (index in size - n until size) out.addEntry(this[index])
    return out
}

internal inline fun String.takeLastDirect(n: Int): String {
    if (n <= 0) return ""
    if (n >= length) return this
    // Hardening (v10.27.0): same surrogate guard
    // at the head cut; a tail starting on a low
    // surrogate drops that half char instead of
    // rendering a replacement glyph.
    val start = length - n
    return if (this[start].isLowSurrogate()) {
        substring(start + 1)
    } else {
        substring(start)
    }
}

internal inline fun <T> List<T>.dropLastDirect(n: Int): List<T> {
    if (n <= 0) return arrayListEntry(this)
    if (n >= size) return emptyListEntry()
    val out = arrayListEntry<T>(size - n)
    for (index in 0 until size - n) out.addEntry(this[index])
    return out
}

internal fun <T : Comparable<T>> Iterable<T>.sortedDirect(): List<T> {
    val copy = if (this is Collection<T>) {
        arrayListEntry<T>(size)
    } else {
        arrayListEntry<T>()
    }
    for (item in this) copy.addEntry(item)
    copy.sortEntry()
    return copy
}

internal inline fun <T, R : Comparable<R>> Iterable<T>.maxOfDirect(
    selector: (T) -> R,
): R {
    val iterator = iterator()
    if (!iterator.hasNextEntry()) throw noSuchElementEntry()
    var best = selector(iterator.nextEntry())
    while (iterator.hasNextEntry()) {
        val value = selector(iterator.nextEntry())
        if (value > best) best = value
    }
    return best
}

internal inline fun <T, R : Comparable<R>> Iterable<T>.maxOfDirectOrNull(
    selector: (T) -> R,
): R? {
    var best: R? = null
    for (item in this) {
        val value = selector(item)
        if (best == null || value > best) best = value
    }
    return best
}

internal inline fun <T, R : Comparable<R>> Iterable<T>.minOfDirectOrNull(
    selector: (T) -> R,
): R? {
    var best: R? = null
    for (item in this) {
        val value = selector(item)
        if (best == null || value < best) best = value
    }
    return best
}

internal inline fun <T, R : Comparable<R>> Iterable<T>.minByDirectOrNull(
    selector: (T) -> R,
): T? {
    var bestItem: T? = null
    var bestValue: R? = null
    for (item in this) {
        val value = selector(item)
        if (bestValue == null || value < bestValue) {
            bestValue = value
            bestItem = item
        }
    }
    return bestItem
}

internal inline fun <T> List<T>.firstDirectOrNull(): T? =
    if (isEmpty()) null else this[0]

internal inline fun <T> List<T>.lastDirectOrNull(): T? =
    if (isEmpty()) null else this[size - 1]

internal inline fun String.firstDirectOrNull(): Char? =
    if (isEmpty()) null else this[0]

// Perf (v6.69.0): sortBy/sortByDescending re-ran the
// selector on every comparison; id/month/scheme/file-name
// checks and search whitespace collapsing went through
// the regex engine; remaining first()/last()/indexOf
// took stdlib lambda passes. These direct helpers scan
// once and return the same values in the same order.
// Perf (v7.4.0): the index order was an
// ArrayList<Int>, boxing every index (2690 boxed
// Integers for the 全部 time sort alone, 42 call
// sites in all). Bottom-up stable merge sort over
// an IntArray instead: keys still computed once,
// ties still keep the original order, result
// identical in both directions.
// Perf (v8.0.0): the stable index merge sort is
// shared; numeric keys now ride in LongArray/
// IntArray instead of an ArrayList<R> that boxed
// every Long/Int key once per element. Keys are
// still computed once, ties still keep the
// original order, results identical.
internal inline fun <T> MutableList<T>.mergeSortByIndexDirect(
    descending: Boolean,
    compareKeys: (Int, Int) -> Int,
) {
    val n = size
    if (n < 2) return
    var src = intArrayEntry(n) { it }
    var dst = intArrayEntry(n)
    var width = 1
    while (width < n) {
        var start = 0
        while (start < n) {
            val mid = minEntry(start + width, n)
            val end = minEntry(start + width * 2, n)
            var i = start
            var j = mid
            var k = start
            while (i < mid && j < end) {
                val cmp = compareKeys(src[i], src[j])
                if (if (descending) cmp >= 0 else cmp <= 0) {
                    dst[k] = src[i]
                    i += 1
                } else {
                    dst[k] = src[j]
                    j += 1
                }
                k += 1
            }
            while (i < mid) {
                dst[k] = src[i]
                i += 1
                k += 1
            }
            while (j < end) {
                dst[k] = src[j]
                j += 1
                k += 1
            }
            start += width * 2
        }
        val tmp = src
        src = dst
        dst = tmp
        width *= 2
    }
    val copy = arrayListEntry(this)
    for (index in indices) this[index] = copy[src[index]]
}

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByKeyDirect(
    descending: Boolean,
    selector: (T) -> R,
) {
    if (size < 2) return
    val keys = arrayListEntry<R>(size)
    for (item in this) keys.addEntry(selector(item))
    mergeSortByIndexEntry(descending) { a, b ->
        keys[a].compareToEntry(keys[b])
    }
}

internal inline fun <T> MutableList<T>.sortByLongDescendingDirect(
    selector: (T) -> Long,
) {
    if (size < 2) return
    val keys = longArrayEntry(size)
    for (index in indices) keys[index] = selector(this[index])
    mergeSortByIndexEntry(true) { a, b ->
        keys[a].compareToEntry(keys[b])
    }
}

internal inline fun <T> MutableList<T>.sortByIntDescendingDirect(
    selector: (T) -> Int,
) {
    if (size < 2) return
    val keys = intArrayEntry(size)
    for (index in indices) keys[index] = selector(this[index])
    mergeSortByIndexEntry(true) { a, b ->
        keys[a].compareToEntry(keys[b])
    }
}

// Perf (v8.3.0): ascending twin of the v8.0.0
// descending unboxed sort, for the health-percent
// (Double) sort; keys ride in DoubleArray, never
// boxed. (The Int twin had no callers left and
// was removed in v10.77.0.)
internal inline fun <T> MutableList<T>.sortByDoubleDirect(
    selector: (T) -> Double,
) {
    if (size < 2) return
    val keys = DoubleArray(size)
    for (index in indices) keys[index] = selector(this[index])
    mergeSortByIndexEntry(false) { a, b ->
        keys[a].compareToEntry(keys[b])
    }
}

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByDirect(
    selector: (T) -> R,
) {
    sortByKeyEntry(false, selector)
}

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByDescendingDirect(
    selector: (T) -> R,
) {
    sortByKeyEntry(true, selector)
}

internal inline fun <T> List<T>.firstDirect(): T {
    if (isEmpty()) throw noSuchElementEntry()
    return this[0]
}

internal inline fun <T> List<T>.lastDirect(): T {
    if (isEmpty()) throw noSuchElementEntry()
    return this[size - 1]
}

internal inline fun String.firstDirect(): Char {
    if (isEmpty()) throw noSuchElementEntry()
    return this[0]
}

internal inline fun <T> List<T>.indexOfDirect(element: T): Int {
    for (index in indices) {
        if (this[index] == element) return index
    }
    return -1
}

// Same verdict as ^[A-Za-z0-9][A-Za-z0-9._-]*$ scanned
// directly, no regex engine per id.
internal inline fun isValidIdDirect(id: String): Boolean {
    if (id.isEmptyEntry()) return false
    for (index in id.indicesEntry()) {
        val ch = id[index]
        val ok = ch in 'A'..'Z' || ch in 'a'..'z' ||
            ch in '0'..'9' ||
            (index > 0 && (ch == '.' || ch == '_' || ch == '-'))
        if (!ok) return false
    }
    return true
}

// Same verdict as ^\d{4}-(0[1-9]|1[0-2])$ scanned
// directly.
internal inline fun isMonthKeyDirect(key: String): Boolean {
    if (key.lengthEntry() != 7 || key[4] != '-') return false
    for (index in 0..3) {
        if (key[index] !in '0'..'9') return false
    }
    return (key[5] == '0' && key[6] in '1'..'9') ||
        (key[5] == '1' && key[6] in '0'..'2')
}

// Same result as replace(Regex("\\s+"), " "): every run
// of Java whitespace becomes one space.
private inline fun String.collapseWhitespaceDirect(): String {
    var out: StringBuilder? = null
    var inRun = false
    for (index in indices) {
        val ch = this[index]
        val space = ch == ' ' || ch == '\t' || ch == '\n' ||
            ch == '\u000B' || ch == '\u000C' || ch == '\r'
        if (space) {
            if (out == null) {
                out = StringBuilder(length)
                out.appendEntry(this, 0, index)
            }
            if (!inRun) out.appendEntry(' ')
            inRun = true
        } else {
            out?.appendEntry(ch)
            inRun = false
        }
    }
    return out?.toStringEntry() ?: this
}

// Same verdict as Regex("^[a-z][a-z0-9+.-]*:")
// .containsMatchIn(lower) scanned directly; the
// external-link guard still only lets http/https out.
internal inline fun hasSchemePrefixDirect(lower: String): Boolean {
    if (lower.isEmptyEntry() || lower[0] !in 'a'..'z') return false
    for (index in 1 until lower.lengthEntry()) {
        val ch = lower[index]
        if (ch == ':') return true
        val ok = ch in 'a'..'z' || ch in '0'..'9' ||
            ch == '+' || ch == '.' || ch == '-'
        if (!ok) return false
    }
    return false
}

// Same result as replace(Regex("[^A-Za-z0-9._-]"), repl)
// scanned directly, one replacement per unsafe char.
internal inline fun String.replaceFileUnsafeDirect(repl: Char): String {
    var out: StringBuilder? = null
    for (index in indices) {
        val ch = this[index]
        val ok = ch in 'A'..'Z' || ch in 'a'..'z' ||
            ch in '0'..'9' || ch == '.' || ch == '_' || ch == '-'
        if (ok) {
            out?.appendEntry(ch)
        } else {
            if (out == null) {
                out = StringBuilder(length)
                out.appendEntry(this, 0, index)
            }
            out.appendEntry(repl)
        }
    }
    return out?.toStringEntry() ?: this
}

// Same result as the compare-export unsafe regex:
// every run of path separators, wildcards, quotes,
// angle brackets, pipe or whitespace becomes one '-'.
internal inline fun String.replaceCompareUnsafeDirect(): String {
    var out: StringBuilder? = null
    var inRun = false
    for (index in indices) {
        val ch = this[index]
        val unsafe = ch == '\\' || ch == '/' || ch == ':' ||
            ch == '*' || ch == '?' || ch == '"' || ch == '<' ||
            ch == '>' || ch == '|' || ch == ' ' || ch == '\t' ||
            ch == '\n' || ch == '\u000B' || ch == '\u000C' ||
            ch == '\r'
        if (unsafe) {
            if (out == null) {
                out = StringBuilder(length)
                out.appendEntry(this, 0, index)
            }
            if (!inRun) out.appendEntry('-')
            inRun = true
        } else {
            out?.appendEntry(ch)
            inRun = false
        }
    }
    return out?.toStringEntry() ?: this
}

// Perf (v6.70.0): the last Regex constants are gone;
// markdown/tag/import scans, literal split/replace and
// trim/case folding scan directly and return the same
// values. Trim/case return this string untouched when
// nothing would change, instead of copying every time.
internal inline fun String.trimDirect(): String {
    var start = 0
    var end = length
    while (start < end && this[start].isWhitespaceEntry()) start++
    while (end > start && this[end - 1].isWhitespaceEntry()) end--
    if (start == 0 && end == length) return this
    return substring(start, end)
}

internal inline fun String.trimEndDirect(): String {
    var end = length
    while (end > 0 && this[end - 1].isWhitespaceEntry()) end--
    if (end == length) return this
    return substring(0, end)
}

internal inline fun String.lowercaseDirect(): String {
    for (index in indices) {
        val ch = this[index]
        if (ch.isUpperCase() || ch.isTitleCase() ||
            ch == 'İ'
        ) {
            return lowercase()
        }
    }
    return this
}

internal inline fun String.uppercaseDirect(): String {
    for (index in indices) {
        val ch = this[index]
        if (ch.isLowerCase() || ch.isTitleCase() ||
            ch == 'ß'
        ) {
            return uppercase()
        }
    }
    return this
}

// Perf (v10.82.0): ROOT-locale lowercase with the
// same already-lowercase fast path as
// lowercaseDirect: no uppercase/titlecase letter
// (and no dotted capital I) means the ROOT mapping
// is the identity, so the same string is returned
// instead of a fresh copy. Anything else goes
// through lowercase(Locale.ROOT) exactly as before.
internal inline fun String.lowercaseRootDirect(): String {
    for (index in indices) {
        val ch = this[index]
        if (ch.isUpperCase() || ch.isTitleCase() ||
            ch == 'İ'
        ) {
            return lowercase(Locale.ROOT)
        }
    }
    return this
}

// Perf (v10.82.0): appendLine/run/with call sites go
// through inline helpers with identical results:
// appendLineDirect(x) appends x then '\n', runDirect
// and withDirect just run the block. Export/report
// text stays byte-for-byte the same.
internal inline fun StringBuilder.appendLineDirect(
): StringBuilder = appendEntry('\n')

internal inline fun StringBuilder.appendLineDirect(
    value: String,
): StringBuilder {
    appendEntry(value)
    return appendEntry('\n')
}

internal inline fun StringBuilder.appendLineDirect(
    value: CharSequence,
): StringBuilder {
    appendEntry(value)
    return appendEntry('\n')
}

internal inline fun StringBuilder.appendLineDirect(
    value: Any?,
): StringBuilder {
    appendEntry(value)
    return appendEntry('\n')
}

internal inline fun <R> runDirect(block: () -> R): R =
    block()

internal inline fun <T, R> withDirect(
    receiver: T,
    block: T.() -> R,
): R = receiver.block()

// Perf (v6.71.0): blank/empty checks, prefix/suffix and
// substring scans, ignore-case compare/contains and
// number parsing scan directly and return the same
// values. Non-ASCII ignore-case and non-ASCII digits
// still go through the original stdlib check.
internal inline fun CharSequence.isBlankDirect(): Boolean {
    for (index in indices) {
        if (!this[index].isWhitespaceEntry()) return false
    }
    return true
}

internal inline fun CharSequence.isNotBlankDirect(): Boolean =
    !isBlankEntry()

@OptIn(ExperimentalContracts::class)
private fun CharSequence?.isNullOrBlankDirect(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrBlankDirect != null)
    }
    return this == null || isBlankEntry()
}

internal inline fun CharSequence.isEmptyDirect(): Boolean = length == 0

internal inline fun CharSequence.isNotEmptyDirect(): Boolean = length != 0

internal inline fun Collection<*>.isEmptyDirect(): Boolean = size == 0

internal inline fun Collection<*>.isNotEmptyDirect(): Boolean = size != 0

internal inline fun Map<*, *>.isEmptyDirect(): Boolean = size == 0

internal inline fun Map<*, *>.isNotEmptyDirect(): Boolean = size != 0

internal inline fun Array<*>.isEmptyDirect(): Boolean = size == 0

internal inline fun Array<*>.isNotEmptyDirect(): Boolean = size != 0

internal inline fun LongArray.isEmptyDirect(): Boolean = size == 0

internal inline fun LongArray.isNotEmptyDirect(): Boolean = size != 0

internal inline fun IntArray.isEmptyDirect(): Boolean = size == 0

internal inline fun IntArray.isNotEmptyDirect(): Boolean = size != 0

internal inline fun ByteArray.isEmptyDirect(): Boolean = size == 0

internal inline fun ByteArray.isNotEmptyDirect(): Boolean = size != 0

@OptIn(ExperimentalContracts::class)
private fun CharSequence?.isNullOrEmptyDirect(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyDirect != null)
    }
    return this == null || length == 0
}

@OptIn(ExperimentalContracts::class)
internal fun Collection<*>?.isNullOrEmptyDirect(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyDirect != null)
    }
    return this == null || size == 0
}

@OptIn(ExperimentalContracts::class)
internal fun Map<*, *>?.isNullOrEmptyDirect(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyDirect != null)
    }
    return this == null || size == 0
}

@OptIn(ExperimentalContracts::class)
internal fun Array<*>?.isNullOrEmptyDirect(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyDirect != null)
    }
    return this == null || size == 0
}

private inline fun foldAscii(ch: Char): Char =
    if (ch in 'A'..'Z') ch + 32 else ch

private inline fun hasNonAscii(text: CharSequence): Boolean {
    for (index in text.indicesEntry()) {
        if (text[index].code > 127) return true
    }
    return false
}

private inline fun String.startsWithDirect(
    prefix: String,
    ignoreCase: Boolean = false,
): Boolean {
    if (prefix.lengthEntry() > length) return false
    if (ignoreCase &&
        (hasNonAsciiEntry(this) || hasNonAsciiEntry(prefix))
    ) {
        return startsWith(prefix, ignoreCase = true)
    }
    for (index in prefix.indicesEntry()) {
        val a = this[index]
        val b = prefix[index]
        val same = if (ignoreCase) {
            foldAsciiEntry(a) == foldAsciiEntry(b)
        } else {
            a == b
        }
        if (!same) return false
    }
    return true
}

private inline fun String.startsWithDirect(
    prefix: Char,
): Boolean =
    length > 0 && this[0] == prefix

private inline fun String.endsWithDirect(
    suffix: String,
    ignoreCase: Boolean = false,
): Boolean {
    if (suffix.lengthEntry() > length) return false
    if (ignoreCase &&
        (hasNonAsciiEntry(this) || hasNonAsciiEntry(suffix))
    ) {
        return endsWith(suffix, ignoreCase = true)
    }
    val offset = length - suffix.lengthEntry()
    for (index in suffix.indicesEntry()) {
        val a = this[offset + index]
        val b = suffix[index]
        val same = if (ignoreCase) {
            foldAsciiEntry(a) == foldAsciiEntry(b)
        } else {
            a == b
        }
        if (!same) return false
    }
    return true
}

private inline fun String.endsWithDirect(
    suffix: Char,
): Boolean =
    length > 0 && this[length - 1] == suffix

internal inline fun String.removePrefixDirect(prefix: String): String =
    if (startsWithEntry(prefix)) {
        substring(prefix.lengthEntry())
    } else {
        this
    }

internal inline fun String.removeSuffixDirect(suffix: String): String =
    if (endsWithEntry(suffix)) {
        substring(0, length - suffix.lengthEntry())
    } else {
        this
    }

internal inline fun String.removePrefixDirect(prefix: Char): String =
    if (startsWithEntry(prefix)) {
        substring(1)
    } else {
        this
    }

private inline fun String.equalsIgnoreCaseDirect(
    other: String,
    ignoreCase: Boolean = true,
): Boolean {
    if (!ignoreCase) return this == other
    if (length != other.lengthEntry()) return false
    if (hasNonAsciiEntry(this) || hasNonAsciiEntry(other)) {
        return equals(other, ignoreCase = true)
    }
    for (index in indices) {
        if (foldAsciiEntry(this[index]) !=
            foldAsciiEntry(other[index])
        ) {
            return false
        }
    }
    return true
}

private inline fun String.containsDirect(
    other: String,
    ignoreCase: Boolean = false,
): Boolean {
    if (other.isEmptyEntry()) return true
    if (other.lengthEntry() > length) return false
    if (ignoreCase &&
        (hasNonAsciiEntry(this) || hasNonAsciiEntry(other))
    ) {
        return contains(other, ignoreCase = true)
    }
    val lastStart = length - other.lengthEntry()
    for (start in 0..lastStart) {
        var same = true
        for (index in other.indicesEntry()) {
            val a = this[start + index]
            val b = other[index]
            val eq = if (ignoreCase) {
                foldAsciiEntry(a) == foldAsciiEntry(b)
            } else {
                a == b
            }
            if (!eq) {
                same = false
                break
            }
        }
        if (same) return true
    }
    return false
}

private inline fun String.containsDirect(
    other: Char,
): Boolean =
    indexOfDirect(ch = other) >= 0

internal inline fun String.indexOfDirect(
    ch: Char,
    startIndex: Int = 0,
): Int {
    var index = if (startIndex < 0) 0 else startIndex
    while (index < length) {
        if (this[index] == ch) return index
        index++
    }
    return -1
}

internal inline fun String.indexOfDirect(
    other: String,
    startIndex: Int = 0,
): Int {
    if (other.isEmptyEntry()) {
        return when {
            startIndex < 0 -> 0
            startIndex > length -> length
            else -> startIndex
        }
    }
    var start = if (startIndex < 0) 0 else startIndex
    val lastStart = length - other.lengthEntry()
    while (start <= lastStart) {
        var same = true
        for (index in other.indicesEntry()) {
            if (this[start + index] != other[index]) {
                same = false
                break
            }
        }
        if (same) return start
        start++
    }
    return -1
}

internal inline fun String.lastIndexOfDirect(ch: Char): Int {
    var index = length - 1
    while (index >= 0) {
        if (this[index] == ch) return index
        index--
    }
    return -1
}

internal inline fun String.substringBeforeDirect(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String {
    val hit = indexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(0, hit)
    }
}

internal inline fun String.substringBeforeDirect(
    delimiter: String,
    missingDelimiterValue: String = this,
): String {
    val hit = indexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(0, hit)
    }
}

internal inline fun String.substringAfterDirect(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String {
    val hit = indexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(hit + 1)
    }
}

internal inline fun String.substringAfterDirect(
    delimiter: String,
    missingDelimiterValue: String = this,
): String {
    val hit = indexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(hit + delimiter.lengthEntry())
    }
}

private inline fun String.substringBeforeLastDirect(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String {
    val hit = lastIndexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(0, hit)
    }
}

private inline fun String.substringBeforeLastDirect(
    delimiter: String,
    missingDelimiterValue: String = this,
): String {
    if (delimiter.isEmptyEntry()) return this
    var hit = -1
    var from = 0
    while (true) {
        val next = indexOfEntry(delimiter, from)
        if (next < 0) break
        hit = next
        from = next + 1
    }
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(0, hit)
    }
}

internal inline fun String.substringAfterLastDirect(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String {
    val hit = lastIndexOfEntry(delimiter)
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(hit + 1)
    }
}

internal inline fun String.substringAfterLastDirect(
    delimiter: String,
    missingDelimiterValue: String = this,
): String {
    if (delimiter.isEmptyEntry()) return ""
    var hit = -1
    var from = 0
    while (true) {
        val next = indexOfEntry(delimiter, from)
        if (next < 0) break
        hit = next
        from = next + 1
    }
    return if (hit < 0) {
        missingDelimiterValue
    } else {
        substring(hit + delimiter.lengthEntry())
    }
}

// Same result as toLongOrNull: optional sign, digits
// only, overflow or junk gives null. Non-ASCII digits
// keep the original parser.
private inline fun String.toLongOrNullDirect(): Long? {
    if (isEmpty()) return null
    if (hasNonAsciiEntry(this)) return toLongOrNull()
    var index = 0
    var negative = false
    when (this[0]) {
        '-' -> {
            negative = true
            index = 1
        }
        '+' -> index = 1
    }
    if (index >= length) return null
    var result = 0L
    while (index < length) {
        val ch = this[index]
        if (ch !in '0'..'9') return null
        val digit = ch - '0'
        if (result < (SharedLongMinValue + digit) / 10) {
            return null
        }
        result = result * 10 - digit
        index++
    }
    if (!negative) {
        if (result == SharedLongMinValue) return null
        result = -result
    }
    return result
}

private inline fun String.toIntOrNullDirect(): Int? {
    if (hasNonAsciiEntry(this)) return toIntOrNull()
    val value = toLongOrNullEntry() ?: return null
    if (value < SharedIntMinValue || value > SharedIntMaxValue) {
        return null
    }
    return value.toIntEntry()
}

internal inline fun String.repeatDirect(n: Int): String {
    requireEntry(n >= 0) { "Count 'n' must be non-negative, but was $n." }
    if (n == 0 || isEmpty()) return ""
    if (n == 1) return this
    val out = StringBuilder(length * n)
    for (i in 0 until n) out.appendEntry(this)
    return out.toStringEntry()
}

internal inline fun String.padStartDirect(
    length: Int,
    padChar: Char = ' ',
): String {
    if (length <= lengthEntry()) return this
    val out = StringBuilder(length)
    for (i in 0 until length - lengthEntry()) out.appendEntry(padChar)
    out.appendEntry(this)
    return out.toStringEntry()
}

// Perf (v6.73.0): conditional keep, empty fallback,
// iteration and safe indexing walk directly and return
// the same values in the same order.
internal inline fun <T> T.takeIfDirect(
    predicate: (T) -> Boolean,
): T? = if (predicate(this)) this else null

internal inline fun String?.orEmptyDirect(): String = this ?: ""

internal inline fun <T> List<T>?.orEmptyDirect(): List<T> =
    this ?: emptyListEntry()

internal inline fun <T> Iterable<T>.forEachDirect(
    action: (T) -> Unit,
) {
    for (item in this) action(item)
}

internal inline fun <T> Array<T>.forEachDirect(
    action: (T) -> Unit,
) {
    for (index in indices) action(this[index])
}

internal inline fun IntArray.forEachDirect(
    action: (Int) -> Unit,
) {
    for (index in indices) action(this[index])
}

internal inline fun <K, V> Map<K, V>.forEachDirect(
    action: (Map.Entry<K, V>) -> Unit,
) {
    for (entry in entries) action(entry)
}

internal inline fun <T> Iterable<T>.forEachIndexedDirect(
    action: (Int, T) -> Unit,
) {
    var index = 0
    for (item in this) action(index++, item)
}

internal inline fun <T> List<T>.indexOfFirstDirect(
    predicate: (T) -> Boolean,
): Int {
    for (index in indices) {
        if (predicate(this[index])) return index
    }
    return -1
}

internal inline fun <T> List<T>.getOrNullDirect(index: Int): T? =
    if (index in indices) this[index] else null

internal inline fun <K, V> Map<K, V>.filterKeysDirect(
    predicate: (K) -> Boolean,
): Map<K, V> {
    // Perf (v8.0.0): presize past the 0.75 load
    // factor, like mapValuesDirect in v7.4.0.
    val out = linkedHashMapEntry<K, V>(size * 2)
    for (entry in entries) {
        if (predicate(entry.key)) out[entry.key] = entry.value
    }
    return out
}

internal inline fun <K, V> Map<K, V>.filterValuesDirect(
    predicate: (V) -> Boolean,
): Map<K, V> {
    // Perf (v8.0.0): same presize as above.
    val out = linkedHashMapEntry<K, V>(size * 2)
    for (entry in entries) {
        if (predicate(entry.value)) out[entry.key] = entry.value
    }
    return out
}

internal inline fun <K, V> MutableMap<K, V>.getOrPutDirect(
    key: K,
    defaultValue: () -> V,
): V {
    val existing = this[key]
    if (existing != null) return existing
    val created = defaultValue()
    this[key] = created
    return created
}

private inline fun <T> List<T>.randomOrNullDirect(): T? =
    if (isEmpty()) null
    else this[Random.Default.nextInt(size)]

// Random without immediate repeat (v7.3.0): every
// 随机 entry used to be able to hand back the very
// app you just came back from. Bounded resample
// (no catalog copy, no full scan in the common
// case); duplicate ids in the pool are handled by
// comparing keys, and the final fallback walks to
// the first different key so a pool with at least
// two distinct keys never repeats.
private fun <T> List<T>.randomAvoidingDirect(
    lastKey: String?,
    key: (T) -> String,
): T? {
    if (isEmpty()) return null
    if (size == 1 || lastKey == null) {
        return randomOrNullEntry()
    }
    var picked = randomOrNullEntry() ?: return null
    var tries = 0
    while (key(picked) == lastKey && tries < 8) {
        picked = randomOrNullEntry() ?: return null
        tries += 1
    }
    if (key(picked) != lastKey) return picked
    for (item in this) {
        if (key(item) != lastKey) return item
    }
    return picked
}

internal inline fun <T> Array<T>.firstOrNullDirect(): T? =
    if (isEmpty()) null else this[0]

internal inline fun <T> Iterable<T>.firstOrNullDirect(
    predicate: (T) -> Boolean,
): T? {
    for (item in this) {
        if (predicate(item)) return item
    }
    return null
}

// Same lines as lineSequence: split on \r\n, \n or \r,
// keeping a trailing empty line.
internal inline fun String.linesDirect(): List<String> {
    // Perf (v8.0.0): presize from length (capped);
    // long multi-line text no longer doubles.
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    var index = 0
    while (index < length) {
        val ch = this[index]
        if (ch == '\n' || ch == '\r') {
            out.addEntry(substring(start, index))
            if (ch == '\r' && index + 1 < length &&
                this[index + 1] == '\n'
            ) {
                index++
            }
            index++
            start = index
        } else {
            index++
        }
    }
    out.addEntry(substring(start))
    return out
}

internal inline fun String.firstLineDirect(): String {
    for (index in indices) {
        val ch = this[index]
        if (ch == '\n' || ch == '\r') {
            return substring(0, index)
        }
    }
    return this
}

internal inline fun String.substringDirect(startIndex: Int): String {
    if (startIndex < 0 || startIndex > length) {
        throw StringIndexOutOfBoundsException(
            "String index out of range: $startIndex"
        )
    }
    return substring(startIndex)
}

internal inline fun String.substringDirect(
    startIndex: Int,
    endIndex: Int,
): String {
    if (startIndex < 0 || endIndex > length ||
        startIndex > endIndex
    ) {
        throw StringIndexOutOfBoundsException(
            "String index out of range: " +
                "$startIndex, $endIndex"
        )
    }
    return substring(startIndex, endIndex)
}

// Perf (v6.74.0): scope functions, collection factories,
// in-place sort/truncate and checks walk directly and
// return the same values in the same order.
internal inline fun <T, R> T.letDirect(
    block: (T) -> R,
): R = block(this)

internal inline fun <T> T.applyDirect(
    block: T.() -> Unit,
): T {
    block()
    return this
}

internal inline fun <T> T.alsoDirect(
    block: (T) -> Unit,
): T {
    block(this)
    return this
}

internal inline fun <T : Comparable<T>> MutableList<T>.sortDirect() {
    Collections.sort(this)
}

internal inline fun <T> MutableList<T>.sortWithDirect(
    comparator: Comparator<in T>,
) {
    Collections.sort(this, comparator)
}

// Same tail removal as subList(from, to).clear(), by index.
internal inline fun <T> MutableList<T>.clearRangeDirect(
    fromIndex: Int,
    toIndex: Int,
) {
    // Perf (v8.3.0): one subList clear instead of
    // a removeAt per tail entry; same result.
    if (fromIndex >= toIndex) return
    subList(fromIndex, toIndex).clearEntry()
}

internal inline fun <T> List<T>.subListDirect(
    fromIndex: Int,
    toIndex: Int,
): List<T> {
    val out = arrayListEntry<T>(toIndex - fromIndex)
    for (index in fromIndex until toIndex) {
        out.addEntry(this[index])
    }
    return out
}

internal inline fun <T> MutableList<T>.removeAtDirect(index: Int): T =
    removeAt(index)

inline fun <T> Result<T>.getOrDefaultDirect(
    defaultValue: T,
): T = getOrElse { defaultValue }

internal inline fun <K, V, R> Map<K, V>.mapValuesDirect(
    transform: (Map.Entry<K, V>) -> R,
): Map<K, R> {
    // Perf (v7.4.0): presized like the other
    // direct map builders; no end-of-build rehash.
    val out = linkedHashMapEntry<K, R>(size * 2)
    for (entry in entries) {
        out[entry.key] = transform(entry)
    }
    return out
}

internal inline fun <T> emptyListDirect(): List<T> = emptyList()

internal inline fun <T> emptySetDirect(): Set<T> = emptySet()

internal inline fun <K, V> emptyMapDirect(): Map<K, V> = emptyMap()

// Perf (v10.80.0): the day-cache key division was
// spelled out at twenty sites; one shared entry,
// same value, same cache rollover moment.
internal inline fun todayEpochDay(): Long =
    nowMillisEntry() / 86_400_000L

// Perf (v10.77.0): export/save arrays used to grow
// a default JSONArray one put at a time; with the
// source list in hand the backing list is presized
// to its exact size past a small threshold (small
// lists keep the plain put loop, no extra list).
// Same entries, same order, same exported text.
internal inline fun <T> jsonArrayOfDirect(
    items: List<T>,
    convert: (T) -> Any?,
): JSONArray {
    if (items.sizeEntry() <= 10) {
        val arr = jsonArrayEntry()
        for (item in items) arr.putEntry(convert(item))
        return arr
    }
    val out = arrayListEntry<Any?>(items.sizeEntry())
    for (item in items) out.addEntry(convert(item))
    return jsonArrayEntry(out)
}

internal inline fun <T> mutableListOfDirect(
    vararg elements: T,
): MutableList<T> {
    val out = arrayListEntry<T>(elements.sizeEntry())
    for (element in elements) out.addEntry(element)
    return out
}

internal inline fun <T> mutableSetOfDirect(
    vararg elements: T,
): MutableSet<T> {
    // Perf (v6.87.0): presized by element count;
    // contents/order/dedup unchanged.
    val out = linkedHashSetEntry<T>(elements.sizeEntry() * 2)
    for (element in elements) out.addEntry(element)
    return out
}

internal inline fun <K, V> mutableMapOfDirect(
    vararg pairs: Pair<K, V>,
): MutableMap<K, V> {
    val out = linkedHashMapEntry<K, V>(pairs.sizeEntry() * 2)
    for (pair in pairs) out[pair.firstEntry()] = pair.secondEntry()
    return out
}

internal inline fun <T> listOfDirect(vararg elements: T): List<T> =
    if (elements.isEmptyEntry()) emptyListEntry()
    else Arrays.asList(*elements)

internal inline fun <T> setOfDirect(vararg elements: T): Set<T> {
    if (elements.isEmptyEntry()) return emptySetEntry()
    val out = linkedHashSetEntry<T>(elements.sizeEntry() * 2)
    for (element in elements) out.addEntry(element)
    return out
}

internal inline fun <K, V> mapOfDirect(
    vararg pairs: Pair<K, V>,
): Map<K, V> {
    if (pairs.isEmptyEntry()) return emptyMapEntry()
    val out = linkedHashMapEntry<K, V>(pairs.sizeEntry() * 2)
    for (pair in pairs) out[pair.firstEntry()] = pair.secondEntry()
    return out
}

// Hotfix v6.75.0: reified so callers needing a typed
// array (e.g. requestPermissions Array<String>) get one,
// not an Object[] behind an unchecked cast.
internal inline fun <reified T> arrayOfDirect(
    vararg elements: T,
): Array<T> = Array(elements.sizeEntry()) { elements[it] }



internal inline fun requireDirect(value: Boolean) {
    if (!value) throw illegalArgumentEntry(
        "Failed requirement."
    )
}

internal inline fun requireDirect(
    value: Boolean,
    lazyMessage: () -> Any,
) {
    if (!value) throw illegalArgumentEntry(
        lazyMessage().toStringEntry()
    )
}

private inline fun checkDirect(value: Boolean) {
    if (!value) throw illegalStateEntry(
        "Check failed."
    )
}

private inline fun checkDirect(
    value: Boolean,
    lazyMessage: () -> Any,
) {
    if (!value) throw illegalStateEntry(
        lazyMessage().toStringEntry()
    )
}

internal inline fun repeatDirect(
    times: Int,
    action: (Int) -> Unit,
) {
    for (index in 0 until times) action(index)
}

// Same parts as split(sep), empty and trailing parts
// kept, scanned once.
internal inline fun String.splitDirect(sep: String): List<String> {
    // Perf (v8.0.0): presize from length (capped).
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    while (true) {
        val hit = indexOf(sep, start)
        if (hit < 0) break
        out.addEntry(substring(start, hit))
        start = hit + sep.lengthEntry()
    }
    out.addEntry(substring(start))
    return out
}

internal inline fun String.splitDirect(sep: Char): List<String> {
    // Perf (v8.0.0): presize from length (capped).
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    for (index in indices) {
        if (this[index] == sep) {
            out.addEntry(substring(start, index))
            start = index + 1
        }
    }
    out.addEntry(substring(start))
    return out
}

private fun String.splitCharsDirect(
    vararg seps: Char,
    maxParts: Int = SharedIntMaxValue,
): List<String> {
    // Perf (v8.3.0): presize from length
    // (capped), like lines/split in v8.0.0.
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    for (index in indices) {
        var hit = false
        for (sep in seps) {
            if (this[index] == sep) {
                hit = true
                break
            }
        }
        if (hit) {
            // Fail-safe (v10.40.0): stop at the
            // caller's part cap instead of
            // materialising every fragment of a
            // giant paste first. Under the cap
            // the parts are identical.
            if (out.sizeEntry() >= maxParts) return out
            out.addEntry(substring(start, index))
            start = index + 1
        }
    }
    if (out.sizeEntry() < maxParts) out.addEntry(substring(start))
    return out
}

// Same parts as split on runs of tag separators
// (comma variants, enumeration comma, Java whitespace);
// leading/trailing runs keep their empty part.
internal inline fun String.splitTagDirect(): List<String> {
    // Perf (v8.3.0): presize from length
    // (capped), like lines/split in v8.0.0.
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    var index = 0
    while (index < length) {
        val ch = this[index]
        val sep = ch == ',' || ch == '，' || ch == '、' ||
            ch == ' ' || ch == '\t' || ch == '\n' ||
            ch == '\u000B' || ch == '\u000C' || ch == '\r'
        if (sep) {
            out.addEntry(substring(start, index))
            while (index < length) {
                val c = this[index]
                val s = c == ',' || c == '，' || c == '、' ||
                    c == ' ' || c == '\t' || c == '\n' ||
                    c == '\u000B' || c == '\u000C' ||
                    c == '\r'
                if (!s) break
                index++
            }
            start = index
        } else {
            index++
        }
    }
    out.addEntry(substring(start))
    return out
}

// Same parts as split on runs of import separators
// (Java whitespace, comma/semicolon variants).
internal inline fun String.splitImportDirect(
    maxParts: Int = SharedIntMaxValue,
): List<String> {
    // Perf (v8.3.0): presize from length
    // (capped), like lines/split in v8.0.0.
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var start = 0
    var index = 0
    while (index < length) {
        val ch = this[index]
        val sep = ch == ',' || ch == ';' || ch == '，' ||
            ch == '；' || ch == ' ' || ch == '\t' ||
            ch == '\n' || ch == '\u000B' ||
            ch == '\u000C' || ch == '\r'
        if (sep) {
            // Fail-safe (v10.40.0): early stop at
            // the part cap, as splitCharsDirect.
            if (out.sizeEntry() >= maxParts) return out
            out.addEntry(substring(start, index))
            while (index < length) {
                val c = this[index]
                val s = c == ',' || c == ';' || c == '，' ||
                    c == '；' || c == ' ' || c == '\t' ||
                    c == '\n' || c == '\u000B' ||
                    c == '\u000C' || c == '\r'
                if (!s) break
                index++
            }
            start = index
        } else {
            index++
        }
    }
    if (out.sizeEntry() < maxParts) out.addEntry(substring(start))
    return out
}

// Same captures, in order, as finding every
// "id" <ws>* : <ws>* "<capture>" in the text; a failed
// candidate advances one character, like the regex.
internal inline fun String.importIdsDirect(
    maxParts: Int = SharedIntMaxValue,
): List<String> {
    // Perf (v8.3.0): presize from length
    // (capped), like lines/split in v8.0.0.
    val out = arrayListEntry<String>(
        minEntry(length / 8 + 2, 8192)
    )
    var from = 0
    while (true) {
        val at = indexOf("\"id\"", from)
        if (at < 0) break
        var index = at + 4
        while (index < length &&
            (this[index] == ' ' || this[index] == '\t' ||
                this[index] == '\n' ||
                this[index] == '\u000B' ||
                this[index] == '\u000C' ||
                this[index] == '\r')
        ) {
            index++
        }
        var captured: String? = null
        var end = -1
        if (index < length && this[index] == ':') {
            index++
            while (index < length &&
                (this[index] == ' ' || this[index] == '\t' ||
                    this[index] == '\n' ||
                    this[index] == '\u000B' ||
                    this[index] == '\u000C' ||
                    this[index] == '\r')
            ) {
                index++
            }
            if (index < length && this[index] == '"') {
                val close = indexOf('"', index + 1)
                if (close > index + 1) {
                    captured = substring(index + 1, close)
                    end = close + 1
                }
            }
        }
        if (captured != null) {
            // Fail-safe (v10.40.0): early stop at
            // the capture cap, as splitCharsDirect.
            if (out.sizeEntry() >= maxParts) return out
            out.addEntry(captured)
            from = end
        } else {
            from = at + 1
        }
    }
    return out
}

// Same result as replacing every [text](url) markdown
// link with its text, non-greedy like the regex.
internal inline fun String.stripMdLinksDirect(): String {
    var out: StringBuilder? = null
    var from = 0
    while (true) {
        val open = indexOf('[', from)
        if (open < 0) break
        val mid = indexOf("](", open + 1)
        if (mid < 0) break
        val close = indexOf(')', mid + 2)
        if (close < 0) break
        if (out == null) out = StringBuilder(length)
        out.appendEntry(this, from, open)
        out.appendEntry(this, open + 1, mid)
        from = close + 1
    }
    if (out == null) return this
    out.appendEntry(this, from, length)
    return out.toStringEntry()
}

// Same result as replacing a leading "- " / "* "
// bullet (dash or star plus a whitespace run) with
// the middle dot.
internal inline fun String.stripMdBulletDirect(): String {
    if (length < 2 || (this[0] != '-' && this[0] != '*')) {
        return this
    }
    var index = 1
    while (index < length &&
        (this[index] == ' ' || this[index] == '\t' ||
            this[index] == '\n' || this[index] == '\u000B' ||
            this[index] == '\u000C' || this[index] == '\r')
    ) {
        index++
    }
    if (index == 1) return this
    return "· ${substring(index)}"
}

// Same result as literal replace(old, new), scanned
// once; untouched text returns as-is.
internal inline fun String.replaceDirect(
    old: String,
    new: String,
): String {
    var out: StringBuilder? = null
    var from = 0
    while (true) {
        val hit = indexOf(old, from)
        if (hit < 0) break
        if (out == null) out = StringBuilder(length)
        out.appendEntry(this, from, hit)
        out.appendEntry(new)
        from = hit + old.lengthEntry()
    }
    if (out == null) return this
    out.appendEntry(this, from, length)
    return out.toStringEntry()
}

// Perf (v6.72.0): blank fallback, clamping and min/max
// compare directly per numeric type instead of through
// the generic stdlib helpers; same bounds, same NaN and
// illegal-range behaviour, same values.
// Hotfix v6.75.0: the v6.72.0 shape (<R> String.ifBlankDirect
// with `this as R`) let `ifBlankDirect { null }` infer
// R = Void, so every non-blank value crashed with
// "String cannot be cast to Void" and the catalog parsed
// to 0 apps on device. Same constraint as stdlib ifBlank:
// R must be a supertype of the receiver.
internal inline fun String.ifBlankDirect(
    defaultValue: () -> String,
): String {
    if (!isBlankEntry()) return this
    return defaultValue()
}

// Blank -> null, non-blank -> itself. Split from
// ifBlankDirect: Kotlin forbids the stdlib C : R bound
// combined with a CharSequence bound in user code, and
// the unbounded generic inferred R = Void for { null }.
internal fun String.ifBlankOrNullDirect(): String? {
    if (!isBlankEntry()) return this
    return null
}

internal inline fun String.trimCharsDirect(
    vararg chars: Char,
): String {
    var start = 0
    var end = length
    while (start < end) {
        var hit = false
        for (ch in chars) {
            if (this[start] == ch) { hit = true; break }
        }
        if (!hit) break
        start++
    }
    while (end > start) {
        var hit = false
        for (ch in chars) {
            if (this[end - 1] == ch) { hit = true; break }
        }
        if (!hit) break
        end--
    }
    if (start == 0 && end == length) return this
    return substring(start, end)
}

internal inline fun Int.coerceInDirect(
    min: Int, max: Int,
): Int {
    requireEntry(min <= max) { "min > max" }
    return if (this < min) min else if (this > max) max else this
}

internal inline fun Long.coerceInDirect(
    min: Long, max: Long,
): Long {
    requireEntry(min <= max) { "min > max" }
    return if (this < min) min else if (this > max) max else this
}

internal inline fun Float.coerceInDirect(
    min: Float, max: Float,
): Float {
    requireEntry(min <= max) { "min > max" }
    return if (this < min) min else if (this > max) max else this
}

internal inline fun Double.coerceInDirect(
    min: Double, max: Double,
): Double {
    requireEntry(min <= max) { "min > max" }
    return if (this < min) min else if (this > max) max else this
}

internal inline fun Int.coerceAtLeastDirect(min: Int): Int =
    if (this < min) min else this

internal inline fun Long.coerceAtLeastDirect(min: Long): Long =
    if (this < min) min else this

internal inline fun Float.coerceAtLeastDirect(min: Float): Float =
    if (this < min) min else this

internal inline fun Double.coerceAtLeastDirect(min: Double): Double =
    if (this < min) min else this

internal inline fun Int.coerceAtMostDirect(max: Int): Int =
    if (this > max) max else this

internal inline fun Long.coerceAtMostDirect(max: Long): Long =
    if (this > max) max else this

internal inline fun Float.coerceAtMostDirect(max: Float): Float =
    if (this > max) max else this

internal inline fun Double.coerceAtMostDirect(max: Double): Double =
    if (this > max) max else this

internal inline fun minDirect(a: Int, b: Int): Int =
    if (a <= b) a else b

internal inline fun maxDirect(a: Int, b: Int): Int =
    if (a >= b) a else b

internal inline fun minDirect(a: Long, b: Long): Long =
    if (a <= b) a else b

internal inline fun maxDirect(a: Long, b: Long): Long =
    if (a >= b) a else b

internal inline fun minDirect(a: Float, b: Float): Float =
    Math.min(a, b)

internal inline fun maxDirect(a: Float, b: Float): Float =
    Math.max(a, b)

internal inline fun minDirect(a: Double, b: Double): Double =
    Math.min(a, b)

internal inline fun maxDirect(a: Double, b: Double): Double =
    Math.max(a, b)

internal inline fun minDirect(a: Int, b: Int, c: Int): Int =
    minDirect(minDirect(a, b), c)

internal inline fun maxDirect(a: Int, b: Int, c: Int): Int =
    maxDirect(maxDirect(a, b), c)

@Immutable
data class HistoryEntry(
    val version: String,
    val publishedAt: String?,
    val notes: String,
    val apkSize: Long
)

/** One app entry in catalog.json, as produced by tools/crawl.py. */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class CatalogApp(
    val id: String,
    val name: String,
    val author: String,
    val category: String,
    val description: String,
    val packageName: String,
    val license: String,
    val iconUrl: String?,
    val sourceType: String, // github / fdroid / tor
    val sourceRepo: String?,
    val sourceUrl: String?,
    val version: String,
    val versionName: String,
    val versionCode: Long?,
    val publishedAt: String?,
    val releaseNotes: String,
    val apkName: String,
    val apkSize: Long,
    val downloadUrl: String,
    val digest: String?, // "sha256:..." when the source provides it
    val origin: String = "curated", // curated / auto (discovery crawler)
    val licenseName: String = license, // full name, not just SPDX id
    val intro: String = description, // one-line card intro
    val downloadPolicy: String = "in-store", // in-store / external
    val stars: Long? = null, // GitHub stars; null for F-Droid-only
    val forks: Long? = null,
    val screenshots: List<String> = emptyListEntry(),
    val history: List<HistoryEntry> = emptyListEntry(),
    // Permissions the catalog knows about, short names without the
    // "android.permission." prefix (same shape as InstalledInfo).
    // Empty when the crawler has not collected them for this app;
    // that means "unknown", never "asks for nothing".
    val permissions: List<String> = emptyListEntry(),
    // Crawler quality score; -1 = not scored yet (old catalogs).
    val quality: Int = -1,
    // Editorial pick for the home featured row. Default false:
    // old catalogs without the field simply feature nothing.
    val featured: Boolean = false,
    // Source looks abandoned / long unmaintained per the crawler.
    // Default false (unknown is not stale); UI may badge or demote,
    // never hide solely on this flag.
    // Appended last so existing positional construction keeps compiling.
    val stale: Boolean = false,
    // Crawler health score (v1.8.0): 100 = no provable fault,
    // lower = dead/missing links etc. -1 = not scored yet.
    val healthScore: Int = -1,
    val healthFlags: List<String> = emptyListEntry(),
) {
    // Crash hardening (v8.1.0): catalog ids are not
    // unique (auto-android x3, same category), but
    // id+packageName is; lazy lists must key on this,
    // never on bare id, or Compose throws duplicate
    // key when same-id apps share one list.
    // Perf (v8.6.0): stored, not a getter; the key
    // lambdas of 30+ lazy lists read this per row
    // per recomposition and used to re-concatenate
    // (and rehash) a fresh String every time.
    val listKey: String = id + "|$packageName"
    // Perf (v8.9.0): stored, not getters; the home
    // pass reads isExternal for all 2919 apps and
    // every row/badge re-ran the string compare /
    // when on each recomposition. Same values;
    // body properties, copy() recomputes them.
    val isExternal =
        downloadPolicy == "external"
    val isFeatured get() = featured
    val isStale get() = stale
    val sourceLabel: String = when (sourceType) {
        "github" -> "GitHub"
        "fdroid" -> "F-Droid"
        "izzyondroid" -> "IzzyOnDroid"
        "tor" -> "Tor 官方"
        else -> sourceType
    }
}

@Immutable
data class Catalog(
    val generatedAt: String,
    val apps: List<CatalogApp>,
    // Changelog embedded by the crawler (added/removed/updated ids
    // since the previous catalog); null on catalogs without one.
    // Appended last so existing construction keeps compiling.
    val changelog: CatalogChangelog? = null,
    // Bundled fallback only (struct6, v10.270.0):
    // per-app history kept to the newest 3 entries
    // so the full catalog fits the offline budget.
    // 0 = complete history (online catalog).
    val historyDepth: Int = 0
)

object CatalogParser {
    /**
     * Tolerant boolean: true/false, "true"/"yes"/"1", or 1/0 under
     * [key] (or its is-prefixed alias); absent/null/odd = [fallback].
     * [alias] is passed in prebuilt: this runs per app on the
     * startup path, so no list/string building per call.
     */
    private inline fun optFlag(
        a: JSONObject,
        key: String,
        alias: String,
        fallback: Boolean,
    ): Boolean {
        var k = key
        repeatEntry(2) {
            if (a.hasEntry(k) && !a.isNullEntry(k)) {
                return when (val v = a.optEntry(k)) {
                    is Boolean -> v
                    is Number -> v.toIntEntry() != 0
                    is String -> when (v.trimEntry().lowercaseRootEntry()) {
                        "true", "yes", "1" -> true
                        "false", "no", "0", "" -> false
                        else -> fallback
                    }
                    else -> fallback
                }
            }
            k = alias
        }
        return fallback
    }

    // Slim (v10.67.0): the bundled fallback stores
    // the four repeated URL prefixes (f-droid repo /
    // packages, raw.githubusercontent, github) as
    // ~/f/ ~/p/ ~/r/ ~/g/ markers. Expansion runs
    // before caps and the https/host checks, so the
    // final URL is byte-identical and every guard
    // sees the real host. Full URLs (the online
    // catalog) pass through unchanged.
    // Slim (v10.81.0): fallback apk digest stored as
    // "sha256:" + base64 of the 32 bytes; decode back
    // to exact hex before lowercase normalization
    // (base64 is case-sensitive). Anything not
    // exactly that shape passes through unchanged
    // for the usual normalization/verification.
    private inline fun decodeSlimDigest(value: String): String {
        if (!value.startsWithEntry("sha256:") ||
            value.lengthEntry() != 51
        ) {
            return value
        }
        val body = value.substringEntry(7)
        // 44-char base64 of 32 bytes ends with one pad.
        if (!body.endsWithEntry('=') ||
            body.endsWithEntry("==")
        ) {
            return value
        }
        val bytes = byteArrayEntry(32)
        var acc = 0
        var accBits = 0
        var out = 0
        for (i in 0 until 43) {
            val ch = body[i]
            val digit = when (ch) {
                in 'A'..'Z' -> ch - 'A'
                in 'a'..'z' -> ch - 'a' + 26
                in '0'..'9' -> ch - '0' + 52
                '+' -> 62
                '/' -> 63
                else -> return value
            }
            acc = (acc shl 6) or digit
            accBits += 6
            if (accBits >= 8) {
                accBits -= 8
                if (out >= 32) return value
                bytes[out++] = (acc shr accBits).toByteEntry()
            }
        }
        if (out != 32) return value
        // Canonical form: leftover bits must be zero.
        if (accBits > 0 &&
            (acc and ((1 shl accBits) - 1)) != 0
        ) {
            return value
        }
        return "sha256:${bytes.hexStringEntry()}"
    }

    private inline fun expandUrl(value: String): String = when {
        value.startsWithEntry("~/f/") ->
            "https://f-droid.org/repo/${value.substringEntry(4)}"
        value.startsWithEntry("~/p/") ->
            "https://f-droid.org/packages/${value.substringEntry(4)}"
        value.startsWithEntry("~/r/") ->
            "https://raw.githubusercontent.com/" +
                value.substringEntry(4)
        value.startsWithEntry("~/g/") ->
            "https://github.com/${value.substringEntry(4)}"
        else -> value
    }

    // Slim (v10.79.0): sixth-slim helpers. A token
    // is one path segment of plain URL-safe chars;
    // a repo is exactly owner/name. Anything else
    // expands to blank, never a guessed host/path.
    private inline fun isSafeToken(value: String): Boolean {
        if (value.isEmptyEntry() ||
            value.containsEntry("..")
        ) {
            return false
        }
        for (ch in value) {
            if (!(ch in 'a'..'z' || ch in 'A'..'Z' ||
                    ch in '0'..'9' || ch == '.' ||
                    ch == '_' || ch == '~' ||
                    ch == '+' || ch == '-')
            ) {
                return false
            }
        }
        return true
    }

    private inline fun isSafeRepo(value: String?): Boolean {
        if (value == null) return false
        val slash = value.indexOfEntry('/')
        if (slash <= 0 || slash != value.lastIndexOfEntry('/')) {
            return false
        }
        return isSafeToken(value.substringEntry(0, slash)) &&
            isSafeToken(value.substringEntry(slash + 1))
    }

    private inline fun isSafePackageName(value: String): Boolean {
        if (value.isEmptyEntry() ||
            value.containsEntry("..")
        ) {
            return false
        }
        for (ch in value) {
            if (!(ch in 'a'..'z' || ch in 'A'..'Z' ||
                    ch in '0'..'9' || ch == '.' ||
                    ch == '_' || ch == '-')
            ) {
                return false
            }
        }
        return true
    }

    // Slim (v10.79.0): dates stored as epoch seconds
    // format back to the exact ISO string (civil
    // from days, UTC); out-of-range reads as blank.
    private inline fun epochIso(value: Any?): String? {
        val sec = (value as? Number)?.toLongEntry() ?: return null
        if (sec < 0L || sec > 4102444799L) return null
        val days = sec / 86400L
        val rem = sec % 86400L
        val z = days + 719468L
        val era = z / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L -
            doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val day = doy - (153L * mp + 2L) / 5L + 1L
        val month = if (mp < 10L) mp + 3L else mp - 9L
        val year = if (month <= 2L) y + 1L else y
        return year.toStringEntry().padStartEntry(4, '0') + "-" +
            month.toStringEntry().padStartEntry(2, '0') + "-" +
            day.toStringEntry().padStartEntry(2, '0') + "T" +
            (rem / 3600L).toStringEntry().padStartEntry(2, '0') +
            ":" +
            ((rem % 3600L) / 60L).toStringEntry()
                .padStartEntry(2, '0') + ":" +
            (rem % 60L).toStringEntry().padStartEntry(2, '0') +
            "Z"
    }

    // Slim (v10.70.0): package-relative markers in the
    // bundled fallback. ~/i/ = this entry's F-Droid icon,
    // ~/s/ = its F-Droid package page, ~/t/<file> = one
    // F-Droid phone screenshot. Expansion rebuilds the
    // exact https URL from the entry's own packageName
    // before caps and the https/host checks, so guards
    // see the real host. A packageName outside
    // [A-Za-z0-9._-] (or containing ".."), or a shot file
    // containing "/" or "..", expands to blank: never a
    // guessed host or path. Full URLs and the v10.67.0
    // prefix markers pass through expandUrl unchanged.
    private fun expandPkgUrl(
        value: String,
        packageName: String,
        sourceRepo: String? = null,
    ): String {
        // Slim (v10.79.0): "@" = this entry's GitHub
        // repo page, "@<tag>" = its release page,
        // "@/<rest>" = a raw file in its repo (icon).
        // Rebuilt only from a safe owner/name repo;
        // expansion runs before caps/host checks.
        if (value.startsWithEntry('@')) {
            if (!isSafeRepo(sourceRepo)) return ""
            return when {
                value == "@" ->
                    expandUrl("~/g/$sourceRepo")
                value.startsWithEntry("@/") -> {
                    val rest = value.substringEntry(2)
                    if (rest.isEmptyEntry() ||
                        rest.containsEntry("..") ||
                        rest.containsEntry(' ') ||
                        rest.containsEntry('?') ||
                        rest.containsEntry('#')
                    ) {
                        ""
                    } else {
                        expandUrl(
                            "~/r/$sourceRepo" + "/$rest"
                        )
                    }
                }
                else -> {
                    val tag = value.substringEntry(1)
                    if (!isSafeToken(tag)) {
                        ""
                    } else {
                        expandUrl(
                            "~/g/$sourceRepo" +
                                "/releases/tag/$tag"
                        )
                    }
                }
            }
        }
        val isMarker = value == "~/i/" || value == "~/s/" ||
            value.startsWithEntry("~/t/")
        if (!isMarker) return expandUrl(value)
        if (!isSafePackageName(packageName)) return ""
        return when {
            value == "~/i/" ->
                "https://f-droid.org/repo/$packageName" +
                    "/en-US/icon.png"
            value == "~/s/" ->
                "https://f-droid.org/packages/" +
                    packageName + "/"
            else -> {
                val file = value.substringEntry(4)
                if (file.isEmptyEntry() ||
                    file.containsEntry('/') ||
                    file.containsEntry("..")
                ) {
                    ""
                } else {
                    "https://f-droid.org/repo/" +
                        packageName +
                        "/en-US/phoneScreenshots/$file"
                }
            }
        }
    }

    private inline fun optLongOrNull(
        a: JSONObject,
        key: String,
        max: Long,
    ): Long? =
        // Only real numbers count; "abc"/true/objects in auto
        // entries must read as unknown, not 0 (v2.7.0).
        // Negatives too (v8.8.0): versionCode/stars/forks
        // are never negative, so -1 is a glitch, not data.
        // Clamp (v9.6.0): absurd magnitudes (near
        // Long.MAX) from a hostile mirror must not
        // poison sorting/display; real maxima are
        // versionCode 2.03B, stars 104918, forks 11035.
        (a.optEntry(key) as? Number)?.toLongEntry()
            ?.takeIfEntry { it >= 0L }
            ?.coerceAtMostEntry(max)

    /**
     * Parse one catalog document. This is the startup hot path
     * (bundled fallback / disk cache, before first frame shows
     * apps), so it stays single-pass with no intermediate
     * map/filter lists, reads each key once, and interns the
     * small-vocabulary fields (category/author/license/source/
     * origin/policy repeat across apps) so a growing catalog
     * does not keep one String object per app per field.
     * Semantics are unchanged from the tolerant original:
     * missing/blank fields fall back exactly as before.
     */
    /**
     * Cap one catalog text field (v9.0.0): a hostile
     * or broken mirror must not park megabyte strings
     * per app in memory and in the detail layout.
     * Caps sit far above every real entry (name/
     * author <= 50, description <= 200, intro <= 80,
     * notes <= 1498 in the 2919 catalog), so real
     * text is byte-identical. Never splits a
     * surrogate pair at the cut.
     */
    private inline fun capText(value: String, max: Int): String =
        if (value.isEmptyEntry()) {
            // Slim (v10.42.0): one shared empty
            // string instead of a fresh parsed ""
            // per empty field per app (2580 empty
            // release notes alone). Same value.
            ""
        } else if (value.lengthEntry() <= max) {
            value
        } else if (value[max - 1].isHighSurrogateEntry()) {
            value.substringEntry(0, max - 1)
        } else {
            value.substringEntry(0, max)
        }

    // OOM fix (v10.555.0): a 7574-app catalog parsed as one
    // JSONObject tree on top of the raw text and the catalog
    // already on screen blew a 256MB heap during refresh.
    // Large catalogs now parse in batches of 400 apps: each
    // batch reuses the whole-document parser below on a
    // synthetic document (same header/dicts/suffix, 400 app
    // objects), so only one batch tree is alive at a time.
    // Small catalogs and shapes whose header alone is huge
    // (the old diagnostic-laden catalog.json) parse as before.
    fun parse(text: String): Catalog {
        if (text.length < 4_000_000) return parseWhole(text)
        val keyAt = text.indexOf("\"apps\"")
        if (keyAt < 0) return parseWhole(text)
        val arrAt = text.indexOf('[', keyAt)
        if (arrAt < 0) return parseWhole(text)
        // Split the apps array into element ranges with a
        // string-aware brace scanner (no tree built).
        val starts = ArrayList<Int>()
        val ends = ArrayList<Int>()
        var i = arrAt + 1
        var arrEnd = -1
        while (i < text.length) {
            val c = text[i]
            if (c == ']') { arrEnd = i; break }
            if (c == '{') {
                val start = i
                var depth = 0
                var inStr = false
                var esc = false
                while (i < text.length) {
                    val ch = text[i]
                    if (inStr) {
                        if (esc) esc = false
                        else if (ch == '\\') esc = true
                        else if (ch == '"') inStr = false
                    } else if (ch == '"') inStr = true
                    else if (ch == '{' || ch == '[') depth++
                    else if (ch == '}' || ch == ']') {
                        depth--
                        if (depth == 0) { i++; break }
                    }
                    i++
                }
                starts.add(start); ends.add(i)
            } else {
                i++
            }
        }
        if (arrEnd < 0 || starts.size <= 400) return parseWhole(text)
        val prefix = text.substring(0, arrAt + 1)
        val suffix = text.substring(arrEnd)
        if (prefix.length + suffix.length > 2_000_000) {
            return parseWhole(text)
        }
        val apps = ArrayList<CatalogApp>(starts.size)
        val seenIds = HashSet<String>(starts.size * 2)
        var head: Catalog? = null
        var batchStart = 0
        while (batchStart < starts.size) {
            val batchEnd = minOf(batchStart + 400, starts.size)
            val doc = StringBuilder(
                prefix.length + suffix.length +
                    (ends[batchEnd - 1] - starts[batchStart]) + 8
            )
            doc.append(prefix)
            for (j in batchStart until batchEnd) {
                if (j > batchStart) doc.append(',')
                doc.append(text, starts[j], ends[j])
            }
            doc.append(suffix)
            val part = parseWhole(doc.toString())
            if (head == null) head = part
            for (app in part.apps) {
                if (seenIds.add(app.id)) {
                    apps.add(app)
                } else {
                    var suffixN = 2
                    var newId = app.id + "-" + suffixN
                    while (!seenIds.add(newId)) {
                        suffixN++
                        newId = app.id + "-" + suffixN
                    }
                    apps.add(app.copy(id = newId))
                }
            }
            batchStart = batchEnd
        }
        val first = head ?: return parseWhole(text)
        return Catalog(
            generatedAt = first.generatedAt,
            apps = apps,
            changelog = first.changelog,
            historyDepth = first.historyDepth,
        )
    }

    private fun parseWhole(text: String): Catalog {
        val root = jsonObjectEntry(text)
        val arr = root.optJSONArrayEntry("apps")
            ?: throw org.json.JSONException("catalog has no apps array")
        // Cap (v9.6.0): a hostile mirror with a
        // million-entry apps array overflowed
        // arr.length() * 2 below into a negative
        // HashSet capacity (startup crash) and
        // pre-sized a giant list. Scan and presize
        // clamp at 60000; the real catalog is 2919
        // and grows by at most 260 per crawl.
        val scanCount = minEntry(arr.lengthEntry(), 60000)
        val apps = arrayListEntry<CatalogApp>(scanCount)
        // Perf (v6.84.0/v6.99.0): presized for the
        // grown catalog; distinct interned keys
        // (authors, licenses, permission names...)
        // already ~4665 at 2690 apps, so the old
        // 256 table rehashed repeatedly on the
        // startup parse path. Values unchanged.
        val interned = hashMapEntry<String, String>(8192)
        fun intern(value: String): String =
            if (value.isEmptyEntry()) {
                ""
            } else {
                interned.getOrPutEntry(value) { value }
            }
        // Slim (v10.67.0): bundled fallback stores the
        // 80 most common permission names once in a
        // top-level permDict and entries as indices.
        // Absent online (entries stay plain strings);
        // capped like every other catalog input.
        // Slim (v10.70.0): same for the low-cardinality
        // category / license / licenseName fields
        // (catDict / licenseDict / licenseNameDict).
        fun dictList(name: String): List<String> =
            root.optJSONArrayEntry(name)?.letEntry { dict ->
                val out = arrayListEntry<String>(
                    minEntry(dict.lengthEntry(), 512)
                )
                for (j in 0 until minEntry(dict.lengthEntry(), 512)) {
                    out.addEntry(capText(dict.optStringEntry(j), 200))
                }
                out
            } ?: emptyListEntry()
        val permDict = dictList("permDict")
        val catDict = dictList("catDict")
        val licenseDict =
            dictList("licenseDict")
        val licenseNameDict =
            dictList("licenseNameDict")
        // Slim (v10.73.0): fourth slim. Common authors
        // join the dictionaries, and one top-level
        // defaults object carries the values most
        // entries share (healthScore 100, origin auto,
        // source fdroid) so entries drop them. Absent
        // online: missing keeps its old meaning
        // (curated / blank source / health -1), and an
        // explicit per-entry value (origin 0, source
        // "", healthScore -1) always wins over the
        // default. Defaults are capped/clamped like
        // every other catalog input.
        val authorDict =
            dictList("authorDict")
        // Slim (v10.81.0): repeated icon addresses
        // join the dictionaries; unique ones stay
        // plain strings in the entry.
        val iconDict =
            dictList("iconDict")
        val defaults = root.optJSONObjectEntry("defaults")
        val healthDefault =
            if (defaults != null &&
                defaults.hasEntry("healthScore") &&
                !defaults.isNullEntry("healthScore")
            ) {
                defaults.optIntEntry("healthScore", -1)
                    .coerceInEntry(-1, 100)
            } else {
                -1
            }
        val originDefault: Any? =
            defaults?.optEntry("origin")
        val sourceDefault = capText(
            (defaults?.optStringEntry("source") ?: "")
                .trimEntry(),
            64
        )
        // Index into a dict, plain string, or blank.
        // Out-of-range reads blank so the existing
        // fallbacks (unknown category, licenseName ->
        // license) apply; never a guessed value.
        fun dictValue(
            a: JSONObject,
            key: String,
            dict: List<String>,
        ): String = when (val v = a.optEntry(key)) {
            is Number -> {
                val index = v.toIntEntry()
                if (index in dict.indicesEntry()) dict[index] else ""
            }
            is String -> v
            else -> ""
        }
        // Slim (v10.111.0): ninth slim, bundled
        // fallback only (top-level slim9
        // marker). Text boilerplate tokens,
        // repo-relative screenshots and the
        // author-equals-repo-owner drop expand
        // back to the exact seven-round shape
        // at the top of the entry loop, so
        // every cap/host check below runs on
        // the real values. Online catalogs and
        // older slim shapes carry no marker
        // and read exactly as before.
        val slim9 = root.optInt("slim9", 0) == 1
        // Slim (v10.114.0): tenth slim, bundled
        // fallback only (top-level slim10
        // marker). Frequent text phrases are
        // short section-sign tokens; they
        // expand first, then the slim9 tokens,
        // back to the exact text before every
        // cap/host check below. No marker,
        // no expansion: online and older
        // shapes read exactly as before.
        val slim10 = root.optInt("slim10", 0) == 1
        // Slim (v10.115.0, restored v10.116.0):
        // eleventh slim, bundled fallback only
        // (top-level slim11 marker). Frequent
        // text phrases are short pilcrow
        // tokens; they expand before the
        // slim10 and slim9 tokens, back to the
        // exact text before every cap/host
        // check below. No marker, no
        // expansion: online and older shapes
        // read exactly as before.
        val slim11 = root.optInt("slim11", 0) == 1
        // Slim (v10.116.0): twelfth slim, bundled
        // fallback only (top-level slim12
        // marker). Frequent text phrases are
        // short currency-sign tokens; they
        // expand first, then the slim11, slim10
        // and slim9 tokens, back to the exact
        // text before every cap/host check
        // below. No marker, no expansion:
        // online and older shapes read exactly
        // as before.
        val slim12 = root.optInt("slim12", 0) == 1
        // Slim (v10.120.0): thirteenth slim, bundled
        // fallback only (top-level slim13
        // marker). Frequent text phrases are
        // short yen-sign tokens; they
        // expand first, then the slim12, slim11,
        // slim10 and slim9 tokens, back to the
        // exact text before every cap/host
        // check below. No marker, no
        // expansion: online and older shapes
        // read exactly as before.
        val slim13 = root.optInt("slim13", 0) == 1
        // Slim (v10.122.0): fourteenth slim, bundled
        // fallback only (top-level slim14
        // marker). Frequent text phrases are
        // short pound-sign tokens; they
        // expand first, then the slim13, slim12,
        // slim11, slim10 and slim9 tokens, back
        // to the exact text before every
        // cap/host check below. No marker, no
        // expansion: online and older shapes
        // read exactly as before.
        val slim14 = root.optInt("slim14", 0) == 1
        // Slim (v10.123.0): fifteenth slim, bundled
        // fallback only (top-level slim15
        // marker). Frequent text phrases are
        // short euro-sign tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim15 = root.optInt("slim15", 0) == 1
        // Slim (v10.125.0): sixteenth slim, bundled
        // fallback only (top-level slim16
        // marker). Frequent text phrases are
        // short cent-sign tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim16 = root.optInt("slim16", 0) == 1
        // Slim (v10.126.0): seventeenth slim, bundled
        // fallback only (top-level slim17
        // marker). Frequent text phrases are
        // short feminine-ordinal tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim17 = root.optInt("slim17", 0) == 1
        // Slim (v10.127.0): eighteenth slim, bundled
        // fallback only (top-level slim18
        // marker). Frequent text phrases are
        // short masculine-ordinal tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim18 = root.optInt("slim18", 0) == 1
        // Slim (v10.128.0): nineteenth slim, bundled
        // fallback only (top-level slim19
        // marker). Frequent text phrases are
        // short dagger tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim19 = root.optInt("slim19", 0) == 1
        // Slim (v10.129.0): twentieth slim, bundled
        // fallback only (top-level slim20
        // marker). Frequent text phrases are
        // short double-dagger tokens; they
        // expand first, then the earlier
        // slim tokens, back to the exact text
        // before every cap/host check below.
        // No marker, no expansion: online and
        // older shapes read exactly as before.
        val slim20 = root.optInt("slim20", 0) == 1
        // Slim (v10.130.0): twenty-first slim, bundled
        // fallback only (top-level slim21
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim21 = root.optInt("slim21", 0) == 1
        // Slim (v10.131.0): twenty-second slim, bundled
        // fallback only (top-level slim22
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim22 = root.optInt("slim22", 0) == 1
        // Slim (v10.132.0): twenty-third slim, bundled
        // fallback only (top-level slim23
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim23 = root.optInt("slim23", 0) == 1
        // Slim (v10.133.0): twenty-fourth slim, bundled
        // fallback only (top-level slim24
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim24 = root.optInt("slim24", 0) == 1
        // Slim (v10.134.0): twenty-fifth slim, bundled
        // fallback only (top-level slim25
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim25 = root.optInt("slim25", 0) == 1
        // Slim (v10.135.0): twenty-sixth slim, bundled
        // fallback only (top-level slim26
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim26 = root.optInt("slim26", 0) == 1
        // Slim (v10.136.0): twenty-seventh slim, bundled
        // fallback only (top-level slim27
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim27 = root.optInt("slim27", 0) == 1
        // Slim (v10.137.0): twenty-eighth slim, bundled
        // fallback only (top-level slim28
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim28 = root.optInt("slim28", 0) == 1
        // Slim (v10.138.0): twenty-ninth slim, bundled
        // fallback only (top-level slim29
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim29 = root.optInt("slim29", 0) == 1
        // Slim (v10.139.0): thirtieth slim, bundled
        // fallback only (top-level slim30
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim30 = root.optInt("slim30", 0) == 1
        // Slim (v10.140.0): thirty-first slim, bundled
        // fallback only (top-level slim31
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim31 = root.optInt("slim31", 0) == 1
        // Slim (v10.141.0): thirty-second slim, bundled
        // fallback only (top-level slim32
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim32 = root.optInt("slim32", 0) == 1
        // Slim (v10.142.0): thirty-third slim, bundled
        // fallback only (top-level slim33
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim33 = root.optInt("slim33", 0) == 1
        // Slim (v10.143.0): thirty-fourth slim, bundled
        // fallback only (top-level slim34
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim34 = root.optInt("slim34", 0) == 1
        // Slim (v10.144.0): thirty-fifth slim, bundled
        // fallback only (top-level slim35
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim35 = root.optInt("slim35", 0) == 1
        // Slim (v10.145.0): thirty-sixth slim, bundled
        // fallback only (top-level slim36
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim36 = root.optInt("slim36", 0) == 1
        // Slim (v10.146.0): thirty-seventh slim, bundled
        // fallback only (top-level slim37
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim37 = root.optInt("slim37", 0) == 1
        // Slim (v10.147.0): thirty-eighth slim, bundled
        // fallback only (top-level slim38
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim38 = root.optInt("slim38", 0) == 1
        // Slim (v10.148.0): thirty-ninth slim, bundled
        // fallback only (top-level slim39
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim39 = root.optInt("slim39", 0) == 1
        // Slim (v10.149.0): fortieth slim, bundled
        // fallback only (top-level slim40
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim40 = root.optInt("slim40", 0) == 1
        // Slim (v10.150.0): forty-first slim, bundled
        // fallback only (top-level slim41
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim41 = root.optInt("slim41", 0) == 1
        // Slim (v10.151.0): forty-second slim, bundled
        // fallback only (top-level slim42
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim42 = root.optInt("slim42", 0) == 1
        // Slim (v10.152.0): forty-third slim, bundled
        // fallback only (top-level slim43
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim43 = root.optInt("slim43", 0) == 1
        // Slim (v10.153.0): forty-fourth slim, bundled
        // fallback only (top-level slim44
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim44 = root.optInt("slim44", 0) == 1
        // Slim (v10.154.0): forty-fifth slim, bundled
        // fallback only (top-level slim45
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim45 = root.optInt("slim45", 0) == 1
        // Slim (v10.155.0): forty-sixth slim, bundled
        // fallback only (top-level slim46
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim46 = root.optInt("slim46", 0) == 1
        // Slim (v10.156.0): forty-seventh slim, bundled
        // fallback only (top-level slim47
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim47 = root.optInt("slim47", 0) == 1
        // Slim (v10.157.0): forty-eighth slim, bundled
        // fallback only (top-level slim48
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim48 = root.optInt("slim48", 0) == 1
        // Slim (v10.158.0): forty-ninth slim, bundled
        // fallback only (top-level slim49
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim49 = root.optInt("slim49", 0) == 1
        // Slim (v10.159.0): fiftieth slim, bundled
        // fallback only (top-level slim50
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim50 = root.optInt("slim50", 0) == 1
        // Slim (v10.160.0): fifty-first slim, bundled
        // fallback only (top-level slim51
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim51 = root.optInt("slim51", 0) == 1
        // Slim (v10.161.0): fifty-second slim, bundled
        // fallback only (top-level slim52
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim52 = root.optInt("slim52", 0) == 1
        // Slim (v10.162.0): fifty-third slim, bundled
        // fallback only (top-level slim53
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim53 = root.optInt("slim53", 0) == 1
        // Slim (v10.163.0): fifty-fourth slim, bundled
        // fallback only (top-level slim54
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim54 = root.optInt("slim54", 0) == 1
        // Slim (v10.164.0): fifty-fifth slim, bundled
        // fallback only (top-level slim55
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim55 = root.optInt("slim55", 0) == 1
        // Slim (v10.165.0): fifty-sixth slim, bundled
        // fallback only (top-level slim56
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim56 = root.optInt("slim56", 0) == 1
        // Slim (v10.166.0): fifty-seventh slim, bundled
        // fallback only (top-level slim57
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim57 = root.optInt("slim57", 0) == 1
        // Slim (v10.167.0): fifty-eighth slim, bundled
        // fallback only (top-level slim58
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim58 = root.optInt("slim58", 0) == 1
        // Slim (v10.168.0): fifty-ninth slim, bundled
        // fallback only (top-level slim59
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim59 = root.optInt("slim59", 0) == 1
        // Slim (v10.169.0): sixtieth slim, bundled
        // fallback only (top-level slim60
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim60 = root.optInt("slim60", 0) == 1
        // Slim (v10.170.0): sixty-first slim, bundled
        // fallback only (top-level slim61
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim61 = root.optInt("slim61", 0) == 1
        // Slim (v10.171.0): sixty-second slim, bundled
        // fallback only (top-level slim62
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim62 = root.optInt("slim62", 0) == 1
        // Slim (v10.172.0): sixty-third slim, bundled
        // fallback only (top-level slim63
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim63 = root.optInt("slim63", 0) == 1
        // Slim (v10.173.0): sixty-fourth slim, bundled
        // fallback only (top-level slim64
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim64 = root.optInt("slim64", 0) == 1
        // Slim (v10.174.0): sixty-fifth slim, bundled
        // fallback only (top-level slim65
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim65 = root.optInt("slim65", 0) == 1
        // Slim (v10.175.0): sixty-sixth slim, bundled
        // fallback only (top-level slim66
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim66 = root.optInt("slim66", 0) == 1
        // Slim (v10.176.0): sixty-seventh slim, bundled
        // fallback only (top-level slim67
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim67 = root.optInt("slim67", 0) == 1
        // Slim (v10.177.0): sixty-eighth slim, bundled
        // fallback only (top-level slim68
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim68 = root.optInt("slim68", 0) == 1
        // Slim (v10.178.0): sixty-ninth slim, bundled
        // fallback only (top-level slim69
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim69 = root.optInt("slim69", 0) == 1
        // Slim (v10.180.0): seventieth slim, bundled
        // fallback only (top-level slim70
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim70 = root.optInt("slim70", 0) == 1
        // Slim (v10.181.0): seventy-first slim, bundled
        // fallback only (top-level slim71
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim71 = root.optInt("slim71", 0) == 1
        // Slim (v10.187.0): seventy-second slim, bundled
        // fallback only (top-level slim72
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim72 = root.optInt("slim72", 0) == 1
        // Slim (v10.188.0): seventy-third slim, bundled
        // fallback only (top-level slim73
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim73 = root.optInt("slim73", 0) == 1
        // Slim (v10.189.0): seventy-fourth slim, bundled
        // fallback only (top-level slim74
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim74 = root.optInt("slim74", 0) == 1
        // Slim (v10.190.0): seventy-fifth slim, bundled
        // fallback only (top-level slim75
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim75 = root.optInt("slim75", 0) == 1
        // Slim (v10.192.0): seventy-sixth slim, bundled
        // fallback only (top-level slim76
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim76 = root.optInt("slim76", 0) == 1
        // Slim (v10.193.0): seventy-seventh slim, bundled
        // fallback only (top-level slim77
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim77 = root.optInt("slim77", 0) == 1
        // Slim (v10.194.0): seventy-eighth slim, bundled
        // fallback only (top-level slim78
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim78 = root.optInt("slim78", 0) == 1
        // Slim (v10.195.0): seventy-ninth slim, bundled
        // fallback only (top-level slim79
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim79 = root.optInt("slim79", 0) == 1
        // Slim (v10.196.0): eightieth slim, bundled
        // fallback only (top-level slim80
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim80 = root.optInt("slim80", 0) == 1
        // Slim (v10.197.0): eighty-first slim, bundled
        // fallback only (top-level slim81
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim81 = root.optInt("slim81", 0) == 1
        // Slim (v10.198.0): eighty-second slim, bundled
        // fallback only (top-level slim82
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim82 = root.optInt("slim82", 0) == 1
        // Slim (v10.199.0): eighty-third slim, bundled
        // fallback only (top-level slim83
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim83 = root.optInt("slim83", 0) == 1
        // Slim (v10.200.0): eighty-fourth slim, bundled
        // fallback only (top-level slim84
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim84 = root.optInt("slim84", 0) == 1
        // Slim (v10.201.0): eighty-fifth slim, bundled
        // fallback only (top-level slim85
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim85 = root.optInt("slim85", 0) == 1
        // Slim (v10.202.0): eighty-sixth slim, bundled
        // fallback only (top-level slim86
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim86 = root.optInt("slim86", 0) == 1
        // Slim (v10.203.0): eighty-seventh slim, bundled
        // fallback only (top-level slim87
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim87 = root.optInt("slim87", 0) == 1
        // Slim (v10.204.0): eighty-eighth slim, bundled
        // fallback only (top-level slim88
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim88 = root.optInt("slim88", 0) == 1
        // Slim (v10.205.0): eighty-ninth slim, bundled
        // fallback only (top-level slim89
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim89 = root.optInt("slim89", 0) == 1
        // Slim (v10.206.0): ninetieth slim, bundled
        // fallback only (top-level slim90
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim90 = root.optInt("slim90", 0) == 1
        // Slim (v10.207.0): ninety-first slim, bundled
        // fallback only (top-level slim91
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim91 = root.optInt("slim91", 0) == 1
        // Slim (v10.208.0): ninety-second slim, bundled
        // fallback only (top-level slim92
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim92 = root.optInt("slim92", 0) == 1
        // Slim (v10.209.0): ninety-third slim, bundled
        // fallback only (top-level slim93
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim93 = root.optInt("slim93", 0) == 1
        // Slim (v10.210.0): ninety-fourth slim, bundled
        // fallback only (top-level slim94
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim94 = root.optInt("slim94", 0) == 1
        // Slim (v10.211.0): ninety-fifth slim, bundled
        // fallback only (top-level slim95
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim95 = root.optInt("slim95", 0) == 1
        // Slim (v10.212.0): ninety-sixth slim, bundled
        // fallback only (top-level slim96
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim96 = root.optInt("slim96", 0) == 1
        // Slim (v10.213.0): ninety-seventh slim, bundled
        // fallback only (top-level slim97
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim97 = root.optInt("slim97", 0) == 1
        // Slim (v10.214.0): ninety-eighth slim, bundled
        // fallback only (top-level slim98
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim98 = root.optInt("slim98", 0) == 1
        // Slim (v10.215.0): ninety-ninth slim, bundled
        // fallback only (top-level slim99
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim99 = root.optInt("slim99", 0) == 1
        // Slim (v10.216.0): hundredth slim, bundled
        // fallback only (top-level slim100
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim100 = root.optInt("slim100", 0) == 1
        // Slim (v10.217.0): hundred-first slim, bundled
        // fallback only (top-level slim101
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim101 = root.optInt("slim101", 0) == 1
        // Slim (v10.218.0): hundred-second slim, bundled
        // fallback only (top-level slim102
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim102 = root.optInt("slim102", 0) == 1
        // Slim (v10.219.0): hundred-third slim, bundled
        // fallback only (top-level slim103
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim103 = root.optInt("slim103", 0) == 1
        // Slim (v10.220.0): hundred-fourth slim, bundled
        // fallback only (top-level slim104
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim104 = root.optInt("slim104", 0) == 1
        // Slim (v10.221.0): hundred-fifth slim, bundled
        // fallback only (top-level slim105
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim105 = root.optInt("slim105", 0) == 1
        // Slim (v10.222.0): hundred-sixth slim, bundled
        // fallback only (top-level slim106
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim106 = root.optInt("slim106", 0) == 1
        // Slim (v10.223.0): hundred-seventh slim, bundled
        // fallback only (top-level slim107
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim107 = root.optInt("slim107", 0) == 1
        // Slim (v10.224.0): hundred-eighth slim, bundled
        // fallback only (top-level slim108
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim108 = root.optInt("slim108", 0) == 1
        // Slim (v10.225.0): hundred-ninth slim, bundled
        // fallback only (top-level slim109
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim109 = root.optInt("slim109", 0) == 1
        // Slim (v10.226.0): hundred-tenth slim, bundled
        // fallback only (top-level slim110
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim110 = root.optInt("slim110", 0) == 1
        // Slim (v10.227.0): hundred-eleventh slim, bundled
        // fallback only (top-level slim111
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim111 = root.optInt("slim111", 0) == 1
        // Slim (v10.228.0): hundred-twelfth slim, bundled
        // fallback only (top-level slim112
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim112 = root.optInt("slim112", 0) == 1
        // Slim (v10.229.0): hundred-thirteenth slim, bundled
        // fallback only (top-level slim113
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim113 = root.optInt("slim113", 0) == 1
        // Slim (v10.230.0): hundred-fourteenth slim, bundled
        // fallback only (top-level slim114
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim114 = root.optInt("slim114", 0) == 1
        // Slim (v10.231.0): hundred-fifteenth slim, bundled
        // fallback only (top-level slim115
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim115 = root.optInt("slim115", 0) == 1
        // Slim (v10.232.0): hundred-sixteenth slim, bundled
        // fallback only (top-level slim116
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim116 = root.optInt("slim116", 0) == 1
        // Slim (v10.233.0): hundred-seventeenth slim, bundled
        // fallback only (top-level slim117
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim117 = root.optInt("slim117", 0) == 1
        // Slim (v10.234.0): hundred-eighteenth slim, bundled
        // fallback only (top-level slim118
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim118 = root.optInt("slim118", 0) == 1
        // Slim (v10.235.0): hundred-nineteenth slim, bundled
        // fallback only (top-level slim119
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim119 = root.optInt("slim119", 0) == 1
        // Slim (v10.236.0): hundred-twentieth slim, bundled
        // fallback only (top-level slim120
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim120 = root.optInt("slim120", 0) == 1
        // Slim (v10.237.0): hundred-twenty-first slim, bundled
        // fallback only (top-level slim121
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim121 = root.optInt("slim121", 0) == 1
        // Slim (v10.238.0): hundred-twenty-second slim, bundled
        // fallback only (top-level slim122
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim122 = root.optInt("slim122", 0) == 1
        // Slim (v10.239.0): hundred-twenty-third slim, bundled
        // fallback only (top-level slim123
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim123 = root.optInt("slim123", 0) == 1
        // Slim (v10.240.0): hundred-twenty-fourth slim, bundled
        // fallback only (top-level slim124
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim124 = root.optInt("slim124", 0) == 1
        // Slim (v10.241.0): hundred-twenty-fifth slim, bundled
        // fallback only (top-level slim125
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim125 = root.optInt("slim125", 0) == 1
        // Slim (v10.242.0): hundred-twenty-sixth slim, bundled
        // fallback only (top-level slim126
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim126 = root.optInt("slim126", 0) == 1
        // Slim (v10.243.0): hundred-twenty-seventh slim, bundled
        // fallback only (top-level slim127
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim127 = root.optInt("slim127", 0) == 1
        // Slim (v10.244.0): hundred-twenty-eighth slim, bundled
        // fallback only (top-level slim128
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim128 = root.optInt("slim128", 0) == 1
        // Slim (v10.245.0): hundred-twenty-ninth slim, bundled
        // fallback only (top-level slim129
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim129 = root.optInt("slim129", 0) == 1
        // Slim (v10.246.0): hundred-thirtieth slim, bundled
        // fallback only (top-level slim130
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim130 = root.optInt("slim130", 0) == 1
        // Slim (v10.247.0): hundred-thirty-first slim, bundled
        // fallback only (top-level slim131
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim131 = root.optInt("slim131", 0) == 1
        // Slim (v10.248.0): hundred-thirty-second slim, bundled
        // fallback only (top-level slim132
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim132 = root.optInt("slim132", 0) == 1
        // Slim (v10.249.0): hundred-thirty-third slim, bundled
        // fallback only (top-level slim133
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim133 = root.optInt("slim133", 0) == 1
        // Slim (v10.250.0): hundred-thirty-fourth slim, bundled
        // fallback only (top-level slim134
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim134 = root.optInt("slim134", 0) == 1
        // Slim (v10.251.0): hundred-thirty-fifth slim, bundled
        // fallback only (top-level slim135
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim135 = root.optInt("slim135", 0) == 1
        // Slim (v10.252.0): hundred-thirty-sixth slim, bundled
        // fallback only (top-level slim136
        // marker). Frequent text phrases are
        // short tokens; they expand first, then
        // the earlier slim tokens, back to the
        // exact text before every cap/host check
        // below. No marker, no expansion: online
        // and older shapes read exactly as before.
        val slim136 = root.optInt("slim136", 0) == 1
        fun expandSlim136Text(value: String): String =
            value
                .replace("ĆM", "Edition")
                .replace("ĆL", "MMRLApp")
                .replace("ĆK", "Process")
                .replace("ĆJ", "anonpdf")
                .replace("ĆI", "keshav-")
                .replace("ĆH", "related")
                .replace("ĆG", "Burry071")
                .replace("ĆF", "huamurui")
                .replace("ĆE", "MRepoApp")
                .replace("ĆD", "Aatricks")
                .replace("ĆC", "FanFeast")
                .replace("ĆB", "SonderWeb")
                .replace("ĆA", "Satellite")
                .replace("Ćz", "Algorithm")
                .replace("Ćy", "cashsense")
                .replace("Ćx", "n1th1n-19")
                .replace("Ćw", "GlanceMap")
                .replace("Ćv", "yamin8000")
                .replace("Ću", "BenderBlog")
                .replace("Ćt", "quarry-app")
                .replace("Ćs", "tanvirr007")
                .replace("Ćr", "ZaryabKhan")
                .replace("Ćq", "nikbulavin")
                .replace("Ćp", "vipulyaara")
                .replace("Ćo", "PouryaFA81")
                .replace("Ćn", "JonJonesBR")
                .replace("Ćm", "Higino-Neto")
                .replace("Ćl", "Supermagnum")
                .replace("Ćk", "mathematics.")
                .replace("Ćj", "emulebb-rust")
                .replace("Ći", "FxxkMoondrop")
                .replace("Ćh", "TheAtlasRises")
                .replace("Ćg", "Aniultimatium")
                .replace("Ćf", "snapkey-mapper")
                .replace("Će", "BIKA_v1.11.28_")
                .replace("Ćd", "ClimbTheWorld-")
                .replace("Ćc", "VeneraX-3.0.6-")
                .replace("Ćb", "Lyceum-1.27.0-")
                .replace("Ća", "zhihu-plus-plus")
                .replace("Ć9", "www.bilibili.com")
                .replace("Ć8", "Woo-Todo-v0.2.42-")
                .replace("Ć7", "Aniultimatium.apk")
                .replace("Ć6", "Aniultimatium.wgt")
                .replace("Ć5", "zhihu-minus-minus")
                .replace("Ć4", "FightFarewellFearless")
                .replace("Ć3", "AniultimatiumLite.wgt")
                .replace("Ć2", "eric11yothelast-Hwanshen")
                .replace("Ć1", "publit-32bit-foss-1.3.18.apk")
        fun expandSlim135Text(value: String): String =
            value
                .replace("ąM", "Flasher")
                .replace("ąL", "devvsid")
                .replace("ąK", "e.en.md")
                .replace("ąJ", "mrowser")
                .replace("ąI", "x-FOSS-")
                .replace("ąH", "Wizarrd")
                .replace("ąG", "bleiben")
                .replace("ąF", "MeeTube")
                .replace("ąE", "olerast67")
                .replace("ąD", "z-feeling")
                .replace("ąC", "gmail.com")
                .replace("ąB", "decrypted")
                .replace("ąA", "Debloater")
                .replace("ąz", "ephemeral")
                .replace("ąy", "simulated")
                .replace("ąx", "steve1316")
                .replace("ąw", "authentic")
                .replace("ąv", "h-perapp-")
                .replace("ąu", "Farvater.")
                .replace("ąt", "Spotifeur")
                .replace("ąs", "RebootNya")
                .replace("ąr", "lawnchair")
                .replace("ąq", "retaining")
                .replace("ąp", "v1.15.12...v1.15.13")
                .replace("ąo", "v1.15.16...v1.15.17")
                .replace("ąn", "p-by-sid-v2.5.0.apk")
                .replace("ąm", "p-by-sid-v2.6.0.apk")
                .replace("ąl", "p-by-sid-v2.7.0.apk")
                .replace("ąk", "pickupcode-v3.5.8.1")
                .replace("ąj", "osservatorionessuno")
                .replace("ąi", "auraninja-1.7.8.apk")
                .replace("ąh", "LAYER_TYPE_HARDWARE")
                .replace("ąg", "com.arctutus.optics")
                .replace("ąf", "ferry-1.0.5-docker-")
                .replace("ąe", "ferry-1.0.6-docker-")
                .replace("ąd", "ferry-1.0.7-docker-")
                .replace("ąb", "ferry-1.0.9-docker-")
                .replace("ąa", "scribe.rawbit.ninja")
                .replace("ą9", "Prozentbonus-Karten")
                .replace("ą8", "SimulSub-1.0.9-mac-")
                .replace("ą7", "Datenspeicher-Suche")
                .replace("ą6", "v1.139.0...v1.139.1")
                .replace("ą5", "v1.139.1...v1.139.2")
                .replace("ą4", "v1.139.2...v1.139.3")
                .replace("ą3", "v1.139.3...v1.140.0")
                .replace("ą2", "v1.140.0...v1.141.0")
                .replace("ą1", "zdmx233.lanzoub.com")
        fun expandSlim134Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ą' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "miria"
                        'L' -> "Kin69"
                        'K' -> "GPT-5.4"
                        'J' -> "MTProto"
                        'I' -> "partway"
                        'H' -> "ap-atul"
                        'G' -> "D4vidDf"
                        'F' -> "FEATURE"
                        'E' -> "Stalker"
                        'D' -> "collect"
                        'C' -> "rolling"
                        'B' -> "Swahili"
                        'A' -> "hosting"
                        'z' -> "Polaris"
                        'y' -> "Chocola"
                        'x' -> "cisable"
                        'w' -> "ShrootKit"
                        'v' -> "Economist"
                        'u' -> "Bloomberg"
                        't' -> "justshivv"
                        's' -> "RoyalRoad"
                        'r' -> "Libraries"
                        'q' -> "franchise"
                        'p' -> "eyalm2000"
                        'o' -> "truncated"
                        'n' -> "candidate"
                        'm' -> "com.tieba"
                        'l' -> "Reduction"
                        'k' -> "discarded"
                        'j' -> "Flussonic"
                        'i' -> "Developed"
                        'h' -> "rev2-foss"
                        'g' -> "analyzing"
                        'f' -> "ex_26_6_2"
                        'e' -> "butterfly"
                        'd' -> "memex-lab"
                        'c' -> "utopiafar"
                        'b' -> "barometer"
                        'a' -> "Cantonese"
                        '9' -> "altimeter"
                        '8' -> "Fediverse"
                        '7' -> "knowledge"
                        '6' -> "Reticulum"
                        '5' -> "fqapp-macos-x64.zip"
                        '4' -> "wayfinder-1.4.1.apk"
                        '3' -> "wayfinder-1.5.1.apk"
                        '2' -> "alandamianmg93-beep"
                        '1' -> "v1.5.4...1.5.4-0907"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim133Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ă' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Games"
                        'L' -> "ubook"
                        'K' -> "illustr"
                        'J' -> "heatmap"
                        'I' -> "shrimqy"
                        'H' -> "wrapped"
                        'G' -> "perfect"
                        'F' -> "Conduit"
                        'E' -> "Disturb"
                        'D' -> "portals"
                        'C' -> "retried"
                        'B' -> "Nostros"
                        'A' -> "Bitchat"
                        'z' -> "optical"
                        'y' -> "caption"
                        'x' -> "Xclipse"
                        'w' -> "v2.8.16"
                        'v' -> "xUmutKx"
                        'u' -> "garcore"
                        't' -> "Notepad"
                        's' -> "Silence"
                        'r' -> "Rikj000"
                        'q' -> "Alignment"
                        'p' -> "StrongBox"
                        'o' -> "matrix.to"
                        'n' -> "Afrikaans"
                        'm' -> "rectangle"
                        'l' -> "yukonisen"
                        'k' -> "Incognito"
                        'j' -> "inclusion"
                        'i' -> "obtainium"
                        'h' -> "premature"
                        'g' -> "determine"
                        'f' -> "Ten-Shine"
                        'e' -> "beginning"
                        'd' -> "kyoyacchi"
                        'c' -> "hectorqin"
                        'b' -> "wireguard"
                        'a' -> "rejecting"
                        '9' -> "estimates"
                        '8' -> "capturing"
                        '7' -> "on-demand"
                        '6' -> "GAppsMod."
                        '5' -> "Forensics"
                        '4' -> "slink-host-v1.7.apk"
                        '3' -> "J.setGamepadMapping"
                        '2' -> "GHSA-xxph-c9ww-hj94"
                        '1' -> "StealthHookDelegate"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim132Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋄' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "front"
                        'L' -> "Auto."
                        'K' -> "TestF"
                        'J' -> "banking"
                        'I' -> "Bedtime"
                        'H' -> "charger"
                        'G' -> "Tobi823"
                        'F' -> "Instead"
                        'E' -> "v0.91.1"
                        'D' -> "v0.93.0"
                        'C' -> "sments."
                        'B' -> "ssrray-"
                        'A' -> "ilog.md"
                        'z' -> "Torrent"
                        'y' -> "shappky"
                        'x' -> "Unicode"
                        'w' -> "Copying"
                        'v' -> "Gateway"
                        'u' -> "SIM-Air"
                        't' -> "hyperos"
                        's' -> "folding"
                        'r' -> "ZenFile"
                        'q' -> "XFY9326"
                        'p' -> "LineageOS"
                        'o' -> "measuring"
                        'n' -> "v0.5.0..."
                        'm' -> "Processes"
                        'l' -> "finnmglas"
                        'k' -> "joshuatam"
                        'j' -> "mrt-buddy"
                        'i' -> "retention"
                        'h' -> "practical"
                        'g' -> "ReadAware"
                        'f' -> "Responses"
                        'e' -> "MEMORY.md"
                        'd' -> "Releasing"
                        'c' -> "Dual-pane"
                        'b' -> "bootstrap"
                        'a' -> "Real-Time"
                        '9' -> "CoreFetch"
                        '8' -> "cyberpunk"
                        '7' -> "simplific"
                        '6' -> "Eer-0.15.11-r98.apk"
                        '5' -> "maksimgorpinic2005a"
                        '4' -> "io.alexrintt.kanade"
                        '3' -> "michaelisomer-cyber"
                        '2' -> "chuchu.jossephus.et"
                        '1' -> "onTertiaryContainer"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim131Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '‱' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Model"
                        'L' -> "units"
                        'K' -> "H.264"
                        'J' -> "ebook"
                        'I' -> "Moved"
                        'H' -> "Gitee"
                        'G' -> "fluid"
                        'F' -> "size."
                        'E' -> "though"
                        'D' -> "elapsed"
                        'C' -> "Waiting"
                        'B' -> "Mozilla"
                        'A' -> "heading"
                        'z' -> "complex"
                        'y' -> "ryensx."
                        'x' -> "talking"
                        'w' -> "audits."
                        'v' -> "Vibrant"
                        'u' -> "Per-app"
                        't' -> "Iconify"
                        's' -> "meaning"
                        'r' -> "Restore"
                        'q' -> "Restored"
                        'p' -> "settings"
                        'o' -> "modifiers"
                        'n' -> "Precision"
                        'm' -> "Pedometer"
                        'l' -> "Decreased"
                        'k' -> "long-term"
                        'j' -> "keymapper"
                        'i' -> "dangerous"
                        'h' -> "fastbootd"
                        'g' -> "Zeus8314B"
                        'f' -> "Favourite"
                        'e' -> "Temporary"
                        'd' -> "tightened"
                        'c' -> "DNS-over-"
                        'b' -> "ultranity"
                        'a' -> "edge-case"
                        '9' -> "activates"
                        '8' -> "asettings"
                        '7' -> "jsettings"
                        '6' -> "settings."
                        '5' -> "v1.9.100...v1.9.103"
                        '4' -> "v0.0.135...v0.0.136"
                        '3' -> "nguyentuan9834nblkh"
                        '2' -> "kuzmanovic.zivojin2"
                        '1' -> "LOCAL_AUTO_UNFREEZE"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim130Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '↚' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "shade"
                        'L' -> "boxes"
                        'K' -> "happy"
                        'J' -> "query"
                        'I' -> "sName"
                        'H' -> "file-"
                        'G' -> "Enjoy"
                        'F' -> "chunked"
                        'E' -> "storing"
                        'D' -> "affects"
                        'C' -> "out-of-"
                        'B' -> "diagram"
                        'A' -> "Billing"
                        'z' -> "lks-nbg"
                        'y' -> "Picture"
                        'x' -> "Bangumi"
                        'w' -> "Endless"
                        'v' -> "Running"
                        'u' -> "gdonisi"
                        't' -> "midori-"
                        's' -> "Tablets"
                        'r' -> "Keychat"
                        'q' -> "F-droid"
                        'p' -> "Megalodon"
                        'o' -> "lukeswitz"
                        'n' -> "Gblog.com"
                        'm' -> "Featuring"
                        'l' -> "Character"
                        'k' -> "LogWindow"
                        'j' -> "monerujo-"
                        'i' -> "CrAzYpass"
                        'h' -> "view-only"
                        'g' -> "Binaraies"
                        'f' -> "Skywave22"
                        'e' -> "mentioned"
                        'd' -> "household"
                        'c' -> "changlogs"
                        'b' -> "Clarified"
                        'a' -> "utilities"
                        '9' -> "feuerswut"
                        '8' -> "ben-manes"
                        '7' -> "exoplanet"
                        '6' -> "Integrate"
                        '5' -> "unmetered"
                        '4' -> "syphon.macos.m1.zip"
                        '3' -> "GHSA-9hj4-r449-hfvc"
                        '2' -> "v11.9.5.7...v11.9.6"
                        '1' -> "v11.9.6...v11.9.6.1"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim129Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ă' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Enter"
                        'L' -> "cycle"
                        'K' -> "Bring"
                        'J' -> "attac"
                        'I' -> "inbox"
                        'H' -> "learn"
                        'G' -> "Brave"
                        'F' -> "Black"
                        'E' -> "adapt"
                        'D' -> "bunch"
                        'C' -> "useless"
                        'B' -> "tooltip"
                        'A' -> "headset"
                        'z' -> "Misskey"
                        'y' -> "jim-daf"
                        'x' -> "spotube"
                        'w' -> "Spotube"
                        'v' -> "Exclude"
                        'u' -> "Respect"
                        't' -> "flathub"
                        's' -> "forcing"
                        'r' -> "TuxunDL"
                        'q' -> "Dungeon"
                        'p' -> "f-droid"
                        'o' -> "seekbar"
                        'n' -> "declare"
                        'm' -> "differs"
                        'l' -> "Receive"
                        'k' -> "J-ov-file"
                        'j' -> "newhinton"
                        'i' -> "WebTunnel"
                        'h' -> "K-of-life"
                        'g' -> "specified"
                        'f' -> "occurring"
                        'e' -> "Rendering"
                        'd' -> "Challenge"
                        'c' -> "gmongoose"
                        'b' -> "HeliBoard"
                        'a' -> "enforcing"
                        '9' -> "Syncthing"
                        '8' -> "utilizing"
                        '7' -> "Electromagneticradi"
                        '6' -> "CHANNEL_OUT_5POINT1"
                        '5' -> "BETA-1-tor-0.4.9.12"
                        '4' -> "RC-2-tor-0.4.9.18.1"
                        '3' -> "v2.1.6.0...v2.1.7.0"
                        '2' -> "GHSA-7wg4-c788-mjqv"
                        '1' -> "mehmetbahadirgungor"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim128Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ā' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "USBAny"
                        'L' -> "GDealz"
                        'K' -> "Algidy"
                        'J' -> "police"
                        'I' -> "Legado"
                        'H' -> "Solana"
                        'G' -> "Single"
                        'F' -> "gaming"
                        'E' -> "dialer"
                        'D' -> "Anime4K"
                        'C' -> "variety"
                        'B' -> "crafted"
                        'A' -> "Fcribes"
                        'z' -> "deepseek"
                        'y' -> "LockPerm"
                        'x' -> "e-hentai"
                        'w' -> "Melotune"
                        'v' -> "endorsed"
                        'u' -> "fos-12.1"
                        't' -> "adapters"
                        's' -> "stunning"
                        'r' -> "capacity"
                        'q' -> "academic"
                        'p' -> "intended"
                        'o' -> "diagrams"
                        'n' -> "aplikasi"
                        'm' -> "Mickael81"
                        'l' -> "Raspberry"
                        'k' -> "financial"
                        'j' -> "Yggdrasil"
                        'i' -> "dual-pane"
                        'h' -> "plbonneville"
                        'g' -> "EdenwareApps"
                        'f' -> "TestingAvail"
                        'e' -> "INext-4.3.6-"
                        'd' -> "jsegler-alex"
                        'c' -> "metal2vulkan"
                        'b' -> "tryptify.com"
                        'a' -> "happycola233"
                        '9' -> "ghev-socks5-"
                        '8' -> "zS-MODELS.md"
                        '7' -> "Erinnerungen"
                        '6' -> "show_to_user"
                        '5' -> "from-scratch"
                        '4' -> "zaimanhua.com"
                        '3' -> "ACTION_SEND_MULTIPLE"
                        '2' -> "x-1.243_243-a2bb50c-"
                        '1' -> "m1.fastly-masque.net"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim127Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ā' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "to-do"
                        'L' -> "Typing"
                        'K' -> "FLUX.2"
                        'J' -> "deploy"
                        'I' -> "v1.9.0"
                        'H' -> "crypto"
                        'G' -> "packed"
                        'F' -> "naming"
                        'E' -> "Velune"
                        'D' -> "v2.0.3"
                        'C' -> "PlaySt"
                        'B' -> "k-rich"
                        'A' -> "sono-new"
                        'z' -> "SwiftKey"
                        'y' -> "Bookmark"
                        'x' -> "Steadier"
                        'w' -> "binaural"
                        'v' -> "Jlingual"
                        'u' -> "ESP32-S3"
                        't' -> "Catch-up"
                        's' -> "Portugal"
                        'r' -> "hairline"
                        'q' -> "Fastboot"
                        'p' -> "tomorrow"
                        'o' -> "operator"
                        'n' -> "Renovate"
                        'm' -> "Stronger"
                        'l' -> "chaining"
                        'k' -> "E-Hentai"
                        'j' -> "DRM-free"
                        'i' -> "failover"
                        'h' -> "t-x64-v3.zip"
                        'g' -> "danielezotta"
                        'f' -> "NextBox-core"
                        'e' -> "Transitioned"
                        'd' -> "Instructions"
                        'c' -> "UPDATE_CHECK"
                        'b' -> "neighbouring"
                        'a' -> "competitions"
                        '9' -> "matsuridayo."
                        '8' -> "MEDIA_V4_STAMP_VALUE"
                        '7' -> "LifierModelOverrides"
                        '6' -> "ACCESS_FINE_LOCATION"
                        '5' -> "com.scariflabs.horus"
                        '4' -> "dshbox-v1.6.2-gecko-"
                        '3' -> "Twig-1.19.1-full.apk"
                        '2' -> "justplus.levende.xyz"
                        '1' -> "com.MahsaNet.MahsaNG"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim126Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ÿ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "suite"
                        'L' -> "centre"
                        'K' -> "Pinned"
                        'J' -> "Picker"
                        'I' -> "Moving"
                        'H' -> "sooner"
                        'G' -> "v0.6.3"
                        'F' -> "TermFold"
                        'E' -> "Flexible"
                        'D' -> "dumpsys-"
                        'C' -> "declares"
                        'B' -> "thedjchi"
                        'A' -> "kazushi3"
                        'z' -> "tailored"
                        'y' -> "Baseline"
                        'x' -> "Skipping"
                        'w' -> "Critical"
                        'v' -> "exposure"
                        'u' -> "hostname"
                        't' -> "Prowlarr"
                        's' -> "dataSync"
                        'r' -> "glossary"
                        'q' -> "pinching"
                        'p' -> "Clicking"
                        'o' -> "com.dsi.ant."
                        'n' -> "hx.appcompat"
                        'm' -> "wake-on-push"
                        'l' -> "NEW_ENDPOINT"
                        'k' -> "step-by-step"
                        'j' -> "LsposedScope"
                        'i' -> "Contributing"
                        'h' -> "rohankhayech"
                        'g' -> "long-overdue"
                        'f' -> "construction"
                        'e' -> "introduction"
                        'd' -> "doorman-4.0.2-r1.apk"
                        'c' -> "MakoSU_v4.1.6_40838-"
                        'b' -> "MakoSU_v4.1.7_40839-"
                        'a' -> "AutoFreezeAppV1.0.6-"
                        '9' -> "AppInfoResolver.java"
                        '8' -> "ACCESS_LOCAL_NETWORK"
                        '7' -> "A_boot_key_coherence"
                        '6' -> "tilegetijiazhangduan"
                        '5' -> "legado-3.26.30-core-"
                        '4' -> "legado-3.26.31-core-"
                        '3' -> "legado-3.26.32-core-"
                        '2' -> "legado-3.26.33-core-"
                        '1' -> "legado-3.26.34-core-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim125Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ý' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "text."
                        'L' -> "named"
                        'K' -> "here."
                        'J' -> "V2Ray"
                        'I' -> "bugs."
                        'H' -> "While"
                        'G' -> "Sonarr"
                        'F' -> "streak"
                        'E' -> "Synced"
                        'D' -> "saying"
                        'C' -> "v0.3.5"
                        'B' -> "stalls"
                        'A' -> "learns"
                        'z' -> "OkHttp"
                        'y' -> "compil"
                        'x' -> "Xtream"
                        'w' -> "Rewards"
                        'v' -> "Address"
                        'u' -> "logbook"
                        't' -> "nostros"
                        's' -> "Niagara"
                        'r' -> "webpage"
                        'q' -> "rewards"
                        'p' -> "explore"
                        'o' -> "Forward"
                        'n' -> "harmony"
                        'm' -> "describe"
                        'l' -> "Receiver"
                        'k' -> "BY-NC-SA"
                        'j' -> "Touchpad"
                        'i' -> "realtime"
                        'h' -> "granular"
                        'g' -> "Zerochan"
                        'f' -> "headless"
                        'e' -> "DashBeam"
                        'd' -> "structural"
                        'c' -> "jsjllymxbl"
                        'b' -> "v2ray-core"
                        'a' -> "pavelpikta"
                        '9' -> "FunctionCall"
                        '8' -> "distributing"
                        '7' -> "troubleshoot"
                        '6' -> "Post-quantum"
                        '5' -> "v0.3.3.2-beta"
                        '4' -> "STATUS_ACCESS_DENIED"
                        '3' -> "AR-VoltCore-1.1.0.apk"
                        '2' -> "claude-opus-4-20250514"
                        '1' -> "nostros-v0.3.3.2-beta-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim124Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ü' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "post-"
                        'L' -> "brand"
                        'K' -> "Fcoder"
                        'J' -> "zooming"
                        'I' -> "specify"
                        'H' -> "Flathub"
                        'G' -> "meetube"
                        'F' -> "NekoBox"
                        'E' -> "Strength"
                        'D' -> "opponent"
                        'C' -> "catch-up"
                        'B' -> "KoalaSat"
                        'A' -> "bitchat-"
                        'z' -> "dead8309"
                        'y' -> "MeshCore"
                        'x' -> "JiwuChat"
                        'w' -> "brarcher"
                        'v' -> "OpenSwift"
                        'u' -> "stabilize"
                        't' -> "Stockfish"
                        's' -> "SonderKey"
                        'r' -> "inference"
                        'q' -> "Kerofbread"
                        'p' -> "NekoBoxFor"
                        'o' -> "KiWi233333"
                        'n' -> "SpolzerMod"
                        'm' -> "reorganised"
                        'l' -> "antigravity"
                        'k' -> "participant"
                        'j' -> "consecutive"
                        'i' -> "ACTION_VIEW"
                        'h' -> "aoccasional"
                        'g' -> "MatsuriDayo"
                        'f' -> "petergross82"
                        'e' -> "v0.3.3.1-beta"
                        'd' -> "v0.3.3.3-beta"
                        'c' -> "MeeTube_3.8.4_"
                        'b' -> "gemini-2.5-pro"
                        'a' -> "gemini-2.5-pro-"
                        '9' -> "v1.10.0...v1.11.0"
                        '8' -> "GHSA-824j-738g-pfpx"
                        '7' -> "nostros-v0.3.3.3-beta-"
                        '6' -> "gpt-4.1-mini-2025-04-14"
                        '5' -> "gemini-2.5-pro-exp-03-25"
                        '4' -> "claude-sonnet-4-20250514"
                        '3' -> "claude-3-7-sonnet-20250219"
                        '2' -> "debc8295e752c1df6ad7286f98ad4"
                        '1' -> "MUSIC_PAGE_TYPE_TRACK_CREDITS"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim123Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Û' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Shift"
                        'L' -> "heart"
                        'K' -> "world"
                        'J' -> "alone"
                        'I' -> "Boost"
                        'H' -> "alias"
                        'G' -> "score"
                        'F' -> "Stats"
                        'E' -> "v0.7.1"
                        'D' -> "serial"
                        'C' -> "v1.0.4"
                        'B' -> "Finder"
                        'A' -> "Roblox"
                        'z' -> "sevonj"
                        'y' -> "v0.9.0"
                        'x' -> "raised"
                        'w' -> "vision"
                        'v' -> "ensure"
                        'u' -> "ygorigor"
                        't' -> "Croatian"
                        's' -> "parallax"
                        'r' -> "pikapika"
                        'q' -> "Contrast"
                        'p' -> "Physical"
                        'o' -> "clash-mi"
                        'n' -> "Reminder"
                        'm' -> "core-ktx"
                        'l' -> "Snackbar"
                        'k' -> "cooldown"
                        'j' -> "Ordinary"
                        'i' -> "PP-OCRv5"
                        'h' -> "archie94"
                        'g' -> "variable"
                        'f' -> "Enabling"
                        'e' -> "Practice"
                        'd' -> "Friendly"
                        'c' -> "conflict"
                        'b' -> "Bangumi-for-"
                        'a' -> "prioritizing"
                        '9' -> "t-x64-2.1.1-"
                        '8' -> "t-x64-2.1.2-"
                        '7' -> "irreversible"
                        '6' -> "id6472431552"
                        '5' -> "ivaniskandar"
                        '4' -> "v2.5.9-ci4...v2.5.10"
                        '3' -> "j-app-and-whats-next"
                        '2' -> "syphon.macos.x86.zip"
                        '1' -> "OutOfBoundsException"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim122Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ú' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "BSUMS"
                        'L' -> "oName"
                        'K' -> "Gable"
                        'J' -> "Close"
                        'I' -> "night"
                        'H' -> "novel"
                        'G' -> "Trakt"
                        'F' -> "movie"
                        'E' -> "fetch"
                        'D' -> "skips"
                        'C' -> "MacOS"
                        'B' -> "thank"
                        'A' -> "alive"
                        'z' -> "Sorry"
                        'y' -> "Color"
                        'x' -> "decide"
                        'w' -> "OpenCV"
                        'v' -> "sorted"
                        'u' -> "Market"
                        't' -> "shadow"
                        's' -> "likely"
                        'r' -> "deprec"
                        'q' -> "Script"
                        'p' -> "Events"
                        'o' -> "glitch"
                        'n' -> "vector"
                        'm' -> "keypad"
                        'l' -> "Future"
                        'k' -> "punctu"
                        'j' -> "denied"
                        'i' -> "poster"
                        'h' -> "Neural"
                        'g' -> "Drawer"
                        'f' -> "binder"
                        'e' -> "loader"
                        'd' -> "severity"
                        'c' -> "Scanning"
                        'b' -> "Fetching"
                        'a' -> "Airsonic"
                        '9' -> "Pressure"
                        '8' -> "branding"
                        '7' -> "Browsing"
                        '6' -> "Chapters"
                        '5' -> "per-game"
                        '4' -> "frequent"
                        '3' -> "Pipeline"
                        '2' -> "one-shot"
                        '1' -> "haydexlawal."
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim121Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ù' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "h.com"
                        'L' -> "D-pad"
                        'K' -> "shelf"
                        'J' -> "typed"
                        'I' -> "only."
                        'H' -> "stock"
                        'G' -> "chips"
                        'F' -> "texts"
                        'E' -> "Night"
                        'D' -> "taken"
                        'C' -> "Batch"
                        'B' -> "Greek"
                        'A' -> "OAuth"
                        'z' -> "MTube"
                        'y' -> "hands"
                        'x' -> "often"
                        'w' -> "slide"
                        'v' -> "stick"
                        'u' -> "edges"
                        't' -> "beta1"
                        's' -> "Hindi"
                        'r' -> "among"
                        'q' -> "Revert"
                        'p' -> "Fedora"
                        'o' -> "v4.1.0"
                        'n' -> "pivity"
                        'm' -> "increase"
                        'l' -> "guardian"
                        'k' -> "INTERNET"
                        'j' -> "PixieCoreX"
                        'i' -> "IWindow.moveToNoPrune"
                        'h' -> "droidputer-v0.0.9.aab"
                        'g' -> "pickupcode-v3.6.4.apk"
                        'f' -> "gps-locator-2.0.0.apk"
                        'e' -> "gps-locator-2.2.0.apk"
                        'd' -> "INTERACT_ACROSS_USERS"
                        'c' -> "FerryDrop-1.0.1-3.apk"
                        'b' -> "FerryDrop-1.0.2-4.apk"
                        'a' -> "FerryDrop-1.0.3-5.apk"
                        '9' -> "FerryDrop-1.0.4-6.apk"
                        '8' -> "FerryDrop-1.0.5-7.apk"
                        '7' -> "WRITE_SECURE_SETTINGS"
                        '6' -> "com.sysadmin.sysadmin"
                        '5' -> "DF_UNSUPPORTED_MODELS"
                        '4' -> "raw_spin_lock_irqsave"
                        '3' -> "v3.0.7105...v3.0.7108"
                        '2' -> "LToPositionWithOffset"
                        '1' -> "CHANNEL_OUT_BACK_LEFT"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim120Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ø' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Czech"
                        'L' -> "code."
                        'K' -> "Quest"
                        'J' -> "JsApps"
                        'I' -> "JMK712"
                        'H' -> "Cherry"
                        'G' -> "nesbox"
                        'F' -> "TIC-80"
                        'E' -> "CarLife"
                        'D' -> "spatial"
                        'C' -> "psiphon"
                        'B' -> "attempt"
                        'A' -> "pmy.name"
                        'z' -> "leftover"
                        'y' -> "Cyrillic"
                        'x' -> "jkuester"
                        'w' -> "cafeterias"
                        'v' -> "ecandidate"
                        'u' -> "rock-solid"
                        't' -> "Prioritize"
                        's' -> "wizerState"
                        'r' -> "MiniScript"
                        'q' -> "Andrew-Sor"
                        'p' -> "love2d.org"
                        'o' -> "hayribakici"
                        'n' -> "metehankaygsz"
                        'm' -> "SparshKaushik"
                        'l' -> "byte-for-byte"
                        'k' -> "droidputter-v0.0.5.aab"
                        'j' -> "droidputter-v0.0.5.apk"
                        'i' -> "droidputter-v0.0.6.aab"
                        'h' -> "H-1253339046.cossh.myq"
                        'g' -> "J.saveGamepadMappings."
                        'f' -> "CHANNEL_OUT_FRONT_LEFT"
                        'e' -> "CHANNEL_OUT_FRONT_RIGHT"
                        'd' -> "CHANNEL_OUT_FRONT_CENTER"
                        'c' -> "CHANNEL_OUT_LOW_FREQUENCY"
                        'b' -> "CHANNEL_OUT_9POINT1POINT6"
                        'a' -> "CHANNEL_OUT_9POINT1POINT4"
                        '9' -> "CHANNEL_OUT_7POINT1POINT4"
                        '8' -> "CHANNEL_OUT_7POINT1POINT2"
                        '7' -> "CHANNEL_OUT_5POINT1POINT4"
                        '6' -> "CHANNEL_OUT_5POINT1POINT2"
                        '5' -> "J.getGamepadMappingString."
                        '4' -> "CHANNEL_OUT_7POINT1_SURROUND"
                        '3' -> "SPATIALIZATION_BEHAVIOR_AUTO"
                        '2' -> "SPATIALIZATION_BEHAVIOR_NEVER"
                        '1' -> "SPATIALIZER_IMMERSIVE_LEVEL_NONE"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim119Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Õ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "pixiv"
                        'L' -> "Coffee"
                        'K' -> "Flambo"
                        'J' -> "RIPDPI"
                        'I' -> "v0.2.0"
                        'H' -> "harden"
                        'G' -> "Resume"
                        'F' -> "laptop"
                        'E' -> "Shorts"
                        'D' -> "Suflyor"
                        'C' -> "Trizano"
                        'B' -> "Recipes"
                        'A' -> "Karaoke"
                        'z' -> "Further"
                        'y' -> "stutter"
                        'x' -> "unrar5j"
                        'w' -> "phrases"
                        'v' -> "margins"
                        'u' -> "clipped"
                        't' -> "OpenJDK"
                        's' -> "continu"
                        'r' -> "Sharper"
                        'q' -> "inspect"
                        'p' -> "PerfCat"
                        'o' -> "Supertonic"
                        'n' -> "HackerTube"
                        'm' -> "MarketMonk"
                        'l' -> "pretending"
                        'k' -> "Apache-2.0"
                        'j' -> "simplified"
                        'i' -> "discarding"
                        'h' -> "Essentials"
                        'g' -> "generative"
                        'f' -> "Repository"
                        'e' -> "convenient"
                        'd' -> "PhysiBoard"
                        'c' -> "Cryptographic"
                        'b' -> "LTune-0.2.2.1"
                        'a' -> "gaojiaxiaowei"
                        '9' -> "drag-and-drop"
                        '8' -> "DISCLAIMER.md"
                        '7' -> "lazaromenezes"
                        '6' -> "Administrator"
                        '5' -> "droidputter-v0.0.6.apk"
                        '4' -> "pImpl.REQUEST_DECLINED"
                        '3' -> "ERR_UNKNOWN_URL_SCHEME"
                        '2' -> "Rossmann-Artikelnummer"
                        '1' -> "KaufDA-Wochenprospekte"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim118Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ó' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "flash"
                        'L' -> "packs"
                        'K' -> "story"
                        'J' -> "usual"
                        'I' -> "Title"
                        'H' -> "Token"
                        'G' -> "Format"
                        'F' -> "Detect"
                        'E' -> "refuse"
                        'D' -> "skills"
                        'C' -> "wizard"
                        'B' -> "Hetzner"
                        'A' -> "perform"
                        'z' -> "Serbian"
                        'y' -> "Hexagon"
                        'x' -> "OpenD2K"
                        'w' -> "markpash"
                        'v' -> "Eynnzerr"
                        'u' -> "collapse"
                        't' -> "campaign"
                        's' -> "t-macos-"
                        'r' -> "oblivion"
                        'q' -> "gitee.com"
                        'p' -> "chiral-ftp"
                        'o' -> "satisfying"
                        'n' -> "continuing"
                        'm' -> "GPT-SoVITS"
                        'l' -> "ElevenLabs"
                        'k' -> "bepass-org"
                        'j' -> "cannoli.dev"
                        'i' -> "FeurStagram"
                        'h' -> "jiotv_go_app"
                        'g' -> "yhjmew.nibnya"
                        'f' -> "jacopotediosi"
                        'e' -> "VIRTUALXPOSED"
                        'd' -> "FDecoderByType"
                        'c' -> "NewTube_1.17.2_"
                        'b' -> "MIMETYPE_VIDEO_AV1"
                        'a' -> "LonePheasantWarrior"
                        '9' -> "getEncoderCapabilities"
                        '8' -> "getCapabilitiesForType"
                        '7' -> "MIMETYPE_AUDIO_EAC3_JOC"
                        '6' -> "brave-core-ios-1.103.53."
                        '5' -> "getAchievableFrameRatesFor"
                        '4' -> "MIMETYPE_VIDEO_DOLBY_VISION"
                        '3' -> "feurstagram-458-0-0-58-163.apk"
                        '2' -> "e9b04795764f2151aaf1dbb64eab8cc"
                        '1' -> "feurstagram-458-0-0-58-163-clon"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim117Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ò' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "owner"
                        'L' -> "GMode"
                        'K' -> "AChep"
                        'J' -> "draws"
                        'I' -> "suite."
                        'H' -> "v1.0.7"
                        'G' -> "asking"
                        'F' -> "serves"
                        'E' -> "prefix"
                        'D' -> "stereo"
                        'C' -> "market"
                        'B' -> "looked"
                        'A' -> "Smooth"
                        'z' -> "Origin"
                        'y' -> "bedtime"
                        'x' -> "century"
                        'w' -> "Spatial"
                        'v' -> "PandaTv"
                        'u' -> "debloat"
                        't' -> "roughly"
                        's' -> "capable"
                        'r' -> "driving"
                        'q' -> "Partial"
                        'p' -> "Surface"
                        'o' -> "cycling"
                        'n' -> "taskbar"
                        'm' -> "Editing"
                        'l' -> "damaged"
                        'k' -> "sliding"
                        'j' -> "nhentai"
                        'i' -> "Activities"
                        'h' -> "corruption"
                        'g' -> "TamilNeram"
                        'f' -> "Continuity"
                        'e' -> "Typography"
                        'd' -> "Responsive"
                        'c' -> "ThanhNg224"
                        'b' -> "Programmer"
                        'a' -> "deployment"
                        '9' -> "Gatekeeper"
                        '8' -> "delivering"
                        '7' -> "Navigating"
                        '6' -> "Ekousozo.tech"
                        '5' -> "jurisdiction."
                        '4' -> "unnecessarily"
                        '3' -> "api.copy2000."
                        '2' -> "nhentai-cross"
                        '1' -> "com.yassernull.shappky"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim116Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ñ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "kept."
                        'L' -> "boost"
                        'K' -> "water"
                        'J' -> "FinaSU"
                        'I' -> "Hories"
                        'H' -> "v0.4.0"
                        'G' -> "course"
                        'F' -> "Zygisk"
                        'E' -> "packet"
                        'D' -> "Notice"
                        'C' -> "Global"
                        'B' -> "Artist"
                        'A' -> "bigger"
                        'z' -> "Danish"
                        'y' -> "Licence"
                        'x' -> "loyalty"
                        'w' -> "MineApp"
                        'v' -> "hx.core"
                        'u' -> "letting"
                        't' -> "clarify"
                        's' -> "Pairing"
                        'r' -> "minific"
                        'q' -> "garbled"
                        'p' -> "Trusted"
                        'o' -> "forever"
                        'n' -> "Finnish"
                        'm' -> "Results"
                        'l' -> "Cherry-"
                        'k' -> "OpenSSL"
                        'j' -> "panning"
                        'i' -> "Artists"
                        'h' -> "animate"
                        'g' -> "polling"
                        'f' -> "Catalan"
                        'e' -> "E...v3.0.1"
                        'd' -> "TypeScript"
                        'c' -> "syphon-org"
                        'b' -> "up-to-date"
                        'a' -> "com.alipay.pi"
                        '9' -> "AuriSolCorues"
                        '8' -> "tap-to-reveal"
                        '7' -> "discontinuing"
                        '6' -> "investigating"
                        '5' -> "RIGHT-TO-LEFT"
                        '4' -> "v0.17.4...v0.17.5-rc.1"
                        '3' -> "KARING_ENABLE_IMPELLER"
                        '2' -> "KEY_CONNECTION_TIMEOUT"
                        '1' -> "SkinRenderer.onSurface"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim115Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ï' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Large"
                        'L' -> "user-"
                        'K' -> "break"
                        'J' -> "Debug"
                        'I' -> "today"
                        'H' -> "Shell"
                        'G' -> "Ultra"
                        'F' -> "Active"
                        'E' -> "caller"
                        'D' -> "member"
                        'C' -> "Module"
                        'B' -> "Failed"
                        'A' -> "v1.7.0"
                        'z' -> "hosted"
                        'y' -> "v1.0.2"
                        'x' -> "g-wide"
                        'w' -> "beyond"
                        'v' -> "v3.4.0"
                        'u' -> "v1.1.1"
                        't' -> "Parser"
                        's' -> "tooling"
                        'r' -> "Persist"
                        'q' -> "v1.20.0"
                        'p' -> "dragged"
                        'o' -> "Without"
                        'n' -> "Catalyst"
                        'm' -> "permits."
                        'l' -> "findings"
                        'k' -> "Licenses"
                        'j' -> "Analyzer"
                        'i' -> "decision"
                        'h' -> "Spectrum"
                        'g' -> "Validate"
                        'f' -> "Mandatory"
                        'e' -> "delivered"
                        'd' -> "equivalent"
                        'c' -> "coordinate"
                        'b' -> "frequencies"
                        'a' -> "AgusRomeroL"
                        '9' -> "distributor"
                        '8' -> "michaelrhughes"
                        '7' -> "prathameshkhade"
                        '6' -> "net.steppschuh."
                        '5' -> "KILL_BACKGROUND_PROCESS"
                        '4' -> "doorman-web-4.0.2-r1.apk"
                        '3' -> "doorman_4.0.2-r1_all.ipk"
                        '2' -> "MakoSU_v4.1.7_40839-KMI-"
                        '1' -> "DISPLAY_IME_POLICY_LOCAL"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim114Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Î' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Pulse"
                        'L' -> "point"
                        'K' -> "v1.6.1"
                        'J' -> "marker"
                        'I' -> "v1.0.1"
                        'H' -> "Hi-Res"
                        'G' -> "Tested"
                        'F' -> "Worker"
                        'E' -> "shield"
                        'D' -> "v2.0.1"
                        'C' -> "VERSION"
                        'B' -> "harness"
                        'A' -> "Doorman"
                        'z' -> "Freezer"
                        'y' -> "OpenWrt"
                        'x' -> "Lennoard"
                        'w' -> "GWebShell"
                        'v' -> "identific"
                        'u' -> "SysctlGUI"
                        't' -> "XoDos-Ark"
                        's' -> "ZeroDrop-"
                        'r' -> "suspension"
                        'q' -> "Double-tap"
                        'p' -> "RevenueCat."
                        'o' -> "ankitchanki"
                        'n' -> "manufacturer"
                        'm' -> "FedException"
                        'l' -> "bimoalfarrabi"
                        'k' -> "htweaker-3.5.1-"
                        'j' -> "guang-daemon.log"
                        'i' -> "SuperFreezZ_Next"
                        'h' -> "LittleCabbage-00"
                        'g' -> "B-2.8.16.1158.apk"
                        'f' -> "A-2.8.16.1158.apk"
                        'e' -> "v-2.8.16.1158.apk"
                        'd' -> "L-2.8.25.1172.apk"
                        'c' -> "N0Kontzzz-Kernel-"
                        'b' -> "REGISTRATION_FAILED"
                        'a' -> "Pulse-ytx-2.8.16.1158.apk"
                        '9' -> "wDidNotStopInTimeException"
                        '8' -> "WINDOWING_MODE_MULTI_WINDOW"
                        '7' -> "b52bd3360ce11d9568c56bee3cde"
                        '6' -> "doorman-web_4.0.2-r1_all.ipk"
                        '5' -> "dev.prathameshkhade.sysadmin"
                        '4' -> "FLAG_INCLUDE_STOPPED_PACKAGES"
                        '3' -> "b858d4ae9713e279177a8bcc164060"
                        '2' -> "ddbf012035df2a9e826e79fe62ebd392"
                        '1' -> "f933800183f0043d97f5f346cce0f9f5"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        val struct4 = root.optInt("struct4", 0) == 1
        val struct5 = root.optInt("struct5", 0) == 1
        val struct6 = root.optInt("struct6", 0) == 1
        fun expandSlim113Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Í' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "tries"
                        'L' -> "stuff"
                        'K' -> "edits"
                        'J' -> "Saved"
                        'I' -> "abugs"
                        'H' -> "Route"
                        'G' -> "Apply"
                        'F' -> "GitLab"
                        'E' -> "strict"
                        'D' -> "robust"
                        'C' -> "v0.5.7"
                        'B' -> "couple"
                        'A' -> "Random"
                        'z' -> "Bundle"
                        'y' -> "vulner"
                        'x' -> "cutout"
                        'w' -> "logout"
                        'v' -> "repair"
                        'u' -> "Number"
                        't' -> "stayed"
                        's' -> "Adreno"
                        'r' -> "nested"
                        'q' -> "refine"
                        'p' -> "v0.8.0"
                        'o' -> "v3.1.0"
                        'm' -> "mainly"
                        'l' -> "unsure"
                        'k' -> "except"
                        'j' -> "revert"
                        'i' -> "hanging"
                        'h' -> "Compass"
                        'g' -> "average"
                        'f' -> "leading"
                        'e' -> "v1.19.0"
                        'd' -> "Include"
                        'b' -> "fastest"
                        'a' -> "v0.10.0"
                        '9' -> "AES-GCM"
                        '8' -> "wrapper"
                        '7' -> "execute"
                        '6' -> "compliance"
                        '5' -> "submitting"
                        '4' -> "attributes"
                        '3' -> "zException"
                        '2' -> "MEETS_DEVICE_INTEGRITY"
                        '1' -> "SPLITCOMPAT_COPY_ERROR"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim112Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ì' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "godot"
                        'L' -> "class"
                        'K' -> "Alarm"
                        'J' -> "clone"
                        'I' -> "Queue"
                        'H' -> "scale"
                        'G' -> "crash"
                        'F' -> "years"
                        'E' -> "grant"
                        'D' -> "Album"
                        'C' -> "zible"
                        'B' -> "Older"
                        'A' -> "Today"
                        'z' -> "scope"
                        'y' -> "Vault"
                        'x' -> "chart"
                        'w' -> "Owlmic"
                        'v' -> "Property"
                        'u' -> "Passbolt"
                        't' -> "Freeport"
                        's' -> "KaiHatch"
                        'r' -> "Filmroom"
                        'q' -> "y.tar.gz"
                        'p' -> "PicGuard"
                        'o' -> "Korbuino"
                        'n' -> "MarkText"
                        'm' -> "PureDict"
                        'l' -> "molchuan"
                        'k' -> "nexfusion"
                        'j' -> "Trierarch"
                        'i' -> "Diagnosis"
                        'h' -> "chaos-zhu"
                        'g' -> "ShivamXD6"
                        'f' -> "safe-dot-"
                        'e' -> "Marktkauf"
                        'd' -> "Pingogram"
                        'c' -> "Awakening"
                        'b' -> "MichaelvanLaar"
                        'a' -> "ang3lo-azevedo"
                        '9' -> "PERMISSIONS.md"
                        '8' -> "REQUEST_DELETE_PACKAGES"
                        '7' -> "jellybeam-tv-0.1.32.apk"
                        '6' -> "RUN_USER_INITIATED_JOBS"
                        '5' -> "ELAPSED_REALTIME_WAKEUP"
                        '4' -> "textColorPrimaryInverse"
                        '3' -> "v2.7.2...coreline-v1.4.5"
                        '2' -> "FLAG_RECEIVER_FOREGROUND"
                        '1' -> "org.readium.r2.navigator.pdf.Pdf"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim111Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ë' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Droid"
                        'L' -> "Mealie"
                        'K' -> "v3.3.0"
                        'J' -> "v0.2.1"
                        'I' -> "jraker"
                        'H' -> "Jbasti"
                        'G' -> "restic"
                        'F' -> "stware"
                        'E' -> "v0.6.1"
                        'D' -> "Ollama"
                        'C' -> "v1.3.7"
                        'B' -> "Tigris"
                        'A' -> "Software"
                        'z' -> "pantalla"
                        'y' -> "Deleting"
                        'x' -> "proguard"
                        'w' -> "minified"
                        'v' -> "telegram"
                        'u' -> "DoozyDoz"
                        't' -> "Progress"
                        's' -> "Episodes"
                        'r' -> "Jetispot"
                        'q' -> "Miracast"
                        'p' -> "J-xr.apk"
                        'o' -> "ken-0819"
                        'n' -> "inserting"
                        'm' -> "page-size"
                        'l' -> "subscribe"
                        'k' -> "Navigator"
                        'j' -> "CLAUDE.md"
                        'i' -> "nostalgic"
                        'h' -> "RealBurst"
                        'g' -> "Recommend"
                        'f' -> "Messaging"
                        'e' -> "Calculate"
                        'd' -> "hierarchy"
                        'c' -> "terminate"
                        'b' -> "non-commercial"
                        'a' -> "PedroFlores199"
                        '9' -> "Re-architected"
                        '8' -> "ONCE-webOS.ipk"
                        '7' -> "com.finnmglas."
                        '6' -> "phil-livefront"
                        '5' -> "dineshsoudagar"
                        '4' -> "Airhand_0.5.3_"
                        '3' -> "Airhand_0.5.4_"
                        '2' -> "Airhand_0.5.5_"
                        '1' -> "Airhand_0.5.6_"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim110Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ê' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "fewer"
                        'L' -> "Under"
                        'K' -> "Pause"
                        'J' -> "Reset"
                        'I' -> "work."
                        'H' -> "means"
                        'G' -> "newly"
                        'F' -> "DiAuto"
                        'E' -> "Monica"
                        'D' -> "Models"
                        'C' -> "hourly"
                        'B' -> "v1.0.3"
                        'A' -> "rework"
                        'z' -> "offset"
                        'y' -> "kotlin"
                        'x' -> "Order52"
                        'w' -> "CarLink"
                        'v' -> "spectrum"
                        'u' -> "MAA-Meow"
                        't' -> "distance"
                        's' -> "xdtianyu"
                        'r' -> "karasevm"
                        'q' -> "khaled-0"
                        'p' -> "tricking"
                        'o' -> "Excluded"
                        'n' -> "Tiramisu"
                        'm' -> "TIRAMISU"
                        'l' -> "Workflow"
                        'k' -> "resuming"
                        'j' -> "Training"
                        'i' -> "Fparency"
                        'h' -> "BREAKING"
                        'g' -> "tooltips"
                        'f' -> "Restrict"
                        'e' -> "obsolete"
                        'd' -> "Execution"
                        'c' -> "Telemetry"
                        'b' -> "suspended"
                        'a' -> "according"
                        '9' -> "watermark"
                        '8' -> "certified"
                        '7' -> "tun2socks"
                        '6' -> "servicing"
                        '5' -> "exploring"
                        '4' -> "Suggestions"
                        '3' -> "responsibility"
                        '2' -> "steering-wheel"
                        '1' -> "IllegalArgumentException"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim109Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'É' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "root."
                        'L' -> "card."
                        'K' -> "Miuix"
                        'J' -> "v0.3.0"
                        'I' -> "safely"
                        'H' -> "ignore"
                        'G' -> "v2.1.1"
                        'F' -> "AppOps"
                        'E' -> "keyword"
                        'D' -> "consent"
                        'C' -> "flicker"
                        'B' -> "Turning"
                        'A' -> "shizuku"
                        'z' -> "OpalCast"
                        'y' -> "Clon1998"
                        'x' -> "OpalDesk"
                        'w' -> "lac-tool"
                        'v' -> "Miuzarte"
                        'u' -> "classific"
                        't' -> "inventory"
                        's' -> "redundant"
                        'r' -> "resilient"
                        'q' -> "jrthwlate"
                        'p' -> "Injection"
                        'o' -> "ScrcpyFor"
                        'n' -> "superisuer"
                        'm' -> "MacroDroid"
                        'l' -> "LibreWrist"
                        'k' -> "AutoRotate"
                        'j' -> "RearCharge"
                        'i' -> "yshalsager"
                        'h' -> "aliernfrog"
                        'g' -> "ColorBlendr"
                        'f' -> "DataSimTile"
                        'e' -> "v0.8.3-app-"
                        'd' -> "Restrictions"
                        'b' -> "DuoFold-0.6.1-"
                        'a' -> "CubClone-0.7.0-"
                        '9' -> "CubClone-0.7.1-"
                        '8' -> "CubClone-0.8.0-"
                        '7' -> "v0.3.0...v0.4.0"
                        '6' -> "v0.8.3-app-x86-"
                        '5' -> "v0.2.0...v0.3.0"
                        '4' -> "CubClone-0.8.1-"
                        '3' -> "L-0.15.11-r98.apk"
                        '2' -> "RearCharge-1.3.7-"
                        '1' -> "SYSTEM_EXEMPT_FROM_SUSPENSION"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim108Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'È' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "fills"
                        'L' -> "F.exe"
                        'K' -> "shape"
                        'J' -> "Known"
                        'I' -> "Stash"
                        'H' -> "Tasks"
                        'G' -> "Cursor"
                        'F' -> "Viewer"
                        'E' -> "Reduce"
                        'D' -> "v1.2.1"
                        'C' -> "v1.2.2"
                        'B' -> "filen-"
                        'A' -> "sizing"
                        'z' -> "SukiSU"
                        'y' -> "tapped"
                        'x' -> "flavor"
                        'w' -> "LanLink"
                        'v' -> "Netflix"
                        'u' -> "thermal"
                        't' -> "Gesture"
                        's' -> "Emulator"
                        'r' -> "patience"
                        'q' -> "Increase"
                        'p' -> "ignoring"
                        'o' -> "yurtpage"
                        'n' -> "ensuring"
                        'm' -> "modifying"
                        'l' -> "fanyang89"
                        'k' -> "antivirus"
                        'j' -> "lihenggui"
                        'i' -> "Introduce"
                        'h' -> "arbitrary"
                        'g' -> "RenderThread"
                        'f' -> "RecyclerView"
                        'e' -> "drago-bit-main"
                        'd' -> "shocklateboy92"
                        'c' -> "X25519MLKEM768"
                        'b' -> "FrankHan052176"
                        'a' -> "RELEASE-v6.4.7"
                        '9' -> "RELEASE-v6.4.8"
                        '8' -> "RELEASE-v6.4.9"
                        '7' -> "RELEASE-v6.5.0"
                        '6' -> "eglSwapBuffers"
                        '5' -> "SurfaceTexture"
                        '4' -> "v2.4.1...v2.5.0"
                        '3' -> "lazer...2026.921.0-lazer"
                        '2' -> "a-4b3b-9bac-c2fa6fd6e857"
                        '1' -> "coreline-v1.4.5...coreline-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim107Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Æ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "codec"
                        'L' -> "Pixiv"
                        'K' -> "Tools"
                        'J' -> "rotate"
                        'I' -> "Review"
                        'H' -> "giving"
                        'G' -> "Speech"
                        'F' -> "tuning"
                        'E' -> "v1.6.0"
                        'D' -> "v1.5.0"
                        'C' -> "haptic"
                        'B' -> "Bugfix"
                        'A' -> "wized2"
                        'z' -> "just_an"
                        'y' -> "contain"
                        'x' -> "HookEcho"
                        'w' -> "revamped"
                        'v' -> "Shortcut"
                        'u' -> "Currency"
                        't' -> "a-inator"
                        's' -> "mslalith"
                        'r' -> "Perangkat"
                        'q' -> "WakeOnLan"
                        'p' -> "once-home"
                        'o' -> "upgrading"
                        'n' -> "boundaries"
                        'm' -> "attempting"
                        'l' -> "perangkat."
                        'k' -> "upgrading."
                        'j' -> "OneBusAway"
                        'i' -> "metzger100"
                        'h' -> "zaneschepke"
                        'g' -> "efficiently"
                        'f' -> "onebusaway-"
                        'e' -> "Florianisme"
                        'd' -> "amrhossamdev"
                        'c' -> "DenserMeerkat"
                        'b' -> "prathameshmm02"
                        'a' -> "getblancvpn.com"
                        '9' -> "TizenTubeCobalt"
                        '8' -> "RohitKushvaha01"
                        '7' -> "G-and-Tablet.apk"
                        '6' -> "PodTide-0.4.2.apk"
                        '5' -> "PodTide-0.4.4.apk"
                        '4' -> "PodTide-0.5.0.apk"
                        '3' -> "PodTide-0.5.1.apk"
                        '2' -> "muhammadbahaa2001"
                        '1' -> "ONCE-macos-intel.dmg"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim106Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 61 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Å' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'Z' -> "marks"
                        'Y' -> "Sleep"
                        'X' -> "icon."
                        'W' -> "Jment"
                        'V' -> "Sound"
                        'U' -> "exact"
                        'T' -> "plans"
                        'S' -> "Steam"
                        'R' -> "Force"
                        'Q' -> "Power"
                        'P' -> "final"
                        'O' -> "Patch"
                        'N' -> "merge"
                        'M' -> "Play."
                        'L' -> "minute"
                        'K' -> "unable"
                        'J' -> "pixels"
                        'I' -> "Living"
                        'H' -> "Expand"
                        'G' -> "usable"
                        'F' -> "become"
                        'E' -> "Yandex"
                        'D' -> "tweaks"
                        'C' -> "scoped"
                        'B' -> "beta.2"
                        'A' -> "CarDeck"
                        'z' -> "Antunes"
                        'y' -> "boxlore"
                        'x' -> "slopify"
                        'w' -> "Parfait"
                        'v' -> "Fastlane"
                        'u' -> "Spoofing"
                        't' -> "solution"
                        's' -> "resizing"
                        'r' -> "standing"
                        'q' -> "deferred"
                        'p' -> "Collapse"
                        'o' -> "Technical"
                        'n' -> "paragraph"
                        'm' -> "excluding"
                        'l' -> "ViewModel"
                        'k' -> "Tachiyomi"
                        'j' -> "Simulator"
                        'i' -> "Roguelike"
                        'h' -> "difficult"
                        'g' -> "downgrade"
                        'f' -> "arguments"
                        'e' -> "megacubo.tv"
                        'd' -> "ENCOUNTERED"
                        'c' -> "TextureView"
                        'b' -> "acquisition"
                        'a' -> "rickythefox"
                        '9' -> "v-1.0.0.apk"
                        '8' -> "com.doujin."
                        '7' -> "www.reddit.com"
                        '6' -> "brave-core-ios-1.104.11."
                        '5' -> "dsh-bem-creator-1.7.5.tgz"
                        '4' -> "x.fershani.byebyedpi.plus"
                        '3' -> "dev-v0.0.60...dev-v0.0.61"
                        '2' -> "dev-v0.0.63...dev-v0.0.64"
                        '1' -> "dev-v0.0.64...dev-v0.0.65"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim105Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ä' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "drops"
                        'L' -> "Photo"
                        'K' -> "Dolby"
                        'J' -> "Songs"
                        'I' -> "Philips"
                        'H' -> "tagging"
                        'G' -> "MagicOS"
                        'F' -> "Shuffle"
                        'E' -> "malware"
                        'D' -> "Content"
                        'C' -> "capsule"
                        'B' -> "approve"
                        'A' -> "usually"
                        'z' -> "MaaCore"
                        'y' -> "rewrote"
                        'x' -> "ringing"
                        'w' -> "Thermal"
                        'v' -> "Command"
                        'u' -> "helping"
                        't' -> "learned"
                        's' -> "whisper"
                        'r' -> "Bramble"
                        'q' -> "AdGuard"
                        'p' -> "Flipper"
                        'o' -> "Gopeed-"
                        'n' -> "Dropbox"
                        'm' -> "Atrafon"
                        'l' -> "SillyTavern"
                        'k' -> "eligibility"
                        'j' -> "Synchronize"
                        'i' -> "Temperature"
                        'h' -> "DecentPaste"
                        'g' -> "incremental"
                        'f' -> "Harvester57"
                        'e' -> "WildKernels"
                        'd' -> "Transcribro"
                        'c' -> "instruction"
                        'b' -> "rectangular"
                        'a' -> "Progressive"
                        '9' -> "cherry-pick"
                        '8' -> "autojs6.com"
                        '7' -> "Persistence"
                        '6' -> "appropriate"
                        '5' -> "com.deepseek.harness.beta"
                        '4' -> "DecentPaste_0.8.1_x64.dmg"
                        '3' -> "Gtamp-via-proofsign-drop-"
                        '2' -> "lazer...2026.1215.0-lazer"
                        '1' -> "GL_EXT_clip_cull_distance"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim104Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ã' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Dutch"
                        'L' -> "eadds"
                        'K' -> "toast"
                        'J' -> "These"
                        'I' -> "party"
                        'H' -> "noise"
                        'G' -> "lower"
                        'F' -> "force"
                        'E' -> "Which"
                        'D' -> "dates"
                        'C' -> "I-ads-"
                        'B' -> "Family"
                        'A' -> "locking"
                        'z' -> "retired"
                        'y' -> "shadows"
                        'x' -> "eMudhra"
                        'w' -> "Sign-in"
                        'v' -> "Verific"
                        'u' -> "respond"
                        't' -> "trailer"
                        's' -> "anytime"
                        'r' -> "silence"
                        'q' -> "exposed"
                        'p' -> "ignores"
                        'o' -> "Confirm"
                        'n' -> "pasting"
                        'm' -> "proprietary"
                        'l' -> "chr_0037_minghe"
                        'k' -> "go.aftvnews.com"
                        'j' -> "x.nisaka520.jev"
                        'i' -> "diveshpatil9104"
                        'h' -> "Myth-Prometheus"
                        'g' -> "v1.5.0...v1.6.0"
                        'f' -> "Nyora-2.7.1.apk"
                        'e' -> "v0.7.0...v0.7.1"
                        'd' -> "horus-1.0.3.apk"
                        'c' -> "horus-1.0.4.apk"
                        'b' -> "horus-1.2.1.apk"
                        'a' -> "v2.5.1...v2.5.2"
                        '9' -> "v2.5.2...v2.6.0"
                        '8' -> "v2.6.0...v2.6.1"
                        '7' -> "PREF_BLOCK_UNKNOWN_PRIVATE"
                        '6' -> "Aster-Mail-1.0.45-full.apk"
                        '5' -> "Aster-Mail-1.0.46-full.apk"
                        '4' -> "Aster-Mail-1.0.47-full.apk"
                        '3' -> "Aster-Mail-1.0.48-full.apk"
                        '2' -> "Aster-Mail-1.0.49-full.apk"
                        '1' -> "Hls.Events.BUFFER_APPENDED"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim103Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Â' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "guest"
                        'L' -> "flags"
                        'K' -> "alpha"
                        'J' -> "drive"
                        'I' -> "paste"
                        'H' -> "cause"
                        'G' -> "v1.0.6"
                        'F' -> "person"
                        'E' -> "sqlpxc"
                        'D' -> "v0.6.0"
                        'C' -> "v1.3.1"
                        'B' -> "worlds"
                        'A' -> "narrow"
                        'z' -> "arrows"
                        'y' -> "enough"
                        'x' -> "SQLite"
                        'w' -> "circle"
                        'v' -> "Branch"
                        'u' -> "finger"
                        't' -> "navbar"
                        's' -> "scheme"
                        'r' -> "insets"
                        'q' -> "schema"
                        'p' -> "Handle"
                        'o' -> "v1.3.3...v1.3.4"
                        'n' -> "v3.1.0...v3.1.1"
                        'm' -> "v2.4.3...v2.4.4"
                        'l' -> "v0.6.1...v0.6.2"
                        'k' -> "v0.6.2...v0.6.3"
                        'j' -> "v1.5.0...v1.5.1"
                        'i' -> "v0.2.0...v0.2.1"
                        'h' -> "t-x64-1.8.0.msi"
                        'g' -> "v1.5.8...v1.5.9"
                        'f' -> "v2.7.1...v2.8.0"
                        'e' -> "v4.3.0...v4.4.0"
                        'd' -> "v0.1.2...v0.1.3"
                        'c' -> "v0.1.3...v0.1.4"
                        'b' -> "v0.5.1...v0.5.2"
                        'a' -> "green-green-avk"
                        '9' -> "WriteNoResponse"
                        '8' -> "v0.3.5...v0.3.6"
                        '7' -> "udhaykumarbala."
                        '6' -> "v2.4.1...v2.4.2"
                        '5' -> "v0.7.7...v0.7.8"
                        '4' -> "v1.6.2...v1.6.3"
                        '3' -> "E-x64-2.2.0.App"
                        '2' -> "t-x64-2.2.0.zip"
                        '1' -> "MIXER_BEHAVIOR_BIT_PERFECT"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim102Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Á' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "asome"
                        'L' -> "stack"
                        'K' -> "relay"
                        'J' -> "self-"
                        'I' -> "jthis"
                        'H' -> "emoji"
                        'G' -> "strip"
                        'F' -> "might"
                        'E' -> "blank"
                        'D' -> "accept"
                        'C' -> "Public"
                        'B' -> "soniqo"
                        'A' -> "NexHub"
                        'z' -> "Refract"
                        'y' -> "Yumeiro"
                        'x' -> "Blorple"
                        'w' -> "AniPlay"
                        'v' -> "Dhizuku"
                        'u' -> "Aries-AI"
                        't' -> "si-klyde"
                        's' -> "EditNote"
                        'r' -> "v1.0.6.0"
                        'q' -> "v0.1.218"
                        'p' -> "Stickers"
                        'o' -> "Dantotsu"
                        'n' -> "football"
                        'm' -> "SwiftSense"
                        'l' -> "historical"
                        'k' -> "INSTALL.md"
                        'j' -> "y-pager-demo"
                        'i' -> "KTM-Nav-GEN3"
                        'h' -> "arunnechully"
                        'g' -> "sthrnilshaaa"
                        'f' -> "Slopify-0.1.218-"
                        'e' -> "org.jlleitschuh."
                        'd' -> "REQUIRES_USER_CONFIRMATION"
                        'c' -> "BEM-Tools-1.7.5-win-x64.zip"
                        'b' -> "v1.12.0-beta...v1.13.0-beta"
                        'a' -> "com.scariflabs.horus_10.apk"
                        '9' -> "com.deepseek.harness.compat"
                        '8' -> "e79d7eb18a289687c73e1e4c0cd"
                        '7' -> "DecentPaste_0.8.1_amd64.App"
                        '6' -> "DecentPaste_0.8.1_amd64.deb"
                        '5' -> "jcherry-pick-8-22-2-48831d7"
                        '4' -> "jcherry-pick-8-24-1-1cf24e5"
                        '3' -> "SPLITCOMPAT_EMULATION_ERROR"
                        '2' -> "CERTIFICATE-FINGERPRINTS.txt"
                        '1' -> "KEvent.FLAG_WINDOW_IS_OBSCURED"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim101Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'À' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "comic"
                        'L' -> "v1.8.0"
                        'K' -> "Motion"
                        'J' -> "Maglev"
                        'I' -> "Movies"
                        'H' -> "filled"
                        'G' -> "moment"
                        'F' -> "Planet"
                        'E' -> "minSdk"
                        'D' -> "canvas"
                        'C' -> "shelves"
                        'B' -> "NEORUAA"
                        'A' -> "bounded"
                        'z' -> "physics"
                        'y' -> "binding"
                        'x' -> "Backend"
                        'w' -> "posters"
                        'v' -> "Portugu"
                        'u' -> "excited"
                        't' -> "niuhuan"
                        's' -> "merging"
                        'r' -> "brought"
                        'q' -> "autosave"
                        'p' -> "Balanced"
                        'o' -> "frontend"
                        'n' -> "xiaoyvyv"
                        'm' -> "Included"
                        'l' -> "compromise"
                        'k' -> "typography"
                        'j' -> "Visibility"
                        'i' -> "StudyOnTV-"
                        'h' -> "GuoXiCheng"
                        'g' -> "applicable"
                        'f' -> "Metrodroid"
                        'e' -> "Categorize"
                        'd' -> "Restricted"
                        'c' -> "identified"
                        'b' -> "Processing"
                        'a' -> "klaviartur"
                        '9' -> "indefinitely"
                        '8' -> "EXPERIMENTAL"
                        '7' -> "librera.mobi"
                        '6' -> "v1.5.9...v1.5.10"
                        '5' -> "v1.9.0...v1.10.0"
                        '4' -> "MaaMeow-v0.30.2-"
                        '3' -> "gemini-2.5-flash"
                        '2' -> "vibrant-reindeer"
                        '1' -> "PromoCardHomeComponent.proto"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim100Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¾' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "L.apk"
                        'L' -> "Clash"
                        'K' -> "power"
                        'J' -> "month"
                        'I' -> "Detail"
                        'H' -> "Albums"
                        'G' -> "Series"
                        'F' -> "passes"
                        'E' -> "reason"
                        'D' -> "parent"
                        'C' -> "drafts"
                        'B' -> "avatar"
                        'A' -> "Gtamps"
                        'z' -> "Finally"
                        'y' -> "routine"
                        'x' -> "Concord"
                        'w' -> "v0.11.0"
                        'v' -> "fetches"
                        'u' -> "starred"
                        't' -> "popular"
                        's' -> "Context"
                        'r' -> "modific"
                        'q' -> "navigate"
                        'p' -> "deployed"
                        'o' -> "eligible"
                        'n' -> "waveform"
                        'm' -> "Reverted"
                        'l' -> "Autofill"
                        'k' -> "distinct"
                        'j' -> "Artifacts"
                        'i' -> "geekttrss"
                        'h' -> "vmemeband"
                        'g' -> "nostalre-"
                        'f' -> "droid-mcp"
                        'e' -> "Myth-Hera"
                        'd' -> "AutoSlide"
                        'c' -> "waveforms"
                        'b' -> "privilege"
                        'a' -> "Forbidden"
                        '9' -> "MTwitchTV"
                        '8' -> "decisions"
                        '7' -> "headsets."
                        '6' -> "FineFindus"
                        '5' -> "Consistent"
                        '4' -> "aniyomiorg"
                        '3' -> "Repositories"
                        '2' -> "CONTROL_AE_MODE_ON_AUTO_FLASH"
                        '1' -> "M_Translucent_NoTitleBar_Full"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim99Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '½' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "saver"
                        'L' -> "waits"
                        'K' -> "Input"
                        'J' -> "Usque"
                        'I' -> "Space"
                        'H' -> "refer"
                        'G' -> "Hcrowd"
                        'F' -> "notate"
                        'E' -> "Canvas"
                        'D' -> "unread"
                        'C' -> "worker"
                        'B' -> "fast4x"
                        'A' -> "dsh-go"
                        'z' -> "calmer"
                        'y' -> "losing"
                        'x' -> "corner"
                        'w' -> "trying"
                        'v' -> "HapeLee"
                        'u' -> "testers"
                        't' -> "MiLinkNFC"
                        's' -> "Travis-ci"
                        'r' -> "Submarine"
                        'q' -> "BaltiApps"
                        'p' -> "brand-new"
                        'o' -> "resolving"
                        'n' -> "Invidious"
                        'm' -> "FolkPatch"
                        'l' -> "Lifecycle"
                        'k' -> "submitted"
                        'j' -> "embedding"
                        'i' -> "Integrity"
                        'h' -> "v1.2.11...v1.2.12"
                        'g' -> "i-Lite-v0.5.0.apk"
                        'f' -> "i-Full-v0.5.0.apk"
                        'e' -> "testDebugUnitTest"
                        'd' -> "v3.11.0...v3.11.1"
                        'c' -> "v0.17.0...v0.17.1"
                        'b' -> "v0.17.1...v0.17.2"
                        'a' -> "v0.17.2...v0.17.3"
                        '9' -> "v0.17.3...v0.17.4"
                        '8' -> "v0.13.0...v0.14.0"
                        '7' -> "v0.14.0...v0.15.0"
                        '6' -> "DeferredComponent"
                        '5' -> "DecentPaste_0.8.1_aarch64.dmg"
                        '4' -> "afd25db73acc4576447df9b1fedd4"
                        '3' -> "java.lang.NoClassDefFoundError"
                        '2' -> "SPLITCOMPAT_VERIFICATION_ERROR"
                        '1' -> "ACTIVE_SESSIONS_LIMIT_EXCEEDED"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim98Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¼' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Manga"
                        'L' -> "reply"
                        'K' -> "shots"
                        'J' -> "x.com"
                        'I' -> "resize"
                        'H' -> "porter"
                        'G' -> "anymore"
                        'F' -> "product"
                        'E' -> "Obooman"
                        'D' -> "airhand"
                        'C' -> "External"
                        'B' -> "nanoMuse"
                        'A' -> "relative"
                        'z' -> "Myzel394"
                        'y' -> "eliminate"
                        'x' -> "Diffusion"
                        'w' -> "reduction"
                        'v' -> "described"
                        'u' -> "Hardening"
                        't' -> "AGENTS.md"
                        's' -> "er-2.9.2-"
                        'r' -> "YasserNull"
                        'q' -> "bootloader"
                        'p' -> "passphrase"
                        'o' -> "definition"
                        'n' -> "Dictionary"
                        'm' -> "Standalone"
                        'l' -> "definitions"
                        'k' -> "sensitivity"
                        'j' -> "E-amd64.deb"
                        'i' -> "PasteFerry-"
                        'h' -> "aquamarine5"
                        'g' -> "FreeMyTV.apk"
                        'f' -> "utkarshdalal"
                        'e' -> "NovelDokusha"
                        'd' -> "nanihadesuka"
                        'c' -> "Panda-1.2.17-"
                        'b' -> "f-v2026.11.28-"
                        'a' -> "Airhand_0.5.7_"
                        '9' -> "legado-with-MD3"
                        '8' -> "com.fgl27.twitch"
                        '7' -> "top.jast.miracast"
                        '6' -> "ChaoxingSignFaker"
                        '5' -> "dl.moyerzhang.com"
                        '4' -> "aniruddha-adhikary"
                        '3' -> "mpv.xiuzhentang.com"
                        '2' -> "MANAGE_EXTERNAL_STORAGE"
                        '1' -> "Airhand_0.5.7_macos-x64.dmg"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim97Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¸' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "hides"
                        'L' -> "asked"
                        'K' -> "drawn"
                        'J' -> "carry"
                        'I' -> "reload"
                        'H' -> "Bypass"
                        'G' -> "Online"
                        'F' -> "shizzi"
                        'E' -> "Sports"
                        'D' -> "survive"
                        'C' -> "Secozzi"
                        'B' -> "cluster"
                        'A' -> "depends"
                        'z' -> "rollout"
                        'y' -> "numeric"
                        'x' -> "protect"
                        'w' -> "Loading"
                        'v' -> "decided"
                        'u' -> "blurred"
                        't' -> "precise"
                        's' -> "passkey"
                        'r' -> "clarity"
                        'q' -> "accepts"
                        'p' -> "shutter"
                        'o' -> "Gallery"
                        'n' -> "pyamsoft"
                        'm' -> "Verdroid"
                        'l' -> "DevPulse"
                        'k' -> "w-Keeper"
                        'j' -> "Computer"
                        'i' -> "VoskLiveSub"
                        'h' -> "bili2233.cn"
                        'g' -> "vdtu-react-"
                        'f' -> "OpenDTU-App"
                        'e' -> "tsukasa1014"
                        'd' -> "scarif-labs"
                        'c' -> "attribution"
                        'b' -> "distributed"
                        'a' -> "ComicSparks"
                        '9' -> "Recognition"
                        '8' -> "Cfrontier.app"
                        '7' -> "Myth-Poseidon"
                        '6' -> "AnsahMohammad"
                        '5' -> "administrator"
                        '4' -> "b15c5f6b703124b42a23adcac39bc8a"
                        '3' -> "a41-017e-4fd5-b447-3165ca277a79"
                        '2' -> "v0.7.15-alpha01...v0.8.0-alpha04"
                        '1' -> "flnjeochbgpaipiofdjmoijaeooemhka"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim96Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'µ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "retry"
                        'L' -> "delay"
                        'K' -> "picks"
                        'J' -> "WebUI"
                        'I' -> "Adding"
                        'H' -> "socket"
                        'G' -> "signal"
                        'F' -> "rather"
                        'E' -> "hermes-"
                        'D' -> "Owlmic-"
                        'C' -> "strumok"
                        'B' -> "halifox"
                        'A' -> "Glasmio"
                        'z' -> "isolate"
                        'y' -> "edition"
                        'x' -> "Kototoro"
                        'w' -> "rejected"
                        'v' -> "Handling"
                        'u' -> "suggests"
                        't' -> "register"
                        'r' -> "StashFlow"
                        'q' -> "trierarch"
                        'p' -> "i_toolbox"
                        'o' -> "RohitAg13"
                        'n' -> "temporary"
                        'm' -> "instalaci"
                        'l' -> "SanmerApps"
                        'k' -> "uloggd.apk"
                        'j' -> "rebelonion"
                        'i' -> "onuralpszr"
                        'h' -> "K.pt-BR.md"
                        'g' -> "m-1.29.11-"
                        'f' -> "samyak2403"
                        'e' -> "Thumbnails"
                        'd' -> "TokenScript"
                        'c' -> "RECOMMENDED"
                        'b' -> "QuietForge7294"
                        'a' -> "JustForEducate"
                        '9' -> "bcprov-jdk18on"
                        '8' -> "E-x64-2.2.0.tar.gz"
                        '7' -> "MODULE_UNAVAILABLE"
                        '6' -> "Slopify-0.1.218.ipa"
                        '5' -> "Slopify-0.1.218.apk"
                        '4' -> "Slopify.0.1.218.exe"
                        '3' -> "GHSA-626p-fpm4-c2xp"
                        '2' -> "cf33499e39717a504beea23ebcce09b4"
                        '1' -> "G-ai-to-the-edge-with-medgemma-2"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim95Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '²' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "holds"
                        'L' -> "Setup"
                        'K' -> "Light"
                        'J' -> "Mihomo"
                        'I' -> "v0.1.0"
                        'H' -> "unless"
                        'G' -> "google"
                        'F' -> "begati"
                        'E' -> "RyensX"
                        'D' -> "Omarchy"
                        'C' -> "Mindful"
                        'B' -> "KeyPass"
                        'A' -> "english"
                        'z' -> "bromite"
                        'y' -> "compile"
                        'x' -> "respect"
                        'w' -> "EchoFlow"
                        'v' -> "BandLock"
                        'u' -> "v1.29.11"
                        't' -> "worktree"
                        's' -> "OriginOS"
                        'r' -> "BobbyESP"
                        'q' -> "identical"
                        'p' -> "conflicts"
                        'o' -> "Adventure"
                        'n' -> "KKRainbow"
                        'm' -> "releasing"
                        'l' -> "retrieval"
                        'k' -> "t-x64.zip"
                        'j' -> "Analytics"
                        'i' -> "hardcoded"
                        'h' -> "primarily"
                        'g' -> "Wallpaper"
                        'f' -> "recognised"
                        'e' -> "containing"
                        'd' -> "CallerInfo"
                        'c' -> "immaghzbad"
                        'b' -> "Additional"
                        'a' -> "gUtilities"
                        '9' -> "gSyncthing"
                        '8' -> "comparison"
                        '7' -> "DuckDuckGo"
                        '6' -> "CodeAssist"
                        '5' -> "felipenalves"
                        '4' -> "OpenAppsLabs"
                        '3' -> "id6744321968"
                        '2' -> "Under-the-hood"
                        '1' -> "GHSA-q6pm-rh93-9hr5"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim94Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¯' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "home-"
                        'L' -> "files"
                        'K' -> "Rve27"
                        'J' -> "oCode"
                        'I' -> "iPadOS"
                        'H' -> "Button"
                        'G' -> "v2.2.0"
                        'F' -> "almost"
                        'E' -> "venera"
                        'D' -> "Magisk"
                        'C' -> "Deutsch"
                        'B' -> "viothub"
                        'A' -> "symbols"
                        'z' -> "Session"
                        'y' -> "overlap"
                        'x' -> "BiliTools"
                        'w' -> "WorkBuddy"
                        'v' -> "separator"
                        'u' -> "introduce"
                        't' -> "wagenknecht"
                        's' -> "fbarthelery"
                        'r' -> "firmium.apk"
                        'q' -> "me.pompel.e"
                        'p' -> "LeafFlasher"
                        'o' -> "piko-1.8.0-"
                        'n' -> "Introducing"
                        'm' -> "viothub.dmg"
                        'l' -> "AngelAuraMC"
                        'k' -> "t-amd64.zip"
                        'j' -> "id6450932949"
                        'i' -> "t-x64-2.2.0-"
                        'h' -> "Heartwarming"
                        'g' -> "RECORD_AUDIO"
                        'f' -> "call-gate-app"
                        'e' -> "Basara2Heroes"
                        'd' -> "UndeadWallpaper"
                        'c' -> "v1.0.1...v1.0.2"
                        'b' -> "v4.2.0...v4.2.1"
                        'a' -> "v2.0.1...v2.0.2"
                        '9' -> "PedroFlores199."
                        '8' -> "v2.0.2...v2.0.3"
                        '7' -> "v2.2.0...v2.2.1"
                        '6' -> "inconsistencies"
                        '5' -> "v1.8.0...v1.8.1"
                        '4' -> "reproducibility"
                        '3' -> "NavigatorGen3-R78.apk"
                        '2' -> "droidputer-v0.0.9.apk"
                        '1' -> "OshiLibcFunctionsStub"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim93Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¬' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Intel"
                        'L' -> "column"
                        'K' -> "RiPlay"
                        'J' -> "Hotspot"
                        'I' -> "Archive"
                        'H' -> "console"
                        'G' -> "Spectra"
                        'F' -> "MovTery"
                        'E' -> "zyrouge"
                        'D' -> "Amethyst"
                        'C' -> "expected"
                        'B' -> "simplify"
                        'A' -> "MetaMask"
                        'z' -> "snackbar"
                        'y' -> "Category"
                        'x' -> "FuseHide"
                        'w' -> "brevityA"
                        'v' -> "tazztone"
                        'u' -> "Flowseal"
                        't' -> "Tryptify"
                        's' -> "portfolio"
                        'r' -> "pantallas"
                        'q' -> "OmarchyTV"
                        'p' -> "tethering"
                        'o' -> "com.oplus."
                        'n' -> "xXRoxXeRXx"
                        'm' -> "affiliated"
                        'l' -> "x-Play.apk"
                        'k' -> "x-FOSS.apk"
                        'j' -> "oepniothub"
                        'i' -> "a-ghorbani"
                        'h' -> "XiaoTong6666"
                        'g' -> "Dedicatus546"
                        'f' -> "dev.filmroom"
                        'e' -> "tianxing-ovo"
                        'd' -> "com.gentv.tv"
                        'c' -> "Amethyst.apk"
                        'b' -> "Suflyor-0.29-"
                        'a' -> "x696c757a696f"
                        '9' -> "HuangAntimony"
                        '8' -> "trizano-carbon"
                        '7' -> "DnsOverHttpsMode"
                        '6' -> "FXtreme-v1.17.0-"
                        '5' -> "org.bouncycastle"
                        '4' -> "supermonster003."
                        '3' -> "v0.12.0...v0.12.1"
                        '2' -> "Owlmic-Setup-1.2.0.exe"
                        '1' -> "simplified-foxmmm-2-0-2"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim92Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '©' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "TikTok"
                        'L' -> "Bridge"
                        'K' -> "xlollx"
                        'J' -> "dsh-go-"
                        'I' -> "skipped"
                        'H' -> "Whisper"
                        'G' -> "silicon"
                        'F' -> "yt-auto"
                        'E' -> "rowspan"
                        'D' -> "DDienste"
                        'C' -> "AirBeats"
                        'B' -> "abs_wear"
                        'A' -> "snapshot"
                        'z' -> "GamePort"
                        'y' -> "Shroudly"
                        'x' -> "clipious"
                        'w' -> "metamask-"
                        'v' -> "ZG0704666"
                        'u' -> "LiteRT-LM"
                        't' -> "benchmark"
                        's' -> "integrity"
                        'r' -> "ByeByeDPI"
                        'q' -> "nanguaguag"
                        'p' -> "CallShield"
                        'o' -> "DroidSpaces"
                        'n' -> "Incremental"
                        'm' -> "uRepository"
                        'l' -> "MaethorNaur"
                        'k' -> "bulwarkmail"
                        'j' -> "lukasbaxter"
                        'i' -> "TacoTheDank"
                        'h' -> "BandLock.apk"
                        'g' -> "pocketpal-ai"
                        'f' -> "TouchTechClub"
                        'e' -> "org.citra.emu"
                        'd' -> "LibertyTunnel"
                        'c' -> "com.henry.app"
                        'b' -> "K-Artificial-"
                        'a' -> "x-FOSS-v7a.apk"
                        '9' -> "adityawarmanfw"
                        '8' -> "decision-log.md"
                        '7' -> "v0.2.95-845c6ef"
                        '6' -> "salasxchristian"
                        '5' -> "hollowshiroyuki"
                        '4' -> "adityavardhansharma"
                        '3' -> "corefetch.siwane.xyz"
                        '2' -> "Slopify.Setup.0.1.218.exe"
                        '1' -> "yionParser._parseClashYaml"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim91Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¨' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "mux-pod"
                        'L' -> "adebnar"
                        'K' -> "symphony"
                        'J' -> "LeanType"
                        'I' -> "Kdateapp"
                        'H' -> "ISOdroid"
                        'G' -> "benv-app"
                        'F' -> "Detection"
                        'E' -> "scenarios"
                        'D' -> "citra-emu"
                        'C' -> "Minecraft"
                        'B' -> "downtify-"
                        'A' -> "Habitized"
                        'z' -> "Bitwarden"
                        'y' -> "Lemkinator"
                        'x' -> "Cuong-Tran"
                        'w' -> "metrodroid"
                        'v' -> "bramble_sh"
                        'u' -> "k-app-lock"
                        't' -> "MoviePilot"
                        's' -> "gopeed.com"
                        'r' -> "shaunkleyn"
                        'q' -> "Intelligent"
                        'p' -> "strumok-app"
                        'o' -> "ClipCascade"
                        'n' -> "HmnDev-Tech"
                        'm' -> "Itsmechinmoy"
                        'l' -> "kamaravichow"
                        'k' -> "javiersantos"
                        'j' -> "yellowbluesky"
                        'i' -> "tv.afnon.home"
                        'h' -> "tetherfusenet"
                        'g' -> "PixivforMuzei3"
                        'f' -> "Aster-Mail.apk"
                        'e' -> "ShizuCoreFetch"
                        'd' -> "collectAsState"
                        'c' -> "antigravity.apk"
                        'b' -> "www.coolapk.com"
                        'a' -> "horus-1.2.2.apk"
                        '9' -> "DattatreyaReddy"
                        '8' -> "Mahdi-mortazavi"
                        '7' -> "UPSIDE_DOWN_CAKE"
                        '6' -> "Florian-Sabonchi"
                        '5' -> "VANILLA_ICE_CREAM"
                        '4' -> "git.rebelonion.dev"
                        '3' -> "Amethyst-Debug.apk"
                        '2' -> "com.diffplug.spotless"
                        '1' -> "Satsumaassortativemating71"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim90Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¦' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "NyanTV"
                        'L' -> "lamarios"
                        'K' -> "EasyTier"
                        'J' -> "joystick"
                        'I' -> "rodrig20"
                        'H' -> "picguard"
                        'G' -> "ko-fi.com"
                        'F' -> "syncthing"
                        'E' -> "RvKernel-"
                        'D' -> "youniaogu"
                        'C' -> "moezakura"
                        'B' -> "amznkiller"
                        'A' -> "huffSamuel"
                        'z' -> "ahnafnafee"
                        'y' -> "akaMrNagar"
                        'x' -> "venera-app"
                        'w' -> "EdGeraghty"
                        'v' -> "ZhanZiyuan"
                        'u' -> "RasmusKoit"
                        't' -> "SuhasDissa"
                        's' -> "alexdremov"
                        'r' -> "Aliothmoon"
                        'q' -> "fafarunner"
                        'p' -> "KernelPatch"
                        'o' -> "Chromasmith"
                        'n' -> "ccch1mneyyy"
                        'm' -> "Environment"
                        'l' -> "carlelieser"
                        'k' -> "Variable-ind"
                        'j' -> "A-Code-Space"
                        'i' -> "indranilbhuin"
                        'h' -> "aunchagaonkar"
                        'g' -> "yogeshpaliyal"
                        'f' -> "theSoberSobber"
                        'e' -> "Rajkumarbhakta"
                        'd' -> "codewithdipesh"
                        'c' -> "paperless-ai-app"
                        'b' -> "OneUI-Sample-App"
                        'a' -> "duartebarbosadev"
                        '9' -> "mohammedbakri123"
                        '8' -> "taknoghte-v0.6.1-"
                        '7' -> "henriquesebastiao"
                        '6' -> "Tachidesk-Sorayomi"
                        '5' -> "pocketpal-dev-team"
                        '4' -> "OpenIoTHub-Setup.exe"
                        '3' -> "com.antutu.ABenchMark"
                        '2' -> "Lumtub_0.2.95-845c6ef_"
                        '1' -> "collectAsStateWithLifecycle"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim89Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋆' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Usagi"
                        'L' -> "Mihrab"
                        'K' -> "sha256"
                        'J' -> "ViPER4"
                        'I' -> "In-App"
                        'H' -> "Nearby"
                        'G' -> "rootless"
                        'F' -> "italiano"
                        'E' -> "AlexV525"
                        'D' -> "xiazhi88"
                        'C' -> "huecoder"
                        'B' -> "whatever"
                        'A' -> "maxwhipw"
                        'z' -> "kaleedtc"
                        'y' -> "Enjoying"
                        'x' -> "Daksh777"
                        'w' -> "sign-out"
                        'v' -> "WDCable_"
                        'u' -> "jingcjie"
                        't' -> "byte-perfect"
                        's' -> "intoto.jsonl"
                        'r' -> "jenny-3.1.0-"
                        'q' -> "Achievements"
                        'p' -> "notify-relay"
                        'o' -> "Assurez-vous"
                        'n' -> "Country-only"
                        'm' -> "XiaoAiTypeUn"
                        'l' -> "jlib_sms_mms"
                        'k' -> "PastaHimself"
                        'j' -> "gurnoorpannu"
                        'i' -> "SmsForwarder"
                        'h' -> "CONTACT_NAME"
                        'g' -> "occasionally"
                        'f' -> "peer-to-peer"
                        'e' -> "Edge-to-Edge"
                        'd' -> "asynchronous"
                        'c' -> "sekaitune.vercel.app"
                        'b' -> "mozhi-1.6.0-vc90.apk"
                        'a' -> "napcat-v4.18.41.Astr"
                        '9' -> "superfind-v0.1.0.apk"
                        '8' -> "superfind-v0.2.0.apk"
                        '7' -> "superfind-v0.2.1.apk"
                        '6' -> "ACCESS_NETWORK_STATE"
                        '5' -> "APPLE-MUSIC-TV-V2.md"
                        '4' -> "Expanda-v0.4.1-foss-"
                        '3' -> "syllable-by-syllable"
                        '2' -> "v0.7.0-zeus-rl-0.2.7"
                        '1' -> "v0.7.1-zeus-rl-0.2.8"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim88Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋅' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "fresh"
                        'L' -> "radar"
                        'K' -> "money"
                        'J' -> "YunGet"
                        'I' -> "Common"
                        'H' -> "scenes"
                        'G' -> "arrive"
                        'F' -> "Airspy"
                        'E' -> "maartix1"
                        'D' -> "lifetime"
                        'C' -> "Fragment"
                        'B' -> "Transfer"
                        'A' -> "Favorite"
                        'z' -> "StormDNS"
                        'y' -> "BeeCount"
                        'x' -> "Supabase"
                        'w' -> "approval"
                        'v' -> "Identity"
                        'u' -> "ersinkoc"
                        't' -> "Firewall"
                        's' -> "insights"
                        'r' -> "analyzer"
                        'q' -> "hardened"
                        'p' -> "Automate"
                        'o' -> "holidays"
                        'n' -> "hjiangsu"
                        'm' -> "maintain"
                        'l' -> "phishing"
                        'k' -> "sarmadsoomro"
                        'j' -> "stradaos.org"
                        'i' -> "Simultaneous"
                        'h' -> "comfortably."
                        'g' -> "Oscilloscope"
                        'f' -> "surveillance"
                        'e' -> "Peer-to-peer"
                        'd' -> "self-custody"
                        'c' -> "com.mikepenz"
                        'b' -> "Siddhesh2377"
                        'a' -> "Edge-to-edge"
                        '9' -> "nandanrmenon"
                        '8' -> "Consolidated"
                        '7' -> "IrvingGuerra"
                        '6' -> "dshbox-v1.6.1-gecko-"
                        '5' -> "E.decodeResponseText"
                        '4' -> "pixivRelatedCoverUrl"
                        '3' -> "obtainium.imranr.dev"
                        '2' -> "com.squareup.okhttp3"
                        '1' -> "Model-View-ViewModel"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim87Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋃' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "moved"
                        'L' -> "Teams"
                        'K' -> "Relay"
                        'J' -> "Daily"
                        'I' -> "data."
                        'H' -> "mixing"
                        'G' -> "Commit"
                        'F' -> "called"
                        'E' -> "v2.6.4"
                        'D' -> "Easily"
                        'C' -> "recipe"
                        'B' -> "spread"
                        'A' -> "Overhaul"
                        'z' -> "Sefirah-"
                        'y' -> "GPLaider"
                        'x' -> "thoughts"
                        'w' -> "Changing"
                        'v' -> "receipts"
                        'u' -> "compiler"
                        't' -> "morphing"
                        's' -> "Insights"
                        'r' -> "strictly"
                        'q' -> "enabling"
                        'p' -> "sequence"
                        'o' -> "Pictures"
                        'n' -> "foldable"
                        'm' -> "Navigate"
                        'l' -> "Catholic"
                        'k' -> "Org-mode"
                        'j' -> "parental"
                        'i' -> "JioSaavn"
                        'h' -> "clipping"
                        'g' -> "performs"
                        'f' -> "unpacked"
                        'e' -> "Pressing"
                        'd' -> "calibre-web-"
                        'c' -> "Crescenttttt"
                        'b' -> "inconvenient"
                        'a' -> "Productivity"
                        '9' -> "Announcement"
                        '8' -> "K0fQjv-cdjH3"
                        '7' -> "iCL3T4bd8zyb"
                        '6' -> "LuoYunXi0407"
                        '5' -> "com.google.code.gson"
                        '4' -> "fitgirl-repacks.site"
                        '3' -> "Censorship-resisting"
                        '2' -> "com.celzero.bravedns"
                        '1' -> "v2.16.1...v2026.10.0"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim86Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋂' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "false"
                        'L' -> "width"
                        'K' -> "twice"
                        'J' -> "Auto-"
                        'I' -> "extra"
                        'H' -> "shapes"
                        'G' -> "worked"
                        'F' -> "really"
                        'E' -> "v3.0.0"
                        'D' -> "rocket"
                        'C' -> "Recent"
                        'B' -> "MTube_"
                        'A' -> "logged"
                        'z' -> "CalDAV"
                        'y' -> "secret"
                        'x' -> "liquid"
                        'w' -> "restor"
                        'v' -> "Azahar"
                        'u' -> "Safari"
                        't' -> "Deutsche"
                        's' -> "Semantic"
                        'r' -> "trailers"
                        'q' -> "trailing"
                        'p' -> "OwnDroid"
                        'o' -> "ancestor"
                        'n' -> "Comments"
                        'm' -> "Celestia"
                        'l' -> "nym-vpn-"
                        'k' -> "headings"
                        'j' -> "Sembauke"
                        'i' -> "yuliskov"
                        'h' -> "choosing"
                        'g' -> "Firmware"
                        'f' -> "modified"
                        'e' -> "isolated"
                        'd' -> "explorer"
                        'c' -> "Infinite"
                        'b' -> "Behavior"
                        'a' -> "Separate"
                        '9' -> "Additionally"
                        '8' -> "eames-palmer"
                        '7' -> "G-2026.18.1-"
                        '6' -> "LucasGGamerM"
                        '5' -> "over-the-air"
                        '4' -> "Moustachauve"
                        '3' -> "Dictionaries"
                        '2' -> "claude-code-"
                        '1' -> "efficiently."
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim85Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋁' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "hosts"
                        'L' -> "scans"
                        'K' -> "badge"
                        'J' -> "parts"
                        'I' -> "game."
                        'H' -> "habit"
                        'G' -> "diary"
                        'F' -> "Fully"
                        'E' -> "Radio"
                        'D' -> "glance"
                        'C' -> "Scroll"
                        'B' -> "In-app"
                        'A' -> "Github"
                        'z' -> "Ignore"
                        'y' -> "Prompt"
                        'x' -> "missed"
                        'w' -> "loudness"
                        'v' -> "tutorial"
                        'u' -> "tommynok"
                        't' -> "Motorola"
                        's' -> "restrict"
                        'r' -> "Required"
                        'q' -> "minimize"
                        'p' -> "rotating"
                        'o' -> "repositories"
                        'n' -> "yujincheng08"
                        'm' -> "particularly"
                        'l' -> "ERROR_OPERATION_BUSY"
                        'k' -> "ERROR_CARRIER_LOCKED"
                        'j' -> "bPD-v4.0.4-GPlay.apk"
                        'i' -> "o-v40-beta-soon.html"
                        'h' -> "uCachePolicy.awaitInF"
                        'g' -> "ALPHA_0.3...ALPHA_0.4"
                        'f' -> "Benachrichtigungskopf"
                        'e' -> "mlkem768x25519-sha256"
                        'd' -> "shitter.thepixora.com"
                        'c' -> "inzx.nirmaleeswar.dev"
                        'b' -> "VeneraSegmentedButton"
                        'a' -> "harshsomankar123-tech"
                        '9' -> "VOLUME_CHANGED_ACTION"
                        '8' -> "ProcessOutputCoreTest"
                        '7' -> "cupola-1.4.0-beta.dmg"
                        '6' -> "cupola-1.4.0-beta.apk"
                        '5' -> "cupola-1.4.0-beta.ipa"
                        '4' -> "paperknife-v1.0.7.apk"
                        '3' -> "v11.9.6.1...v11.9.6.2"
                        '2' -> "v11.9.6.2...v11.9.6.3"
                        '1' -> "v11.9.6.3...v11.9.6.4"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim84Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⋀' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "high-"
                        'L' -> "Proxy"
                        'K' -> "e.apk"
                        'J' -> "Inter"
                        'I' -> "Users"
                        'H' -> "value"
                        'G' -> "Merge"
                        'F' -> "Clear"
                        'E' -> "NeXtep"
                        'D' -> "Nosved"
                        'C' -> "muedsa"
                        'B' -> "bjfwan"
                        'A' -> "Looper"
                        'z' -> "librime"
                        'y' -> "aggregator"
                        'x' -> "real-world"
                        'w' -> "Ivorisnoob"
                        'v' -> "planyourtv"
                        'u' -> "Unterricht"
                        't' -> "thevindu-w"
                        's' -> "foss-libre"
                        'r' -> "TwinnDroid"
                        'q' -> "Horizontal"
                        'p' -> "reimagined"
                        'o' -> "robertying"
                        'n' -> "mekhontsev"
                        'm' -> "Inhishonor"
                        'l' -> "Archive.is"
                        'k' -> "Washington"
                        'j' -> "GooseRelayVPN"
                        'i' -> "CencDecryptor"
                        'h' -> "ubook-wizarrd"
                        'g' -> "dshgo-app.apk"
                        'f' -> "h-v1.15.0.apk"
                        'e' -> "Churyumov-Gerasimenko"
                        'd' -> "tfb3b9b296-g226f029a3"
                        'c' -> "tcd47bbd27-gec244c7a1"
                        'b' -> "t88274021a-g546ee14c9"
                        'a' -> "t051131ddb-ga2299de8f"
                        '9' -> "app.authpass.AuthPass"
                        '8' -> "LOCK_TASK_MODE_PINNED"
                        '7' -> "CONFIG_UNICAST_DS_TWR"
                        '6' -> "ERROR_INSTALL_PROFILE"
                        '5' -> "ERROR_ADDRESS_MISSING"
                        '4' -> "v2026.07...v2026.07.1"
                        '3' -> "DBook-Wizarrd-2.24.apk"
                        '2' -> "NapCat-v4.18.41.tar.gz"
                        '1' -> "HomeFeedInlineSkeleton"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim83Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊥' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "luames"
                        'L' -> "Cortex"
                        'K' -> "olcRTC"
                        'J' -> "cicada"
                        'I' -> "proper"
                        'H' -> "v2.3.0"
                        'G' -> "holding"
                        'F' -> "Bytevc2"
                        'E' -> "Blazify"
                        'D' -> "Wrapped"
                        'C' -> "carrier"
                        'B' -> "filling"
                        'A' -> "operate"
                        'z' -> "awesome"
                        'y' -> "partial"
                        'x' -> "Setting"
                        'w' -> "Routing"
                        'v' -> "Shebyyy"
                        'u' -> "one-tap"
                        't' -> "overlapped"
                        's' -> "strategies"
                        'r' -> "discord.gg"
                        'q' -> "Phonograph"
                        'p' -> "rendezvous"
                        'o' -> "Lithuanian"
                        'n' -> "zhongshen6"
                        'm' -> "Winnie0408"
                        'l' -> "discussion"
                        'k' -> "glanceable"
                        'j' -> "afdian.com"
                        'i' -> "Television"
                        'h' -> "Australian"
                        'g' -> "refinement"
                        'f' -> "jhelumcorp"
                        'e' -> "Persistent"
                        'd' -> "censorship"
                        'c' -> "limpbrains"
                        'b' -> "cumulative"
                        'a' -> "corresponding"
                        '9' -> "FreeDroidWarn"
                        '8' -> "freekiosk.app"
                        '7' -> "SuperLyricApi"
                        '6' -> "high-fidelity"
                        '5' -> "magnetometer."
                        '4' -> "bggRGjQaUbCoE"
                        '3' -> "zOnMainThreadException"
                        '2' -> "THIRD_PARTY_NOTICES.md"
                        '1' -> "PatternSyntaxException"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim82Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊙' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Hidden"
                        'L' -> "Sudoku"
                        'K' -> "static"
                        'J' -> "Taiwan"
                        'I' -> "standby"
                        'H' -> "pocket."
                        'G' -> "YubiKey"
                        'F' -> "segment"
                        'E' -> "metrics"
                        'D' -> "adil192"
                        'C' -> "toolkit"
                        'B' -> "HViewer"
                        'A' -> "NextDNS"
                        'z' -> "briefly"
                        'y' -> "payload"
                        'x' -> "Optimiz"
                        'w' -> "jumping"
                        'v' -> "queries"
                        'u' -> "Donnnno"
                        't' -> "Bloomee"
                        's' -> "handoff"
                        'r' -> "sponsor"
                        'q' -> "advisories"
                        'p' -> "BitTorrent"
                        'o' -> "repetition"
                        'n' -> "dimensions"
                        'm' -> "force-stop"
                        'l' -> "Unexpected"
                        'k' -> "matrix.org"
                        'j' -> "All-in-one"
                        'i' -> "keep-alive"
                        'h' -> "Skullcandy"
                        'g' -> "viewfinder"
                        'f' -> "integrates"
                        'e' -> "JaredTweed"
                        'd' -> "Predictive"
                        'c' -> "disclosure"
                        'b' -> "pen-and-paper"
                        'a' -> "collaborative"
                        '9' -> "tax-residency"
                        '8' -> "deterministic"
                        '7' -> "Paperless-ngx"
                        '6' -> "decentralized"
                        '5' -> "hhidefiles.in"
                        '4' -> "Functionality"
                        '3' -> "NatsuCamellia"
                        '2' -> "kylecorry.com"
                        '1' -> "v4.2.8.26102417...main"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim81Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊗' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "sync."
                        'L' -> "Block"
                        'K' -> "Levyra"
                        'J' -> "wrench"
                        'I' -> "Immich"
                        'H' -> "Target"
                        'G' -> "buffer"
                        'F' -> "height"
                        'E' -> "mostly"
                        'D' -> "bridge"
                        'C' -> "SECUSO"
                        'B' -> "swiping"
                        'A' -> "finance"
                        'z' -> "calorie"
                        'y' -> "Ad-free"
                        'x' -> "frosted"
                        'w' -> "pattern"
                        'v' -> "Refined"
                        'u' -> "Warning"
                        't' -> "enhance"
                        's' -> "jBrainz"
                        'r' -> "Mullvad"
                        'q' -> "Gauvino"
                        'p' -> "dismiss"
                        'o' -> "delayed"
                        'n' -> "Silicon"
                        'm' -> "markers"
                        'l' -> "Twitter"
                        'k' -> "convert"
                        'j' -> "Meshtastic"
                        'i' -> "Regression"
                        'h' -> "eliandoran"
                        'g' -> "treatments"
                        'f' -> "semver.org"
                        'e' -> "Belarusian"
                        'd' -> "mikropsoft"
                        'c' -> "Compatible"
                        'b' -> "PowerShell"
                        'a' -> "identifies"
                        '9' -> "telemarketing"
                        '8' -> "miscellaneous"
                        '7' -> "t-aarch64.zip"
                        '6' -> "What-are-the-"
                        '5' -> "oxchat-1.5.6-"
                        '4' -> "Benachrichtigungsleser"
                        '3' -> "Helligkeitseinstellung"
                        '2' -> "v3.0.1...v3.1.20260814"
                        '1' -> "oxchat-1.5.6-macos.zip"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim80Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊕' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "First"
                        'L' -> "layer"
                        'K' -> "enter"
                        'J' -> "range"
                        'I' -> "known"
                        'H' -> "file."
                        'G' -> "mouse"
                        'F' -> "Clock"
                        'E' -> "happen"
                        'D' -> "length"
                        'C' -> "Manual"
                        'B' -> "digest"
                        'A' -> "Bottom"
                        'z' -> "syntax"
                        'y' -> "entire"
                        'x' -> "Normal"
                        'w' -> "object"
                        'v' -> "OpenGL"
                        'u' -> "freeze"
                        't' -> "Tubular"
                        's' -> "texture"
                        'r' -> "Harmony"
                        'q' -> "Console"
                        'p' -> "Convers"
                        'o' -> "bitrate"
                        'n' -> "special"
                        'm' -> "Bluesky"
                        'l' -> "monthly"
                        'k' -> "spinner"
                        'j' -> "Enhance"
                        'i' -> "flycast"
                        'h' -> "Accrescent"
                        'g' -> "encouraged"
                        'f' -> "FossifyOrg"
                        'e' -> "Credential"
                        'd' -> "p-door.app"
                        'c' -> "repetitive"
                        'b' -> "one-handed"
                        'a' -> "codeofdusk"
                        '9' -> "attachment"
                        '8' -> "two-factor"
                        '7' -> "read-aloud"
                        '6' -> "vocabulary"
                        '5' -> "stuttering"
                        '4' -> "currencies"
                        '3' -> "scientific"
                        '2' -> "synchronously"
                        '1' -> "collaborators"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim79Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊇' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Theme"
                        'L' -> "board"
                        'K' -> "sizes"
                        'J' -> "Works"
                        'I' -> "Hyper"
                        'H' -> "Lumen"
                        'G' -> "Codex"
                        'F' -> "ships"
                        'E' -> "once."
                        'D' -> "going"
                        'C' -> "Alpha"
                        'B' -> "quiet"
                        'A' -> "feeds"
                        'z' -> "round"
                        'y' -> "React"
                        'x' -> "stale"
                        'w' -> "email"
                        'v' -> "Swipe"
                        'u' -> "tbody"
                        't' -> "finds"
                        's' -> "Signal"
                        'r' -> "TXSpot"
                        'q' -> "mihomo"
                        'p' -> "timing"
                        'o' -> "breaks"
                        'n' -> "Rework"
                        'm' -> "OpenVPN"
                        'l' -> "mollyim"
                        'k' -> "in-game"
                        'j' -> "decimal"
                        'i' -> "cromite"
                        'h' -> "enrollment"
                        'g' -> "inconvenience"
                        'f' -> "libshizuku.so"
                        'e' -> "ERROR_INVALID_RESPONSE"
                        'd' -> "ERROR_CONNECTION_ERROR"
                        'c' -> "KeyEvent.KEYCODE_PASTE"
                        'b' -> "VibeSDR-11.0.19-599.apk"
                        'a' -> "iOS-Spracheinstellungen"
                        '9' -> "v0.8.2-rc0...v0.8.3-rc0"
                        '8' -> "EVENT_SYSTEM_FOREGROUND"
                        '7' -> "LRouteRegistry.BUILT_IN"
                        '6' -> "likhithkrishna1103-tech"
                        '5' -> "v2026.12.1...v2026.12.3"
                        '4' -> "v2.2.3-rc0...v2.2.4-rc0"
                        '3' -> "brave-core-ios-1.104.9."
                        '2' -> "TachiyomiSY-v1.13.1.apk"
                        '1' -> "TachiyomiSY-v1.13.2.apk"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim78Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊆' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "offer"
                        'L' -> "hours"
                        'K' -> "avoid"
                        'J' -> "mihon"
                        'I' -> "Based"
                        'H' -> "MeloX-"
                        'G' -> "MeiloX"
                        'F' -> "PiliBro_"
                        'E' -> "HexDroid"
                        'D' -> "boxlabss"
                        'C' -> "disguise"
                        'B' -> "doubean-"
                        'A' -> "c-funded"
                        'z' -> "OpenTune"
                        'y' -> "eggbrid2"
                        'x' -> "FocuBili"
                        'w' -> "licences"
                        'v' -> "Hardware"
                        'u' -> "measures"
                        't' -> "non-FOSS"
                        's' -> "policies"
                        'r' -> "American"
                        'q' -> "delivers"
                        'p' -> "jscratch"
                        'o' -> "workbench"
                        'n' -> "bilingual"
                        'm' -> "t_app.cer"
                        'l' -> "graphical"
                        'k' -> "dracu-lah"
                        'j' -> "favourite"
                        'i' -> "Solipsism"
                        'h' -> "exclusive"
                        'g' -> "NeuroWake"
                        'f' -> "Tap-to-dictate"
                        'e' -> "OMP-0.30.7.apk"
                        'd' -> "Self-custodial"
                        'c' -> "rocketgod-git."
                        'b' -> "RE-AIDL-v2.1.1"
                        'a' -> "captainblabaer"
                        '9' -> "SurfaceFlinger"
                        '8' -> "airplanes.live"
                        '7' -> "gaussandhisgun"
                        '6' -> "ERROR_DISALLOWED_BY_PPR"
                        '5' -> "ERROR_CERTIFICATE_ERROR"
                        '4' -> "FEATURE_TELEPHONY_EUICC"
                        '3' -> "ving-Organic-Maps-from-"
                        '2' -> "push2delay.eastmoney.com"
                        '1' -> "REQUEST_INSTALL_PACKAGES"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim77Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊃' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "v2.4.0"
                        'L' -> "v2.6.3"
                        'K' -> "Wallet"
                        'J' -> "scores"
                        'I' -> "rooted"
                        'H' -> "Tapbar"
                        'G' -> "Realtime"
                        'F' -> "wrapping"
                        'E' -> "aircraft"
                        'D' -> "parallel"
                        'C' -> "text-to-"
                        'B' -> "deckerst"
                        'A' -> "birthday"
                        'z' -> "Powerful"
                        'y' -> "Cinnamon"
                        'x' -> "exercise"
                        'w' -> "Schedule"
                        'v' -> "Sendspin"
                        'u' -> "no_more_"
                        't' -> "diktafon"
                        's' -> "jaromiru"
                        'r' -> "Generate"
                        'q' -> "Frontend"
                        'p' -> "outbound"
                        'o' -> "PairFree"
                        'n' -> "scrubbing"
                        'm' -> "CottenDNS"
                        'l' -> "calculate"
                        'k' -> "celebrate"
                        'j' -> "t-x64.msi"
                        'i' -> "marcosrdz"
                        'h' -> "permanent"
                        'g' -> "satellite"
                        'f' -> "essential"
                        'e' -> "Generator"
                        'd' -> "VeraCrypt"
                        'c' -> "notarized"
                        'b' -> "Immersive"
                        'a' -> "intensity"
                        '9' -> "guarantee"
                        '8' -> "D-wrapper"
                        '7' -> "XXcipherX"
                        '6' -> "mantenimientos"
                        '5' -> "circumvention."
                        '4' -> "zero-knowledge"
                        '3' -> "self-custodial"
                        '2' -> "ALLOW_PRIVATE_IMAGE_URLS"
                        '1' -> "PULL_REQUEST_TEMPLATE.md"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim76Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '⊂' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "more."
                        'L' -> "silent"
                        'K' -> "accent"
                        'J' -> "readme"
                        'I' -> "prayer"
                        'H' -> "amount"
                        'G' -> "v1.4.0"
                        'F' -> "v1.1.0"
                        'E' -> "parser"
                        'D' -> "Original"
                        'C' -> "WakeLock"
                        'B' -> "tvillega"
                        'A' -> "per-site"
                        'z' -> "donating"
                        'y' -> "monotone"
                        'x' -> "ultimate"
                        'w' -> "subtract"
                        'v' -> "forecast"
                        'u' -> "combines"
                        't' -> "planning"
                        's' -> "snippets"
                        'r' -> "toggling"
                        'q' -> "delivery"
                        'p' -> "PlainApp"
                        'o' -> "Extended"
                        'n' -> "pointing"
                        'm' -> "Trending"
                        'l' -> "dropping"
                        'k' -> "sideways"
                        'j' -> "devhyper"
                        'i' -> "Romanian"
                        'h' -> "adalpari"
                        'g' -> "Cambridge"
                        'f' -> "softprops"
                        'e' -> "Exclusive"
                        'd' -> "corrupted"
                        'c' -> "K-to-left"
                        'b' -> "crossword"
                        'a' -> "Extension"
                        '9' -> "attention"
                        '8' -> "recognize"
                        '7' -> "Malayalam"
                        '6' -> "KiaraGrouwstra"
                        '5' -> "advertisements"
                        '4' -> "v0.3.17.252432"
                        '3' -> "docs.fabric.io"
                        '2' -> "org.bouncycastle.jcajce."
                        '1' -> "fee24b676cd4cb94ee80a8f3"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim75Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≫' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Small"
                        'L' -> "Retro"
                        'K' -> "plain"
                        'J' -> "signer"
                        'I' -> "Rename"
                        'H' -> "Hebrew"
                        'G' -> "Tasker"
                        'F' -> "period"
                        'E' -> "tested"
                        'D' -> "unused"
                        'C' -> "aspect"
                        'B' -> "middle"
                        'A' -> "Torrents"
                        'z' -> "Inspired"
                        'y' -> "semantic"
                        'x' -> "textures"
                        'w' -> "Recently"
                        'v' -> "prettier"
                        'u' -> "trending"
                        't' -> "persists"
                        's' -> "WPB-9776"
                        'r' -> "ls-TG-13"
                        'q' -> "app-wide"
                        'p' -> "circular"
                        'o' -> "happened"
                        'n' -> "products"
                        'm' -> "Previous"
                        'l' -> "entering"
                        'k' -> "anonfaded"
                        'j' -> "Indicator"
                        'i' -> "Norwegian"
                        'h' -> "technical"
                        'g' -> "Scrolling"
                        'f' -> "persisted"
                        'e' -> "compliant"
                        'd' -> "bluetooth"
                        'c' -> "mechanism"
                        'b' -> "buffering"
                        'a' -> "Framework"
                        '9' -> "increased"
                        '8' -> "combining"
                        '7' -> "giovannidonisi"
                        '6' -> "jtbrinkmann.de"
                        '5' -> "mostafaalagamy"
                        '4' -> "brave-core-ios-1.101.66."
                        '3' -> "brave-core-ios-1.102.71."
                        '2' -> "brave-core-ios-1.103.50."
                        '1' -> "brave-core-ios-1.101.67."
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim74Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≪' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Speed"
                        'L' -> "shader"
                        'K' -> "letter"
                        'J' -> "AMOLED"
                        'I' -> "policy"
                        'H' -> "ffmpeg"
                        'G' -> "notice"
                        'F' -> "Latest"
                        'E' -> "Prefer"
                        'D' -> "Nexonic"
                        'C' -> "ssfuisu"
                        'B' -> "AniSync"
                        'A' -> "purchase"
                        'z' -> "occurred"
                        'y' -> "Nintendo"
                        'x' -> "Properly"
                        'w' -> "property"
                        'v' -> "explains"
                        'u' -> "validate"
                        't' -> "critical"
                        's' -> "relevant"
                        'r' -> "November"
                        'q' -> "Bandcamp"
                        'p' -> "artifact"
                        'o' -> "accepted"
                        'n' -> "binaries"
                        'm' -> "attempts"
                        'l' -> "Uptodown"
                        'k' -> "exception"
                        'j' -> "packaging"
                        'i' -> "implement"
                        'h' -> "Dashboard"
                        'g' -> "semantics"
                        'f' -> "broadcast"
                        'e' -> "estimated"
                        'd' -> "RikkaApps"
                        'c' -> "Normalize"
                        'b' -> "payload.bin"
                        'a' -> "LectureFlow"
                        '9' -> "MyAnimeList"
                        '8' -> "Interrupted"
                        '7' -> "Stundenplan"
                        '6' -> "strategies."
                        '5' -> "go.blokada.org"
                        '4' -> "obscenelyvague"
                        '3' -> "anchoringpoint"
                        '2' -> "u-soon-to-shattered-the-"
                        '1' -> "d75e336e0f0c1715271b994dc"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim73Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≡' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "siper"
                        'L' -> "tgx_bot"
                        'K' -> "WallYou"
                        'J' -> "Tiviate"
                        'I' -> "sosauce"
                        'H' -> "Foxlape"
                        'G' -> "sandbox"
                        'F' -> "ambient"
                        'E' -> "someone"
                        'D' -> "journey"
                        'C' -> "Runtime"
                        'B' -> "PiPixiv"
                        'A' -> "palette"
                        'z' -> "pinning"
                        'y' -> "stacked"
                        'x' -> "Quality"
                        'w' -> "Toolbox"
                        'v' -> "Compare"
                        'u' -> "Several"
                        't' -> "billing"
                        's' -> "Last.fm"
                        'r' -> "Enhancement"
                        'q' -> "paperforge-"
                        'p' -> "Shadowsocks"
                        'o' -> "User-Facing"
                        'n' -> "patreon.com"
                        'm' -> "Marlboro-cc"
                        'l' -> "HionHandler"
                        'k' -> "lorenzovngl"
                        'j' -> "Contributed"
                        'i' -> "user-facing"
                        'h' -> "coordinates"
                        'g' -> "Temporarily"
                        'f' -> "duplicating"
                        'e' -> "ease-of-use"
                        'd' -> "stalkerware"
                        'c' -> "eliminating"
                        'b' -> "sherpa-onnx"
                        'a' -> "specialized"
                        '9' -> "Calibre-Web"
                        '8' -> "supermarket"
                        '7' -> "deltazefiro"
                        '6' -> "kawaiiDango"
                        '5' -> "anitrend.retrofit.graphql"
                        '4' -> "IndexOutOfBoundsException"
                        '3' -> "v1.5.4-0907...v1.5.4-0908"
                        '2' -> "CharacterContextAssembler"
                        '1' -> "com.celzero.bravedns.izzy"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim72Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≅' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "bring"
                        'L' -> "whose"
                        'K' -> "reset"
                        'J' -> "looks"
                        'I' -> "menus"
                        'H' -> "loads"
                        'G' -> "paths"
                        'F' -> "Project"
                        'E' -> "Logging"
                        'D' -> "Message"
                        'C' -> "Machine"
                        'B' -> "stories"
                        'A' -> "objects"
                        'z' -> "scanned"
                        'y' -> "Youtube"
                        'x' -> "looking"
                        'w' -> "Battery"
                        'v' -> "crashes"
                        'u' -> "accents"
                        't' -> "prepare"
                        's' -> "refined"
                        'r' -> "Compact"
                        'q' -> "Request"
                        'p' -> "Popular"
                        'o' -> "NewPipe"
                        'n' -> "mozzius"
                        'm' -> "passage"
                        'l' -> "meeting"
                        'k' -> "maximum"
                        'j' -> "letters"
                        'i' -> "proxies"
                        'h' -> "balance"
                        'g' -> "KeePass"
                        'f' -> "substantial"
                        'e' -> "advertising"
                        'd' -> "consolidate"
                        'c' -> "Robolectric"
                        'b' -> "print-certs"
                        'a' -> "run_game.sh"
                        '9' -> "Squircle-CE"
                        '8' -> "consistency"
                        '7' -> "comparisons"
                        '6' -> "implemented"
                        '5' -> "SurfaceView"
                        '4' -> "v20261126.22...v2026.12.1"
                        '3' -> "v.SWITCH_TO_MEDIA_CONTEXT"
                        '2' -> "i-files-introduction-for-"
                        '1' -> "ERROR_UNSUPPORTED_VERSION"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim71Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≃' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "vault"
                        'L' -> "Clean"
                        'K' -> "anime"
                        'J' -> "Image"
                        'I' -> "appium"
                        'H' -> "kiwix-"
                        'G' -> "taking"
                        'F' -> "studio"
                        'E' -> "v1.7.1"
                        'D' -> "safety"
                        'C' -> "Puzzle"
                        'B' -> "v1.0.0"
                        'A' -> "Gander"
                        'z' -> "chosen"
                        'y' -> "strong"
                        'x' -> "detect"
                        'w' -> "markor"
                        'v' -> "credit"
                        'u' -> "classes"
                        't' -> "Bengali"
                        's' -> "calling"
                        'r' -> "trusted"
                        'q' -> "wording"
                        'p' -> "AUDIOFOCUS_NONE"
                        'o' -> "noobsera13-hash"
                        'n' -> "v0.1.1...v0.1.2"
                        'm' -> "v1.6.1...v1.6.2"
                        'l' -> "Zarp-v1.9.0.apk"
                        'k' -> "v1.3.1...v1.3.2"
                        'j' -> "Securify-2.1.0-"
                        'i' -> "v2.3.0...v2.4.0"
                        'h' -> "v0.2.1...v0.2.2"
                        'g' -> "v0.6.4...v0.6.5"
                        'f' -> "riccardomanfrin"
                        'e' -> "v0.2.9...v0.3.0"
                        'd' -> "Domain-fronting"
                        'c' -> "t-x64-1.7.1.msi"
                        'b' -> "fast.ssnet1.com"
                        'a' -> "v2.8.0...v2.8.1"
                        '9' -> "G-diary-v1.7.5-"
                        '8' -> "v1.0.4...v1.0.5"
                        '7' -> "v4.3.0...v4.3.1"
                        '6' -> "apt.izzysoft.de"
                        '5' -> "TransferLicense"
                        '4' -> "OrganicMaps-26120205-web-"
                        '3' -> "v2026.04.11.044523-0639f8b"
                        '2' -> "v2026.04.12.234117-978faee"
                        '1' -> "v2026.11.18.210322-7198b45"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim70Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≈' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "short"
                        'L' -> "these"
                        'K' -> "total"
                        'J' -> "steps"
                        'I' -> "After"
                        'H' -> "batch"
                        'G' -> "sites"
                        'F' -> "lines"
                        'E' -> "fonts"
                        'D' -> "comes"
                        'C' -> "Toggle"
                        'B' -> "genres"
                        'A' -> "Visual"
                        'z' -> "Verify"
                        'y' -> "Upload"
                        'x' -> "rename"
                        'w' -> "actual"
                        'v' -> "Launch"
                        'u' -> "Plugin"
                        't' -> "weight"
                        's' -> "cookie"
                        'r' -> "v2.1.0"
                        'q' -> "badges"
                        'p' -> "driver"
                        'o' -> "Adjust"
                        'n' -> "intent"
                        'm' -> "having"
                        'l' -> "global"
                        'k' -> "m-1.29.8-"
                        'j' -> "vulnerabilities"
                        'i' -> "org.robolectric"
                        'h' -> "v3.7.0...v3.7.1"
                        'g' -> "v3.8.0...v3.8.1"
                        'f' -> "v3.8.1...v3.8.2"
                        'e' -> "Tubular-Revived"
                        'd' -> "v3.1.1...v3.1.2"
                        'c' -> "v2.5.4...v2.5.5"
                        'b' -> "vineyardbovines"
                        'a' -> "v2.4.0...v2.5.0"
                        '9' -> "tuxundl-1.7.48-"
                        '8' -> "tuxundl-1.7.49-"
                        '7' -> "v4.0.2...v4.0.3"
                        '6' -> "ANI-SERVER-MAGIC-SEPARATOR"
                        '5' -> "ERROR_INCOMPATIBLE_CARRIER"
                        '4' -> "o-TXBot-Bridge-2.3.107.zip"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim69Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∼' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Since"
                        'L' -> "HTTPS"
                        'K' -> "reach"
                        'J' -> "words"
                        'I' -> "shell"
                        'H' -> "white"
                        'G' -> "inter"
                        'F' -> "wtely"
                        'E' -> "linux"
                        'D' -> "label"
                        'C' -> "Piwigo"
                        'B' -> "learnX"
                        'A' -> "unbraid"
                        'z' -> "MetroWin"
                        'y' -> "Predator"
                        'x' -> "hongguo-"
                        'w' -> "UsagiApp"
                        'v' -> "Sideload"
                        'u' -> "MeshLive"
                        't' -> "verifies"
                        's' -> "pull-to-"
                        'r' -> "guizang-tv"
                        'q' -> "tModLoader"
                        'p' -> "Translator"
                        'o' -> "autonomous"
                        'n' -> "known-good"
                        'm' -> "jiabenguiyin"
                        'l' -> "Orchestrator"
                        'k' -> "provisioning"
                        'j' -> "IMAGO-0.61.1.apk"
                        'i' -> "MeeTubeTV_2.0.5_"
                        'h' -> "MeeTubeTV_2.0.6_"
                        'g' -> "MeeTubeTV_2.0.7_"
                        'f' -> "MeeTubeTV_2.1.0_"
                        'e' -> "MeeTubeTV_2.1.1_"
                        'd' -> "buymeacoffee.com"
                        'c' -> "BIOMETRIC_STRONG"
                        'b' -> "M-Modules-Using-"
                        'a' -> "trinadhthatakula"
                        '9' -> "JBubble-0.1.0-beta6.2.0.apk"
                        '8' -> "JBubble-0.1.0-beta7.2.0.apk"
                        '7' -> "v20260530.10...v20261105.22"
                        '6' -> "v20261105.22...v20261114.00"
                        '5' -> "v20261114.00...v20261126.22"
                        '4' -> "iResultContracts.PickVisual"
                        '3' -> "ERROR_NO_PROFILES_AVAILABLE"
                        '2' -> "TimeTableData.weekdayIndices"
                        '1' -> "Uyatame-CD-Ripping-Tool-UCRT"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim68Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∵' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "vcode-"
                        'L' -> "NetFix"
                        'K' -> "ciyue-"
                        'J' -> "v3.2.0"
                        'I' -> "realme"
                        'H' -> "Notflix"
                        'G' -> "GPL-3.0"
                        'F' -> "Tessera"
                        'E' -> "Catalog"
                        'D' -> "exactly"
                        'C' -> "Rawline"
                        'B' -> "Current"
                        'A' -> "writing"
                        'z' -> "LICENSE"
                        'y' -> "vehicle"
                        'x' -> "acceler"
                        'w' -> "Ampache"
                        'v' -> "TrueNAS"
                        'u' -> "AirPlay"
                        't' -> "TiebaApp"
                        's' -> "Qualcomm"
                        'r' -> "Personal"
                        'q' -> "Seamless"
                        'p' -> "xpavle00"
                        'o' -> "AGPL-3.0"
                        'n' -> "Zangetsu"
                        'm' -> "overview"
                        'l' -> "painting"
                        'k' -> "Obsidian"
                        'j' -> "notebook"
                        'i' -> "Shopping"
                        'h' -> "arriving"
                        'g' -> "Official"
                        'f' -> "OpenClaw"
                        'e' -> "flexible"
                        'd' -> "Together"
                        'c' -> "Includes"
                        'b' -> "difference"
                        'a' -> "Transcribe"
                        '9' -> "End-to-end"
                        '8' -> "parametric"
                        '7' -> "aggregates"
                        '6' -> "Sennheiser"
                        '5' -> "MANIFEST.txt"
                        '4' -> "noncustodial"
                        '3' -> "maksimowiczm"
                        '2' -> "intermittent"
                        '1' -> "UndeclaredThrowableException"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim67Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∴' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "jocmp"
                        'L' -> "novels"
                        'K' -> "finish"
                        'J' -> "weekly"
                        'I' -> "Unlock"
                        'H' -> "sensor"
                        'G' -> "AirPods"
                        'F' -> "One-tap"
                        'E' -> "curated"
                        'D' -> "ReadYou"
                        'C' -> "drawing"
                        'B' -> "arrives"
                        'A' -> "Capture"
                        'z' -> "streaks"
                        'y' -> "marking"
                        'x' -> "Reduced"
                        'w' -> "webhook"
                        'v' -> "schemes"
                        'u' -> "Opening"
                        't' -> "payment"
                        's' -> "CAUTION"
                        'r' -> "indexing"
                        'q' -> "ringtone"
                        'p' -> "Contents"
                        'o' -> "silently"
                        'n' -> "freezing"
                        'm' -> "Backdrop"
                        'l' -> "Embedded"
                        'k' -> "steadier"
                        'j' -> "gradient"
                        'i' -> "Moonbase"
                        'h' -> "Rootless"
                        'g' -> "PaperKnife"
                        'f' -> "herrerad85"
                        'e' -> "constraint"
                        'd' -> "watermarks"
                        'c' -> "provenance"
                        'b' -> "extensible"
                        'a' -> "sw-v2.7.5-"
                        '9' -> "efficiency"
                        '8' -> "post-quantum"
                        '7' -> "turn-by-turn"
                        '6' -> "Self-hosting"
                        '5' -> "Amarok-Hider"
                        '4' -> "com.arjun.gander"
                        '3' -> "matthijskooijman"
                        '2' -> "fredrikburmester"
                        '1' -> "v0.3.16.1.252432"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim66Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∫' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "tells"
                        'L' -> "tiles"
                        'K' -> "leave"
                        'J' -> "stats"
                        'I' -> "FadCam"
                        'H' -> "Camera"
                        'G' -> "highly"
                        'F' -> "Always"
                        'E' -> "v2.0.0"
                        'D' -> "layers"
                        'C' -> "Minimum"
                        'B' -> "signals"
                        'A' -> "compare"
                        'z' -> "opacity"
                        'y' -> "fetched"
                        'x' -> "bmg1919"
                        'w' -> "ongoing"
                        'v' -> "offered"
                        'u' -> "Correct"
                        't' -> "theming"
                        's' -> "regular"
                        'r' -> "dropped"
                        'q' -> "iamrasel"
                        'p' -> "positive"
                        'o' -> "goastian"
                        'n' -> "identify"
                        'm' -> "v_32.99_"
                        'l' -> "Analysis"
                        'k' -> "WPB-9777"
                        'j' -> "baseline"
                        'i' -> "OctoGram"
                        'h' -> "Indicators"
                        'g' -> "exceptions"
                        'f' -> "flickering"
                        'e' -> "Windscribe"
                        'd' -> "amneziawg-"
                        'c' -> "prioritize"
                        'b' -> "unexpected"
                        'a' -> "Cherrygram"
                        '9' -> "collapsing"
                        '8' -> "minimising"
                        '7' -> "scrobbling"
                        '6' -> "FeedEpisodes"
                        '5' -> "id6448234181"
                        '4' -> "run_game.bat"
                        '3' -> "SponsorBlock"
                        '2' -> "long-awaited"
                        '1' -> "baidujiexi-v1.0.1-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim65Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∪' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "saves"
                        'L' -> "arm64"
                        'K' -> "along"
                        'J' -> "popup"
                        'I' -> "needs"
                        'H' -> "return"
                        'G' -> "cursor"
                        'F' -> "double"
                        'E' -> "Chrome"
                        'D' -> "either"
                        'C' -> "nearby"
                        'B' -> "author"
                        'A' -> "Config"
                        'z' -> "exclude"
                        'y' -> "Sorting"
                        'x' -> "planned"
                        'w' -> "However"
                        'v' -> "skipping"
                        'u' -> "ds-boyce"
                        't' -> "Learning"
                        's' -> "captions"
                        'r' -> "Existing"
                        'q' -> "Presence"
                        'p' -> "Manifest"
                        'o' -> "x-1.5.5-"
                        'n' -> "mollyim-"
                        'm' -> "autofill"
                        'l' -> "unwanted"
                        'k' -> "addition"
                        'j' -> "Tienisto"
                        'i' -> "shogo4405"
                        'h' -> "Wondering"
                        'g' -> "CallVault"
                        'f' -> "ClashNova"
                        'e' -> "JMcomic3-"
                        'd' -> "OpenZeekr"
                        'c' -> "yume-chan"
                        'b' -> "Messenger"
                        'a' -> "shiaho777"
                        '9' -> "shrinking"
                        '8' -> "verifier."
                        '7' -> "CikeSeven"
                        '6' -> "FreeKiosk"
                        '5' -> "moderator"
                        '4' -> "submission"
                        '3' -> "Intelligence"
                        '2' -> "com.rajmani7584.payloaddumper"
                        '1' -> "USAGE_ASSISTANCE_SONIFICATION"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim64Text(value: String): String {
            // Single-pass expansion (v10.176.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∩' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "apply"
                        'L' -> "three"
                        'K' -> "those"
                        'J' -> "VoxSherpa"
                        'I' -> "Alternate"
                        'H' -> "Mobilism-"
                        'G' -> "choosing."
                        'F' -> "ChsBuffer"
                        'E' -> "MasterDNS"
                        'D' -> "Hysteria2"
                        'C' -> "Capacitor"
                        'B' -> "emergency"
                        'A' -> "nutrition"
                        'z' -> "breathing"
                        'y' -> "Anonymous"
                        'x' -> "roguelike"
                        'w' -> "toolchain"
                        'v' -> "structure"
                        'u' -> "zmz125000"
                        't' -> "Additions"
                        's' -> "threshold"
                        'r' -> "frequency"
                        'q' -> "PaddleOCR"
                        'p' -> "readiness"
                        'o' -> "parameter"
                        'n' -> "Landscape"
                        'm' -> "ringtones"
                        'l' -> "Variables"
                        'k' -> "breakdown"
                        'j' -> "injection"
                        'i' -> "Christmas"
                        'h' -> "text-only"
                        'g' -> "nbradbury"
                        'f' -> "preparing"
                        'e' -> "potential"
                        'd' -> "iceraven-"
                        'c' -> "dismissal"
                        'b' -> "apksigner"
                        'a' -> "Corrected"
                        '9' -> "precision"
                        '8' -> "Condition"
                        '7' -> "malformed"
                        '6' -> "Duplicate"
                        '5' -> "Read-only"
                        '4' -> "expansion"
                        '3' -> "Signature"
                        '2' -> "oxchat-1.5.6-linux-x64.tar.gz"
                        '1' -> "f41925c720eb7624863ddbfc1e229"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim63Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∨' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "books"
                        'L' -> "menu."
                        'K' -> "takes"
                        'J' -> "event"
                        'I' -> "AETHER"
                        'H' -> "Youamp"
                        'G' -> "Pocket"
                        'F' -> "Medium"
                        'E' -> "paired"
                        'D' -> "Mirror"
                        'C' -> "Memory"
                        'B' -> "bubble"
                        'A' -> "Vision"
                        'z' -> "Matrix"
                        'y' -> "common"
                        'x' -> "needed"
                        'w' -> "rating"
                        'v' -> "Cancel"
                        'u' -> "Vector"
                        't' -> "useful"
                        's' -> "BookOrbit"
                        'r' -> "Crossfade"
                        'q' -> "necessary"
                        'p' -> "TuxunOpen"
                        'o' -> "TuxunChat"
                        'n' -> "GeckoView"
                        'm' -> "Broadcast"
                        'l' -> "algorithm"
                        'k' -> "Wikipedia"
                        'j' -> "September"
                        'i' -> "simulator"
                        'h' -> "moritzfrey95-beep"
                        'g' -> "v0.11.0...v0.12.0"
                        'f' -> "x.rabehx.securify"
                        'e' -> "vnd.apple.mpegurl"
                        'd' -> "v0.0.19...v0.0.20"
                        'c' -> "t-arm64-1.7.1.msi"
                        'b' -> "Tobiichi-Origuchi"
                        'a' -> "com.liuguang.bdjx"
                        '9' -> "eu.faircode.email"
                        '8' -> "v0.10.0...v0.10.1"
                        '7' -> "v2.15.2...v2.16.0"
                        '6' -> "v2.15.0...v2.16.0"
                        '5' -> "v1.12.3...v1.12.4"
                        '4' -> "v1.12.1...v1.12.2"
                        '3' -> "ERROR_INVALID_ACTIVATION_CODE"
                        '2' -> "ACTION_START_EUICC_ACTIVATION"
                        '1' -> "cc5e5ab4f53c19386af0b72e2b7c44"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim62Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∧' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "chats"
                        'L' -> "ilogs"
                        'K' -> "frame"
                        'J' -> "multi"
                        'I' -> "Split"
                        'H' -> "doesn"
                        'G' -> "Docker"
                        'F' -> "Hermes"
                        'E' -> "habits"
                        'D' -> "cancel"
                        'C' -> "linked"
                        'B' -> "copied"
                        'A' -> "expand"
                        'z' -> "random"
                        'y' -> "reboot"
                        'x' -> "lydavid"
                        'w' -> "yinxing"
                        'v' -> "Vencord"
                        'u' -> "Soloist"
                        't' -> "Reddidn"
                        's' -> "Vanilla"
                        'r' -> "wquguru"
                        'q' -> "Digital"
                        'p' -> "Skydive"
                        'o' -> "Node.js"
                        'n' -> "OneXray"
                        'm' -> "cookies"
                        'l' -> "becomes"
                        'k' -> "picking"
                        'j' -> "viewing"
                        'i' -> "Ambient"
                        'h' -> "Clearer"
                        'g' -> "variant"
                        'f' -> "barcode"
                        'e' -> "AutoMix"
                        'd' -> "achievements."
                        'c' -> "weightlifting"
                        'b' -> "ColorPickerDialog"
                        'a' -> "Quantum-resistant"
                        '9' -> "RC-1-tor-0.4.9.13"
                        '8' -> "RC-1-tor-0.4.9.14"
                        '7' -> "RC-1-tor-0.4.9.17"
                        '6' -> "EUICC_MEMORY_FIELD_UNAVAILABLE"
                        '5' -> "f7ddd8e2620618ca336a7fdb721d65"
                        '4' -> "december-2026-json-parse-vulner"
                        '3' -> "bb83f436ce28c5586ceda98862fe471"
                        '2' -> "v1.0-alpha1069...v1.0-alpha1075"
                        '1' -> "d1337238bbea4a223ed0469f1aebf92"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim61Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∥' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "ready"
                        'L' -> "Thank"
                        'K' -> "Multi"
                        'J' -> "wrong"
                        'I' -> "add-ons"
                        'H' -> "Stremio"
                        'G' -> "Commits"
                        'F' -> "latency"
                        'E' -> "seeking"
                        'D' -> "reverse"
                        'C' -> "Tapping"
                        'B' -> "karaoke"
                        'A' -> "copying"
                        'z' -> "falling"
                        'y' -> "compose"
                        'x' -> "further"
                        'w' -> "divider"
                        'v' -> "welcome"
                        'u' -> "Plugins"
                        't' -> "Unified"
                        's' -> "pointer"
                        'r' -> "webview"
                        'q' -> "biggest"
                        'p' -> "staying"
                        'o' -> "massive"
                        'n' -> "LineCode"
                        'm' -> "TypeFree"
                        'l' -> "Lerngruppen"
                        'k' -> "authenticated"
                        'j' -> "hashcatHitman"
                        'i' -> "complementary"
                        'h' -> "OtavioStasiak"
                        'g' -> "Significantly"
                        'f' -> "gallegonovato"
                        'e' -> "MuntashirAkon"
                        'd' -> "jagata.suz.cvut.cz"
                        'c' -> "PersonalContextBus"
                        'b' -> "v0.3.14.250932...v0.3.15.250932"
                        'a' -> "v0.3.17.252432...v0.3.18.252432"
                        '9' -> "d5ad321128e8347d43d64efc0912c47"
                        '8' -> "e7590c6afeb97acdeeb21b94442a249"
                        '7' -> "ACTION_WIFI_AWARE_STATE_CHANGED"
                        '6' -> "ERROR_INVALID_CONFIRMATION_CODE"
                        '5' -> "ERROR_EUICC_INSUFFICIENT_MEMORY"
                        '4' -> "EMBEDDED_SUBSCRIPTION_RESULT_OK"
                        '3' -> "eac15813765a88637911a314e97d908"
                        '2' -> "db643de04aa9f909f0dcc3415c8b827"
                        '1' -> "a2a8dcc13ad9037a094b207cb84663f2"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim60Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∠' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "helps"
                        'L' -> "stuck"
                        'K' -> "write"
                        'J' -> "full-"
                        'I' -> "fails"
                        'H' -> "Center"
                        'G' -> "lookup"
                        'F' -> "family"
                        'E' -> "preset"
                        'D' -> "domain"
                        'C' -> "Follow"
                        'B' -> "polish"
                        'A' -> "Coming"
                        'z' -> "Sidebar"
                        'y' -> "Lagrange"
                        'x' -> "you-apps"
                        'w' -> "TJMolina"
                        'v' -> "EmuCoreV"
                        'u' -> "Inefy-03"
                        't' -> "movement"
                        's' -> "formerly"
                        'r' -> "Turnable"
                        'q' -> "Bilibili"
                        'p' -> "Protocol"
                        'o' -> "Snaptick"
                        'n' -> "Predidit"
                        'm' -> "generate"
                        'l' -> "Iceraven"
                        'k' -> "Breaking"
                        'j' -> "affected"
                        'i' -> "template"
                        'h' -> "registered"
                        'g' -> "restricted"
                        'f' -> "possibility"
                        'e' -> "diegomarzaa"
                        'd' -> "measurement"
                        'c' -> "JoshAtticus"
                        'b' -> "Izzyondroid"
                        'a' -> "enforcement"
                        '9' -> "Definitions"
                        '8' -> "Wake-on-LAN"
                        '7' -> "Minesweeper"
                        '6' -> "enhancement"
                        '5' -> "theabhishekchandra"
                        '4' -> "com.takeruf.perapp"
                        '3' -> "CODE_OF_CONDUCT.md"
                        '2' -> "bring-your-own-key"
                        '1' -> "com.sakusaku3939.da"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim59Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∝' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "auto-"
                        'L' -> "Minima"
                        'K' -> "Widget"
                        'J' -> "sample"
                        'I' -> "passed"
                        'H' -> "MASQUE"
                        'G' -> "giejay"
                        'F' -> "Overlay"
                        'E' -> "Convert"
                        'D' -> "encoder"
                        'C' -> "general"
                        'B' -> "carries"
                        'A' -> "freezes"
                        'z' -> "RasulOs"
                        'y' -> "Immich-"
                        'x' -> "routines"
                        'w' -> "kitsumed"
                        'v' -> "WhiteDNS"
                        'u' -> "explicit"
                        't' -> "droidrun"
                        's' -> "dismissed"
                        'r' -> "reachable"
                        'q' -> "framework"
                        'p' -> "resizable"
                        'o' -> "Metadator"
                        'n' -> "versatile"
                        'm' -> "handshake"
                        'l' -> "llama.cpp"
                        'k' -> "Sideraven"
                        'j' -> "isaacsa51"
                        'i' -> "Parametric"
                        'h' -> "HaishinKit"
                        'g' -> "sibtainocn."
                        'f' -> "Diagnostics"
                        'e' -> "FireworkSky"
                        'd' -> "jrun-portal"
                        'c' -> "Hidden-Node"
                        'b' -> "MasterDnsVPN"
                        'a' -> "Requirements"
                        '9' -> "HaishinKit.kt"
                        '8' -> "simultaneously"
                        '7' -> "GooseRelayVPN-"
                        '6' -> "whats-new.html"
                        '5' -> "v1.0.5...v1.0.6"
                        '4' -> "troubleshooting"
                        '3' -> "nexonic-technologies"
                        '2' -> "AmirrezaFarnamTaheri"
                        '1' -> "HaishinKit-0.20.5.apk"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim58Text(value: String): String {
            // Single-pass expansion (v10.173.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∙' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Watch"
                        'L' -> "Prism"
                        'K' -> "found"
                        'J' -> "tests"
                        'I' -> "pause"
                        'H' -> "speaks"
                        'G' -> "points"
                        'F' -> "v1.3.0"
                        'E' -> "region"
                        'D' -> "ranobe"
                        'C' -> "Morphe"
                        'B' -> "v1.2.0"
                        'A' -> "v6.4.1"
                        'z' -> "Assets"
                        'y' -> "Themes"
                        'x' -> "budget"
                        'w' -> "Cross-"
                        'v' -> "MoeMemos"
                        'u' -> "mudkipme"
                        't' -> "Resolved"
                        's' -> "strength"
                        'r' -> "RikkaHub"
                        'q' -> "Updating"
                        'p' -> "Password"
                        'o' -> "payments"
                        'n' -> "DOWNLOAD"
                        'm' -> "Facebook"
                        'l' -> "one-time"
                        'k' -> "spoofing"
                        'j' -> "Timeline"
                        'i' -> "probably"
                        'h' -> "Estonian"
                        'g' -> "username"
                        'f' -> "currency"
                        'e' -> "refinements"
                        'd' -> "AES-256-GCM"
                        'c' -> "crowdin.com"
                        'b' -> "approximate"
                        'a' -> "contributor"
                        '9' -> "kylecorry31"
                        '8' -> "f-droid.org"
                        '7' -> "compromised"
                        '6' -> "constraints"
                        '5' -> "Certificate"
                        '4' -> "baidujiexi_app.exe"
                        '3' -> "HTooLargeException"
                        '2' -> "dmacos-aarch64.dmg"
                        '1' -> "F973BDA62FFBF65153AE2BACBF4AA7E8"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim57Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∘' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "close"
                        'L' -> "types"
                        'K' -> "touch"
                        'J' -> "ARM64"
                        'I' -> "tiann"
                        'H' -> "limit"
                        'G' -> "times"
                        'F' -> "time."
                        'E' -> "token"
                        'D' -> "Cloud"
                        'C' -> "makes"
                        'B' -> "micro"
                        'A' -> "page."
                        'z' -> "stops"
                        'y' -> "above"
                        'x' -> "colour"
                        'w' -> "render"
                        'v' -> "Action"
                        'u' -> "repeat"
                        't' -> "marked"
                        's' -> "tokens"
                        'r' -> "Status"
                        'q' -> "adjust"
                        'p' -> "yt-dlp"
                        'o' -> "origin"
                        'n' -> "renaming"
                        'm' -> "cellular"
                        'l' -> "extended"
                        'k' -> "enjoying"
                        'j' -> "Database"
                        'i' -> "retained"
                        'h' -> "dropdown"
                        'g' -> "Revamped"
                        'f' -> "IzzySoft"
                        'e' -> "Detailed"
                        'd' -> "outdated"
                        'c' -> "Register"
                        'b' -> "promoted"
                        'a' -> "optimize"
                        '9' -> "announce"
                        '8' -> "Optimize"
                        '7' -> "adjustments"
                        '6' -> "permanently"
                        '5' -> "Development"
                        '4' -> "eventually."
                        '3' -> "QUERY_ALL_PACKAGES"
                        '2' -> "workdayAlarmClockGo"
                        '1' -> "fd3c5f9bbd47b70834a7b67699a2b013"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim56Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∑' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Agent"
                        'L' -> "vclaw-"
                        'K' -> "Before"
                        'J' -> "AstrBot"
                        'I' -> "Agentic"
                        'H' -> "Animite"
                        'G' -> "Lantern"
                        'F' -> "journal"
                        'E' -> "Copilot"
                        'D' -> "sponsored"
                        'C' -> "BooruFlow"
                        'B' -> "Upgrading"
                        'A' -> "WorkSpace"
                        'z' -> "Tunneling"
                        'y' -> "behaviour"
                        'x' -> "synthesis"
                        'w' -> "metronome"
                        'v' -> "C-to-text"
                        'u' -> "foldables"
                        't' -> "Redundant"
                        's' -> "Available"
                        'r' -> "APKMirror"
                        'q' -> "DualSub-Re"
                        'p' -> "LeanBitLab"
                        'o' -> "com.apple."
                        'n' -> "Autonomous"
                        'm' -> "favourites"
                        'l' -> "Production"
                        'k' -> "Collection"
                        'j' -> "SoundTouch"
                        'i' -> "arithmetic"
                        'h' -> "Encryption"
                        'g' -> "uditkarode"
                        'f' -> "q.AppImage"
                        'e' -> "prediction"
                        'd' -> "SOUNDPEATS"
                        'c' -> "pocket-trilium"
                        'b' -> "flux-macos.zip"
                        'a' -> "andreabenetton"
                        '9' -> "anytype-kotlin"
                        '8' -> "scribe-v3-live"
                        '7' -> "infrastructure"
                        '6' -> "webhook-schema.json"
                        '5' -> "MeeTuneTV_1.0.1.apk"
                        '4' -> "GHSA-jq38-cm25-hgrj"
                        '3' -> "LicenseRef-SCNC-1.0"
                        '2' -> "Cake_Wallet_v6.7.0-"
                        '1' -> "paperize-v4.3.1.apk"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim55Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∏' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "manga"
                        'L' -> "moves"
                        'K' -> "feeder"
                        'J' -> "splash"
                        'I' -> "copies"
                        'H' -> "fixing"
                        'G' -> "elegant"
                        'F' -> "intents"
                        'E' -> "renamed"
                        'D' -> "refuses"
                        'C' -> "sidebar"
                        'B' -> "Protect"
                        'A' -> "colours"
                        'z' -> "formula"
                        'y' -> "overall"
                        'x' -> "retries"
                        'w' -> "extensive"
                        'v' -> "LibreTube"
                        'u' -> "reasoning"
                        't' -> "repeating"
                        's' -> "disabling"
                        'r' -> "ownership"
                        'q' -> "rhenwinch"
                        'p' -> "Currently"
                        'o' -> "suggested"
                        'n' -> "execution"
                        'm' -> "BinTianqi"
                        'l' -> "collapsed"
                        'k' -> "binaries."
                        'j' -> "affecting"
                        'i' -> "condition"
                        'h' -> "draggable"
                        'g' -> "Rohit3523"
                        'f' -> "receiving"
                        'e' -> "requiring"
                        'd' -> "accidental"
                        'c' -> "especially"
                        'b' -> "libre-tube"
                        'a' -> "scheduling"
                        '9' -> "aggressive"
                        '8' -> "privileged"
                        '7' -> "identifier"
                        '6' -> "associated"
                        '5' -> "Categories"
                        '4' -> "recognized"
                        '3' -> "pano-scrobbler"
                        '2' -> "Infrastructure"
                        '1' -> "AmneziaVPN_5.0.1.5_"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim54Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∈' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "reads"
                        'L' -> "gives"
                        'K' -> "count"
                        'J' -> "views"
                        'I' -> "black"
                        'H' -> "About"
                        'G' -> "Phone"
                        'F' -> "iCloud"
                        'E' -> "Korean"
                        'D' -> "string"
                        'C' -> "newest"
                        'B' -> "Record"
                        'A' -> "Vulkan"
                        'z' -> "island"
                        'y' -> "v2rayNG"
                        'x' -> "Flatpak"
                        'w' -> "natural"
                        'v' -> "Patreon"
                        'u' -> "corners"
                        't' -> "MihrabHQ"
                        's' -> "AriaCast"
                        'r' -> "EmuCoreX"
                        'q' -> "Dartotsu"
                        'p' -> "and-code"
                        'o' -> "sun-jiao"
                        'n' -> "Meta-app"
                        'm' -> "JMComicX"
                        'l' -> "families"
                        'k' -> "measured"
                        'j' -> "carousel"
                        'i' -> "offering"
                        'h' -> "respects"
                        'g' -> "Terminal"
                        'f' -> "Suwayomi"
                        'e' -> "WebSocket"
                        'd' -> "Lawnchair"
                        'c' -> "TuxunDown"
                        'b' -> "TuxunWorld"
                        'a' -> "membership"
                        '9' -> "enteraname74"
                        '8' -> "rockhero1234"
                        '7' -> "instructions"
                        '6' -> "matsuzaka-yuki"
                        '5' -> "AmneziaVPN_5.0.3.0_"
                        '4' -> "AmneziaVPN_5.1.0.6_"
                        '3' -> "OMP-0.30.7-armv7.apk"
                        '2' -> "OMP-0.30.7-arm64.apk"
                        '1' -> "twin-desk.vercel.app"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim53Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∇' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Files"
                        'L' -> "sends"
                        'K' -> "space"
                        'J' -> "codes"
                        'I' -> "Check"
                        'H' -> "would"
                        'G' -> "glass"
                        'F' -> "Glass"
                        'E' -> "patch"
                        'D' -> "route"
                        'C' -> "Studio"
                        'B' -> "locked"
                        'A' -> "Device"
                        'z' -> "answer"
                        'y' -> "paused"
                        'x' -> "helper"
                        'w' -> "Legacy"
                        'v' -> "Delete"
                        'u' -> "Filter"
                        't' -> "effect"
                        's' -> "shaders"
                        'r' -> "program"
                        'q' -> "Instant"
                        'p' -> "Virtual"
                        'o' -> "expired"
                        'n' -> "credits"
                        'm' -> "webtoon"
                        'l' -> "unknown"
                        'k' -> "Buttons"
                        'j' -> "styling"
                        'i' -> "machine"
                        'h' -> "premium"
                        'g' -> "generic"
                        'f' -> "patched"
                        'e' -> "patches"
                        'd' -> "ignored"
                        'c' -> "bringing"
                        'b' -> "codebase"
                        'a' -> "Complete"
                        '9' -> "detected"
                        '8' -> "flashing"
                        '7' -> "Standard"
                        '6' -> "programs"
                        '5' -> "fragment"
                        '4' -> "cropping"
                        '3' -> "overflow"
                        '2' -> "Non-destructive"
                        '1' -> "v0.3.2...v0.3.3"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim52Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∅' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "There"
                        'L' -> "Built"
                        'K' -> "modes"
                        'J' -> "sleep"
                        'I' -> "entry"
                        'H' -> "press"
                        'G' -> "Every"
                        'F' -> "little"
                        'E' -> "Cookie"
                        'D' -> "smooth"
                        'C' -> "things"
                        'B' -> "result"
                        'A' -> "social"
                        'z' -> "binary"
                        'y' -> "hiding"
                        'x' -> "opt-in"
                        'w' -> "Aether"
                        'v' -> "coding"
                        'u' -> "rounded"
                        't' -> "gateway"
                        's' -> "Wayland"
                        'r' -> "Channel"
                        'q' -> "instant"
                        'p' -> "planner"
                        'o' -> "shuffle"
                        'n' -> "batchar2"
                        'm' -> "EhViewer"
                        'l' -> "seamless"
                        'k' -> "Channels"
                        'j' -> "van-geaux"
                        'i' -> "Favorites"
                        'h' -> "LibreChat"
                        'g' -> "messenger"
                        'f' -> "converted"
                        'e' -> "Bulgarian"
                        'd' -> "AmneziaWG"
                        'c' -> "countdown"
                        'b' -> "RIX-AETHER"
                        'a' -> "smoothness"
                        '9' -> "suggestion"
                        '8' -> "Long-press"
                        '7' -> "L.apple.com"
                        '6' -> "intelligent"
                        '5' -> "Recommended"
                        '4' -> "Qwen4-35B-A3B"
                        '3' -> "MeeTubeTV_2.1.1_with_"
                        '2' -> "com.garfiec.librechat"
                        '1' -> "AppProductionGuide.zip"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim51Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∃' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "turns"
                        'L' -> "them."
                        'K' -> "Video"
                        'J' -> "clock"
                        'I' -> "field"
                        'H' -> "later"
                        'G' -> "split"
                        'F' -> "trans"
                        'E' -> "Alpine"
                        'D' -> "resume"
                        'C' -> "browse"
                        'B' -> "Signed"
                        'A' -> "loaded"
                        'z' -> "Xiaomi"
                        'y' -> "Listen"
                        'x' -> "bugfix"
                        'w' -> "Access"
                        'v' -> "inline"
                        'u' -> "coming"
                        't' -> "movies"
                        's' -> "Browse"
                        'r' -> "charts"
                        'q' -> "choice"
                        'p' -> "routes"
                        'o' -> "bypass"
                        'n' -> "invalid"
                        'm' -> "refused"
                        'l' -> "Details"
                        'k' -> "WARNING"
                        'j' -> "turning"
                        'i' -> "provide"
                        'h' -> "surface"
                        'g' -> "limited"
                        'f' -> "confirm"
                        'e' -> "question"
                        'd' -> "changing"
                        'c' -> "shopping"
                        'b' -> "dragging"
                        'a' -> "bookmark"
                        '9' -> "BSUMS.txt"
                        '8' -> "summaries"
                        '7' -> "countries"
                        '6' -> "read-only"
                        '5' -> "Scheduled"
                        '4' -> "artifacts"
                        '3' -> "successful"
                        '2' -> "suwayomi.org"
                        '1' -> "Benachrichtigungen"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim50Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∀' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "mode."
                        'L' -> "making"
                        'K' -> "beside"
                        'J' -> "tunnel"
                        'I' -> "merged"
                        'H' -> "Ubuntu"
                        'G' -> "series"
                        'F' -> "Reading"
                        'E' -> "sticker"
                        'D' -> "forward"
                        'C' -> "Firefox"
                        'B' -> "kosumic"
                        'A' -> "Trilium"
                        'z' -> "NekoSurf"
                        'y' -> "combined"
                        'x' -> "provides"
                        'w' -> "stickers"
                        'v' -> "Bookmarks"
                        'u' -> "Dedicated"
                        't' -> "libxposed"
                        's' -> "questions"
                        'r' -> "handhelds"
                        'q' -> "meetube-tv"
                        'p' -> "yashoncode"
                        'o' -> "PowerPoint"
                        'n' -> "preserving"
                        'm' -> "seamlessly"
                        'l' -> "navigating"
                        'k' -> "percentage"
                        'j' -> "responsive"
                        'i' -> "SoundCloud"
                        'h' -> "dual-sub-re"
                        'g' -> "environment"
                        'f' -> "note-taking"
                        'e' -> "hookecho.io"
                        'd' -> "Independent"
                        'c' -> "discussions"
                        'b' -> "azimul-kabir"
                        'a' -> "hoangkien1703"
                        '9' -> "rajput-hemant"
                        '8' -> "aaronbamblett"
                        '7' -> "jenny-3.1.0.apk"
                        '6' -> "anti-censorship"
                        '5' -> "app.hookecho.io"
                        '4' -> "Bili.Libre.Speed"
                        '3' -> "OMP-0.30.7-webOS.ipk"
                        '2' -> "censorship-resilience"
                        '1' -> "READ_MEDIA_VISUAL_USER_SELECTED"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim49Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '↑' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Voice"
                        'L' -> "Issue"
                        'K' -> "Layout"
                        'J' -> "legacy"
                        'I' -> "beta.1"
                        'H' -> "picked"
                        'G' -> "FFmpeg"
                        'F' -> "season"
                        'E' -> "acrash"
                        'D' -> "slider"
                        'C' -> "outline"
                        'B' -> "Waypoint"
                        'A' -> "graphics"
                        'z' -> "LiteDash"
                        'y' -> "readable"
                        'x' -> "schedule"
                        'w' -> "Pomodoro"
                        'v' -> "excluded"
                        'u' -> "Wireless"
                        't' -> "Sponsors"
                        's' -> "Metadata"
                        'r' -> "Requests"
                        'q' -> "training"
                        'p' -> "Provider"
                        'o' -> "reworked"
                        'n' -> "annoying"
                        'm' -> "negative"
                        'l' -> "firmware"
                        'k' -> "shutdown"
                        'j' -> "embedded"
                        'i' -> "acrashes"
                        'h' -> "reliably"
                        'g' -> "Document"
                        'f' -> "fetching"
                        'e' -> "manifest"
                        'd' -> "Iskongkongyo"
                        'c' -> "is-fullwidth"
                        'b' -> "productivity"
                        'a' -> "Transmission"
                        '9' -> "alphabetical"
                        '8' -> "measurements"
                        '7' -> "ListenBrainz"
                        '6' -> "restrictions"
                        '5' -> "distribution"
                        '4' -> "www.ivpn.net"
                        '3' -> "libzen_office2pdf.so"
                        '2' -> "com.apple.quarantine"
                        '1' -> "AmneziaVPN_5.1.1.10_"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim48Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '≠' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "posts"
                        'L' -> "alter"
                        'K' -> "login"
                        'J' -> "block"
                        'I' -> "fixes"
                        'H' -> "Crash"
                        'G' -> "SOCKS5"
                        'F' -> "Switch"
                        'E' -> "broken"
                        'D' -> "gradle"
                        'C' -> "Galaxy"
                        'B' -> "Pd9s8Jt"
                        'A' -> "luantak"
                        'z' -> "recipes"
                        'y' -> "TurboDL"
                        'x' -> "answers"
                        'w' -> "Service"
                        'v' -> "Ventoid"
                        'u' -> "cyb3rko"
                        't' -> "History"
                        's' -> "Monitor"
                        'r' -> "unified"
                        'q' -> "sensors"
                        'p' -> "AniList"
                        'o' -> "resolve"
                        'n' -> "Extract"
                        'm' -> "license"
                        'l' -> "Persian"
                        'k' -> "blocker"
                        'j' -> "outside"
                        'i' -> "podcast"
                        'h' -> "Variant"
                        'g' -> "Swedish"
                        'f' -> "timeout"
                        'e' -> "decoder"
                        'd' -> "replies"
                        'c' -> "Migrate"
                        'b' -> "Preserve"
                        'a' -> "remember"
                        '9' -> "Chromium"
                        '8' -> "accidentally"
                        '7' -> "v1.0.3...v1.0.4"
                        '6' -> "CONTRIBUTING.md"
                        '5' -> "macos-arm64.dmg"
                        '4' -> "v0.3.1...v0.3.2"
                        '3' -> "app.grapheneos."
                        '2' -> "v2.5.0...v2.5.1"
                        '1' -> "v2.5.1...v2.6.0"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim47Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '∞' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "swipe"
                        'L' -> "guide"
                        'K' -> "minor"
                        'J' -> "click"
                        'I' -> "Athena"
                        'H' -> "normal"
                        'G' -> "health"
                        'F' -> "mirror"
                        'E' -> "Volume"
                        'D' -> "bundle"
                        'C' -> "Client"
                        'B' -> "Select"
                        'A' -> "remain"
                        'z' -> "prompt"
                        'y' -> "pinned"
                        'x' -> "banner"
                        'w' -> "shipped"
                        'v' -> "written"
                        'u' -> "receive"
                        't' -> "minimum"
                        's' -> "Catappult"
                        'r' -> "NClientV3"
                        'q' -> "GhostMode"
                        'p' -> "hardening"
                        'o' -> "exercises"
                        'n' -> "h-v1.5.0-"
                        'm' -> "Recording"
                        'l' -> "Increased"
                        'k' -> "providing"
                        'j' -> "thumbnail"
                        'i' -> "Dispatcharr"
                        'h' -> "Renarde-dev"
                        'g' -> "revenge-mod"
                        'f' -> "vectras-vm-"
                        'e' -> "Kara-Zor-El"
                        'd' -> "ClusterTune"
                        'c' -> "Transitions"
                        'b' -> "collapsible"
                        'a' -> "piko-1.7.1-"
                        '9' -> "bit-perfect"
                        '8' -> "distracting"
                        '7' -> "d-conscious"
                        '6' -> "submissions"
                        '5' -> "Flixclusive"
                        '4' -> "d.myani.org"
                        '3' -> "interrupted"
                        '2' -> "DEPENDENCY_INFO_BLOCK"
                        '1' -> "org.jetbrains.kotlin."
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim46Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '√' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "cache"
                        'L' -> "rules"
                        'K' -> "watch"
                        'J' -> "Engine"
                        'I' -> "Health"
                        'H' -> "counts"
                        'G' -> "AFinity"
                        'F' -> "returns"
                        'E' -> "leaving"
                        'D' -> "h-money-"
                        'C' -> "freefall"
                        'B' -> "finished"
                        'A' -> "Organize"
                        'z' -> "practice"
                        'y' -> "Animated"
                        'x' -> "attached"
                        'w' -> "thinking"
                        'v' -> "receiver"
                        'u' -> "charging"
                        't' -> "TalkBack"
                        's' -> "Requires"
                        'r' -> "Continue"
                        'q' -> "friendly"
                        'p' -> "Shortcuts"
                        'o' -> "immersive"
                        'n' -> "preferred"
                        'm' -> "Clipboard"
                        'l' -> "regarding"
                        'k' -> "templates"
                        'j' -> "AetherLink"
                        'i' -> "Sakura-TWT"
                        'h' -> "AppOpsNext"
                        'g' -> "television"
                        'f' -> "User-Agent"
                        'e' -> "user-attac"
                        'd' -> "double-tap"
                        'c' -> "amnezia-vpn"
                        'b' -> "patrickgold"
                        'a' -> "konstantiniiv"
                        '9' -> "francislavoie"
                        '8' -> "MasterDnsVPN-"
                        '7' -> "user-friendly"
                        '6' -> "distribution."
                        '5' -> "interruptions"
                        '4' -> "Decentralized"
                        '3' -> "architectural"
                        '2' -> "ibrahim-iqbal"
                        '1' -> "com.anthonyla.paperize"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim45Text(value: String): String {
            // Single-pass expansion (v10.166.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'π' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "radio"
                        'L' -> "Major"
                        'K' -> "shown"
                        'J' -> "Start"
                        'I' -> "group"
                        'H' -> "padloc"
                        'G' -> "Secure"
                        'F' -> "Debian"
                        'E' -> "config"
                        'D' -> "typing"
                        'C' -> "Proton"
                        'B' -> "Multi-"
                        'A' -> "Moonfin"
                        'z' -> "torrent"
                        'y' -> "nightly"
                        'x' -> "catalog"
                        'w' -> "Summary"
                        'v' -> "waiting"
                        'u' -> "removal"
                        't' -> "comment"
                        's' -> "ChatGPT"
                        'r' -> "similar"
                        'q' -> "mapping"
                        'p' -> "spacing"
                        'o' -> "Lossless"
                        'n' -> "element-"
                        'm' -> "accurate"
                        'l' -> "portrait"
                        'k' -> "incoming"
                        'j' -> "timeline"
                        'i' -> "Activity"
                        'h' -> "pipeline"
                        'g' -> "WPB-8645"
                        'f' -> "inspired"
                        'e' -> "priority"
                        'd' -> "glitches"
                        'c' -> "upcoming"
                        'b' -> "Nirajn2311"
                        'a' -> "parameters"
                        '9' -> "completion"
                        '8' -> "Monochrome"
                        '7' -> "diagnostic"
                        '6' -> "flyinghead"
                        '5' -> "themselves"
                        '4' -> "HaonRekcef"
                        '3' -> "Announcements"
                        '2' -> "pinch-to-zoom"
                        '1' -> "Comprehensive"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim44Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ω' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "smart"
                        'L' -> "light"
                        'K' -> "debug"
                        'J' -> "items"
                        'I' -> "alarm"
                        'H' -> "sound"
                        'G' -> "focus"
                        'F' -> "never"
                        'E' -> "easily"
                        'D' -> "future"
                        'C' -> "moving"
                        'B' -> "AnymeX"
                        'A' -> "jerboa"
                        'z' -> "leaves"
                        'y' -> "Stream"
                        'x' -> "record"
                        'w' -> "alerts"
                        'v' -> "events"
                        'u' -> "Report"
                        't' -> "Chores"
                        's' -> "showed"
                        'r' -> "Backup"
                        'q' -> "APatch"
                        'p' -> "Hotfix"
                        'o' -> "closed"
                        'n' -> "values"
                        'm' -> "branch"
                        'l' -> "Prevent"
                        'k' -> "primary"
                        'j' -> "AerioTV"
                        'i' -> "Harness"
                        'h' -> "Scanner"
                        'g' -> "Andiv06"
                        'f' -> "Package"
                        'e' -> "compass"
                        'd' -> "Widgets"
                        'c' -> "expense"
                        'b' -> "present"
                        'a' -> "mihonapp"
                        '9' -> "resolves"
                        '8' -> "explicitly"
                        '7' -> "instrument"
                        '6' -> "flux-linux.tar.gz"
                        '5' -> "tokenbar-v1.2.10-"
                        '4' -> "tokenbar-v1.2.12-"
                        '3' -> "tokenbar-v1.2.13-"
                        '2' -> "My-Responsitories"
                        '1' -> "shattered-pixel-dungeon"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim43Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'λ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "newer"
                        'L' -> "games"
                        'K' -> "logic"
                        'J' -> "ation"
                        'I' -> "minima"
                        'H' -> "develop"
                        'G' -> "scaling"
                        'F' -> "applied"
                        'E' -> "applies"
                        'D' -> "extract"
                        'C' -> "tahaak67"
                        'B' -> "FreeTurn"
                        'A' -> "StradaOS"
                        'z' -> "Contacts"
                        'y' -> "compiled"
                        'x' -> "KonerDev"
                        'w' -> "renovate"
                        'v' -> "markdown"
                        'u' -> "patterns"
                        't' -> "gsantner"
                        's' -> "sponsors"
                        'r' -> "www.simp"
                        'q' -> "consider"
                        'p' -> "override"
                        'o' -> "ZeroDroid"
                        'n' -> "Abestanis"
                        'm' -> "JellyBook"
                        'l' -> "Wayfinder"
                        'k' -> "Instagram"
                        'j' -> "crossfade"
                        'i' -> "intuitive"
                        'h' -> "Downgrade"
                        'g' -> "Prevented"
                        'f' -> "Listening"
                        'e' -> "FairEmail"
                        'd' -> "Elopteryx"
                        'c' -> "recurring"
                        'b' -> "milestone"
                        'a' -> "Equalizer"
                        '9' -> "extractor"
                        '8' -> "LICENSING.md"
                        '7' -> "side-by-side"
                        '6' -> "organization"
                        '5' -> "marmalade-tts-"
                        '4' -> "mullvadvpn-app"
                        '3' -> "Authentication"
                        '2' -> "SapphireRhodonite"
                        '1' -> "RetroAchievements"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim42Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ʒ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "sCode"
                        'L' -> "match"
                        'K' -> "fully"
                        'J' -> "thead"
                        'I' -> "clean"
                        'H' -> "proxy"
                        'G' -> "empty"
                        'F' -> "Other"
                        'E' -> "level"
                        'D' -> "easier"
                        'C' -> "speech"
                        'B' -> "Enable"
                        'A' -> "Editor"
                        'z' -> "Python"
                        'y' -> "turned"
                        'x' -> "Keepfin"
                        'w' -> "capcom6"
                        'v' -> "cleaner"
                        'u' -> "Waterfox"
                        't' -> "endpoint"
                        's' -> "ordinary"
                        'r' -> "infinite"
                        'q' -> "continue"
                        'p' -> "December"
                        'o' -> "Podcasts"
                        'n' -> "Navidrome"
                        'm' -> "highlight"
                        'l' -> "rewritten"
                        'k' -> "translate"
                        'j' -> "Xray-core"
                        'i' -> "restoring"
                        'h' -> "challenge"
                        'g' -> "Translate"
                        'f' -> "web-to-app"
                        'e' -> "WrichikBasu"
                        'd' -> "exif-eraser"
                        'c' -> "HyperBridge"
                        'b' -> "Bit-Perfect"
                        'a' -> "Dependencies"
                        '9' -> "telegram.org"
                        '8' -> "unexpectedly"
                        '7' -> "announcement"
                        '6' -> "reproducible"
                        '5' -> "massivemadness"
                        '4' -> "MODIFY_PHONE_STATE"
                        '3' -> "YashwanthKamireddi"
                        '2' -> "Picture-in-Picture"
                        '1' -> "LaunchAppOperationPlugin"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim41Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ʃ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "style"
                        'L' -> "input"
                        'K' -> "usage"
                        'J' -> "allow"
                        'I' -> "cover"
                        'H' -> "Media"
                        'G' -> "calls"
                        'F' -> "tempus"
                        'E' -> "Export"
                        'D' -> "Remote"
                        'C' -> "appear"
                        'B' -> "method"
                        'A' -> "drawer"
                        'z' -> "Import"
                        'y' -> "script"
                        'x' -> "efixes"
                        'w' -> "Automix"
                        'v' -> "grouped"
                        'u' -> "hotspot"
                        't' -> "needed."
                        's' -> "publish"
                        'r' -> "Sharing"
                        'q' -> "records"
                        'p' -> "Disable"
                        'o' -> "Initial"
                        'n' -> "gamepad"
                        'm' -> "Psiphon"
                        'l' -> "Account"
                        'k' -> "pairing"
                        'j' -> "GrapheneOS"
                        'i' -> "properties"
                        'h' -> "highlights"
                        'g' -> "translator"
                        'f' -> "JavaScript"
                        'e' -> "Automattic"
                        'd' -> "integrated"
                        'c' -> "credential"
                        'b' -> "predictive"
                        'a' -> "Permission"
                        '9' -> "distinguish"
                        '8' -> "configuring"
                        '7' -> "Trail-Sense"
                        '6' -> "easy-to-use"
                        '5' -> "consumption"
                        '4' -> "lady_beetle"
                        '3' -> "traditional"
                        '2' -> "translators"
                        '1' -> "apps.obtainium.imranr.dev"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim40Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ƒ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Pixel"
                        'L' -> "Minor"
                        'K' -> "album"
                        'J' -> "clear"
                        'I' -> "large"
                        'H' -> "wax911"
                        'G' -> "Termux"
                        'F' -> "Photos"
                        'E' -> "OpenAI"
                        'D' -> "higher"
                        'C' -> "people"
                        'B' -> "SHA256"
                        'A' -> "Option"
                        'z' -> "Freedium"
                        'y' -> "Aliucord"
                        'x' -> "Firebase"
                        'w' -> "Kifranei"
                        'v' -> "Sentinel"
                        'u' -> "Verified"
                        't' -> "software"
                        's' -> "sideload"
                        'r' -> "barcodes"
                        'q' -> "strategy"
                        'p' -> "Refactor"
                        'o' -> "miru-app"
                        'n' -> "Internal"
                        'm' -> "standard"
                        'l' -> "smoothly"
                        'k' -> "grouping"
                        'j' -> "enhanced"
                        'i' -> "renderer"
                        'h' -> "learning"
                        'g' -> "stopping"
                        'f' -> "filename"
                        'e' -> "contrast"
                        'd' -> "mvanhorn"
                        'c' -> "Multiple"
                        'b' -> "sentence"
                        'a' -> "MagicDesk"
                        '9' -> "librepods"
                        '8' -> "VpnAutoSwitch"
                        '7' -> "inspirational"
                        '6' -> "musly-ios.ipa"
                        '5' -> "ShakeAlarmClock"
                        '4' -> "gyawun-v2.0.18-"
                        '3' -> "estrattonbailey"
                        '2' -> "Fcomment-2567228826"
                        '1' -> "v2026.05.10.180256-27c7e11"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim39Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ɛ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Drive"
                        'L' -> "daily"
                        'K' -> "right"
                        'J' -> "tasks"
                        'I' -> "panel"
                        'H' -> "Local"
                        'G' -> "sweyer"
                        'F' -> "Server"
                        'E' -> "Claude"
                        'D' -> "Arabic"
                        'C' -> "Skykeep"
                        'B' -> "earbuds"
                        'A' -> "utility"
                        'z' -> "Weather"
                        'y' -> "Explore"
                        'x' -> "finally"
                        'w' -> "pending"
                        'v' -> "classic"
                        'u' -> "initial"
                        't' -> "Classic"
                        's' -> "casting"
                        'r' -> "caching"
                        'q' -> "CarPlay"
                        'p' -> "contact"
                        'o' -> "problem"
                        'n' -> "OnePlus"
                        'm' -> "ColorOS"
                        'l' -> "various"
                        'k' -> "bunnylock"
                        'j' -> "encounter"
                        'i' -> "thousands"
                        'h' -> "Interface"
                        'g' -> "AmazeFile"
                        'f' -> "TeamAmaze"
                        'e' -> "Reminders"
                        'd' -> "appearing"
                        'c' -> "automated"
                        'b' -> "protected"
                        'a' -> "bitwarden"
                        '9' -> "replacing"
                        '8' -> "remaining"
                        '7' -> "LosLonelyDevs"
                        '6' -> "www.yuque.com"
                        '5' -> "tailscale.com"
                        '4' -> "communication"
                        '3' -> "FoodExpirationDates"
                        '2' -> "software.mdev.books"
                        '1' -> "dev.mozzius.graysky"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim38Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ɛ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "major"
                        'L' -> "place"
                        'K' -> "stays"
                        'J' -> "tools"
                        'I' -> "reduce"
                        'H' -> "unlock"
                        'G' -> "cannot"
                        'F' -> "groups"
                        'E' -> "detail"
                        'D' -> "Manage"
                        'C' -> "afaneca"
                        'B' -> "friends"
                        'A' -> "keeping"
                        'z' -> "Cleaner"
                        'y' -> "mumu-lhl"
                        'x' -> "Floating"
                        'w' -> "fastlane"
                        'v' -> "interval"
                        'u' -> "Wholphin"
                        't' -> "MiaoMint"
                        's' -> "removing"
                        'r' -> "efocuses"
                        'q' -> "Remember"
                        'p' -> "pressing"
                        'o' -> "homepage"
                        'n' -> "GameOfLife"
                        'm' -> "PaperForge"
                        'l' -> "aayush2622"
                        'k' -> "wolfsolver"
                        'j' -> "Sideloadly"
                        'i' -> "Snapdragon"
                        'h' -> "standalone"
                        'g' -> "ReadYouApp"
                        'f' -> "introduced"
                        'e' -> "Integrated"
                        'd' -> "ani-6.4.1-"
                        'c' -> "decryption"
                        'b' -> "deprecated"
                        'a' -> "v-apex-drama"
                        '9' -> "registration"
                        '8' -> "ConverterNOW"
                        '7' -> "Reproducible"
                        '6' -> "doubleangels"
                        '5' -> "DaVinci9196."
                        '4' -> "jameskokoska"
                        '3' -> "BLUETOOTH_PRIVILEGED"
                        '2' -> "a804a57fc085e80c6cf5c1fcba0"
                        '1' -> "e50a1c03fe20dbe36bd6e8573679"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim37Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ɔ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Smart"
                        'L' -> "photo"
                        'K' -> "Track"
                        'J' -> "older"
                        'I' -> "order"
                        'H' -> "cloud"
                        'G' -> "there"
                        'F' -> "setup"
                        'E' -> "below"
                        'D' -> "Audio"
                        'C' -> "Share"
                        'B' -> "table"
                        'A' -> "until"
                        'z' -> "names"
                        'y' -> "small"
                        'x' -> "state"
                        'w' -> "kernel"
                        'v' -> "saving"
                        'u' -> "Stable"
                        't' -> "verify"
                        's' -> "multi-"
                        'r' -> "Various"
                        'q' -> "example"
                        'p' -> "Premium"
                        'o' -> "reduced"
                        'n' -> "prompts"
                        'm' -> "Bugfixes"
                        'l' -> "expanded"
                        'k' -> "Dependency"
                        'j' -> "operations"
                        'i' -> "contribute"
                        'h' -> "validation"
                        'g' -> "regression"
                        'f' -> "Antigravity"
                        'e' -> "darriousliu"
                        'd' -> "independent"
                        'c' -> "LibreOffice"
                        'b' -> "IzzyOnDroid"
                        'a' -> "ArchiveTune"
                        '9' -> "maxrave-dev"
                        '8' -> "unnecessary"
                        '7' -> "calculation"
                        '6' -> "destination"
                        '5' -> "placeholder"
                        '4' -> "differences"
                        '3' -> "introducing"
                        '2' -> "UnifiedPush"
                        '1' -> "team-spotube"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim36Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ɔ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Open-"
                        'L' -> "cards"
                        'K' -> "queue"
                        'J' -> "Build"
                        'I' -> "whole"
                        'H' -> "timer"
                        'G' -> "based"
                        'F' -> "Allow"
                        'E' -> "title"
                        'D' -> "saved"
                        'C' -> "again"
                        'B' -> "jyour"
                        'A' -> "model"
                        'z' -> "pages"
                        'y' -> "Notes"
                        'x' -> "agent"
                        'w' -> "Quick"
                        'v' -> "Wi-Fi"
                        'u' -> "works"
                        't' -> "quick"
                        's' -> "sheet"
                        'r' -> "check"
                        'q' -> "store"
                        'p' -> "users"
                        'o' -> "songs"
                        'n' -> "could"
                        'm' -> "speed"
                        'l' -> "being"
                        'k' -> "since"
                        'j' -> "fixed"
                        'i' -> "added"
                        'h' -> "voice"
                        'g' -> "Apple"
                        'f' -> "color"
                        'e' -> "track"
                        'd' -> "keeps"
                        'c' -> "theme"
                        'b' -> "image"
                        'a' -> "about"
                        '9' -> "icons"
                        '8' -> "links"
                        '7' -> "under"
                        '6' -> "Store"
                        '5' -> "start"
                        '4' -> "still"
                        '3' -> "error"
                        '2' -> "share"
                        '1' -> "align"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim35Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 41 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ŋ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'F' -> "motion"
                        'E' -> "Modern"
                        'D' -> "thread"
                        'C' -> "online"
                        'B' -> "Minimal"
                        'A' -> "digital"
                        'z' -> "workout"
                        'y' -> "Welcome"
                        'x' -> "logging"
                        'w' -> "context"
                        'v' -> "matches"
                        'u' -> "bmax121"
                        't' -> "because"
                        's' -> "replace"
                        'r' -> "syncing"
                        'q' -> "cleanup"
                        'p' -> "scripts"
                        'o' -> "myfin-api"
                        'n' -> "g5a4870c0"
                        'm' -> "Homedroid"
                        'l' -> "Companion"
                        'k' -> "Tailscale"
                        'j' -> "Brazilian"
                        'i' -> "Microsoft"
                        'h' -> "telemetry"
                        'g' -> "reference"
                        'f' -> "character"
                        'e' -> "sometimes"
                        'd' -> "instantly"
                        'c' -> "Developer"
                        'b' -> "Shattered"
                        'a' -> "generator"
                        '9' -> "returning"
                        '8' -> "transport"
                        '7' -> "revenge-xposed"
                        '6' -> "leanbitlab-org"
                        '5' -> "x.meshlive.app"
                        '4' -> "flixclusiveorg"
                        '3' -> "initialization"
                        '2' -> "t-arm64-setup.exe"
                        '1' -> "DISALLOW_SIM_GLOBALLY"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim34Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ŋ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "within"
                        'L' -> "assets"
                        'K' -> "again."
                        'J' -> "Reader"
                        'I' -> "wening"
                        'H' -> "artist"
                        'G' -> "cross-"
                        'F' -> "morphe-"
                        'E' -> "trigger"
                        'D' -> "per-app"
                        'C' -> "blocked"
                        'B' -> "article"
                        'A' -> "traffic"
                        'z' -> "Playing"
                        'y' -> "Storage"
                        'x' -> "Special"
                        'w' -> "lossless"
                        'v' -> "variants"
                        'u' -> "entirely"
                        't' -> "Adaptive"
                        's' -> "duration"
                        'r' -> "actually"
                        'q' -> "guidance"
                        'p' -> "Subsonic"
                        'o' -> "vertical"
                        'n' -> "Migrated"
                        'm' -> "deleting"
                        'l' -> "articles"
                        'k' -> "Consider"
                        'j' -> "instance"
                        'i' -> "breaking"
                        'h' -> "physical"
                        'g' -> "contains"
                        'f' -> "sidhant947"
                        'e' -> "telemetry."
                        'd' -> "simplicity"
                        'c' -> "Experience"
                        'b' -> "NihilDigit"
                        'a' -> "element-hq"
                        '9' -> "Collective"
                        '8' -> "persistent"
                        '7' -> "Vietnamese"
                        '6' -> "additional"
                        '5' -> "authenticator"
                        '4' -> "normalization"
                        '3' -> "SharedPreferences"
                        '2' -> "cosmictaserdev-creator"
                        '1' -> "freedium-mirror-web.vercel.app"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim33Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ħ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "synced"
                        'L' -> "Better"
                        'K' -> "process"
                        'J' -> "minutes"
                        'I' -> "country"
                        'H' -> "failure"
                        'G' -> "migrate"
                        'F' -> "tapping"
                        'E' -> "virtual"
                        'D' -> "rssh-org"
                        'C' -> "LibreFit"
                        'B' -> "Crustack"
                        'A' -> "emulator"
                        'z' -> "browsing"
                        'y' -> "recorder"
                        'x' -> "managing"
                        'w' -> "deletion"
                        'v' -> "Calendar"
                        'u' -> "sing-box"
                        't' -> "Anthropic"
                        's' -> "sameerasw"
                        'r' -> "Configure"
                        'q' -> "Ukrainian"
                        'p' -> "sensitive"
                        'o' -> "scheduled"
                        'n' -> "Migration"
                        'm' -> "unlocking"
                        'l' -> "generated"
                        'k' -> "biometric"
                        'j' -> "debugging"
                        'i' -> "thumbnails"
                        'h' -> "characters"
                        'g' -> "SpatialFlow"
                        'f' -> "word-synced"
                        'e' -> "qBittorrent"
                        'd' -> "persistence"
                        'c' -> "transparent"
                        'b' -> "Collections"
                        'a' -> "credentials"
                        '9' -> "diagnostics"
                        '8' -> "ShazanZaidii"
                        '7' -> "disappearing"
                        '6' -> "Bumblebee202111"
                        '5' -> "musly-setup.exe"
                        '4' -> "MasterDnsVPN-GG"
                        '3' -> "v1.3.0...v1.3.1"
                        '2' -> "david-livefront"
                        '1' -> "thanosproatcnb-ops"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim32Text(value: String): String {
            // Single-pass expansion (v10.167.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ħ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Xposed"
                        'L' -> "Liquid"
                        'K' -> "a-mabe"
                        'J' -> "quotes"
                        'I' -> "German"
                        'H' -> "Gemini"
                        'G' -> "review"
                        'F' -> "Reddit"
                        'E' -> "labels"
                        'D' -> "errors"
                        'C' -> "Lyrics"
                        'B' -> "visual"
                        'A' -> "Polish"
                        'z' -> "header"
                        'y' -> "caused"
                        'x' -> "master"
                        'w' -> "Island"
                        'v' -> "speaker"
                        'u' -> "clearer"
                        't' -> "compact"
                        's' -> "overlay"
                        'r' -> "restart"
                        'q' -> "earlier"
                        'p' -> "picture"
                        'o' -> "effects"
                        'n' -> "problems"
                        'm' -> "Internet"
                        'l' -> "OpenHIIT"
                        'k' -> "NotallyX"
                        'j' -> "yourself"
                        'i' -> "Location"
                        'h' -> "beppe2880"
                        'g' -> "Classipod"
                        'f' -> "Beautiful"
                        'e' -> "Lightning"
                        'd' -> "Subtitles"
                        'c' -> "OpenMapper"
                        'b' -> "translated"
                        'a' -> "essentials"
                        '9' -> "dictionaries"
                        '8' -> "KiduyuTv_final"
                        '7' -> "ferraridamiano"
                        '6' -> "authentication"
                        '5' -> "v26.7.13.C01-Dev"
                        '4' -> "GPL-3.0-or-later"
                        '3' -> "en.wikipedia.org"
                        '2' -> "chenzhenyu-k0epm"
                        '1' -> "DISALLOW_ASSIST_CONTENT"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim31Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'þ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "starts"
                        'L' -> "Direct"
                        'K' -> "README"
                        'J' -> "puzzle"
                        'I' -> "manual"
                        'H' -> "adding"
                        'G' -> "second"
                        'F' -> "d4rken"
                        'E' -> "closes"
                        'D' -> "albums"
                        'C' -> "secure"
                        'B' -> "follow"
                        'A' -> "hotfix"
                        'z' -> "Update"
                        'y' -> "Italian"
                        'x' -> "started"
                        'w' -> "Actions"
                        'v' -> "Default"
                        'u' -> "Refresh"
                        't' -> "flutter"
                        's' -> "require"
                        'r' -> "failing"
                        'q' -> "visible"
                        'p' -> "getting"
                        'o' -> "correct"
                        'n' -> "elements"
                        'm' -> "cization"
                        'l' -> "Reworked"
                        'k' -> "Keyboard"
                        'j' -> "accuracy"
                        'i' -> "manually"
                        'h' -> "anonymous"
                        'g' -> "component"
                        'f' -> "Hungarian"
                        'e' -> "incorrect"
                        'd' -> "Implement"
                        'c' -> "Onboarding"
                        'b' -> "horizontal"
                        'a' -> "activities"
                        '9' -> "Statistics"
                        '8' -> "monochrome"
                        '7' -> "configured"
                        '6' -> "individual"
                        '5' -> "kavishdevar"
                        '4' -> "FadCam-v3.0.1-"
                        '3' -> "apps.apple.com"
                        '2' -> "Text-to-Speech"
                        '1' -> "fork-maintainers"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim30Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Þ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "wallet"
                        'L' -> "colors"
                        'K' -> "a-Next"
                        'J' -> "should"
                        'I' -> "format"
                        'H' -> "upload"
                        'G' -> "Browser"
                        'F' -> "testing"
                        'E' -> "archive"
                        'D' -> "eddyizm"
                        'C' -> "Expanded"
                        'B' -> "firewall"
                        'A' -> "verified"
                        'z' -> "sparkles"
                        'y' -> "response"
                        'x' -> "applying"
                        'w' -> "Mastodon"
                        'v' -> "creation"
                        'u' -> "Homebrew"
                        't' -> "Language"
                        's' -> "pershoot"
                        'r' -> "overhaul"
                        'q' -> "identity"
                        'p' -> "netbirdio"
                        'o' -> "thumb-key"
                        'n' -> "variables"
                        'm' -> "container"
                        'l' -> "recommend"
                        'k' -> "nyxiereal"
                        'j' -> "ranobe-org"
                        'i' -> "Everything"
                        'h' -> "wangzhishou"
                        'g' -> "Integration"
                        'f' -> "overlapping"
                        'e' -> "temperature"
                        'd' -> "diegolmello"
                        'c' -> "temporarily"
                        'b' -> "flut-renamer"
                        'a' -> "JellyBookOrg"
                        '9' -> "word-by-word"
                        '8' -> "optimization"
                        '7' -> "Localization"
                        '6' -> "optimizations"
                        '5' -> "Compatibility"
                        '4' -> "pocket-casts-"
                        '3' -> "allowInsecure"
                        '2' -> "tokenbar-v1.2.14-"
                        '1' -> "com.trianguloy.urlchecker"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim29Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ð' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "around"
                        'L' -> "offers"
                        'K' -> "Source"
                        'J' -> "itself"
                        'I' -> "Screen"
                        'H' -> "direct"
                        'G' -> "Faster"
                        'F' -> "recent"
                        'E' -> "public"
                        'D' -> "whether"
                        'C' -> "Privacy"
                        'B' -> "follows"
                        'A' -> "Discord"
                        'z' -> "Network"
                        'y' -> "Notable"
                        'x' -> "smaller"
                        'w' -> "Ability"
                        'v' -> "entries"
                        'u' -> "Upgrade"
                        't' -> "Profile"
                        's' -> "parsing"
                        'r' -> "Bitcoin"
                        'q' -> "Signing"
                        'p' -> "tablets"
                        'o' -> "episode"
                        'n' -> "OpenList"
                        'm' -> "DeepSeek"
                        'l' -> "function"
                        'k' -> "stations"
                        'j' -> "powerful"
                        'i' -> "rotation"
                        'h' -> "specific"
                        'g' -> "possible"
                        'f' -> "reminder"
                        'e' -> "IMPROVED"
                        'd' -> "matching"
                        'c' -> "allowing"
                        'b' -> "creating"
                        'a' -> "preserve"
                        '9' -> "all-in-one"
                        '8' -> "introduces"
                        '7' -> "Indonesian"
                        '6' -> "Chromecast"
                        '5' -> "visibility"
                        '4' -> "Introduced"
                        '3' -> "t-x64-setup.exe"
                        '2' -> "www.patreon.com"
                        '1' -> "Sharique-Hassan-Malik"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim28Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'Ð' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "target"
                        'L' -> "hidden"
                        'K' -> "French"
                        'J' -> "failed"
                        'I' -> "Custom"
                        'H' -> "active"
                        'G' -> "select"
                        'F' -> "behind"
                        'E' -> "Create"
                        'D' -> "weather"
                        'C' -> "scanner"
                        'B' -> "monitor"
                        'A' -> "Nothing"
                        'z' -> "powered"
                        'y' -> "Platform"
                        'x' -> "amethyst"
                        'w' -> "organize"
                        'v' -> "failures"
                        'u' -> "detailed"
                        't' -> "recovery"
                        's' -> "starting"
                        'r' -> "transfer"
                        'q' -> "Arcticons"
                        'p' -> "converter"
                        'o' -> "featuring"
                        'n' -> "selecting"
                        'm' -> "equalizer"
                        'l' -> "endpoints"
                        'k' -> "AntsyLich"
                        'j' -> "TNT-Likely"
                        'i' -> "consistent"
                        'h' -> "Extensions"
                        'g' -> "production"
                        'f' -> "Background"
                        'e' -> "formatting"
                        'd' -> "mateusz-bak"
                        'c' -> "recommended"
                        'b' -> "fingerprint"
                        'a' -> "Npepperlinux"
                        '9' -> "rignaneseleo"
                        '8' -> "synchronized"
                        '7' -> "capabilities"
                        '6' -> "Authenticator"
                        '5' -> "three-finger-swipe"
                        '4' -> "ungoogled-software"
                        '3' -> "monarchsofchaos004-gif"
                        '2' -> "super-productivity.com"
                        '1' -> "DISALLOW_ADD_PRIVATE_PROFILE"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim27Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'œ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "window"
                        'L' -> "Design"
                        'K' -> "handle"
                        'J' -> "report"
                        'I' -> "remove"
                        'H' -> "viewer"
                        'G' -> "delete"
                        'F' -> "brings"
                        'E' -> "tracks"
                        'D' -> "strings"
                        'C' -> "Dynamic"
                        'B' -> "mods-hd"
                        'A' -> "mmatyas"
                        'z' -> "presets"
                        'y' -> "Crowdin"
                        'x' -> "closing"
                        'w' -> "include"
                        'v' -> "bundled"
                        'u' -> "Samsung"
                        't' -> "routing"
                        's' -> "wireless"
                        'r' -> "LemmyNet"
                        'q' -> "terminal"
                        'p' -> "Campfire"
                        'o' -> "Messages"
                        'n' -> "podcasts"
                        'm' -> "together"
                        'l' -> "analysis"
                        'k' -> "Overview"
                        'j' -> "properly"
                        'i' -> "Assistant"
                        'h' -> "Checksums"
                        'g' -> "Refreshed"
                        'f' -> "bookmarks"
                        'e' -> "improving"
                        'd' -> "sashkinbro"
                        'c' -> "cuong-tran"
                        'b' -> "DataBackup"
                        'a' -> "Calculator"
                        '9' -> "Sxuan-Coder"
                        '8' -> "Self-hosted"
                        '7' -> "compression"
                        '6' -> "maintenance"
                        '5' -> "BlackSpectrum-0"
                        '4' -> "SafeHaven-Store"
                        '3' -> "shizuku.rikka.app"
                        '2' -> "czy0729.lanzoub.com"
                        '1' -> "ungoogled-chromium-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim26Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'æ' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "pthing"
                        'L' -> "scroll"
                        'K' -> "launch"
                        'J' -> "number"
                        'I' -> "Gradle"
                        'H' -> "models"
                        'G' -> "fdroid"
                        'F' -> "create"
                        'E' -> "design"
                        'D' -> "numbers"
                        'C' -> "sending"
                        'B' -> "ad-free"
                        'A' -> "artwork"
                        'z' -> "minimal"
                        'y' -> "sign-in"
                        'x' -> "adeeteya"
                        'w' -> "anything"
                        'v' -> "reported"
                        'u' -> "TwinDesk"
                        't' -> "WhatsApp"
                        's' -> "OpenCalc"
                        'r' -> "InterTune"
                        'q' -> "Encrypted"
                        'p' -> "analytics"
                        'o' -> "beautiful"
                        'n' -> "lifecycle"
                        'm' -> "README.md"
                        'l' -> "optimized"
                        'k' -> "Translated"
                        'j' -> "SeedlessDS"
                        'i' -> "transition"
                        'h' -> "clementwzk"
                        'g' -> "continuous"
                        'f' -> "RocketChat"
                        'e' -> "LibreFitOrg"
                        'd' -> "reveler-hub"
                        'c' -> "XayahSuSuSu"
                        'b' -> "Customizable"
                        'a' -> "Experimental"
                        '9' -> "Darkempire78"
                        '8' -> "mpretty-cyro"
                        '7' -> "highlighting"
                        '6' -> "Configurable"
                        '5' -> "h-sms-gateway"
                        '4' -> "Documentation"
                        '3' -> "Customization"
                        '2' -> "appcoins-wallet-"
                        '1' -> "NewPipeExtractor"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim25Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ø' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "output"
                        'L' -> "enable"
                        'K' -> "Mobile"
                        'J' -> "Choose"
                        'I' -> "Please"
                        'H' -> "stopped"
                        'G' -> "capture"
                        'F' -> "jHosted"
                        'E' -> "chapter"
                        'D' -> "command"
                        'C' -> "cizable"
                        'B' -> "nothing"
                        'A' -> "prevent"
                        'z' -> "upgrade"
                        'x' -> "against"
                        'w' -> "protocol"
                        'v' -> "chapters"
                        'u' -> "ImranR98"
                        't' -> "Privacy-"
                        's' -> "pia-foss"
                        'r' -> "Advanced"
                        'q' -> "included"
                        'p' -> "favorite"
                        'o' -> "Real-time"
                        'n' -> "directory"
                        'l' -> "AirBridge"
                        'k' -> "VSCodroid"
                        'j' -> "MorpheApp"
                        'i' -> "Automated"
                        'h' -> "published"
                        'g' -> "Appearance"
                        'f' -> "imashnake0"
                        'e' -> "Compressor"
                        'd' -> "automation"
                        'c' -> "MilosKozak"
                        'b' -> "appearance"
                        'a' -> "OpenRouter"
                        '9' -> "FireflyVPN-"
                        '8' -> "v0.10.10-beta"
                        '7' -> "abdallahmehiz"
                        '6' -> "comprehensive"
                        '5' -> "SilentCoderHere"
                        '4' -> "PiPixiv-v2.9.2-"
                        '3' -> "ShizuCallRecorder"
                        '2' -> "EhViewer-NekoInverter"
                        '1' -> "com.dimtion.shaarlier"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim24Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 47 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ß' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "single"
                        'L' -> "Simple"
                        'K' -> "inside"
                        'J' -> "please"
                        'I' -> "shared"
                        'H' -> "Turkish"
                        'G' -> "Russian"
                        'F' -> "warning"
                        'E' -> "weblate"
                        'D' -> "focused"
                        'C' -> "reports"
                        'B' -> "gallery"
                        'A' -> "results"
                        'z' -> "section"
                        'y' -> "certain"
                        'x' -> "seconds"
                        'w' -> "Control"
                        'v' -> "disable"
                        'u' -> "runtime"
                        't' -> "request"
                        's' -> "hxreborn"
                        'r' -> "straight"
                        'q' -> "required"
                        'p' -> "advanced"
                        'o' -> "computer"
                        'n' -> "behavior"
                        'm' -> "astraedus"
                        'l' -> "dmzz-yyhyy"
                        'k' -> "conditions"
                        'j' -> "brightness"
                        'i' -> "Jman-Github"
                        'h' -> "description"
                        'g' -> "orientation"
                        'f' -> "Performance"
                        'd' -> "attestation"
                        'c' -> "AppVerifier"
                        'b' -> "significant"
                        'a' -> "Maintenance"
                        '9' -> "kiduyu-klaus"
                        '8' -> "Hash-Studios"
                        '7' -> "enhancements"
                        '6' -> "Liquid-Glass-"
                        '5' -> "significantly"
                        '4' -> "WhatsAppCleaner"
                        '3' -> "phsycologicalFudge"
                        '2' -> "shatteredpixel.com"
                        '1' -> "SlimSocial-for-Facebook"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim23Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¡' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "EvanKoe"
                        'L' -> "toolbar"
                        'K' -> "several"
                        'I' -> "removed"
                        'H' -> "requires"
                        'G' -> "animated"
                        'F' -> "comments"
                        'E' -> "Launcher"
                        'D' -> "OpenCode"
                        'C' -> "blocking"
                        'B' -> "subtitle"
                        'A' -> "scanning"
                        'z' -> "document"
                        'y' -> "external"
                        'x' -> "Enhanced"
                        'w' -> "reliable"
                        'v' -> "calendar"
                        'u' -> "alongside"
                        't' -> "Optimized"
                        's' -> "correctly"
                        'r' -> "real-time"
                        'q' -> "developer"
                        'p' -> "workspace"
                        'o' -> "IMPORTANT"
                        'n' -> "Community"
                        'm' -> "end-to-end"
                        'l' -> "protection"
                        'k' -> "long-press"
                        'j' -> "statistics"
                        'i' -> "dictionary"
                        'h' -> "dessalines"
                        'g' -> "Navigation"
                        'f' -> "WordPress-"
                        'e' -> "wordpress-"
                        'd' -> "soupslurpr"
                        'c' -> "processing"
                        'b' -> "Lightweight"
                        'a' -> "replacement"
                        '9' -> "lichess-org"
                        '8' -> "suggestions"
                        '7' -> "Multigravity"
                        '6' -> "colonelpanic8"
                        '5' -> "OpenStreetMap"
                        '4' -> "Audiobookshelf"
                        '3' -> "Tommy-Geenexus"
                        '2' -> "MohitMaliFtechiz"
                        '1' -> "org.thunderdog.challegram"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim22Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '÷' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "HyperOS"
                        'L' -> "Spanish"
                        'K' -> "quality"
                        'J' -> "WebView"
                        'I' -> "r0adkll"
                        'H' -> "sorting"
                        'G' -> "dynamic"
                        'F' -> "Updates"
                        'E' -> "gesture"
                        'D' -> "refresh"
                        'C' -> "workflow"
                        'B' -> "Japanese"
                        'A' -> "internal"
                        'z' -> "messaging"
                        'y' -> "subtitles"
                        'x' -> "landscape"
                        'w' -> "discovery"
                        'v' -> "recording"
                        'u' -> "monitoring"
                        't' -> "encryption"
                        's' -> "social-app"
                        'r' -> "components"
                        'q' -> "preference"
                        'p' -> "VirusTotal"
                        'o' -> "foreground"
                        'n' -> "collection"
                        'm' -> "smooth-app"
                        'l' -> "vfoodfacts"
                        'k' -> "AbdeltwabMF"
                        'j' -> "Application"
                        'i' -> "VishnuSanal"
                        'h' -> "third-party"
                        'g' -> "interactive"
                        'f' -> "damontecres"
                        'e' -> "Traditional"
                        'd' -> "shihuili1218"
                        'c' -> "darkmoonight"
                        'b' -> "Notification"
                        'a' -> "freeCodeCamp"
                        '9' -> "conversation"
                        '8' -> "b-foundation"
                        '7' -> "subscription"
                        '6' -> "announcements"
                        '5' -> "codenameakshay"
                        '4' -> "Arcticons-Team"
                        '3' -> "Privacy-focused"
                        '2' -> "synchronization"
                        '1' -> "arthur-oliveira-aptoide"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim21Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '‰' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "hments"
                        'L' -> "battery"
                        'K' -> "enabled"
                        'J' -> "Library"
                        'I' -> "signing"
                        'H' -> "already"
                        'G' -> "channel"
                        'F' -> "LSPosed"
                        'E' -> "editing"
                        'D' -> "ability"
                        'C' -> "showing"
                        'B' -> "category"
                        'A' -> "contacts"
                        'z' -> "Security"
                        'y' -> "Cization"
                        'x' -> "rustdesk"
                        'w' -> "updating"
                        'v' -> "adaptive"
                        'u' -> "ReVanced"
                        't' -> "Universal"
                        's' -> "dedicated"
                        'r' -> "Automatic"
                        'q' -> "indicator"
                        'p' -> "animation"
                        'o' -> "g048f581c"
                        'n' -> "Soundcore"
                        'm' -> "dashboard"
                        'l' -> "reporting"
                        'k' -> "revanced-"
                        'j' -> "RyanYuuki"
                        'i' -> "nt4f04uNd"
                        'h' -> "calculator"
                        'g' -> "GreenStash"
                        'f' -> "resolution"
                        'e' -> "generation"
                        'd' -> "dependency"
                        'c' -> "Xed-Editor"
                        'b' -> "spacecowboy"
                        'a' -> "igorescodro"
                        '9' -> "theovilardo"
                        '8' -> "confirmation"
                        '7' -> "Miscellaneous"
                        '6' -> "tstore-adblock"
                        '5' -> "TrackerControl"
                        '4' -> "piwigo-flutter-app"
                        '3' -> "www.virustotal.com"
                        '2' -> "kreate.knighthat.me"
                        '1' -> "appium-uiautomator2-"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim20Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '‡' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "activity"
                        'L' -> "different"
                        'K' -> "disabled"
                        'J' -> "position"
                        'I' -> "original"
                        'H' -> "hardware"
                        'G' -> "floating"
                        'F' -> "includes"
                        'E' -> "Jellyfin"
                        'D' -> "git-touch"
                        'C' -> "reminders"
                        'B' -> "rendering"
                        'A' -> "migration"
                        'z' -> "signature"
                        'y' -> "Cloudflare"
                        'x' -> "complete"
                        'w' -> "official"
                        'v' -> "favorites"
                        'u' -> "Obtainium"
                        't' -> "metadata"
                        's' -> "requests"
                        'r' -> "refactor"
                        'q' -> "separate"
                        'p' -> "existing"
                        'o' -> "previous"
                        'n' -> "duplicate"
                        'm' -> "clipboard"
                        'l' -> "d4rken-org"
                        'k' -> "Portuguese"
                        'j' -> "Simplified"
                        'i' -> "Implemented"
                        'h' -> "edge-to-edge"
                        'g' -> "development"
                        'f' -> "lightweight"
                        'e' -> "simonoppowa"
                        'd' -> "Architecture"
                        'c' -> "contributors"
                        'b' -> "transitions"
                        'a' -> "vitorpamplona"
                        '9' -> "t.google.com"
                        '8' -> "functionality"
                        '7' -> "Automatically"
                        '6' -> "Accessibility"
                        '5' -> "Rocket.Chat.React"
                        '4' -> "vcollective.com"
                        '3' -> "pegasus-frontend"
                        '2' -> "recommendations"
                        '1' -> "CodeWorksCreativeHub"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim19Text(value: String): String {
            // Single-pass expansion (v10.168.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '†' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "Desktop"
                        'L' -> "address"
                        'K' -> "System"
                        'J' -> "improve"
                        'I' -> "WebDAV"
                        'H' -> "action"
                        'G' -> "faster"
                        'F' -> "manage"
                        'E' -> "Weblate"
                        'D' -> "Spotify"
                        'C' -> "summary"
                        'B' -> "themes"
                        'A' -> "Remove"
                        'z' -> "startup"
                        'y' -> "camera"
                        'x' -> "in-app"
                        'w' -> "reading"
                        'v' -> "always"
                        'u' -> "memory"
                        't' -> "toggle"
                        's' -> "volume"
                        'r' -> "Native"
                        'q' -> "x86_64"
                        'p' -> "checks"
                        'o' -> "modern"
                        'n' -> "current"
                        'm' -> "Player"
                        'l' -> "switch"
                        'k' -> "signed"
                        'j' -> "module"
                        'i' -> "bottom"
                        'h' -> "remote"
                        'g' -> "filter"
                        'f' -> "plugin"
                        'e' -> "stream"
                        'd' -> "choose"
                        'c' -> "picker"
                        'b' -> "Thanks"
                        'a' -> "during"
                        '9' -> "better"
                        '8' -> "iPhone"
                        '7' -> "images"
                        '6' -> "editor"
                        '5' -> "folder"
                        '4' -> "F-Droid"
                        '3' -> "SHA-256"
                        '2' -> "armeabi-v7a"
                        '1' -> "arm64-v8a"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim18Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 39 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'º' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'D' -> "running"
                        'C' -> "restore"
                        'B' -> "photos"
                        'A' -> "package"
                        'z' -> "missing"
                        'y' -> "Missing"
                        'x' -> "Manager"
                        'w' -> "Jetpack"
                        'v' -> "Install"
                        'u' -> "General"
                        't' -> "without"
                        's' -> "website"
                        'r' -> "upstream"
                        'q' -> "shortcut"
                        'p' -> "password"
                        'o' -> "material"
                        'n' -> "something"
                        'm' -> "expressive"
                        'l' -> "WireGuard"
                        'k' -> "BlueWallet"
                        'j' -> "rmyndharis"
                        'i' -> "Redesigned"
                        'h' -> "companion"
                        'g' -> "anilbeesetti"
                        'f' -> "Translation"
                        'e' -> "categories"
                        'd' -> "animations"
                        'c' -> "florisboard"
                        'b' -> "dependabot"
                        'a' -> "architecture"
                        '9' -> "Pool-Of-Tears"
                        '8' -> "bluesky-social"
                        '7' -> "yuga-hashimoto"
                        '6' -> "kp-iva-nedeleva"
                        '5' -> "OpenNutriTracker"
                        '4' -> "LightNovelReader"
                        '3' -> "expressive-cutout"
                        '2' -> "airplanes-live-app"
                        '1' -> "shiosyakeyakini-info"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim17Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == 'ª' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "notes"
                        'L' -> "issue"
                        'K' -> "built"
                        'J' -> "while"
                        'I' -> "their"
                        'H' -> "where"
                        'G' -> "shows"
                        'F' -> "macOS"
                        'E' -> "engine"
                        'D' -> "dialog"
                        'C' -> "export"
                        'B' -> "import"
                        'A' -> "status"
                        'z' -> "access"
                        'y' -> "simple"
                        'x' -> "layout"
                        'w' -> "center"
                        'v' -> "stable"
                        'u' -> "reader"
                        't' -> "Search"
                        's' -> "search"
                        'r' -> "project"
                        'q' -> "Connect"
                        'p' -> "connect"
                        'o' -> "sharing"
                        'n' -> "working"
                        'm' -> "selected"
                        'l' -> "personal"
                        'k' -> "internet"
                        'j' -> "provider"
                        'i' -> "improved"
                        'h' -> "Markdown"
                        'g' -> "following"
                        'f' -> "Nextcloud"
                        'e' -> "switching"
                        'd' -> "shortcuts"
                        'c' -> "community"
                        'b' -> "onboarding"
                        'a' -> "redesigned"
                        '9' -> "repository"
                        '8' -> "recognition"
                        '7' -> "self-hosted"
                        '6' -> "information"
                        '5' -> "experimental"
                        '4' -> "configuration"
                        '3' -> "accessibility"
                        '2' -> "implementation"
                        '1' -> "Universal-Patch-Manager"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim16Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 48 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¢' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'M' -> "which"
                        'L' -> "chore"
                        'K' -> "across"
                        'J' -> "change"
                        'I' -> "notes"
                        'H' -> "Fixes"
                        'G' -> "their"
                        'F' -> "issue"
                        'E' -> "built"
                        'D' -> "while"
                        'C' -> "local"
                        'B' -> "lyrics"
                        'A' -> "latest"
                        'z' -> "native"
                        'y' -> "Kotlin"
                        'x' -> "github"
                        'w' -> "Private"
                        'v' -> "private"
                        'u' -> "profile"
                        't' -> "windows"
                        's' -> "content"
                        'r' -> "loading"
                        'q' -> "Chinese"
                        'p' -> "Settings"
                        'o' -> "Flutter"
                        'n' -> "Version"
                        'm' -> "preview"
                        'l' -> "message"
                        'k' -> "providers"
                        'j' -> "scrolling"
                        'i' -> "streaming"
                        'h' -> "libraries"
                        'g' -> "wallpaper"
                        'f' -> "assistant"
                        'e' -> "CHANGELOG"
                        'd' -> "changelog"
                        'c' -> "extension"
                        'b' -> "database"
                        'a' -> "KernelSU"
                        '9' -> "location"
                        '8' -> "detection"
                        '7' -> "messages"
                        '6' -> "integration"
                        '5' -> "compatible"
                        '4' -> "reliability"
                        '3' -> "Enhancements"
                        '2' -> "verification"
                        '1' -> "configurable"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim15Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 32 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '€' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'w' -> "storage"
                        'v' -> "device"
                        'u' -> "devices"
                        't' -> "install"
                        's' -> "download"
                        'r' -> "feature"
                        'q' -> "features"
                        'p' -> "release"
                        'o' -> "update"
                        'n' -> "updates"
                        'm' -> "version"
                        'l' -> "support"
                        'k' -> "before"
                        'j' -> "thanks"
                        'i' -> "service"
                        'h' -> "Expressive"
                        'g' -> "widget"
                        'f' -> "widgets"
                        'e' -> "universal"
                        'd' -> "privacy"
                        'c' -> "Bluetooth"
                        'b' -> "session"
                        'a' -> "history"
                        '9' -> "English"
                        '8' -> "tracker"
                        '7' -> "launcher"
                        '6' -> "handling"
                        '5' -> "Shizuku"
                        '4' -> "multiple"
                        '3' -> "Compose"
                        '2' -> "setting"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim14Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 32 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '£' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'w' -> "browser"
                        'v' -> "control"
                        'u' -> "through"
                        't' -> "platform"
                        's' -> "progress"
                        'r' -> "directly"
                        'q' -> "Telegram"
                        'p' -> "security"
                        'o' -> "keyboard"
                        'n' -> "controls"
                        'm' -> "tracking"
                        'l' -> "between"
                        'k' -> "interface"
                        'j' -> "including"
                        'i' -> "automatic"
                        'h' -> "stability"
                        'g' -> "encrypted"
                        'f' -> "certificate"
                        'e' -> "experience"
                        'd' -> "management"
                        'c' -> "selection"
                        'b' -> "contribution"
                        'a' -> "Highlights"
                        '9' -> "permission"
                        '8' -> "connection"
                        '7' -> "performance"
                        '6' -> "application"
                        '5' -> "Translations"
                        '4' -> "Contributors"
                        '3' -> "compatibility"
                        '2' -> "dependencies"
                        '1' -> "automatically"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim13Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 32 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¥' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'w' -> "list"
                        'v' -> "open"
                        'u' -> "back"
                        't' -> "play"
                        's' -> "version"
                        'r' -> "music"
                        'q' -> "Linux"
                        'p' -> "every"
                        'o' -> "desktop"
                        'n' -> "screen"
                        'm' -> "Offline"
                        'l' -> "YouTube"
                        'k' -> "library"
                        'j' -> "mobile"
                        'i' -> "network"
                        'h' -> "details"
                        'g' -> "instead"
                        'f' -> "actions"
                        'e' -> "first"
                        'd' -> "other"
                        'c' -> "custom"
                        'b' -> "build"
                        'a' -> "device"
                        '9' -> "account"
                        '8' -> "release"
                        '7' -> "option"
                        '6' -> "install"
                        '5' -> "language"
                        '4' -> "navigation"
                        '3' -> "background"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim12Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 32 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¤' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'w' -> "media"
                        'v' -> "video"
                        'u' -> "audio"
                        't' -> "using"
                        's' -> "phone"
                        'r' -> "after"
                        'q' -> "This"
                        'p' -> "Fixed"
                        'o' -> "Added"
                        'n' -> "source"
                        'm' -> "longer"
                        'l' -> "button"
                        'k' -> "default"
                        'j' -> "Music"
                        'i' -> "Release"
                        'h' -> "android"
                        'g' -> "system"
                        'f' -> "commit"
                        'e' -> "Google"
                        'd' -> "server"
                        'c' -> "issues"
                        'b' -> "Updated"
                        'a' -> "Support"
                        '9' -> "Download"
                        '8' -> "releases"
                        '7' -> "playback"
                        '6' -> "Material"
                        '5' -> "offline"
                        '4' -> "Windows"
                        '3' -> "Android"
                        '2' -> "translation"
                        '1' -> "improvements"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim11Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 32 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '¶' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'w' -> "client"
                        'v' -> "manager"
                        'u' -> " apps"
                        't' -> " files"
                        's' -> "available"
                        'r' -> "Feature"
                        'q' -> "Features"
                        'p' -> " search"
                        'o' -> " version"
                        'n' -> " without"
                        'm' -> " crash"
                        'l' -> " Settings"
                        'k' -> "feature"
                        'j' -> "features"
                        'i' -> " release"
                        'h' -> "changes"
                        'g' -> " changes"
                        'f' -> " fixes"
                        'e' -> " phone"
                        'd' -> " player"
                        'c' -> " settings"
                        'b' -> " device"
                        'a' -> "Fixed "
                        '9' -> " that "
                        '8' -> " when "
                        '7' -> " screen"
                        '6' -> "download"
                        '5' -> " download"
                        '4' -> " update"
                        '3' -> "Added "
                        '2' -> " your "
                        '1' -> " support"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim10Text(value: String): String {
            // Single-pass expansion (v10.170.0):
            // one scan instead of 20 replace
            // passes; output identical (no plain
            // phrase contains the token prefix).
            val out = StringBuilder(value.length + 64)
            var i = 0
            while (i < value.length) {
                val c = value[i]
                if (c == '§' && i + 1 < value.length) {
                    val plain = when (value[i + 1]) {
                        'k' -> "GitHub"
                        'j' -> " from "
                        'i' -> "Change"
                        'h' -> "Improve"
                        'g' -> "Update "
                        'f' -> " version "
                        'e' -> " release "
                        'd' -> "Full Changelog"
                        'c' -> "Bug Fixes"
                        'b' -> "New Features"
                        'a' -> "What's new"
                        '9' -> "What's New"
                        '8' -> " for "
                        '7' -> " with "
                        '6' -> " the "
                        '5' -> " and "
                        '4' -> "Android "
                        '3' -> " Android "
                        '2' -> " by @"
                        '1' -> " in ~/g/"
                        else -> null
                    }
                    if (plain != null) {
                        out.append(plain)
                        i += 2
                        continue
                    }
                }
                out.append(c)
                i++
            }
            return out.toString()
        }
        fun expandSlim9Text(value: String): String =
            value.replace("~m~", "/compare/")
                .replace("~p~", "/pull/")
                .replace("~c~", "**Full Changelog**: ")
                .replace("~w~", "## What's Changed\n")
                .replace("~/h/", "https://")
                .replace("~/p/", "https://f-droid.org/packages/")
                .replace("~/f/", "https://f-droid.org/repo/")
                .replace("~/r/", "https://raw.githubusercontent.com/")
                .replace("~/g/", "https://github.com/")
        fun expandBundledText(value: String): String {
            var out = value
            if (slim136 && out.indexOf('Ć') >= 0) out = expandSlim136Text(out)
            if (slim135 && out.indexOf('ą') >= 0) out = expandSlim135Text(out)
            if (slim134 && out.indexOf('Ą') >= 0) out = expandSlim134Text(out)
            if (slim133 && out.indexOf('ă') >= 0) out = expandSlim133Text(out)
            if (slim132 && out.indexOf('⋄') >= 0) out = expandSlim132Text(out)
            if (slim131 && out.indexOf('‱') >= 0) out = expandSlim131Text(out)
            if (slim130 && out.indexOf('↚') >= 0) out = expandSlim130Text(out)
            if (slim129 && out.indexOf('Ă') >= 0) out = expandSlim129Text(out)
            if (slim128 && out.indexOf('ā') >= 0) out = expandSlim128Text(out)
            if (slim127 && out.indexOf('Ā') >= 0) out = expandSlim127Text(out)
            if (slim126 && out.indexOf('ÿ') >= 0) out = expandSlim126Text(out)
            if (slim125 && out.indexOf('Ý') >= 0) out = expandSlim125Text(out)
            if (slim124 && out.indexOf('Ü') >= 0) out = expandSlim124Text(out)
            if (slim123 && out.indexOf('Û') >= 0) out = expandSlim123Text(out)
            if (slim122 && out.indexOf('Ú') >= 0) out = expandSlim122Text(out)
            if (slim121 && out.indexOf('Ù') >= 0) out = expandSlim121Text(out)
            if (slim120 && out.indexOf('Ø') >= 0) out = expandSlim120Text(out)
            if (slim119 && out.indexOf('Õ') >= 0) out = expandSlim119Text(out)
            if (slim118 && out.indexOf('Ó') >= 0) out = expandSlim118Text(out)
            if (slim117 && out.indexOf('Ò') >= 0) out = expandSlim117Text(out)
            if (slim116 && out.indexOf('Ñ') >= 0) out = expandSlim116Text(out)
            if (slim115 && out.indexOf('Ï') >= 0) out = expandSlim115Text(out)
            if (slim114 && out.indexOf('Î') >= 0) out = expandSlim114Text(out)
            if (slim113 && out.indexOf('Í') >= 0) out = expandSlim113Text(out)
            if (slim112 && out.indexOf('Ì') >= 0) out = expandSlim112Text(out)
            if (slim111 && out.indexOf('Ë') >= 0) out = expandSlim111Text(out)
            if (slim110 && out.indexOf('Ê') >= 0) out = expandSlim110Text(out)
            if (slim109 && out.indexOf('É') >= 0) out = expandSlim109Text(out)
            if (slim108 && out.indexOf('È') >= 0) out = expandSlim108Text(out)
            if (slim107 && out.indexOf('Æ') >= 0) out = expandSlim107Text(out)
            if (slim106 && out.indexOf('Å') >= 0) out = expandSlim106Text(out)
            if (slim105 && out.indexOf('Ä') >= 0) out = expandSlim105Text(out)
            if (slim104 && out.indexOf('Ã') >= 0) out = expandSlim104Text(out)
            if (slim103 && out.indexOf('Â') >= 0) out = expandSlim103Text(out)
            if (slim102 && out.indexOf('Á') >= 0) out = expandSlim102Text(out)
            if (slim101 && out.indexOf('À') >= 0) out = expandSlim101Text(out)
            if (slim100 && out.indexOf('¾') >= 0) out = expandSlim100Text(out)
            if (slim99 && out.indexOf('½') >= 0) out = expandSlim99Text(out)
            if (slim98 && out.indexOf('¼') >= 0) out = expandSlim98Text(out)
            if (slim97 && out.indexOf('¸') >= 0) out = expandSlim97Text(out)
            if (slim96 && out.indexOf('µ') >= 0) out = expandSlim96Text(out)
            if (slim95 && out.indexOf('²') >= 0) out = expandSlim95Text(out)
            if (slim94 && out.indexOf('¯') >= 0) out = expandSlim94Text(out)
            if (slim93 && out.indexOf('¬') >= 0) out = expandSlim93Text(out)
            if (slim92 && out.indexOf('©') >= 0) out = expandSlim92Text(out)
            if (slim91 && out.indexOf('¨') >= 0) out = expandSlim91Text(out)
            if (slim90 && out.indexOf('¦') >= 0) out = expandSlim90Text(out)
            if (slim89 && out.indexOf('⋆') >= 0) out = expandSlim89Text(out)
            if (slim88 && out.indexOf('⋅') >= 0) out = expandSlim88Text(out)
            if (slim87 && out.indexOf('⋃') >= 0) out = expandSlim87Text(out)
            if (slim86 && out.indexOf('⋂') >= 0) out = expandSlim86Text(out)
            if (slim85 && out.indexOf('⋁') >= 0) out = expandSlim85Text(out)
            if (slim84 && out.indexOf('⋀') >= 0) out = expandSlim84Text(out)
            if (slim83 && out.indexOf('⊥') >= 0) out = expandSlim83Text(out)
            if (slim82 && out.indexOf('⊙') >= 0) out = expandSlim82Text(out)
            if (slim81 && out.indexOf('⊗') >= 0) out = expandSlim81Text(out)
            if (slim80 && out.indexOf('⊕') >= 0) out = expandSlim80Text(out)
            if (slim79 && out.indexOf('⊇') >= 0) out = expandSlim79Text(out)
            if (slim78 && out.indexOf('⊆') >= 0) out = expandSlim78Text(out)
            if (slim77 && out.indexOf('⊃') >= 0) out = expandSlim77Text(out)
            if (slim76 && out.indexOf('⊂') >= 0) out = expandSlim76Text(out)
            if (slim75 && out.indexOf('≫') >= 0) out = expandSlim75Text(out)
            if (slim74 && out.indexOf('≪') >= 0) out = expandSlim74Text(out)
            if (slim73 && out.indexOf('≡') >= 0) out = expandSlim73Text(out)
            if (slim72 && out.indexOf('≅') >= 0) out = expandSlim72Text(out)
            if (slim71 && out.indexOf('≃') >= 0) out = expandSlim71Text(out)
            if (slim70 && out.indexOf('≈') >= 0) out = expandSlim70Text(out)
            if (slim69 && out.indexOf('∼') >= 0) out = expandSlim69Text(out)
            if (slim68 && out.indexOf('∵') >= 0) out = expandSlim68Text(out)
            if (slim67 && out.indexOf('∴') >= 0) out = expandSlim67Text(out)
            if (slim66 && out.indexOf('∫') >= 0) out = expandSlim66Text(out)
            if (slim65 && out.indexOf('∪') >= 0) out = expandSlim65Text(out)
            if (slim64 && out.indexOf('∩') >= 0) out = expandSlim64Text(out)
            if (slim63 && out.indexOf('∨') >= 0) out = expandSlim63Text(out)
            if (slim62 && out.indexOf('∧') >= 0) out = expandSlim62Text(out)
            if (slim61 && out.indexOf('∥') >= 0) out = expandSlim61Text(out)
            if (slim60 && out.indexOf('∠') >= 0) out = expandSlim60Text(out)
            if (slim59 && out.indexOf('∝') >= 0) out = expandSlim59Text(out)
            if (slim58 && out.indexOf('∙') >= 0) out = expandSlim58Text(out)
            if (slim57 && out.indexOf('∘') >= 0) out = expandSlim57Text(out)
            if (slim56 && out.indexOf('∑') >= 0) out = expandSlim56Text(out)
            if (slim55 && out.indexOf('∏') >= 0) out = expandSlim55Text(out)
            if (slim54 && out.indexOf('∈') >= 0) out = expandSlim54Text(out)
            if (slim53 && out.indexOf('∇') >= 0) out = expandSlim53Text(out)
            if (slim52 && out.indexOf('∅') >= 0) out = expandSlim52Text(out)
            if (slim51 && out.indexOf('∃') >= 0) out = expandSlim51Text(out)
            if (slim50 && out.indexOf('∀') >= 0) out = expandSlim50Text(out)
            if (slim49 && out.indexOf('↑') >= 0) out = expandSlim49Text(out)
            if (slim48 && out.indexOf('≠') >= 0) out = expandSlim48Text(out)
            if (slim47 && out.indexOf('∞') >= 0) out = expandSlim47Text(out)
            if (slim46 && out.indexOf('√') >= 0) out = expandSlim46Text(out)
            if (slim45 && out.indexOf('π') >= 0) out = expandSlim45Text(out)
            if (slim44 && out.indexOf('Ω') >= 0) out = expandSlim44Text(out)
            if (slim43 && out.indexOf('λ') >= 0) out = expandSlim43Text(out)
            if (slim42 && out.indexOf('ʒ') >= 0) out = expandSlim42Text(out)
            if (slim41 && out.indexOf('ʃ') >= 0) out = expandSlim41Text(out)
            if (slim40 && out.indexOf('ƒ') >= 0) out = expandSlim40Text(out)
            if (slim39 && out.indexOf('ɛ') >= 0) out = expandSlim39Text(out)
            if (slim38 && out.indexOf('Ɛ') >= 0) out = expandSlim38Text(out)
            if (slim37 && out.indexOf('ɔ') >= 0) out = expandSlim37Text(out)
            if (slim36 && out.indexOf('Ɔ') >= 0) out = expandSlim36Text(out)
            if (slim35 && out.indexOf('ŋ') >= 0) out = expandSlim35Text(out)
            if (slim34 && out.indexOf('Ŋ') >= 0) out = expandSlim34Text(out)
            if (slim33 && out.indexOf('ħ') >= 0) out = expandSlim33Text(out)
            if (slim32 && out.indexOf('Ħ') >= 0) out = expandSlim32Text(out)
            if (slim31 && out.indexOf('þ') >= 0) out = expandSlim31Text(out)
            if (slim30 && out.indexOf('Þ') >= 0) out = expandSlim30Text(out)
            if (slim29 && out.indexOf('ð') >= 0) out = expandSlim29Text(out)
            if (slim28 && out.indexOf('Ð') >= 0) out = expandSlim28Text(out)
            if (slim27 && out.indexOf('œ') >= 0) out = expandSlim27Text(out)
            if (slim26 && out.indexOf('æ') >= 0) out = expandSlim26Text(out)
            if (slim25 && out.indexOf('ø') >= 0) out = expandSlim25Text(out)
            if (slim24 && out.indexOf('ß') >= 0) out = expandSlim24Text(out)
            if (slim23 && out.indexOf('¡') >= 0) out = expandSlim23Text(out)
            if (slim22 && out.indexOf('÷') >= 0) out = expandSlim22Text(out)
            if (slim21 && out.indexOf('‰') >= 0) out = expandSlim21Text(out)
            if (slim20 && out.indexOf('‡') >= 0) out = expandSlim20Text(out)
            if (slim19 && out.indexOf('†') >= 0) out = expandSlim19Text(out)
            if (slim18 && out.indexOf('º') >= 0) out = expandSlim18Text(out)
            if (slim17 && out.indexOf('ª') >= 0) out = expandSlim17Text(out)
            if (slim16 && out.indexOf('¢') >= 0) out = expandSlim16Text(out)
            if (slim15 && out.indexOf('€') >= 0) out = expandSlim15Text(out)
            if (slim14 && out.indexOf('£') >= 0) out = expandSlim14Text(out)
            if (slim13 && out.indexOf('¥') >= 0) out = expandSlim13Text(out)
            if (slim12 && out.indexOf('¤') >= 0) out = expandSlim12Text(out)
            if (slim11 && out.indexOf('¶') >= 0) out = expandSlim11Text(out)
            if (slim10 && out.indexOf('§') >= 0) out = expandSlim10Text(out)
            if (slim9 && out.indexOf('~') >= 0) out = expandSlim9Text(out)
            return out
        }
        val seenIds = hashSetEntry<String>(scanCount * 2)
        for (i in 0 until scanCount) {
            // One bad/duplicate entry must never poison the
            // whole catalog or crash Lazy lists with duplicate
            // keys (v2.7.0 crash fix): skip non-objects, blank
            // ids and duplicate ids.
            val a = arr.optJSONObjectEntry(i) ?: continue
            // Slim (v10.251.0): structural round 5.
            // The bundled fallback folds four small
            // integer fields (st/f/vc/l) into
            // q by mixed radix and stores q as a
            // base62 string, gated on the top-level
            // struct5 marker; restore the exact
            // round-4 shape here, before structural
            // round 4, text expansion and every
            // cap/host check below. Packed apps are
            // told apart by q being a string; no
            // marker, no unpack: online and older
            // shapes read exactly as before.
            if (struct5) {
                val qV5 = a.opt("q")
                if (qV5 is String && qV5.isNotEmpty()) {
                    var v5 = java.math.BigInteger.ZERO
                    var ok5 = true
                    for (ch in qV5) {
                        val d5 = when (ch) {
                            in '0'..'9' -> ch - '0'
                            in 'a'..'z' -> ch - 'a' + 10
                            in 'A'..'Z' -> ch - 'A' + 36
                            else -> -1
                        }
                        if (d5 < 0) {
                            ok5 = false
                            break
                        }
                        v5 = v5.multiply(
                            java.math.BigInteger.valueOf(62)
                        ).add(
                            java.math.BigInteger.valueOf(
                                d5.toLong()))
                    }
                    if (ok5) {
                        fun div5(radix: Long): Int {
                            val r5 = v5.mod(
                                java.math.BigInteger
                                    .valueOf(radix))
                            v5 = v5.divide(
                                java.math.BigInteger
                                    .valueOf(radix))
                            return r5.toInt()
                        }
                        val lc5 = div5(2501)
                        val vcc5 = div5(900001)
                        val fc5 = div5(24001)
                        val stc5 = div5(140001)
                        a.put("q", -v5.toLong() - 1)
                        if (stc5 > 0) a.put("st", stc5 - 1)
                        if (fc5 > 0) a.put("f", fc5 - 1)
                        if (vcc5 > 0) a.put("vc", vcc5 - 1)
                        if (lc5 > 0) a.put("l", lc5 - 2501)
                    }
                }
                val akV5 = a.opt("ak")
                if (akV5 is String && akV5.isNotEmpty()) {
                    val arr5 = org.json.JSONArray()
                    for (part5 in akV5.split("|")) {
                        if (part5.startsWith("#")) {
                            arr5.put(
                                part5.substring(1).toLong())
                        } else {
                            arr5.put(part5)
                        }
                    }
                    a.put("ak", arr5)
                }
            }
            // Slim (v10.229.0): structural round 4.
            // The bundled fallback packs ten small
            // coded fields (id/su/iu/a/ss/vn/o/sl/
            // dp/fe) into q by mixed radix on top
            // of round 3's quality/category pack,
            // gated on the top-level struct4
            // marker; restore the exact earlier
            // shape here, before structural round
            // 3, text expansion and every cap/host
            // check below. No marker, no unpack:
            // online and older shapes read exactly
            // as before.
            if (struct4) {
                val qV4 = a.opt("q")
                if (qV4 is Number && qV4.toLong() < 0 &&
                    !a.has("c")
                ) {
                    val v4 = -qV4.toLong() - 1
                    val v0 = v4 / 17472000L
                    var packed = v4 % 17472000L
                    a.put("q", (v0 / 8).toInt())
                    a.put("c", (v0 % 8).toInt())
                    val idc = (packed % 5).toInt()
                    packed /= 5
                    val suc = (packed % 4).toInt()
                    packed /= 4
                    val iuc = (packed % 20).toInt()
                    packed /= 20
                    val ac = (packed % 65).toInt()
                    packed /= 65
                    val ssc = (packed % 14).toInt()
                    packed /= 14
                    val vnc = (packed % 3).toInt()
                    val flags = (packed / 3).toInt()
                    if (idc > 0) a.put("id", idc - 1)
                    if (suc == 1) a.put("su", 1)
                    if (suc == 2) a.put("su", 2)
                    if (suc == 3) a.put("su", "@")
                    if (iuc > 0) a.put("iu", iuc - 1)
                    if (ac > 0) a.put("a", ac - 1)
                    if (ssc > 0) a.put("ss", ssc - 7)
                    if (vnc > 0) a.put("vn", vnc)
                    if (flags and 1 != 0) a.put("o", 0)
                    if (flags and 2 != 0) a.put("sl", true)
                    if (flags and 4 != 0) a.put("dp", 1)
                    if (flags and 8 != 0) a.put("fe", true)
                }
            }
            // Slim (v10.205.0): structural round 3.
            // The bundled fallback stores permission
            // lists as a varint string, sizes and
            // versionCode as base62, id from the app
            // name slug, package prefixes as codes,
            // and category/license-name indexes
            // packed into quality/license; restore
            // the exact earlier shape here, before
            // text expansion and every cap/host
            // check below. Online and older shapes
            // do not match these forms and read
            // exactly as before.
            run {
                fun b62Long(s: String): Long? {
                    if (s.length !in 3..6) return null
                    var n = 0L
                    for (ch in s) {
                        val d = when (ch) {
                            in '0'..'9' -> ch - '0'
                            in 'a'..'z' -> ch - 'a' + 10
                            in 'A'..'Z' -> ch - 'A' + 36
                            else -> return null
                        }
                        n = n * 62 + d
                    }
                    return n
                }
                val qV = a.opt("q")
                if (qV is Number && qV.toInt() < 0 &&
                    !a.has("c")
                ) {
                    val v = -qV.toInt() - 1
                    a.put("q", v / 8)
                    a.put("c", v % 8)
                }
                val lV = a.opt("l")
                if (lV is Number && lV.toInt() < 0 &&
                    !a.has("ln")
                ) {
                    val v = -lV.toInt() - 1
                    a.put("l", v / 64)
                    a.put("ln", v % 64)
                }
                for (key in listOf("p", "packageName")) {
                    val v = a.opt(key)
                    if (v is String && v.length > 2 &&
                        v[0] == '!'
                    ) {
                        val prefix = when (v.substring(0, 2)) {
                            "!g" -> "io.github."
                            "!c" -> "com.github."
                            "!1" -> "com."
                            "!2" -> "org."
                            "!3" -> "io."
                            "!4" -> "app."
                            "!5" -> "dev."
                            "!6" -> "de."
                            "!7" -> "net."
                            "!8" -> "me."
                            else -> null
                        }
                        if (prefix != null) {
                            a.put(key, prefix + v.substring(2))
                        }
                    }
                }
                val idV3 = a.opt("id")
                if (idV3 is Number &&
                    (idV3.toInt() == 2 || idV3.toInt() == 3)
                ) {
                    val nm = a.optString("n")
                        .ifEmpty { a.optString("name") }
                    val slug = buildString {
                        var dash = true
                        for (ch in nm.lowercase()) {
                            if (ch in 'a'..'z' ||
                                ch in '0'..'9'
                            ) {
                                append(ch)
                                dash = false
                            } else if (!dash) {
                                append('-')
                                dash = true
                            }
                        }
                    }.trim('-')
                    if (slug.isNotEmpty()) {
                        a.put(
                            "id",
                            if (idV3.toInt() == 2) {
                                slug
                            } else {
                                "~" + slug
                            }
                        )
                    }
                }
                for (key in listOf("vc", "versionCode")) {
                    val v = a.opt(key)
                    if (v is String) {
                        val n = b62Long(v)
                        if (n != null) a.put(key, n)
                    }
                }
                val apkArr3 = a.optJSONArray("ak")
                    ?: a.optJSONArray("apk")
                if (apkArr3 != null && apkArr3.length() > 0) {
                    val slot =
                        if (apkArr3.length() == 1) 0 else 1
                    val v = apkArr3.opt(slot)
                    if (v is String) {
                        val n = b62Long(v)
                        if (n != null) apkArr3.put(slot, n)
                    }
                }
                val histArr3 = a.optJSONArray("h")
                    ?: a.optJSONArray("history")
                if (histArr3 != null) {
                    for (j in 0 until histArr3.length()) {
                        val bare = histArr3.opt(j)
                        if (bare is String) {
                            val n = b62Long(bare)
                            if (n != null) histArr3.put(j, n)
                            continue
                        }
                        val entry = histArr3.optJSONArray(j)
                            ?: continue
                        if (entry.length() >= 3) {
                            val second = entry.opt(1)
                            val last = entry.opt(
                                entry.length() - 1
                            )
                            if (last is String &&
                                (entry.length() == 4 ||
                                    second ==
                                    org.json.JSONObject.NULL ||
                                    second is Number)
                            ) {
                                val n = b62Long(last)
                                if (n != null) {
                                    entry.put(
                                        entry.length() - 1, n
                                    )
                                }
                            }
                        }
                    }
                }
                for (key in listOf("pm", "permissions")) {
                    val v = a.opt(key)
                    if (v is String && v.startsWith('!') &&
                        v.length > 1
                    ) {
                        val alphabet =
                            "0123456789" +
                                "abcdefghijklmnopqrstuvwxyz" +
                                "ABCDEFGHIJKLMNOPQRSTUVWXYZ-_"
                        val arr3 = org.json.JSONArray()
                        var j = 1
                        var ok = true
                        while (j < v.length) {
                            val c0 = alphabet.indexOf(v[j])
                            if (c0 < 0) {
                                ok = false
                                break
                            }
                            if (c0 < 63) {
                                arr3.put(c0 - 1)
                                j += 1
                            } else if (j + 2 < v.length) {
                                val c1 =
                                    alphabet.indexOf(v[j + 1])
                                val c2 =
                                    alphabet.indexOf(v[j + 2])
                                if (c1 < 0 || c2 < 0) {
                                    ok = false
                                    break
                                }
                                arr3.put(63 + c1 * 64 + c2 - 1)
                                j += 3
                            } else {
                                ok = false
                                break
                            }
                        }
                        if (ok) a.put(key, arr3)
                    }
                }
            }
            // Slim (v10.202.0): structural round 2.
            // The bundled fallback stores derivable
            // values short (flat github source, id
            // from repo slug, apk tag/name version,
            // digest prefix, versionName marker,
            // base36 timestamps, compact screenshot
            // list, health-flag and download-policy
            // codes); restore the exact earlier
            // shape here, before text expansion and
            // every cap/host check below. Online and
            // older shapes do not match these forms
            // and read exactly as before.
            run {
                for (key in listOf("so", "source")) {
                    val v = a.opt(key)
                    if (v is String && v.contains('/')) {
                        a.put(
                            key,
                            org.json.JSONArray()
                                .put("github").put(v)
                        )
                    }
                }
                val idV = a.opt("id")
                if (idV is Number &&
                    (idV.toInt() == 0 || idV.toInt() == 1)
                ) {
                    val srcArr = a.optJSONArray("so")
                        ?: a.optJSONArray("source")
                    val srcObj = a.optJSONObject("so")
                        ?: a.optJSONObject("source")
                    val repo = when {
                        srcArr != null &&
                            srcArr.length() > 1 ->
                            srcArr.optString(1)
                        srcObj != null ->
                            srcObj.optString("repo")
                        else -> ""
                    }
                    val slug = repo.substringAfterLast('/')
                        .lowercase()
                    if (slug.isNotEmpty()) {
                        a.put(
                            "id",
                            if (idV.toInt() == 0) {
                                slug
                            } else {
                                "~" + slug
                            }
                        )
                    }
                }
                val ver = a.optString("v")
                    .ifEmpty { a.optString("version") }
                val apkArr2 = a.optJSONArray("ak")
                    ?: a.optJSONArray("apk")
                if (apkArr2 != null) {
                    if (apkArr2.length() > 1) {
                        val nm = apkArr2.opt(0)
                        if (nm is String &&
                            nm.contains('~') &&
                            ver.isNotEmpty()
                        ) {
                            apkArr2.put(
                                0, nm.replace("~", ver)
                            )
                        }
                    }
                    if (apkArr2.length() > 2) {
                        val tg = apkArr2.opt(2)
                        if (tg is Number &&
                            tg.toInt() == 0 &&
                            ver.isNotEmpty()
                        ) {
                            apkArr2.put(2, "@v" + ver)
                        }
                    }
                    if (apkArr2.length() > 3) {
                        val dg = apkArr2.opt(3)
                        if (dg is String &&
                            dg.length == 44 &&
                            dg.endsWith('=') &&
                            dg.all {
                                it in 'A'..'Z' ||
                                    it in 'a'..'z' ||
                                    it in '0'..'9' ||
                                    it == '+' || it == '/' ||
                                    it == '='
                            }
                        ) {
                            apkArr2.put(3, "sha256:" + dg)
                        }
                    }
                }
                for (key in listOf("vn", "versionName")) {
                    val v = a.opt(key)
                    if (v is Number && v.toInt() == 2) {
                        val nm = a.optString("n")
                            .ifEmpty { a.optString("name") }
                        if (nm.isNotEmpty() &&
                            ver.isNotEmpty()
                        ) {
                            a.put(key, nm + " v" + ver)
                        }
                    }
                }
                for (key in listOf("pa", "publishedAt")) {
                    val v = a.opt(key)
                    if (v is String && v.length in 5..6 &&
                        v.all {
                            it in '0'..'9' || it in 'a'..'z'
                        }
                    ) {
                        val epoch = v.toLongOrNull(36)
                            ?.plus(1400000000L)
                        if (epoch != null &&
                            epoch in 1400000001L..1899999999L
                        ) {
                            a.put(key, epoch)
                        }
                    }
                }
                val histArr = a.optJSONArray("h")
                    ?: a.optJSONArray("history")
                if (histArr != null) {
                    for (j in 0 until histArr.length()) {
                        val entry = histArr.optJSONArray(j)
                            ?: continue
                        if (entry.length() > 1) {
                            val v = entry.opt(1)
                            if (v is String &&
                                v.length in 5..6 &&
                                v.all {
                                    it in '0'..'9' ||
                                        it in 'a'..'z'
                                }
                            ) {
                                val epoch = v.toLongOrNull(36)
                                    ?.plus(1400000000L)
                                if (epoch != null &&
                                    epoch in
                                    1400000001L..1899999999L
                                ) {
                                    entry.put(1, epoch)
                                }
                            }
                        }
                    }
                }
                for (key in listOf("ss", "screenshots")) {
                    val v = a.opt(key)
                    if (v is String && v.startsWith('§')) {
                        val rest = v.substring(1)
                        val tilde = rest.indexOf('~')
                        if (tilde > 0) {
                            val branch =
                                rest.substring(0, tilde)
                            val tail =
                                rest.substring(tilde + 1)
                            val dot = tail.lastIndexOf('.')
                            val count = if (dot > 0) {
                                tail.substring(0, dot)
                                    .toIntOrNull()
                            } else {
                                null
                            }
                            val ext = if (dot > 0) {
                                tail.substring(dot + 1)
                            } else {
                                ""
                            }
                            if (count != null &&
                                count in 1..30 &&
                                ext.isNotEmpty()
                            ) {
                                var shots = "@/" + branch +
                                    "~/m/"
                                for (k in 1..count) {
                                    shots += "\n" + k +
                                        "." + ext
                                }
                                a.put(key, shots)
                            }
                        }
                    }
                }
                for (key in listOf("hf", "healthFlags")) {
                    val v = a.opt(key)
                    if (v is Number) {
                        val flags = when (v.toInt()) {
                            1 -> listOf(
                                "missing-download-link"
                            )
                            2 -> listOf("dead-icon-link")
                            3 -> listOf(
                                "missing-download-link",
                                "dead-icon-link"
                            )
                            4 -> listOf("dead-source-link")
                            5 -> listOf(
                                "dead-screenshot-link"
                            )
                            6 -> listOf("bad-screenshot")
                            else -> null
                        }
                        if (flags != null) {
                            val arr2 = org.json.JSONArray()
                            for (f in flags) arr2.put(f)
                            a.put(key, arr2)
                        }
                    }
                }
                for (key in listOf("dp", "downloadPolicy")) {
                    val v = a.opt(key)
                    if (v is Number && v.toInt() == 1) {
                        a.put(key, "external")
                    }
                }
            }
            if (slim9 || slim10 || slim11 || slim12 || slim13 || slim14 || slim15 || slim16 || slim17 || slim18 || slim19 || slim20 || slim21 || slim22 || slim23 || slim24 || slim25 || slim26 || slim27 || slim28 || slim29 || slim30 || slim31 || slim32 || slim33 || slim34 || slim35 || slim36 || slim37 || slim38 || slim39 || slim40 || slim41 || slim42 || slim43 || slim44 || slim45 || slim46 || slim47 || slim48 || slim49 || slim50 || slim51 || slim52 || slim53 || slim54 || slim55 || slim56 || slim57 || slim58 || slim59 || slim60 || slim61 || slim62 || slim63 || slim64 || slim65 || slim66 || slim67 || slim68 || slim69 || slim70 || slim71 || slim72 || slim73 || slim74 || slim75 || slim76 || slim77 || slim78 || slim79 || slim80 || slim81 || slim82 || slim83 || slim84 || slim85 || slim86 || slim87 || slim88 || slim89 || slim90 || slim91 || slim92 || slim93 || slim94 || slim95 || slim96 || slim97 || slim98 || slim99 || slim100 || slim101 || slim102 || slim103 || slim104 || slim105 || slim106 || slim107 || slim108 || slim109 || slim110 || slim111 || slim112 || slim113 || slim114 || slim115 || slim116 || slim117 || slim118 || slim119 || slim120 || slim121 || slim122 || slim123 || slim124 || slim125 || slim126 || slim127 || slim128 || slim129 || slim130 || slim131 || slim132 || slim133 || slim134 || slim135 || slim136) {
                val slim9Repo = run {
                    val srcArr = a.optJSONArray("so")
                        ?: a.optJSONArray("source")
                    val srcObj = a.optJSONObject("so")
                        ?: a.optJSONObject("source")
                    when {
                        srcArr != null && srcArr.length() > 1 ->
                            srcArr.optString(1)
                        srcObj != null -> srcObj.optString("repo")
                        else -> ""
                    }
                }
                val slim9RepoOk = slim9Repo.count { it == '/' } == 1 &&
                    !slim9Repo.contains("..") &&
                    slim9Repo.none { it == ' ' || it == '?' || it == '#' }
                if (slim9 && !a.has("a") && !a.has("author") && slim9RepoOk) {
                    a.put("author", slim9Repo.substringBefore('/'))
                }
                for (key in listOf("d", "description", "in", "intro", "rn", "releaseNotes")) {
                    val v = a.opt(key)
                    if (v is String && v.isNotEmpty()) {
                        a.put(key, expandBundledText(v))
                    }
                }
                val slim9Hist = a.optJSONArray("h")
                    ?: a.optJSONArray("history")
                if (slim9Hist != null) {
                    for (j in 0 until slim9Hist.length()) {
                        val entry = slim9Hist.optJSONArray(j)
                            ?: continue
                        for (k in 0 until entry.length()) {
                            val v = entry.opt(k)
                            if (v is String && v.isNotEmpty()) {
                                entry.put(k, expandBundledText(v))
                            }
                        }
                    }
                }
                for (key in listOf("ss", "screenshots")) {
                    val v = a.opt(key)
                    if (v is String && v.isNotEmpty()) {
                        var shots = v.replace(
                            "~/m/",
                            "/fastlane/metadata/android/en-US/images/phoneScreenshots/"
                        )
                        if (shots.startsWith("@/") && slim9RepoOk) {
                            shots = "~/r/$slim9Repo" + "/" +
                                shots.substring(2)
                        }
                        a.put(key, shots)
                    }
                }
            }
            // Slim (v10.109.0): eighth slim. The bundled
            // fallback stores the longest per-app key
            // names short (catalog outgrew the bundled
            // size budget at 3457 apps); restore the
            // long names here, only when the long name
            // is absent, so the online full shape and
            // every older slim shape read as before and
            // all caps/checks below run unchanged.
            if (!a.hasEntry("description") && a.hasEntry("d")) {
                a.putEntry("description", a.removeEntry("d"))
            }
            if (!a.hasEntry("packageName") && a.hasEntry("p")) {
                a.putEntry("packageName", a.removeEntry("p"))
            }
            if (!a.hasEntry("permissions") && a.hasEntry("pm")) {
                a.putEntry("permissions", a.removeEntry("pm"))
            }
            if (!a.hasEntry("screenshots") && a.hasEntry("ss")) {
                a.putEntry("screenshots", a.removeEntry("ss"))
            }
            if (!a.hasEntry("licenseName") && a.hasEntry("ln")) {
                a.putEntry("licenseName", a.removeEntry("ln"))
            }
            if (!a.hasEntry("releaseNotes") && a.hasEntry("rn")) {
                a.putEntry("releaseNotes", a.removeEntry("rn"))
            }
            if (!a.hasEntry("versionName") && a.hasEntry("vn")) {
                a.putEntry("versionName", a.removeEntry("vn"))
            }
            if (!a.hasEntry("category") && a.hasEntry("c")) {
                a.putEntry("category", a.removeEntry("c"))
            }
            if (!a.hasEntry("author") && a.hasEntry("a")) {
                a.putEntry("author", a.removeEntry("a"))
            }
            if (!a.hasEntry("version") && a.hasEntry("v")) {
                a.putEntry("version", a.removeEntry("v"))
            }
            if (!a.hasEntry("history") && a.hasEntry("h")) {
                a.putEntry("history", a.removeEntry("h"))
            }
            if (!a.hasEntry("quality") && a.hasEntry("q")) {
                a.putEntry("quality", a.removeEntry("q"))
            }
            if (!a.hasEntry("name") && a.hasEntry("n")) {
                a.putEntry("name", a.removeEntry("n"))
            }
            if (!a.hasEntry("license") && a.hasEntry("l")) {
                a.putEntry("license", a.removeEntry("l"))
            }
            if (!a.hasEntry("source") && a.hasEntry("so")) {
                a.putEntry("source", a.removeEntry("so"))
            }
            if (!a.hasEntry("intro") && a.hasEntry("in")) {
                a.putEntry("intro", a.removeEntry("in"))
            }
            if (!a.hasEntry("stars") && a.hasEntry("st")) {
                a.putEntry("stars", a.removeEntry("st"))
            }
            if (!a.hasEntry("forks") && a.hasEntry("f")) {
                a.putEntry("forks", a.removeEntry("f"))
            }
            if (!a.hasEntry("origin") && a.hasEntry("o")) {
                a.putEntry("origin", a.removeEntry("o"))
            }
            if (!a.hasEntry("healthScore") && a.hasEntry("hs")) {
                a.putEntry("healthScore", a.removeEntry("hs"))
            }
            if (!a.hasEntry("healthFlags") && a.hasEntry("hf")) {
                a.putEntry("healthFlags", a.removeEntry("hf"))
            }
            if (!a.hasEntry("downloadPolicy") && a.hasEntry("dp")) {
                a.putEntry("downloadPolicy", a.removeEntry("dp"))
            }
            if (!a.hasEntry("stale") && a.hasEntry("sl")) {
                a.putEntry("stale", a.removeEntry("sl"))
            }
            if (!a.hasEntry("featured") && a.hasEntry("fe")) {
                a.putEntry("featured", a.removeEntry("fe"))
            }
            if (!a.hasEntry("versionCode") && a.hasEntry("vc")) {
                a.putEntry("versionCode", a.removeEntry("vc"))
            }
            // Slim (v10.199.0): the last long per-app
            // keys are stored short in the bundled
            // fallback too; restore the long names
            // only when absent, so online and older
            // shapes read exactly as before and every
            // cap/host check below runs unchanged.
            if (!a.hasEntry("iconUrl") && a.hasEntry("iu")) {
                a.putEntry("iconUrl", a.removeEntry("iu"))
            }
            if (!a.hasEntry("sourceUrl") && a.hasEntry("su")) {
                a.putEntry("sourceUrl", a.removeEntry("su"))
            }
            if (!a.hasEntry("publishedAt") && a.hasEntry("pa")) {
                a.putEntry("publishedAt", a.removeEntry("pa"))
            }
            if (!a.hasEntry("apk") && a.hasEntry("ak")) {
                a.putEntry("apk", a.removeEntry("ak"))
            }
            // Cap (v9.3.0): id/package/version/url/
            // license fields were uncapped; a hostile
            // mirror could park megabyte strings per
            // app. Caps sit far above real entries
            // (id<=64, package<=56, version<=54,
            // urls<=162), so real text is identical.
            // Slim (v10.199.0): bundled ids starting
            // "auto-" are stored as "~<slug>"; restore
            // the prefix before dedupe, ids unchanged.
            val rawId = capText(
                a.optStringEntry("id").trimEntry()
                    .letEntry { v ->
                        if (v.startsWithEntry('~')) {
                            "auto-" + v.substringEntry(1)
                        } else {
                            v
                        }
                    },
                200
            )
            if (rawId.isEmptyEntry()) continue
            val source = a.optJSONObjectEntry("source")
            // Slim (v10.70.0): a source with only a type
            // is stored as the plain type string; the
            // object shape (online, github repo) is
            // read exactly as before. Slim (v10.76.0):
            // the fallback stores [type, repo] arrays.
            val sourceArr = if (source == null) {
                a.optJSONArrayEntry("source")
            } else {
                null
            }
            val sourceTypeRaw = source?.optStringEntry("type")
                ?: if (sourceArr != null) {
                    if (sourceArr.lengthEntry() > 0 &&
                        !sourceArr.isNullEntry(0)
                    ) {
                        sourceArr.optStringEntry(0)
                    } else {
                        ""
                    }
                } else {
                    null
                }
                ?: (a.optEntry("source") as? String)
                ?: if (a.hasEntry("source") &&
                    !a.isNullEntry("source")
                ) {
                    ""
                } else {
                    sourceDefault
                }
            val sourceRepoRaw = source?.optStringEntry("repo")
                ?: if (sourceArr != null &&
                    sourceArr.lengthEntry() > 1 &&
                    !sourceArr.isNullEntry(1)
                ) {
                    sourceArr.optStringEntry(1)
                } else {
                    null
                }
            // Fix (v6.88.0): three real entries shared the
            // id "auto-android" (repo name only, different
            // owners) and dedupe silently dropped two.
            // A duplicate id now derives a unique one from
            // source.repo so every entry survives; first
            // occurrence keeps the original id.
            var entryId = rawId
            if (!seenIds.addEntry(entryId)) {
                val repoSlug = buildString {
                    for (ch in capText(
                        sourceRepoRaw ?: "",
                        200,
                    ).lowercaseEntry()) {
                        if (ch in 'a'..'z' || ch in '0'..'9') {
                            appendEntry(ch)
                        } else if (isNotEmpty() &&
                            last() != '-'
                        ) {
                            appendEntry('-')
                        }
                    }
                    while (isNotEmpty() && last() == '-') {
                        deleteCharAt(length - 1)
                    }
                }
                entryId = if (repoSlug.isEmptyEntry()) {
                    rawId + "-$i"
                } else {
                    rawId + "-$repoSlug"
                }
                var suffix = 2
                while (!seenIds.addEntry(entryId)) {
                    entryId = rawId + "-$repoSlug" + "-$suffix"
                    suffix++
                }
            }
            val apk = a.optJSONObjectEntry("apk")
            // Slim (v10.76.0): the fallback stores apk
            // as [name, size, downloadUrl, digest?];
            // the object shape (online) reads first,
            // a null/missing slot means the key is
            // missing, same caps/clamps below.
            val apkArr = if (apk == null) {
                a.optJSONArrayEntry("apk")
            } else {
                null
            }
            fun apkArrStr(index: Int): String? =
                if (apkArr != null &&
                    index < apkArr.lengthEntry() &&
                    !apkArr.isNullEntry(index)
                ) {
                    apkArr.optStringEntry(index)
                } else {
                    null
                }
            // Slim (v10.79.0): a one-number apk array
            // is [size] only; name/url are re-derived
            // below from packageName+versionCode.
            val apkDerived = apkArr != null &&
                apkArr.lengthEntry() == 1 &&
                apkArr.optEntry(0) is Number
            val apkNameRaw = if (apkDerived) {
                ""
            } else {
                apk?.optStringEntry("name")
                    ?: apkArrStr(0) ?: ""
            }
            val apkSizeRaw = apk?.optLongEntry("size")
                ?: if (apkDerived && apkArr != null) {
                    apkArr.optLongEntry(0)
                } else if (apkArr != null &&
                    apkArr.lengthEntry() > 1 &&
                    !apkArr.isNullEntry(1)
                ) {
                    apkArr.optLongEntry(1)
                } else {
                    0L
                }
            val apkUrlRaw = apk?.optStringEntry("downloadUrl")
                ?: apkArrStr(2) ?: ""
            val apkDigestRaw = apk?.optStringEntry("digest")
                ?: apkArrStr(3)
            val descriptionRaw =
                a.optStringEntry("description")
            val description =
                capText(descriptionRaw, 4000)
            val license = intern(capText(
                dictValue(a, "license", licenseDict)
                    .trimEntry(), 200,
            ))
            // Slim (v10.42.0): versions repeat
            // across apps (3001 apps, ~1392
            // distinct); intern like category/
            // license instead of one String per
            // app. Capped at 200 above the table.
            val version = intern(capText(
                a.optStringEntry("version").trimEntry(), 200,
            ))
            // Perf (v6.45.0): intro repeats description for
            // 244 of 342 apps and versionName repeats
            // version for 206; share one String object
            // instead of keeping two equal copies per app
            // from startup on. Values unchanged; search
            // also skips the duplicate scan by identity.
            // Slim (v10.79.0): versionName 1 means
            // "v" + version; strings read as before.
            val versionNameRaw = capText(
                (if ((a.optEntry("versionName") as? Number)
                        ?.toIntEntry() == 1 &&
                    version.isNotEmptyEntry()
                ) {
                    "v$version"
                } else {
                    a.optStringEntry("versionName")
                }).trimEntry(), 200
            )
            val introRaw = a.optStringEntry("intro")
            // Perf (v6.48.0): the first history entry
            // repeats the top-level version (338/340),
            // publishedAt (340/340) and release notes
            // (206/340, long text). Hoist the top-level
            // values so historyList can share the same
            // String objects instead of keeping a second
            // copy of each per app from startup on.
            // Cap (v9.6.0): dates are 20 chars real;
            // an uncapped megabyte date parked in
            // memory and the detail layout.
            // Slim (v10.79.0): epoch seconds format
            // back to the exact ISO string; a number
            // out of range reads as blank, not digits.
            val publishedAtRaw =
                if (a.optEntry("publishedAt") is Number) {
                    epochIso(a.optEntry("publishedAt")) ?: ""
                } else {
                    capText(
                        a.optStringEntry("publishedAt")
                            .trimEntry(),
                        64
                    )
                }
            val releaseNotes =
                capText(a.optStringEntry("releaseNotes"), 20000)
            // Slim (v10.70.0): bound once so the
            // package-relative URL markers below can
            // expand against it; same capped value the
            // constructor stored before.
            val packageName = capText(
                a.optStringEntry("packageName").trimEntry(), 200
            )
            val versionCodeRaw = optLongOrNull(
                a, "versionCode",
                SharedIntMaxValue.toLongEntry()
            )
            // Slim (v10.79.0): re-derive the F-Droid
            // apk name/url only for an fdroid entry
            // with a safe package and a real version
            // code; "@<tag>" rebuilds the GitHub
            // download URL from repo+tag+apk name.
            // Anything unsafe stays blank.
            val apkDerivedName = if (apkDerived &&
                sourceTypeRaw == "fdroid" &&
                versionCodeRaw != null &&
                versionCodeRaw > 0L &&
                isSafePackageName(packageName)
            ) {
                packageName + "_$versionCodeRaw" + ".apk"
            } else {
                ""
            }
            val apkNameFinal = if (apkDerivedName
                    .isNotEmptyEntry()
            ) {
                apkDerivedName
            } else {
                apkNameRaw
            }
            val apkUrlFinal = when {
                apkDerivedName.isNotEmptyEntry() ->
                    "~/f/$apkDerivedName"
                apkUrlRaw.startsWithEntry('@') -> {
                    val tag = apkUrlRaw.substringEntry(1)
                    if (isSafeRepo(sourceRepoRaw) &&
                        isSafeToken(tag) &&
                        isSafeToken(apkNameRaw.trimEntry())
                    ) {
                        "~/g/$sourceRepoRaw" +
                            "/releases/download/$tag" +
                            "/${apkNameRaw.trimEntry()}"
                    } else {
                        ""
                    }
                }
                else -> apkUrlRaw
            }
            apps.addEntry(
                CatalogApp(
                    id = entryId,
                    name = capText(
                        a.optStringEntry("name").trimEntry(), 200,
                    ).ifBlankDirect { entryId },
                    author = intern(
                        capText(
                            dictValue(a, "author", authorDict)
                                .trimEntry(),
                            200,
                        ),
                    ),
                    // Classification (v7.9.0 + v8.7.0):
                    // trim; 全部 would collide with the
                    // whole-catalog entry, and any label
                    // outside the six known groups (a
                    // crawler typo, a new upstream tag)
                    // would sprout a one-app chip and
                    // break the grouped layout. Unknown
                    // parks in 自动发现, never dropped.
                    category = intern(
                        dictValue(a, "category", catDict)
                            .trimEntry().letEntry { raw ->
                                when (raw) {
                                    "工具系统", "浏览器隐私",
                                    "生活安全", "影音阅读",
                                    "游戏", "官方外链" -> raw
                                    else -> "自动发现"
                                }
                            },
                    ),
                    description = description,
                    packageName = packageName,
                    license = license,
                    iconUrl = capText(
                        expandPkgUrl(
                            (when (val iv = a.optEntry("iconUrl")) {
                                // Slim (v10.81.0): index
                                // into iconDict; out of
                                // range reads blank, never
                                // a guessed address.
                                is Number -> {
                                    val index = iv.toIntEntry()
                                    if (index in
                                        iconDict.indicesEntry()
                                    ) {
                                        iconDict[index]
                                    } else {
                                        ""
                                    }
                                }
                                is String -> iv
                                else -> ""
                            }).trimEntry(),
                            packageName,
                            sourceRepoRaw,
                        ),
                        2048,
                    ).ifBlankOrNullDirect(),
                    // Cap (v9.6.0): interned fields must
                    // be short, or a hostile mirror parks
                    // unbounded distinct strings in the
                    // intern table. Real values <= 6.
                    sourceType = intern(
                        capText(
                            sourceTypeRaw.trimEntry(),
                            64,
                        ),
                    ),
                    sourceRepo = sourceRepoRaw
                        ?.trimEntry()
                        ?.letEntry { capText(it, 200) }
                        ?.ifBlankOrNullDirect(),
                    sourceUrl = capText(
                        expandPkgUrl(
                            (when (val sv =
                                a.optEntry("sourceUrl")) {
                                // Slim (v10.81.0): 1 is the
                                // F-Droid package-page
                                // marker "~/s/"; any other
                                // number reads blank.
                                is Number -> when (
                                    sv.toIntEntry()
                                ) {
                                    1 -> "~/s/"
                                    // Slim (v10.199.0):
                                    // 2 means the source
                                    // url is exactly the
                                    // apk download slot.
                                    2 -> apkArrStr(2) ?: ""
                                    else -> ""
                                }
                                is String -> sv
                                else -> ""
                            }).trimEntry(),
                            packageName,
                            sourceRepoRaw,
                        ),
                        2048,
                    ).ifBlankOrNullDirect(),
                    version = version,
                    versionName = if (versionNameRaw.isBlankEntry() ||
                        versionNameRaw == version
                    ) {
                        version
                    } else {
                        intern(versionNameRaw)
                    },
                    versionCode = versionCodeRaw,
                    publishedAt = publishedAtRaw
                        .ifBlankOrNullDirect(),
                    releaseNotes = releaseNotes,
                    apkName = capText(
                        apkNameFinal.trimEntry(), 200,
                    ),
                    // Clamp (v9.3.0): an absurd size
                    // (near Long.MAX) overflowed the
                    // disk pre-check into negative and
                    // disabled it. Real max is 530MB.
                    apkSize = apkSizeRaw
                        .coerceInEntry(
                            0L, 8L * 1024 * 1024 * 1024,
                        ),
                    downloadUrl = capText(
                        expandUrl(
                            apkUrlFinal.trimEntry(),
                        ), 2048,
                    ),
                    // Normalize (v8.8.0): algorithm
                    // name and hex are case-insensitive;
                    // one lowercase form so verify()
                    // can never skip a "SHA256:" digest.
                    digest = apkDigestRaw
                        ?.trimEntry()
                        ?.letEntry { decodeSlimDigest(it) }
                        ?.lowercaseEntry()
                        ?.letEntry { capText(it, 200) }
                        ?.ifBlankOrNullDirect(),
                    // Slim (v10.70.0): origin "auto" is
                    // stored as 1 in the fallback; missing
                    // still means curated and plain
                    // strings (online) read as before.
                    origin = intern(
                        capText(
                            (when (val ov =
                                if (a.hasEntry("origin") &&
                                    !a.isNullEntry("origin")
                                ) {
                                    a.optEntry("origin")
                                } else {
                                    originDefault
                                }) {
                                is Number ->
                                    if (ov.toIntEntry() == 1) {
                                        "auto"
                                    } else {
                                        ""
                                    }
                                is String -> ov
                                else -> ""
                            }).trimEntry(),
                            64,
                        ).ifBlankDirect { "curated" },
                    ),
                    // Perf (v6.41.0): licenseName repeats
                    // across apps like license/category;
                    // intern it too instead of one String
                    // object per app. Value unchanged.
                    licenseName = intern(
                        capText(
                            dictValue(
                                a, "licenseName",
                                licenseNameDict,
                            ).trimEntry(), 200,
                        ).ifBlankDirect { license },
                    ),
                    intro = if (introRaw.isBlankEntry() ||
                        introRaw == descriptionRaw
                    ) {
                        description
                    } else {
                        capText(introRaw, 2000)
                    },
                    // License fail-safe (v8.7.0): only
                    // an explicit in-store (any case)
                    // downloads in-store; blank keeps
                    // the curated default, and every
                    // other spelling/value is external
                    // instead of silently direct.
                    downloadPolicy = intern(
                        a.optStringEntry("downloadPolicy")
                            .trimEntry().lowercaseEntry()
                            .letEntry { raw ->
                                if (raw.isBlankEntry() ||
                                    raw == "in-store"
                                ) {
                                    "in-store"
                                } else {
                                    "external"
                                }
                            },
                    ),
                    stars = optLongOrNull(
                        a, "stars", 100_000_000L,
                    ),
                    forks = optLongOrNull(
                        a, "forks", 100_000_000L,
                    ),
                    // Cap + dedupe + http(s)-only (v2.8.1):
                    // the detail strip composes every shot
                    // at once, so an unbounded/hostile list
                    // is a card-tap OOM vector.
                    screenshots =
                        when (val shots =
                            a.optEntry("screenshots")) {
                            // Slim (v10.73.0): sequential
                            // F-Droid shots stored as a
                            // count; expansion rebuilds
                            // ~/t/<n>.png per shot and
                            // passes the same package /
                            // https checks, cap 12.
                            is Number -> if (
                                shots.toIntEntry() < 0
                            ) {
                                // Slim (v10.81.0):
                                // negative count is the
                                // sequential .jpg form.
                                screenshotCountList(
                                    -shots.toIntEntry(),
                                    packageName,
                                    ".jpg"
                                )
                            } else {
                                screenshotCountList(
                                    shots.toIntEntry(),
                                    packageName
                                )
                            }
                            // Slim (v10.76.0): a
                            // non-sequential list is one
                            // common-prefix string; the
                            // rebuild passes the same
                            // expand/https checks.
                            is String -> screenshotPrefixList(
                                shots,
                                packageName
                            )
                            else -> screenshotList(
                                a.optJSONArrayEntry(
                                    "screenshots",
                                ),
                                packageName
                            )
                        },
                    history = historyList(
                        a.optJSONArrayEntry("history"),
                        version,
                        publishedAtRaw,
                        releaseNotes,
                    ) { intern(it) },
                    // Tolerate both plain strings and {"name": "..."}
                    // objects, whichever shape the crawler emits.
                    permissions = when (
                        val pmv = a.optEntry("permissions")
                    ) {
                        // Slim (v10.199.0): all-index
                        // permission lists are packed
                        // two chars per index+1; the
                        // array shape reads as before.
                        is String -> permissionPackedList(
                            pmv,
                            permDict,
                            packageName,
                        ) { intern(it) }
                        else -> permissionList(
                            a.optJSONArrayEntry(
                                "permissions"
                            ),
                            permDict,
                            packageName,
                        ) { intern(it) }
                    },
                    quality = if (a.hasEntry("quality") && !a.isNullEntry("quality")) {
                        a.optIntEntry("quality", -1).coerceInEntry(-1, 100)
                    } else {
                        -1
                    },
                    featured = optFlag(a, "featured", "isFeatured", false),
                    stale = optFlag(a, "stale", "isStale", false),
                    healthScore = if (a.hasEntry("healthScore") &&
                        !a.isNullEntry("healthScore")
                    ) {
                        a.optIntEntry("healthScore", -1).coerceInEntry(-1, 100)
                    } else {
                        healthDefault
                    },
                    healthFlags = stringList(
                        a.optJSONArrayEntry("healthFlags"),
                        trim = true,
                        cap = 50,
                    ) { intern(it) },
                )
            )
        }
        // Slim (v10.42.0): hand back the presized
        // spare slots (skipped duplicates/bad
        // entries) instead of keeping them for
        // the catalog's whole life.
        apps.trimToSize()
        return catalogEntry(
            generatedAt = capText(
                root.optStringEntry("generatedAt")
                    .trimEntry(),
                64,
            ),
            apps = apps,
            changelog = CatalogChangelogParser.parseCatalogChangelogParserEntry(root),
            historyDepth = if (struct6) 3 else 0
        )
    }

    /**
     * Slim (v10.42.0): a parsed per-app list is
     * read-only for the catalog's whole life, so
     * don't keep a growable table per app: empty
     * shares the empty list, one item is a
     * singleton, and longer lists hand back the
     * presized spare capacity (filtering/dedupe
     * left holes). Items and order identical.
     */
    private inline fun <T> compactList(
        out: ArrayList<T>,
    ): List<T> = when (out.sizeEntry()) {
        0 -> emptyListEntry()
        1 -> Collections.singletonList(out[0])
        else -> {
            out.trimToSize()
            out
        }
    }

    /** Non-blank strings of [arr], one pass, no intermediates. */
    private fun stringList(
        arr: JSONArray?,
        trim: Boolean,
        cap: Int = 200,
        intern: (String) -> String = { it },
    ): List<String> {
        if (arr == null || arr.lengthEntry() == 0) return emptyListEntry()
        val out = arrayListEntry<String>(minEntry(arr.lengthEntry(), cap))
        for (i in 0 until minEntry(arr.lengthEntry(), cap)) {
            val raw = arr.optStringEntry(i)
            // Cap (v9.3.0): one list item (permission
            // names <= 93 real) must not park a
            // megabyte string in memory/layout.
            val value = capText(
                if (trim) raw.trimEntry() else raw, 200
            )
            if (value.isNotBlankEntry()) {
                out.addEntry(intern(value))
            }
        }
        return compactList(out)
    }

    /**
     * Screenshots in one pass (v6.39.0 startup): only the
     * first 12 raw entries are considered, exactly as the
     * old stringList(cap = 12).filter{}.distinct() chain;
     * trimmed, http(s)-only, first occurrence wins. The
     * old chain built three lists per app before first
     * frame; this builds one (<= 12, so contains-dedupe
     * beats a HashSet).
     */
    // Slim (v10.73.0): count form of the sequential
    // ~/t/1.png..N.png screenshots. Each shot expands
    // through expandPkgUrl (invalid package reads
    // blank, so the whole list is empty) and the same
    // https/length checks as the list form.
    private inline fun screenshotCountList(
        count: Int,
        packageName: String,
        ext: String = ".png",
    ): List<String> {
        val capped = count.coerceInEntry(0, 12)
        if (capped == 0) return emptyListEntry()
        val out = arrayListEntry<String>(capped)
        for (n in 1..capped) {
            val value = expandPkgUrl(
                "~/t/$n" + ext,
                packageName
            )
            if (value.isEmptyEntry() ||
                value.lengthEntry() > 2048 ||
                !value.startsWithEntry("https://", true)
            ) {
                continue
            }
            if (value !in out) out.addEntry(value)
        }
        return compactList(out)
    }

    // Slim (v10.76.0): prefix + "\n" + suffixes.
    // Bounded like the list form: at most 12 shots,
    // each rebuilt URL trimmed, https-only, <= 2048,
    // first occurrence wins. A hostile string with
    // no newline or a megabyte of suffixes reads as
    // empty/capped, never a layout OOM.
    private inline fun screenshotPrefixList(
        packed: String,
        packageName: String,
    ): List<String> {
        if (packed.isEmptyEntry() ||
            packed.lengthEntry() > 12 * 2048 + 2048
        ) {
            return emptyListEntry()
        }
        val parts = packed.splitEntry('\n')
        if (parts.sizeEntry() < 2) return emptyListEntry()
        val prefix = parts[0]
        val out = arrayListEntry<String>(
            minEntry(parts.sizeEntry() - 1, 12)
        )
        for (i in 1..minEntry(parts.sizeEntry() - 1, 12)) {
            val value = expandPkgUrl(
                (prefix + parts[i]).trimEntry(),
                packageName
            )
            if (value.isEmptyEntry()) continue
            if (value.lengthEntry() > 2048 ||
                !value.startsWithEntry("https://", true)
            ) {
                continue
            }
            if (value !in out) out.addEntry(value)
        }
        return compactList(out)
    }

    private inline fun screenshotList(
        arr: JSONArray?,
        packageName: String = "",
    ): List<String> {
        if (arr == null || arr.lengthEntry() == 0) return emptyListEntry()
        val out = arrayListEntry<String>(minEntry(arr.lengthEntry(), 12))
        for (i in 0 until minEntry(arr.lengthEntry(), 12)) {
            val value = expandPkgUrl(
                arr.optStringEntry(i).trimEntry(),
                packageName
            )
            if (value.isEmptyEntry()) continue
            // https-only (v9.3.0): every real shot
            // (7072) is https; plain-http images and
            // absurd URLs never reach the loader.
            if (value.lengthEntry() > 2048 ||
                !value.startsWithEntry("https://", true)
            ) {
                continue
            }
            if (value !in out) out.addEntry(value)
        }
        return compactList(out)
    }

    private fun historyList(
        arr: JSONArray?,
        topVersion: String,
        topPublishedAt: String,
        topNotes: String,
        intern: (String) -> String = { it },
    ): List<HistoryEntry> {
        if (arr == null || arr.lengthEntry() == 0) {
            return emptyListEntry()
        }
        // Capacity capped like the scan below (v6.39.0):
        // a hostile history array must not pre-size a
        // huge list on the startup path.
        val out = arrayListEntry<HistoryEntry>(
            minEntry(arr.lengthEntry(), 50)
        )
        for (i in 0 until minEntry(arr.lengthEntry(), 50)) {
            // Slim (v10.73.0): fallback history entries
            // are [version, publishedAt, notes,
            // apkSize] arrays; a JSON null (or a short
            // array) means the key is missing, explicit
            // "" keeps its meaning. The object shape
            // (online) reads exactly as before.
            // Slim (v10.81.0): null slots are dropped
            // in the fallback; the short shapes are
            // told apart by slot types, a bare number
            // is a first entry carrying only its apk
            // size, and a negative notes number is the
            // length of the top-level release notes
            // truncated with an ellipsis.
            val h = arr.optJSONObjectEntry(i)
            val hArr = if (h == null) {
                arr.optJSONArrayEntry(i)
            } else {
                null
            }
            val hNum = if (h == null && hArr == null) {
                arr.optEntry(i) as? Number
            } else {
                null
            }
            if (h == null && hArr == null &&
                hNum == null
            ) {
                continue
            }
            // Decode into slots; hasDate/hasNotes keep
            // the old has() meaning for the first-entry
            // fallback to the top-level values (v10.67.0).
            var versionSlot = ""
            var dateSlot: Any? = null
            var hasDate = false
            var notesSlot: Any? = null
            var hasNotes = false
            var sizeSlot: Long? = null
            if (hNum != null) {
                sizeSlot = hNum.toLongEntry()
            } else if (h != null) {
                versionSlot = h.optStringEntry("version")
                hasDate = h.hasEntry("publishedAt")
                dateSlot = if (h.isNullEntry("publishedAt")) {
                    null
                } else {
                    h.optEntry("publishedAt")
                }
                hasNotes = h.hasEntry("notes")
                notesSlot = if (h.isNullEntry("notes")) {
                    null
                } else {
                    h.optEntry("notes")
                }
                // Slim (v10.70.0): fallback flattens
                // history apk {"size":n} to apkSize;
                // the nested shape (online) is read
                // first, same clamp either way.
                sizeSlot = h.optJSONObjectEntry("apk")
                    ?.optLongEntry("size")
                    ?: h.optLongEntry("apkSize")
            } else if (hArr != null) {
                fun slot(index: Int): Any? =
                    if (index < hArr.lengthEntry() &&
                        !hArr.isNullEntry(index)
                    ) {
                        hArr.optEntry(index)
                    } else {
                        null
                    }
                versionSlot = when (val v = slot(0)) {
                    is String -> v
                    is Number -> v.toStringEntry()
                    else -> ""
                }
                val s1 = slot(1)
                val s2 = slot(2)
                val s3 = slot(3)
                when {
                    // [v, notes] / [v, notes, size]:
                    // the date slot was dropped and
                    // notes moved up (v10.81.0).
                    s1 is String ||
                        (s1 is Number &&
                            s1.toLongEntry() < 0L) -> {
                        notesSlot = s1
                        hasNotes = true
                        sizeSlot = (s2 as? Number)
                            ?.toLongEntry()
                    }
                    // [v, date, size]: the notes slot
                    // was dropped; a string or negative
                    // third slot is the old notes form.
                    hArr.lengthEntry() == 3 &&
                        s2 is Number &&
                        s2.toLongEntry() >= 0L -> {
                        dateSlot = s1
                        hasDate = s1 != null
                        sizeSlot = s2.toLongEntry()
                    }
                    else -> {
                        dateSlot = s1
                        hasDate = s1 != null
                        notesSlot = s2
                        hasNotes = s2 != null
                        sizeSlot = (s3 as? Number)
                            ?.toLongEntry()
                    }
                }
            }
            // Caps (v9.6.0): history version/date
            // were the last uncapped text fields
            // (real maxima 55/20).
            val versionRaw = capText(
                versionSlot.trimEntry(), 200,
            ).ifBlankDirect {
                if (i == 0) topVersion else ""
            }
            if (versionRaw.isBlankEntry()) continue
            val publishedRaw = if (i == 0 && !hasDate) {
                topPublishedAt
            } else if (dateSlot is Number) {
                // Slim (v10.79.0): epoch seconds in
                // either shape format back exactly.
                epochIso(dateSlot) ?: ""
            } else {
                capText(
                    (dateSlot as? String ?: "")
                        .trimEntry(),
                    64
                )
            }
            val notesRaw = when {
                i == 0 && !hasNotes -> topNotes
                notesSlot is Number &&
                    notesSlot.toLongEntry() < 0L -> {
                    // Slim (v10.81.0): negative length
                    // of the top-level release notes
                    // truncated with an ellipsis; out
                    // of range reads blank, never a
                    // guessed text.
                    val len = -notesSlot.toLongEntry()
                    if (len in 2L..20000L &&
                        topNotes.lengthEntry() >= len - 1
                    ) {
                        topNotes.substringEntry(
                            0, (len - 1).toIntEntry(),
                        ) + "…"
                    } else {
                        ""
                    }
                }
                else -> (notesSlot as? String)
                    ?: (notesSlot as? Number)
                        ?.toStringEntry()
                    ?: ""
            }
            out.addEntry(
                HistoryEntry(
                    // Perf (v6.48.0): share the top-level
                    // String when equal (see parse()).
                    // Slim (v10.42.0): history versions
                    // repeat across apps; intern the
                    // non-top ones too.
                    version = if (versionRaw == topVersion) {
                        topVersion
                    } else {
                        intern(versionRaw)
                    },
                    publishedAt = if (publishedRaw ==
                        topPublishedAt
                    ) {
                        topPublishedAt
                            .ifBlankOrNullDirect()
                    } else {
                        publishedRaw
                            .ifBlankOrNullDirect()
                    },
                    notes = if (notesRaw == topNotes) {
                        topNotes
                    } else {
                        capText(notesRaw, 20000)
                    },
                    apkSize = (sizeSlot ?: 0L)
                        .coerceInEntry(
                            0L, 8L * 1024 * 1024 * 1024,
                        ),
                )
            )
        }
        return compactList(out)
    }

    // Slim (v10.199.0): decode the packed
    // permission-index string (two base64-alphabet
    // chars per index+1, so -1 dynamic-receiver
    // fits) back to the exact index list, then the
    // same permissionList rules apply. Malformed
    // pairs read blank, never a guessed name.
    private fun permissionPackedList(
        packed: String,
        permDict: List<String>,
        packageName: String,
        intern: (String) -> String,
    ): List<String> {
        val alphabet =
            "0123456789abcdefghijklmnopqrstuvwxyz" +
                "ABCDEFGHIJKLMNOPQRSTUVWXYZ-_"
        val arr = org.json.JSONArray()
        var j = 0
        while (j + 1 < packed.lengthEntry() &&
            arr.lengthEntry() < 200
        ) {
            val hi = alphabet.indexOfEntry(packed[j])
            val lo = alphabet.indexOfEntry(packed[j + 1])
            if (hi < 0 || lo < 0) break
            arr.putEntry(hi * 64 + lo - 1)
            j += 2
        }
        return permissionList(
            arr, permDict, packageName, intern
        )
    }

    private fun permissionList(
        arr: JSONArray?,
        permDict: List<String> = emptyListEntry(),
        packageName: String = "",
        intern: (String) -> String,
    ): List<String> {
        if (arr == null || arr.lengthEntry() == 0) return emptyListEntry()
        val out = arrayListEntry<String>(minEntry(arr.lengthEntry(), 200))
        // Perf (v6.99.0): presized like out; the
        // default table rehashed for apps with
        // more than a dozen permissions.
        val seen = hashSetEntry<String>(
            minEntry(arr.lengthEntry(), 200) * 2
        )
        for (i in 0 until minEntry(arr.lengthEntry(), 200)) {
            val raw = when (val entry = arr.optEntry(i)) {
                // Slim (v10.81.0): "@/<suffix>" is a
                // permission under this entry's own
                // package name; rebuilt only for a safe
                // package and a plain suffix.
                is String -> if (
                    entry.startsWithEntry("@/")
                ) {
                    val suffix = entry.substringEntry(2)
                    var safe = suffix.isNotEmptyEntry() &&
                        suffix.lengthEntry() <= 100 &&
                        suffix[0] != '.' &&
                        isSafePackageName(packageName)
                    if (safe) {
                        for (ch in suffix) {
                            if (!(ch in 'a'..'z' ||
                                    ch in 'A'..'Z' ||
                                    ch in '0'..'9' ||
                                    ch == '.' || ch == '_')
                            ) {
                                safe = false
                                break
                            }
                        }
                    }
                    if (safe) {
                        packageName + ".$suffix"
                    } else {
                        ""
                    }
                } else {
                    entry
                }
                is JSONObject -> entry.optStringEntry("name")
                // Slim (v10.67.0): index into permDict;
                // out-of-range reads as blank, never a
                // guessed permission name. Slim
                // (v10.81.0): -1 is this entry's dynamic-
                // receiver permission.
                is Number -> {
                    val index = entry.toIntEntry()
                    when {
                        index == -1 ->
                            if (isSafePackageName(
                                    packageName
                                )
                            ) {
                                packageName +
                                    ".DYNAMIC_RECEIVER_" +
                                    "NOT_EXPORTED_PERMISSION"
                            } else {
                                ""
                            }
                        index in permDict.indicesEntry() ->
                            permDict[index]
                        else -> ""
                    }
                }
                else -> ""
            }
            // Cap (v9.6.0): permissionList missed
            // the v9.3.0 stringList item cap; real
            // names are <= 93 chars.
            val name = capText(
                raw.trimEntry()
                    .removePrefixEntry(
                        "android.permission.",
                    ),
                200
            )
            // Perf (v6.45.0): 3808 permission entries hold
            // only ~484 distinct names; intern like
            // category/author/license so apps share one
            // String per name instead of one per entry.
            if (name.isNotBlankEntry() && seen.addEntry(name)) {
                out.addEntry(intern(name))
            }
        }
        return compactList(out)
    }
}

/** Where the catalog on screen came from, shown honestly in the UI. */
enum class CatalogOrigin { NETWORK, CACHE, BUNDLED }

/**
 * A place the catalog JSON can be fetched from. The official source
 * is this project's own GitHub repo; the mirrors are public third
 * party proxies/CDNs serving the same catalog.json file. A mirror
 * only ever serves the catalog JSON: the APK download URLs inside
 * it still point at each app's official source and are never
 * rewritten to a mirror. Mirrors can be stale or down, which is
 * why a failed mirror fetch falls back to the official source
 * (see [CatalogRepository.fetchRemote]) and why the UI must show
 * which source actually served the catalog on screen.
 */
enum class CatalogSource(
    val id: String,
    val label: String,
    val url: String,
    val isMirror: Boolean,
    /** One plain-language line for the settings picker. */
    val description: String,
) {
    OFFICIAL(
        id = "official",
        label = "官方源",
        url = "https://raw.githubusercontent.com/liyuzhou79-star" +
            "/TuxunOpen/main/catalog/catalog-app.json",
        isMirror = false,
        description = "直接从 TuxunOpen 官方仓库拉目录，最新最靠谱；" +
            "拉不到会自动换镜像试，并告诉你实际用的哪条。",
    ),
    JSDELIVR(
        id = "jsdelivr",
        label = "jsDelivr 镜像",
        url = "https://cdn.jsdelivr.net/gh/liyuzhou79-star" +
            "/TuxunOpen@main/catalog/catalog-app.json",
        isMirror = true,
        description = "公共 CDN 镜像，只镜像目录文件；" +
            "可能比官方慢，拉不到会自动切回官方源。",
    ),
    GHPROXY(
        id = "gh-proxy",
        label = "gh-proxy 镜像",
        url = "https://gh-proxy.com/https://raw." +
            "githubusercontent.com/liyuzhou79-star/TuxunOpen" +
            "/main/catalog/catalog-app.json",
        isMirror = true,
        description = "公共代理镜像，只镜像目录文件；" +
            "可能比官方慢，拉不到会自动切回官方源。",
    ),
    ;

    companion object {
        /** Unknown/blank ids (old backups, future sources) = official. */
        fun fromId(id: String?): CatalogSource {
            // Perf (v10.23.0): the stored id is
            // already normalized; exact hits skip
            // the trim/lowercase allocation. Odd
            // spellings take the old path below,
            // same result either way.
            when (id) {
                "official" -> return OFFICIAL
                "jsdelivr" -> return JSDELIVR
                "gh-proxy" -> return GHPROXY
            }
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseEntry()
            // Perf (v6.66.0): firstOrNull lambda
            // pass; scan directly to the hit.
            for (entry in entries) {
                if (entry.id == wanted) return entry
            }
            return OFFICIAL
        }

fun fromIdCatalogSourceEntry(id: String?): CatalogSource =
fromId(id)
}
}

@Immutable
data class CatalogState(
    val catalog: Catalog,
    val origin: CatalogOrigin,
    val fetchedAtMillis: Long,
    val refreshError: String? = null,
    // Which source actually served this catalog; null for the
    // bundled fallback (and for caches written before v1.3.0).
    // Appended fields keep existing positional construction compiling.
    val source: CatalogSource? = null,
    // True when the user picked a mirror, it failed, and this
    // catalog came from the official source instead.
    val sourceFellBack: Boolean = false,
) {
    /** "官方源" / "jsDelivr 镜像" / "包内兜底目录", for honest UI copy. */
    // Perf (v10.23.0): stored, not a getter; the
    // freshness card reads it per recomposition.
    // Same text; body property, copy() recomputes.
    val sourceLabel: String =
        source?.label ?: when (origin) {
            CatalogOrigin.BUNDLED -> "包内兜底目录"
            CatalogOrigin.CACHE -> "本地缓存（来源未知）"
            CatalogOrigin.NETWORK -> "官方源"
        }
}

internal object CatalogRepository {

    /** Every selectable source, official first, for the settings UI. */
    internal val sourceOptions: List<CatalogSource> = CatalogSource.entries

    // v2.2.0 cache size: the catalog JSON is ~390 KB of highly
    // repetitive text; stored raw it was the largest single
    // non-package file the app keeps. Gzip brings the same
    // catalog to ~92 KB (-76% measured on the bundled fallback,
    // 386,556 -> 92,116 bytes at the default level) for a few
    // ms of inflate on a cold load, and the parsed-catalog memo
    // below means that cost is paid at most once per process.
    // The pre-v2.2.0 plain file is still read (and migrated on
    // first successful load) so upgrades never lose the cache.
    private inline fun cacheFile(context: Context) = fileDirect(context.filesDir, "catalog-cache.json")
    private inline fun cacheGzFile(context: Context) =
        fileEntry(context.filesDir, "catalog-cache.json.gz")
    private inline fun cacheMetaFile(context: Context) = fileDirect(context.filesDir, "catalog-cache.meta")

    /**
     * Stamp the cache meta atomically (v10.31.0):
     * the fetch time used to be written in place,
     * so a kill mid-write left a torn value the
     * next load read as unknown. Tmp + rename,
     * same value, same file.
     */
    private inline fun writeCacheMeta(context: Context, millis: Long) {
        val target = cacheMetaFileCatalogRepositoryEntry(context)
        val tmp = fileEntry(
            context.filesDir,
            "catalog-cache.meta." +
                currentThreadEntry().id + "-" +
                nanoTimeEntry() + ".tmp"
        )
        try {
            tmp.writeTextEntry(millis.toStringEntry())
            if (!tmp.renameToEntry(target)) {
                tmp.copyToEntry(target, overwrite = true)
            }
        } finally {
            tmp.deleteEntry()
        }
    }

    /** The cache file actually on disk (gz preferred), or null. */
    private inline fun activeCacheFile(context: Context): File? =
        // Perf (v6.79.0): length() one-stat (0 when absent);
        // an empty cache file no longer shadows the bundled
        // catalog only to fail parsing.
        cacheGzFileCatalogRepositoryEntry(context).takeIfEntry { it.lengthEntry() > 0 }
            ?: cacheFileCatalogRepositoryEntry(context).takeIfEntry { it.lengthEntry() > 0 }

    private fun hasCatalogCache(context: Context): Boolean =
        activeCacheFileCatalogRepositoryEntry(context) != null

    /** Bytes the catalog cache occupies, gz + legacy + meta. */
    internal fun catalogCacheBytes(context: Context): Long {
        // Perf (v6.65.0): listOf + sumOf built a list
        // just to add three lengths; add directly.
        var total = 0L
        for (file in arrayOfDirect(
            cacheGzFileCatalogRepositoryEntry(context), cacheFileCatalogRepositoryEntry(context),
            cacheMetaFileCatalogRepositoryEntry(context),
        )) {
            total += file.lengthEntry()
        }
        return total
    }

    /** Delete every catalog-cache file; returns bytes freed. */
    internal fun clearCatalogCacheFiles(context: Context): Long {
        var freed = 0L
        val files = arrayListEntry<File>(8)
        files.addEntry(cacheGzFileCatalogRepositoryEntry(context))
        files.addEntry(cacheFileCatalogRepositoryEntry(context))
        files.addEntry(cacheMetaFileCatalogRepositoryEntry(context))
        context.filesDir.listFilesEntry()?.letEntry { listed ->
            for (f in listed) {
                if ((f.name.startsWithEntry(
                        "catalog-cache.json.gz.",
                    ) || f.name.startsWithEntry(
                        "catalog-cache.meta.",
                    )) && f.name.endsWithEntry(".tmp")
                ) {
                    files.addEntry(f)
                }
            }
        }
        for (f in files) {
            val size = f.lengthEntry()
            if (f.deleteEntry()) freed += size
        }
        synchronizedEntry(memoLock) {
            cacheMemo = null
            cacheMemoStamp = null
        }
        return freed
    }

    // Fix (v6.88.0): the 8MB cap (v2.7.0, catalog then
    // ~390KB) silently rejected every refresh once the
    // catalog passed 8MB (1760 apps = 10.7MB), leaving
    // the old catalog on screen. 64MB stays a hard OOM
    // bound with years of headroom at current growth.
    private const val MAX_CATALOG_BYTES = 64 * 1024 * 1024

    /** Bounded read: catalog text over the cap is not a
     *  catalog we can trust; refuse instead of OOM. */
    private inline fun readBounded(
        input: InputStream,
        expectedBytes: Int = 1024 * 1024,
    ): String {
        // Perf (v6.77.0/v6.79.0): presize to the expected
        // catalog size (cache file length / Content-Length)
        // instead of doubling-and-copying up from a small
        // buffer on every cold read.
        val out = ByteArrayOutputStream(
            expectedBytes.coerceInEntry(64 * 1024, MAX_CATALOG_BYTES)
        )
        val buf = ioBufferEntry()
        input.use { stream ->
            while (true) {
                val n = stream.read(buf)
                if (n < 0) break
                // Early stop (v10.38.0): judge the
                // cap before writing the chunk, so
                // an over-cap catalog never parks
                // one more 64KB in memory. Exactly
                // at the cap still reads, as before.
                if (out.sizeEntry() + n > MAX_CATALOG_BYTES) {
                    throw IOException(
                        "目录文件超过 64MB 上限，已拒绝"
                    )
                }
                out.writeEntry(buf, 0, n)
            }
        }
        return out.toString(SharedUtf8.name())
    }

    private inline fun readCacheText(file: File): String =
        if (file.name.endsWithEntry(".gz")) {
            readBoundedCatalogRepositoryEntry(
                // Perf (v10.44.0): gzip defaults to
                // a 512B buffer; a ~20MB catalog
                // through it is tens of thousands
                // of tiny inflate steps.
                GZIPInputStream(
                    file.inputStream().bufferedEntry(64 * 1024),
                    64 * 1024,
                ),
                // Gzipped catalog inflates roughly 4x.
                (file.lengthEntry() * 4)
                    .coerceAtMostEntry(
                        MAX_CATALOG_BYTES.toLongEntry(),
                    ).toIntEntry()
            )
        } else {
            readBoundedCatalogRepositoryEntry(
                file.inputStream().bufferedEntry(64 * 1024),
                file.lengthEntry()
                    .coerceAtMostEntry(
                        MAX_CATALOG_BYTES.toLongEntry(),
                    ).toIntEntry()
            )
        }

    /**
     * Write [text] as the gz cache atomically (tmp + rename, so
     * a kill mid-write can never leave a truncated cache that
     * parses as garbage), then drop the legacy plain file.
     */
    // Fix (v6.92.0): concurrent refreshes shared one
    // fixed tmp name; one rename made the other's
    // copyTo fail with "source doesn't exist" (user
    // log 2026-12-20). Writes are serialized and each
    // uses a unique tmp name, cleaned up in finally.
    private val cacheWriteLock = Any()

    private inline fun writeCacheText(context: Context, text: String) =
        synchronizedEntry(cacheWriteLock) {
            writeCacheTextLocked(context, text)
        }

    private inline fun writeCacheTextLocked(
        context: Context,
        text: String,
    ) {
        val target = cacheGzFileCatalogRepositoryEntry(context)
        val tmp = fileEntry(
            context.filesDir,
            "catalog-cache.json.gz." +
                currentThreadEntry().id + "-" +
                nanoTimeEntry() + ".tmp"
        )
        // Perf (v6.77.0): stream chars into the gzip sink
        // instead of materializing a second full-catalog
        // byte array just to compress it. Same UTF-8 bytes.
        try {
            OutputStreamWriter(
                GZIPOutputStream(
                    tmp.outputStream().bufferedEntry(64 * 1024),
                    64 * 1024,
                ),
                SharedUtf8,
            ).use { writer -> writer.writeEntry(text) }
            if (!tmp.renameToEntry(target)) {
                tmp.copyToEntry(target, overwrite = true)
            }
        } finally {
            tmp.deleteEntry()
        }
        cacheFileCatalogRepositoryEntry(context).deleteEntry()
    }

    private inline fun catalogPrefs(context: Context) =
        context.cachedPrefsEntry("tuxunopen-catalog")

    /** The source the user picked in settings (official by default). */
    private fun selectedSource(context: Context): CatalogSource =
        SettingsStore.catalogSourceSettingsStoreEntry(context)

    /**
     * The source that served the most recent successful fetch, or
     * null when no fetch has succeeded yet (or before v1.3.0).
     */
    private fun lastSuccessfulSource(context: Context): CatalogSource? {
        val id = catalogPrefsCatalogRepositoryEntry(context).getStringEntry("lastSource", null)
            ?: return null
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        for (entry in CatalogSource.entries) {
            if (entry.id == id) return entry
        }
        return null
    }

    /** True when the last successful fetch fell back from a mirror. */
    private fun lastFetchFellBack(context: Context): Boolean =
        catalogPrefsCatalogRepositoryEntry(context).getBooleanEntry("lastFellBack", false)

    /** Bundled fallback shipped inside the APK: offline never white-screens. */
    // Parsed-catalog memo (v2.1.0 startup): loadLocal is hit by
    // app start, the widget rebuild and the 304 shortcut, and
    // re-reading + re-parsing ~400 KB of JSON each time is the
    // single biggest repeatable startup cost in the data layer.
    // The bundled asset never changes within a process; the
    // disk cache is keyed by (length, mtime) so any rewrite —
    // ours or a restore — is picked up. Catalog is immutable,
    // so sharing the instance is safe.
    private val memoLock = Any()
    private var bundledMemo: Catalog? = null
    private var cacheMemo: Catalog? = null
    private var cacheMemoStamp: Pair<Long, Long>? = null

    private inline fun cacheStamp(f: File): Pair<Long, Long> =
        f.lengthEntry() to f.lastModifiedEntry()

    /** Remember [catalog] as the parse of the cache file as-is. */
    private inline fun primeCacheMemo(context: Context, catalog: Catalog) {
        synchronizedEntry(memoLock) {
            cacheMemo = catalog
            cacheMemoStamp = activeCacheFileCatalogRepositoryEntry(context)?.letEntry { cacheStampCatalogRepositoryEntry(it) }
        }
    }

    private fun loadBundled(context: Context): Catalog {
        synchronizedEntry(memoLock) { bundledMemo?.letEntry { return it } }
        // Never crash-loop on a damaged bundled asset: empty
        // catalog renders the existing empty state (v2.7.0).
        val catalog = try {
            // Perf (v6.99.0): the bundled fallback
            // is 16.6MB at 2690 apps; the 1MB
            // default buffer doubled-and-copied
            // about five times on every cold
            // start. Presize past today's size;
            // readBounded still enforces the cap.
            val text = readBoundedCatalogRepositoryEntry(
                context.assets.open("catalog-fallback.json"),
                24 * 1024 * 1024
            )
            CatalogParser.parseCatalogParserEntry(text)
        } catch (e: Exception) {
            AppLog.logAppLogEntry(context, "包内目录读取失败：${e.messageEntry()}")
            catalogEntry(generatedAt = "", apps = emptyListEntry())
        }
        synchronizedEntry(memoLock) { bundledMemo = catalog }
        return catalog
    }

    private fun loadCached(context: Context): CatalogState? {
        val f = activeCacheFileCatalogRepositoryEntry(context) ?: return null
        return try {
            val stamp = cacheStampCatalogRepositoryEntry(f)
            val catalog = synchronizedEntry(memoLock) {
                cacheMemo?.takeIfEntry { cacheMemoStamp == stamp }
            } ?: runEntry {
                val text = readCacheTextCatalogRepositoryEntry(f)
                val parsed = CatalogParser.parseCatalogParserEntry(text)
                // One-time migration: a legacy plain cache that
                // parsed fine is rewritten gzipped (~76% smaller)
                // and the plain file removed. Failure here must
                // never fail the load — the plain file stays.
                if (!f.name.endsWithEntry(".gz")) {
                    runCatching { writeCacheTextCatalogRepositoryEntry(context, text) }
                }
                synchronizedEntry(memoLock) {
                    // Memoize against whatever file is active now
                    // (the migrated .gz, or the untouched plain).
                    val active = activeCacheFileCatalogRepositoryEntry(context)
                    if (active != null) {
                        cacheMemo = parsed
                        cacheMemoStamp = cacheStampCatalogRepositoryEntry(active)
                    }
                }
                parsed
            }
            // Future clamp (v10.31.0): a meta
            // file from a bad restore (or a
            // clock set far ahead when it was
            // written) parked the freshness
            // stamp in the future forever.
            // Same two-day allowance as every
            // other stored time; negative
            // reads as unknown, as before.
            val fetchedAt = (cacheMetaFileCatalogRepositoryEntry(context)
                .takeIfEntry { it.lengthEntry() in 1..64 }
                ?.readTextEntry()?.trimEntry()
                ?.toLongOrNullEntry() ?: 0L)
                .coerceInEntry(
                    0L,
                    nowMillisEntry() +
                        172_800_000L
                )
            catalogStateEntry(
                catalog, SharedCatalogOriginCache,
                fetchedAt,
                source = lastSuccessfulSourceCatalogRepositoryEntry(context),
                sourceFellBack = lastFetchFellBackCatalogRepositoryEntry(context)
            )
        } catch (e: Exception) {
            AppLog.logAppLogEntry(context, "缓存目录读取失败：${e.messageEntry()}")
            // Corrupt .gz must not shadow a good legacy plain
            // cache forever (v2.7.0): try the plain file once.
            if (f.name.endsWithEntry(".gz")) {
                val plain = cacheFileCatalogRepositoryEntry(context)
                if (plain.lengthEntry() > 0) {
                    try {
                        val parsed = CatalogParser.parseCatalogParserEntry(
                            readCacheTextCatalogRepositoryEntry(plain)
                        )
                        return catalogStateEntry(
                            parsed, SharedCatalogOriginCache, 0L,
                            source = lastSuccessfulSourceCatalogRepositoryEntry(context),
                            sourceFellBack = lastFetchFellBackCatalogRepositoryEntry(context)
                        )
                    } catch (_: Exception) {
                    }
                }
            }
            null
        }
    }

    // catalog-freshness-fix (v10.343.0): read
    // only the head of the bundled asset to get
    // its generatedAt, so a cache that is already
    // newer never pays a full bundled parse.
    private fun bundledGeneratedAt(context: Context): String {
        return try {
            val input = context.assets.open("catalog-fallback.json")
            try {
                val buf = ByteArray(512)
                var total = 0
                while (total < buf.size) {
                    val n = input.read(buf, total, buf.size - total)
                    if (n < 0) break
                    total += n
                }
                val head = String(buf, 0, total, SharedUtf8)
                val key = "\"generatedAt\":\""
                val start = head.indexOfEntry(key)
                if (start < 0) {
                    ""
                } else {
                    val from = start + key.length
                    val end = head.indexOfEntry('"', from)
                    if (end < 0) "" else head.substringEntry(from, end)
                }
            } finally {
                input.close()
            }
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * Best available catalog right now without
     * touching the network. catalog-freshness-fix
     * (v10.343.0): cache and bundled are compared
     * by generatedAt (count breaks the remaining
     * ties / guards a truncated bundle); a newer
     * bundled catalog wins, so upgrading the app
     * can no longer be shadowed by an old cache.
     * A poisoned future cache date never wins.
     */
    internal fun loadLocal(context: Context): CatalogState {
        val cached = loadCachedCatalogRepositoryEntry(context)
            ?: return CatalogState(
                loadBundledCatalogRepositoryEntry(context),
                SharedCatalogOriginBundled, 0L
            )
        val cacheGen = cached.catalog.generatedAt.trimEntry()
        val bundledGen = bundledGeneratedAt(context).trimEntry()
        val todayDay = todayEpochDayEntry()
        val cacheDay = catalogEpochDayEntry(cacheGen)
        val bundledDay = catalogEpochDayEntry(bundledGen)
        val cachePoisoned = cacheGen.isNotBlankEntry() &&
            (cacheDay == null || cacheDay > todayDay + 2)
        val bundledSane = bundledGen.isBlankEntry() ||
            (bundledDay != null && bundledDay <= todayDay + 2)
        if (!bundledSane) return cached
        if (!cachePoisoned && bundledGen.isNotBlankEntry() &&
            cacheGen.isNotBlankEntry() && bundledGen <= cacheGen
        ) {
            // Same or older generation: the cache
            // already holds this catalog (or a
            // newer one); skip the bundled parse.
            return cached
        }
        if (!cachePoisoned && bundledGen.isBlankEntry() &&
            cacheGen.isNotBlankEntry()
        ) {
            return cached
        }
        val bundled = loadBundledCatalogRepositoryEntry(context)
        if (bundled.apps.isEmptyEntry()) return cached
        val cachedCount = cached.catalog.apps.sizeEntry()
        val bundledCount = bundled.apps.sizeEntry()
        // Count guard: a newer-dated but truncated
        // bundle must not shrink the store.
        if (!cachePoisoned && cachedCount >= 100 &&
            bundledCount * 2 < cachedCount
        ) {
            return cached
        }
        val bundledWins = when {
            cachePoisoned -> true
            bundled.generatedAt.trimEntry() > cacheGen -> true
            bundled.generatedAt.trimEntry() == cacheGen ->
                bundledCount > cachedCount
            bundled.generatedAt.isBlankEntry() &&
                cacheGen.isBlankEntry() ->
                bundledCount > cachedCount
            else -> false
        }
        if (!bundledWins) return cached
        AppLog.logAppLogEntry(
            context,
            "包内目录比缓存新（包内 $bundledCount 个 / " +
                "缓存 $cachedCount 个），先用包内目录"
        )
        return CatalogState(
            bundled, SharedCatalogOriginBundled, 0L
        )
    }

    /**
     * One fetch attempt against [source]. On success the catalog is
     * cached and [source] is remembered as the last successful one;
     * [fellBack] records that this was the official rescue attempt
     * after a mirror failed. Throws on any failure (network, HTTP,
     * unparsable or empty catalog) and leaves the old cache intact.
     */
    private fun fetchFrom(
        context: Context,
        source: CatalogSource,
        fellBack: Boolean,
    ): CatalogState {
        val prefs = catalogPrefsCatalogRepositoryEntry(context)
        // ETags are per source, and the 304 shortcut is only honest
        // when the cache on disk is the one this source produced.
        val etagKey = "etag-${source.id}"
        val etag = prefs.getStringEntry(etagKey, null)
            ?: if (source == SharedCatalogSourceOfficial) {
                // Pre-v1.3.0 installs stored the official ETag bare.
                prefs.getStringEntry("etag", null)
            } else {
                null
            }
        // Perf (v10.41.0): last successful source
        // was read from prefs twice here.
        val lastSource = lastSuccessfulSourceCatalogRepositoryEntry(context)
        val cacheIsFromSource =
            lastSource == source ||
                (source == SharedCatalogSourceOfficial &&
                    lastSource == null)
        // Perf (v10.41.0): the ETag verdict (incl.
        // the cache-file stat) was re-judged on
        // every redirect hop; nothing it reads
        // changes mid-fetch, so judge it once.
        val sendEtag = !etag.isNullOrBlankEntry() &&
            etag.lengthEntry() <= 512 && cacheIsFromSource &&
            hasCatalogCache(context)
        // Redirect guard (v10.4.0): follow by hand
        // and check BEFORE each hop, not after the
        // request already landed on a stranger host.
        // Same-host https only, at most 3 hops; a
        // mirror jumping elsewhere (or down to http)
        // is a fetch failure, so mirrors fall back
        // to official. ETag rides along each hop.
        var currentUrl = source.url
        // Perf (v10.41.0): carry the parsed URL
        // across hops instead of re-parsing the
        // same string to open and to resolve.
        var parsedUrl = urlEntry(currentUrl)
        var sourceHost: String? = null
        var hops = 0
        lateinit var conn: HttpURLConnection
        var code = -1
        while (true) {
            conn = (parsedUrl.openConnectionEntry()
                as HttpURLConnection).applyEntry {
            connectTimeout = 20_000
            readTimeout = 90_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "application/json")
            // Fix (v6.88.0): ask for gzip explicitly; the
            // 10.7MB catalog transfers as ~1MB. Manual
            // header disables HttpURLConnection's implicit
            // decompression, so fetchFrom unwraps below.
            setRequestProperty("Accept-Encoding", "gzip")
            if (sendEtag) {
                setRequestProperty("If-None-Match", etag)
            }
            }
            code = conn.responseCodeEntry()
            if (code !in 300..399) break
            val location = conn
                .getHeaderFieldEntry("Location")
                ?.trimEntry()
            val next = if (location.isNullOrEmpty()) {
                null
            } else {
                urlEntry(parsedUrl, location)
            }
            conn.disconnectEntry()
            // Perf (v10.41.0): source host parsed
            // once on the first hop, not per hop.
            if (sourceHost == null) {
                sourceHost = urlEntry(source.url).host
            }
            if (next == null ||
                next.protocol != "https" ||
                next.host != sourceHost ||
                ++hops > 3
            ) {
                throw illegalStateEntry(
                    "${source.label}跳转到了别的地址，已不用它"
                )
            }
            currentUrl = next.toStringEntry()
            parsedUrl = next
        }
        try {
            if (code == 304) {
                // Catalog unchanged: reuse cache, save the traffic.
                val cached = loadLocal(context)
                if (cached.catalog.apps.isNotEmptyEntry() &&
                    cacheIsFromSource) {
                    val now = nowMillisEntry()
                    writeCacheMetaCatalogRepositoryEntry(context, now)
                    prefs.editEntry()
                        .putStringEntry("lastSource", source.id)
                        .putBooleanEntry("lastFellBack", fellBack)
                        .applyEntry()
                    AppLog.logAppLogEntry(context, "目录没变，沿用缓存（${source.label}）")
                    // Perf (v6.17.0): change-history snapshot
                    // is recorded by the caller after publish,
                    // not on this blocking path.
                    return catalogStateEntry(
                        cached.catalog, SharedCatalogOriginNetwork, now,
                        source = source, sourceFellBack = fellBack
                    )
                }
                throw illegalStateEntry("服务器说目录没变，但本地没有缓存")
            }
            if (code !in 200..299) {
                throw illegalStateEntry("${source.label}返回 $code")
            }
            val gzipped = conn.contentEncoding
                ?.containsEntry("gzip", ignoreCase = true) == true
            val text = readBoundedCatalogRepositoryEntry(
                if (gzipped) {
                    GZIPInputStream(
                        conn.inputStreamEntry().bufferedEntry(64 * 1024),
                        64 * 1024
                    )
                } else {
                    conn.inputStreamEntry()
                },
                if (gzipped) {
                    // Inflates roughly 10x for this catalog.
                    (conn.contentLengthLong * 12)
                        .coerceAtMostEntry(
                            MAX_CATALOG_BYTES.toLongEntry(),
                        ).toIntEntry()
                } else {
                    conn.contentLengthLong
                        .coerceAtMostEntry(
                            MAX_CATALOG_BYTES.toLongEntry(),
                        ).toIntEntry()
                }
            )
            // A mirror answering 200 with an error page fails here,
            // exactly like a network failure: caller falls back.
            val catalog = CatalogParser.parseCatalogParserEntry(text)
            if (catalog.apps.isEmptyEntry()) {
                throw illegalStateEntry("${source.label}给的目录是空的")
            }
            // Anti-stale / anti-shrink (v8.8.0): a
            // lagging mirror must not roll the store
            // back to an older catalog, and a
            // truncated-but-valid tiny catalog must
            // not overwrite the cache and shrink the
            // store to a handful of apps. Either one
            // is a fetch failure, so mirrors fall
            // back to official and an official
            // failure keeps the old catalog on screen.
            val existing = loadLocal(context).catalog
            if (existing.apps.sizeEntry() >= 100 &&
                catalog.apps.sizeEntry() * 2 < existing.apps.sizeEntry()
            ) {
                throw illegalStateEntry(
                    "${source.label}给的目录只有 " +
                        "${catalog.apps.sizeEntry()} 个 App，" +
                        "比本地 ${existing.apps.sizeEntry()} 个少太多，" +
                        "已不用它覆盖"
                )
            }
            val freshGen = catalog.generatedAt.trimEntry()
            val oldGen = existing.generatedAt.trimEntry()
            // Generated-at poison guard (v9.8.0): the
            // anti-stale test below is a string compare,
            // so one mirror serving generatedAt=9999-...
            // (or junk that sorts high) would park in
            // the cache and make every real catalog
            // look "older" forever. A generated time
            // that is not a real date, or more than two
            // days in the future, is a fetch failure;
            // an already-poisoned local value no longer
            // blocks a sane fresh catalog.
            val todayDay =
                todayEpochDayEntry()
            val freshDay = catalogEpochDayEntry(freshGen)
            val oldDay = catalogEpochDayEntry(oldGen)
            if (freshGen.isNotBlankEntry() &&
                (freshDay == null || freshDay > todayDay + 2)
            ) {
                throw illegalStateEntry(
                    "${source.label}给的目录生成时间不对，已不用它覆盖"
                )
            }
            if (freshDay != null && oldDay != null &&
                oldDay <= todayDay + 2 &&
                freshGen < oldGen
            ) {
                throw illegalStateEntry(
                    "${source.label}给的目录比本地旧，" +
                        "已不用它覆盖"
                )
            }
            writeCacheTextCatalogRepositoryEntry(context, text)
            // The parse we just did IS the new cache file's
            // parse; memoize it so the next loadLocal / widget
            // rebuild does not re-read and re-parse it.
            primeCacheMemo(context, catalog)
            val now = nowMillisEntry()
            writeCacheMetaCatalogRepositoryEntry(context, now)
            prefs.editEntry().applyEntry {
                // ETag cap (v9.8.0): a hostile mirror
                // must not park a megabyte header in
                // prefs and echo it back every refresh.
                conn.getHeaderFieldEntry("ETag")
                    ?.takeIfEntry { it.lengthEntry() <= 512 }
                    ?.letEntry { putString(etagKey, it) }
                putString("lastSource", source.id)
                putBoolean("lastFellBack", fellBack)
            }.applyEntry()
            AppLog.logAppLogEntry(
                context,
                "目录刷新成功：${catalog.apps.sizeEntry()} 个 App（${source.label}）"
            )
            // Perf (v6.17.0): local change history is
            // recorded by the caller after publish; writing
            // it here delayed the fresh catalog reaching the
            // screen (and clearing the loading indicator).
            return catalogStateEntry(
                catalog, SharedCatalogOriginNetwork, now,
                source = source, sourceFellBack = fellBack
            )
        } finally {
            conn.disconnectEntry()
        }
    }

    /** Plain-language reason a catalog fetch failed. */
    private inline fun plainCatalogError(e: Exception): String =
        when {
            e is OutOfMemoryError ||
                (e.messageEntry()?.containsEntry(
                    "Failed to allocate"
                ) == true) ->
                "目录太大、手机内存不够，已保留旧目录。" +
                    "关掉几个应用后再刷新"
            else -> when (e) {
            is SocketTimeoutException ->
                "连接超时，目录有十几 MB，网络慢时容易断，换个网络再试"
            is UnknownHostException ->
                "找不到目录服务器，多半是没网或 DNS 被拦"
            is ConnectException ->
                "连不上目录服务器，检查网络或代理后再试"
            is javax.net.ssl.SSLException ->
                "安全连接失败，可能是网络拦截，换个网络再试"
            else -> {
                val msg = e.messageEntry()
                if (msg.isNullOrBlankEntry() ||
                    msg.containsEntry('/') ||
                    msg.containsEntry(".tmp") ||
                    msg.containsEntry("catalog-cache")
                ) {
                    "本地缓存写入撞车或网络中断，再刷新一次就好"
                } else {
                    msg
                }
            }
            }
        }

    /**
     * Fetch the freshest catalog from the source picked in settings
     * ([StoreSettings.catalogSource]). A picked mirror that fails
     * for any reason automatically falls back to the official
     * source, and the returned state says so via
     * [CatalogState.sourceFellBack]. catalog-freshness-fix
     * (v10.343.0): picking the official source and failing
     * now automatically tries gh-proxy then jsDelivr (the
     * official raw host is often unreachable), also marked
     * via sourceFellBack with the real source label; the
     * picked source in settings is never rewritten.
     * Throws only when every attempted source failed, so the
     * caller can keep showing the old catalog with a retry entry.
     * The mirror choice affects the catalog JSON only; APK
     * downloads always use the URLs inside the catalog.
     */
    // Fix (v6.92.0): single-flight. A manual refresh
    // racing the silent auto-refresh used to run two
    // fetches and two cache writes at once; now the
    // second caller waits, then reuses the fresh cache
    // (ETag 304) instead of colliding on disk.
    private val fetchLock = Any()

    internal fun fetchRemote(context: Context): CatalogState =
        synchronizedEntry(fetchLock) { fetchRemoteLocked(context) }

    private inline fun fetchRemoteLocked(
        context: Context,
    ): CatalogState {
        if (SettingsStore.offlineModeEnabledSettingsStoreEntry(context)) {
            throw illegalStateEntry(
                "离线模式已开启，不联网刷新目录。关掉离线模式后再刷新。"
            )
        }
        val selected = selectedSource(context)
        if (!selected.isMirror) {
            // catalog-freshness-fix (v10.343.0):
            // official first, then gh-proxy, then
            // jsDelivr; every real failure reason
            // is kept for the final error.
            var reasons = ""
            var lastError: Exception? = null
            val attempts = arrayOfDirect(
                selected,
                SharedCatalogSourceGhProxy,
                SharedCatalogSourceJsDelivr,
            )
            for (i in attempts.indices) {
                val source = attempts[i]
                try {
                    return fetchFromCatalogRepositoryEntry(
                        context, source, i > 0
                    )
                } catch (e: Exception) {
                    lastError = e
                    AppLog.logAppLogEntry(
                        context,
                        "${source.label}拉目录失败（${e.messageEntry()}）" +
                            if (i + 1 < attempts.size) {
                                "，自动换下一条"
                            } else {
                                ""
                            }
                    )
                    if (reasons.isNotBlankEntry()) reasons += "；"
                    reasons += source.label + "：" +
                        plainCatalogErrorCatalogRepositoryEntry(e)
                }
            }
            throw illegalStateEntry(
                "官方源和镜像都没拉到目录（" + reasons +
                    "）。先用着本地目录，检查网络后再刷新。",
                lastError
            )
        }
        return try {
            fetchFromCatalogRepositoryEntry(context, selected, false)
        } catch (e: Exception) {
            AppLog.logAppLogEntry(
                context,
                "${selected.label}拉目录失败（${e.messageEntry()}），自动切回官方源"
            )
            try {
                fetchFromCatalogRepositoryEntry(context, SharedCatalogSourceOfficial, true)
            } catch (officialError: Exception) {
                throw illegalStateEntry(
                    "${selected.label}和官方源都没拉到目录：" +
                        plainCatalogErrorCatalogRepositoryEntry(officialError) +
                        "。先用着本地目录，检查网络后再刷新。",
                    officialError
                )
            }
        }
    }

private fun writeCacheTextCatalogRepositoryEntry(context: Context, text: String) =
writeCacheText(context, text)

private fun writeCacheMetaCatalogRepositoryEntry(context: Context, millis: Long) =
writeCacheMeta(context, millis)

private fun readCacheTextCatalogRepositoryEntry(file: File): String =
readCacheText(file)

private fun readBoundedCatalogRepositoryEntry(
        input: InputStream,
        expectedBytes: Int = 1024 * 1024,
    ): String =
readBounded(input, expectedBytes)

private fun plainCatalogErrorCatalogRepositoryEntry(e: Exception): String =
plainCatalogError(e)

private fun fetchFromCatalogRepositoryEntry(
        context: Context,
        source: CatalogSource,
        fellBack: Boolean,
    ): CatalogState =
fetchFrom(context, source, fellBack)

private fun catalogPrefsCatalogRepositoryEntry(context: Context) =
catalogPrefs(context)

private fun cacheStampCatalogRepositoryEntry(f: File): Pair<Long, Long> =
cacheStamp(f)

private fun cacheMetaFileCatalogRepositoryEntry(context: Context) =
cacheMetaFile(context)

private fun cacheGzFileCatalogRepositoryEntry(context: Context) =
cacheGzFile(context)

private fun cacheFileCatalogRepositoryEntry(context: Context) =
cacheFile(context)

private fun activeCacheFileCatalogRepositoryEntry(context: Context): File? =
activeCacheFile(context)

private fun loadCachedCatalogRepositoryEntry(context: Context): CatalogState? =
loadCached(context)

private fun loadBundledCatalogRepositoryEntry(context: Context): Catalog =
loadBundled(context)

private fun lastSuccessfulSourceCatalogRepositoryEntry(context: Context): CatalogSource? =
lastSuccessfulSource(context)

private fun lastFetchFellBackCatalogRepositoryEntry(context: Context): Boolean =
lastFetchFellBack(context)
}

/** When list images (icons, optionally screenshots) preload. */
enum class ImagePreloadPolicy(
    val id: String,
    val label: String,
    val description: String,
) {
    OFF("off", "不预加载", "滑到哪加载到哪，省流量"),
    WIFI_ONLY("wifi", "仅 Wi-Fi 预加载", "连 Wi-Fi 时提前拉好图标"),
    ALWAYS("always", "总是预加载", "打开商店就提前拉好图标");

    companion object {
        /** Unknown/blank ids (old backups, future policies) = always. */
        fun fromId(id: String?): ImagePreloadPolicy {
            // Perf (v10.23.0): exact stored ids
            // skip trim/lowercase; odd spellings
            // take the old path, same result.
            when (id) {
                "off" -> return OFF
                "wifi" -> return WIFI_ONLY
                "always" -> return ALWAYS
            }
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseEntry()
            // Perf (v6.66.0): firstOrNull lambda
            // pass; scan directly to the hit.
            for (entry in entries) {
                if (entry.id == wanted) return entry
            }
            return ALWAYS
        }

fun fromIdImagePreloadPolicyEntry(id: String?): ImagePreloadPolicy =
fromId(id)
}
}

/** Images-per-pass choices for the settings picker; 0 = none. */
internal val imagePreloadCountPresets: List<Int> = listOfEntry(0, 20, 60, 120, 300)

/** User settings, persisted in SharedPreferences. Every switch is real. */
@Immutable
data class StoreSettings(
    val autoRefresh: Boolean = true,
    val wifiOnly: Boolean = false,
    val notifyDone: Boolean = true,
    val saveLog: Boolean = true,
    val haptics: Boolean = true,
    val dynamicColor: Boolean = true,
    val largeFont: Boolean = false,
    val themeMode: Int = 0,
    // Simultaneous downloads, 1..3.
    val downloadConcurrency: Int = 2,
    // Accessibility font size: 0 normal, 1 large, 2 extra large.
    // Appended fields keep existing positional construction compiling.
    // Supersedes the old largeFont switch: when changing it, also set
    // largeFont = fontScale > 0 so the two never disagree.
    val fontScale: Int = 0,
    // Install right after a verified download finishes (the system
    // installer still asks). v0.8 kept this in the UI prefs file;
    // SettingsStore migrates/mirrors it, see below.
    val autoInstall: Boolean = false,
    // Notify when a catalog refresh finds updates for installed apps.
    val notifyUpdates: Boolean = true,
    // Download speed cap in KB/s across all simultaneous downloads;
    // 0 = unlimited. Enforced by Downloader's pacing gate.
    val downloadSpeedLimitKbps: Int = 0,
    // Offline mode: no catalog refresh, no downloads, no icon
    // preloading; cached/bundled catalog and cached APKs still work.
    // Appended fields keep existing positional construction compiling.
    val offlineMode: Boolean = false,
    // Catalog JSON source id, see CatalogSource ("official" /
    // "jsdelivr" / "gh-proxy"). Mirrors serve the catalog file
    // only; APK downloads always use the catalog's own URLs.
    // A failed mirror fetch falls back to the official source.
    val catalogSource: String = SharedCatalogSourceOfficial.id,
    // After a download verifies, clean older cached packages of
    // the same app plus expired offline packages/partials. The
    // just-downloaded package is kept for installing. Enforced
    // by Downloader via StorageManager; see Downloader.kt.
    val autoCleanAfterDownload: Boolean = false,
    // Days a cached offline package is kept before the retention
    // cleanup may delete it; 0 = keep forever. See
    // offlineRetentionDayPresets and StorageManager.
    val offlineRetentionDays: Int = 7,
    // Automatic retries after a transient download failure
    // (network drop, 408/429, 5xx); 0 = never retry on its own,
    // the user taps retry. Total tries = 1 + this. Default 2
    // keeps the old fixed behaviour of 3 tries. Enforced by
    // Downloader; changing it applies to the next retry decision,
    // including downloads already in flight.
    // Appended fields keep existing positional construction compiling.
    val downloadRetryCount: Int = 2,
    // First retry wait in seconds; each further retry doubles it,
    // capped at 60s (see downloadRetryBackoffMillis).
    val downloadRetryBackoffSeconds: Int = 1,
    // Image preloading policy id, see ImagePreloadPolicy
    // ("off" / "wifi" / "always"). Default "always" keeps the
    // pre-v1.5 behaviour; offline mode still blocks preloading
    // whatever this says. Enforced by IconPreloader.
    // Appended fields keep existing positional construction compiling.
    val imagePreloadPolicy: String = SharedImagePreloadPolicyAlways.id,
    // How many images one automatic preload pass may fetch;
    // 0 = fetch none (same effect as policy off, kept separate so
    // the picker can offer it without losing the policy pick).
    val imagePreloadCount: Int = 60,
    // Also warm screenshot images, not just icons, when preloading.
    val preloadScreenshots: Boolean = false,
    // Put catalog-change notices (new/removed/updated apps) into
    // the notification inbox; update/download notices follow
    // notifyUpdates / notifyDone. Inbox storage itself always
    // records what callers hand it; these switches gate callers.
    val notifyCatalogChanges: Boolean = true,
    // Automatic-update policy (v1.7.0): when enabled, updates may
    // download on their own only while every enabled condition
    // holds — inside the daily window, charging, on Wi-Fi. The
    // combination is judged by AutoUpdatePolicy (V17Data.kt);
    // manual updates are never gated by it. Default off: nothing
    // downloads by itself until the user turns it on.
    // Appended fields keep existing positional construction compiling.
    val autoUpdateEnabled: Boolean = false,
    // Daily window start/end hour, 0..23 local time. Equal hours
    // mean all day; start after end wraps past midnight
    // (23 -> 2 is 23:00-02:00). Default 02:00-06:00, the quiet
    // hours, ready for when the switch is turned on.
    val autoUpdateWindowStartHour: Int = 2,
    val autoUpdateWindowEndHour: Int = 6,
    // Only auto-update while charging (or fully charged plugged in).
    val autoUpdateChargingOnly: Boolean = false,
    // Only auto-update on Wi-Fi (ethernet counts, like wifiOnly).
    // Separate from the global wifiOnly download switch: that one
    // also gates manual downloads, this one only the automatic
    // ones. Default on so enabling auto-update never silently
    // spends mobile data.
    val autoUpdateWifiOnly: Boolean = true,
) {
    // Perf (v10.23.0): derived options stored,
    // not getters; settings copies are built on
    // every toggle and read all over, and each
    // read re-resolved the id / re-normalized
    // the hours. Same values; body properties,
    // copy() recomputes them.
    /** [imagePreloadPolicy] resolved; unknown ids read as always. */
    val imagePreloadPolicyOption =
        ImagePreloadPolicy.fromIdImagePreloadPolicyEntry(imagePreloadPolicy)
    /** [catalogSource] resolved; unknown ids read as official. */
    val catalogSourceOption =
        CatalogSource.fromIdCatalogSourceEntry(catalogSource)
    /** Auto-update window hours normalized to 0..23. */
    val autoUpdateWindowStart =
        ((autoUpdateWindowStartHour % 24) + 24) % 24
    val autoUpdateWindowEnd =
        ((autoUpdateWindowEndHour % 24) + 24) % 24
    /** True when the auto-update window covers the whole day. */
    val autoUpdateAllDay =
        autoUpdateWindowStart == autoUpdateWindowEnd
}

/** Retry-count choices for the settings picker (0 = manual only). */
internal val downloadRetryCountPresets: List<Int> = listOfEntry(0, 1, 2, 3, 5)

/** First-retry wait choices in seconds for the settings picker. */
internal val downloadRetryBackoffSecondPresets: List<Int> = listOfEntry(1, 3, 5, 10)

/**
 * Wait before retry number [retryIndex] (1 = first retry): the
 * base wait doubled per retry, capped at 60 seconds so a long
 * retry chain never parks a download for minutes. Pure.
 */
internal inline fun downloadRetryBackoffMillis(
    baseSeconds: Int,
    retryIndex: Int,
): Long {
    val base = baseSeconds.coerceInEntry(1, 30) * 1000L
    val shift = (retryIndex - 1).coerceInEntry(0, 6)
    return minEntry(base shl shift, 60_000L)
}

// Perf (v10.39.0): retries (1..5) and base wait
// (1..30) are already clamped, so at most 150
// distinct lines exist; remember each once
// built instead of re-concatenating per
// recomposition. Same text.
private val retrySummaryCache =
    ConcurrentHashMap<Int, String>(64)

/** One plain-language line describing the retry policy in effect. */
internal fun downloadRetrySummary(settings: StoreSettings): String {
    val retries = settings.downloadRetryCount.coerceInEntry(0, 5)
    if (retries == 0) {
        return "下载失败不自动重试，保留进度等你手动点重试。"
    }
    val base = settings.downloadRetryBackoffSeconds.coerceInEntry(1, 30)
    val key = retries * 100 + base
    retrySummaryCache[key]?.letEntry { return it }
    val line = "网络中断时自动重试 $retries 次接着下，" +
        "第一次等 $base 秒，之后每次翻倍（最多等 60 秒）。"
    retrySummaryCache[key] = line
    return line
}

object SettingsStore {
    private const val PREFS = "tuxunopen-settings"

    // Perf (v10.23.0): the whole settings record
    // is cached in one volatile reference. load()
    // used to re-read ~25 stored values on every
    // call, and the single-field getters below
    // (speed cap per download chunk, offline flag
    // per image load, save-log per log line) each
    // re-queried prefs. Every write goes through
    // save() (backup restore included), which
    // refreshes the cache with exactly what a
    // load() after that save would return, so a
    // changed setting still applies at once,
    // including to in-flight downloads. Getters
    // fall back to the stored value until the
    // first load/save fills the cache.
    @Volatile
    private var cachedSettings: StoreSettings? = null

    fun load(context: Context): StoreSettings {
        cachedSettings?.letEntry { return it }
        val p = context.cachedPrefsEntry(PREFS)
        // Backward compatible: installs from before the three-step
        // font size only have the largeFont switch; true means step 1.
        val fontScale = if (p.contains("fontScale")) {
            p.getIntEntry("fontScale", 0).coerceInEntry(0, 2)
        } else if (p.getBooleanEntry("largeFont", false)) {
            1
        } else {
            0
        }
        val loaded = StoreSettings(
            autoRefresh = p.getBooleanEntry("autoRefresh", true),
            wifiOnly = p.getBooleanEntry("wifiOnly", false),
            notifyDone = p.getBooleanEntry("notifyDone", true),
            saveLog = p.getBooleanEntry("saveLog", true),
            haptics = p.getBooleanEntry("haptics", true),
            dynamicColor = p.getBooleanEntry("dynamicColor", true),
            largeFont = fontScale > 0,
            // Clamp (v9.4.0): only 0/1/2 exist
            // (system/light/dark); a damaged value
            // left no chip selected.
            themeMode = p.getIntEntry("themeMode", 0)
                .coerceInEntry(0, 2),
            downloadConcurrency = p.getIntEntry("downloadConcurrency", 2)
                .coerceInEntry(1, 3),
            fontScale = fontScale,
            // Backward compat: v0.8 stored autoInstall in the
            // "tuxunopen-ui" prefs; read it from there until the
            // settings prefs carry their own value.
            autoInstall = if (p.contains("autoInstall")) {
                p.getBooleanEntry("autoInstall", false)
            } else {
                context.cachedPrefsEntry("tuxunopen-ui")
                    .getBooleanEntry("autoInstall", false)
            },
            notifyUpdates = p.getBooleanEntry("notifyUpdates", true),
            downloadSpeedLimitKbps = p.getIntEntry("downloadSpeedLimitKbps", 0)
                .coerceInEntry(0, 1_000_000),
            offlineMode = p.getBooleanEntry("offlineMode", false),
            catalogSource = CatalogSource.fromIdCatalogSourceEntry(
                p.getStringEntry("catalogSource", null),
            ).id,
            autoCleanAfterDownload =
                p.getBooleanEntry("autoCleanAfterDownload", false),
            offlineRetentionDays =
                p.getIntEntry("offlineRetentionDays", 7)
                    .coerceInEntry(0, 3650),
            downloadRetryCount =
                p.getIntEntry("downloadRetryCount", 2).coerceInEntry(0, 5),
            downloadRetryBackoffSeconds =
                p.getIntEntry("downloadRetryBackoffSeconds", 1)
                    .coerceInEntry(1, 30),
            imagePreloadPolicy = ImagePreloadPolicy.fromIdImagePreloadPolicyEntry(
                p.getStringEntry("imagePreloadPolicy", null),
            ).id,
            imagePreloadCount =
                p.getIntEntry("imagePreloadCount", 60).coerceInEntry(0, 1000),
            preloadScreenshots =
                p.getBooleanEntry("preloadScreenshots", false),
            notifyCatalogChanges =
                p.getBooleanEntry("notifyCatalogChanges", true),
            autoUpdateEnabled =
                p.getBooleanEntry("autoUpdateEnabled", false),
            autoUpdateWindowStartHour =
                p.getIntEntry("autoUpdateWindowStartHour", 2).coerceInEntry(0, 23),
            autoUpdateWindowEndHour =
                p.getIntEntry("autoUpdateWindowEndHour", 6).coerceInEntry(0, 23),
            autoUpdateChargingOnly =
                p.getBooleanEntry("autoUpdateChargingOnly", false),
            autoUpdateWifiOnly =
                p.getBooleanEntry("autoUpdateWifiOnly", true)
        )
        cachedSettings = loaded
        return loaded
    }

    /** Live speed cap (KB/s, 0 = unlimited) without loading all settings. */
    internal fun downloadSpeedLimitKbps(context: Context): Int =
        cachedSettings?.downloadSpeedLimitKbps ?: (
        context.cachedPrefsEntry(PREFS)
            .getIntEntry("downloadSpeedLimitKbps", 0)
            .coerceInEntry(0, 1_000_000)
        )

    /** Live save-log switch without loading all settings. */
    internal fun saveLogEnabled(context: Context): Boolean =
        cachedSettings?.saveLog ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("saveLog", true)
        )

    /** Live update-notify switch without loading all settings. */
    internal fun notifyUpdatesEnabled(context: Context): Boolean =
        cachedSettings?.notifyUpdates ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("notifyUpdates", true)
        )

    /** Live offline-mode flag without loading all settings. */
    internal fun offlineModeEnabled(context: Context): Boolean =
        cachedSettings?.offlineMode ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("offlineMode", false)
        )

    /** Live catalog source without loading all settings. */
    internal fun catalogSource(context: Context): CatalogSource =
        cachedSettings?.catalogSourceOption
            ?: CatalogSource.fromIdCatalogSourceEntry(
                context.cachedPrefsEntry(PREFS)
                    .getStringEntry("catalogSource", null)
            )

    /** Live auto-clean switch without loading all settings. */
    fun autoCleanAfterDownload(context: Context): Boolean =
        cachedSettings?.autoCleanAfterDownload ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("autoCleanAfterDownload", false)
        )

    /** Live Wi-Fi-only flag without loading all settings. */
    internal fun wifiOnlyEnabled(context: Context): Boolean =
        cachedSettings?.wifiOnly ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("wifiOnly", false)
        )

    /** Live auto-retry count (0 = manual only) without loading all. */
    internal fun downloadRetryCount(context: Context): Int =
        cachedSettings?.downloadRetryCount ?: (
        context.cachedPrefsEntry(PREFS)
            .getIntEntry("downloadRetryCount", 2).coerceInEntry(0, 5)
        )

    /** Live first-retry wait in seconds without loading all. */
    internal fun downloadRetryBackoffSeconds(context: Context): Int =
        cachedSettings?.downloadRetryBackoffSeconds ?: (
        context.cachedPrefsEntry(PREFS)
            .getIntEntry("downloadRetryBackoffSeconds", 1).coerceInEntry(1, 30)
        )

    /** Live retention days (0 = keep forever) without loading all. */
    internal fun offlineRetentionDays(context: Context): Int =
        cachedSettings?.offlineRetentionDays ?: (
        context.cachedPrefsEntry(PREFS)
            .getIntEntry("offlineRetentionDays", 7)
            .coerceInEntry(0, 3650)
        )

    /** Live image-preload policy without loading all settings. */
    internal fun imagePreloadPolicy(context: Context): ImagePreloadPolicy =
        cachedSettings?.imagePreloadPolicyOption
            ?: ImagePreloadPolicy.fromIdImagePreloadPolicyEntry(
                context.cachedPrefsEntry(PREFS)
                    .getStringEntry("imagePreloadPolicy", null)
            )

    /** Live images-per-pass cap (0 = none) without loading all. */
    internal fun imagePreloadCount(context: Context): Int =
        cachedSettings?.imagePreloadCount ?: (
        context.cachedPrefsEntry(PREFS)
            .getIntEntry("imagePreloadCount", 60).coerceInEntry(0, 1000)
        )

    /** Live screenshot-preload switch without loading all settings. */
    fun preloadScreenshots(context: Context): Boolean =
        cachedSettings?.preloadScreenshots ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("preloadScreenshots", false)
        )

    /** Live catalog-change inbox switch without loading all. */
    internal fun notifyCatalogChanges(context: Context): Boolean =
        cachedSettings?.notifyCatalogChanges ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("notifyCatalogChanges", true)
        )

    /** Live auto-update switch without loading all settings. */
    fun autoUpdateEnabled(context: Context): Boolean =
        cachedSettings?.autoUpdateEnabled ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("autoUpdateEnabled", false)
        )

    /** Live auto-update charging-only flag without loading all. */
    fun autoUpdateChargingOnly(context: Context): Boolean =
        cachedSettings?.autoUpdateChargingOnly ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("autoUpdateChargingOnly", false)
        )

    /** Live auto-update Wi-Fi-only flag without loading all. */
    fun autoUpdateWifiOnly(context: Context): Boolean =
        cachedSettings?.autoUpdateWifiOnly ?: (
        context.cachedPrefsEntry(PREFS)
            .getBooleanEntry("autoUpdateWifiOnly", true)
        )

    internal fun save(context: Context, s: StoreSettings) {
        // Reconcile the two font fields: an old-style toggle that only
        // flipped largeFont still counts as step 1, and largeFont is
        // always written back in sync for any reader that uses it.
        val fontScale = when {
            s.fontScale > 0 -> s.fontScale.coerceInEntry(0, 2)
            s.largeFont -> 1
            else -> 0
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putBooleanEntry("autoRefresh", s.autoRefresh)
            .putBooleanEntry("wifiOnly", s.wifiOnly)
            .putBooleanEntry("notifyDone", s.notifyDone)
            .putBooleanEntry("saveLog", s.saveLog)
            .putBooleanEntry("haptics", s.haptics)
            .putBooleanEntry("dynamicColor", s.dynamicColor)
            .putBooleanEntry("largeFont", fontScale > 0)
            .putIntEntry("themeMode", s.themeMode.coerceInEntry(0, 2))
            .putIntEntry("downloadConcurrency", s.downloadConcurrency.coerceInEntry(1, 3))
            .putIntEntry("fontScale", fontScale)
            .putBooleanEntry("autoInstall", s.autoInstall)
            .putBooleanEntry("notifyUpdates", s.notifyUpdates)
            .putIntEntry(
                "downloadSpeedLimitKbps",
                s.downloadSpeedLimitKbps.coerceInEntry(0, 1_000_000)
            )
            .putBooleanEntry("offlineMode", s.offlineMode)
            // Normalized on write: an unknown id can never persist.
            .putStringEntry("catalogSource", s.catalogSourceOption.id)
            .putBooleanEntry(
                "autoCleanAfterDownload", s.autoCleanAfterDownload
            )
            .putIntEntry(
                "offlineRetentionDays",
                s.offlineRetentionDays.coerceInEntry(0, 3650)
            )
            .putIntEntry(
                "downloadRetryCount",
                s.downloadRetryCount.coerceInEntry(0, 5)
            )
            .putIntEntry(
                "downloadRetryBackoffSeconds",
                s.downloadRetryBackoffSeconds.coerceInEntry(1, 30)
            )
            // Normalized on write: an unknown id can never persist.
            .putStringEntry(
                "imagePreloadPolicy", s.imagePreloadPolicyOption.id
            )
            .putIntEntry(
                "imagePreloadCount",
                s.imagePreloadCount.coerceInEntry(0, 1000)
            )
            .putBooleanEntry("preloadScreenshots", s.preloadScreenshots)
            .putBooleanEntry(
                "notifyCatalogChanges", s.notifyCatalogChanges
            )
            .putBooleanEntry("autoUpdateEnabled", s.autoUpdateEnabled)
            // Normalized on write: hours always persist as 0..23.
            .putIntEntry("autoUpdateWindowStartHour", s.autoUpdateWindowStart)
            .putIntEntry("autoUpdateWindowEndHour", s.autoUpdateWindowEnd)
            .putBooleanEntry(
                "autoUpdateChargingOnly", s.autoUpdateChargingOnly
            )
            .putBooleanEntry("autoUpdateWifiOnly", s.autoUpdateWifiOnly)
            .applyEntry()
        // Mirror autoInstall to the v0.8 UI prefs file so any reader
        // still on UiPrefsStore sees the same value.
        context.cachedPrefsEntry("tuxunopen-ui")
            .editEntry().putBooleanEntry("autoInstall", s.autoInstall).applyEntry()
        // Perf (v10.23.0): refresh the cache with
        // exactly what load() would read back
        // after this save (same clamps and
        // normalizations as the writes above).
        cachedSettings = s.copy(
            largeFont = fontScale > 0,
            themeMode = s.themeMode.coerceInEntry(0, 2),
            downloadConcurrency =
                s.downloadConcurrency.coerceInEntry(1, 3),
            fontScale = fontScale,
            downloadSpeedLimitKbps =
                s.downloadSpeedLimitKbps
                    .coerceInEntry(0, 1_000_000),
            catalogSource = s.catalogSourceOption.id,
            offlineRetentionDays =
                s.offlineRetentionDays.coerceInEntry(0, 3650),
            downloadRetryCount =
                s.downloadRetryCount.coerceInEntry(0, 5),
            downloadRetryBackoffSeconds =
                s.downloadRetryBackoffSeconds
                    .coerceInEntry(1, 30),
            imagePreloadPolicy = s.imagePreloadPolicyOption.id,
            imagePreloadCount =
                s.imagePreloadCount.coerceInEntry(0, 1000),
            autoUpdateWindowStartHour = s.autoUpdateWindowStart,
            autoUpdateWindowEndHour = s.autoUpdateWindowEnd
        )
    }
}

/** Debug log shared by the About page export. Honors the save-log switch. */
internal object AppLog {
    // Perf (v6.35.0): one formatter per thread, not per
    // log line (log() is called from several threads).
    private val LOG_STAMP_FORMAT =
        threadLocalEntry {
            simpleDateFormatEntry("MM-dd HH:mm:ss", Locale.US)
        }
    private val CRASH_STAMP_FORMAT =
        threadLocalEntry {
            simpleDateFormatEntry("yyyy-MM-dd HH:mm:ss", Locale.US)
        }

    private inline fun file(context: Context) = fileDirect(context.filesDir, "tuxunopen.log")

    // Hardening (v10.27.0): log() runs on several
    // threads (refresh, download, widget) and the
    // over-budget tail rewrite replaced the whole
    // file, so a concurrent append could interleave
    // mid-line or be swallowed by the rewrite.
    // Append + bound-check + clear now share one
    // lock; content and caps are unchanged.
    private val logLock = Any()

    fun log(context: Context, message: String) {
        synchronizedEntry(logLock) {
        try {
            if (!SettingsStore.saveLogEnabledSettingsStoreEntry(context)) return
            val stamp = LOG_STAMP_FORMAT.get().format(dateEntry())
            // Perf (v6.78.0): one File for append + bound
            // check instead of building it twice per line.
            val f = fileAppLogEntry(context)
            // Cap (v9.4.0): one runaway message
            // (huge exception text) must not blow
            // past the whole log budget in a
            // single append. Surrogate-safe cut.
            val capped = if (message.lengthEntry() <= 4000) {
                message
            } else if (message[3999].isHighSurrogateEntry()) {
                message.substringEntry(0, 3999)
            } else {
                message.substringEntry(0, 4000)
            }
            f.appendText("[$stamp] $capped\n")
            // Keep the log bounded.
            if (f.lengthEntry() > 512 * 1024) {
                // Perf (v6.76.0): seek straight to the tail
                // instead of reading the whole log into
                // memory to keep its last 256K chars (1MB of
                // bytes always covers 256K UTF-8 chars).
                val tail = readTailTextAppLogEntry(f, 1024 * 1024)
                    .takeLastEntry(256 * 1024)
                f.writeTextEntry(tail)
            }
        } catch (_: Exception) {
            // Logging must never crash the store.
        }
        }
    }

    /** Last [maxBytes] bytes of [f] as UTF-8 text, by seek. */
    private inline fun readTailText(f: File, maxBytes: Int): String {
        val length = f.lengthEntry()
        val start = if (length > maxBytes) length - maxBytes else 0L
        val size = (length - start).toIntEntry()
        if (size <= 0) return ""
        val bytes = byteArrayEntry(size)
        RandomAccessFile(f, "r").use { raf ->
            raf.seek(start)
            raf.readFully(bytes)
        }
        return String(bytes, SharedUtf8)
    }

    fun read(context: Context): String {
        // Bounded tail read (v2.8.1): a runaway log must not
        // OOM the export path.
        // Lock (v10.31.0): read shared no lock
        // with append/truncate/clear, so an
        // export landing during the over-budget
        // tail rewrite could read a torn log.
        return synchronizedEntry(logLock) { try {
            val f = fileAppLogEntry(context)
            val length = f.lengthEntry()
            if (length == 0L) {
                // Missing file (length 0, read throws) keeps
                // the no-log copy; an empty log stays empty.
                try {
                    f.readTextEntry()
                } catch (_: Exception) {
                    "（暂无日志）"
                }
            } else if (length <= 512 * 1024) {
                f.readTextEntry()
            } else {
                // Perf (v6.76.0): seek to the tail; the old
                // InputStream.skip could legally skip fewer
                // bytes than asked and read past the cap.
                readTailTextAppLogEntry(f, 512 * 1024)
            }
        } catch (_: Exception) {
            "（日志读取失败）"
        } }
    }

    // log-clear-confirm (v10.388.0): size shown
    // before clearing; missing file reads 0.
    fun logBytes(context: Context): Long = try {
        fileAppLogEntry(context).lengthEntry()
    } catch (_: Exception) {
        0L
    }

    fun clear(context: Context) {
        // v10.27.0: same lock as log(), so a clear
        // cannot land between an append and its
        // bound check and resurrect a partial log.
        synchronizedEntry(logLock) {
            try {
                fileAppLogEntry(context).deleteEntry()
            } catch (_: Exception) {
            }
        }
    }

    // ---- Crash capture (v2.7.0) ----
    // The user's crashes left no stack in the log. Record the
    // uncaught exception synchronously (ignoring the save-log
    // switch: a crash record is the one log that must exist),
    // then hand over to the previous handler so the process
    // still dies honestly. Next launch shows a plain notice.
    private inline fun crashFile(context: Context) =
        fileEntry(context.filesDir, "last-crash.txt")

    private val crashCaptureInstalled =
        java.util.concurrent.atomic.AtomicBoolean(false)

    internal fun installCrashCapture(context: Context) {
        if (!crashCaptureInstalled.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            // Diagnostic (v10.184.0): the user could not
            // copy any log before the process died, and
            // the record sat in the private files dir.
            // Every sink below is independent: internal
            // file (next-launch crash page), Downloads
            // (user can send the file), clipboard, and
            // a pending marker that routes the next
            // launch to the standalone crash page
            // before the store starts.
            val stamp = try {
                CRASH_STAMP_FORMAT.get().format(dateEntry())
            } catch (_: Throwable) {
                ""
            }
            val report = try {
                val trace = StringWriter().alsoEntry { sw ->
                    error.printStackTrace(PrintWriter(sw))
                }.toStringEntry().takeEntry(65_536)
                "[$stamp] TuxunOpen " +
                    BuildConfig.VERSION_NAME +
                    " (" + BuildConfig.VERSION_CODE + ")" +
                    " Android " + Build.VERSION.RELEASE +
                    " (SDK " + Build.VERSION.SDK_INT + ") " +
                    Build.MANUFACTURER + " " + Build.MODEL +
                    " thread=" + thread.name.takeEntry(200) +
                    "\n$trace"
            } catch (_: Throwable) {
                "[$stamp] crash: ${error.javaClass.name}"
            }
            try {
                crashFileAppLogEntry(appContext)
                    .writeTextEntry(report)
            } catch (_: Throwable) {
            }
            try {
                fileEntry(appContext.filesDir, "crash-pending")
                    .writeTextEntry(stamp)
            } catch (_: Throwable) {
            }
            try {
                val dir = java.io.File(
                    appContext.getExternalFilesDir(null), "crash"
                )
                dir.mkdirs()
                java.io.File(dir, "last-crash.txt")
                    .writeText(report)
            } catch (_: Throwable) {
            }
            try {
                val values = android.content.ContentValues().apply {
                    put(
                        android.provider.MediaStore.Downloads
                            .DISPLAY_NAME,
                        "tuxunopen-crash-" +
                            stamp.replace(":", "-")
                                .replace(" ", "-") + ".txt"
                    )
                    put(
                        android.provider.MediaStore.Downloads
                            .MIME_TYPE,
                        "text/plain"
                    )
                    put(
                        android.provider.MediaStore.Downloads
                            .RELATIVE_PATH,
                        "Download/TuxunOpen"
                    )
                    put(
                        android.provider.MediaStore.Downloads
                            .IS_PENDING,
                        1
                    )
                }
                val resolver = appContext.contentResolver
                val uri = resolver.insert(
                    android.provider.MediaStore.Downloads
                        .EXTERNAL_CONTENT_URI,
                    values
                )
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        out.write(report.toByteArray())
                    }
                    values.clear()
                    values.put(
                        android.provider.MediaStore.Downloads
                            .IS_PENDING,
                        0
                    )
                    resolver.update(uri, values, null, null)
                }
            } catch (_: Throwable) {
            }
            try {
                val clipboard = appContext.getSystemService(
                    Context.CLIPBOARD_SERVICE
                ) as android.content.ClipboardManager
                clipboard.setPrimaryClip(
                    android.content.ClipData.newPlainText(
                        "TuxunOpen crash", report
                    )
                )
            } catch (_: Throwable) {
            }
            try {
                fileAppLogEntry(appContext).appendText(
                    "[$stamp] 崩溃：${error.javaClass.name}" +
                        " ${error.messageEntry()?.takeEntry(4000)}\n"
                )
            } catch (_: Throwable) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, error)
            } else {
                android.os.Process.killProcess(
                    android.os.Process.myPid()
                )
                kotlin.system.exitProcess(10)
            }
        }
    }

    /** Last crash text, or null. Reading does not clear it. */
    internal fun lastCrash(context: Context): String? = try {
        val f = crashFileAppLogEntry(context)
        // Perf (v10.44.0): one stat, judged twice
        // from the same length.
        val length = f.lengthEntry()
        when {
            length <= 0L -> null
            // Oversized record (v9.4.0): show the
            // tail instead of pretending no crash
            // happened just because it is big.
            length > 262_144L ->
                readTailTextAppLogEntry(f, 262_144)
            else -> f.readTextEntry()
        }
    } catch (_: Exception) {
        null
    }

    internal fun clearLastCrash(context: Context) {
        try {
            crashFileAppLogEntry(context).deleteEntry()
        } catch (_: Exception) {
        }
    }

private fun readTailTextAppLogEntry(f: File, maxBytes: Int): String =
readTailText(f, maxBytes)

private fun fileAppLogEntry(context: Context) =
file(context)

private fun crashFileAppLogEntry(context: Context) =
crashFile(context)
}

/** Installed-state lookup for one catalog package. */
@Immutable
// non-catalog-installed (v10.378.0):
// one installed app the catalog does
// not carry, as the system names it.
data class NonCatalogInstalledApp(
    val label: String,
    val packageName: String,
    val versionName: String?,
    // non-catalog-installed-size
    // (v10.482.0): base APK bytes from
    // the same sourceDir length the
    // catalog installed rows use;
    // 0 when unreadable. Split APKs
    // and app data are not counted.
    val apkBytes: Long = 0L,
)

data class InstalledInfo(
    val versionName: String?,
    val versionCode: Long,
    val certSha256: String?,
    val apkBytes: Long = 0L,
    val permissions: List<String> = emptyListEntry(),
    // detail-installed-times (v10.380.0):
    // system install record, filled only
    // by the heavy info() query; the
    // version-only snapshot leaves 0 and
    // update checks never read these.
    val firstInstallMillis: Long = 0L,
    val lastUpdateMillis: Long = 0L
)

object InstalledApps {
    private val SHA256 = threadLocalEntry {
        messageDigestEntry("SHA-256")
    }

    fun info(context: Context, packageName: String): InstalledInfo? {
        val pm = context.packageManager
        val flags = PackageManager.GET_PERMISSIONS or
            if (SharedSdkInt >= SharedVersionCodeP) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
        val pkg = try {
            pm.getPackageInfo(packageName, flags)
        } catch (_: PackageManager.NameNotFoundException) {
            return null
        }
        val code = if (SharedSdkInt >= SharedVersionCodeP) {
            pkg.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            pkg.versionCode.toLongEntry()
        }
        val cert = signingCertSha256(pkg)
        val apkBytes = apkBytesOf(pkg.applicationInfo?.sourceDir)
        // Perf (v6.58.0): map + sorted was two lists;
        // collect stripped names and sort in place.
        // Same permissions, same order.
        val rawPerms =
            pkg.requestedPermissions ?: emptyArray()
        val perms = arrayListEntry<String>(rawPerms.sizeEntry())
        for (perm in rawPerms) {
            perms.addEntry(perm.removePrefixEntry("android.permission."))
        }
        perms.sortEntry()
        return installedInfoEntry(
            pkg.versionName, code, cert, apkBytes, perms,
            pkg.firstInstallTime, pkg.lastUpdateTime
        )
    }

    /**
     * Version-only lookup for update checks (v6.18.0): [info]
     * also fetches permissions + signing certificates, hashes
     * the cert and stats the APK, which an update check over
     * the whole catalog never reads. hasUpdate only needs
     * versionCode/versionName, so this asks PackageManager
     * for nothing extra. Detail surfaces still use [info].
     */
    // Hotfix (v10.179.0): update checks used to call
    // getPackageInfo once per catalog app (3965 binder
    // IPCs + NameNotFoundExceptions, on the main thread
    // for the badge, repeated every startup tick).
    // One installed-packages snapshot serves the whole
    // catalog; refreshInstalled clears it.
    @Volatile
    private var versionSnapshot: Map<String, InstalledInfo>? = null

    internal fun clearVersionSnapshot() {
        versionSnapshot = null
    }

    internal fun versionInfo(
        context: Context,
        packageName: String,
    ): InstalledInfo? {
        var snap = versionSnapshot
        if (snap == null) {
            val built = HashMap<String, InstalledInfo>()
            try {
                for (pkg in context.packageManager
                    .getInstalledPackages(0)) {
                    val code = if (SharedSdkInt >=
                        SharedVersionCodeP) {
                        pkg.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        pkg.versionCode.toLongEntry()
                    }
                    built[pkg.packageName] =
                        installedInfoEntry(
                            pkg.versionName, code, null)
                }
            } catch (_: Throwable) {
            }
            snap = built
            versionSnapshot = built
        }
        return snap[packageName]
    }

    // non-catalog-installed (v10.378.0):
    // installed apps the catalog does not
    // carry, within the same launcher
    // visibility the manifest already
    // declares for installed checks. System
    // apps and this store itself are left
    // out, as are packages with no launch
    // entry; read on-device only.
    fun nonCatalogInstalled(
        context: Context,
        catalogPackages: Set<String>,
    ): List<NonCatalogInstalledApp> {
        val pm = context.packageManager
        val out = arrayListEntry<NonCatalogInstalledApp>()
        try {
            for (pkg in pm.getInstalledPackages(0)) {
                val name = pkg.packageName
                if (name == context.packageName) {
                    continue
                }
                if (name in catalogPackages) {
                    continue
                }
                val info = pkg.applicationInfo
                    ?: continue
                if (info.flags and
                    ApplicationInfo.FLAG_SYSTEM != 0
                ) {
                    continue
                }
                if (pm.getLaunchIntentForPackage(name) ==
                    null
                ) {
                    continue
                }
                val label = try {
                    info.loadLabel(pm).toString()
                } catch (_: Throwable) {
                    name
                }
                out.addEntry(
                    NonCatalogInstalledApp(
                        if (label.isBlankEntry()) {
                            name
                        } else {
                            label
                        },
                        name,
                        pkg.versionName,
                        // non-catalog-installed-size
                        // (v10.482.0)
                        apkBytesOf(info.sourceDir),
                    )
                )
            }
        } catch (_: Throwable) {
        }
        out.sortByEntry {
            it.label.lowercaseEntry()
        }
        return out
    }

    internal fun signingCertSha256(pkg: PackageInfo): String? {
        val bytes: ByteArray? = if (SharedSdkInt >= SharedVersionCodeP) {
            pkg.signingInfo?.apkContentsSigners?.firstOrNullEntry()?.toByteArrayEntry()
        } else {
            @Suppress("DEPRECATION")
            pkg.signatures?.firstOrNullEntry()?.toByteArrayEntry()
        }
        if (bytes == null) return null
        // Perf (v6.78.0): reuse one digest per thread
        // (digest() resets it); fingerprint unchanged.
        val digest = SHA256.get().digestEntry(bytes)
        return digest.hexStringEntry(upper = true, separator = ":")
    }

    internal inline fun launchIntent(context: Context, packageName: String) =
        // Catalog package names are validated before they reach
        // PackageManager (v3.0.0 external-jump audit).
        if (isValidPackageName(packageName)) {
            context.packageManager
                .getLaunchIntentForPackage(packageName)
        } else {
            null
        }

    private inline fun apkBytesOf(sourceDir: String?): Long = try {
        if (sourceDir.isNullOrBlankEntry()) 0L else fileEntry(sourceDir).lengthEntry()
    } catch (_: Exception) {
        0L
    }

    /**
     * Size of the installed base APK (its sourceDir file length);
     * 0 when not installed or unreadable. Split APKs and app data
     * are not counted, so label it 安装包大小, not total storage.
     */
    internal fun apkSizeBytes(context: Context, packageName: String): Long = try {
        apkBytesOf(
            context.packageManager.getApplicationInfo(packageName, 0).sourceDir
        )
    } catch (_: Exception) {
        0L
    }

    /**
     * Permissions an installed package declares, as plain short strings
     * without the "android.permission." prefix, sorted and de-duplicated.
     * Empty when the package is not installed or declares none; use
     * [info] first if the UI must tell those two apart.
     */
    private fun requestedPermissions(
        context: Context,
        packageName: String,
    ): List<String> {
        val pkg = try {
            context.packageManager.getPackageInfo(
                packageName, PackageManager.GET_PERMISSIONS
            )
        } catch (_: PackageManager.NameNotFoundException) {
            return emptyListEntry()
        }
        // Perf (v6.47.0): one pass into a set, sorted
        // in place, instead of four chained lists;
        // same de-duplicated sorted result.
        val names = hashSetEntry<String>()
        for (raw in pkg.requestedPermissions ?: emptyArray()) {
            val name = raw.removePrefixEntry("android.permission.")
            if (name.isNotBlankEntry()) names.addEntry(name)
        }
        return arrayListEntry(names).applyEntry { sort() }
    }
}

/**
 * Is the catalog version newer than what's installed?
 * versionCode wins when both sides have it; otherwise compare dotted
 * numeric version names. Equal or unparseable means "no update shown"
 * rather than nagging with a fake update.
 */
fun hasUpdate(app: CatalogApp, installed: InstalledInfo): Boolean {
    val catalogCode = app.versionCode
    if (catalogCode != null && catalogCode > 0) {
        return catalogCode > installed.versionCode
    }
    return compareVersionsEntry(app.version, installed.versionName ?: "") > 0
}

// Perf (v10.48.0): the parse cache held a
// Triple plus two boxed-integer lists per
// version string. Core and suffix parts now
// ride in IntArrays (empty suffix shared);
// same parts, same ranks, same verdicts.
private class ParsedVersion(
    val core: IntArray,
    val rank: Int,
    val suffix: IntArray
)

private val EMPTY_VERSION_PARTS = intArrayEntry(0)

// Perf (v10.38.0): see parseCached inside
// compareVersions; bounded like the label
// memos, a racing clear only costs a re-parse.
private val versionParseCache =
    ConcurrentHashMap<
        String, ParsedVersion,
    >(4096)

fun compareVersions(a: String, b: String): Int {
    // Manual digit-run scan: this runs per installed app on
    // the updates page, and compiling a Regex per call (the
    // old implementation) dwarfed the actual comparison.
    // v8.5.0: '+' build metadata is ignored and a
    // prerelease suffix (alpha/beta/rc/nightly...) ranks
    // below the same core release instead of its numbers
    // counting as extra version parts ("1.0.0-beta15" used
    // to compare newer than "1.0.0", a fake update nag).
    // Non-prerelease suffixes (dates, -fdroid-160.8) keep
    // comparing by their numbers, as before.
    fun digitRuns(s: String): IntArray {
        var out = intArrayEntry(4)
        var count = 0
        var i = 0
        while (i < s.lengthEntry()) {
            if (s[i] !in '0'..'9') {
                i++
                continue
            }
            var value = 0L
            var overflow = false
            while (i < s.lengthEntry() && s[i] in '0'..'9') {
                // Stop accumulating once over the
                // cap (v10.38.0): a pathological
                // digit run kept multiplying and
                // could wrap the Long around; the
                // overflow verdict is unchanged.
                if (!overflow) {
                    value = value * 10 + (s[i] - '0')
                    if (value > SharedIntMaxValue) {
                        overflow = true
                    }
                }
                i++
            }
            if (!overflow) {
                if (count == out.sizeEntry()) {
                    out = out.copyOf(out.sizeEntry() * 2)
                }
                out[count] = value.toIntEntry()
                count++
            }
        }
        return when {
            count == 0 -> EMPTY_VERSION_PARTS
            count == out.sizeEntry() -> out
            else -> out.copyOf(count)
        }
    }
    // Prerelease rank of a '-' suffix, or -1 when the
    // suffix is not a prerelease tag. The keyword must
    // be a whole letter token, optionally trailed by
    // digits (beta15, rc1), so "arch" never reads as rc.
    fun prereleaseRank(suffix: String): Int {
        val s = suffix.lowercaseEntry()
        var i = 0
        while (i < s.lengthEntry()) {
            if (s[i] !in 'a'..'z') {
                i++
                continue
            }
            var j = i
            while (j < s.lengthEntry() && s[j] in 'a'..'z') j++
            val rank = when (s.substringEntry(i, j)) {
                "nightly", "dev", "snapshot" -> 0
                "alpha" -> 1
                "beta", "preview", "pre" -> 2
                "rc" -> 3
                else -> -1
            }
            if (rank >= 0) return rank
            i = j
        }
        return -1
    }
    fun parse(v: String): ParsedVersion {
        val s = v.trimEntry().removePrefixEntry('v')
            .removePrefixEntry('V')
            .substringBeforeDirect('+')
        val dash = s.indexOfEntry('-')
        if (dash < 0) {
            return ParsedVersion(
                digitRuns(s), -1, EMPTY_VERSION_PARTS
            )
        }
        val suffix = s.substringEntry(dash + 1)
        return ParsedVersion(
            digitRuns(s.substringEntry(0, dash)),
            prereleaseRank(suffix),
            digitRuns(suffix)
        )
    }
    fun cmpParts(pa: IntArray, pb: IntArray): Int {
        val n = maxEntry(pa.sizeEntry(), pb.sizeEntry())
        for (i in 0 until n) {
            val x = if (i < pa.sizeEntry()) pa[i] else 0
            val y = if (i < pb.sizeEntry()) pb[i] else 0
            if (x != y) return if (x > y) 1 else -1
        }
        return 0
    }
    // Perf (v10.38.0): the same catalog and
    // installed version strings are compared
    // over and over (updates page, sorting,
    // subscriptions); each call re-split both
    // sides and re-scanned the prerelease tag.
    // Remember the parse by raw string, bounded
    // with a clear past 4096, overlong junk
    // never becomes a key. Same comparisons.
    fun parseCached(v: String): ParsedVersion {
        if (v.lengthEntry() > 128) return parse(v)
        versionParseCache[v]?.letEntry { return it }
        val parsed = parse(v)
        if (versionParseCache.sizeEntry() > 4096) {
            versionParseCache.clearEntry()
        }
        versionParseCache[v] = parsed
        return parsed
    }
    val parsedA = parseCached(a)
    val parsedB = parseCached(b)
    val core = cmpParts(parsedA.core, parsedB.core)
    if (core != 0) return core
    if (parsedA.rank >= 0 || parsedB.rank >= 0) {
        // A prerelease is older than the plain release;
        // two prereleases order by rank, then numbers.
        if (parsedA.rank < 0) return 1
        if (parsedB.rank < 0) return -1
        if (parsedA.rank != parsedB.rank) {
            return if (parsedA.rank > parsedB.rank) 1 else -1
        }
    }
    return cmpParts(parsedA.suffix, parsedB.suffix)
}

/**
 * Fixed-decimal label without String.format re-parsing
 * its pattern per card (v6.38.0). Non-negative values
 * only (sizes, stars, speeds, percents); rounding is
 * half-up like "%.1f"/"%.0f" for these inputs and the
 * separator is always a dot, so labels are unchanged.
 */
private inline fun formatFixed(value: Double, decimals: Int): String {
    val scale = if (decimals == 1) 10L else 1L
    val scaled =
        kotlin.math.floor(value * scale + 0.5).toLongEntry()
    return if (decimals == 1) {
        "${scaled / 10}.${scaled % 10}"
    } else {
        scaled.toStringEntry()
    }
}

// Perf (v10.39.0): two-digit labels are a tiny
// fixed domain; build the 0..99 table once and
// hand out the same strings instead of building
// a fresh one per clock/day label. Same text.
private val pad2Labels = Array(100) {
    if (it < 10) "0$it" else it.toStringEntry()
}

/**
 * Two-digit zero pad without String.format (v6.39.0).
 * Callers pass clock/day values in 0..59, where this is
 * exactly "%02d"; anything else prints as-is.
 */
private inline fun formatPad2(value: Int): String =
    if (value in 0..99) pad2Labels[value]
    else value.toStringEntry()

// Perf (v10.39.0): percent labels (catalog mix,
// storage slices, coverage) re-ran the fixed-
// decimal build plus concatenation on every
// access; the one-decimal value repeats all
// session. Remember by the scaled tenth,
// bounded with a clear past 2048. Same text.
private val percentLabelCache =
    ConcurrentHashMap<Long, String>(512)

private inline fun formatPercentLabel(percent: Double): String {
    val scaled =
        kotlin.math.floor(percent * 10.0 + 0.5).toLongEntry()
    percentLabelCache[scaled]?.letEntry { return it }
    val label = formatFixedEntry(percent, 1) + "%"
    if (percentLabelCache.sizeEntry() > 2048) {
        percentLabelCache.clearEntry()
    }
    percentLabelCache[scaled] = label
    return label
}

// Perf (v10.29.0): size labels render per row
// and per recomposition across the whole
// catalog; the same byte counts repeat all
// session. Remember each label once computed,
// bounded with a clear past 4096 (a racing
// clear only costs a recompute). Labels are
// byte-for-byte identical.
private val formatSizeCache =
    ConcurrentHashMap<Long, String>(4096)

internal fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "大小未知"
    formatSizeCache[bytes]?.letEntry { return it }
    val mb = bytes / (1024.0 * 1024.0)
    val label = if (mb >= 1024) {
        "${formatFixedEntry(mb / 1024.0, 1)} GB"
    } else if (mb >= 100) "${formatFixedEntry(mb, 0)} MB"
    else if (mb >= 1) "${formatFixedEntry(mb, 1)} MB"
    else "${formatFixedEntry(bytes / 1024.0, 0)} KB"
    if (formatSizeCache.sizeEntry() > 4096) {
        formatSizeCache.clearEntry()
    }
    formatSizeCache[bytes] = label
    return label
}

/** Speed-cap choices for the settings UI; 0 = unlimited. */
internal val downloadSpeedLimitPresetsKbps: List<Int> =
    listOfEntry(0, 128, 256, 512, 1024, 2048, 5120, 10240)

/** 0 -> "不限速", 512 -> "512 KB/s", 2048 -> "2 MB/s". */
internal fun formatSpeedLimit(kbps: Int): String = when (kbps) {
    // Perf (v10.39.0): the preset choices render
    // per settings row; hand out constants for
    // them, anything else takes the old build.
    128 -> "128 KB/s"
    256 -> "256 KB/s"
    512 -> "512 KB/s"
    1024 -> "1 MB/s"
    2048 -> "2 MB/s"
    5120 -> "5 MB/s"
    10240 -> "10 MB/s"
    else -> when {
        kbps <= 0 -> "不限速"
        kbps < 1024 -> "$kbps KB/s"
        kbps % 1024 == 0 -> "${kbps / 1024} MB/s"
        else -> "${formatFixedEntry(kbps / 1024.0, 1)} MB/s"
    }
}

/** Retention choices for cached offline packages; 0 = keep forever. */
internal val offlineRetentionDayPresets: List<Int> = listOfEntry(0, 3, 7, 14, 30)

/** 0 -> "一直保留", 7 -> "保留 7 天". */
internal inline fun formatRetentionDays(days: Int): String = when (days) {
    // Perf (v10.39.0): preset constants, as above.
    3 -> "保留 3 天"
    7 -> "保留 7 天"
    14 -> "保留 14 天"
    30 -> "保留 30 天"
    else ->
        if (days <= 0) "一直保留" else "保留 $days 天"
}

// Perf (v10.36.0): date heads render per row and
// per recomposition; the same catalog timestamps
// repeat all session. Remember each head once
// computed, bounded with a clear past 4096, and
// overlong junk never becomes a key. Same text.
private val formatDateCache =
    ConcurrentHashMap<String, String>(4096)

/** "2026-12-18T17:56:45Z" -> "2026-12-18" for display; raw text if odd. */
internal fun formatDate(iso: String?): String {
    if (iso.isNullOrBlankEntry()) return "未知"
    if (iso.lengthEntry() > 64) {
        return iso.substringBeforeEntry('T')
            .ifBlankDirect { iso }
    }
    formatDateCache[iso]?.letEntry { return it }
    val label = iso.substringBeforeEntry('T')
        .ifBlankDirect { iso }
    if (formatDateCache.sizeEntry() > 4096) {
        formatDateCache.clearEntry()
    }
    formatDateCache[iso] = label
    return label
}

// Perf (v10.39.0): age labels render per catalog
// row; the day/month/year counts are tiny fixed
// domains, so build those tables once and hand
// out the same strings. Older than the table
// still takes the old build. Same text.
private val ageDayLabels = Array(28) { "${it + 2} 天前更新" }
private val ageMonthLabels = Array(12) { "${it + 1} 个月前更新" }
private val ageYearLabels = Array(30) { "${it + 1} 年前更新" }

/** Plain age: 今天 / 3 天前 / 2 个月前 / 1 年前. */
internal fun formatAge(iso: String?): String {
    if (iso.isNullOrBlankEntry()) return "时间未知"
    val days = publishedAgeDaysEntry(iso) ?: return formatDateEntry(iso)
    return when {
        days <= 0L -> "今天更新"
        days == 1L -> "昨天更新"
        days < 30 -> ageDayLabels[(days - 2).toIntEntry()]
        days < 365 -> ageMonthLabels[(days / 30 - 1).toIntEntry()]
        days < 365L * 31 -> ageYearLabels[(days / 365 - 1).toIntEntry()]
        else -> "${days / 365} 年前更新"
    }
}

/** True when the catalog release landed within the last 7 days
 *  (v2.7.0 本周新版 surfaces). Unknown dates are never fresh. */
internal inline fun isFreshThisWeek(
    iso: String?,
    nowMillis: Long = nowMillisEntry(),
): Boolean {
    val days = publishedAgeDaysEntry(iso, nowMillis) ?: return false
    return days in 0..7
}

// Perf (v6.35.0): SimpleDateFormat construction parses
// the pattern and loads calendar data, and it is not
// thread-safe, so one per thread is reused instead of
// building one per row/bar/call. Patterns and locales
// are exactly as before; output is identical.
private val DATE_TIME_FORMAT =
    threadLocalEntry {
        simpleDateFormatEntry("yyyy-MM-dd HH:mm", Locale.US)
    }
private val MONTH_DAY_TIME_FORMAT =
    threadLocalEntry {
        simpleDateFormatEntry("M月d日 HH:mm", Locale.CHINA)
    }
private val MONTH_DAY_FORMAT =
    threadLocalEntry {
        simpleDateFormatEntry("MM-dd", Locale.US)
    }

// Perf (v10.36.0): these labels only carry minute
// precision but were re-formatted (Date allocation
// plus SimpleDateFormat) per row per recomposition.
// Remember by minute bucket and pattern kind; a
// time-zone change clears the table so labels
// always match the current zone. Same text.
private val minuteLabelCache =
    ConcurrentHashMap<Long, String>(2048)
@Volatile
private var minuteLabelZone: String? = null

private fun minuteLabel(
    millis: Long,
    kind: Long,
    format: ThreadLocal<SimpleDateFormat>,
): String {
    val zone = timeZoneDefaultEntry().id
    if (minuteLabelZone != zone) {
        synchronizedEntry(minuteLabelCache) {
            if (minuteLabelZone != zone) {
                minuteLabelCache.clearEntry()
                minuteLabelZone = zone
            }
        }
    }
    val key = (millis / 60_000L) * 4L + kind
    minuteLabelCache[key]?.letEntry { return it }
    val label = format.get().format(dateEntry(millis))
    if (minuteLabelCache.sizeEntry() > 2048) {
        minuteLabelCache.clearEntry()
    }
    minuteLabelCache[key] = label
    return label
}

internal fun formatDateTime(millis: Long): String {
    if (millis <= 0) return "未知"
    return minuteLabelEntry(millis, 0L, DATE_TIME_FORMAT)
}

/** "12月19日 20:35" for report rows. */
internal fun formatMonthDayTime(millis: Long): String =
    minuteLabelEntry(millis, 1L, MONTH_DAY_TIME_FORMAT)

/** "12-19" for chart bar labels. */
internal fun formatMonthDay(millis: Long): String =
    minuteLabelEntry(millis, 2L, MONTH_DAY_FORMAT)

// Perf (v10.36.0): star labels render per row and
// per recomposition, same counts repeat across the
// catalog. Remember each label once computed,
// bounded with a clear past 4096. Same text.
private val formatStarsCache =
    ConcurrentHashMap<Long, String>(4096)

/** 12345 -> "1.2万", 999 -> "999". */
internal fun formatStars(stars: Long): String {
    // Perf (v10.71.0): values under 10000 used to
    // rebuild the number text per row; they now
    // share the same bounded label cache. Same text.
    formatStarsCache[stars]?.letEntry { return it }
    val label = if (stars < 10_000) {
        stars.toStringEntry()
    } else {
        "${formatFixedEntry(stars / 10_000.0, 1)}万"
    }
    if (formatStarsCache.sizeEntry() > 4096) {
        formatStarsCache.clearEntry()
    }
    formatStarsCache[stars] = label
    return label
}

/** Favorite app ids, persisted. */
internal object FavoritesStore {
    private const val PREFS = "tuxunopen-favorites"
    private const val EXPORT_VERSION = 1
    // fav-import-cap-10000 (v10.508.0):
    // same 10000 import cap as the
    // favorites share page and the
    // settings backup; was 1000 while
    // favorites hold up to 20000 and
    // export sends the whole list.
    private const val MAX_IMPORT = 10_000
    private const val MAX_FAVORITES = 20_000

    // Fail-safe (v10.6.0): a damaged restore could
    // park a giant id set (or overlong junk ids) in
    // prefs; every favorites surface then scanned,
    // sorted and exported all of it. Real ids are
    // catalog slugs (<=64 chars, catalog ~3k), so
    // 20000 ids of <=200 chars sits far above real
    // use and normal favorites are untouched. The
    // returned set is a copy, never the live prefs
    // set callers must not mutate.
    fun load(context: Context): Set<String> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringSetEntry("ids", emptySetEntry())
            ?: return emptySetEntry()
        val out = linkedHashSetEntry<String>(raw.sizeEntry() * 2)
        for (id in raw) {
            if (id.lengthEntry() in 1..200) {
                out.addEntry(id)
                if (out.sizeEntry() >= MAX_FAVORITES) break
            }
        }
        return out
    }

    internal fun save(context: Context, ids: Set<String>) {
        val clean = linkedHashSetEntry<String>(ids.sizeEntry() * 2)
        for (id in ids) {
            if (id.lengthEntry() in 1..200) {
                clean.addEntry(id)
                if (clean.sizeEntry() >= MAX_FAVORITES) break
            }
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringSetEntry("ids", clean).applyEntry()
    }

    /**
     * Export favorites as shareable JSON text. Names ride along when the
     * catalog knows them (human-readable backup); ids are the real key.
     * Pure apart from the timestamp, which callers may pin.
     */
    internal fun exportJson(
        ids: Set<String>,
        catalog: List<CatalogApp> = emptyListEntry(),
        exportedAtMillis: Long = nowMillisEntry(),
    ): String {
        // Perf (v6.66.0): associate lambda pass and
        // sorted() copy; fill the name index and
        // sort the id copy in place. Same export.
        // Perf (v10.21.0): only favorite ids are
        // ever looked up, so only those names are
        // collected instead of the whole catalog
        // (later duplicate id still wins). Same
        // export text.
        val names = linkedHashMapEntry<String, String>(
            ids.sizeEntry() * 2
        )
        for (app in catalog) {
            if (app.id in ids) names[app.id] = app.name
        }
        val sortedIds = arrayListEntry(ids)
        sortedIds.sortEntry()
        val favorites = jsonArrayOfEntry(sortedIds) { id ->
            val entry = jsonObjectEntry().putEntry("id", id)
            names[id]?.takeIfEntry { it.isNotBlankEntry() }?.letEntry { entry.putEntry("name", it) }
            entry
        }
        return jsonObjectEntry()
            .putEntry("app", "TuxunOpen")
            .putEntry("type", "favorites")
            .putEntry("version", EXPORT_VERSION)
            .putEntry("exportedAt", exportedAtMillis)
            .putEntry("favorites", favorites)
            .toString(2)
    }

    /**
     * Export the persisted favorites including their groups
     * ([FavoriteGroups]). The groups field is additive: the
     * export version stays 1 so older builds still import the
     * favorites and simply ignore the grouping.
     */
    internal fun exportJson(
        context: Context,
        catalog: List<CatalogApp> = emptyListEntry(),
    ): String {
        val root = jsonObjectEntry(exportJson(load(context), catalog))
        root.putEntry("groups", FavoriteGroups.exportJsonArrayFavoriteGroupsEntry(context))
        return root.toString(2)
    }

    /**
     * Groups carried by a favorites export, if any. Empty for
     * bare-array/ids-only imports and pre-group exports. Throws
     * on malformed JSON, like [parseImportIds].
     */
    internal fun parseImportGroups(text: String): List<FavoriteGroup> {
        // Cap (v10.508.0): favorites import caps at
        // 10000 ids; a whole-catalog share text runs
        // past 2M chars, so the paste ceiling is 4M.
        // Still refuse a giant paste before JSON
        // parsing can pin memory.
        if (text.lengthEntry() > 4_000_000) {
            throw illegalArgumentEntry(
                "导入内容太大了，请粘贴导出的完整文本。"
            )
        }
        var raw = text.trimEntry()
        if (raw.startsWithEntry("```")) {
            raw = raw.removePrefixEntry("```json").removePrefixEntry("```")
                .removeSuffixEntry("```").trimEntry()
        }
        if (!raw.startsWithEntry('{')) return emptyListEntry()
        val root = try {
            jsonObjectEntry(raw)
        } catch (_: Exception) {
            throw illegalArgumentEntry(
                "导入内容读不懂，请粘贴导出的完整文本。"
            )
        }
        return FavoriteGroups.parseJsonArrayFavoriteGroupsEntry(root.optJSONArrayEntry("groups"))
    }

    /**
     * Parse exported favorites text into validated, de-duplicated ids.
     * Accepts our export object, an object with an ids array, or a bare
     * array of id strings / id objects; a surrounding markdown code
     * fence from a paste is tolerated. Throws IllegalArgumentException
     * with a plain-language reason on anything malformed.
     */
    private fun parseImportIds(text: String): List<String> {
        // Cap (v10.508.0): same 4M-char paste ceiling as groups.
        if (text.lengthEntry() > 4_000_000) {
            throw illegalArgumentEntry(
                "导入内容太大了，请粘贴导出的完整文本。"
            )
        }
        var raw = text.trimEntry()
        if (raw.startsWithEntry("```")) {
            raw = raw.removePrefixEntry("```json").removePrefixEntry("```")
                .removeSuffixEntry("```").trimEntry()
        }
        if (raw.isBlankEntry()) {
            throw illegalArgumentEntry("导入内容是空的。")
        }
        val array: JSONArray = try {
            when {
                raw.startsWithEntry('[') -> jsonArrayEntry(raw)
                raw.startsWithEntry('{') -> {
                    val root = jsonObjectEntry(raw)
                    val type = root.optStringEntry("type")
                    if (type.isNotBlankEntry() && type != "favorites") {
                        throw illegalArgumentEntry(
                            "这不是 TuxunOpen 的收藏导出内容。"
                        )
                    }
                    if (root.optIntEntry("version", EXPORT_VERSION) >
                        EXPORT_VERSION
                    ) {
                        throw illegalArgumentEntry(
                            "这份收藏是更新版本导出的，当前版本读不了。"
                        )
                    }
                    root.optJSONArrayEntry("favorites")
                        ?: root.optJSONArrayEntry("ids")
                        ?: throw illegalArgumentEntry(
                            "导入内容里找不到收藏列表。"
                        )
                }
                else -> throw illegalArgumentEntry(
                    "导入内容不是收藏 JSON，请粘贴导出的完整文本。"
                )
            }
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (_: Exception) {
            throw illegalArgumentEntry(
                "导入内容读不懂，请粘贴导出的完整文本。"
            )
        }
        if (array.lengthEntry() > MAX_IMPORT) {
            throw illegalArgumentEntry("导入的收藏太多了，最多 $MAX_IMPORT 个。")
        }
        val ids = linkedHashSetEntry<String>(array.lengthEntry() * 2)
        for (i in 0 until array.lengthEntry()) {
            val entry = array.optEntry(i)
            val id = when (entry) {
                is String -> entry.trimEntry()
                is JSONObject -> entry.optStringEntry("id").trimEntry()
                else -> throw illegalArgumentEntry(
                    "第 ${i + 1} 条收藏格式不对。"
                )
            }
            if (id.isBlankEntry()) continue
            if (id.lengthEntry() > 128 || !isValidIdEntry(id)) {
                throw illegalArgumentEntry(
                    // Cap (v9.6.0): never echo a giant bad id
                    // whole into the message.
                    "第 ${i + 1} 条收藏的 id 不合法：" +
                        id.takeEntry(40)
                )
            }
            ids.addEntry(id)
        }
        return arrayListEntry(ids)
    }

    /**
     * Import favorites text. By default merges into the current set;
     * [replace] swaps the whole set instead. When [validIds] is given
     * (pass the catalog ids), unknown ids are skipped rather than
     * stored as dead favorites. Groups carried by the export are
     * merged too (or replace all groups when [replace] is set);
     * group members count as favorites. Returns how many favorites
     * were newly added (merge) or imported in total (replace); 0
     * when nothing usable was inside. Malformed text throws
     * IllegalArgumentException from [parseImportIds] and leaves
     * the stored set untouched.
     */
    internal fun importJson(
        context: Context,
        text: String,
        validIds: Set<String>? = null,
        replace: Boolean = false,
    ): Int {
        // Parse everything before applying anything.
        // Perf (v6.62.0): filter copied the parsed ids;
        // collect the valid ones directly. Same ids.
        val parsed = arrayListEntry<String>()
        for (id in parseImportIds(text)) {
            if (validIds == null || id in validIds) {
                parsed.addEntry(id)
            }
        }
        val groups = parseImportGroups(text)
        if (parsed.isEmptyEntry() && groups.isEmptyEntry()) return 0
        val current = load(context)
        val result = if (replace) {
            save(context, parsed.toSetEntry())
            parsed.sizeEntry()
        } else {
            val merged = current + parsed
            save(context, merged)
            merged.sizeEntry() - current.sizeEntry()
        }
        if (groups.isNotEmptyEntry()) {
            if (replace) {
                // Perf (v6.62.0): map + filter copied the
                // groups; build them directly. Same groups.
                val cleaned = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
                for (group in groups) {
                    val ids = arrayListEntry<String>(group.appIds.sizeEntry())
                    for (id in group.appIds) {
                        if (validIds == null ||
                            id in validIds
                        ) {
                            ids.addEntry(id)
                        }
                    }
                    cleaned.addEntry(group.copy(appIds = ids))
                }
                val kept = FavoriteGroups.replaceAllFavoriteGroupsEntry(
                    context, cleaned
                )
                // Group members are favorites, even when the
                // favorites list itself did not repeat them.
                // Perf (v6.62.0): flatMap + toSet copied;
                // build the set directly. Same members.
                val members = linkedHashSetEntry<String>(kept.sizeEntry() * 2)
                for (group in kept) {
                    for (id in group.appIds) members.addEntry(id)
                }
                if (members.isNotEmptyEntry()) {
                    save(context, load(context) + members)
                }
            } else {
                FavoriteGroups.mergeImportedFavoriteGroupsEntry(context, groups, validIds)
            }
        }
        return result
    }
}

/** Recent search queries, newest first, capped. */
// Fail-safe (v10.3.0): segment scan over a stored
// separator-joined list, stopping after
// [maxSegments] segments instead of splitting the
// whole (possibly corrupted multi-MB) raw text
// into a list first. Segments arrive in split
// order, including a trailing empty segment;
// return false from [block] to stop early.
private fun String.scanSegmentsDirect(
    sep: Char,
    maxSegments: Int,
    block: (String) -> Boolean,
) {
    var start = 0
    var scanned = 0
    while (scanned < maxSegments) {
        val hit = indexOfEntry(sep, start)
        val end = if (hit < 0) length else hit
        scanned++
        if (!block(substringEntry(start, end))) return
        if (hit < 0) return
        start = hit + 1
    }
}

internal object SearchHistoryStore {
    private const val PREFS = "tuxunopen-search"

    // Perf (v10.20.0): every read re-scanned the
    // stored queries (search page, my-page count,
    // backup export). One cache keyed by the raw
    // string serves repeat reads; any write
    // (add / remove / clear / import) changes the
    // raw and re-parses. Same queries, same order;
    // callers only read or copy before mutating.
    private class LoadCache(
        val raw: String,
        val entries: List<String>
    )

    @Volatile
    private var loadCache: LoadCache? = null

    fun load(context: Context): List<String> {
        // Perf (v6.55.0): split + filter was two passes;
        // collect once. Same queries in the same order.
        // Hardening (v6.95.0): corrupted/imported
        // prefs could yield duplicate or unbounded
        // history chips; load dedups and caps at
        // the same 12 add()/replace() enforce.
        val out = arrayListEntry<String>(12)
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry("queries", "") ?: ""
        if (raw.isEmptyEntry()) return out
        val cached = loadCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        // Fail-safe (v10.3.0): segment scan, at most
        // 1000 segments; oversized queries skipped.
        raw.scanSegmentsEntry('\n', 1000) { q ->
            if (q.isNotBlankEntry() &&
                q.lengthEntry() <= 200 && q !in out
            ) {
                out.addEntry(q)
            }
            out.sizeEntry() < 12
        }
        loadCache = LoadCache(raw, out)
        return out
    }
    fun add(context: Context, query: String): List<String> {
        val trimmed = query.trimEntry()
        // Fail-safe (v10.3.0): cap stored queries at
        // 200 chars, never splitting a surrogate pair.
        val q = if (trimmed.lengthEntry() <= 200) {
            trimmed
        } else {
            trimmed.substringEntry(
                0,
                if (trimmed[199].isHighSurrogateEntry()) {
                    199
                } else {
                    200
                }
            )
        }
        if (q.isEmptyEntry()) return load(context)
        // Perf (v6.51.0): listOf + filter + take built
        // three lists; collect once, stop at the cap.
        // Same newest-first 12.
        val next = arrayListEntry<String>(12)
        next.addEntry(q)
        for (old in load(context)) {
            if (old != q) {
                next.addEntry(old)
                if (next.sizeEntry() >= 12) break
            }
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry("queries", next.joinEntry("\n")).applyEntry()
        return next
    }
    fun clear(context: Context) {
        context.cachedPrefsEntry(PREFS).editEntry()
            .removeEntry("queries").applyEntry()
    }
    /** Replace the whole history (backup import); newest first, capped. */
    fun replace(context: Context, queries: List<String>): List<String> {
        // Perf (v6.47.0): one pass instead of
        // map+filter+distinct+take; stops at the cap,
        // same first-12-distinct result.
        val next = arrayListEntry<String>(12)
        val seen = hashSetEntry<String>(queries.sizeEntry() * 2)
        for (query in queries) {
            val trimmed = query.trimEntry()
            val clean = if (trimmed.lengthEntry() <= 200) {
                trimmed
            } else {
                trimmed.substringEntry(
                    0,
                    if (trimmed[199].isHighSurrogateEntry()) {
                        199
                    } else {
                        200
                    }
                )
            }
            if (clean.isNotEmptyEntry() && seen.addEntry(clean)) {
                next.addEntry(clean)
                if (next.sizeEntry() >= 12) break
            }
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry("queries", next.joinEntry("\n")).applyEntry()
        return next
    }
    fun remove(context: Context, query: String): List<String> {
        // Perf (v6.62.0): filter copied the history;
        // collect directly. Same stored history.
        val next = arrayListEntry<String>()
        for (item in load(context)) {
            if (item != query) next.addEntry(item)
        }
        context.cachedPrefsEntry(PREFS).editEntry()
            .putStringEntry("queries", next.joinEntry("\n")).applyEntry()
        return next
    }
}

internal object RecentlyViewedStore {
    private const val PREFS = "tuxunopen-recent"

    // Perf (v10.20.0): raw parse cache, same shape
    // as SearchHistoryStore. Same ids, same order;
    // callers only read or copy before mutating.
    private class ListCache(
        val raw: String,
        val entries: List<String>
    )

    @Volatile
    private var listCache: ListCache? = null

    fun list(context: Context): List<String> {
        // Perf (v6.55.0): one pass, as above.
        val out = arrayListEntry<String>()
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry("ids", "") ?: ""
        if (raw.isEmptyEntry()) return out
        val cached = listCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        // Fail-safe (v10.3.0): segment scan with the
        // same dedupe + cap add()/replace()
        // enforce; oversized ids skipped.
        // recent-viewed-50 (v10.500.0): cap
        // raised 10 -> 50 so the home
        // section can show the whole list;
        // old records stay, newest first.
        raw.scanSegmentsEntry(',', 1000) { id ->
            if (id.isNotBlankEntry() &&
                id.lengthEntry() <= 200 && id !in out
            ) {
                out.addEntry(id)
            }
            out.sizeEntry() < 50
        }
        listCache = ListCache(raw, out)
        return out
    }

    fun add(context: Context, id: String): List<String> {
        if (id.isBlankEntry() || id.lengthEntry() > 200) {
            return list(context)
        }
        // Perf (v6.51.0): one pass, cap-stopped, as above.
        // recent-viewed-50 (v10.500.0): the
        // 51st distinct app evicts the
        // oldest; the home hint says so.
        val next = arrayListEntry<String>(50)
        next.addEntry(id)
        for (old in list(context)) {
            if (old != id) {
                next.addEntry(old)
                if (next.sizeEntry() >= 50) break
            }
        }
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry("ids", next.joinEntry(",")).applyEntry()
        return next
    }
    fun clear(context: Context) {
        context.cachedPrefsEntry(PREFS)
            .editEntry().removeEntry("ids").applyEntry()
    }
    // recent-remove-one (v10.274.0): drop a single
    // viewed id, keep the rest in the same order.
    fun remove(context: Context, id: String): List<String> {
        val next = arrayListEntry<String>(50)
        for (old in list(context)) {
            if (old != id) next.addEntry(old)
        }
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry("ids", next.joinEntry(",")).applyEntry()
        return next
    }
    /** Replace the whole list (backup import); newest first, capped. */
    fun replace(context: Context, ids: List<String>): List<String> {
        // Perf (v6.47.0): one pass, cap-stopped; same
        // first-distinct result as before.
        // recent-viewed-50 (v10.500.0):
        // backup import keeps up to 50 now,
        // and its count reports the real
        // stored number.
        val next = arrayListEntry<String>(50)
        val seen = hashSetEntry<String>(ids.sizeEntry() * 2)
        for (id in ids) {
            val clean = id.trimEntry()
            if (clean.isNotEmptyEntry() &&
                clean.lengthEntry() <= 200 && seen.addEntry(clean)
            ) {
                next.addEntry(clean)
                if (next.sizeEntry() >= 50) break
            }
        }
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry("ids", next.joinEntry(",")).applyEntry()
        return next
    }
}

internal object IgnoredUpdatesStore {
    private const val PREFS = "tuxunopen-ignored"

    // Perf (v10.20.0): raw parse cache, same shape
    // as SearchHistoryStore (update checks, backup
    // export and the widget build all read this).
    // Same ids, same order; toggle copies first.
    private class ListCache(
        val raw: String,
        val entries: Set<String>
    )

    @Volatile
    private var listCache: ListCache? = null

    fun list(context: Context): Set<String> {
        // Perf (v6.55.0): split + filter + toSet was
        // three passes; fill the set directly (same
        // insertion order as toSet produced).
        val out = linkedHashSetEntry<String>()
        val raw = context
            .cachedPrefsEntry(PREFS)
            .getStringEntry("ids", "") ?: ""
        if (raw.isEmptyEntry()) return out
        val cached = listCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        // Fail-safe (v10.3.0): segment scan capped
        // at 10000, oversized ids skipped.
        raw.scanSegmentsEntry(',', 10000) { id ->
            if (id.isNotBlankEntry() &&
                id.lengthEntry() <= 200
            ) {
                out.addEntry(id)
            }
            true
        }
        listCache = ListCache(raw, out)
        return out
    }

    internal fun save(context: Context, ids: Set<String>) {
        // Fail-safe (v10.3.0): same caps as list().
        val clean = arrayListEntry<String>(ids.sizeEntry().coerceAtMostEntry(10000))
        for (id in ids) {
            if (id.isNotBlankEntry() &&
                id.lengthEntry() <= 200
            ) {
                clean.addEntry(id)
                if (clean.sizeEntry() >= 10000) break
            }
        }
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry("ids", clean.joinEntry(","))
            .applyEntry()
    }
    internal fun toggle(context: Context, id: String): Set<String> {
        if (id.isBlankEntry() || id.lengthEntry() > 200) {
            return list(context)
        }
        val cur = linkedHashSetEntry(list(context))
        if (!cur.addEntry(id)) cur.removeEntry(id)
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry("ids", cur.joinEntry(",")).applyEntry()
        return cur
    }
}

/**
 * Per-app update subscriptions ("盯着这个 App，有更新就提醒我"),
 * persisted with the subscribe timestamp. A subscription overrides
 * the global notifyUpdates switch for that app; an ignored update
 * still wins over a subscription. See [shouldNotifyUpdate].
 */
internal object UpdateSubscriptionStore {
    private const val PREFS = "tuxunopen-update-subscriptions"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    // Perf (v10.20.0): raw+day parse cache, same
    // shape as SearchHistoryStore plus the day key
    // keeping the future-time clamp exact across
    // midnight. Same entries, same order; callers
    // only read or copy before mutating.
    private class EntriesCache(
        val raw: String,
        val day: Long,
        val entries: Map<String, Long>
    )

    @Volatile
    private var entriesCache: EntriesCache? = null

    /** Subscribed id -> subscribe time millis (0 = unknown, old data). */
    fun entries(context: Context): Map<String, Long> {
        // Perf (v6.55.0): split + filter + mapNotNull +
        // toMap was four passes; fill the map directly
        // (duplicate id still last-wins, order kept).
        val raw = prefs(context).getStringEntry("entries", "") ?: ""
        val day = todayEpochDayEntry()
        val cached = entriesCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val out = linkedHashMapEntry<String, Long>()
        // Fail-safe (v10.3.0): segment scan capped
        // at 10000 rows; oversized rows/ids skipped,
        // subscribe time clamped to today + 2 days.
        val futureCap = nowMillisEntry() + 172_800_000L
        raw.scanSegmentsEntry('\n', 10000) { row ->
            if (row.isNotBlankEntry() &&
                row.lengthEntry() <= 512
            ) {
                val parts = row.splitEntry('\t')
                val id = parts[0].trimEntry()
                if (id.isNotEmptyEntry() &&
                    id.lengthEntry() <= 200
                ) {
                    out[id] = (
                        parts.getOrNullEntry(1)
                            ?.toLongOrNullEntry() ?: 0L
                        ).coerceInEntry(0L, futureCap)
                }
            }
            true
        }
        entriesCache = EntriesCache(raw, day, out)
        return out
    }

    fun list(context: Context): Set<String> = entries(context).keysDirect()

    fun isSubscribed(context: Context, id: String): Boolean =
        id in entries(context)

    private fun persist(context: Context, entries: Map<String, Long>) {
        // Perf (v6.61.0): sortedBy copied the entries;
        // collect and sort in place. Same stored text.
        val sorted = arrayListEntry(entries.entriesEntry())
        sorted.sortByEntry { it.key }
        prefsUpdateSubscriptionStoreEntry(context).editEntry().putStringEntry(
            "entries",
            // Perf (v6.66.0): joinToString lambda
            // pass; build directly. Same text.
            buildString {
                var first = true
                for (entry in sorted) {
                    if (!first) appendEntry("\n")
                    first = false
                    appendEntry(entry.key)
                    appendEntry("\t")
                    appendEntry(entry.value)
                }
            },
        ).applyEntry()
    }

    /** Subscribe; re-subscribing keeps the original timestamp. */
    fun subscribe(
        context: Context,
        id: String,
        nowMillis: Long = nowMillisEntry(),
    ): Set<String> {
        val clean = id.trimEntry()
        if (clean.isEmptyEntry() ||
            clean.lengthEntry() > 200
        ) {
            return list(context)
        }
        val cur = entries(context)
        if (clean !in cur) persist(context, cur + (clean to nowMillis))
        return list(context)
    }

    fun unsubscribe(context: Context, id: String): Set<String> {
        persist(context, entries(context) - id.trimEntry())
        return list(context)
    }

    /** Set one app's subscription; returns the new subscribed state. */
    private fun setSubscribed(
        context: Context,
        id: String,
        subscribed: Boolean,
    ): Boolean {
        if (subscribed) subscribe(context, id) else unsubscribe(context, id)
        return isSubscribedUpdateSubscriptionStoreEntry(context, id.trimEntry())
    }

    /** Flip one app's subscription; returns the new subscribed state. */
    internal fun toggle(context: Context, id: String): Boolean =
        setSubscribed(context, id, !isSubscribedUpdateSubscriptionStoreEntry(context, id.trimEntry()))

    /** Merge ids in (backup import); returns how many were new. */
    internal fun merge(context: Context, ids: Collection<String>): Int {
        val source = entries(context)
        val cur = linkedHashMapEntry<String, Long>(
            (source.sizeEntry() * 2).coerceAtMostEntry(512)
        )
        cur.putAll(source)
        val before = cur.sizeEntry()
        val now = nowMillisEntry()
        var scanned = 0
        for (id in ids) {
            if (++scanned > 10000) break
            val clean = id.trimEntry()
            if (clean.isNotEmptyEntry() &&
                clean.lengthEntry() <= 200 && clean !in cur
            ) {
                cur[clean] = now
            }
        }
        persist(context, cur)
        return cur.sizeEntry() - before
    }

    /**
     * batch-unsubscribe (v10.384.0): drop many
     * subscriptions in one persist; only ids
     * actually subscribed count, returns how
     * many were removed. Others untouched.
     */
    internal fun removeMany(
        context: Context,
        ids: Collection<String>,
    ): Int {
        val cur = entries(context)
        if (cur.isEmptyEntry()) return 0
        val drop = linkedHashSetEntry<String>(
            (ids.sizeEntry() * 2).coerceAtMostEntry(512)
        )
        var scanned = 0
        for (id in ids) {
            if (++scanned > 10000) break
            val clean = id.trimEntry()
            if (clean in cur) drop.addEntry(clean)
        }
        if (drop.isEmptyEntry()) return 0
        persist(context, cur - drop)
        return drop.sizeEntry()
    }

    /** Replace the whole set; surviving ids keep their timestamps. */
    fun replace(context: Context, ids: Collection<String>): Set<String> {
        val cur = entries(context)
        val now = nowMillisEntry()
        // Perf (v6.47.0): one pass into the map instead
        // of map+filter+distinct+associateWith chains;
        // first occurrence and order unchanged.
        val next = linkedHashMapEntry<String, Long>((ids.sizeEntry() * 2).coerceAtMostEntry(512))
        var scanned = 0
        for (id in ids) {
            if (++scanned > 10000) break
            val clean = id.trimEntry()
            if (clean.isNotEmptyEntry() &&
                clean.lengthEntry() <= 200 && clean !in next
            ) {
                next[clean] = cur[clean] ?: now
            }
        }
        persist(context, next)
        return list(context)
    }

    /** Drop subscriptions the catalog no longer knows. */
    internal fun prune(context: Context, validIds: Set<String>): Set<String> {
        persist(context, entries(context).filterKeysEntry { it in validIds })
        return list(context)
    }

    fun clear(context: Context) {
        prefsUpdateSubscriptionStoreEntry(context).editEntry().removeEntry("entries").applyEntry()
    }

    /**
     * Should an available update for [appId] notify? Ignored wins
     * over everything; a subscription notifies even when the global
     * notifyUpdates switch is off; otherwise the global switch decides.
     */
    internal fun shouldNotifyUpdate(context: Context, appId: String): Boolean {
        if (appId in IgnoredUpdatesStore.listIgnoredUpdatesStoreEntry(context)) return false
        if (isSubscribedUpdateSubscriptionStoreEntry(context, appId)) return true
        return SettingsStore.notifyUpdatesEnabledSettingsStoreEntry(context)
    }

private fun prefsUpdateSubscriptionStoreEntry(context: Context) =
prefs(context)

private fun isSubscribedUpdateSubscriptionStoreEntry(context: Context, id: String): Boolean =
isSubscribed(context, id = id)
}

/**
 * One compared field of two apps. [left]/[right] are display-ready
 * strings ("未知" when the catalog does not know). [better] is the
 * verdict where one side plainly wins: 1 = left, -1 = right,
 * 0 = tie, not comparable, or either side unknown.
 */
@Immutable
data class AppFieldDiff(
    val key: String,
    val label: String,
    val left: String,
    val right: String,
    val differs: Boolean,
    val better: Int = 0
)

/** Field-by-field comparison of two catalog apps; see [compareApps]. */
@Immutable
data class AppComparison(
    val left: CatalogApp,
    val right: CatalogApp,
    val rows: List<AppFieldDiff>,
    // Permission set difference; all empty when either side's
    // permissions are unknown (empty list in the catalog), because
    // "unknown" must not read as "asks for nothing".
    val onlyLeftPermissions: List<String> = emptyListEntry(),
    val onlyRightPermissions: List<String> = emptyListEntry(),
    val commonPermissions: List<String> = emptyListEntry(),
) {
}

/**
 * Compare two apps field by field for a side-by-side UI. Rows are in
 * display order; render [AppComparison.rows] as-is and highlight
 * [AppFieldDiff.better]. Pure: no context, no installed-state lookup.
 */
internal fun compareApps(left: CatalogApp, right: CatalogApp): AppComparison {
    fun row(
        key: String,
        label: String,
        l: String,
        r: String,
        better: Int = 0,
        differs: Boolean = l != r,
    ) = AppFieldDiff(key, label, l, r, differs, better)
    fun higherWins(l: Long?, r: Long?): Int =
        if (l == null || r == null || l == r) 0 else if (l > r) 1 else -1
    fun known(v: String) = v.ifBlankDirect { "未知" }
    val versionCmp = compareVersionsEntry(left.version, right.version)
    val sizeBetter = when {
        left.apkSize <= 0 || right.apkSize <= 0 ||
            left.apkSize == right.apkSize -> 0
        left.apkSize < right.apkSize -> 1
        else -> -1
    }
    val qualityBetter = higherWins(
        left.quality.takeIfEntry { it >= 0 }?.toLongEntry(),
        right.quality.takeIfEntry { it >= 0 }?.toLongEntry()
    )
    // Day-granular winner via the shared parser: an invalid
    // date is unknown (no winner), never string-compared.
    val dateBetter = higherWins(
        catalogEpochDayEntry(left.publishedAt),
        catalogEpochDayEntry(right.publishedAt)
    )
    val permsKnown = left.permissions.isNotEmptyEntry() &&
        right.permissions.isNotEmptyEntry()
    // Perf (v6.44.0): the two permission sets were
    // rebuilt eight times below (differs, only-left,
    // only-right, common). Build each once, and only
    // when both sides are known.
    val leftPerms = if (permsKnown) {
        left.permissions.toSetEntry()
    } else {
        emptySetEntry()
    }
    val rightPerms = if (permsKnown) {
        right.permissions.toSetEntry()
    } else {
        emptySetEntry()
    }
    val permBetter = if (!permsKnown ||
        left.permissions.sizeEntry() == right.permissions.sizeEntry()
    ) {
        0
    } else if (left.permissions.sizeEntry() < right.permissions.sizeEntry()) {
        1
    } else {
        -1
    }
    fun permText(app: CatalogApp) =
        if (app.permissions.isEmptyEntry()) "未知" else "${app.permissions.sizeEntry()} 个"
    val rows = listOfEntry(
        row("name", "名称", known(left.name), known(right.name)),
        row("author", "作者", known(left.author), known(right.author)),
        row("category", "分类", known(left.category), known(right.category)),
        row(
            "version", "版本", known(left.versionName),
            known(right.versionName),
            better = versionCmp.coerceInEntry(-1, 1),
            differs = versionCmp != 0 ||
                left.versionName != right.versionName,
        ),
        row(
            "versionCode", "版本代码",
            left.versionCode?.toStringEntry() ?: "未知",
            right.versionCode?.toStringEntry() ?: "未知",
            better = higherWins(left.versionCode, right.versionCode),
        ),
        row(
            "apkSize", "安装包大小", formatSizeEntry(left.apkSize),
            formatSizeEntry(right.apkSize), better = sizeBetter,
            differs = left.apkSize > 0 && right.apkSize > 0 &&
                left.apkSize != right.apkSize,
        ),
        row(
            "publishedAt", "最近更新", formatDateEntry(left.publishedAt),
            formatDateEntry(right.publishedAt), better = dateBetter,
        ),
        row(
            "license", "许可证", licenseFullNameEntry(left.license),
            licenseFullNameEntry(right.license),
        ),
        row("source", "来源", left.sourceLabel, right.sourceLabel),
        row(
            "downloadPolicy", "下载方式",
            if (left.isExternal) "跳官方源" else "商店内直下",
            if (right.isExternal) "跳官方源" else "商店内直下",
        ),
        row(
            "stars", "星标",
            left.stars?.letEntry { formatStarsEntry(it) } ?: "未知",
            right.stars?.letEntry { formatStarsEntry(it) } ?: "未知",
            better = higherWins(left.stars, right.stars),
        ),
        row(
            "forks", "Fork",
            left.forks?.letEntry { formatStarsEntry(it) } ?: "未知",
            right.forks?.letEntry { formatStarsEntry(it) } ?: "未知",
            better = higherWins(left.forks, right.forks),
        ),
        row(
            "quality", "质量分",
            if (left.quality >= 0) left.quality.toStringEntry() else "未评分",
            if (right.quality >= 0) right.quality.toStringEntry() else "未评分",
            better = qualityBetter,
        ),
        row(
            "permissions", "权限", permText(left), permText(right),
            better = permBetter,
            differs = permsKnown && leftPerms != rightPerms,
        ),
        row(
            "screenshots", "截图", "${left.screenshots.sizeEntry()} 张",
            "${right.screenshots.sizeEntry()} 张",
        ),
        row(
            "history", "历史版本", "${left.history.sizeEntry()} 个",
            "${right.history.sizeEntry()} 个",
        ),
        row(
            "stale", "维护状态",
            if (left.stale) "疑似停更" else "正常",
            if (right.stale) "疑似停更" else "正常",
            better = when {
                left.stale == right.stale -> 0
                left.stale -> -1
                else -> 1
            },
        ),
        // compare-link-health (v10.404.0):
        // catalog link-check score + flags,
        // same data the detail page shows;
        // unscored side never wins or loses.
        row(
            "linkHealth", "链接健康",
            compareLinkHealthText(
                left.healthScore, left.healthFlags
            ),
            compareLinkHealthText(
                right.healthScore, right.healthFlags
            ),
            better = higherWins(
                left.healthScore
                    .takeIfEntry { it >= 0 }
                    ?.toLongEntry(),
                right.healthScore
                    .takeIfEntry { it >= 0 }
                    ?.toLongEntry()
            ),
        ),
        // compare-digest (v10.415.0):
        // whether the catalog carries an
        // official digest to verify the
        // download against, same fields
        // the detail page and coverage
        // report read. Only two in-store
        // sides can win this row, and
        // only the side that has one.
        row(
            "digest", "校验值",
            compareDigestText(
                left.isExternal,
                !left.digest.isNullOrBlankEntry()
            ),
            compareDigestText(
                right.isExternal,
                !right.digest.isNullOrBlankEntry()
            ),
            better = when {
                left.isExternal ||
                    right.isExternal -> 0
                left.digest.isNullOrBlankEntry() ==
                    right.digest.isNullOrBlankEntry() -> 0
                left.digest.isNullOrBlankEntry() -> -1
                else -> 1
            },
        ),
        row("packageName", "包名", known(left.packageName), known(right.packageName))
    )
    return AppComparison(
        left,
        right,
        rows,
        // Perf (v6.61.0): three set differences/
        // intersections plus three sorted copies;
        // one pass over both sets, sort each list
        // in place. Same permission lists.
        onlyLeftPermissions = comparePermsEntry(
            leftPerms, rightPerms, permsKnown, 0,
        ),
        onlyRightPermissions = comparePermsEntry(
            leftPerms, rightPerms, permsKnown, 1,
        ),
        commonPermissions = comparePermsEntry(
            leftPerms, rightPerms, permsKnown, 2,
        )
    )
}

// Perf (v6.61.0): which 0 = only left, 1 = only
// right, 2 = common. Collects in one pass over the
// relevant set and sorts in place; empty when the
// permissions are unknown, as before.
private fun comparePerms(
    left: Set<String>,
    right: Set<String>,
    known: Boolean,
    which: Int,
): List<String> {
    if (!known) return emptyListEntry()
    val source = if (which == 1) right else left
    val out = arrayListEntry<String>(source.sizeEntry())
    val other = if (which == 1) left else right
    for (perm in source) {
        val inOther = perm in other
        if (inOther == (which == 2)) out.addEntry(perm)
    }
    out.sortEntry()
    return out
}

// Perf (v10.36.0): only a handful of SPDX ids exist
// across the whole catalog but the prefix chain ran
// per row per recomposition. Remember each full
// name once computed, bounded, overlong junk never
// becomes a key. Same text.
private val licenseFullNameCache =
    ConcurrentHashMap<String, String>(256)

internal fun licenseFullName(spdx: String): String {
    if (spdx.lengthEntry() > 64) return licenseFullNameRaw(spdx)
    licenseFullNameCache[spdx]?.letEntry { return it }
    val label = licenseFullNameRaw(spdx)
    if (licenseFullNameCache.sizeEntry() > 256) {
        licenseFullNameCache.clearEntry()
    }
    licenseFullNameCache[spdx] = label
    return label
}

/** Full license name for display; SPDX id stays the machine key. */
private inline fun licenseFullNameRaw(spdx: String): String = when {
    spdx.startsWithEntry("AGPL-3") -> "GNU Affero General Public License v3.0"
    spdx.startsWithEntry("GPL-3") -> "GNU General Public License v3.0"
    spdx.startsWithEntry("GPL-2") -> "GNU General Public License v2.0"
    spdx.startsWithEntry("LGPL-3") -> "GNU Lesser General Public License v3.0"
    spdx.startsWithEntry("LGPL-2.1") -> "GNU Lesser General Public License v2.1"
    spdx == "Apache-2.0" -> "Apache License 2.0"
    spdx == "MIT" -> "MIT License"
    spdx == "MPL-2.0" -> "Mozilla Public License 2.0"
    spdx == "BSD-2-Clause" -> "BSD 2-Clause License"
    spdx == "BSD-3-Clause" -> "BSD 3-Clause License"
    spdx == "EPL-1.0" -> "Eclipse Public License 1.0"
    spdx == "EPL-2.0" -> "Eclipse Public License 2.0"
    spdx.startsWithEntry("EUPL") -> "European Union Public Licence"
    spdx == "ISC" -> "ISC License"
    spdx == "Zlib" -> "zlib License"
    spdx == "Unlicense" -> "The Unlicense"
    spdx == "CC0-1.0" -> "Creative Commons Zero v1.0 Universal"
    spdx.isBlankEntry() -> "未标注许可证"
    else -> spdx
}

/** One point on the catalog-size trend: when, and how many apps. */
@Immutable
data class CatalogCountSnapshot(
    val dateMillis: Long,
    val count: Int
)

/**
 * What changed between the previously seen catalog and a new one.
 * On the very first snapshot [isFirstSnapshot] is true and
 * [newlyAddedIds] is empty: everything is new to this install, and
 * claiming the whole catalog just arrived would be a lie.
 */
@Immutable
data class CatalogDiff(
    val newlyAddedIds: List<String>,
    val removedIds: List<String>,
    val previousCount: Int,
    val currentCount: Int,
    val isFirstSnapshot: Boolean,
    // Same id, newer release than the previous snapshot.
    // Appended fields keep existing positional construction compiling.
    val updatedIds: List<String> = emptyListEntry(),
    // The history entry this diff was stored as; null on the first
    // snapshot and when nothing actually changed.
    val historyEntry: CatalogChangeEntry? = null,
) {
    val isEmpty
        get() = newlyAddedIds.isEmptyEntry() && removedIds.isEmptyEntry() &&
            updatedIds.isEmptyEntry()
}

/**
 * One stored catalog change: what a refresh found different from
 * the snapshot before it. This is local observation history — it
 * only covers catalogs this phone actually fetched, so a gap in
 * the timeline means "not fetched then", never "nothing changed
 * upstream". [generatedAt]/[previousGeneratedAt] are the catalog
 * timestamps when known; null means not stated, never guessed.
 */
@Immutable
data class CatalogChangeEntry(
    val timeMillis: Long,
    val addedIds: List<String> = emptyListEntry(),
    val removedIds: List<String> = emptyListEntry(),
    val updatedIds: List<String> = emptyListEntry(),
    val previousCount: Int = 0,
    val currentCount: Int = 0,
    val generatedAt: String? = null,
    val previousGeneratedAt: String? = null,
) {
    val isEmpty
        get() = addedIds.isEmptyEntry() && removedIds.isEmptyEntry() &&
            updatedIds.isEmptyEntry()
    val totalCount
        get() = addedIds.sizeEntry() + removedIds.sizeEntry() + updatedIds.sizeEntry()

    /** One plain-language line, e.g. "新收录 2 个，更新 5 个". */
    fun summary(): String {
        val parts = arrayListEntry<String>(3)
        if (addedIds.isNotEmptyEntry()) parts.addEntry("新收录 ${addedIds.sizeEntry()} 个")
        if (updatedIds.isNotEmptyEntry()) parts.addEntry("更新 ${updatedIds.sizeEntry()} 个")
        if (removedIds.isNotEmptyEntry()) parts.addEntry("下架 ${removedIds.sizeEntry()} 个")
        return if (parts.isEmptyEntry()) "目录没有变化" else parts.joinEntry("，")
    }
}

/**
 * Release fingerprint of one catalog app for change detection:
 * versionCode, normalized version name and digest. Metadata-only
 * edits (intro, stars, screenshots) deliberately do not count as
 * an update. Pure.
 */
private inline fun catalogReleaseSignature(app: CatalogApp): String {
    val version = app.version.trimEntry().lowercaseEntry()
        .removePrefixEntry('v')
    val digest = app.digest?.trimEntry()?.lowercaseEntry().orEmptyEntry()
    return "${app.versionCode ?: ""}|$version|$digest"
}

/**
 * Local catalog snapshots powering the "新收录" section, the
 * catalog-size trend chart and the catalog change history. Stores
 * the last seen app ids plus their release signatures, the most
 * recent non-empty batch of newly added ids (so the section
 * survives restarts and no-change refreshes), up to 60 daily count
 * points, and up to 200 change-history entries (newest first).
 * CatalogRepository records every successful fetch here, so the
 * history accumulates without any UI wiring; a refresh that finds
 * no difference adds no entry, and the very first snapshot only
 * sets the baseline.
 */
internal object CatalogSnapshotStore {
    private const val PREFS = "tuxunopen-catalog-snapshots"
    private const val MAX_SNAPSHOTS = 60
    // change-history-cap-200 (v10.506.0):
    // was 50, evicting the oldest
    // witnessed change silently while
    // headers claimed a lifetime count.
    private const val MAX_HISTORY = 200

    // Perf (v10.20.0): the five reads below each
    // re-parsed their stored text on every call --
    // the last-seen id set and the per-app release
    // signature table hold one row per catalog app
    // (~3000), and refresh diffing, newly-added
    // checks, trend and history surfaces read them
    // repeatedly. One raw-keyed cache per read
    // serves repeats; recording a refresh, importing
    // or clearing changes the raw and re-parses.
    // Reads with a future-time rule also key on the
    // day, keeping that rule exact across midnight.
    // Single volatile holders, so background
    // recording and UI reads never see a mismatched
    // pair. Same values, same order; callers only
    // read or copy before mutating.
    private class IdsCache(
        val raw: String,
        val ids: Set<String>
    )

    @Volatile
    private var lastSeenIdsCache: IdsCache? = null

    private class NewIdsCache(
        val raw: String,
        val ids: List<String>
    )

    @Volatile
    private var lastNewIdsCache: NewIdsCache? = null

    private class CountsCache(
        val raw: String,
        val day: Long,
        val points: List<CatalogCountSnapshot>
    )

    @Volatile
    private var countsCache: CountsCache? = null

    private class ReleasesCache(
        val raw: String,
        val releases: Map<String, String>
    )

    @Volatile
    private var releasesCache: ReleasesCache? = null

    private class HistoryCache(
        val raw: String,
        val day: Long,
        val entries: List<CatalogChangeEntry>
    )

    @Volatile
    private var historyCache: HistoryCache? = null

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    /** App ids from the last recorded catalog; empty before the first. */
    private fun lastSeenIds(context: Context): Set<String> {
        // Perf (v6.54.0): split + filter + toSet was
        // three passes; fill the set directly.
        val raw = prefs(context).getStringEntry("lastSeenIds", "") ?: ""
        val cached = lastSeenIdsCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        // Perf (v6.99.0): one id per line, ~2690 of
        // them; presize from the raw length instead
        // of rehashing up from the default table on
        // every refresh record.
        val out = linkedHashSetEntry<String>(
            (raw.lengthEntry() / 8).coerceInEntry(16, 8192)
        )
        // Fail-safe (v10.3.0): segment scan capped
        // at 60000, oversized ids skipped, presize
        // capped so corrupt text cannot force a
        // giant table.
        raw.scanSegmentsEntry('\n', 60000) { id ->
            if (id.isNotBlankEntry() &&
                id.lengthEntry() <= 200
            ) {
                out.addEntry(id)
            }
            true
        }
        lastSeenIdsCache = IdsCache(raw, out)
        return out
    }

    /** Most recent batch of newly added ids, newest catalog order. */
    internal fun lastNewlyAddedIds(context: Context): List<String> {
        // distinct (v6.29.0): a restored/corrupt prefs value
        // with a repeated id crashed the newly-added list
        // on duplicate LazyColumn keys.
        // Perf (v6.54.0): one pass, dedupe inline;
        // the distinct guard above still holds.
        val raw = prefs(context)
            .getStringEntry("lastNewlyAddedIds", "") ?: ""
        val cached = lastNewIdsCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        val seen = hashSetEntry<String>()
        val out = arrayListEntry<String>()
        raw.scanSegmentsEntry('\n', 10000) { id ->
            if (id.isNotBlankEntry() &&
                id.lengthEntry() <= 200 && seen.addEntry(id)
            ) {
                out.addEntry(id)
            }
            true
        }
        lastNewIdsCache = NewIdsCache(raw, out)
        return out
    }

    /** Count trend points, oldest first, at most 60. */
    internal fun countSnapshots(context: Context): List<CatalogCountSnapshot> {
        // Perf (v6.55.0): one pass, as above; same
        // points in the same order.
        val raw = prefs(context)
            .getStringEntry("countSnapshots", "") ?: ""
        val day = todayEpochDayEntry()
        val cached = countsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.points
        }
        val out = arrayListEntry<CatalogCountSnapshot>(60)
        // Fail-safe (v10.3.0): segment scan capped
        // at 1000 rows, future dates and oversized
        // counts dropped, only the newest 60 kept.
        val futureCap = nowMillisEntry() + 172_800_000L
        raw.scanSegmentsEntry('\n', 1000) { row ->
            if (row.isNotBlankEntry() &&
                row.lengthEntry() <= 64
            ) {
                val parts = row.splitEntry(':')
                if (parts.sizeEntry() == 2) {
                    val date = parts[0]
                        .toLongOrNullEntry()
                    val count = parts[1]
                        .toIntOrNullEntry()
                    if (date != null && count != null &&
                        date in 1..futureCap &&
                        count in 0..1_000_000
                    ) {
                        out.addEntry(
                            catalogCountSnapshotEntry(
                                date, count,
                            )
                        )
                    }
                }
            }
            true
        }
        if (out.sizeEntry() > MAX_SNAPSHOTS) {
            out.clearRangeEntry(
                0, out.sizeEntry() - MAX_SNAPSHOTS
            )
        }
        countsCache = CountsCache(raw, day, out)
        return out
    }

    /** Release signatures from the last recorded catalog, by id. */
    private fun lastSeenReleases(context: Context): Map<String, String> {
        val raw = prefs(context).getStringEntry("lastSeenReleases", "") ?: ""
        if (raw.isBlankEntry()) return emptyMapEntry()
        val cached = releasesCache
        if (cached != null && cached.raw == raw) {
            return cached.releases
        }
        val parsed = try {
            val obj = jsonObjectEntry(raw)
            // Perf (v6.99.0): one signature per app;
            // presize instead of rehashing ~2690
            // entries up from the default table.
            val result = linkedHashMapEntry<String, String>(
                if (obj.lengthEntry() > 4096) {
                    8192
                } else {
                    obj.lengthEntry() * 2
                }
            )
            // Fail-safe (v10.3.0): scan capped at
            // 60000 keys, oversized ids/signatures
            // skipped, presize cannot overflow.
            val keys = obj.keysEntry()
            var scanned = 0
            while (keys.hasNextEntry() && scanned < 60000) {
                scanned++
                val id = keys.nextEntry()
                if (id.isNotBlankEntry() &&
                    id.lengthEntry() <= 200
                ) {
                    val sig = obj.optStringEntry(id)
                    if (sig.lengthEntry() <= 200) {
                        result[id] = sig
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyMapEntry()
        }
        releasesCache = ReleasesCache(raw, parsed)
        return parsed
    }

    /** Catalog timestamp of the last recorded snapshot, if stated. */
    private fun lastSeenGeneratedAt(context: Context): String? =
        prefs(context).getStringEntry("lastSeenGeneratedAt", null)
            ?.takeIfEntry { it.lengthEntry() <= 64 }
            ?.ifBlankOrNullDirect()

    private inline fun entryToJson(entry: CatalogChangeEntry): JSONObject =
        jsonObjectEntry()
            .putEntry("timeMillis", entry.timeMillis)
            .putEntry("addedIds", jsonArrayEntry(entry.addedIds))
            .putEntry("removedIds", jsonArrayEntry(entry.removedIds))
            .putEntry("updatedIds", jsonArrayEntry(entry.updatedIds))
            .putEntry("previousCount", entry.previousCount)
            .putEntry("currentCount", entry.currentCount)
            .putEntry("generatedAt", entry.generatedAt ?: SharedJsonNull)
            .putEntry(
                "previousGeneratedAt",
                entry.previousGeneratedAt ?: SharedJsonNull
            )

    private fun entryFromJson(obj: JSONObject): CatalogChangeEntry? {
        fun ids(key: String): List<String> {
            val arr = obj.optJSONArrayEntry(key) ?: return emptyListEntry()
            // Perf (v6.47.0): one pass, no intermediate
            // map/filter lists; same ids, same order.
            val out = arrayListEntry<String>()
            val seen = hashSetEntry<String>()
            // Fail-safe (v10.3.0): scan capped.
            val scan = arr.lengthEntry().coerceAtMostEntry(10000)
            for (i in 0 until scan) {
                val id = arr.optStringEntry(i).trimEntry()
                if (id.lengthEntry() in 1..128 &&
                    isValidIdEntry(id) && seen.addEntry(id)
                ) {
                    out.addEntry(id)
                }
            }
            return out
        }
        val time = obj.optLongEntry("timeMillis")
        // Fail-safe (v10.3.0): a future-dated entry
        // would pin itself atop the history forever.
        if (time <= 0 ||
            time > nowMillisEntry() + 172_800_000L
        ) {
            return null
        }
        val entry = catalogChangeEntryEntry(
            timeMillis = time,
            addedIds = ids("addedIds"),
            removedIds = ids("removedIds"),
            updatedIds = ids("updatedIds"),
            previousCount = obj.optIntEntry("previousCount")
                .coerceInEntry(0, 1_000_000),
            currentCount = obj.optIntEntry("currentCount")
                .coerceInEntry(0, 1_000_000),
            generatedAt = obj.optStringEntry("generatedAt")
                .takeIfEntry { it.lengthEntry() <= 64 }
                ?.ifBlankOrNullDirect(),
            previousGeneratedAt =
                obj.optStringEntry("previousGeneratedAt")
                    .takeIfEntry { it.lengthEntry() <= 64 }
                    ?.ifBlankOrNullDirect()
        )
        return if (entry.isEmpty) null else entry
    }

    /**
     * Stored change history, newest first, at most [limit] entries
     * (the store itself keeps the newest 200).
     */
    fun history(
        context: Context,
        limit: Int = MAX_HISTORY,
    ): List<CatalogChangeEntry> {
        val raw = prefs(context).getStringEntry("changeHistory", "") ?: ""
        if (raw.isBlankEntry() || limit <= 0) return emptyListEntry()
        // Perf (v10.20.0): cache the full sorted list
        // (scan-capped at 1000) and trim per call, so
        // latestChange(limit=1) and the full history
        // share one parse. Same entries, same order.
        val day = todayEpochDayEntry()
        val cached = historyCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return trimHistory(cached.entries, limit)
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            // Perf (v6.61.0): mapNotNull +
            // sortedByDescending + take built three
            // lists; collect once, sort in place
            // (stable), trim. Same history.
            val list = arrayListEntry<CatalogChangeEntry>()
            // Fail-safe (v10.3.0): scan capped before
            // the sort-trim to the newest 200.
            val scan = arr.lengthEntry().coerceAtMostEntry(1000)
            for (i in 0 until scan) {
                val entry = arr.optJSONObjectEntry(i)
                    ?.letEntry { entryFromJson(it) }
                if (entry != null) list.addEntry(entry)
            }
            list.sortByLongDescendingEntry { it.timeMillis }
            list
        } catch (_: Exception) {
            emptyListEntry()
        }
        historyCache = HistoryCache(raw, day, parsed)
        return trimHistory(parsed, limit)
    }

    private fun trimHistory(
        entries: List<CatalogChangeEntry>,
        limit: Int,
    ): List<CatalogChangeEntry> {
        if (entries.sizeEntry() <= limit) return entries
        val out = arrayListEntry<CatalogChangeEntry>(limit)
        for (i in 0 until limit) out.addEntry(entries[i])
        return out
    }

    /** Most recent stored change, or null when none was observed. */
    private fun latestChange(context: Context): CatalogChangeEntry? =
        history(context, limit = 1).firstDirectOrNull()

    /**
     * Forget the history but keep the baseline snapshot, so the
     * next refresh still diffs against the last seen catalog
     * instead of treating everything as newly arrived.
     */
    internal fun clearHistory(context: Context) {
        prefs(context).editEntry().removeEntry("changeHistory").applyEntry()
    }

    /** History as a JSON array, for backup export. */
    internal fun exportHistoryJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(history(context)) { entryToJson(it) }
        return arr
    }

    /** Parse a change-history JSON array (backup import). */
    internal fun parseHistoryJsonArray(
        arr: JSONArray?,
    ): List<CatalogChangeEntry> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.62.0): range + mapNotNull copied the
        // entries; collect directly. Same entries.
        val out = arrayListEntry<CatalogChangeEntry>()
        val scan = arr.lengthEntry().coerceAtMostEntry(1000)
        for (i in 0 until scan) {
            val obj = arr.optJSONObjectEntry(i) ?: continue
            val entry = entryFromJson(obj) ?: continue
            out.addEntry(entry)
        }
        return out
    }

    /**
     * Merge imported history into the local one, deduplicated by
     * (time, added, removed, updated) so re-importing the same
     * backup adds nothing. Returns how many entries were new.
     * The baseline snapshot is not touched.
     */
    internal fun mergeImportedHistory(
        context: Context,
        imported: List<CatalogChangeEntry>,
    ): Int {
        if (imported.isEmptyEntry()) return 0
        fun key(e: CatalogChangeEntry): String =
            "${e.timeMillis}|${e.addedIds.joinEntry(",")}" +
                "|${e.removedIds.joinEntry(",")}" +
                "|${e.updatedIds.joinEntry(",")}"
        val current = history(context)
        // Perf (v6.62.0): map + toMutableSet + filter
        // was three passes; build the known set and
        // collect the fresh entries directly.
        val known = hashSetEntry<String>(current.sizeEntry() * 2)
        for (entry in current) known.addEntry(key(entry))
        val fresh = arrayListEntry<CatalogChangeEntry>(imported.sizeEntry())
        var scanned = 0
        for (entry in imported) {
            if (++scanned > 1000) break
            if (!entry.isEmpty && known.addEntry(key(entry))) {
                fresh.addEntry(entry)
            }
        }
        if (fresh.isEmptyEntry()) return 0
        // Perf (v6.60.0): concat + sortedByDescending +
        // take built three lists; collect once and sort
        // in place (stable, fresh still first on ties),
        // trim to the cap. Same merged history.
        val merged = arrayListEntry<CatalogChangeEntry>(
            fresh.sizeEntry() + current.sizeEntry()
        )
        merged.addAllEntry(fresh)
        merged.addAllEntry(current)
        merged.sortByLongDescendingEntry { it.timeMillis }
        if (merged.sizeEntry() > MAX_HISTORY) {
            merged.clearRangeEntry(MAX_HISTORY, merged.sizeEntry())
        }
        val arr = jsonArrayOfEntry(merged) { entryToJson(it) }
        prefs(context).editEntry()
            .putStringEntry("changeHistory", arr.toStringEntry())
            .applyEntry()
        // Perf (v6.65.0): count{} lambda pass; count
        // directly. Same kept number.
        var kept = 0
        for (entry in fresh) {
            if (entry in merged) kept++
        }
        return kept
    }

    /**
     * Ids in [catalog] that the previous snapshot did not have,
     * without persisting anything. Empty before the first snapshot.
     */
    internal fun newlyAddedIds(context: Context, catalog: Catalog): List<String> {
        val previous = lastSeenIds(context)
        if (previous.isEmptyEntry()) return emptyListEntry()
        // Perf (v6.44.0): map+filter+distinct was three
        // passes over the catalog; one pass, first
        // occurrence order kept.
        val seen = hashSetEntry<String>(catalog.apps.sizeEntry() * 2)
        val out = mutableListOfEntry<String>()
        for (app in catalog.apps) {
            val id = app.id
            if (id.isNotBlankEntry() && id !in previous &&
                seen.addEntry(id)
            ) {
                out.addEntry(id)
            }
        }
        return out
    }

    /**
     * Record [catalog] as the latest seen catalog and report the diff
     * against the previous one, storing a [CatalogChangeEntry] when
     * something actually changed. CatalogRepository calls this on
     * every successful fetch; other callers should call once per
     * catalog load/refresh, not per recomposition. Same-day count
     * points coalesce into one (the latest), so a day of refreshes
     * cannot flush the trend.
     */
    fun record(
        context: Context,
        catalog: Catalog,
        nowMillis: Long = nowMillisEntry(),
    ): CatalogDiff {
        val previous = lastSeenIds(context)
        // Perf (v6.44.0): id list, id set and release
        // fingerprints used to take four passes over
        // the catalog (map, filter, distinct, toSet,
        // then a fingerprint loop). One pass collects
        // all three; first occurrence of an id wins,
        // exactly as distinct() and the fingerprint
        // guard did.
        // Perf (v6.99.0): all three hold one entry
        // per app (~2690); presize instead of
        // growing/rehashing on every refresh.
        val currentIds = arrayListEntry<String>(catalog.apps.sizeEntry())
        val current = hashSetEntry<String>(catalog.apps.sizeEntry() * 2)
        val currentReleases = linkedHashMapEntry<String, String>(
            catalog.apps.sizeEntry() * 2
        )
        for (app in catalog.apps) {
            val id = app.id
            if (id.isBlankEntry() || !current.addEntry(id)) continue
            currentIds.addEntry(id)
            currentReleases[id] = catalogReleaseSignature(app)
        }
        val isFirst = previous.isEmptyEntry()
        val previousReleases = lastSeenReleases(context)
        // Updated = same id, different release fingerprint. When
        // the previous snapshot predates signature storage the map
        // is empty and nothing is claimed as updated.
        // Perf (v6.61.0): newly-added, removed and
        // updated were three filter passes (removed
        // plus a sorted copy); one pass over the
        // current ids builds newly + updated, removed
        // collects and sorts in place. Same lists.
        val newlyAdded = arrayListEntry<String>(currentIds.sizeEntry())
        val updated = arrayListEntry<String>(currentIds.sizeEntry())
        if (!isFirst) {
            val checkUpdated = previousReleases.isNotEmptyEntry()
            for (id in currentIds) {
                if (id !in previous) {
                    newlyAdded.addEntry(id)
                }
                if (checkUpdated) {
                    val before = previousReleases[id]
                    if (before != null &&
                        before != currentReleases[id]
                    ) {
                        updated.addEntry(id)
                    }
                }
            }
        }
        val removed = arrayListEntry<String>(previous.sizeEntry())
        if (!isFirst) {
            for (id in previous) {
                if (id !in current) removed.addEntry(id)
            }
            removed.sortEntry()
        }
        val today = formatCatalogDayEntry(nowMillis)
        val snapshots = arrayListEntry(countSnapshots(context))
        val last = snapshots.lastDirectOrNull()
        if (last != null &&
            formatCatalogDayEntry(last.dateMillis) == today
        ) {
            snapshots[snapshots.lastIndexEntry()] =
                catalogCountSnapshotEntry(nowMillis, catalog.apps.sizeEntry())
        } else {
            snapshots.addEntry(catalogCountSnapshotEntry(nowMillis, catalog.apps.sizeEntry()))
        }
        val releasesJson = jsonObjectEntry()
        for ((id, signature) in currentReleases) {
            releasesJson.putEntry(id, signature)
        }
        // Store a history entry only for a real, observed change:
        // never for the baseline, never for a no-change refresh,
        // and never twice for the same catalog timestamp + diff
        // (mirror/official double-fetch of one catalog).
        val historyEntry = if (isFirst ||
            (newlyAdded.isEmptyEntry() && removed.isEmptyEntry() &&
                updated.isEmptyEntry())
        ) {
            null
        } else {
            val candidate = catalogChangeEntryEntry(
                timeMillis = nowMillis,
                addedIds = newlyAdded,
                removedIds = removed,
                updatedIds = updated,
                previousCount = previous.sizeEntry(),
                currentCount = catalog.apps.sizeEntry(),
                generatedAt = catalog.generatedAt.ifBlankOrNullDirect(),
                previousGeneratedAt = lastSeenGeneratedAt(context)
            )
            val latest = latestChange(context)
            val duplicate = latest != null &&
                latest.generatedAt != null &&
                latest.generatedAt == candidate.generatedAt &&
                latest.addedIds == candidate.addedIds &&
                latest.removedIds == candidate.removedIds &&
                latest.updatedIds == candidate.updatedIds
            if (duplicate) null else candidate
        }
        val editor = prefs(context).editEntry()
            .putStringEntry("lastSeenIds", currentIds.joinEntry("\n"))
            .putStringEntry("lastSeenReleases", releasesJson.toStringEntry())
            .putStringEntry(
                "lastSeenGeneratedAt",
                catalog.generatedAt.ifBlankOrNullDirect()
            )
            .putStringEntry(
                "countSnapshots",
                // Perf (v6.61.0): trim in place instead
                // of takeLast copying. Same stored text.
                runEntry {
                    if (snapshots.sizeEntry() > MAX_SNAPSHOTS) {
                        snapshots.clearRangeEntry(
                            0, snapshots.sizeEntry() - MAX_SNAPSHOTS
                        )
                    }
                    // Perf (v6.66.0): joinToString
                    // lambda pass; build directly.
                    buildString {
                        var first = true
                        for (snapshot in snapshots) {
                            if (!first) appendEntry("\n")
                            first = false
                            appendEntry(snapshot.dateMillis)
                            appendEntry(':')
                            appendEntry(snapshot.count)
                        }
                    }
                }
            )
        if (newlyAdded.isNotEmptyEntry()) {
            editor.putStringEntry(
                "lastNewlyAddedIds", newlyAdded.joinEntry("\n"),
            ).putLongEntry("lastNewlyAddedAt", nowMillis)
        }
        if (historyEntry != null) {
            // Perf (v6.61.0): collect capped directly
            // instead of concat + take copies.
            val entries = arrayListEntry<CatalogChangeEntry>()
            entries.addEntry(historyEntry)
            for (old in history(context)) {
                if (entries.sizeEntry() >= MAX_HISTORY) break
                entries.addEntry(old)
            }
            val arr = jsonArrayOfEntry(entries) { entryToJson(it) }
            editor.putStringEntry("changeHistory", arr.toStringEntry())
        }
        editor.applyEntry()
        return catalogDiffEntry(
            newlyAddedIds = newlyAdded,
            removedIds = removed,
            previousCount = previous.sizeEntry(),
            currentCount = catalog.apps.sizeEntry(),
            isFirstSnapshot = isFirst,
            updatedIds = updated,
            historyEntry = historyEntry
        )
    }

    fun clear(context: Context) {
        prefs(context).editEntry().clearEntry().applyEntry()
    }
}

/** What one backup import actually applied; counts are post-merge. */
@Immutable
data class BackupImportResult(
    val settingsApplied: Boolean,
    val favoritesAdded: Int,
    val ignoredAdded: Int,
    val searchHistoryCount: Int,
    val recentlyViewedCount: Int,
    val downloadHistoryCount: Int,
    // Appended with a default so existing construction keeps compiling.
    val subscriptionsAdded: Int = 0,
    // v1.3.0 sections, also appended with defaults.
    val favoriteGroupsAdded: Int = 0,
    val favoriteGroupsMerged: Int = 0,
    val savedSearchesAdded: Int = 0,
    // v1.4.0 sections, also appended with defaults.
    val personalNotesAdded: Int = 0,
    val personalNotesUpdated: Int = 0,
    val homeSectionsApplied: Boolean = false,
    val catalogChangesAdded: Int = 0,
    // v1.5.0 sections, also appended with defaults.
    val inboxAdded: Int = 0,
    val batchSelectionAdded: Int = 0,
    val batchOperationApplied: Boolean = false,
    // v1.6.0 sections, also appended with defaults.
    val downloadTrafficAdded: Int = 0,
    // v1.8.0 sections, also appended with defaults.
    val monthlyStorageSnapshotsAdded: Int = 0,
    // v1.9.0 sections, also appended with defaults.
    val catalogSubscriptionsAdded: Int = 0
)

/**
 * Whole-store backup as one JSON text: settings + favorites +
 * favorite groups + saved searches + personal ratings/notes +
 * home section layout + catalog change history + notification
 * inbox + batch selection/operation state + download traffic log
 * + monthly storage snapshots (v1.8.0 monthly reports; the
 * widget snapshot is a derived cache and stays out on purpose)
 * + category/author catalog subscriptions (v1.9.0; performance
 * samples stay out on purpose, they describe this phone)
 * (settings include the v1.7.0 auto-update policy fields)
 * + ignored updates
 * + history (search, recently viewed, downloads). Personal notes
 * only ever leave the phone inside a backup the user exports
 * themselves; nothing here uploads anything.
 * Same envelope as the v0.8 UI backup (type "settings-backup"), so
 * v1 backups import here (newer sections simply absent). The
 * version stays 2 and every newer field is additive, so a backup
 * written here still imports in older builds, which ignore the
 * sections they do not know instead of refusing the whole file.
 * Import merges favorites/ignored/groups/saved searches, replaces
 * history sections that are present, and only overwrites settings
 * fields actually in the backup, so an old backup cannot reset
 * newer switches.
 */
internal object SettingsBackup {
    private const val BACKUP_VERSION = 2

    internal fun exportJson(
        context: Context,
        exportedAtMillis: Long = nowMillisEntry(),
    ): String {
        val s = SettingsStore.loadSettingsStoreEntry(context)
        val settings = jsonObjectEntry()
            .putEntry("autoRefresh", s.autoRefresh)
            .putEntry("wifiOnly", s.wifiOnly)
            .putEntry("notifyDone", s.notifyDone)
            .putEntry("saveLog", s.saveLog)
            .putEntry("haptics", s.haptics)
            .putEntry("dynamicColor", s.dynamicColor)
            .putEntry("largeFont", s.largeFont)
            .putEntry("themeMode", s.themeMode)
            .putEntry("downloadConcurrency", s.downloadConcurrency)
            .putEntry("fontScale", s.fontScale)
            // v0.8 UI backup name for the same value.
            .putEntry("fontScaleLevel", s.fontScale)
            .putEntry("autoInstall", s.autoInstall)
            .putEntry("notifyUpdates", s.notifyUpdates)
            .putEntry("downloadSpeedLimitKbps", s.downloadSpeedLimitKbps)
            .putEntry("offlineMode", s.offlineMode)
            .putEntry("catalogSource", s.catalogSourceOption.id)
            .putEntry("autoCleanAfterDownload", s.autoCleanAfterDownload)
            .putEntry("offlineRetentionDays", s.offlineRetentionDays)
            .putEntry("downloadRetryCount", s.downloadRetryCount)
            .putEntry(
                "downloadRetryBackoffSeconds",
                s.downloadRetryBackoffSeconds
            )
            .putEntry("imagePreloadPolicy", s.imagePreloadPolicyOption.id)
            .putEntry("imagePreloadCount", s.imagePreloadCount)
            .putEntry("preloadScreenshots", s.preloadScreenshots)
            .putEntry("notifyCatalogChanges", s.notifyCatalogChanges)
            .putEntry("autoUpdateEnabled", s.autoUpdateEnabled)
            .putEntry("autoUpdateWindowStartHour", s.autoUpdateWindowStart)
            .putEntry("autoUpdateWindowEndHour", s.autoUpdateWindowEnd)
            .putEntry("autoUpdateChargingOnly", s.autoUpdateChargingOnly)
            .putEntry("autoUpdateWifiOnly", s.autoUpdateWifiOnly)
        val downloads = jsonArrayOfEntry(DownloadRecords.listDownloadRecordsEntry(context)) { r ->
                jsonObjectEntry()
                    .putEntry("appId", r.appId).putEntry("appName", r.appName)
                    .putEntry("version", r.version)
                    .putEntry("timeMillis", r.timeMillis)
                    .putEntry("ok", r.ok).putEntry("note", r.note)
        }
        val history = jsonObjectEntry()
            .putEntry("search", jsonArrayEntry(SearchHistoryStore.loadSearchHistoryStoreEntry(context)))
            .putEntry("recentlyViewed", jsonArrayEntry(RecentlyViewedStore.listRecentlyViewedStoreEntry(context)))
            .putEntry("downloads", downloads)
        return jsonObjectEntry()
            .putEntry("app", "TuxunOpen")
            .putEntry("type", "settings-backup")
            .putEntry("version", BACKUP_VERSION)
            .putEntry("exportedAt", exportedAtMillis)
            .putEntry("settings", settings)
            // Perf (v6.66.0): sorted() copied each
            // list; sort copies in place. Same
            // exported order.
            .putEntry(
                "favorites",
                jsonArrayEntry(
                    arrayListEntry(FavoritesStore.loadFavoritesStoreEntry(context))
                        .applyEntry { sort() },
                )
            )
            .putEntry(
                "ignoredUpdates",
                jsonArrayEntry(
                    arrayListEntry(IgnoredUpdatesStore.listIgnoredUpdatesStoreEntry(context))
                        .applyEntry { sort() },
                )
            )
            .putEntry(
                "updateSubscriptions",
                jsonArrayEntry(
                    arrayListEntry(
                        UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context),
                    ).applyEntry { sort() },
                )
            )
            .putEntry(
                "favoriteGroups",
                FavoriteGroups.exportJsonArrayFavoriteGroupsEntry(context)
            )
            .putEntry("savedSearches", SavedSearches.exportJsonArraySavedSearchesEntry(context))
            .putEntry(
                "personalNotes",
                PersonalNotesStore.exportJsonArrayPersonalNotesStoreEntry(context)
            )
            .putEntry("homeSections", HomeSectionsStore.exportJsonArrayHomeSectionsStoreEntry(context))
            .putEntry(
                "catalogChangeHistory",
                CatalogSnapshotStore.exportHistoryJsonArray(context)
            )
            .putEntry(
                "notificationInbox",
                NotificationInboxStore.exportJsonArrayNotificationInboxStoreEntry(context)
            )
            .putEntry(
                "batchSelection",
                jsonArrayEntry(
                    arrayListEntry(BatchSelectionStore.loadBatchSelectionStoreEntry(context))
                        .applyEntry { sort() },
                )
            )
            .putEntry(
                "batchOperation",
                BatchOperationStore.exportJsonObjectBatchOperationStoreEntry(context)
                    ?: SharedJsonNull
            )
            .putEntry(
                "downloadTraffic",
                DownloadTrafficStore.exportJsonArrayDownloadTrafficStoreEntry(context)
            )
            .putEntry(
                "monthlyStorageSnapshots",
                MonthlyStorageSnapshotStore.exportJsonArrayMonthlyStorageSnapshotStoreEntry(context)
            )
            .putEntry(
                "catalogSubscriptions",
                CatalogSubscriptionStore.exportJsonArrayCatalogSubscriptionStoreEntry(context)
            )
            .putEntry("history", history)
            .toString(2)
    }

    private inline fun idList(arr: JSONArray?, validIds: Set<String>?): List<String> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.47.0): one pass; same ids, same order.
        val out = arrayListEntry<String>()
        val seen = hashSetEntry<String>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            // Cap (v9.6.0): stop scanning once 10000 ids are
            // kept; a hostile backup cannot make import walk
            // a hundred-thousand-entry array to the end.
            if (out.sizeEntry() >= 10_000) break
            val id = arr.optStringEntry(i).trimEntry()
            if (id.lengthEntry() in 1..128 &&
                isValidIdEntry(id) &&
                (validIds == null || id in validIds) &&
                seen.addEntry(id)
            ) {
                out.addEntry(id)
            }
        }
        return out
    }

    private inline fun stringList(arr: JSONArray?): List<String>? =
        arr?.letEntry {
            // Perf (v6.65.0): range + map copied; collect
            // directly. Same strings, same order.
            // Cap (v9.6.0): search history keeps 12, so 100
            // entries of 200 chars is already generous.
            val out = arrayListEntry<String>(
                it.lengthEntry().coerceAtMostEntry(100)
            )
            for (i in 0 until it.lengthEntry()) {
                if (out.sizeEntry() >= 100) break
                out.addEntry(it.optStringEntry(i).takeEntry(200))
            }
            out
        }

    /**
     * Import backup text (surrounding prose / code fence tolerated).
     * [validIds], when given, drops favorites/ignored/recent ids the
     * catalog no longer knows. Throws IllegalArgumentException with
     * a plain-language reason and changes nothing on malformed text.
     */
    internal fun importJson(
        context: Context,
        text: String,
        validIds: Set<String>? = null,
    ): BackupImportResult {
        // Cap (v9.6.0): refuse a giant paste before JSON
        // parsing; a real whole-store backup is far under
        // 8M chars. Nothing is changed on refusal.
        if (text.lengthEntry() > 8_000_000) {
            throw illegalArgumentEntry(
                "备份内容太大了，请粘贴导出的完整文本。"
            )
        }
        val start = text.indexOfEntry('{')
        val end = text.lastIndexOfEntry('}')
        if (start < 0 || end <= start) {
            throw illegalArgumentEntry("没读到备份内容，请粘贴导出的完整文本。")
        }
        val root = try {
            jsonObjectEntry(text.substringEntry(start, end + 1))
        } catch (_: Exception) {
            throw illegalArgumentEntry("备份内容读不懂，请粘贴导出的完整文本。")
        }
        val type = root.optStringEntry("type")
        if (type.isNotBlankEntry() && type != "settings-backup") {
            throw illegalArgumentEntry("这不是 TuxunOpen 的设置备份。")
        }
        if (root.optIntEntry("version", 1) > BACKUP_VERSION) {
            throw illegalArgumentEntry("这份备份是更新版本导出的，当前版本读不了。")
        }
        // Parse everything before applying anything.
        val settingsObj = root.optJSONObjectEntry("settings")
        val favorites = idList(root.optJSONArrayEntry("favorites"), validIds)
        val ignored = idList(root.optJSONArrayEntry("ignoredUpdates"), validIds)
        val subscriptions =
            idList(root.optJSONArrayEntry("updateSubscriptions"), validIds)
        val favoriteGroups = FavoriteGroups.parseJsonArrayFavoriteGroupsEntry(
            root.optJSONArrayEntry("favoriteGroups")
        )
        val savedSearches = SavedSearches.parseJsonArraySavedSearchesEntry(
            root.optJSONArrayEntry("savedSearches")
        )
        val personalNotes = PersonalNotesStore.parseJsonArrayPersonalNotesStoreEntry(
            root.optJSONArrayEntry("personalNotes")
        )
        val homeSections = HomeSectionsStore.parseJsonArrayHomeSectionsStoreEntry(
            root.optJSONArrayEntry("homeSections")
        )
        val catalogChanges =
            CatalogSnapshotStore.parseHistoryJsonArray(
                root.optJSONArrayEntry("catalogChangeHistory")
            )
        val inboxEntries = NotificationInboxStore.parseJsonArrayNotificationInboxStoreEntry(
            root.optJSONArrayEntry("notificationInbox")
        )
        val batchSelection =
            idList(root.optJSONArrayEntry("batchSelection"), validIds)
        val batchOperation = BatchOperationStore.parseJsonObjectBatchOperationStoreEntry(
            root.optJSONObjectEntry("batchOperation")
        )
        val downloadTraffic = DownloadTrafficStore.parseJsonArrayDownloadTrafficStoreEntry(
            root.optJSONArrayEntry("downloadTraffic")
        )
        val monthlyStorageSnapshots =
            MonthlyStorageSnapshotStore.parseJsonArrayMonthlyStorageSnapshotStoreEntry(
                root.optJSONArrayEntry("monthlyStorageSnapshots")
            )
        val catalogSubscriptions =
            CatalogSubscriptionStore.parseJsonArrayCatalogSubscriptionStoreEntry(
                root.optJSONArrayEntry("catalogSubscriptions")
            )
        val history = root.optJSONObjectEntry("history")
        val search = stringList(history?.optJSONArrayEntry("search"))
        val recent = history?.optJSONArrayEntry("recentlyViewed")
            ?.letEntry { idList(it, validIds) }
        val downloads = history?.optJSONArrayEntry("downloads")?.letEntry { arr ->
            // Perf (v6.65.0): range + mapNotNull copied;
            // collect directly. Same records, same order.
            val out = arrayListEntry<DownloadRecord>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
                // backup-download-records
                // (v10.514.0): records keep
                // 200 since v10.501.0; this
                // parse still capped at the
                // old 50 and silently dropped
                // the rest on import. Field
                // caps match the writer.
                if (out.sizeEntry() >= 200) break
                val o = arr.optJSONObjectEntry(i) ?: continue
                val appId = o.optStringEntry("appId").trimEntry()
                    .takeEntry(128)
                if (appId.isBlankEntry()) continue
                out.addEntry(
                    downloadRecordEntry(
                        appId,
                        appName = o.optStringEntry("appName")
                            .takeEntry(200),
                        version = o.optStringEntry("version")
                            .takeEntry(100),
                        timeMillis = o.optLongEntry("timeMillis")
                            .coerceAtLeastEntry(0L),
                        ok = o.optBooleanEntry("ok"),
                        note = o.optStringEntry("note")
                            .takeEntry(500),
                    )
                )
            }
            out
        }
        if (settingsObj == null && favorites.isEmptyEntry() && ignored.isEmptyEntry() &&
            subscriptions.isEmptyEntry() && favoriteGroups.isEmptyEntry() &&
            savedSearches.isEmptyEntry() && personalNotes.isEmptyEntry() &&
            homeSections.isEmptyEntry() && catalogChanges.isEmptyEntry() &&
            inboxEntries.isEmptyEntry() && batchSelection.isEmptyEntry() &&
            batchOperation == null && downloadTraffic.isEmptyEntry() &&
            monthlyStorageSnapshots.isEmptyEntry() &&
            catalogSubscriptions.isEmptyEntry() &&
            search == null && recent == null && downloads == null
        ) {
            throw illegalArgumentEntry("备份里没有可导入的内容。")
        }
        var settingsApplied = false
        if (settingsObj != null) {
            val cur = SettingsStore.loadSettingsStoreEntry(context)
            fun bool(key: String, fallback: Boolean): Boolean =
                if (settingsObj.hasEntry(key)) {
                    settingsObj.optBooleanEntry(key, fallback)
                } else {
                    fallback
                }
            val fontScale = when {
                settingsObj.hasEntry("fontScale") ->
                    settingsObj.optIntEntry("fontScale", cur.fontScale)
                settingsObj.hasEntry("fontScaleLevel") ->
                    settingsObj.optIntEntry("fontScaleLevel", cur.fontScale)
                settingsObj.hasEntry("largeFont") ->
                    if (settingsObj.optBooleanEntry("largeFont")) 1 else 0
                else -> cur.fontScale
            }.coerceInEntry(0, 2)
            SettingsStore.saveSettingsStoreEntry(
                context,
                cur.copy(
                    autoRefresh = bool("autoRefresh", cur.autoRefresh),
                    wifiOnly = bool("wifiOnly", cur.wifiOnly),
                    notifyDone = bool("notifyDone", cur.notifyDone),
                    saveLog = bool("saveLog", cur.saveLog),
                    haptics = bool("haptics", cur.haptics),
                    dynamicColor = bool("dynamicColor", cur.dynamicColor),
                    largeFont = fontScale > 0,
                    themeMode = if (settingsObj.hasEntry("themeMode")) {
                        settingsObj.optIntEntry("themeMode", cur.themeMode)
                            .coerceInEntry(0, 2)
                    } else {
                        cur.themeMode
                    },
                    downloadConcurrency =
                        if (settingsObj.hasEntry("downloadConcurrency")) {
                            settingsObj.optIntEntry(
                                "downloadConcurrency",
                                cur.downloadConcurrency,
                            ).coerceInEntry(1, 3)
                        } else {
                            cur.downloadConcurrency
                        },
                    fontScale = fontScale,
                    autoInstall = bool("autoInstall", cur.autoInstall),
                    notifyUpdates = bool("notifyUpdates", cur.notifyUpdates),
                    downloadSpeedLimitKbps =
                        if (settingsObj.hasEntry("downloadSpeedLimitKbps")) {
                            settingsObj.optIntEntry(
                                "downloadSpeedLimitKbps",
                                cur.downloadSpeedLimitKbps,
                            ).coerceInEntry(0, 1_000_000)
                        } else {
                            cur.downloadSpeedLimitKbps
                        },
                    offlineMode = bool("offlineMode", cur.offlineMode),
                    // Unknown/future source ids keep the current
                    // pick instead of failing the whole import.
                    catalogSource = if (settingsObj.hasEntry("catalogSource")) {
                        val wanted = settingsObj
                            .optStringEntry("catalogSource")
                        // Perf (v6.66.0): any{} +
                        // trim/lowercase per entry;
                        // normalize once, scan
                        // directly. Same verdict.
                        if (runEntry {
                                val normalized =
                                    wanted.trimEntry().lowercaseEntry()
                                var found = false
                                for (entry in
                                    CatalogSource.entries) {
                                    if (entry.id == normalized) {
                                        found = true
                                        break
                                    }
                                }
                                found
                            }
                        ) {
                            CatalogSource.fromIdCatalogSourceEntry(wanted).id
                        } else {
                            cur.catalogSource
                        }
                    } else {
                        cur.catalogSource
                    },
                    autoCleanAfterDownload = bool(
                        "autoCleanAfterDownload",
                        cur.autoCleanAfterDownload,
                    ),
                    offlineRetentionDays =
                        if (settingsObj.hasEntry("offlineRetentionDays")) {
                            settingsObj.optIntEntry(
                                "offlineRetentionDays",
                                cur.offlineRetentionDays,
                            ).coerceInEntry(0, 3650)
                        } else {
                            cur.offlineRetentionDays
                        },
                    downloadRetryCount =
                        if (settingsObj.hasEntry("downloadRetryCount")) {
                            settingsObj.optIntEntry(
                                "downloadRetryCount",
                                cur.downloadRetryCount,
                            ).coerceInEntry(0, 5)
                        } else {
                            cur.downloadRetryCount
                        },
                    downloadRetryBackoffSeconds =
                        if (settingsObj.hasEntry(
                                "downloadRetryBackoffSeconds"
                            )
                        ) {
                            settingsObj.optIntEntry(
                                "downloadRetryBackoffSeconds",
                                cur.downloadRetryBackoffSeconds,
                            ).coerceInEntry(1, 30)
                        } else {
                            cur.downloadRetryBackoffSeconds
                        },
                    // Unknown/future policy ids keep the current
                    // pick instead of failing the whole import.
                    imagePreloadPolicy =
                        if (settingsObj.hasEntry("imagePreloadPolicy")) {
                            val wanted = settingsObj
                                .optStringEntry("imagePreloadPolicy")
                            if (runEntry {
                                    val normalized = wanted
                                        .trimEntry().lowercaseEntry()
                                    var found = false
                                    for (entry in
                                        ImagePreloadPolicy
                                            .entries) {
                                        if (entry.id ==
                                            normalized
                                        ) {
                                            found = true
                                            break
                                        }
                                    }
                                    found
                                }
                            ) {
                                ImagePreloadPolicy.fromIdImagePreloadPolicyEntry(wanted).id
                            } else {
                                cur.imagePreloadPolicy
                            }
                        } else {
                            cur.imagePreloadPolicy
                        },
                    imagePreloadCount =
                        if (settingsObj.hasEntry("imagePreloadCount")) {
                            settingsObj.optIntEntry(
                                "imagePreloadCount",
                                cur.imagePreloadCount,
                            ).coerceInEntry(0, 1000)
                        } else {
                            cur.imagePreloadCount
                        },
                    preloadScreenshots = bool(
                        "preloadScreenshots", cur.preloadScreenshots,
                    ),
                    notifyCatalogChanges = bool(
                        "notifyCatalogChanges",
                        cur.notifyCatalogChanges,
                    ),
                    autoUpdateEnabled = bool(
                        "autoUpdateEnabled", cur.autoUpdateEnabled,
                    ),
                    autoUpdateWindowStartHour =
                        if (settingsObj.hasEntry(
                                "autoUpdateWindowStartHour"
                            )
                        ) {
                            settingsObj.optIntEntry(
                                "autoUpdateWindowStartHour",
                                cur.autoUpdateWindowStartHour,
                            ).coerceInEntry(0, 23)
                        } else {
                            cur.autoUpdateWindowStartHour
                        },
                    autoUpdateWindowEndHour =
                        if (settingsObj.hasEntry("autoUpdateWindowEndHour")) {
                            settingsObj.optIntEntry(
                                "autoUpdateWindowEndHour",
                                cur.autoUpdateWindowEndHour,
                            ).coerceInEntry(0, 23)
                        } else {
                            cur.autoUpdateWindowEndHour
                        },
                    autoUpdateChargingOnly = bool(
                        "autoUpdateChargingOnly",
                        cur.autoUpdateChargingOnly,
                    ),
                    autoUpdateWifiOnly = bool(
                        "autoUpdateWifiOnly", cur.autoUpdateWifiOnly,
                    ),
                )
            )
            settingsApplied = true
        }
        val curFavorites = FavoritesStore.loadFavoritesStoreEntry(context)
        if (favorites.isNotEmptyEntry()) {
            FavoritesStore.saveFavoritesStoreEntry(context, curFavorites + favorites)
        }
        val curIgnored = IgnoredUpdatesStore.listIgnoredUpdatesStoreEntry(context)
        if (ignored.isNotEmptyEntry()) {
            IgnoredUpdatesStore.saveIgnoredUpdatesStoreEntry(context, curIgnored + ignored)
        }
        // Groups merge after plain favorites; their members are
        // favorited by the merge, so count favorites at the end.
        val groupResult = FavoriteGroups.mergeImportedFavoriteGroupsEntry(
            context, favoriteGroups, validIds
        )
        val savedAdded = SavedSearches.mergeImportedSavedSearchesEntry(
            context, savedSearches
        )
        val notesResult = PersonalNotesStore.mergeImportedPersonalNotesStoreEntry(
            context, personalNotes, validIds
        )
        val homeApplied = HomeSectionsStore.replaceAllHomeSectionsStoreEntry(
            context, homeSections
        )
        val changesAdded = CatalogSnapshotStore.mergeImportedHistory(
            context, catalogChanges
        )
        val inboxAdded = NotificationInboxStore.mergeImportedNotificationInboxStoreEntry(
            context, inboxEntries
        )
        val selectionBefore = BatchSelectionStore.loadBatchSelectionStoreEntry(context)
        if (batchSelection.isNotEmptyEntry()) {
            BatchSelectionStore.saveBatchSelectionStoreEntry(
                context, selectionBefore + batchSelection
            )
        }
        val batchApplied = batchOperation?.letEntry {
            BatchOperationStore.mergeImportedBatchOperationStoreEntry(context, it)
        } ?: false
        val trafficAdded = DownloadTrafficStore.mergeImportedDownloadTrafficStoreEntry(
            context, downloadTraffic
        )
        val monthlySnapshotsAdded =
            MonthlyStorageSnapshotStore.mergeImportedMonthlyStorageSnapshotStoreEntry(
                context, monthlyStorageSnapshots
            )
        val catalogSubscriptionsAdded =
            CatalogSubscriptionStore.mergeImportedCatalogSubscriptionStoreEntry(
                context, catalogSubscriptions
            )
        return BackupImportResult(
            settingsApplied,
            favoritesAdded =
                FavoritesStore.loadFavoritesStoreEntry(context).sizeEntry() - curFavorites.sizeEntry(),
            ignoredAdded = (curIgnored + ignored).sizeEntry() - curIgnored.sizeEntry(),
            searchHistoryCount = search
                ?.letEntry { SearchHistoryStore.replaceSearchHistoryStoreEntry(context, it).sizeEntry() } ?: 0,
            recentlyViewedCount = recent
                ?.letEntry { RecentlyViewedStore.replaceRecentlyViewedStoreEntry(context, it).sizeEntry() } ?: 0,
            downloadHistoryCount = downloads
                ?.letEntry { DownloadRecords.replaceAllDownloadRecordsEntry(context, it).sizeEntry() } ?: 0,
            subscriptionsAdded =
                UpdateSubscriptionStore.mergeUpdateSubscriptionStoreEntry(context, subscriptions),
            favoriteGroupsAdded = groupResult.groupsAdded,
            favoriteGroupsMerged = groupResult.groupsMerged,
            savedSearchesAdded = savedAdded,
            personalNotesAdded = notesResult.added,
            personalNotesUpdated = notesResult.updated,
            homeSectionsApplied = homeApplied,
            catalogChangesAdded = changesAdded,
            inboxAdded = inboxAdded,
            batchSelectionAdded =
                BatchSelectionStore.loadBatchSelectionStoreEntry(context).sizeEntry() -
                    selectionBefore.sizeEntry(),
            batchOperationApplied = batchApplied,
            downloadTrafficAdded = trafficAdded,
            monthlyStorageSnapshotsAdded = monthlySnapshotsAdded,
            catalogSubscriptionsAdded = catalogSubscriptionsAdded
        )
    }
}

/**
 * Quality ordering, best first: scored apps by score descending,
 * unscored (quality < 0, old catalogs) after all scored ones, then
 * stars descending (unknown last), then name, then id — fully
 * deterministic so lists never reshuffle between recompositions.
 */
internal val catalogQualityComparator =
    compareByDescending<CatalogApp> { it.quality }
        .thenByDescending { it.stars ?: -1L }
        .thenBy(SharedCaseInsensitiveOrder) { it.name }
        .thenBy { it.id }

/** This list in [catalogQualityComparator] order; receiver untouched. */
internal fun List<CatalogApp>.sortedByQuality(): List<CatalogApp> {
    // Perf (v6.61.0): sortedWith copied twice
    // internally; one copy, sorted in place.
    val list = toMutableList()
    list.sortWithEntry(catalogQualityComparator)
    return list
}

/** Editorial picks only, best quality first; empty on old catalogs. */
internal fun List<CatalogApp>.featuredApps(): List<CatalogApp> {
    // Perf (v6.61.0): filter + sortedByQuality built
    // two lists; collect once, sort in place.
    // Perf (v8.6.0): featured picks are a dozen or
    // so; presize past the default growth steps.
    val list = arrayListEntry<CatalogApp>(16)
    for (app in this) {
        if (app.featured) list.addEntry(app)
    }
    list.sortWithEntry(catalogQualityComparator)
    return list
}

/**
 * Home featured row: editorial picks when the catalog has any,
 * otherwise the top-quality non-stale apps, so the row is never
 * empty just because an old catalog predates the featured flag.
 * At most [limit] entries.
 */
internal fun List<CatalogApp>.featuredOrTop(limit: Int = 8): List<CatalogApp> {
    if (limit <= 0) return emptyListEntry()
    val picks = featuredApps()
    // Perf (v6.61.0): the fallback filter + sort +
    // take built three lists; collect, sort in
    // place, trim. Same row.
    val pool = if (picks.isNotEmptyEntry()) {
        arrayListEntry(picks)
    } else {
        val list = arrayListEntry<CatalogApp>()
        for (app in this) {
            if (!app.stale) list.addEntry(app)
        }
        list.sortWithEntry(catalogQualityComparator)
        list
    }
    if (pool.sizeEntry() > limit) {
        pool.clearRangeEntry(limit, pool.sizeEntry())
    }
    return pool
}

/**
 * What changed in the catalog itself: ids added, removed, or updated
 * (same id, newer release) since the previous catalog. Either parsed
 * from a changelog the crawler embeds in catalog.json
 * ([CatalogChangelogParser]) or computed locally from two catalogs
 * ([catalogChangelogBetween]). An id appears in at most one list.
 */
@Immutable
data class CatalogChangelog(
    val addedIds: List<String> = emptyListEntry(),
    val removedIds: List<String> = emptyListEntry(),
    val updatedIds: List<String> = emptyListEntry(),
    // Catalog timestamps the change spans, when the source knows
    // them; null means "not stated", never guess a date for the UI.
    val generatedAt: String? = null,
    val previousGeneratedAt: String? = null,
) {
    val isEmpty
        get() = addedIds.isEmptyEntry() && removedIds.isEmptyEntry() &&
            updatedIds.isEmptyEntry()
    val totalCount
        get() = addedIds.sizeEntry() + removedIds.sizeEntry() + updatedIds.sizeEntry()
}

/**
 * Tolerant parser for the changelog a crawler may embed in
 * catalog.json. Accepted shapes, in priority order:
 *  - "changelog": {"added": [...], "removed": [...], "updated": [...]}
 *    (aliases addedIds/newlyAddedIds/new, removedIds/deleted,
 *    updatedIds/changed; entries are id strings or {"id": "..."} /
 *    {"appId": "..."} objects; optional generatedAt /
 *    previousGeneratedAt / since strings ride along)
 *  - "changelog": [{"id": "...", "type": "added|removed|updated"}]
 *    ("kind"/"change" also read; unknown types are skipped)
 *  - top-level addedIds / removedIds / updatedIds arrays
 *    (changelogAddedIds etc. also read), same entry shapes.
 * Returns null when the catalog carries no changelog at all, so the
 * UI can tell "no changelog published" from "nothing changed"
 * (a present-but-empty changelog parses to an empty [CatalogChangelog]).
 * Malformed entries are skipped, never fatal: a broken changelog must
 * not take the whole catalog down with it.
 */
private object CatalogChangelogParser {
    private val ADDED_KEYS = listOfEntry(
        "added", "addedIds", "newlyAdded", "newlyAddedIds", "new"
    )
    private val REMOVED_KEYS = listOfEntry("removed", "removedIds", "deleted")
    private val UPDATED_KEYS = listOfEntry("updated", "updatedIds", "changed")

    /** Parse changelog JSON text (a whole catalog or a bare changelog). */
    fun parse(text: String): CatalogChangelog? = try {
        parse(jsonObjectEntry(text))
    } catch (_: Exception) {
        null
    }

    fun parse(root: JSONObject): CatalogChangelog? {
        val node = root.optEntry("changelog")
        val added = linkedHashSetEntry<String>()
        val removed = linkedHashSetEntry<String>()
        val updated = linkedHashSetEntry<String>()
        var generatedAt: String? = null
        var previousGeneratedAt: String? = null
        var found = false
        when (node) {
            is JSONObject -> {
                found = true
                added += idsOfCatalogChangelogParserEntry(node, ADDED_KEYS)
                removed += idsOfCatalogChangelogParserEntry(node, REMOVED_KEYS)
                updated += idsOfCatalogChangelogParserEntry(node, UPDATED_KEYS)
                generatedAt = node.optStringEntry("generatedAt")
                    .ifBlankOrNullDirect()
                previousGeneratedAt =
                    node.optStringEntry("previousGeneratedAt")
                        .ifBlankDirect { node.optStringEntry("since") }
                        .ifBlankOrNullDirect()
            }
            is JSONArray -> {
                found = true
                // Fail-safe (v10.40.0): scan cap like
                // the stored-history parser (10000);
                // a real changelog is catalog-sized.
                val scan = node.lengthEntry()
                    .coerceAtMostEntry(10000)
                for (i in 0 until scan) {
                    val entry = node.optJSONObjectEntry(i) ?: continue
                    val id = entryIdCatalogChangelogParserEntry(entry) ?: continue
                    val type = entry.optStringEntry("type")
                        .ifBlankDirect { entry.optStringEntry("kind") }
                        .ifBlankDirect { entry.optStringEntry("change") }
                        .trimEntry().lowercaseEntry()
                    when (type) {
                        "added", "new" -> added += id
                        "removed", "deleted" -> removed += id
                        "updated", "changed" -> updated += id
                    }
                }
            }
        }
        if (!found) {
            // Top-level id arrays, with or without the changelog prefix.
            // Perf (v6.82.0): the capitalized "changelogXxx"
            // forms were rebuilt in top() and again in the
            // anyKey scan below; build each list once and
            // share it. Same keys, same order.
            fun changelogKeys(keys: List<String>): List<String> {
                val all = arrayListEntry<String>(keys.sizeEntry() * 2)
                all.addAllEntry(keys)
                for (key in keys) {
                    all.addEntry(
                        "changelog" +
                            if (key.isEmptyEntry()) {
                                key
                            } else {
                                key[0].uppercase() +
                                    key.substringEntry(1)
                            }
                    )
                }
                return all
            }
            val addedKeys = changelogKeys(ADDED_KEYS)
            val removedKeys = changelogKeys(REMOVED_KEYS)
            val updatedKeys = changelogKeys(UPDATED_KEYS)
            fun top(keys: List<String>): List<String> =
                idsOfCatalogChangelogParserEntry(root, keys)
            val a = top(addedKeys)
            val r = top(removedKeys)
            val u = top(updatedKeys)
            // Perf (v6.65.0): concat + any{} built a list
            // to scan it; scan the three key lists and
            // stop at the first hit. Same answer.
            var anyKey = false
            for (keys in arrayOfDirect(
                addedKeys, removedKeys, updatedKeys,
            )) {
                for (key in keys) {
                    if (root.hasEntry(key)) {
                        anyKey = true
                        break
                    }
                }
                if (anyKey) break
            }
            if (a.isEmptyEntry() && r.isEmptyEntry() && u.isEmptyEntry() && !anyKey) {
                return null
            }
            added += a
            removed += r
            updated += u
        }
        // One list per id: added beats removed beats updated.
        removed -= added
        updated -= added
        updated -= removed
        return catalogChangelogEntry(
            addedIds = arrayListEntry(added),
            removedIds = arrayListEntry(removed),
            updatedIds = arrayListEntry(updated),
            generatedAt = generatedAt
                ?: root.optStringEntry("generatedAt").ifBlankOrNullDirect(),
            previousGeneratedAt = previousGeneratedAt
        )
    }

    private inline fun entryId(entry: JSONObject): String? =
        entry.optStringEntry("id").trimEntry()
            .ifBlankDirect { entry.optStringEntry("appId").trimEntry() }
            .ifBlankOrNullDirect()

    /** Ids under the first present key of [keys]; strings or objects. */
    private inline fun idsOf(obj: JSONObject, keys: List<String>): List<String> {
        for (key in keys) {
            val arr = obj.optJSONArrayEntry(key) ?: continue
            val ids = linkedHashSetEntry<String>()
            // Fail-safe (v10.40.0): scan cap and
            // over-long id skip, as above.
            val scan = arr.lengthEntry()
                .coerceAtMostEntry(10000)
            for (i in 0 until scan) {
                val id = when (val entry = arr.optEntry(i)) {
                    is String -> entry.trimEntry().ifBlankOrNullDirect()
                    is JSONObject -> entryIdCatalogChangelogParserEntry(entry)
                    else -> null
                }
                if (id != null && id.lengthEntry() <= 200) {
                    ids += id
                }
            }
            return arrayListEntry(ids)
        }
        return emptyListEntry()
    }

private fun idsOfCatalogChangelogParserEntry(obj: JSONObject, keys: List<String>): List<String> =
idsOf(obj, keys)

private fun entryIdCatalogChangelogParserEntry(entry: JSONObject): String? =
entryId(entry)
}

/**
 * Changelog between two catalogs, computed locally: added/updated in
 * [current] order, removed sorted. "Updated" means the same id now
 * carries a different release: versionCode differs (both known), or
 * the version name compares different, or the sha256 digest differs
 * (both known). Metadata-only edits (intro, stars, screenshots) are
 * not updates. Blank ids are ignored; on duplicate ids the first
 * entry in each catalog wins.
 */
private fun catalogChangelogBetween(
    previous: Catalog,
    current: Catalog,
): CatalogChangelog {
    fun byId(catalog: Catalog): Map<String, CatalogApp> {
        // Perf (v6.99.0): one entry per app on both
        // sides of the diff; presize instead of
        // rehashing ~2690 entries twice per refresh.
        val map = linkedHashMapEntry<String, CatalogApp>(
            catalog.apps.sizeEntry() * 2
        )
        for (app in catalog.apps) {
            if (app.id.isNotBlankEntry() && app.id !in map) map[app.id] = app
        }
        return map
    }
    val before = byId(previous)
    val after = byId(current)
    fun releaseChanged(old: CatalogApp, new: CatalogApp): Boolean {
        val oldCode = old.versionCode
        val newCode = new.versionCode
        if (oldCode != null && newCode != null && oldCode != newCode) {
            return true
        }
        if (compareVersionsEntry(new.version, old.version) != 0) return true
        // Unnumbered version strings ("beta" -> "stable") compare
        // equal numerically; a literal change still counts.
        fun plain(v: String) =
            v.trimEntry().removePrefixEntry('v').removePrefixEntry('V').lowercaseEntry()
        // Perf (v6.44.0): plain(new.version) was
        // normalized twice; each side once now.
        val plainNew = plain(new.version)
        // Perf (v6.66.0): none{} lambda pass;
        // scan directly to a digit.
        var hasDigit = false
        for (ch in plainNew) {
            if (ch.isDigitEntry()) {
                hasDigit = true
                break
            }
        }
        if (plainNew != plain(old.version) && !hasDigit) {
            return true
        }
        val oldDigest = old.digest
        val newDigest = new.digest
        return oldDigest != null && newDigest != null &&
            !oldDigest.equalsIgnoreCaseEntry(newDigest, ignoreCase = true)
    }
    // Slim (v6.10.0): added and updated each scanned the
    // new catalog; one pass now collects both, order and
    // meaning unchanged.
    val addedIds = mutableListOfEntry<String>()
    val updatedIds = mutableListOfEntry<String>()
    for ((id, app) in after) {
        val old = before[id]
        if (old == null) {
            addedIds += id
        } else if (releaseChanged(old, app)) {
            updatedIds += id
        }
    }
    // Perf (v6.58.0): filter + sorted was two lists;
    // collect removed ids and sort in place. Same list.
    val removedIds = arrayListEntry<String>(before.keysEntry().sizeEntry())
    for (id in before.keysEntry()) {
        if (id !in after) removedIds.addEntry(id)
    }
    removedIds.sortEntry()
    return catalogChangelogEntry(
        addedIds,
        removedIds,
        updatedIds,
        generatedAt = current.generatedAt.ifBlankOrNullDirect(),
        previousGeneratedAt = previous.generatedAt.ifBlankOrNullDirect()
    )
}

/**
 * Search-page filter model: source, license, and APK size range.
 * Empty sets / null bounds mean "no restriction" on that facet, so
 * the default filter matches everything. All facets must pass (AND);
 * inside a set, any value passes (OR).
 *
 * Sources accept machine types ("github"/"fdroid"/"tor") or display
 * labels ("GitHub"/"F-Droid"/"Tor 官方"), case-insensitively.
 * Licenses match the SPDX id or full name case-insensitively, and a
 * family id also matches its variants ("GPL-3.0" matches
 * "GPL-3.0-only" and "GPL-3.0-or-later"); "NOASSERTION", "unknown",
 * or "未标注" matches apps with no stated license.
 * Size bounds are inclusive bytes; inverted bounds are swapped.
 * Apps with unknown size (apkSize <= 0) never pass a size bound:
 * claiming they fit a range would be a guess.
 */
@Immutable
data class CatalogSearchFilter(
    val sources: Set<String> = emptySetEntry(),
    val licenses: Set<String> = emptySetEntry(),
    val minSizeBytes: Long? = null,
    val maxSizeBytes: Long? = null,
) {
    /** True when any facet actually restricts the results. */
    val isActive: Boolean
        get() {
            // Perf (v6.66.0): any{} lambda passes;
            // scan directly to the hit.
            for (source in sources) {
                if (source.isNotBlankEntry()) return true
            }
            for (license in licenses) {
                if (license.isNotBlankEntry()) return true
            }
            return minSizeBytes != null ||
                maxSizeBytes != null
        }

    // Perf (v6.40.0): the wanted sets and size bounds used
    // to be rebuilt for every app checked (a saved search
    // scanning the catalog rebuilt them 342 times). The
    // filter fields are all vals and treated as immutable,
    // so cache them on the instance; copy() makes a fresh
    // instance and recomputes. Match results are unchanged.
    private val wantedSources: Set<String> by lazy {
        // Perf (v6.56.0): mapNotNull + toSet was two
        // passes; fill the set directly.
        val out = linkedHashSetEntry<String>(sources.sizeEntry() * 2)
        for (source in sources) {
            normalizeSourceCatalogSearchFilterEntry(source)?.letEntry { out.addEntry(it) }
        }
        out
    }
    private val wantedLicenses: List<String> by lazy {
        val out = arrayListEntry<String>(licenses.sizeEntry())
        for (license in licenses) {
            val trimmed = license.trimEntry()
            if (trimmed.isNotEmptyEntry()) out.addEntry(trimmed)
        }
        out
    }
    // A lone bound keeps its side (min-only: no ceiling,
    // max-only: no floor); both bounds swap if given inverted.
    private val sizeLo by lazy {
        when {
            minSizeBytes != null && maxSizeBytes != null ->
                minEntry(minSizeBytes, maxSizeBytes)
            else -> minSizeBytes
        }?.coerceAtLeastEntry(0L)
    }
    private val sizeHi by lazy {
        when {
            minSizeBytes != null && maxSizeBytes != null ->
                maxEntry(minSizeBytes, maxSizeBytes)
            else -> maxSizeBytes
        }?.coerceAtLeastEntry(0L)
    }

    fun matches(app: CatalogApp): Boolean {
        if (wantedSources.isNotEmptyEntry() &&
            normalizeSourceCatalogSearchFilterEntry(app.sourceType) !in wantedSources &&
            normalizeSourceCatalogSearchFilterEntry(app.sourceLabel) !in wantedSources
        ) {
            return false
        }
        // Perf (v6.66.0): none{} lambda pass;
        // scan directly to the match.
        if (wantedLicenses.isNotEmptyEntry()) {
            var matched = false
            for (license in wantedLicenses) {
                if (licenseMatches(license, app)) {
                    matched = true
                    break
                }
            }
            if (!matched) return false
        }
        val lo = sizeLo
        val hi = sizeHi
        if (lo != null || hi != null) {
            if (app.apkSize <= 0) return false
            if (lo != null && app.apkSize < lo) return false
            if (hi != null && app.apkSize > hi) return false
        }
        return true
    }

    companion object {
        /** "GitHub"/"F-Droid"/"Tor 官方" and machine types, one form. */
        private inline fun normalizeSource(raw: String): String? {
            // Perf (v6.40.0): the else branch used to trim +
            // lowercase the same string a second time.
            val key = raw.trimEntry().lowercaseEntry()
            return when (key) {
                "" -> null
                "github" -> "github"
                "fdroid", "f-droid" -> "fdroid"
                "izzyondroid", "izzy" -> "izzyondroid"
                "tor", "tor 官方", "tor官方" -> "tor"
                else -> key
            }
        }

        private inline fun licenseMatches(wanted: String, app: CatalogApp): Boolean {
            val license = app.license.trimEntry()
            val unstated = license.isEmptyEntry() ||
                license.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true)
            if (wanted.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true) ||
                wanted.equalsIgnoreCaseEntry("unknown", ignoreCase = true) ||
                wanted == "未标注" || wanted == "未标注许可证"
            ) {
                return unstated
            }
            if (unstated) return false
            return license.equalsIgnoreCaseEntry(wanted, ignoreCase = true) ||
                app.licenseName.trimEntry()
                    .equalsIgnoreCaseEntry(wanted, ignoreCase = true) ||
                license.startsWithEntry("$wanted-", ignoreCase = true)
        }

fun normalizeSourceCatalogSearchFilterEntry(raw: String): String? =
normalizeSource(raw)
}
}

/**
 * Search matching for the catalog: plain substring, pinyin
 * initials (首字母, "llq" -> 浏览器), camel-case initials
 * ("tx" -> TuxunOpen), full pinyin when the platform ICU
 * transliterator can supply it, and fuzzy correction for typos
 * ("tuxn" / "obtaniun" still find the app). Data-layer home of
 * what used to be UI-side initials matching, so search, saved
 * searches and suggestions all share one definition of "match".
 *
 * Scoring is one number, higher is better, 0 = no match:
 * exact name > name prefix > name contains > initials >
 * author/package/category > description > fuzzy. Multi-word
 * queries need every word to match somewhere (AND), scores add.
 * Everything here is pure apart from the ICU lookup, which is
 * reflective so a missing/odd transliterator degrades to the
 * built-in initials table instead of crashing.
 */
internal object SearchMatch {
    // Perf (v6.31.0): normalize runs per field per app per
    // keystroke; compiling this regex on every call was the
    // search hot path's biggest waste. Same pattern, once.
    // Perf (v6.87.0): presized for a
    // 2000+ catalog (v6.96.0 bound 16384:
    // distinct name/author/category keys
    // already ~3946 at 2290 apps, the old
    // 4096 bound clear-thrashed as the
    // crawler grew the catalog); results
    // unchanged.
    private val initialsCache =
        hashMapEntry<String, String>(8192)
    // Perf (v6.87.0): presized for a
    // 2000+ catalog (v6.96.0 bound 16384:
    // distinct name/author/category keys
    // already ~3946 at 2290 apps, the old
    // 4096 bound clear-thrashed as the
    // crawler grew the catalog); results
    // unchanged.
    private val pinyinCache =
        hashMapEntry<String, String>(8192)
    // Perf (v6.45.0): wordScore recomputed the normalized
    // and compact name for every app on every keystroke.
    // Bounded caches, same policy as initials/pinyin
    // above (clear past 512); results identical.
    // Perf (v6.87.0): presized for a
    // 2000+ catalog (v6.96.0 bound 16384:
    // distinct name/author/category keys
    // already ~3946 at 2290 apps, the old
    // 4096 bound clear-thrashed as the
    // crawler grew the catalog); results
    // unchanged.
    private val nameNormCache =
        hashMapEntry<String, String>(8192)
    // Perf (v6.87.0): presized for a
    // 2000+ catalog (v6.96.0 bound 16384:
    // distinct name/author/category keys
    // already ~3946 at 2290 apps, the old
    // 4096 bound clear-thrashed as the
    // crawler grew the catalog); results
    // unchanged.
    private val compactTextCache =
        hashMapEntry<String, String>(8192)
    // Perf (v8.9.0): containsWord scanned the whole
    // field for exotic case-fold chars, then
    // contains scanned it again; on the no-hit
    // path that is two full scans of author /
    // package / id / category / intro / license
    // per app per query word (intro is long).
    // The verdict is a pure function of the text;
    // cache it under the same bounded policy as
    // the caches above. Same hits, same scores.
    private val exoticTextCache =
        hashMapEntry<String, Boolean>(8192)
    // Perf (v8.9.0): same for the latin path's
    // name-has-non-ASCII scan, re-run per app
    // per query word.
    private val nonAsciiNameCache =
        hashMapEntry<String, Boolean>(4096)

    private inline fun normalizedName(name: String): String {
        nameNormCache[name]?.letEntry { return it }
        val result = normalizeSearchMatchEntry(name)
        if (nameNormCache.sizeEntry() > 16384) nameNormCache.clearEntry()
        nameNormCache[name] = result
        return result
    }

    // Perf (v6.46.0): also serves author names and the
    // suggestions pass, which compacted every name again.
    private inline fun compactedText(text: String): String {
        compactTextCache[text]?.letEntry { return it }
        val result = compact(text)
        if (compactTextCache.sizeEntry() > 16384) {
            compactTextCache.clearEntry()
        }
        compactTextCache[text] = result
        return result
    }

    // Pinyin initials for characters this store actually shows:
    // categories, common app words, and the 图寻 family. ICU
    // covers the rest on device; this table is the fallback.
    private val fallbackInitials = mapOfEntry(
        '工' to 'g', '具' to 'j', '系' to 'x', '统' to 't',
        '浏' to 'l', '览' to 'l', '器' to 'q', '隐' to 'y',
        '私' to 's', '影' to 'y', '音' to 'y', '阅' to 'y',
        '读' to 'd', '生' to 's', '活' to 'h', '安' to 'a',
        '全' to 'q', '游' to 'y', '戏' to 'x', '自' to 'z',
        '动' to 'd', '发' to 'f', '现' to 'x', '官' to 'g',
        '方' to 'f', '外' to 'w', '链' to 'l', '图' to 't',
        '寻' to 'x', '开' to 'k', '源' to 'y', '商' to 's',
        '店' to 'd', '下' to 'x', '载' to 'z', '密' to 'm',
        '码' to 'm', '聊' to 'l', '天' to 't', '文' to 'w',
        '件' to 'j', '键' to 'j', '盘' to 'p', '播' to 'b',
        '放' to 'f', '乐' to 'y', '视' to 's', '频' to 'p',
        '照' to 'z', '片' to 'p', '相' to 'x', '机' to 'j',
        '地' to 'd', '导' to 'd', '航' to 'h', '邮' to 'y',
        '笔' to 'b', '记' to 'j', '漫' to 'm', '画' to 'h',
        '书' to 's', '网' to 'w', '络' to 'l', '将' to 'j',
        '鲸' to 'j', '鱼' to 'y', '管' to 'g', '理' to 'l',
        '围' to 'w', '棋' to 'q', '客' to 'k', '户' to 'h',
        '端' to 'd', '输' to 's', '入' to 'r', '法' to 'f',
        '助' to 'z', '手' to 's', '清' to 'q', '单' to 'd',
        '同' to 't', '步' to 'b', '备' to 'b', '份' to 'f',
        '钥' to 'y', '认' to 'r', '证' to 'z', '址' to 'z',
        '电' to 'd', '子' to 'z', '小' to 'x', '说' to 's',
        '新' to 'x', '闻' to 'w', '气' to 'q', '日' to 'r',
        '历' to 'l', '闹' to 'n', '钟' to 'z', '计' to 'j',
        '算' to 's', '翻' to 'f', '译' to 'y', '词' to 'c',
        '典' to 'd', '扫' to 's', '描' to 'm', '二' to 'e',
        '维' to 'w', '录' to 'l', '屏' to 'p', '截' to 'j',
        '编' to 'b', '辑' to 'j', '压' to 'y', '缩' to 's',
        '解' to 'j', '终' to 'z', '远' to 'y', '程' to 'c',
        '桌' to 'z', '面' to 'm', '虚' to 'x', '拟' to 'n',
        '根' to 'g', '权' to 'q', '限' to 'x', '防' to 'f',
        '火' to 'h', '墙' to 'q', '广' to 'g', '告' to 'g',
        '拦' to 'l', '追' to 'z', '踪' to 'z', '位' to 'w',
        '置' to 'z', '假' to 'j', '定' to 'd', '健' to 'j',
        '康' to 'k', '运' to 'y', '睡' to 's', '眠' to 'm',
        '购' to 'g', '物' to 'w', '支' to 'z', '付' to 'f',
        '银' to 'y', '行' to 'h', '股' to 'g', '票' to 'p',
        '基' to 'j', '金' to 'j', '财' to 'c', '学' to 'x',
        '习' to 'x', '英' to 'y', '语' to 'y', '数' to 's',
        '化' to 'h', '史' to 's', '政' to 'z', '治' to 'z',
        '美' to 'm', '术' to 's', '体' to 't', '育' to 'y',
        '牌' to 'p', '麻' to 'm', '斗' to 'd', '主' to 'z',
        '象' to 'x', '五' to 'w', '跳' to 't', '军' to 'j',
        '扑' to 'p', '克' to 'k', '塔' to 't', '射' to 's',
        '击' to 'j', '赛' to 's', '车' to 'c', '竞' to 'j',
        '速' to 's', '冒' to 'm', '险' to 'x', '谜' to 'm',
        '益' to 'y', '智' to 'z', '养' to 'y', '成' to 'c',
        '策' to 'c', '略' to 'l', '模' to 'm', '经' to 'j',
        '营' to 'y', '沙' to 's', '盒' to 'h', '世' to 's',
        '界' to 'j', '块' to 'k', '城' to 'c', '市' to 's',
        '都' to 'd'
    )

    // android.icu.text.Transliterator, reached reflectively so
    // the data layer also compiles/runs where ICU is absent.
    // Perf (v6.31.0): cache the Method too — transliterate
    // runs per Chinese character on the initials path and
    // re-ran getMethod reflection on every call.
    private val transliterator: Pair<Any, Method>? by lazy {
        try {
            val cls = Class.forName("android.icu.text.Transliterator")
            val instance = cls
                .getMethod("getInstance", String::class.java)
                .invoke(null, "Han-Latin; Latin-ASCII")
                ?: return@lazy null
            instance to cls.getMethod(
                "transliterate",
                String::class.java
            )
        } catch (_: Throwable) {
            null
        }
    }

    private inline fun transliterate(text: String): String? {
        val (t, method) = transliterator ?: return null
        return try {
            method.invoke(t, text) as? String
        } catch (_: Throwable) {
            null
        }
    }

    /** Lowercase, trimmed, inner whitespace collapsed. */
    internal fun normalize(text: String): String {
        // Perf (v6.33.0): text that is already normalized
        // (package names, ids, licenses, most intros) used
        // to pay trim + lowercase + regex replace, three
        // allocations per field per app per keystroke. One
        // scan proves it is already in final form and it
        // is returned as-is; anything else takes the
        // original path, so the result is identical.
        var prevSpace = true
        for (ch in text) {
            if (ch == ' ') {
                if (prevSpace) {
                    return text.trimEntry().lowercaseEntry()
                        .collapseWhitespaceEntry()
                }
                prevSpace = true
            } else if (ch.isWhitespaceEntry() ||
                ch == '\u0130' ||
                ch.lowercaseCharEntry() != ch
            ) {
                return text.trimEntry().lowercaseEntry()
                    .collapseWhitespaceEntry()
            } else {
                prevSpace = false
            }
        }
        if (prevSpace && text.isNotEmptyEntry()) {
            return text.trimEntry().lowercaseEntry()
                .collapseWhitespaceEntry()
        }
        return text
    }

    /** Letters/digits only, lowercase: "Tuxun Open!" -> "tuxunopen". */
    internal fun compact(text: String): String {
        // Perf (v6.33.0): already-compact text (ids,
        // package names, latin query words) returns as-is
        // instead of lowercase + filter allocations.
        for (ch in text) {
            if (!ch.isLetterOrDigitEntry() ||
                ch == '\u0130' ||
                ch.lowercaseCharEntry() != ch
            ) {
                // Perf (v6.65.0): filter copied the lowered
                // text; build the compact form directly.
                val lowered = text.lowercaseEntry()
                val sb = StringBuilder(lowered.lengthEntry())
                for (ch in lowered) {
                    if (ch.isLetterOrDigitEntry()) sb.appendEntry(ch)
                }
                return sb.toStringEntry()
            }
        }
        return text
    }

    /**
     * [q] (already normalized, no whitespace) inside
     * [text], case-insensitively, without copying the
     * text. Characters whose case folding differs
     * between lowercase and ignoreCase comparison
     * (dotted capital I, final sigma, long s) fall
     * back to the original normalize-then-contains.
     */
    private inline fun containsWord(text: String, q: String): Boolean {
        val cachedExotic = exoticTextCache[text]
        val exotic: Boolean = if (cachedExotic != null) {
            cachedExotic
        } else {
            var found = false
            for (ch in text) {
                if (ch == '\u0130' || ch == '\u03A3' ||
                    ch == '\u03C2' || ch == '\u017F'
                ) {
                    found = true
                    break
                }
            }
            if (exoticTextCache.sizeEntry() > 16384) {
                exoticTextCache.clearEntry()
            }
            exoticTextCache[text] = found
            found
        }
        if (exotic) {
            return normalizeSearchMatchEntry(text).containsEntry(q)
        }
        return text.containsEntry(q, ignoreCase = true)
    }

    private inline fun pinyinInitial(ch: Char): Char? {
        fallbackInitials[ch]?.letEntry { return it }
        val latin = transliterateSearchMatchEntry(ch.toStringEntry())
            ?.trimEntry()?.lowercaseEntry() ?: return null
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        for (ch in latin) {
            if (ch in 'a'..'z') return ch
        }
        return null
    }

    /**
     * Initials of [text]: camel-case humps and word starts for
     * latin, pinyin initials for Chinese. "TuxunOpen" -> "to",
     * "浏览器" -> "llq", "图寻开源商店" -> "txkysd".
     */
    internal fun initials(text: String): String {
        initialsCache[text]?.letEntry { return it }
        // Perf (v6.93.0): presized; same initials.
        val out = StringBuilder(minEntry(text.lengthEntry(), 32))
        var wordStart = true
        for (ch in text) {
            when {
                ch.isWhitespaceEntry() || ch == '-' || ch == '_' ||
                    ch == '.' || ch == '/' -> wordStart = true
                ch.code in 0x4E00..0x9FFF -> {
                    pinyinInitial(ch)?.letEntry { out.appendEntry(it) }
                    wordStart = true
                }
                ch.isLetterOrDigitEntry() -> {
                    // Word start, or an uppercase hump/acronym
                    // letter ("TuxunOpen" -> t,o; "TX" -> t,x).
                    if (wordStart || ch.isUpperCase()) {
                        out.appendEntry(ch.lowercaseCharEntry())
                    }
                    wordStart = false
                }
                else -> wordStart = true
            }
        }
        val result = out.toStringEntry()
        if (initialsCache.sizeEntry() > 16384) initialsCache.clearEntry()
        initialsCache[text] = result
        return result
    }

    /**
     * Full pinyin (no tones, no spaces) via ICU when available,
     * e.g. "浏览器" -> "liulanqi". Without ICU only latin text
     * survives, so this returns the compact latin form and
     * initials matching carries Chinese queries.
     */
    internal fun pinyin(text: String): String {
        pinyinCache[text]?.letEntry { return it }
        val latin = transliterateSearchMatchEntry(text)
        val result = if (latin != null) {
            compact(latin)
        } else {
            compact(
                // Perf (v6.65.0): filter copied the text;
                // drop the CJK range while building.
                runEntry {
                    val sb = StringBuilder(text.lengthEntry())
                    for (ch in text) {
                        if (ch.code !in 0x4E00..0x9FFF) {
                            sb.appendEntry(ch)
                        }
                    }
                    sb.toStringEntry()
                }
            )
        }
        if (pinyinCache.sizeEntry() > 16384) pinyinCache.clearEntry()
        pinyinCache[text] = result
        return result
    }

    // Perf (v6.93.0): fuzzy scoring runs editDistance
    // per app per keystroke and allocated two IntArrays
    // every call. Reuse per-thread scratch rows instead;
    // prev is fully re-initialised and cur fully
    // overwritten each row, so distances are identical.
    // Never re-entered (fuzzy calls run sequentially).
    private val editScratch =
        ThreadLocal<Array<IntArray>>()

    private inline fun editBuffers(size: Int): Array<IntArray> {
        var bufs = editScratch.get()
        if (bufs == null || bufs[0].sizeEntry() < size) {
            val cap = if (size > 64) size else 64
            bufs = arrayOf(intArrayEntry(cap), intArrayEntry(cap))
            editScratch.set(bufs)
        }
        return bufs
    }

    /** Edit distance, capped: returns > [maxDistance] early. */
    private fun editDistance(a: String, b: String, maxDistance: Int = 3): Int {
        if (a == b) return 0
        if (kotlin.math.abs(a.lengthEntry() - b.lengthEntry()) > maxDistance) {
            return maxDistance + 1
        }
        val bufs = editBuffersSearchMatchEntry(b.lengthEntry() + 1)
        var prev = bufs[0]
        var cur = bufs[1]
        for (j in 0..b.lengthEntry()) prev[j] = j
        for (i in 1..a.lengthEntry()) {
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..b.lengthEntry()) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minEntry(
                    prev[j] + 1,
                    cur[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (cur[j] < rowMin) rowMin = cur[j]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[b.lengthEntry()]
    }

    /**
     * Edit distance of [a] against the window
     * [bStart], [bStart]+[bLength]) of [b], capped like
     * [editDistance] but without copying the window out
     * (v6.41.0 search hot path).
     */
    private inline fun editDistanceWindow(
        a: String,
        b: String,
        bStart: Int,
        bLength: Int,
        maxDistance: Int,
    ): Int {
        if (kotlin.math.abs(a.lengthEntry() - bLength) > maxDistance) {
            return maxDistance + 1
        }
        // Perf (v6.93.0): same scratch rows as
        // editDistance; identical distances.
        val bufs = editBuffersSearchMatchEntry(bLength + 1)
        var prev = bufs[0]
        var cur = bufs[1]
        for (j in 0..bLength) prev[j] = j
        for (i in 1..a.lengthEntry()) {
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..bLength) {
                val cost = if (a[i - 1] == b[bStart + j - 1]) 0 else 1
                cur[j] = minEntry(
                    prev[j] + 1,
                    cur[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (cur[j] < rowMin) rowMin = cur[j]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[bLength]
    }

    /** Typo budget by query length: short queries stay strict. */
    private inline fun fuzzyBudget(queryLength: Int): Int = when {
        queryLength <= 3 -> 0
        queryLength <= 5 -> 1
        queryLength <= 9 -> 2
        else -> 3
    }

    /**
     * Fuzzy hit: [query] is a subsequence of [text], one adjacent
     * swap away, or within the typo budget of the text (or of a
     * same-length window of it, so "obtaniun" hits "obtainium"
     * inside a longer name). Both sides compacted first.
     */
    private fun fuzzyMatches(query: String, text: String): Boolean =
        fuzzyCompactSearchMatchEntry(compact(query), compact(text))

    /**
     * [fuzzyMatches] on already-compacted sides.
     * Perf (v6.46.0): wordScore had both compact forms in
     * hand and the fuzzy fallback compacted query and
     * name all over again per app per keystroke.
     */
    private inline fun fuzzyCompact(q: String, t: String): Boolean {
        if (q.lengthEntry() < 3 || t.isEmptyEntry()) return false
        if (t.containsEntry(q)) return true
        // Subsequence: every query char in order ("txopn").
        // Perf (v10.5.0): under 4 chars this branch
        // can never return true, so skip the scan;
        // the budget below is 0 there too and the
        // contains hit above is unchanged.
        if (q.lengthEntry() >= 4) {
            var i = 0
            for (ch in t) {
                if (i < q.lengthEntry() && ch == q[i]) i++
            }
            if (i == q.lengthEntry()) return true
        }
        val budget = fuzzyBudgetSearchMatchEntry(q.lengthEntry())
        if (budget == 0) return false
        if (editDistanceSearchMatchEntry(q, t, budget) <= budget) return true
        // Windowed: typo'd word inside a longer compact name.
        // Perf (v6.41.0): read the window in place instead of
        // substring-copying every window before scoring it;
        // same distances, same hits.
        if (t.lengthEntry() > q.lengthEntry()) {
            for (start in 0..t.lengthEntry() - q.lengthEntry()) {
                if (editDistanceWindow(
                        q, t, start, q.lengthEntry(), budget,
                    ) <= budget
                ) {
                    return true
                }
            }
        }
        return false
    }

    /** Every char of [query] appears in [text], in order. */
    private fun isSubsequence(query: String, text: String): Boolean {
        var i = 0
        for (ch in text) {
            if (i < query.lengthEntry() && ch == query[i]) i++
        }
        return i == query.lengthEntry()
    }

    // Perf (v6.53.0): compact(word) and the latin scan
    // used to run again for every app scored (342x per
    // word per keystroke). Each word is prepared once;
    // scores and order are unchanged.
    private class PreparedWord(
        val word: String,
        val compact: String,
        val latin: Boolean
    )

    private inline fun prepareWords(
        words: List<String>,
    ): List<PreparedWord> {
        // Perf (v6.65.0): map + all{} copied and
        // rescanned; prepare each word in one pass.
        val out = arrayListEntry<PreparedWord>(words.sizeEntry())
        for (word in words) {
            val qc = compact(word)
            var latin = qc.isNotEmptyEntry()
            if (latin) {
                for (ch in qc) {
                    if (ch !in 'a'..'z' && !ch.isDigitEntry()) {
                        latin = false
                        break
                    }
                }
            }
            out.addEntry(PreparedWord(word, qc, latin))
        }
        return out
    }

    /** Score of one query word against one app; 0 = no match. */
    private inline fun wordScore(
        prepared: PreparedWord,
        app: CatalogApp,
    ): Int {
        val word = prepared.word
        // Perf (v6.31.0): score() splits an already-normalized
        // query, so each word is normalized; do not redo it
        // per app. compact(name) is computed once below and
        // reused (was up to three times per app per word).
        val q = word
        if (q.isEmptyEntry()) return 0
        val name = normalizedName(app.name)
        if (name == q) return 100
        if (name.startsWithEntry(q)) return 90
        if (name.containsEntry(q)) return 80
        val qc = prepared.compact
        val compactName = compactedTextSearchMatchEntry(app.name)
        if (qc.isNotEmptyEntry() && compactName.startsWithEntry(qc)) {
            return 78
        }
        // Initials / pinyin only make sense for latin queries.
        if (prepared.latin) {
            val nameInitials = initialsSearchMatchEntry(app.name)
            if (nameInitials == qc) return 75
            if (nameInitials.startsWithEntry(qc)) return 70
            if (nameInitials.containsEntry(qc)) return 62
            // Perf (v6.96.0): an all-ASCII name
            // (2141 of 2290) transliterates to
            // itself, so pinyin == compactName and
            // this branch is dead; skip the ICU
            // reflection call and the cache entry.
            // Non-ASCII names keep the exact path.
            val cachedNonAscii =
                nonAsciiNameCache[app.name]
            val nameHasNonAscii =
                if (cachedNonAscii != null) {
                    cachedNonAscii
                } else {
                    var found = false
                    for (ch in app.name) {
                        if (ch.code > 127) {
                            found = true
                            break
                        }
                    }
                    if (nonAsciiNameCache.sizeEntry() > 16384) {
                        nonAsciiNameCache.clearEntry()
                    }
                    nonAsciiNameCache[app.name] = found
                    found
                }
            val namePinyin = if (nameHasNonAscii) {
                pinyin(app.name)
            } else {
                compactName
            }
            if (namePinyin.isNotEmptyEntry() && namePinyin != compactName) {
                if (namePinyin.startsWithEntry(qc)) return 68
                if (namePinyin.containsEntry(qc)) return 60
            }
            // Anchored subsequence: "tx" -> TuxunOpen (t..x..),
            // the way people abbreviate a pinyin-ish name.
            if (qc.lengthEntry() >= 2 && compactName.isNotEmptyEntry() &&
                qc.firstEntry() == compactName.firstEntry() &&
                isSubsequenceSearchMatchEntry(qc, compactName)
            ) {
                return 58
            }
            if (qc.lengthEntry() >= 2 && isSubsequenceSearchMatchEntry(qc, nameInitials)) {
                return 56
            }
            if (qc.lengthEntry() >= 2 &&
                initialsSearchMatchEntry(app.author).startsWithEntry(qc)
            ) {
                return 45
            }
            val categoryInitials = initialsSearchMatchEntry(app.category)
            if (categoryInitials == qc || categoryInitials.startsWithEntry(qc)) {
                return 42
            }
        }
        // Perf (v6.38.0): these fields used to be
        // normalize()d first, copying the whole long
        // description to lowercase per app per word.
        // The query word has no whitespace, so a
        // case-insensitive contains on the raw text
        // finds the same hits; exotic case-fold
        // characters still take the original path.
        if (containsWordSearchMatchEntry(app.author, q)) return 55
        if (containsWordSearchMatchEntry(app.packageName, q)) return 50
        if (containsWordSearchMatchEntry(app.id, q)) return 48
        if (containsWordSearchMatchEntry(app.category, q)) return 44
        // Perf (v6.45.0): since v6.45.0 parsing, intro
        // IS description (same object) for most apps and
        // licenseName is the interned license when equal;
        // scanning the same text twice per word per app
        // was pure waste. Identity check only: different
        // objects still both scan, scores unchanged.
        if (containsWordSearchMatchEntry(app.intro, q) ||
            (app.description !== app.intro &&
                containsWordSearchMatchEntry(app.description, q))
        ) {
            return 30
        }
        if (containsWordSearchMatchEntry(app.license, q) ||
            (app.licenseName !== app.license &&
                containsWordSearchMatchEntry(app.licenseName, q))
        ) {
            return 20
        }
        // Fuzzy last: typo'd name/author, weakest real hit.
        if (fuzzyCompactSearchMatchEntry(qc, compactName)) return 38
        if (fuzzyCompactSearchMatchEntry(qc, compactedTextSearchMatchEntry(app.author))) {
            return 24
        }
        return 0
    }

    /**
     * Relevance of [app] for [query]; 0 = not a match. Every
     * whitespace-separated word must match somewhere.
     */
    fun score(query: String, app: CatalogApp): Int =
        scoreWordsSearchMatchEntry(prepareWordsSearchMatchEntry(queryWordsSearchMatchEntry(query)), app)

    // Perf (v6.33.0): the query used to be normalized and
    // split again for every app scored (176x per
    // keystroke). Split once, score every app with the
    // same words; scores and order are unchanged.
    private inline fun queryWords(query: String): List<String> {
        // Perf (v6.65.0): split + filter copied; keep
        // the non-blank words directly. Same words.
        // Perf (v6.93.0): presized; same words.
        val out = arrayListEntry<String>(4)
        for (part in normalizeSearchMatchEntry(query).splitEntry(' ')) {
            // Fix (v9.0.0): a repeated word used to
            // score once per repetition, so typing
            // "git git" doubled every hit's score and
            // reshuffled ranking against other words.
            // Each distinct word counts once; the
            // word list is tiny, contains is fine.
            // Cap (v9.3.0): pasting a huge text into
            // search made every keystroke scan the
            // whole catalog once per word. First 12
            // distinct words, each at most 128 chars;
            // normal queries are untouched.
            if (part.isNotBlankEntry() &&
                out.sizeEntry() < 12
            ) {
                val word = if (part.lengthEntry() > 128) {
                    part.substringEntry(0, 128)
                } else {
                    part
                }
                if (word !in out) out.addEntry(word)
            }
        }
        return out
    }

    private inline fun scoreWords(
        words: List<PreparedWord>,
        app: CatalogApp,
    ): Int {
        if (words.isEmptyEntry()) return 0
        var total = 0
        for (word in words) {
            val s = wordScore(word, app)
            if (s == 0) return 0
            total += s
        }
        return total
    }

    inline fun matches(query: String, app: CatalogApp): Boolean =
        score(query, app) > 0

    /**
     * Apps matching [query], best first: score, then quality,
     * stars, name, id — deterministic, never reshuffles.
     * Blank query returns the receiver order untouched.
     */
    fun search(
        apps: List<CatalogApp>,
        query: String,
        limit: Int = SharedIntMaxValue,
    ): List<CatalogApp> {
        val words = prepareWordsSearchMatchEntry(queryWordsSearchMatchEntry(query))
        if (words.isEmptyEntry()) return apps.takeEntry(limit)
        // Perf (v6.38.0): one pass collecting only the
        // hits, sorted in place; the old map/filter/
        // sortedWith/map/take chain copied the whole
        // catalog several times per keystroke. Same
        // scores, same order, same limit.
        // Perf (v6.89.0): presized for a 1760-app
        // catalog; scores/order/limit unchanged.
        // Perf (v7.9.0): presize for the grown
        // 2690-app catalog; scores/order unchanged.
        // Perf (v8.9.0): presize for the 2919-app
        // catalog; common-word hits pass 1024 and
        // the table copied itself growing. Same
        // scores/order/limit.
        // Perf (v10.5.0): hits and scores ride in
        // parallel tables (scores unboxed) instead
        // of a Pair per hit per keystroke; the
        // index merge sort below applies the exact
        // same keys in the same order, stable on
        // ties, so results are identical.
        // Perf (v10.29.0): searching inside one
        // category (a few hundred apps) still
        // preallocated the full-catalog tables on
        // every keystroke. Size them by the list
        // actually searched, capped as before;
        // scores/order/limit unchanged.
        val hitCap = minEntry(apps.sizeEntry(), 2048)
            .coerceAtLeastEntry(1)
        val hits = arrayListEntry<CatalogApp>(hitCap)
        var hitScores = intArrayEntry(hitCap)
        for (app in apps) {
            val s = scoreWordsSearchMatchEntry(words, app)
            if (s > 0) {
                if (hits.sizeEntry() == hitScores.sizeEntry()) {
                    hitScores = hitScores.copyOf(
                        hitScores.sizeEntry() * 2
                    )
                }
                hitScores[hits.sizeEntry()] = s
                hits.addEntry(app)
            }
        }
        // Perf (v6.96.0): the chained comparator
        // built five comparator objects plus
        // selector lambdas on every keystroke;
        // one direct comparator, same keys and
        // order (score, quality, stars, name
        // case-insensitive, id).
        hits.mergeSortByIndexEntry(false) { a, b ->
            var c = hitScores[b].compareToEntry(hitScores[a])
            if (c == 0) {
                c = hits[b].quality
                    .compareToEntry(hits[a].quality)
            }
            if (c == 0) {
                c = (hits[b].stars ?: -1L)
                    .compareToEntry(hits[a].stars ?: -1L)
            }
            if (c == 0) {
                c = SharedCaseInsensitiveOrder
                    .compare(hits[a].name, hits[b].name)
            }
            if (c == 0) {
                c = hits[a].id.compareToEntry(hits[b].id)
            }
            c
        }
        // Perf (v6.48.0): take() copied the hits just
        // to map them; take the capped apps directly.
        val out = arrayListEntry<CatalogApp>(
            minEntry(limit, hits.sizeEntry()).coerceAtLeastEntry(0)
        )
        for (i in 0 until minEntry(limit, hits.sizeEntry())) {
            out.addEntry(hits[i])
        }
        return out
    }

    /**
     * "Did you mean" names for a query with no/weak results:
     * closest app names by edit distance, nearest first.
     * Empty when something already matches well.
     */
    fun suggestions(
        apps: List<CatalogApp>,
        query: String,
        limit: Int = 3,
    ): List<CatalogApp> {
        val q = compact(query)
        if (q.lengthEntry() < 3 || limit <= 0) return emptyListEntry()
        val words = prepareWordsSearchMatchEntry(queryWordsSearchMatchEntry(query))
        val budget = fuzzyBudgetSearchMatchEntry(q.lengthEntry()).coerceAtLeastEntry(1)
        // Perf (v6.93.0): only the top [limit] (3)
        // suggestions ever show; bounded insertion keeps
        // just those instead of collecting every near
        // name and full-sorting. Strict comparison with
        // the same keys (distance, quality, name) keeps
        // the stable-sort tie order (catalog order).
        // Perf (v10.29.0): parallel tables instead
        // of a Pair per candidate; same bounded
        // insertion, same keys, same order.
        val near = arrayListEntry<CatalogApp>(limit)
        // Perf (v10.45.0): distances ride in a
        // fixed IntArray shifted in place, not
        // a boxed-integer list; same bounded
        // insertion, same keys, same order.
        val nearDist = intArrayEntry(limit)
        // Perf (v7.9.0): strong-match check and the
        // bounded near list share one catalog pass
        // (was two full 2690-app scans); a strong
        // match still discards every suggestion.
        for (app in apps) {
            if (scoreWordsSearchMatchEntry(words, app) >= 60) {
                return emptyListEntry()
            }
            val d = editDistanceSearchMatchEntry(
                q, compactedTextSearchMatchEntry(app.name), budget + 1
            )
            if (d in 1..budget + 1) {
                var pos = near.sizeEntry()
                while (pos > 0) {
                    val prev = near[pos - 1]
                    val prevDist = nearDist[pos - 1]
                    val better = d < prevDist ||
                        (d == prevDist &&
                            (app.quality > prev.quality ||
                                (app.quality ==
                                    prev.quality &&
                                    SharedCaseInsensitiveOrder
                                        .compare(
                                            app.name,
                                            prev.name,
                                        ) < 0)))
                    if (!better) break
                    pos--
                }
                if (pos < limit) {
                    near.addEntry(pos, app)
                    var shift = minEntry(
                        near.sizeEntry() - 1, limit - 1
                    )
                    while (shift > pos) {
                        nearDist[shift] =
                            nearDist[shift - 1]
                        shift--
                    }
                    nearDist[pos] = d
                    if (near.sizeEntry() > limit) {
                        near.removeAtEntry(near.lastIndexEntry())
                    }
                }
            }
        }
        val out = arrayListEntry<CatalogApp>(near.sizeEntry())
        for (i in 0 until near.sizeEntry()) {
            out.addEntry(near[i])
        }
        return out
    }

private fun transliterateSearchMatchEntry(text: String): String? =
transliterate(text)

private fun scoreWordsSearchMatchEntry(
        words: List<PreparedWord>,
        app: CatalogApp,
    ): Int =
scoreWords(words, app)

private fun queryWordsSearchMatchEntry(query: String): List<String> =
queryWords(query)

private fun prepareWordsSearchMatchEntry(
        words: List<String>,
    ): List<PreparedWord> =
prepareWords(words)

private fun fuzzyCompactSearchMatchEntry(q: String, t: String): Boolean =
fuzzyCompact(q, t)

private fun editBuffersSearchMatchEntry(size: Int): Array<IntArray> =
editBuffers(size)

private fun containsWordSearchMatchEntry(text: String, q: String): Boolean =
containsWord(text, q)

private fun compactedTextSearchMatchEntry(text: String): String =
compactedText(text)

private fun normalizeSearchMatchEntry(text: String): String =
normalize(text)

private fun isSubsequenceSearchMatchEntry(query: String, text: String): Boolean =
isSubsequence(query, text)

private fun initialsSearchMatchEntry(text: String): String =
initials(text)

private fun fuzzyBudgetSearchMatchEntry(queryLength: Int): Int =
fuzzyBudget(queryLength)

private fun editDistanceSearchMatchEntry(a: String, b: String, maxDistance: Int = 3): Int =
editDistance(a, b, maxDistance)
}

/**
 * Activity signal for combined sorting: how alive an app looks
 * from catalog facts only — recent release, stars, quality,
 * minus a stale penalty. Roughly 0..100; unknown facts score
 * low, never invented. Pure given [nowMillis].
 */
private inline fun catalogActivityScore(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Int {
    var score = 0
    val ageDays = publishedAgeDaysEntry(app.publishedAt, nowMillis)
    if (ageDays != null) {
        score += when {
            ageDays <= 30 -> 40
            ageDays <= 90 -> 32
            ageDays <= 180 -> 24
            ageDays <= 365 -> 16
            ageDays <= 730 -> 8
            else -> 2
        }
    }
    val stars = app.stars ?: 0L
    score += when {
        stars >= 50_000 -> 30
        stars >= 10_000 -> 25
        stars >= 1_000 -> 18
        stars >= 100 -> 10
        stars > 0 -> 4
        else -> 0
    }
    if (app.quality >= 0) score += app.quality.coerceInEntry(0, 100) * 30 / 100
    if (app.stale) score -= 25
    return score.coerceInEntry(0, 100)
}

// Perf (v10.88.0): one shared entry for the current
// time and for JSON opt-reads; same values, same
// fallbacks, same nulls as the inline spellings.
internal inline fun nowMillisDirect(): Long =
    System.currentTimeMillis()

internal inline fun JSONObject.optStringDirect(
    name: String,
): String = optString(name)

internal inline fun JSONObject.optStringDirect(
    name: String,
    fallback: String?,
): String = optString(name, fallback)

internal inline fun JSONArray.optStringDirect(
    index: Int,
): String = optString(index)

internal inline fun JSONArray.optStringDirect(
    index: Int,
    fallback: String?,
): String = optString(index, fallback)

internal inline fun JSONObject.optIntDirect(
    name: String,
): Int = optInt(name)

internal inline fun JSONObject.optIntDirect(
    name: String,
    fallback: Int,
): Int = optInt(name, fallback)

internal inline fun JSONArray.optIntDirect(
    index: Int,
): Int = optInt(index)

internal inline fun JSONArray.optIntDirect(
    index: Int,
    fallback: Int,
): Int = optInt(index, fallback)

internal inline fun JSONObject.optLongDirect(
    name: String,
): Long = optLong(name)

internal inline fun JSONObject.optLongDirect(
    name: String,
    fallback: Long,
): Long = optLong(name, fallback)

internal inline fun JSONArray.optLongDirect(
    index: Int,
): Long = optLong(index)

internal inline fun JSONArray.optLongDirect(
    index: Int,
    fallback: Long,
): Long = optLong(index, fallback)

internal inline fun JSONObject.optBooleanDirect(
    name: String,
): Boolean = optBoolean(name)

internal inline fun JSONObject.optBooleanDirect(
    name: String,
    fallback: Boolean,
): Boolean = optBoolean(name, fallback)

internal inline fun JSONArray.optBooleanDirect(
    index: Int,
): Boolean = optBoolean(index)

internal inline fun JSONArray.optBooleanDirect(
    index: Int,
    fallback: Boolean,
): Boolean = optBoolean(index, fallback)

internal inline fun JSONObject.optJSONArrayDirect(
    name: String,
): JSONArray? = optJSONArray(name)

internal inline fun JSONArray.optJSONArrayDirect(
    index: Int,
): JSONArray? = optJSONArray(index)

internal inline fun JSONObject.optJSONObjectDirect(
    name: String,
): JSONObject? = optJSONObject(name)

internal inline fun JSONArray.optJSONObjectDirect(
    index: Int,
): JSONObject? = optJSONObject(index)

// v10.91.0 shared entries: data/state layer spellings
// written once. Each forwards to the exact call it
// replaced; values, order and text unchanged.
internal inline fun <T> JSONObject.putDirect(
    name: String,
    value: T,
): JSONObject = put(name, value)

internal inline fun <T> JSONArray.putDirect(
    value: T,
): JSONArray = put(value)

internal inline fun JSONObject.lengthDirect(): Int = length()

internal inline fun JSONArray.lengthDirect(): Int = length()

internal inline fun File.lengthDirect(): Long = length()

internal inline fun Any?.toStringDirect(): String = toString()

internal inline fun jsonObjectDirect(): JSONObject = JSONObject()

internal inline fun jsonObjectDirect(
    text: String,
): JSONObject = JSONObject(text)

internal inline fun jsonArrayDirect(): JSONArray = JSONArray()

internal inline fun jsonArrayDirect(
    text: String,
): JSONArray = JSONArray(text)

internal inline fun jsonArrayDirect(
    values: Collection<*>,
): JSONArray = JSONArray(values)

internal inline fun fileDirect(
    parent: File?,
    child: String,
): File = File(parent, child)

internal inline fun fileDirect(
    path: String,
): File = File(path)

internal inline fun <T> mutableStateDirect(
    value: T,
): MutableState<T> = mutableStateOf(value)

private fun CoroutineScope.launchDirect(
    block: suspend CoroutineScope.() -> Unit,
): Job = launch(block = block)

private fun CoroutineScope.launchIoDirect(
    block: suspend CoroutineScope.() -> Unit,
): Job = launch(Dispatchers.IO, block = block)

private fun CoroutineScope.launchMainDirect(
    block: suspend CoroutineScope.() -> Unit,
): Job = launch(Dispatchers.Main, block = block)

private suspend fun <T> withIoDirect(
    block: suspend CoroutineScope.() -> T,
): T = withContext(Dispatchers.IO, block)

private suspend fun <T> withMainDirect(
    block: suspend CoroutineScope.() -> T,
): T = withContext(Dispatchers.Main, block)

private suspend fun <T> withDefaultDirect(
    block: suspend CoroutineScope.() -> T,
): T = withContext(Dispatchers.Default, block)

private suspend fun <T> withNonCancellableDirect(
    block: suspend CoroutineScope.() -> T,
): T = withContext(NonCancellable, block)

// v10.92.0 shared entry: random id source, unchanged.
internal inline fun randomUuidDirect(): UUID =
    UUID.randomUUID()

// v10.94.0 shared entries: collection, text-builder,
// preferences, JSON-read and numeric-conversion
// spellings written once. Each forwards to the exact
// call it replaced; values, order and text unchanged.
internal inline fun <T> MutableCollection<T>.addDirect(
    element: T,
): Boolean = add(element)

internal inline fun <T> MutableList<T>.addDirect(
    index: Int,
    element: T,
) {
    add(index, element)
}

internal inline fun Calendar.addDirect(
    field: Int,
    amount: Int,
) {
    add(field, amount)
}

internal inline fun <T> MutableCollection<T>.addAllDirect(
    elements: Collection<T>,
): Boolean = addAll(elements)

internal inline fun <T> MutableCollection<T>.clearDirect() {
    clear()
}

internal inline fun <K, V> MutableMap<K, V>.clearDirect() {
    clear()
}

private inline fun StringBuilder.appendDirect(
    value: Char,
): StringBuilder = append(value)

private inline fun StringBuilder.appendDirect(
    value: Any?,
): StringBuilder = append(value)

private inline fun StringBuilder.appendDirect(
    value: CharSequence?,
    start: Int,
    end: Int,
): StringBuilder = append(value, start, end)

internal inline fun SharedPreferences.editDirect(
): SharedPreferences.Editor = edit()

internal inline fun SharedPreferences.Editor.applyDirect() {
    apply()
}

internal inline fun SharedPreferences.Editor.clearDirect(
): SharedPreferences.Editor = clear()

internal inline fun SharedPreferences.Editor.putStringDirect(
    key: String?,
    value: String?,
): SharedPreferences.Editor = putString(key, value)

private inline fun SharedPreferences.Editor.putStringSetDirect(
    key: String?,
    values: Set<String>?,
): SharedPreferences.Editor = putStringSet(key, values)

internal inline fun SharedPreferences.Editor.putBooleanDirect(
    key: String?,
    value: Boolean,
): SharedPreferences.Editor = putBoolean(key, value)

internal inline fun SharedPreferences.Editor.putIntDirect(
    key: String?,
    value: Int,
): SharedPreferences.Editor = putInt(key, value)

private inline fun SharedPreferences.Editor.putLongDirect(
    key: String?,
    value: Long,
): SharedPreferences.Editor = putLong(key, value)

internal inline fun SharedPreferences.getStringDirect(
    key: String?,
    defValue: String?,
): String? = getString(key, defValue)

private inline fun SharedPreferences.getStringSetDirect(
    key: String?,
    defValues: Set<String>?,
): MutableSet<String>? = getStringSet(key, defValues)

internal inline fun SharedPreferences.getBooleanDirect(
    key: String?,
    defValue: Boolean,
): Boolean = getBoolean(key, defValue)

internal inline fun SharedPreferences.getIntDirect(
    key: String?,
    defValue: Int,
): Int = getInt(key, defValue)

private inline fun SharedPreferences.getLongDirect(
    key: String?,
    defValue: Long,
): Long = getLong(key, defValue)

private inline fun SharedPreferences.getFloatDirect(
    key: String?,
    defValue: Float,
): Float = getFloat(key, defValue)

internal inline fun <T> MutableCollection<T>.removeDirect(
    element: T,
): Boolean = remove(element)

internal inline fun <K, V> MutableMap<K, V>.removeDirect(
    key: K,
): V? = remove(key)

internal inline fun <K, V> ConcurrentHashMap<K, V>.removeDirect(
    key: K,
    value: V,
): Boolean = remove(key, value)

internal inline fun SharedPreferences.Editor.removeDirect(
    key: String?,
): SharedPreferences.Editor = remove(key)

internal inline fun JSONObject.removeDirect(
    name: String,
): Any? = remove(name)

internal inline fun File.deleteDirect(): Boolean = delete()

internal inline fun JSONObject.hasDirect(
    name: String,
): Boolean = has(name)

internal inline fun JSONObject.isNullDirect(
    name: String,
): Boolean = isNull(name)

internal inline fun JSONArray.isNullDirect(
    index: Int,
): Boolean = isNull(index)

internal inline fun JSONObject.optDirect(
    name: String,
): Any? = opt(name)

internal inline fun JSONArray.optDirect(
    index: Int,
): Any? = opt(index)

internal inline fun ByteArrayOutputStream.sizeDirect(
): Int = size()

internal inline fun Number.toIntDirect(): Int = toInt()

internal inline fun Number.toLongDirect(): Long = toLong()

internal inline fun Number.toFloatDirect(): Float = toFloat()

internal inline fun Number.toDoubleDirect(): Double = toDouble()

internal inline fun ULong.toIntDirect(): Int = toInt()

internal inline fun ULong.toLongDirect(): Long = toLong()

internal inline fun ULong.toFloatDirect(): Float = toFloat()

internal inline fun ULong.toDoubleDirect(): Double = toDouble()

internal inline fun UInt.toIntDirect(): Int = toInt()

internal inline fun UInt.toLongDirect(): Long = toLong()

internal inline fun UInt.toFloatDirect(): Float = toFloat()

internal inline fun UInt.toDoubleDirect(): Double = toDouble()

internal inline fun String.toIntDirect(): Int = toInt()

internal inline fun String.toLongDirect(): Long = toLong()

internal inline fun String.toFloatDirect(): Float = toFloat()

internal inline fun String.toDoubleDirect(): Double = toDouble()

internal inline fun Char.toIntDirect(): Int = code

internal inline fun createChooserDirect(
    target: Intent,
    title: CharSequence? = null,
): Intent =
    Intent.createChooser(target, title)

internal inline fun <T : Comparable<T>> T.compareToDirect(
    other: T,
): Int = compareTo(other)

internal inline fun Number.toByteDirect(): Byte = toByte()

internal inline fun Char.isWhitespaceDirect(): Boolean = isWhitespace()

internal inline fun Char.isDigitDirect(): Boolean = isDigit()

internal inline fun Char.isLetterOrDigitDirect(): Boolean =
    isLetterOrDigit()

internal inline fun Char.isHighSurrogateDirect(): Boolean =
    isHighSurrogate()

internal inline fun Char.isISOControlDirect(): Boolean = isISOControl()

private inline fun Char.lowercaseCharDirect(): Char = lowercaseChar()

internal inline fun String.toByteArrayDirect(
    charset: Charset,
): ByteArray = toByteArray(charset)

internal inline fun ByteArrayOutputStream.toByteArrayDirect(
): ByteArray = toByteArray()

internal inline fun Signature.toByteArrayDirect(
): ByteArray = toByteArray()

internal inline fun File.listFilesDirect(
): Array<File>? = listFiles()

internal inline fun File.renameToDirect(
    dest: File,
): Boolean = renameTo(dest)

internal inline fun File.lastModifiedDirect(): Long =
    lastModified()

internal inline fun File.existsDirect(): Boolean = exists()

internal inline fun File.mkdirsDirect(): Boolean = mkdirs()

private inline fun File.readTextDirect(): String = readText()

internal inline fun File.writeTextDirect(text: String) {
    writeText(text)
}

internal inline fun File.copyToDirect(
    target: File,
    overwrite: Boolean = false,
): File = copyTo(target, overwrite)

internal inline fun InputStream.bufferedDirect(
    bufferSize: Int,
): BufferedInputStream = buffered(bufferSize)

internal inline fun OutputStream.bufferedDirect(
    bufferSize: Int,
): BufferedOutputStream = buffered(bufferSize)

internal inline fun MessageDigest.digestDirect(
    input: ByteArray,
): ByteArray = digest(input)

internal inline fun MessageDigest.digestDirect(
): ByteArray = digest()

internal inline fun NetworkCapabilities.hasTransportDirect(
    transportType: Int,
): Boolean = hasTransport(transportType)

internal inline fun Context.getSystemServiceDirect(
    name: String,
): Any? = getSystemService(name)

internal inline fun Intent.addFlagsDirect(
    flags: Int,
): Intent = addFlags(flags)

internal inline fun Intent.getStringExtraDirect(
    name: String,
): String? = getStringExtra(name)

internal inline fun Intent.getIntExtraDirect(
    name: String,
    defaultValue: Int,
): Int = getIntExtra(name, defaultValue)

internal inline fun URLConnection.setRequestPropertyDirect(
    key: String,
    value: String?,
) {
    setRequestProperty(key, value)
}

internal inline fun URLConnection.getHeaderFieldDirect(
    name: String,
): String? = getHeaderField(name)

internal inline fun URL.openConnectionDirect(
): URLConnection = openConnection()

internal inline fun HttpURLConnection.disconnectDirect() {
    disconnect()
}

internal inline fun org.json.JSONObject.keysDirect(
): Iterator<String> = keys()

internal inline fun <T> Iterator<T>.hasNextDirect(): Boolean = hasNext()

internal inline fun <T> Iterator<T>.nextDirect(): T = next()

internal inline fun Toast.showDirect() {
    show()
}

internal inline fun Job.cancelDirect() {
    cancel()
}

internal inline fun Context.startActivityDirect(
    intent: Intent,
) {
    startActivity(intent)
}

internal inline fun Enum<*>.ordinalEntry(): Int = ordinal

internal inline fun File.absolutePathDirect(): String =
    absolutePath

internal inline fun File.canonicalPathDirect(): String =
    canonicalPath

internal inline fun File.parentFileDirect(): File? =
    parentFile

internal inline fun File.isFileDirect(): Boolean = isFile

internal inline fun File.isDirectoryDirect(): Boolean =
    isDirectory

internal inline fun HttpURLConnection.responseCodeDirect(
): Int = responseCode

internal inline fun URLConnection.inputStreamDirect(
): InputStream = inputStream

internal inline fun URLConnection.outputStreamDirect(
): OutputStream = outputStream

// v10.96.0 shared entries: own enum constants, SDK
// level / version codes and remaining platform
// spellings written once. Each forwards to the exact
// value or call it replaced; values unchanged.
internal val SharedSdkInt = Build.VERSION.SDK_INT

internal const val SharedVersionCodeO =
    Build.VERSION_CODES.O

internal const val SharedVersionCodeP =
    Build.VERSION_CODES.P

internal const val SharedVersionCodeQ =
    Build.VERSION_CODES.Q

internal const val SharedVersionCodeS =
    Build.VERSION_CODES.S

internal const val SharedVersionCodeTiramisu =
    Build.VERSION_CODES.TIRAMISU

internal val SharedFileSeparator = File.separator

internal inline fun nanoTimeDirect(): Long = System.nanoTime()

internal inline fun currentThreadDirect(): Thread = Thread.currentThread()

inline fun elapsedRealtimeDirect(): Long =
    SystemClock.elapsedRealtime()

internal inline fun messageDigestDirect(
    algorithm: String,
): MessageDigest =
    MessageDigest.getInstance(algorithm)

internal inline fun timeZoneDefaultDirect(): TimeZone =
    TimeZone.getDefault()

internal val SharedAppHealthSeverityAttention = AppHealthSeverity.ATTENTION

internal val SharedAppHealthSeverityNotice = AppHealthSeverity.NOTICE

internal val SharedAppHealthSeverityUrgent = AppHealthSeverity.URGENT

internal val SharedBatchItemStatusDone = BatchItemStatus.DONE

internal val SharedBatchItemStatusFailed = BatchItemStatus.FAILED

internal val SharedBatchItemStatusPending = BatchItemStatus.PENDING

internal val SharedBatchItemStatusRunning = BatchItemStatus.RUNNING

internal val SharedBatchItemStatusSkipped = BatchItemStatus.SKIPPED

internal val SharedBatchOperationUpdate = BatchOperation.UPDATE

private val SharedCatalogOriginBundled = CatalogOrigin.BUNDLED

private val SharedCatalogOriginCache = CatalogOrigin.CACHE

private val SharedCatalogOriginNetwork = CatalogOrigin.NETWORK

private val SharedCatalogSourceOfficial = CatalogSource.OFFICIAL

private val SharedCatalogSourceGhProxy = CatalogSource.GHPROXY

private val SharedCatalogSourceJsDelivr = CatalogSource.JSDELIVR

internal val SharedCatalogSubscriptionKindCategory = CatalogSubscriptionKind.CATEGORY

internal val SharedFavoriteImportItemStatusAlreadyFavorite = FavoriteImportItemStatus.ALREADY_FAVORITE

internal val SharedFavoriteImportItemStatusNew = FavoriteImportItemStatus.NEW

internal val SharedFavoriteImportItemStatusUnknownInCatalog = FavoriteImportItemStatus.UNKNOWN_IN_CATALOG

internal val SharedFeatureActionAbout = FeatureAction.ABOUT

internal val SharedFeatureActionAppHealth = FeatureAction.APP_HEALTH

internal val SharedFeatureActionBatch = FeatureAction.BATCH

internal val SharedFeatureActionCatalogViz = FeatureAction.CATALOG_VIZ

internal val SharedFeatureActionCategoryDepth = FeatureAction.CATEGORY_DEPTH

internal val SharedFeatureActionChangelog = FeatureAction.CHANGELOG

internal val SharedFeatureActionChanges = FeatureAction.CHANGES

internal val SharedFeatureActionCompare = FeatureAction.COMPARE

internal val SharedFeatureActionCoverage = FeatureAction.COVERAGE

internal val SharedFeatureActionFavShare = FeatureAction.FAV_SHARE

internal val SharedFeatureActionFavorites = FeatureAction.FAVORITES

internal val SharedFeatureActionFeatures = FeatureAction.FEATURES

internal val SharedFeatureActionHealth = FeatureAction.HEALTH

internal val SharedFeatureActionHelp = FeatureAction.HELP

internal val SharedFeatureActionHomeLayout = FeatureAction.HOME_LAYOUT

internal val SharedFeatureActionInbox = FeatureAction.INBOX

internal val SharedFeatureActionInstalled = FeatureAction.INSTALLED

internal val SharedFeatureActionLicenses = FeatureAction.LICENSES

internal val SharedFeatureActionMonthly = FeatureAction.MONTHLY

internal val SharedFeatureActionNewly = FeatureAction.NEWLY

internal val SharedFeatureActionOffline = FeatureAction.OFFLINE

internal val SharedFeatureActionPerformance = FeatureAction.PERFORMANCE

internal val SharedFeatureActionQueue = FeatureAction.QUEUE

internal val SharedFeatureActionRatings = FeatureAction.RATINGS

internal val SharedFeatureActionRecommend = FeatureAction.RECOMMEND

internal val SharedFeatureActionRecords = FeatureAction.RECORDS

internal val SharedFeatureActionRefreshCatalog = FeatureAction.REFRESH_CATALOG

internal val SharedFeatureActionReopenOnboarding = FeatureAction.REOPEN_ONBOARDING

internal val SharedFeatureActionSettings = FeatureAction.SETTINGS

internal val SharedFeatureActionStats = FeatureAction.STATS

internal val SharedFeatureActionStorage = FeatureAction.STORAGE

internal val SharedFeatureActionSubscriptions = FeatureAction.SUBSCRIPTIONS

internal val SharedFeatureActionTabCategory = FeatureAction.TAB_CATEGORY

internal val SharedFeatureActionTabHome = FeatureAction.TAB_HOME

internal val SharedFeatureActionTabMy = FeatureAction.TAB_MY

internal val SharedFeatureActionTabUpdates = FeatureAction.TAB_UPDATES

internal val SharedFeatureActionTraffic = FeatureAction.TRAFFIC

internal val SharedFeatureActionUpdatePolicy = FeatureAction.UPDATE_POLICY

internal val SharedFeatureActionWidget = FeatureAction.WIDGET

internal val SharedFeatureGroupCatalog = FeatureGroup.CATALOG

internal val SharedFeatureGroupDetail = FeatureGroup.DETAIL

internal val SharedFeatureGroupDiscover = FeatureGroup.DISCOVER

internal val SharedFeatureGroupDownload = FeatureGroup.DOWNLOAD

internal val SharedFeatureGroupPersonal = FeatureGroup.PERSONAL

internal val SharedFeatureGroupSettings = FeatureGroup.SETTINGS

internal val SharedFeatureGroupUpdates = FeatureGroup.UPDATES

internal val SharedHomeSectionActivePicks = HomeSection.ACTIVE_PICKS

internal val SharedHomeSectionAutoNew = HomeSection.AUTO_NEW

internal val SharedHomeSectionCategoryGrid = HomeSection.CATEGORY_GRID

internal val SharedHomeSectionCategoryLists = HomeSection.CATEGORY_LISTS

internal val SharedHomeSectionCurated = HomeSection.CURATED

internal val SharedHomeSectionDescriptionRich = HomeSection.DESCRIPTION_RICH

internal val SharedHomeSectionExternal = HomeSection.EXTERNAL

internal val SharedHomeSectionFeaturedCards = HomeSection.FEATURED_CARDS

internal val SharedHomeSectionFreshWeek = HomeSection.FRESH_WEEK

internal val SharedHomeSectionHealthyPicks = HomeSection.HEALTHY_PICKS

internal val SharedHomeSectionNewlyAdded = HomeSection.NEWLY_ADDED

internal val SharedHomeSectionPermissionLight = HomeSection.PERMISSION_LIGHT

internal val SharedHomeSectionPermissivePicks = HomeSection.PERMISSIVE_PICKS

internal val SharedHomeSectionPopular = HomeSection.POPULAR

internal val SharedHomeSectionProfileComplete = HomeSection.PROFILE_COMPLETE

internal val SharedHomeSectionQuickEntries = HomeSection.QUICK_ENTRIES

internal val SharedHomeSectionRandomPick = HomeSection.RANDOM_PICK

internal val SharedHomeSectionRecentlyUpdated = HomeSection.RECENTLY_UPDATED

internal val SharedHomeSectionRecentlyViewed = HomeSection.RECENTLY_VIEWED

internal val SharedHomeSectionScreenshotRich = HomeSection.SCREENSHOT_RICH

internal val SharedHomeSectionSmallApps = HomeSection.SMALL_APPS

internal val SharedHomeSectionTodayPick = HomeSection.TODAY_PICK

private val SharedImagePreloadPolicyAlways = ImagePreloadPolicy.ALWAYS

internal val SharedImagePreloadPolicyOff = ImagePreloadPolicy.OFF

internal val SharedInboxKindCatalogChange = InboxKind.CATALOG_CHANGE

internal val SharedInboxKindDownloadDone = InboxKind.DOWNLOAD_DONE

internal val SharedInboxKindUpdate = InboxKind.UPDATE

internal val SharedPerfEventKindAppStart = PerfEventKind.APP_START

internal val SharedPerfEventKindCatalogLocalLoad = PerfEventKind.CATALOG_LOCAL_LOAD

internal val SharedPerfEventKindCatalogNetworkFetch = PerfEventKind.CATALOG_NETWORK_FETCH

internal val SharedTrafficNetworkKindEthernet = TrafficNetworkKind.ETHERNET

internal val SharedTrafficNetworkKindMobile = TrafficNetworkKind.MOBILE

internal val SharedTrafficNetworkKindUnknown = TrafficNetworkKind.UNKNOWN

internal val SharedTrafficNetworkKindVpn = TrafficNetworkKind.VPN

internal val SharedTrafficNetworkKindWifi = TrafficNetworkKind.WIFI

// v10.97.0 shared entries: size, length and indices
// property spellings written once. Each forwards to
// the exact property it replaced; values unchanged.
internal inline fun Collection<*>.sizeEntry(): Int = size

internal inline fun Map<*, *>.sizeEntry(): Int = size

internal inline fun Array<*>.sizeEntry(): Int = size

internal inline fun ByteArray.sizeDirect(): Int = size

internal inline fun IntArray.sizeDirect(): Int = size

internal inline fun LongArray.sizeDirect(): Int = size

internal inline fun CharArray.sizeDirect(): Int = size

internal inline fun FloatArray.sizeDirect(): Int = size

internal inline fun DoubleArray.sizeDirect(): Int = size

internal inline fun BooleanArray.sizeDirect(): Int = size

internal inline fun ShortArray.sizeDirect(): Int = size

internal inline fun CharSequence.lengthDirect(): Int = length

internal inline fun Array<*>.lengthDirect(): Int = size

internal inline fun ByteArray.lengthDirect(): Int = size

internal inline fun IntArray.lengthDirect(): Int = size

internal inline fun LongArray.lengthDirect(): Int = size

internal inline fun CharArray.lengthDirect(): Int = size

internal inline fun FloatArray.lengthDirect(): Int = size

internal inline fun DoubleArray.lengthDirect(): Int = size

internal inline fun BooleanArray.lengthDirect(): Int = size

internal inline fun ShortArray.lengthDirect(): Int = size

internal inline fun List<*>.indicesDirect(): IntRange = indices

internal inline fun CharSequence.indicesDirect(): IntRange = indices

internal inline fun Array<*>.indicesDirect(): IntRange = indices

internal inline fun ByteArray.indicesDirect(): IntRange = indices

internal inline fun IntArray.indicesDirect(): IntRange = indices

internal inline fun LongArray.indicesDirect(): IntRange = indices

internal inline fun CharArray.indicesDirect(): IntRange = indices

internal inline fun FloatArray.indicesDirect(): IntRange = indices

internal inline fun DoubleArray.indicesDirect(): IntRange = indices

internal inline fun BooleanArray.indicesDirect(): IntRange = indices

internal inline fun ShortArray.indicesDirect(): IntRange = indices

// v10.98.0 shared entries: dp/sp units, Pair/Triple
// parts, StringBuilder append and synchronized
// spellings written once. Each forwards to the exact
// call it replaced; values, order and text unchanged.
internal inline fun Int.dpDirect(): Dp = dp

internal inline fun Float.dpDirect(): Dp = dp

internal inline fun Double.dpDirect(): Dp = dp

internal inline fun Int.spDirect(): TextUnit = sp

internal inline fun Float.spDirect(): TextUnit = sp

internal inline fun Double.spDirect(): TextUnit = sp

internal inline fun <A, B> Pair<A, B>.firstDirect(): A = first

internal inline fun <A, B> Pair<A, B>.secondDirect(): B = second

internal inline fun <A, B, C> Triple<A, B, C>.firstDirect(): A = first

internal inline fun <A, B, C> Triple<A, B, C>.secondDirect(): B = second

internal inline fun <T> Comparator<T>.thenDirect(
    other: Comparator<in T>,
): Comparator<T> = then(other)

internal inline fun <T> synchronizedDirect(
    lock: Any,
    block: () -> T,
): T = synchronized(lock, block)

// v10.99.0 shared entries: constructor spellings
// written once. Each forwards to the exact
// constructor it replaced; objects unchanged.
internal inline fun <T> arrayListDirect(): ArrayList<T> = ArrayList()

internal inline fun <T> arrayListDirect(
    capacity: Int,
): ArrayList<T> = ArrayList(capacity)

internal inline fun <T> arrayListDirect(
    elements: Collection<T>,
): ArrayList<T> = ArrayList(elements)

internal inline fun <T> hashSetDirect(): HashSet<T> = HashSet()

internal inline fun <T> hashSetDirect(
    capacity: Int,
): HashSet<T> = HashSet(capacity)

internal inline fun <T> hashSetDirect(
    elements: Collection<T>,
): HashSet<T> = HashSet(elements)

internal inline fun <A, B, C> tripleDirect(
    first: A,
    second: B,
    third: C,
): Triple<A, B, C> = Triple(first, second, third)

internal inline fun illegalArgumentDirect(
    message: String,
): IllegalArgumentException =
    IllegalArgumentException(message)

internal inline fun illegalArgumentDirect(
    message: String,
    cause: Throwable?,
): IllegalArgumentException =
    IllegalArgumentException(message, cause)

internal inline fun illegalStateDirect(
    message: String,
): IllegalStateException = IllegalStateException(message)

internal inline fun illegalStateDirect(
    message: String,
    cause: Throwable?,
): IllegalStateException =
    IllegalStateException(message, cause)

internal inline fun intentDirect(
    action: String,
): Intent = Intent(action)

internal inline fun intentDirect(
    action: String,
    uri: Uri,
): Intent =
    Intent(action, uri)

internal inline fun intentDirect(
    context: Context,
    cls: Class<*>,
): Intent =
    Intent(context, cls)

internal inline fun urlDirect(spec: String): URL =
    URL(spec)

internal inline fun urlDirect(
    context: URL,
    spec: String,
): URL = URL(context, spec)

private inline fun simpleDateFormatDirect(
    pattern: String,
    locale: Locale,
): SimpleDateFormat =
    SimpleDateFormat(pattern, locale)

// v10.100.0 shared entries: map/set constructors,
// Map keys/values/entries, lastIndex and primitive
// array constructors written once. Each forwards to
// the exact constructor or property it replaced.
internal inline fun <K, V> hashMapDirect(): HashMap<K, V> = HashMap()

internal inline fun <K, V> hashMapDirect(capacity: Int): HashMap<K, V> =
    HashMap(capacity)

internal inline fun <K, V> hashMapDirect(
    capacity: Int,
    loadFactor: Float,
): HashMap<K, V> = HashMap(capacity, loadFactor)

internal inline fun <K, V> hashMapDirect(map: Map<K, V>): HashMap<K, V> =
    HashMap(map)

internal inline fun <K, V> linkedHashMapDirect(): LinkedHashMap<K, V> =
    LinkedHashMap()

internal inline fun <K, V> linkedHashMapDirect(
    capacity: Int,
): LinkedHashMap<K, V> = LinkedHashMap(capacity)

internal inline fun <K, V> linkedHashMapDirect(
    capacity: Int,
    loadFactor: Float,
): LinkedHashMap<K, V> = LinkedHashMap(capacity, loadFactor)

internal inline fun <K, V> linkedHashMapDirect(
    capacity: Int,
    loadFactor: Float,
    accessOrder: Boolean,
): LinkedHashMap<K, V> =
    LinkedHashMap(capacity, loadFactor, accessOrder)

internal inline fun <K, V> linkedHashMapDirect(
    map: Map<K, V>,
): LinkedHashMap<K, V> = LinkedHashMap(map)

internal inline fun <T> linkedHashSetDirect(): LinkedHashSet<T> =
    LinkedHashSet()

internal inline fun <T> linkedHashSetDirect(capacity: Int): LinkedHashSet<T> =
    LinkedHashSet(capacity)

internal inline fun <T> linkedHashSetDirect(
    capacity: Int,
    loadFactor: Float,
): LinkedHashSet<T> = LinkedHashSet(capacity, loadFactor)

internal inline fun <T> linkedHashSetDirect(
    elements: Collection<T>,
): LinkedHashSet<T> = LinkedHashSet(elements)

internal inline fun <K, V> Map<K, V>.keysDirect(): Set<K> = keys

internal inline fun <K, V> Map<K, V>.valuesDirect(): Collection<V> = values

private inline fun <K, V> Map<K, V>.entriesDirect(): Set<Map.Entry<K, V>> =
    entries

internal inline fun List<*>.lastIndexDirect(): Int = lastIndex

internal inline fun CharSequence.lastIndexDirect(): Int = lastIndex

internal inline fun Array<*>.lastIndexDirect(): Int = lastIndex

internal inline fun ByteArray.lastIndexDirect(): Int = lastIndex

internal inline fun IntArray.lastIndexDirect(): Int = lastIndex

internal inline fun LongArray.lastIndexDirect(): Int = lastIndex

internal inline fun CharArray.lastIndexDirect(): Int = lastIndex

internal inline fun FloatArray.lastIndexDirect(): Int = lastIndex

internal inline fun DoubleArray.lastIndexDirect(): Int = lastIndex

internal inline fun BooleanArray.lastIndexDirect(): Int = lastIndex

internal inline fun ShortArray.lastIndexDirect(): Int = lastIndex

internal inline fun intArrayDirect(size: Int): IntArray = IntArray(size)

private fun intArrayDirect(
    size: Int,
    init: (Int) -> Int,
): IntArray = IntArray(size, init)

internal inline fun longArrayDirect(size: Int): LongArray = LongArray(size)

private fun longArrayDirect(
    size: Int,
    init: (Int) -> Long,
): LongArray = LongArray(size, init)

private inline fun byteArrayDirect(size: Int): ByteArray = ByteArray(size)

private fun byteArrayDirect(
    size: Int,
    init: (Int) -> Byte,
): ByteArray = ByteArray(size, init)

// v10.102.0 shared entries: throwable message,
// map getValue, stream/writer write, ThreadLocal,
// delay, Mutex/Date/exceptions and DownloadState
// spellings written once. Each forwards to the
// exact member or constructor it replaced.

internal inline fun Throwable.messageDirect(): String? = message

internal inline fun <K, V> Map<K, V>.getValueDirect(key: K): V = getValue(key)

internal inline fun OutputStream.writeDirect(
    bytes: ByteArray,
    offset: Int,
    length: Int,
) {
    write(bytes, offset, length)
}

internal inline fun OutputStream.writeDirect(bytes: ByteArray) {
    write(bytes)
}

internal inline fun OutputStream.writeDirect(value: Int) {
    write(value)
}

internal inline fun Writer.writeDirect(text: String) {
    write(text)
}

internal inline fun Writer.writeDirect(
    text: String,
    offset: Int,
    length: Int,
) {
    write(text, offset, length)
}

private fun <T> threadLocalDirect(
    supplier: () -> T,
): ThreadLocal<T> = ThreadLocal.withInitial { supplier() }

private suspend fun delayDirect(timeMillis: Long) {
    kotlinx.coroutines.delay(timeMillis)
}

internal inline fun mutexDirect(
    locked: Boolean = false,
): Mutex =
    Mutex(locked)

private inline fun dateDirect(): Date = Date()

private inline fun dateDirect(millis: Long): Date =
    Date(millis)

internal inline fun noSuchElementDirect(): NoSuchElementException =
    NoSuchElementException()

internal inline fun noSuchElementDirect(
    message: String,
): NoSuchElementException = NoSuchElementException(message)

internal inline fun ioExceptionDirect(): IOException =
    IOException()

internal inline fun ioExceptionDirect(
    message: String,
): IOException = IOException(message)

internal inline fun ioExceptionDirect(
    message: String,
    cause: Throwable,
): IOException = IOException(message, cause)

internal val SharedDownloadIdle: DownloadState = DownloadState.Idle

internal val SharedDownloadQueued: DownloadState = DownloadState.Queued

internal val SharedDownloadVerifying: DownloadState =
    DownloadState.Verifying

internal inline fun downloadDownloadingDirect(
    percent: Int,
    doneBytes: Long,
    totalBytes: Long,
    bytesPerSecond: Long = 0L,
    attempt: Int = 1,
    note: String? = null,
): DownloadState.Downloading = DownloadState.Downloading(
    percent, doneBytes, totalBytes, bytesPerSecond, attempt, note
)

private inline fun downloadReadyDirect(
    file: File,
): DownloadState.ReadyToInstall = DownloadState.ReadyToInstall(file)

internal inline fun downloadFailedDirect(
    reason: String,
): DownloadState.Failed = DownloadState.Failed(reason)

// v10.104.0 shared entries: format* and
// todayEpochDay spellings written once,
// forwarding to the exact definitions with the
// same parameters/defaults; text unchanged.
internal inline fun formatSizeEntry(bytes: Long) =
    formatSize(bytes)

internal inline fun formatDateEntry(iso: String?) =
    formatDate(iso)

internal inline fun formatDateTimeEntry(millis: Long) =
    formatDateTime(millis)

internal inline fun formatStarsEntry(stars: Long) =
    formatStars(stars)

internal inline fun todayEpochDayEntry() =
    todayEpochDay()

internal inline fun formatTrafficSizeEntry(bytes: Long) =
    formatTrafficSize(bytes)

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun catalogDirect(
    generatedAt: String,
    apps: List<CatalogApp>,
    changelog: CatalogChangelog? = null,
    historyDepth: Int = 0,
): Catalog = Catalog(generatedAt, apps, changelog, historyDepth)

private fun catalogStateDirect(
    catalog: Catalog,
    origin: CatalogOrigin,
    fetchedAtMillis: Long,
    refreshError: String? = null,
    source: CatalogSource? = null,
    sourceFellBack: Boolean = false,
): CatalogState = CatalogState(catalog, origin, fetchedAtMillis, refreshError, source, sourceFellBack)

private inline fun installedInfoDirect(
    versionName: String?,
    versionCode: Long,
    certSha256: String?,
    apkBytes: Long = 0L,
    permissions: List<String> = emptyListEntry(),
    firstInstallMillis: Long = 0L,
    lastUpdateMillis: Long = 0L,
): InstalledInfo = InstalledInfo(
    versionName, versionCode, certSha256, apkBytes,
    permissions, firstInstallMillis, lastUpdateMillis
)

private inline fun catalogCountSnapshotDirect(
    dateMillis: Long,
    count: Int,
): CatalogCountSnapshot = CatalogCountSnapshot(dateMillis, count)

internal inline fun catalogDiffDirect(
    newlyAddedIds: List<String>,
    removedIds: List<String>,
    previousCount: Int,
    currentCount: Int,
    isFirstSnapshot: Boolean,
    updatedIds: List<String> = emptyListEntry(),
    historyEntry: CatalogChangeEntry? = null,
): CatalogDiff = CatalogDiff(newlyAddedIds, removedIds, previousCount, currentCount, isFirstSnapshot, updatedIds, historyEntry)

private inline fun catalogChangeEntryDirect(
    timeMillis: Long,
    addedIds: List<String> = emptyListEntry(),
    removedIds: List<String> = emptyListEntry(),
    updatedIds: List<String> = emptyListEntry(),
    previousCount: Int = 0,
    currentCount: Int = 0,
    generatedAt: String? = null,
    previousGeneratedAt: String? = null,
): CatalogChangeEntry = CatalogChangeEntry(timeMillis, addedIds, removedIds, updatedIds, previousCount, currentCount, generatedAt, previousGeneratedAt)

private inline fun catalogChangelogDirect(
    addedIds: List<String> = emptyListEntry(),
    removedIds: List<String> = emptyListEntry(),
    updatedIds: List<String> = emptyListEntry(),
    generatedAt: String? = null,
    previousGeneratedAt: String? = null,
): CatalogChangelog = CatalogChangelog(addedIds, removedIds, updatedIds, generatedAt, previousGeneratedAt)

internal inline fun catalogSearchFilterDirect(
    sources: Set<String> = emptySetEntry(),
    licenses: Set<String> = emptySetEntry(),
    minSizeBytes: Long? = null,
    maxSizeBytes: Long? = null,
): CatalogSearchFilter = CatalogSearchFilter(sources, licenses, minSizeBytes, maxSizeBytes)

internal inline fun ioBufferDirect(): ByteArray =
    ioBuffer()

private inline fun foldAsciiDirect(ch: Char): Char =
    foldAscii(ch)

private inline fun hasNonAsciiDirect(text: CharSequence): Boolean =
    hasNonAscii(text)

internal inline fun hasUpdateDirect(app: CatalogApp, installed: InstalledInfo): Boolean =
    hasUpdate(app, installed)

internal inline fun compareVersionsDirect(a: String, b: String): Int =
    compareVersions(a, b)

internal inline fun formatFixedDirect(value: Double, decimals: Int): String =
    formatFixed(value, decimals)

internal inline fun formatAgeDirect(iso: String?): String =
    formatAge(iso)

internal inline fun compareAppsDirect(left: CatalogApp, right: CatalogApp): AppComparison =
    compareApps(left, right)

internal inline fun licenseFullNameDirect(spdx: String): String =
    licenseFullName(spdx)

internal inline fun catalogActivityScoreDirect(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Int =
    catalogActivityScore(app, nowMillis)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun CatalogParser.parseCatalogParserEntry(text: String): Catalog =
    parse(text = text)

internal inline fun CatalogRepository.catalogCacheBytesCatalogRepositoryEntry(context: Context): Long =
    catalogCacheBytes(context)

internal inline fun CatalogRepository.clearCatalogCacheFilesCatalogRepositoryEntry(context: Context): Long =
    clearCatalogCacheFiles(context)

internal inline fun CatalogRepository.loadLocalCatalogRepositoryEntry(context: Context): CatalogState =
    loadLocal(context)

internal inline fun CatalogRepository.fetchRemoteCatalogRepositoryEntry(context: Context): CatalogState =
    fetchRemote(context)

internal inline fun SettingsStore.loadSettingsStoreEntry(context: Context): StoreSettings =
    load(context = context)

internal inline fun SettingsStore.downloadSpeedLimitKbpsSettingsStoreEntry(context: Context): Int =
    downloadSpeedLimitKbps(context)

private inline fun SettingsStore.saveLogEnabledSettingsStoreEntry(context: Context): Boolean =
    saveLogEnabled(context)

private inline fun SettingsStore.notifyUpdatesEnabledSettingsStoreEntry(context: Context): Boolean =
    notifyUpdatesEnabled(context)

internal inline fun SettingsStore.offlineModeEnabledSettingsStoreEntry(context: Context): Boolean =
    offlineModeEnabled(context)

private inline fun SettingsStore.catalogSourceSettingsStoreEntry(context: Context): CatalogSource =
    catalogSource(context)

internal inline fun SettingsStore.autoCleanAfterDownloadSettingsStoreEntry(context: Context): Boolean =
    autoCleanAfterDownload(context)

internal inline fun SettingsStore.wifiOnlyEnabledSettingsStoreEntry(context: Context): Boolean =
    wifiOnlyEnabled(context)

internal inline fun SettingsStore.downloadRetryCountSettingsStoreEntry(context: Context): Int =
    downloadRetryCount(context)

internal inline fun SettingsStore.offlineRetentionDaysSettingsStoreEntry(context: Context): Int =
    offlineRetentionDays(context)

internal inline fun SettingsStore.imagePreloadPolicySettingsStoreEntry(context: Context): ImagePreloadPolicy =
    imagePreloadPolicy(context)

internal inline fun SettingsStore.imagePreloadCountSettingsStoreEntry(context: Context): Int =
    imagePreloadCount(context)

internal inline fun SettingsStore.preloadScreenshotsSettingsStoreEntry(context: Context): Boolean =
    preloadScreenshots(context)

internal inline fun SettingsStore.saveSettingsStoreEntry(context: Context, s: StoreSettings) =
    save(context = context, s = s)

internal inline fun AppLog.logAppLogEntry(context: Context, message: String) =
    log(context, message = message)

internal inline fun AppLog.readAppLogEntry(context: Context): String =
    read(context)

internal inline fun AppLog.clearAppLogEntry(context: Context) =
    clear(context = context)

internal inline fun AppLog.logBytesAppLogEntry(context: Context): Long =
    logBytes(context)

internal inline fun AppLog.lastCrashAppLogEntry(context: Context): String? =
    lastCrash(context)

internal inline fun AppLog.clearLastCrashAppLogEntry(context: Context) =
    clearLastCrash(context)

internal inline fun InstalledApps.infoInstalledAppsEntry(context: Context, packageName: String): InstalledInfo? =
    info(context, packageName)

internal inline fun InstalledApps.clearVersionSnapshotInstalledAppsEntry() =
    clearVersionSnapshot()

internal inline fun InstalledApps.versionInfoInstalledAppsEntry(
        context: Context,
        packageName: String,
    ): InstalledInfo? =
    versionInfo(context, packageName)

internal inline fun InstalledApps.signingCertSha256InstalledAppsEntry(pkg: PackageInfo): String? =
    signingCertSha256(pkg)

internal inline fun InstalledApps.launchIntentInstalledAppsEntry(context: Context, packageName: String) =
    launchIntent(context, packageName)

internal inline fun FavoritesStore.loadFavoritesStoreEntry(context: Context): Set<String> =
    load(context = context)

internal inline fun FavoritesStore.saveFavoritesStoreEntry(context: Context, ids: Set<String>) =
    save(context = context, ids = ids)

private inline fun SearchHistoryStore.loadSearchHistoryStoreEntry(context: Context): List<String> =
    load(context = context)

internal inline fun SearchHistoryStore.clearSearchHistoryStoreEntry(context: Context) =
    clear(context = context)

private inline fun SearchHistoryStore.replaceSearchHistoryStoreEntry(context: Context, queries: List<String>): List<String> =
    replace(context, queries = queries)

internal inline fun RecentlyViewedStore.listRecentlyViewedStoreEntry(context: Context): List<String> =
    list(context = context)

internal inline fun RecentlyViewedStore.clearRecentlyViewedStoreEntry(context: Context) =
    clear(context = context)

private inline fun RecentlyViewedStore.replaceRecentlyViewedStoreEntry(context: Context, ids: List<String>): List<String> =
    replace(context, ids = ids)

internal inline fun IgnoredUpdatesStore.listIgnoredUpdatesStoreEntry(context: Context): Set<String> =
    list(context = context)

private inline fun IgnoredUpdatesStore.saveIgnoredUpdatesStoreEntry(context: Context, ids: Set<String>) =
    save(context = context, ids = ids)

internal inline fun UpdateSubscriptionStore.listUpdateSubscriptionStoreEntry(context: Context): Set<String> =
    list(context = context)

internal inline fun UpdateSubscriptionStore.toggleUpdateSubscriptionStoreEntry(context: Context, id: String): Boolean =
    toggle(context, id = id)

internal inline fun UpdateSubscriptionStore.mergeUpdateSubscriptionStoreEntry(context: Context, ids: Collection<String>): Int =
    merge(context, ids)

// orphan-subscriptions (v10.342.0): plain
// (non-inline) entry so subscription
// management can prune ids the catalog no
// longer knows; survivors keep timestamps.
internal fun UpdateSubscriptionStore.pruneUpdateSubscriptionStoreEntry(
    context: Context,
    validIds: Set<String>,
): Set<String> = prune(context, validIds)

private inline fun CatalogChangelogParser.parseCatalogChangelogParserEntry(text: String): CatalogChangelog? =
    parse(text = text)

private inline fun CatalogChangelogParser.parseCatalogChangelogParserEntry(root: JSONObject): CatalogChangelog? =
    parse(root = root)

internal inline fun SearchMatch.searchSearchMatchEntry(
        apps: List<CatalogApp>,
        query: String,
        limit: Int = SharedIntMaxValue,
    ): List<CatalogApp> =
    search(apps = apps, query = query, limit = limit)

internal inline fun SearchMatch.suggestionsSearchMatchEntry(
        apps: List<CatalogApp>,
        query: String,
        limit: Int = 3,
    ): List<CatalogApp> =
    suggestions(apps, query, limit)

internal inline fun Context.cachedPrefsEntry(name: String): SharedPreferences =
    cachedPrefs(name)

internal inline fun ByteArray.hexStringEntry(
    upper: Boolean = false,
    separator: String = "",
): String =
    hexString(upper, separator)

private fun minuteLabelEntry(
    millis: Long,
    kind: Long,
    format: ThreadLocal<SimpleDateFormat>,
): String =
minuteLabel(millis, kind, format)

private fun comparePermsEntry(
    left: Set<String>,
    right: Set<String>,
    known: Boolean,
    which: Int,
): List<String> =
comparePerms(left, right, known, which)

internal inline fun formatRetentionDaysEntry(days: Int): String =
formatRetentionDays(days)

internal inline fun formatPercentLabelEntry(percent: Double): String =
formatPercentLabel(percent)

internal inline fun formatPad2Entry(value: Int): String =
formatPad2(value)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun File.absolutePathEntry(): String =
    absolutePathDirect()

internal inline fun <T> MutableCollection<T>.addAllEntry(
    elements: Collection<T>,
): Boolean =
    addAllDirect(elements)

internal inline fun <T> MutableCollection<T>.addEntry(
    element: T,
): Boolean =
    addDirect(element = element)

internal inline fun <T> MutableList<T>.addEntry(
    index: Int,
    element: T,
) =
    addDirect(index = index, element = element)

internal inline fun Calendar.addEntry(
    field: Int,
    amount: Int,
) =
    addDirect(field = field, amount = amount)

internal inline fun Intent.addFlagsEntry(
    flags: Int,
): Intent =
    addFlagsDirect(flags)

internal inline fun StringBuilder.appendEntry(
    value: Char,
): StringBuilder =
    appendDirect(value)

internal inline fun StringBuilder.appendEntry(
    value: Any?,
): StringBuilder =
    appendDirect(value)

internal inline fun StringBuilder.appendEntry(
    value: CharSequence?,
    start: Int,
    end: Int,
): StringBuilder =
    appendDirect(value, start = start, end = end)

internal inline fun <T> arrayListEntry(): ArrayList<T> =
    arrayListDirect()

internal inline fun <T> arrayListEntry(
    capacity: Int,
): ArrayList<T> =
    arrayListDirect(capacity = capacity)

internal inline fun <T> arrayListEntry(
    elements: Collection<T>,
): ArrayList<T> =
    arrayListDirect(elements = elements)

internal inline fun InputStream.bufferedEntry(
    bufferSize: Int,
): BufferedInputStream =
    bufferedDirect(bufferSize)

internal inline fun OutputStream.bufferedEntry(
    bufferSize: Int,
): BufferedOutputStream =
    bufferedDirect(bufferSize)

private inline fun byteArrayEntry(size: Int): ByteArray =
    byteArrayDirect(size)

private fun byteArrayEntry(
    size: Int,
    init: (Int) -> Byte,
): ByteArray =
    byteArrayDirect(size, init = init)

internal inline fun Job.cancelEntry() =
    cancelDirect()

internal inline fun File.canonicalPathEntry(): String =
    canonicalPathDirect()

internal inline fun catalogActivityScoreEntry(
    app: CatalogApp,
    nowMillis: Long = nowMillisEntry(),
): Int =
    catalogActivityScoreDirect(app, nowMillis)

private inline fun catalogChangeEntryEntry(
    timeMillis: Long,
    addedIds: List<String> = emptyListEntry(),
    removedIds: List<String> = emptyListEntry(),
    updatedIds: List<String> = emptyListEntry(),
    previousCount: Int = 0,
    currentCount: Int = 0,
    generatedAt: String? = null,
    previousGeneratedAt: String? = null,
): CatalogChangeEntry =
    catalogChangeEntryDirect(timeMillis, addedIds, removedIds, updatedIds, previousCount, currentCount, generatedAt, previousGeneratedAt)

private inline fun catalogChangelogEntry(
    addedIds: List<String> = emptyListEntry(),
    removedIds: List<String> = emptyListEntry(),
    updatedIds: List<String> = emptyListEntry(),
    generatedAt: String? = null,
    previousGeneratedAt: String? = null,
): CatalogChangelog =
    catalogChangelogDirect(addedIds, removedIds, updatedIds, generatedAt, previousGeneratedAt)

private inline fun catalogCountSnapshotEntry(
    dateMillis: Long,
    count: Int,
): CatalogCountSnapshot =
    catalogCountSnapshotDirect(dateMillis, count)

internal inline fun catalogDiffEntry(
    newlyAddedIds: List<String>,
    removedIds: List<String>,
    previousCount: Int,
    currentCount: Int,
    isFirstSnapshot: Boolean,
    updatedIds: List<String> = emptyListEntry(),
    historyEntry: CatalogChangeEntry? = null,
): CatalogDiff =
    catalogDiffDirect(newlyAddedIds, removedIds, previousCount, currentCount, isFirstSnapshot, updatedIds, historyEntry)

private inline fun catalogEntry(
    generatedAt: String,
    apps: List<CatalogApp>,
    changelog: CatalogChangelog? = null,
    historyDepth: Int = 0,
): Catalog =
    catalogDirect(generatedAt, apps, changelog, historyDepth)

internal inline fun catalogSearchFilterEntry(
    sources: Set<String> = emptySetEntry(),
    licenses: Set<String> = emptySetEntry(),
    minSizeBytes: Long? = null,
    maxSizeBytes: Long? = null,
): CatalogSearchFilter =
    catalogSearchFilterDirect(sources, licenses, minSizeBytes, maxSizeBytes)

private fun catalogStateEntry(
    catalog: Catalog,
    origin: CatalogOrigin,
    fetchedAtMillis: Long,
    refreshError: String? = null,
    source: CatalogSource? = null,
    sourceFellBack: Boolean = false,
): CatalogState =
    catalogStateDirect(catalog, origin, fetchedAtMillis, refreshError, source, sourceFellBack)

internal inline fun <T> MutableCollection<T>.clearEntry() =
    clearDirect()

internal inline fun <K, V> MutableMap<K, V>.clearEntry() =
    clearDirect()

internal inline fun SharedPreferences.Editor.clearEntry(
): SharedPreferences.Editor =
    clearDirect()

internal inline fun <T> MutableList<T>.clearRangeEntry(
    fromIndex: Int,
    toIndex: Int,
) =
    clearRangeDirect(fromIndex, toIndex)

private inline fun String.collapseWhitespaceEntry(): String =
    collapseWhitespaceDirect()

internal inline fun compareAppsEntry(left: CatalogApp, right: CatalogApp): AppComparison =
    compareAppsDirect(left, right)

internal inline fun <T : Comparable<T>> T.compareToEntry(
    other: T,
): Int =
    compareToDirect(other = other)

internal inline fun compareVersionsEntry(a: String, b: String): Int =
    compareVersionsDirect(a, b)

internal inline fun String.containsEntry(
    other: String,
    ignoreCase: Boolean = false,
): Boolean =
    containsDirect(other, ignoreCase)

internal inline fun String.containsEntry(
    other: Char,
): Boolean =
    this.containsDirect(other = other)

internal inline fun File.copyToEntry(
    target: File,
    overwrite: Boolean = false,
): File =
    copyToDirect(target, overwrite)

internal inline fun createChooserEntry(
    target: Intent,
    title: CharSequence? = null,
): Intent =
    createChooserDirect(target, title)

internal inline fun currentThreadEntry(): Thread =
    currentThreadDirect()

private inline fun dateEntry(): Date =
    dateDirect()

private inline fun dateEntry(millis: Long): Date =
    dateDirect(millis)

internal suspend fun delayEntry(timeMillis: Long) =
    delayDirect(timeMillis)

internal inline fun File.deleteEntry(): Boolean =
    deleteDirect()

internal inline fun MessageDigest.digestEntry(
    input: ByteArray,
): ByteArray =
    digestDirect(input)

internal inline fun MessageDigest.digestEntry(
): ByteArray =
    digestDirect()

internal inline fun HttpURLConnection.disconnectEntry() =
    disconnectDirect()

internal inline fun downloadDownloadingEntry(
    percent: Int,
    doneBytes: Long,
    totalBytes: Long,
    bytesPerSecond: Long = 0L,
    attempt: Int = 1,
    note: String? = null,
): DownloadState.Downloading =
    downloadDownloadingDirect(percent, doneBytes, totalBytes, bytesPerSecond, attempt, note)

internal inline fun downloadFailedEntry(
    reason: String,
): DownloadState.Failed =
    downloadFailedDirect(reason)

internal inline fun Int.dpEntry(): Dp =
    dpDirect()

internal inline fun Float.dpEntry(): Dp =
    dpDirect()

internal inline fun Double.dpEntry(): Dp =
    dpDirect()

internal inline fun <T> List<T>.dropEntry(n: Int): List<T> =
    dropDirect(n)

internal inline fun SharedPreferences.editEntry(
): SharedPreferences.Editor =
    editDirect()

inline fun elapsedRealtimeEntry(): Long =
    elapsedRealtimeDirect()

internal inline fun <T> emptyListEntry(): List<T> =
    emptyListDirect()

internal inline fun <K, V> emptyMapEntry(): Map<K, V> =
    emptyMapDirect()

internal inline fun <T> emptySetEntry(): Set<T> =
    emptySetDirect()

internal inline fun String.endsWithEntry(
    suffix: String,
    ignoreCase: Boolean = false,
): Boolean =
    endsWithDirect(suffix, ignoreCase)

internal inline fun String.endsWithEntry(
    suffix: Char,
): Boolean =
    this.endsWithDirect(suffix = suffix)

internal inline fun <K, V> Map<K, V>.entriesEntry(): Set<Map.Entry<K, V>> =
    entriesDirect()

internal inline fun String.equalsIgnoreCaseEntry(
    other: String,
    ignoreCase: Boolean = true,
): Boolean =
    equalsIgnoreCaseDirect(other, ignoreCase)

internal inline fun fileEntry(
    parent: File?,
    child: String,
): File =
    fileDirect(parent = parent, child = child)

internal inline fun fileEntry(
    path: String,
): File =
    fileDirect(path = path)

private inline fun foldAsciiEntry(ch: Char): Char =
    foldAsciiDirect(ch)

internal inline fun formatAgeEntry(iso: String?): String =
    formatAgeDirect(iso)

internal inline fun formatFixedEntry(value: Double, decimals: Int): String =
    formatFixedDirect(value, decimals)

internal inline fun SharedPreferences.getBooleanEntry(
    key: String?,
    defValue: Boolean,
): Boolean =
    getBooleanDirect(key, defValue)

internal inline fun URLConnection.getHeaderFieldEntry(
    name: String,
): String? =
    getHeaderFieldDirect(name)

internal inline fun SharedPreferences.getIntEntry(
    key: String?,
    defValue: Int,
): Int =
    getIntDirect(key, defValue)

internal inline fun Intent.getIntExtraEntry(
    name: String,
    defaultValue: Int,
): Int =
    getIntExtraDirect(name, defaultValue)

inline fun <T> Result<T>.getOrDefaultEntry(
    defaultValue: T,
): T =
    getOrDefaultDirect(defaultValue)

internal inline fun <T> List<T>.getOrNullEntry(index: Int): T? =
    getOrNullDirect(index)

internal inline fun SharedPreferences.getStringEntry(
    key: String?,
    defValue: String?,
): String? =
    getStringDirect(key, defValue)

internal inline fun Intent.getStringExtraEntry(
    name: String,
): String? =
    getStringExtraDirect(name)

private inline fun SharedPreferences.getStringSetEntry(
    key: String?,
    defValues: Set<String>?,
): MutableSet<String>? =
    getStringSetDirect(key, defValues)

internal inline fun Context.getSystemServiceEntry(
    name: String,
): Any? =
    getSystemServiceDirect(name)

internal inline fun <K, V> Map<K, V>.getValueEntry(key: K): V =
    getValueDirect(key = key)

internal inline fun JSONObject.hasEntry(
    name: String,
): Boolean =
    hasDirect(name)

internal inline fun <T> Iterator<T>.hasNextEntry(): Boolean =
    hasNextDirect()

private inline fun hasNonAsciiEntry(text: CharSequence): Boolean =
    hasNonAsciiDirect(text)

internal inline fun NetworkCapabilities.hasTransportEntry(
    transportType: Int,
): Boolean =
    hasTransportDirect(transportType)

internal inline fun hasUpdateEntry(app: CatalogApp, installed: InstalledInfo): Boolean =
    hasUpdateDirect(app, installed)

internal inline fun illegalArgumentEntry(
    message: String,
): IllegalArgumentException =
    illegalArgumentDirect(message)

internal inline fun illegalArgumentEntry(
    message: String,
    cause: Throwable?,
): IllegalArgumentException =
    illegalArgumentDirect(message, cause = cause)

internal inline fun illegalStateEntry(
    message: String,
): IllegalStateException =
    illegalStateDirect(message)

internal inline fun illegalStateEntry(
    message: String,
    cause: Throwable?,
): IllegalStateException =
    illegalStateDirect(message, cause = cause)

internal inline fun <T> List<T>.indexOfEntry(element: T): Int =
    indexOfDirect(element = element)

internal inline fun String.indexOfEntry(
    ch: Char,
    startIndex: Int = 0,
): Int =
    indexOfDirect(ch = ch, startIndex = startIndex)

internal inline fun String.indexOfEntry(
    other: String,
    startIndex: Int = 0,
): Int =
    indexOfDirect(other = other, startIndex = startIndex)

internal inline fun CharSequence.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun ByteArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun IntArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun LongArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun CharArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun FloatArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun DoubleArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun BooleanArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun ShortArray.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun URLConnection.inputStreamEntry(
): InputStream =
    inputStreamDirect()

private inline fun installedInfoEntry(
    versionName: String?,
    versionCode: Long,
    certSha256: String?,
    apkBytes: Long = 0L,
    permissions: List<String> = emptyListEntry(),
    firstInstallMillis: Long = 0L,
    lastUpdateMillis: Long = 0L,
): InstalledInfo =
    installedInfoDirect(
        versionName, versionCode, certSha256,
        apkBytes, permissions,
        firstInstallMillis, lastUpdateMillis
    )

internal inline fun intArrayEntry(size: Int): IntArray =
    intArrayDirect(size)

internal fun intArrayEntry(
    size: Int,
    init: (Int) -> Int,
): IntArray =
    intArrayDirect(size, init = init)

internal inline fun intentEntry(
    action: String,
): Intent =
    intentDirect(action = action)

internal inline fun intentEntry(
    action: String,
    uri: Uri,
): Intent =
    intentDirect(action = action, uri = uri)

internal inline fun intentEntry(
    context: Context,
    cls: Class<*>,
): Intent =
    intentDirect(context = context, cls = cls)

internal inline fun ioBufferEntry(): ByteArray =
    ioBufferDirect()

internal inline fun ioExceptionEntry(): IOException =
    ioExceptionDirect()

internal inline fun ioExceptionEntry(
    message: String,
): IOException =
    ioExceptionDirect(message = message)

internal inline fun ioExceptionEntry(
    message: String,
    cause: Throwable,
): IOException =
    ioExceptionDirect(message = message, cause = cause)

internal inline fun CharSequence.isBlankEntry(): Boolean =
    isBlankDirect()

internal inline fun Char.isDigitEntry(): Boolean =
    isDigitDirect()

internal inline fun File.isDirectoryEntry(): Boolean =
    isDirectoryDirect()

internal inline fun CharSequence.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun LongArray.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun IntArray.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun ByteArray.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun File.isFileEntry(): Boolean =
    isFileDirect()

internal inline fun Char.isHighSurrogateEntry(): Boolean =
    isHighSurrogateDirect()

internal inline fun Char.isISOControlEntry(): Boolean =
    isISOControlDirect()

internal inline fun Char.isLetterOrDigitEntry(): Boolean =
    isLetterOrDigitDirect()

internal inline fun CharSequence.isNotBlankEntry(): Boolean =
    isNotBlankDirect()

internal inline fun CharSequence.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun LongArray.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun IntArray.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun ByteArray.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun JSONObject.isNullEntry(
    name: String,
): Boolean =
    isNullDirect(name = name)

internal inline fun JSONArray.isNullEntry(
    index: Int,
): Boolean =
    isNullDirect(index = index)

@OptIn(ExperimentalContracts::class)
internal fun CharSequence?.isNullOrBlankEntry(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrBlankEntry != null)
    }
    return isNullOrBlankDirect()
}

@OptIn(ExperimentalContracts::class)
internal fun CharSequence?.isNullOrEmptyEntry(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyEntry != null)
    }
    return isNullOrEmptyDirect()
}

internal inline fun isValidIdEntry(id: String): Boolean =
    isValidIdDirect(id)

internal inline fun Char.isWhitespaceEntry(): Boolean =
    isWhitespaceDirect()

internal inline fun jsonArrayEntry(): JSONArray =
    jsonArrayDirect()

internal inline fun jsonArrayEntry(
    text: String,
): JSONArray =
    jsonArrayDirect(text = text)

internal inline fun jsonArrayEntry(
    values: Collection<*>,
): JSONArray =
    jsonArrayDirect(values = values)

internal inline fun jsonObjectEntry(): JSONObject =
    jsonObjectDirect()

internal inline fun jsonObjectEntry(
    text: String,
): JSONObject =
    jsonObjectDirect(text)

internal inline fun org.json.JSONObject.keysEntry(
): Iterator<String> =
    keysDirect()

internal inline fun <K, V> Map<K, V>.keysEntry(): Set<K> =
    keysDirect()

internal inline fun <T> List<T>.lastEntry(): T =
    lastDirect()

internal inline fun CharSequence.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun ByteArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun IntArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun LongArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun CharArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun FloatArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun DoubleArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun BooleanArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun ShortArray.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun String.lastIndexOfEntry(ch: Char): Int =
    lastIndexOfDirect(ch)

internal inline fun File.lastModifiedEntry(): Long =
    lastModifiedDirect()

internal inline fun JSONObject.lengthEntry(): Int =
    lengthDirect()

internal inline fun JSONArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun File.lengthEntry(): Long =
    lengthDirect()

internal inline fun CharSequence.lengthEntry(): Int =
    lengthDirect()

internal inline fun ByteArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun IntArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun LongArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun CharArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun FloatArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun DoubleArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun BooleanArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun ShortArray.lengthEntry(): Int =
    lengthDirect()

internal inline fun licenseFullNameEntry(spdx: String): String =
    licenseFullNameDirect(spdx)

internal inline fun <T> linkedHashSetEntry(): LinkedHashSet<T> =
    linkedHashSetDirect()

internal inline fun <T> linkedHashSetEntry(capacity: Int): LinkedHashSet<T> =
    linkedHashSetDirect(capacity = capacity)

internal inline fun <T> linkedHashSetEntry(
    capacity: Int,
    loadFactor: Float,
): LinkedHashSet<T> =
    linkedHashSetDirect(capacity = capacity, loadFactor = loadFactor)

internal inline fun <T> linkedHashSetEntry(
    elements: Collection<T>,
): LinkedHashSet<T> =
    linkedHashSetDirect(elements = elements)

internal inline fun File.listFilesEntry(
): Array<File>? =
    listFilesDirect()

internal inline fun <T> listOfEntry(vararg elements: T): List<T> =
    listOfDirect(*elements)

internal inline fun longArrayEntry(size: Int): LongArray =
    longArrayDirect(size)

internal fun longArrayEntry(
    size: Int,
    init: (Int) -> Long,
): LongArray =
    longArrayDirect(size, init = init)

private inline fun Char.lowercaseCharEntry(): Char =
    lowercaseCharDirect()

internal inline fun String.lowercaseEntry(): String =
    lowercaseDirect()

internal inline fun String.lowercaseRootEntry(): String =
    lowercaseRootDirect()

internal inline fun <K, V> mapOfEntry(
    vararg pairs: Pair<K, V>,
): Map<K, V> =
    mapOfDirect(*pairs)

internal inline fun messageDigestEntry(
    algorithm: String,
): MessageDigest =
    messageDigestDirect(algorithm)

internal inline fun Throwable.messageEntry(): String? =
    messageDirect()

internal inline fun <T> mutableStateEntry(
    value: T,
): MutableState<T> =
    mutableStateDirect(value)

internal inline fun mutexEntry(
    locked: Boolean = false,
): Mutex =
    mutexDirect(locked)

internal inline fun nanoTimeEntry(): Long =
    nanoTimeDirect()

internal inline fun <T> Iterator<T>.nextEntry(): T =
    nextDirect()

internal inline fun noSuchElementEntry(): NoSuchElementException =
    noSuchElementDirect()

internal inline fun noSuchElementEntry(
    message: String,
): NoSuchElementException =
    noSuchElementDirect(message)

internal inline fun nowMillisEntry(): Long =
    nowMillisDirect()

internal inline fun URL.openConnectionEntry(
): URLConnection =
    openConnectionDirect()

internal inline fun JSONObject.optBooleanEntry(
    name: String,
): Boolean =
    optBooleanDirect(name = name)

internal inline fun JSONObject.optBooleanEntry(
    name: String,
    fallback: Boolean,
): Boolean =
    optBooleanDirect(name = name, fallback = fallback)

internal inline fun JSONArray.optBooleanEntry(
    index: Int,
): Boolean =
    optBooleanDirect(index = index)

internal inline fun JSONArray.optBooleanEntry(
    index: Int,
    fallback: Boolean,
): Boolean =
    optBooleanDirect(index = index, fallback = fallback)

internal inline fun JSONObject.optEntry(
    name: String,
): Any? =
    optDirect(name = name)

internal inline fun JSONArray.optEntry(
    index: Int,
): Any? =
    optDirect(index = index)

internal inline fun JSONObject.optIntEntry(
    name: String,
): Int =
    optIntDirect(name = name)

internal inline fun JSONObject.optIntEntry(
    name: String,
    fallback: Int,
): Int =
    optIntDirect(name = name, fallback = fallback)

internal inline fun JSONArray.optIntEntry(
    index: Int,
): Int =
    optIntDirect(index = index)

internal inline fun JSONArray.optIntEntry(
    index: Int,
    fallback: Int,
): Int =
    optIntDirect(index = index, fallback = fallback)

internal inline fun JSONObject.optJSONArrayEntry(
    name: String,
): JSONArray? =
    optJSONArrayDirect(name = name)

internal inline fun JSONArray.optJSONArrayEntry(
    index: Int,
): JSONArray? =
    optJSONArrayDirect(index = index)

internal inline fun JSONObject.optJSONObjectEntry(
    name: String,
): JSONObject? =
    optJSONObjectDirect(name = name)

internal inline fun JSONArray.optJSONObjectEntry(
    index: Int,
): JSONObject? =
    optJSONObjectDirect(index = index)

internal inline fun JSONObject.optLongEntry(
    name: String,
): Long =
    optLongDirect(name = name)

internal inline fun JSONObject.optLongEntry(
    name: String,
    fallback: Long,
): Long =
    optLongDirect(name = name, fallback = fallback)

internal inline fun JSONArray.optLongEntry(
    index: Int,
): Long =
    optLongDirect(index = index)

internal inline fun JSONArray.optLongEntry(
    index: Int,
    fallback: Long,
): Long =
    optLongDirect(index = index, fallback = fallback)

internal inline fun JSONObject.optStringEntry(
    name: String,
): String =
    optStringDirect(name = name)

internal inline fun JSONObject.optStringEntry(
    name: String,
    fallback: String?,
): String =
    optStringDirect(name = name, fallback = fallback)

internal inline fun JSONArray.optStringEntry(
    index: Int,
): String =
    optStringDirect(index = index)

internal inline fun JSONArray.optStringEntry(
    index: Int,
    fallback: String?,
): String =
    optStringDirect(index = index, fallback = fallback)

internal inline fun String?.orEmptyEntry(): String =
    orEmptyDirect()

internal inline fun <T> List<T>?.orEmptyEntry(): List<T> =
    orEmptyDirect()

internal inline fun String.padStartEntry(
    length: Int,
    padChar: Char = ' ',
): String =
    padStartDirect(length, padChar)

internal inline fun File.parentFileEntry(): File? =
    parentFileDirect()

internal inline fun SharedPreferences.Editor.putBooleanEntry(
    key: String?,
    value: Boolean,
): SharedPreferences.Editor =
    putBooleanDirect(key, value)

internal inline fun <T> JSONObject.putEntry(
    name: String,
    value: T,
): JSONObject =
    putDirect(name = name, value = value)

internal inline fun <T> JSONArray.putEntry(
    value: T,
): JSONArray =
    putDirect(value = value)

internal inline fun SharedPreferences.Editor.putIntEntry(
    key: String?,
    value: Int,
): SharedPreferences.Editor =
    putIntDirect(key, value)

internal inline fun SharedPreferences.Editor.putStringEntry(
    key: String?,
    value: String?,
): SharedPreferences.Editor =
    putStringDirect(key, value)

internal fun <T> List<T>.randomAvoidingEntry(
    lastKey: String?,
    key: (T) -> String,
): T? =
    randomAvoidingDirect(lastKey, key)

private inline fun <T> List<T>.randomOrNullEntry(): T? =
    randomOrNullDirect()

internal inline fun randomUuidEntry(): UUID =
    randomUuidDirect()

private inline fun File.readTextEntry(): String =
    readTextDirect()

internal inline fun <T> MutableList<T>.removeAtEntry(index: Int): T =
    removeAtDirect(index)

internal inline fun <T> MutableCollection<T>.removeEntry(
    element: T,
): Boolean =
    removeDirect(element = element)

internal inline fun <K, V> MutableMap<K, V>.removeEntry(
    key: K,
): V? =
    removeDirect(key = key)

internal inline fun <K, V> ConcurrentHashMap<K, V>.removeEntry(
    key: K,
    value: V,
): Boolean =
    removeDirect(key = key, value = value)

internal inline fun SharedPreferences.Editor.removeEntry(
    key: String?,
): SharedPreferences.Editor =
    removeDirect(key = key)

internal inline fun JSONObject.removeEntry(
    name: String,
): Any? =
    removeDirect(name = name)

internal inline fun String.removePrefixEntry(prefix: String): String =
    removePrefixDirect(prefix)

internal inline fun String.removePrefixEntry(prefix: Char): String =
    this.removePrefixDirect(prefix = prefix)

internal inline fun String.removeSuffixEntry(suffix: String): String =
    removeSuffixDirect(suffix)

internal inline fun File.renameToEntry(
    dest: File,
): Boolean =
    renameToDirect(dest)

internal inline fun String.replaceEntry(
    old: String,
    new: String,
): String =
    replaceDirect(old, new)

internal inline fun String.replaceFileUnsafeEntry(repl: Char): String =
    replaceFileUnsafeDirect(repl)

internal inline fun HttpURLConnection.responseCodeEntry(
): Int =
    responseCodeDirect()

private fun String.scanSegmentsEntry(
    sep: Char,
    maxSegments: Int,
    block: (String) -> Boolean,
) =
    scanSegmentsDirect(sep, maxSegments, block)

internal inline fun <A, B> Pair<A, B>.secondEntry(): B =
    secondDirect()

internal inline fun <A, B, C> Triple<A, B, C>.secondEntry(): B =
    secondDirect()

internal inline fun <T> setOfEntry(vararg elements: T): Set<T> =
    setOfDirect(*elements)

internal inline fun URLConnection.setRequestPropertyEntry(
    key: String,
    value: String?,
) =
    setRequestPropertyDirect(key, value)

internal inline fun Toast.showEntry() =
    showDirect()

private inline fun simpleDateFormatEntry(
    pattern: String,
    locale: Locale,
): SimpleDateFormat =
    simpleDateFormatDirect(pattern, locale)

internal inline fun <T : Comparable<T>> MutableList<T>.sortEntry() =
    sortDirect()

internal inline fun <T> MutableList<T>.sortWithEntry(
    comparator: Comparator<in T>,
) =
    sortWithDirect(comparator)

internal inline fun <T : Comparable<T>> Iterable<T>.sortedEntry(): List<T> =
    sortedDirect()

internal inline fun Int.spEntry(): TextUnit =
    spDirect()

internal inline fun Float.spEntry(): TextUnit =
    spDirect()

internal inline fun Double.spEntry(): TextUnit =
    spDirect()

internal inline fun String.splitEntry(sep: String): List<String> =
    splitDirect(sep)

internal inline fun String.splitEntry(sep: Char): List<String> =
    splitDirect(sep)

internal inline fun String.splitTagEntry(): List<String> =
    splitTagDirect()

internal inline fun Context.startActivityEntry(
    intent: Intent,
) =
    startActivityDirect(intent)

internal inline fun String.startsWithEntry(
    prefix: String,
    ignoreCase: Boolean = false,
): Boolean =
    startsWithDirect(prefix, ignoreCase)

internal inline fun String.startsWithEntry(
    prefix: Char,
): Boolean =
    this.startsWithDirect(prefix = prefix)

internal inline fun String.substringBeforeEntry(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String =
    substringBeforeDirect(delimiter, missingDelimiterValue)

internal inline fun String.substringBeforeEntry(
    delimiter: String,
    missingDelimiterValue: String = this,
): String =
    substringBeforeDirect(delimiter, missingDelimiterValue)

internal inline fun String.substringEntry(startIndex: Int): String =
    substringDirect(startIndex)

internal inline fun String.substringEntry(
    startIndex: Int,
    endIndex: Int,
): String =
    substringDirect(startIndex, endIndex = endIndex)

internal inline fun <T> List<T>.takeCachedEntry(n: Int): List<T> =
    takeCachedDirect(n)

internal inline fun <T> List<T>.takeEntry(n: Int): List<T> =
    takeDirect(n)

internal inline fun String.takeEntry(n: Int): String =
    takeDirect(n)

internal inline fun <T> List<T>.takeLastEntry(n: Int): List<T> =
    takeLastDirect(n)

internal inline fun String.takeLastEntry(n: Int): String =
    takeLastDirect(n)

internal inline fun timeZoneDefaultEntry(): TimeZone =
    timeZoneDefaultDirect()

internal inline fun String.toByteArrayEntry(
    charset: Charset,
): ByteArray =
    toByteArrayDirect(charset)

internal inline fun ByteArrayOutputStream.toByteArrayEntry(
): ByteArray =
    toByteArrayDirect()

internal inline fun Signature.toByteArrayEntry(
): ByteArray =
    toByteArrayDirect()

internal inline fun Number.toByteEntry(): Byte =
    toByteDirect()

internal inline fun Number.toDoubleEntry(): Double =
    toDoubleDirect()

internal inline fun ULong.toDoubleEntry(): Double =
    toDoubleDirect()

internal inline fun UInt.toDoubleEntry(): Double =
    toDoubleDirect()

internal inline fun String.toDoubleEntry(): Double =
    toDoubleDirect()

internal inline fun Number.toFloatEntry(): Float =
    toFloatDirect()

internal inline fun ULong.toFloatEntry(): Float =
    toFloatDirect()

internal inline fun UInt.toFloatEntry(): Float =
    toFloatDirect()

internal inline fun String.toFloatEntry(): Float =
    toFloatDirect()

internal inline fun Number.toIntEntry(): Int =
    toIntDirect()

internal inline fun ULong.toIntEntry(): Int =
    toIntDirect()

internal inline fun UInt.toIntEntry(): Int =
    toIntDirect()

internal inline fun String.toIntEntry(): Int =
    toIntDirect()

internal inline fun Char.toIntEntry(): Int =
    toIntDirect()

internal inline fun String.toIntOrNullEntry(): Int? =
    toIntOrNullDirect()

internal inline fun Number.toLongEntry(): Long =
    toLongDirect()

internal inline fun ULong.toLongEntry(): Long =
    toLongDirect()

internal inline fun UInt.toLongEntry(): Long =
    toLongDirect()

internal inline fun String.toLongEntry(): Long =
    toLongDirect()

internal inline fun String.toLongOrNullEntry(): Long? =
    toLongOrNullDirect()

internal inline fun <T> Collection<T>.toSetEntry(): Set<T> =
    toSetDirect()

internal inline fun Any?.toStringEntry(): String =
    toStringDirect()

internal inline fun String.trimCharsEntry(
    vararg chars: Char,
): String =
    trimCharsDirect(*chars)

internal inline fun String.trimEntry(): String =
    trimDirect()

internal inline fun String.trimEndEntry(): String =
    trimEndDirect()

internal inline fun <A, B, C> tripleEntry(
    first: A,
    second: B,
    third: C,
): Triple<A, B, C> =
    tripleDirect(first, second, third)

internal inline fun urlEntry(spec: String): URL =
    urlDirect(spec = spec)

internal inline fun urlEntry(
    context: URL,
    spec: String,
): URL =
    urlDirect(context = context, spec = spec)

internal inline fun <K, V> Map<K, V>.valuesEntry(): Collection<V> =
    valuesDirect()

internal inline fun OutputStream.writeEntry(
    bytes: ByteArray,
    offset: Int,
    length: Int,
) =
    writeDirect(bytes = bytes, offset = offset, length = length)

internal inline fun OutputStream.writeEntry(bytes: ByteArray) =
    writeDirect(bytes = bytes)

internal inline fun OutputStream.writeEntry(value: Int) =
    writeDirect(value = value)

internal inline fun Writer.writeEntry(text: String) =
    writeDirect(text = text)

internal inline fun Writer.writeEntry(
    text: String,
    offset: Int,
    length: Int,
) =
    writeDirect(text = text, offset = offset, length = length)

internal inline fun File.writeTextEntry(text: String) =
    writeTextDirect(text)

// v10.110.0 fix: entries for receivers
// the first pass could not parse
// (star-projected and nullable types),
// signatures verbatim from the originals.

internal inline fun <T> List<T>.firstEntry(): T =
    firstDirect()

internal inline fun String.firstEntry(): Char =
    firstDirect()

internal inline fun Collection<*>.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun Collection<*>.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun Map<*, *>.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun Map<*, *>.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

internal inline fun Array<*>.isEmptyEntry(): Boolean =
    isEmptyDirect()

internal inline fun Array<*>.isNotEmptyEntry(): Boolean =
    isNotEmptyDirect()

@OptIn(ExperimentalContracts::class)
internal fun Collection<*>?.isNullOrEmptyEntry(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyEntry != null)
    }
    return isNullOrEmptyDirect()
}

@OptIn(ExperimentalContracts::class)
internal fun Map<*, *>?.isNullOrEmptyEntry(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyEntry != null)
    }
    return isNullOrEmptyDirect()
}

@OptIn(ExperimentalContracts::class)
internal fun Array<*>?.isNullOrEmptyEntry(): Boolean {
    kotlin.contracts.contract {
        returns(false) implies (this@isNullOrEmptyEntry != null)
    }
    return isNullOrEmptyDirect()
}

internal inline fun Array<*>.lengthEntry(): Int =
    lengthDirect()

internal inline fun List<*>.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun Array<*>.indicesEntry(): IntRange =
    indicesDirect()

internal inline fun <A, B> Pair<A, B>.firstEntry(): A =
    firstDirect()

internal inline fun <A, B, C> Triple<A, B, C>.firstEntry(): A =
    firstDirect()

internal inline fun List<*>.lastIndexEntry(): Int =
    lastIndexDirect()

internal inline fun Array<*>.lastIndexEntry(): Int =
    lastIndexDirect()

// v10.111.0 shared entries: size/then/ordinal
// spellings written once. Each forwards to the
// exact Direct spelling it replaced; values,
// order and behaviour unchanged.
internal inline fun ByteArray.sizeEntry(): Int = sizeDirect()

internal inline fun IntArray.sizeEntry(): Int = sizeDirect()

internal inline fun LongArray.sizeEntry(): Int = sizeDirect()

internal inline fun CharArray.sizeEntry(): Int = sizeDirect()

internal inline fun FloatArray.sizeEntry(): Int = sizeDirect()

internal inline fun DoubleArray.sizeEntry(): Int = sizeDirect()

internal inline fun BooleanArray.sizeEntry(): Int = sizeDirect()

internal inline fun ShortArray.sizeEntry(): Int = sizeDirect()

internal inline fun ByteArrayOutputStream.sizeEntry(
): Int = sizeDirect()

internal inline fun <T> Comparator<T>.thenEntry(
    other: Comparator<in T>,
): Comparator<T> = thenDirect(other)

// v10.112.0 shared entries: inline and
// trailing-lambda direct spellings
// written once. Signatures extracted
// verbatim from the originals (inline/
// suspend kept); each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal inline fun <T> T.alsoEntry(
    block: (T) -> Unit,
): T =
    alsoDirect(block)

internal inline fun StringBuilder.appendLineEntry(
): StringBuilder =
    appendLineDirect()

internal inline fun StringBuilder.appendLineEntry(
    value: String,
): StringBuilder =
    appendLineDirect(value = value)

internal inline fun StringBuilder.appendLineEntry(
    value: CharSequence,
): StringBuilder =
    appendLineDirect(value = value)

internal inline fun StringBuilder.appendLineEntry(
    value: Any?,
): StringBuilder =
    appendLineDirect(value = value)

internal inline fun <T> T.applyEntry(
    block: T.() -> Unit,
): T =
    applyDirect(block)

internal inline fun SharedPreferences.Editor.applyEntry() =
    applyDirect()



internal inline fun Int.coerceAtLeastEntry(min: Int): Int =
    coerceAtLeastDirect(min)

internal inline fun Long.coerceAtLeastEntry(min: Long): Long =
    coerceAtLeastDirect(min)

internal inline fun Float.coerceAtLeastEntry(min: Float): Float =
    coerceAtLeastDirect(min)

internal inline fun Double.coerceAtLeastEntry(min: Double): Double =
    coerceAtLeastDirect(min)

internal inline fun Int.coerceAtMostEntry(max: Int): Int =
    coerceAtMostDirect(max)

internal inline fun Long.coerceAtMostEntry(max: Long): Long =
    coerceAtMostDirect(max)

internal inline fun Float.coerceAtMostEntry(max: Float): Float =
    coerceAtMostDirect(max)

internal inline fun Double.coerceAtMostEntry(max: Double): Double =
    coerceAtMostDirect(max)

internal inline fun Int.coerceInEntry(
    min: Int, max: Int,
): Int =
    coerceInDirect(min, max)

internal inline fun Long.coerceInEntry(
    min: Long, max: Long,
): Long =
    coerceInDirect(min, max)

internal inline fun Float.coerceInEntry(
    min: Float, max: Float,
): Float =
    coerceInDirect(min, max)

internal inline fun Double.coerceInEntry(
    min: Double, max: Double,
): Double =
    coerceInDirect(min, max)

internal inline fun <T> Array<T>.firstOrNullEntry(): T? =
    firstOrNullDirect()

internal inline fun <T> Iterable<T>.firstOrNullEntry(
    predicate: (T) -> Boolean,
): T? =
    firstOrNullDirect(predicate)

internal inline fun <T> Iterable<T>.forEachEntry(
    action: (T) -> Unit,
) =
    forEachDirect(action)

internal inline fun <T> Array<T>.forEachEntry(
    action: (T) -> Unit,
) =
    forEachDirect(action)

internal inline fun IntArray.forEachEntry(
    action: (Int) -> Unit,
) =
    forEachDirect(action)

internal inline fun <K, V> Map<K, V>.forEachEntry(
    action: (Map.Entry<K, V>) -> Unit,
) =
    forEachDirect(action)

internal inline fun <T> Iterable<T>.forEachIndexedEntry(
    action: (Int, T) -> Unit,
) =
    forEachIndexedDirect(action)

internal inline fun <K, V> MutableMap<K, V>.getOrPutEntry(
    key: K,
    defaultValue: () -> V,
): V =
    getOrPutDirect(key = key, defaultValue = defaultValue)

internal inline fun <K, V> hashMapEntry(): HashMap<K, V> =
    hashMapDirect()

internal inline fun <K, V> hashMapEntry(capacity: Int): HashMap<K, V> =
    hashMapDirect(capacity = capacity)

internal inline fun <K, V> hashMapEntry(
    capacity: Int,
    loadFactor: Float,
): HashMap<K, V> =
    hashMapDirect(capacity = capacity, loadFactor = loadFactor)

internal inline fun <K, V> hashMapEntry(map: Map<K, V>): HashMap<K, V> =
    hashMapDirect(map = map)

internal inline fun <T> hashSetEntry(): HashSet<T> =
    hashSetDirect()

internal inline fun <T> hashSetEntry(
    capacity: Int,
): HashSet<T> =
    hashSetDirect(capacity = capacity)

internal inline fun <T> hashSetEntry(
    elements: Collection<T>,
): HashSet<T> =
    hashSetDirect(elements = elements)

internal inline fun <T> List<T>.indexOfFirstEntry(
    predicate: (T) -> Boolean,
): Int =
    indexOfFirstDirect(predicate)

internal inline fun Iterable<String>.joinEntry(
    separator: String,
): String =
    joinDirect(separator)

internal inline fun <T> Iterable<T>.joinEntry(
    separator: String,
    transform: (T) -> CharSequence,
): String =
    joinDirect(separator, transform = transform)

internal inline fun <T> jsonArrayOfEntry(
    items: List<T>,
    convert: (T) -> Any?,
): JSONArray =
    jsonArrayOfDirect(items, convert)

internal fun CoroutineScope.launchEntry(
    block: suspend CoroutineScope.() -> Unit,
): Job =
    launchDirect(block)

internal fun CoroutineScope.launchIoEntry(
    block: suspend CoroutineScope.() -> Unit,
): Job =
    launchIoDirect(block)

internal fun CoroutineScope.launchMainEntry(
    block: suspend CoroutineScope.() -> Unit,
): Job =
    launchMainDirect(block)

internal inline fun <T, R> T.letEntry(
    block: (T) -> R,
): R =
    letDirect(block)

internal inline fun <K, V> linkedHashMapEntry(): LinkedHashMap<K, V> =
    linkedHashMapDirect()

internal inline fun <K, V> linkedHashMapEntry(
    capacity: Int,
): LinkedHashMap<K, V> =
    linkedHashMapDirect(capacity = capacity)

internal inline fun <K, V> linkedHashMapEntry(
    capacity: Int,
    loadFactor: Float,
): LinkedHashMap<K, V> =
    linkedHashMapDirect(capacity = capacity, loadFactor = loadFactor)

internal inline fun <K, V> linkedHashMapEntry(
    capacity: Int,
    loadFactor: Float,
    accessOrder: Boolean,
): LinkedHashMap<K, V> =
    linkedHashMapDirect(capacity = capacity, loadFactor = loadFactor, accessOrder = accessOrder)

internal inline fun <K, V> linkedHashMapEntry(
    map: Map<K, V>,
): LinkedHashMap<K, V> =
    linkedHashMapDirect(map = map)

internal inline fun maxEntry(a: Int, b: Int): Int =
    maxDirect(a, b)

internal inline fun maxEntry(a: Long, b: Long): Long =
    maxDirect(a, b)

internal inline fun maxEntry(a: Float, b: Float): Float =
    maxDirect(a, b)

internal inline fun maxEntry(a: Double, b: Double): Double =
    maxDirect(a, b)

internal inline fun maxEntry(a: Int, b: Int, c: Int): Int =
    maxDirect(a, b, c = c)

internal inline fun <T, R : Comparable<R>> Iterable<T>.maxOfEntry(
    selector: (T) -> R,
): R =
    maxOfDirect(selector = selector)

internal inline fun <T> MutableList<T>.mergeSortByIndexEntry(
    descending: Boolean,
    compareKeys: (Int, Int) -> Int,
) =
    mergeSortByIndexDirect(descending, compareKeys)

internal inline fun minEntry(a: Int, b: Int): Int =
    minDirect(a, b)

internal inline fun minEntry(a: Long, b: Long): Long =
    minDirect(a, b)

internal inline fun minEntry(a: Float, b: Float): Float =
    minDirect(a, b)

internal inline fun minEntry(a: Double, b: Double): Double =
    minDirect(a, b)

internal inline fun minEntry(a: Int, b: Int, c: Int): Int =
    minDirect(a, b, c = c)

internal inline fun <T> mutableListOfEntry(
    vararg elements: T,
): MutableList<T> =
    mutableListOfDirect(*elements)

internal inline fun <K, V> mutableMapOfEntry(
    vararg pairs: Pair<K, V>,
): MutableMap<K, V> =
    mutableMapOfDirect(*pairs)

internal inline fun String.repeatEntry(n: Int): String =
    repeatDirect(n = n)

internal inline fun repeatEntry(
    times: Int,
    action: (Int) -> Unit,
) =
    repeatDirect(times = times, action = action)

internal inline fun requireEntry(value: Boolean) =
    requireDirect(value)

internal inline fun requireEntry(
    value: Boolean,
    lazyMessage: () -> Any,
) =
    requireDirect(value, lazyMessage = lazyMessage)

internal inline fun <R> runEntry(block: () -> R): R =
    runDirect(block)

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByDescendingEntry(
    selector: (T) -> R,
) =
    sortByDescendingDirect(selector = selector)

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByEntry(
    selector: (T) -> R,
) =
    sortByDirect(selector = selector)

internal inline fun <T> MutableList<T>.sortByIntDescendingEntry(
    selector: (T) -> Int,
) =
    sortByIntDescendingDirect(selector)

internal inline fun <T, R : Comparable<R>> MutableList<T>.sortByKeyEntry(
    descending: Boolean,
    selector: (T) -> R,
) =
    sortByKeyDirect(descending = descending, selector = selector)

internal inline fun <T> MutableList<T>.sortByLongDescendingEntry(
    selector: (T) -> Long,
) =
    sortByLongDescendingDirect(selector)

internal inline fun <T> synchronizedEntry(
    lock: Any,
    block: () -> T,
): T =
    synchronizedDirect(lock, block)

internal inline fun <T> T.takeIfEntry(
    predicate: (T) -> Boolean,
): T? =
    takeIfDirect(predicate)

internal fun <T> threadLocalEntry(
    supplier: () -> T,
): ThreadLocal<T> =
    threadLocalDirect(supplier)

internal inline fun <T, R> withEntry(
    receiver: T,
    block: T.() -> R,
): R =
    withDirect(receiver, block)

internal suspend fun <T> withIoEntry(
    block: suspend CoroutineScope.() -> T,
): T =
    withIoDirect(block)

internal suspend fun <T> withMainEntry(
    block: suspend CoroutineScope.() -> T,
): T =
    withMainDirect(block)

internal suspend fun <T> withNonCancellableEntry(
    block: suspend CoroutineScope.() -> T,
): T =
    withNonCancellableDirect(block)

// v10.113.0 shared entries: remaining
// direct spellings written once.
// written once. Signatures extracted
// verbatim from the originals (inline/
// suspend kept); each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal inline fun downloadReadyEntry(
    file: File,
): DownloadState.ReadyToInstall =
    downloadReadyDirect(file)

internal inline fun <T> List<T>.dropLastEntry(n: Int): List<T> =
    dropLastDirect(n)

internal inline fun File.existsEntry(): Boolean =
    existsDirect()

internal inline fun <K, V> Map<K, V>.filterKeysEntry(
    predicate: (K) -> Boolean,
): Map<K, V> =
    filterKeysDirect(predicate = predicate)

internal inline fun <K, V> Map<K, V>.filterValuesEntry(
    predicate: (V) -> Boolean,
): Map<K, V> =
    filterValuesDirect(predicate = predicate)

internal inline fun <T> Iterable<T>.firstEntry(
    predicate: (T) -> Boolean,
): T? =
    firstDirect(predicate)

internal inline fun String.firstLineEntry(): String =
    firstLineDirect()

private inline fun SharedPreferences.getFloatEntry(
    key: String?,
    defValue: Float,
): Float =
    getFloatDirect(key, defValue)

private inline fun SharedPreferences.getLongEntry(
    key: String?,
    defValue: Long,
): Long =
    getLongDirect(key, defValue)

internal inline fun hasSchemePrefixEntry(lower: String): Boolean =
    hasSchemePrefixDirect(lower)

internal inline fun String.importIdsEntry(
    maxParts: Int = SharedIntMaxValue,
): List<String> =
    importIdsDirect(maxParts)

internal inline fun isMonthKeyEntry(key: String): Boolean =
    isMonthKeyDirect(key)

internal inline fun String.linesEntry(): List<String> =
    linesDirect()

internal inline fun File.mkdirsEntry(): Boolean =
    mkdirsDirect()

internal inline fun <T> mutableSetOfEntry(
    vararg elements: T,
): MutableSet<T> =
    mutableSetOfDirect(*elements)

internal inline fun URLConnection.outputStreamEntry(
): OutputStream =
    outputStreamDirect()

private inline fun SharedPreferences.Editor.putLongEntry(
    key: String?,
    value: Long,
): SharedPreferences.Editor =
    putLongDirect(key, value)

private inline fun SharedPreferences.Editor.putStringSetEntry(
    key: String?,
    values: Set<String>?,
): SharedPreferences.Editor =
    putStringSetDirect(key, values)

internal inline fun String.replaceCompareUnsafeEntry(): String =
    replaceCompareUnsafeDirect()

internal inline fun <T> MutableList<T>.sortByDoubleEntry(
    selector: (T) -> Double,
) =
    sortByDoubleDirect(selector)

internal inline fun Iterable<String>.sortedJoinEntry(
    separator: String,
): String =
    sortedJoinDirect(separator)

internal inline fun String.splitCharsEntry(
    vararg seps: Char,
    maxParts: Int = SharedIntMaxValue,
): List<String> =
    splitCharsDirect(*seps, maxParts = maxParts)

internal inline fun String.splitImportEntry(
    maxParts: Int = SharedIntMaxValue,
): List<String> =
    splitImportDirect(maxParts)

internal inline fun String.stripMdBulletEntry(): String =
    stripMdBulletDirect()

internal inline fun String.stripMdLinksEntry(): String =
    stripMdLinksDirect()

internal inline fun <T> List<T>.subListEntry(
    fromIndex: Int,
    toIndex: Int,
): List<T> =
    subListDirect(fromIndex, toIndex)

internal inline fun String.substringAfterEntry(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String =
    substringAfterDirect(delimiter, missingDelimiterValue)

internal inline fun String.substringAfterEntry(
    delimiter: String,
    missingDelimiterValue: String = this,
): String =
    substringAfterDirect(delimiter, missingDelimiterValue)

internal inline fun String.substringAfterLastEntry(
    delimiter: Char,
    missingDelimiterValue: String = this,
): String =
    substringAfterLastDirect(delimiter, missingDelimiterValue)

internal inline fun String.substringAfterLastEntry(
    delimiter: String,
    missingDelimiterValue: String = this,
): String =
    substringAfterLastDirect(delimiter, missingDelimiterValue)

internal inline fun String.uppercaseEntry(): String =
    uppercaseDirect()

internal suspend fun <T> withDefaultEntry(
    block: suspend CoroutineScope.() -> T,
): T =
    withDefaultDirect(block)
