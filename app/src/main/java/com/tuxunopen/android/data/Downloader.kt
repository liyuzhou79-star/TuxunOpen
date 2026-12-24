package com.tuxunopen.android.data

import android.os.StatFs
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.Collections
import java.util.concurrent.CancellationException
import java.util.concurrent.atomic.AtomicInteger

import androidx.compose.runtime.Immutable
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import com.tuxunopen.android.R
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.withLock

/** Live state of one app's download, driven by the UI layer. */
internal sealed interface DownloadState {
    data object Idle : DownloadState
    @Immutable
    data class Downloading(
        val percent: Int,
        val doneBytes: Long,
        val totalBytes: Long,
        val bytesPerSecond: Long = 0L,
        // 1-based try number; >1 while an auto-retry is pending/running.
        val attempt: Int = 1,
        // Plain-language note for retry waits; null during plain transfer.
        val note: String? = null,
    ) : DownloadState

    data object Queued : DownloadState
    data object Verifying : DownloadState
    @Immutable
    data class ReadyToInstall(val file: File) : DownloadState
    @Immutable
    data class Failed(val reason: String) : DownloadState
}

@Immutable
data class DownloadRecord(
    val appId: String,
    val appName: String,
    val version: String,
    val timeMillis: Long,
    val ok: Boolean,
    val note: String
)

object DownloadRecords {
    private const val PREFS = "tuxunopen-downloads"
    private const val KEY = "records"
    private const val SEP = "\u0001"
    private const val ROW = "\u0002"

    /**
     * Record count (v10.21.0): reads the v10.18.0
     * parse cache through [list] instead of
     * re-scanning the stored text row by row.
     * Same validity rule and same cap as
     * [list], so the count can never disagree
     * with the list on corrupt/oversized prefs.
     */
    fun count(context: Context): Int =
        listIdleEntry(context).sizeEntry()

    // Perf (v10.18.0): every read re-parsed the
    // stored text (records page, traffic page,
    // stats analysis, monthly report, export,
    // backup). One cache keyed by the raw string
    // serves repeat reads; any write (record /
    // delete / clear / import) changes the raw
    // and re-parses. The holder swaps as a single
    // volatile reference, so background recording
    // and UI reads can never see a mismatched
    // raw/list pair. Same records, same order;
    // callers only iterate the returned list.
    private class RecordsCache(
        val raw: String,
        val records: List<DownloadRecord>
    )

    @Volatile
    private var recordsCache: RecordsCache? = null

    fun list(context: Context): List<DownloadRecord> {
        val raw = context.cachedPrefsEntry(PREFS)
            .getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val cached = recordsCache
        if (cached != null && cached.raw == raw) {
            return cached.records
        }
        // Perf (v6.55.0): split + filter + mapNotNull was
        // three passes; collect once. Same records.
        // Fail-safe (v9.1.0): reads cap at the same
        // cap writes enforce; corrupt prefs or a
        // hostile backup with 100k rows must not
        // build a 100k list for the UI. Negative
        // times read as 0.
        // records-200 (v10.501.0): cap raised
        // 50 -> 200 so history, traffic and
        // monthly analysis keep four times
        // as much; old records stay.
        val out = arrayListEntry<DownloadRecord>(200)
        for (row in raw.splitEntry(ROW)) {
            if (row.isBlankEntry()) continue
            val p = row.splitEntry(SEP)
            if (p.sizeEntry() < 6) continue
            out.addEntry(
                downloadRecordEntry(
                    appId = p[0],
                    appName = p[1],
                    version = p[2],
                    timeMillis = (p[3].toLongOrNullEntry()
                        ?: 0L).coerceAtLeastEntry(0L),
                    ok = p[4] == "1",
                    note = p[5],
                )
            )
            if (out.sizeEntry() >= 200) break
        }
        recordsCache = RecordsCache(raw, out)
        return out
    }

    fun clear(context: Context) {
        context.cachedPrefsEntry(PREFS)
            .editEntry().removeEntry(KEY).applyEntry()
    }

    /** Replace the whole history (backup import); newest first, capped. */
    internal fun replaceAll(
        context: Context,
        records: List<DownloadRecord>,
    ): List<DownloadRecord> {
        // records-200 (v10.501.0): backup
        // import keeps up to 200 now, and
        // its count reports the real
        // stored number.
        val next = records.takeEntry(200)
        persistIdleEntry(context, next)
        return next
    }

    fun add(context: Context, record: DownloadRecord) {
        // Perf (v6.51.0): plus + take copied the whole
        // history twice; collect once, stop at cap.
        // records-200 (v10.501.0): the 201st
        // record evicts the oldest; the
        // records page header says so.
        val next = arrayListEntry<DownloadRecord>(200)
        next.addEntry(record)
        for (old in listIdleEntry(context)) {
            next.addEntry(old)
            if (next.sizeEntry() >= 200) break
        }
        persistIdleEntry(context, next)
    }

    /**
     * Delete one record (the first exact match, so identical twins keep
     * the other copy). Returns false when it was already gone.
     */
    internal fun delete(context: Context, record: DownloadRecord): Boolean {
        val rows = arrayListEntry(listIdleEntry(context))
        if (!rows.removeEntry(record)) return false
        persistIdleEntry(context, rows)
        return true
    }

    // records-clear-failed (v10.299.0): drop only
    // the not-downloaded records, keep every
    // success; returns how many really went.
    internal fun clearFailed(context: Context): Int {
        val rows = listIdleEntry(context)
        val kept = arrayListEntry<DownloadRecord>(rows.sizeEntry())
        var removed = 0
        for (row in rows) {
            if (row.ok) kept.addEntry(row) else removed++
        }
        if (removed == 0) return 0
        persistIdleEntry(context, kept)
        return removed
    }

    // records-clear-succeeded (v10.424.0): the
    // mirror of clearFailed — drop only the
    // succeeded records, keep every failure
    // for later retry; returns how many
    // really went, writes nothing on zero.
    internal fun clearSucceeded(context: Context): Int {
        val rows = listIdleEntry(context)
        val kept = arrayListEntry<DownloadRecord>(rows.sizeEntry())
        var removed = 0
        for (row in rows) {
            if (row.ok) removed++ else kept.addEntry(row)
        }
        if (removed == 0) return 0
        persistIdleEntry(context, kept)
        return removed
    }

    private fun persist(context: Context, rows: List<DownloadRecord>) {
        if (rows.isEmptyEntry()) {
            clear(context)
            return
        }
        // Imported text must not smuggle in the row/field separators.
        // v9.1.0: fields also cap in length (real ids/
        // names/versions/notes sit far below), never
        // splitting a surrogate pair at the cut, so a
        // hostile backup cannot park megabyte strings
        // in prefs and every history row.
        fun clean(v: String, max: Int): String {
            val flat = v.replaceEntry(SEP, " ")
                .replaceEntry(ROW, " ")
            return if (flat.lengthEntry() <= max) {
                flat
            } else if (flat[max - 1].isHighSurrogateEntry()) {
                flat.substringEntry(0, max - 1)
            } else {
                flat.substringEntry(0, max)
            }
        }
        val raw = rows.joinEntry(ROW) {
            listOfEntry(
                clean(it.appId, 200), clean(it.appName, 200),
                clean(it.version, 100),
                it.timeMillis.coerceAtLeastEntry(0L)
                    .toStringEntry(),
                if (it.ok) "1" else "0",
                clean(it.note, 500),
            ).joinEntry(SEP)
        }
        context.cachedPrefsEntry(PREFS)
            .editEntry().putStringEntry(KEY, raw).applyEntry()
    }

private fun persistIdleEntry(context: Context, rows: List<DownloadRecord>) =
persist(context = context, rows = rows)

private fun listIdleEntry(context: Context): List<DownloadRecord> =
list(context = context)
}

internal object NetworkCheck {

    // Perf (v10.26.0): the connectivity service is
    // the same app-scoped object every time;
    // re-asking the system per online/Wi-Fi check
    // (and per traffic record) was a service
    // lookup for nothing. The network and its
    // capabilities are still read live on every
    // call, so every verdict is unchanged.
    @Volatile
    private var cachedManager: ConnectivityManager? = null

    internal fun manager(
        context: Context,
    ): ConnectivityManager? {
        cachedManager?.letEntry { return it }
        val cm = context.applicationContext
            .getSystemServiceEntry(SharedConnectivityService)
            as? ConnectivityManager
        cachedManager = cm
        return cm
    }

    private inline fun capabilities(
        context: Context,
    ): NetworkCapabilities? {
        val cm = manager(context) ?: return null
        val network = cm.activeNetwork ?: return null
        return cm.getNetworkCapabilities(network)
    }

    internal fun isOnline(context: Context): Boolean =
        capabilitiesNetworkCheckEntry(context)?.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET,
        ) == true

    internal fun isWifi(context: Context): Boolean {
        val caps = capabilitiesNetworkCheckEntry(context) ?: return false
        return caps.hasTransportEntry(SharedTransportWifi) ||
            caps.hasTransportEntry(SharedTransportEthernet)
    }

    /**
     * (online, wifi) from one system query
     * (v10.10.0). Callers that need both used to ask
     * twice (two service lookups, two capability
     * reads, and the network could even flip between
     * the answers); one snapshot is cheaper and
     * self-consistent. Same verdicts as [isOnline]
     * and [isWifi].
     */
    fun snapshot(context: Context): Pair<Boolean, Boolean> {
        val caps = capabilitiesNetworkCheckEntry(context)
            ?: return false to false
        return caps.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET,
        ) to (caps.hasTransportEntry(
            SharedTransportWifi,
        ) || caps.hasTransportEntry(
            SharedTransportEthernet,
        ))
    }

private fun capabilitiesNetworkCheckEntry(
        context: Context,
    ): NetworkCapabilities? =
capabilities(context)
}

/**
 * Itemized storage the store itself is using, in real on-disk
 * bytes. Categories never double-count: offline packages and
 * partials are split out of the download cache, icons out of the
 * icon cache, and [otherCacheBytes] is whatever else sits in
 * cacheDir. [recordsBytes] is the actual size of the store's
 * SharedPreferences files (settings, favorites, groups, saved
 * searches, histories, download records...), so it is the honest
 * "记录" footprint, not an estimate.
 */
@Immutable
data class StorageUsage(
    val iconCacheBytes: Long,
    val iconCacheCount: Int,
    val offlinePackageBytes: Long,
    val offlinePackageCount: Int,
    val partialBytes: Long,
    val partialCount: Int,
    val catalogCacheBytes: Long,
    val logBytes: Long,
    val recordsBytes: Long,
    val downloadRecordCount: Int,
    val otherCacheBytes: Long,
) {
    /** 缓存合计: icons + other cache (packages counted separately). */
    val cacheBytes get() = iconCacheBytes + otherCacheBytes

    /** 离线包合计: complete packages + unfinished partials. */
    val offlineBytes get() = offlinePackageBytes + partialBytes

    /** Everything itemized above. */
    val totalBytes
        get() = cacheBytes + offlineBytes + catalogCacheBytes +
            logBytes + recordsBytes

    /**
     * What the one-tap clean frees by default: caches, offline
     * packages, partials and the log. Records and the catalog
     * cache are kept unless explicitly included.
     */
    val cleanableBytes
        get() = cacheBytes + offlineBytes + logBytes
}

/** What a cleanup actually freed, itemized like [StorageUsage]. */
@Immutable
data class StorageCleanResult(
    val iconBytesFreed: Long = 0L,
    val offlineBytesFreed: Long = 0L,
    val offlinePackagesDeleted: Int = 0,
    val partialBytesFreed: Long = 0L,
    val partialsDeleted: Int = 0,
    val catalogBytesFreed: Long = 0L,
    val logBytesFreed: Long = 0L,
    val otherCacheBytesFreed: Long = 0L,
    val downloadRecordsCleared: Int = 0,
) {
    val freedBytes
        get() = iconBytesFreed + offlineBytesFreed + partialBytesFreed +
            catalogBytesFreed + logBytesFreed + otherCacheBytesFreed

    val isEmpty
        get() = freedBytes == 0L && downloadRecordsCleared == 0

    operator fun plus(other: StorageCleanResult): StorageCleanResult =
        storageCleanResultEntry(
            iconBytesFreed = iconBytesFreed + other.iconBytesFreed,
            offlineBytesFreed =
                offlineBytesFreed + other.offlineBytesFreed,
            offlinePackagesDeleted =
                offlinePackagesDeleted + other.offlinePackagesDeleted,
            partialBytesFreed = partialBytesFreed + other.partialBytesFreed,
            partialsDeleted = partialsDeleted + other.partialsDeleted,
            catalogBytesFreed = catalogBytesFreed + other.catalogBytesFreed,
            logBytesFreed = logBytesFreed + other.logBytesFreed,
            otherCacheBytesFreed =
                otherCacheBytesFreed + other.otherCacheBytesFreed,
            downloadRecordsCleared =
                downloadRecordsCleared + other.downloadRecordsCleared
        )
}

/**
 * Storage accounting and cleanup policy. Every number comes from
 * walking the real files; every clean deletes real files and
 * reports the bytes it actually freed (a file that refuses to
 * delete is not counted). Nothing here touches settings,
 * favorites, groups or saved searches.
 */
internal object StorageManager {
    // SharedPreferences files this store owns; their on-disk size
    // is the records footprint. Keep in sync when adding a store.
    private val PREFS_NAMES = listOfEntry(
        "tuxunopen-settings",
        "tuxunopen-catalog",
        "tuxunopen-favorites",
        "tuxunopen-favorite-groups",
        "tuxunopen-saved-searches",
        "tuxunopen-search",
        "tuxunopen-recent",
        "tuxunopen-ignored",
        "tuxunopen-update-subscriptions",
        "tuxunopen-downloads",
        "tuxunopen-catalog-snapshots",
        "tuxunopen-onboarding",
        "tuxunopen-ui",
        "tuxunopen-personal-notes",
        "tuxunopen-home-sections",
        "tuxunopen-inbox",
        "tuxunopen-batch",
        "tuxunopen-download-traffic",
        "tuxunopen-monthly-usage",
        "tuxunopen-widget"
    )

    private fun fileBytes(file: File): Long =
        file.lengthEntry()

    private inline fun recordsBytes(context: Context): Long {
        val dir = fileEntry(context.dataDir, "shared_prefs")
        // Perf (v6.65.0): sumOf lambda pass; add the
        // record files directly. Same bytes.
        var total = 0L
        for (name in PREFS_NAMES) {
            total += fileBytesStorageManagerEntry(fileEntry(dir, "$name.xml"))
        }
        return total
    }

    /**
     * Icon-cache bytes only (v10.10.0): the preload
     * settings card shows just this number, but
     * usage() walks the whole cache, the offline
     * packages and the records to produce it. Walk
     * the icons dir alone; same bytes usage()
     * reports for the same moment.
     */
    internal fun iconCacheBytes(context: Context): Long {
        var total = 0L
        walkFilesEntry(fileEntry(context.cacheDir, "icons")) {
            file -> total += file.lengthEntry()
        }
        return total
    }

    /** Itemized usage right now; see [StorageUsage]. */
    internal fun usage(context: Context): StorageUsage {
        val iconsDir = fileEntry(context.cacheDir, "icons")
        val downloadsDir = fileEntry(context.cacheDir, "downloads")
        // Perf (v6.43.0): usage() used to walk the whole
        // cache dir once, icons/ twice (bytes, then count)
        // and downloads/ again, and scan the package list
        // five times (two filters, three sumOf). One cache
        // walk now classifies by path and counts icons in
        // the same pass; packages accumulate in one pass.
        // Anything in the download dir that is not a known
        // package file still counts, under other cache,
        // never twice; every number is unchanged.
        // Perf (v10.10.0): totals straight from one
        // directory pass; list() also parsed names
        // and sorted, which usage never needed.
        // Numbers unchanged.
        // Perf (v10.26.0): that package pass listed
        // and stat'ed the download directory, then
        // the cache walk below listed and stat'ed
        // it again. The package classification now
        // rides the same walk, restricted to direct
        // children of the download directory with
        // the same .apk/.apk.part name rule
        // packageTotals used. Every number is
        // unchanged.
        var packageBytes = 0L
        var completeBytes = 0L
        var completeCount = 0
        var partialBytes = 0L
        var partialCount = 0
        val iconsPrefix = iconsDir.path + SharedFileSeparator
        val downloadsPrefix =
            downloadsDir.path + SharedFileSeparator
        var cacheBytes = 0L
        var iconBytes = 0L
        var iconCount = 0
        var downloadDirBytes = 0L
        // Perf (v6.79.0): the walk is a no-op on a missing
        // dir; no separate exists() stat before it.
        walkFilesEntry(context.cacheDir) { file ->
            val size = file.lengthEntry()
            cacheBytes += size
            when {
                file.path.startsWithEntry(iconsPrefix) -> {
                    iconBytes += size
                    iconCount++
                }
                file.path.startsWithEntry(downloadsPrefix) -> {
                    downloadDirBytes += size
                    if (file.parent == downloadsDir.path) {
                        val name = file.name
                        if (name.endsWithEntry(".apk") ||
                            name.endsWithEntry(".apk.part")
                        ) {
                            packageBytes += size
                            if (name.endsWithEntry(".part")) {
                                partialBytes += size
                                partialCount++
                            } else {
                                completeBytes += size
                                completeCount++
                            }
                        }
                    }
                }
            }
        }
        val otherCache = (cacheBytes -
            iconBytes - downloadDirBytes).coerceAtLeastEntry(0L) +
            (downloadDirBytes - packageBytes).coerceAtLeastEntry(0L)
        return StorageUsage(
            iconCacheBytes = iconBytes,
            iconCacheCount = iconCount,
            offlinePackageBytes = completeBytes,
            offlinePackageCount = completeCount,
            partialBytes = partialBytes,
            partialCount = partialCount,
            catalogCacheBytes = CatalogRepository.catalogCacheBytesCatalogRepositoryEntry(context),
            logBytes = fileBytesStorageManagerEntry(fileEntry(context.filesDir, "tuxunopen.log")),
            recordsBytes = recordsBytes(context),
            downloadRecordCount = DownloadRecords.countDownloadRecordsEntry(context),
            otherCacheBytes = otherCache
        )
    }

    private fun deleteFiles(files: List<File>): Pair<Long, Int> {
        var freed = 0L
        var deleted = 0
        for (file in files) {
            val size = file.lengthEntry()
            if (file.deleteEntry()) {
                freed += size
                deleted++
            }
        }
        return freed to deleted
    }

    // Perf (v6.76.0): explicit-stack file walk instead of
    // the walkTopDown sequence machinery per file. Only
    // files are reported; symlinked directories are not
    // entered, so a link out of the cache is never swept
    // through its target (same rule as cleanOtherCache).

    private fun deleteDirContents(dir: File): Pair<Long, Int> {
        // Perf (v6.65.0): filter + toList copied the
        // walk; collect the files directly.
        val files = arrayListEntry<File>()
        walkFilesEntry(dir) { file -> files.addEntry(file) }
        return deleteFilesStorageManagerEntry(files)
    }

    /** Delete the icon cache; icons re-download on demand. */
    internal fun cleanIcons(context: Context): StorageCleanResult {
        val (freed, _) = deleteDirContents(fileEntry(context.cacheDir, "icons"))
        return storageCleanResultEntry(iconBytesFreed = freed)
    }

    /** Delete complete offline packages, optionally keeping [keep]. */
    internal fun cleanOfflinePackages(
        context: Context,
        keep: File? = null,
    ): StorageCleanResult = cleanOfflinePackagesStorageManagerEntry(
        context, keep, OfflinePackages.list(context)
    )

    // Perf (v6.46.0): cleanAll lists the download dir
    // once and shares the snapshot between the offline
    // and partial sweeps instead of scanning + parsing
    // every file name twice. Same deletion set/numbers.
    private fun cleanOfflinePackages(
        context: Context,
        keep: File?,
        listed: List<CachedApk>,
    ): StorageCleanResult {
        val keepPath = keep?.canonicalPathEntry()
        var freed = 0L
        var deleted = 0
        // Perf (v6.45.0): two filter passes built two
        // intermediate lists; collect-and-delete in one.
        for (target in listed) {
            if (target.isPartial) continue
            // Perf (v6.47.0): no canonicalPath resolve
            // per package when nothing is being kept.
            if (keepPath != null &&
                target.file.canonicalPathEntry() == keepPath
            ) {
                continue
            }
            if (OfflinePackages.delete(context, target)) {
                freed += target.sizeBytes
                deleted++
            }
        }
        return storageCleanResultEntry(
            offlineBytesFreed = freed,
            offlinePackagesDeleted = deleted
        )
    }

    /**
     * Delete unfinished ".part" downloads. They can no longer be
     * resumed after this; the next download starts from zero.
     */
    internal fun cleanPartials(context: Context): StorageCleanResult =
        cleanPartials(context, OfflinePackages.list(context))

    private inline fun cleanPartials(
        context: Context,
        listed: List<CachedApk>,
    ): StorageCleanResult {
        var freed = 0L
        var deleted = 0
        // Perf (v6.45.0): one pass, no filter copy.
        for (target in listed) {
            if (!target.isPartial) continue
            if (OfflinePackages.delete(context, target)) {
                freed += target.sizeBytes
                deleted++
            }
        }
        return storageCleanResultEntry(
            partialBytesFreed = freed,
            partialsDeleted = deleted
        )
    }

    /**
     * Delete the cached catalog. The next load falls back to the
     * bundled catalog until a refresh succeeds, so the UI should
     * reload its catalog state after calling this.
     */
    internal fun cleanCatalogCache(context: Context): StorageCleanResult =
        storageCleanResultEntry(
            catalogBytesFreed =
                CatalogRepository.clearCatalogCacheFilesCatalogRepositoryEntry(context)
        )

    internal fun cleanLog(context: Context): StorageCleanResult {
        val file = fileEntry(context.filesDir, "tuxunopen.log")
        val size = fileBytesStorageManagerEntry(file)
        return storageCleanResultEntry(
            logBytesFreed = if (size > 0 && file.deleteEntry()) size else 0L
        )
    }

    /** Cache files that are neither icons nor download packages. */
    internal fun cleanOtherCache(context: Context): StorageCleanResult {
        // Perf (v6.45.0): every cache file used to pay a
        // canonicalPath resolve plus a keep-dir scan, and
        // downloads/ was listed a second time for strays.
        // One walk now classifies by path prefix, same
        // as usage() since v6.43.0: icons/ and packages
        // are spared, stray non-package files directly
        // inside downloads/ are swept (nested files there
        // stay, as before), everything else goes. A
        // symlink pointing out of the cache is no longer
        // treated as other cache through its target.
        val iconsDir = fileEntry(context.cacheDir, "icons")
        val downloadsDir = fileEntry(context.cacheDir, "downloads")
        val iconsPrefix = iconsDir.path + SharedFileSeparator
        val downloadsPrefix =
            downloadsDir.path + SharedFileSeparator
        val targets = arrayListEntry<File>()
        walkFilesEntry(context.cacheDir) { file ->
            val path = file.path
            when {
                path.startsWithEntry(iconsPrefix) -> Unit
                path.startsWithEntry(downloadsPrefix) -> {
                    if (file.parent == downloadsDir.path &&
                        !file.name.endsWithEntry(".apk") &&
                        !file.name.endsWithEntry(".apk.part")
                    ) {
                        targets.addEntry(file)
                    }
                }
                else -> targets.addEntry(file)
            }
        }
        val (freed, _) = deleteFilesStorageManagerEntry(targets)
        return storageCleanResultEntry(otherCacheBytesFreed = freed)
    }

    /**
     * Clear history records: download records, search history and
     * recently viewed. Favorites, groups, saved searches and
     * settings are not records and are never touched here.
     */
    internal fun clearRecords(context: Context): StorageCleanResult {
        val count = DownloadRecords.countDownloadRecordsEntry(context)
        DownloadRecords.clearDownloadRecordsEntry(context)
        SearchHistoryStore.clearSearchHistoryStoreEntry(context)
        RecentlyViewedStore.clearRecentlyViewedStoreEntry(context)
        return storageCleanResultEntry(downloadRecordsCleared = count)
    }

    /**
     * One-tap clean: icon cache, other cache, offline packages,
     * partials and the log. The catalog cache and history records
     * are only included when explicitly asked, because losing
     * them is visible (older bundled catalog, empty history).
     */
    internal fun cleanAll(
        context: Context,
        includeCatalogCache: Boolean = false,
        includeRecords: Boolean = false,
        keepPackage: File? = null,
    ): StorageCleanResult {
        var result = cleanIcons(context) +
            cleanOtherCache(context)
        // Perf (v6.46.0): one listing, shared by both
        // package sweeps (see the private overloads).
        val listed = OfflinePackages.list(context)
        result += cleanOfflinePackagesStorageManagerEntry(
            context, keepPackage, listed,
        ) + cleanPartials(context, listed) +
            cleanLog(context)
        if (includeCatalogCache) result += cleanCatalogCache(context)
        if (includeRecords) result += clearRecords(context)
        if (!result.isEmpty) {
            AppLog.logAppLogEntry(
                context,
                "存储清理：释放 ${formatSizeEntry(result.freedBytes)}"
            )
        }
        return result
    }

    /**
     * Retention policy from settings: delete offline packages
     * (and partials) older than [StoreSettings.offlineRetentionDays].
     * 0 days means keep forever and deletes nothing. [keep] is
     * never deleted, however old it looks.
     */
    internal fun applyRetentionPolicy(
        context: Context,
        keep: File? = null,
        nowMillis: Long = nowMillisEntry(),
    ): StorageCleanResult = applyRetentionPolicy(
        context, keep, nowMillis, null
    )

    // Perf (v6.47.0): autoCleanAfterDownload lists the
    // download dir once and shares the snapshot with the
    // retention sweep instead of scanning + parsing every
    // file name twice. Packages the first sweep deleted
    // fail delete() here, so nothing double-counts.
    // A null [listed] lists here, after the days check,
    // exactly as the public entry always did.
    private fun applyRetentionPolicy(
        context: Context,
        keep: File?,
        nowMillis: Long,
        listed: List<CachedApk>?,
    ): StorageCleanResult {
        val days = SettingsStore.offlineRetentionDaysSettingsStoreEntry(context)
        if (days <= 0) return storageCleanResultEntry()
        val cutoff = nowMillis - days.toLongEntry() * 24 * 3600 * 1000
        val keepPath = keep?.canonicalPathEntry()
        var offlineFreed = 0L
        var offlineDeleted = 0
        var partialFreed = 0L
        var partialsDeleted = 0
        for (cached in listed ?: OfflinePackages.list(context)) {
            if (cached.modifiedMillis >= cutoff) continue
            if (keepPath != null &&
                cached.file.canonicalPathEntry() == keepPath
            ) {
                continue
            }
            if (!OfflinePackages.delete(context, cached)) continue
            if (cached.isPartial) {
                partialFreed += cached.sizeBytes
                partialsDeleted++
            } else {
                offlineFreed += cached.sizeBytes
                offlineDeleted++
            }
        }
        return storageCleanResultEntry(
            offlineBytesFreed = offlineFreed,
            offlinePackagesDeleted = offlineDeleted,
            partialBytesFreed = partialFreed,
            partialsDeleted = partialsDeleted
        )
    }

    /**
     * The download-finished auto-clean, run by Downloader when
     * [StoreSettings.autoCleanAfterDownload] is on: older cached
     * packages of the same app go, expired packages/partials go
     * by the retention policy, and the just-downloaded [keep]
     * package always stays for installing. Returns an empty
     * result (and deletes nothing) when the switch is off,
     * unless [force] is set for a manual "clean old packages".
     */
    fun autoCleanAfterDownload(
        context: Context,
        appId: String?,
        keep: File?,
        force: Boolean = false,
        nowMillis: Long = nowMillisEntry(),
    ): StorageCleanResult {
        if (!force && !SettingsStore.autoCleanAfterDownloadSettingsStoreEntry(context)) {
            return storageCleanResultEntry()
        }
        var result = storageCleanResultEntry()
        // Perf (v6.47.0): one listing, shared with the
        // retention sweep below (see the private
        // overload); null when this sweep does not run,
        // so retention lists after its own days check.
        var listed: List<CachedApk>? = null
        if (!appId.isNullOrBlankEntry()) {
            val keepPath = keep?.canonicalPathEntry()
            var freed = 0L
            var deleted = 0
            val packages = OfflinePackages.list(context)
            listed = packages
            for (cached in packages) {
                if (cached.isPartial) continue
                if (cached.appId != appId) continue
                if (keepPath != null &&
                    cached.file.canonicalPathEntry() == keepPath
                ) {
                    continue
                }
                if (OfflinePackages.delete(context, cached)) {
                    freed += cached.sizeBytes
                    deleted++
                }
            }
            result += storageCleanResultEntry(
                offlineBytesFreed = freed,
                offlinePackagesDeleted = deleted
            )
        }
        result += applyRetentionPolicy(
            context, keep, nowMillis, listed
        )
        if (!result.isEmpty) {
            AppLog.logAppLogEntry(
                context,
                "下载后自动清理：释放 ${formatSizeEntry(result.freedBytes)}"
            )
        }
        return result
    }

private fun fileBytesStorageManagerEntry(file: File): Long =
fileBytes(file)

private fun deleteFilesStorageManagerEntry(files: List<File>): Pair<Long, Int> =
deleteFiles(files)

private fun cleanOfflinePackagesStorageManagerEntry(
        context: Context,
        keep: File? = null,
    ): StorageCleanResult =
cleanOfflinePackages(context, keep)

private fun cleanOfflinePackagesStorageManagerEntry(
        context: Context,
        keep: File?,
        listed: List<CachedApk>,
    ): StorageCleanResult =
cleanOfflinePackages(context, keep, listed = listed)
}

/**
 * Legacy cache cleaner kept for existing callers; new UI should
 * use [StorageManager] for itemized numbers. Behavior is the
 * same files, now counted through the shared implementation.
 */
internal object StorageCleaner {
    // Perf (v6.76.0): same explicit-stack walk as
    // StorageManager (no walkTopDown sequence, symlinked
    // directories not entered).

    internal fun cacheBytes(context: Context): Long {
        // Perf (v6.48.0): no listOf + filter + sumOf
        // chains; each dir is walked once, directly.
        var total = 0L
        for (name in arrayOfDirect("downloads", "icons")) {
            val dir = fileEntry(context.cacheDir, name)
            walkFilesEntry(dir) { file ->
                total += file.lengthEntry()
            }
        }
        return total
    }

    fun clean(context: Context): Long {
        var freed = 0L
        for (name in arrayOfDirect("downloads", "icons")) {
            val dir = fileEntry(context.cacheDir, name)
            walkFilesEntry(dir) { file ->
                // Hardening (v6.48.0): only files that
                // actually deleted count as freed; a
                // failed delete used to inflate the
                // "cleaned" number the user was shown.
                val size = file.lengthEntry()
                if (file.deleteEntry()) freed += size
            }
        }
        return freed
    }

    internal fun cleanIcons(context: Context): Long =
        StorageManager.cleanIconsStorageManagerEntry(context).iconBytesFreed

    /**
     * Drop downloaded APKs past the retention policy (7 days by
     * default, matching the old hardcoded week; 0 = keep forever).
     */
    internal inline fun cleanOldDownloads(context: Context) {
        StorageManager.applyRetentionPolicyStorageManagerEntry(context)
    }
}

/**
 * True when [url] is an https URL whose authority is a
 * plain public host (v9.8.0). One guard for package
 * downloads (every redirect hop), image loads and icon
 * preload: the download-only check before it cut the
 * authority at the first '/', so 127.0.0.1?x, a trailing
 * dot, 127.1, a leading-zero (octal) octet, a fake
 * numeric TLD, junk ports and %-encoded or underscore
 * hosts all slipped past the private-host block, and
 * image/preload fetches had no host check at all. Every
 * catalog download/icon/screenshot host is a normal
 * domain (f-droid.org, github.com, ...), so real links
 * are untouched.
 */
internal inline fun isSafeHttpsAuthority(url: String): Boolean {
    if (url.lengthEntry() !in 9..8192) return false
    if (!url.startsWithEntry("https://", true)) return false
    for (ch in url) {
        if (ch.isWhitespaceEntry() || ch.isISOControlEntry() ||
            ch == '\\'
        ) {
            return false
        }
    }
    var authorityEnd = url.lengthEntry()
    for (i in 8 until url.lengthEntry()) {
        val ch = url[i]
        if (ch == '/' || ch == '?' || ch == '#') {
            authorityEnd = i
            break
        }
    }
    if (authorityEnd <= 8) return false
    val authority = url.substringEntry(8, authorityEnd)
    var hostEnd = authority.lengthEntry()
    var seenColon = false
    for (i in authority.indicesEntry()) {
        if (authority[i] == ':') {
            if (seenColon) return false
            seenColon = true
            hostEnd = i
            if (i + 1 >= authority.lengthEntry()) return false
            var port = 0
            for (j in i + 1 until authority.lengthEntry()) {
                val d = authority[j]
                if (d !in '0'..'9') return false
                port = port * 10 + (d - '0')
                if (port > 65535) return false
            }
            if (port == 0) return false
        }
    }
    val host = authority.substringEntry(0, hostEnd)
        .lowercaseEntry()
    if (host.lengthEntry() !in 4..253 || '.' !in host) return false
    if (host.startsWithEntry('.') ||
        host.endsWithEntry('.') ||
        host.containsEntry("..") ||
        host.endsWithEntry(".local") ||
        host.endsWithEntry(".internal") ||
        host.endsWithEntry(".home.arpa")
    ) {
        return false
    }
    var labels = 0
    var allNumeric = true
    var lastNumeric = false
    var octet1 = -1
    var octet2 = -1
    var numericOver255 = false
    var numericLeadingZero = false
    var labelStart = 0
    var i = 0
    while (i <= host.lengthEntry()) {
        if (i == host.lengthEntry() || host[i] == '.') {
            val labelLen = i - labelStart
            if (labelLen !in 1..63) return false
            if (host[labelStart] == '-' ||
                host[i - 1] == '-'
            ) {
                return false
            }
            var numeric = true
            var value = 0
            for (j in labelStart until i) {
                val ch = host[j]
                if (ch in '0'..'9') {
                    if (value < 10000) {
                        value = value * 10 + (ch - '0')
                    }
                } else if (ch in 'a'..'z' || ch == '-') {
                    numeric = false
                } else {
                    // '@', '%', '_', '[', ']' and friends
                    // disguise the real host; never fetch.
                    return false
                }
            }
            // A leading-zero numeric label is read as
            // octal by some resolvers (0177 = 127);
            // only matters for numeric-IP-shaped hosts,
            // a plain numeric subdomain stays legal.
            if (numeric && labelLen > 1 &&
                host[labelStart] == '0'
            ) {
                numericLeadingZero = true
            }
            if (!numeric) {
                allNumeric = false
            } else {
                if (value > 255) numericOver255 = true
                if (labels == 0) {
                    octet1 = value
                } else if (labels == 1) {
                    octet2 = value
                }
            }
            lastNumeric = numeric
            labels++
            labelStart = i + 1
        }
        i++
    }
    // example.123 / 0x7f.0.0.1 style fake hosts.
    if (lastNumeric && !allNumeric) return false
    if (allNumeric) {
        // 127.1 and friends are still loopback to
        // inet_aton-style resolvers; only a plain
        // four-octet public IPv4 may pass.
        if (labels != 4 || numericOver255 ||
            numericLeadingZero
        ) {
            return false
        }
        if (octet1 == 0 || octet1 == 10 ||
            octet1 == 127 ||
            (octet1 == 172 && octet2 in 16..31) ||
            (octet1 == 192 && octet2 == 168) ||
            (octet1 == 192 && octet2 == 0) ||
            (octet1 == 169 && octet2 == 254) ||
            (octet1 == 100 && octet2 in 64..127) ||
            (octet1 == 198 && octet2 in 18..19) ||
            octet1 >= 224
        ) {
            return false
        }
    }
    return true
}

object Downloader {

    // Retry policy comes from settings (StoreSettings
    // .downloadRetryCount / .downloadRetryBackoffSeconds), read
    // live at each retry decision so changing it in settings
    // applies to downloads already in flight. Defaults (2 retries,
    // 1s base) reproduce the old fixed 3-try behaviour.

    private val cancelledIds =
        Collections.synchronizedSet(mutableSetOfEntry<String>())

    // Downloads currently transferring; the speed cap is shared
    // across all of them, so chunk sizing divides by this.
    private val activeDownloads =
        AtomicInteger(0)

    // Global pacing gate for the speed cap: each written chunk
    // reserves the next time slot under the lock, then sleeps
    // outside it until its slot. Slots are nanoTime-based millis,
    // so wall-clock jumps cannot burst or stall transfers. A stale
    // slot (cap was off, pause, slow network) simply starts now —
    // credit never accumulates beyond the chunk in hand.
    private val paceLock = Any()
    private var nextPaceSlotMs = 0L

    /**
     * Block until [chunkBytes] fit under [limitBytesPerSecond]
     * (shared across downloads). No-op when unlimited. Sleeps in
     * short slices so cancel stays responsive even at tiny caps.
     */
    private fun pace(
        chunkBytes: Int,
        limitBytesPerSecond: Long,
        isCancelled: () -> Boolean,
    ) {
        if (limitBytesPerSecond <= 0 || chunkBytes <= 0) return
        val slotMs = chunkBytes * 1000L / limitBytesPerSecond
        val waitMs = synchronizedEntry(paceLock) {
            val now = nanoTimeEntry() / 1_000_000L
            val start = maxEntry(now, nextPaceSlotMs)
            nextPaceSlotMs = start + slotMs
            start - now
        }
        var remaining = waitMs
        while (remaining > 0) {
            if (isCancelled()) {
                throw CancellationException("cancelled")
            }
            try {
                Thread.sleep(minEntry(remaining, 100L))
            } catch (_: InterruptedException) {
                currentThreadEntry().interrupt()
                throw CancellationException("cancelled")
            }
            remaining -= 100L
        }
    }

    // Global pause gate: while true, every in-flight transfer blocks
    // in its progress callback (connection held, .part kept) and new
    // attempts wait before opening a connection. In-memory only —
    // a process restart resumes normally, nothing stays stuck paused.
    private val pausedAllState = MutableStateFlow(false)

    /** Observe for pause/resume button state; see [pauseAll]. */
    internal val pausedAll: StateFlow<Boolean> = pausedAllState.asStateFlow()

    internal val isPausedAll get() = pausedAllState.value

    /** Pause every current and newly started download. */
    internal fun pauseAll() {
        pausedAllState.value = true
    }

    /** Release the gate; paused transfers continue where they stopped. */
    internal fun resumeAll() {
        pausedAllState.value = false
    }

    // queue-pause-one (v10.461.0): ids
    // paused on their own, beside the
    // global gate. In-memory only, like
    // pause-all: a process restart
    // resumes normally, nothing stays
    // stuck paused. Cancelling clears
    // the mark (see cancel), so a fresh
    // download never starts paused.
    private val pausedIdsState =
        MutableStateFlow<Set<String>>(emptySet())

    /** Observe for per-row pause button state. */
    internal val pausedIds: StateFlow<Set<String>> =
        pausedIdsState.asStateFlow()

    internal fun isPausedOne(appId: String): Boolean =
        appId in pausedIdsState.value

    /** Pause just this download in place. */
    internal fun pauseOne(appId: String) {
        pausedIdsState.value = pausedIdsState.value + appId
    }

    /** Release just this download's gate. */
    internal fun resumeOne(appId: String) {
        pausedIdsState.value = pausedIdsState.value - appId
    }

    private fun isPausedFor(appId: String): Boolean =
        isPausedAll || isPausedOne(appId)

    /**
     * Blocking gate for the (non-suspend) progress callback: waits
     * while paused, calling [onPaused] once per pause episode so the
     * UI can say so. Returns milliseconds spent paused, for honest
     * speed math. Cancel while paused aborts like any other cancel.
     */
    private fun awaitResumeBlocking(
        appId: String,
        onPaused: () -> Unit,
    ): Long {
        if (!isPausedFor(appId)) return 0L
        // Monotonic (v10.31.0): paused time
        // feeds the speed math; the wall clock
        // could make it negative or huge when
        // the system time moves mid-pause.
        val since = nanoTimeEntry()
        onPaused()
        while (isPausedFor(appId)) {
            if (isCancelled(appId)) {
                throw CancellationException("cancelled")
            }
            try {
                Thread.sleep(200L)
            } catch (_: InterruptedException) {
                currentThreadEntry().interrupt()
                throw CancellationException("cancelled")
            }
        }
        if (isCancelled(appId)) {
            throw CancellationException("cancelled")
        }
        return (nanoTimeEntry() - since) / 1_000_000L
    }

    private inline fun percentOf(done: Long, total: Long): Int =
        if (total > 0) (done * 100 / total).toIntEntry().coerceInEntry(0, 100) else 0

    /** Transient trouble worth an auto-retry: IO errors, 408/429, 5xx. */
    private inline fun isTransient(e: Exception): Boolean = when (e) {
        is HttpStatusException ->
            e.code == 408 || e.code == 429 || e.code in 500..599
        is IOException -> true
        else -> false
    }

    fun cancel(appId: String) {
        cancelledIds.addDirect(appId)
        // queue-pause-one (v10.461.0):
        // a cancelled download drops its
        // single-pause mark with it.
        resumeOne(appId)
    }
    private fun isCancelled(appId: String): Boolean = appId in cancelledIds

    private inline fun downloadDir(context: Context): File =
        fileEntry(context.cacheDir, "downloads")
            .applyEntry { if (!exists()) mkdirs() }

    private fun targetFile(context: Context, app: CatalogApp): File {
        // Sanitize id/version (v2.7.1): a tag like
        // "release/1.0" or "../" must never escape the
        // downloads dir or break FileProvider.
        fun clean(s: String) = s.replaceFileUnsafeDirect('_')
            .takeEntry(80).ifBlankDirect { "app" }
        return fileEntry(
            downloadDir(context),
            "${clean(app.id)}-${clean(app.version)}.apk"
        )
    }

    /**
     * Download the APK inside the store, then verify before install:
     * package name must match the catalog, and when the catalog carries
     * a sha256 digest the file hash must match it. Any mismatch blocks
     * the install with a plain-language reason.
     */
    internal suspend fun downloadAndVerify(
        context: Context,
        app: CatalogApp,
        onState: (DownloadState) -> Unit,
    ): DownloadState {
        val settings = SettingsStore.loadSettingsStoreEntry(context)
        // download-progress-notification
        // (v10.531.0): every state this
        // download emits also drives its
        // progress notification; the UI
        // callback itself is unchanged.
        fun emit(state: DownloadState) {
            onState(state)
            notifyProgressState(context, app, state)
        }
        if (settings.offlineMode) {
            return failDownloaderEntry(
                context, app,
                "离线模式已开启，不能下载。关掉离线模式后再下，" +
                    "已下载的安装包在离线包里还能装。",
                ::emit
            )
        }
        // Perf (v10.10.0): one network snapshot for
        // both gates; same failures, same order.
        val (onlineNow, wifiNow) =
            NetworkCheck.snapshotNetworkCheckEntry(context)
        if (!onlineNow) {
            return failDownloaderEntry(context, app, "现在没网，连上网再下载。", ::emit)
        }
        if (settings.wifiOnly && !wifiNow) {
            return failDownloaderEntry(
                context, app,
                "你开了「仅 Wi-Fi 下载」，现在不是 Wi-Fi。连上 Wi-Fi，或去设置里关掉这个开关。",
                ::emit
            )
        }
        val target = targetFile(context, app)
        val part = fileEntry(target.parentFileEntry(), target.name + ".part")
        // Disk-space pre-check (v2.3.0): fail plainly up front
        // instead of dying mid-download with a cryptic IO error.
        // Kept .part bytes already occupy space, so only the
        // remainder plus a safety margin must be free.
        if (app.apkSize > 0) {
            val keptBytes = part.lengthEntry()
            val needed = (app.apkSize - keptBytes)
                .coerceAtLeastEntry(0L) + 8L * 1024 * 1024
            val usable = try {
                StatFs(
                    target.parentFileEntry()?.absolutePathEntry()
                        ?: context.cacheDir.absolutePathEntry(),
                ).availableBytes
            } catch (_: Exception) {
                SharedLongMaxValue
            }
            if (usable < needed) {
                return failDownloaderEntry(
                    context, app,
                    "手机剩余空间不够：这个安装包还要约 " +
                        formatSizeEntry(needed) + "，现在只剩约 " +
                        formatSizeEntry(usable) +
                        "。清一点空间再下载，已下载的部分" +
                        "会保留续传。",
                    ::emit
                )
            }
        }
        // Real payload bytes fetched over the network across all
        // tries of this session, for traffic statistics. Resumed
        // bytes kept from an earlier session are not counted again:
        // each try only adds its own sessionBytes delta.
        var transferredBytes = 0L
        activeDownloads.incrementAndGet()
        try {
            cancelledIds.removeEntry(app.id)
            // Transient network trouble retries per the user's retry
            // policy. The .part file survives between tries (and
            // after a final failure), so each retry resumes with a
            // Range request instead of starting over. Only an
            // explicit cancel deletes it.
            fun maxAttempts(): Int =
                1 + SettingsStore.downloadRetryCountSettingsStoreEntry(context)
            var attempt = 1
            while (true) {
                // Paused before this attempt even starts (pause-all,
                // then a new download): wait here instead of opening
                // a connection just to block inside it.
                if (isPausedFor(app.id)) {
                    val keptPaused = part.lengthEntry()
                    emit(
                        downloadDownloadingEntry(
                            percentOfDownloaderEntry(keptPaused, app.apkSize), keptPaused,
                            app.apkSize,
                            bytesPerSecond = 0L,
                            attempt = attempt,
                            note = if (isPausedAll) {
                                "已全部暂停，点继续恢复下载"
                            } else {
                                "已暂停这个下载，点继续恢复"
                            },
                        )
                    )
                    while (isPausedFor(app.id)) {
                        if (isCancelled(app.id)) {
                            throw CancellationException(
                                "cancelled"
                            )
                        }
                        delayEntry(200L)
                    }
                }
                // Re-check the network rules before every try, not
                // just the first: Wi-Fi can drop to mobile data
                // during a retry wait or a long pause, and
                // "仅 Wi-Fi 下载" must still mean it then. The
                // .part file is kept, so reconnecting and tapping
                // retry resumes instead of starting over.
                if (SettingsStore.offlineModeEnabledSettingsStoreEntry(context)) {
                    throw illegalStateEntry(
                        "离线模式已开启，不能下载。关掉离线模式后再下，" +
                            "已下载的安装包在离线包里还能装。"
                    )
                }
                if (SettingsStore.wifiOnlyEnabledSettingsStoreEntry(context) &&
                    !NetworkCheck.isWifiNetworkCheckEntry(context)
                ) {
                    throw illegalStateEntry(
                        "你开了「仅 Wi-Fi 下载」，现在不是 Wi-Fi。" +
                            "连上 Wi-Fi，或去设置里关掉这个开关。"
                    )
                }
                val kept = part.lengthEntry()
                emit(
                    downloadDownloadingEntry(
                        percentOfDownloaderEntry(kept, app.apkSize), kept, app.apkSize,
                        bytesPerSecond = 0L,
                        attempt = attempt,
                        note = if (attempt > 1) {
                            "正在重试（第 $attempt/${maxAttempts()} 次）…"
                        } else {
                            null
                        },
                    )
                )
                // Monotonic (v10.31.0): speed
                // elapsed below; wall-clock jumps
                // mid-download faked the speed.
                val startedAt = nanoTimeEntry()
                var pausedMillis = 0L
                var attemptSeenBytes = 0L
                // Perf (v10.45.0): progress used to
                // build a state object (and compute
                // the speed) for every 64KB chunk,
                // and the UI then built a string key
                // just to drop most of them. Coalesce
                // here instead: same percent, under
                // 250ms since the last emit, not
                // finished and not just resumed from
                // pause -> no state, no speed math.
                // Percent changes, the final chunk,
                // resume, retry/pause notes and every
                // terminal state still emit at once;
                // cancel/pause checks and traffic
                // accounting above stay per chunk.
                var lastEmitPercent = -1
                var lastEmitAtMs = 0L
                var lastEmitPausedMillis = -1L
                try {
                    downloadTo(
                        app.downloadUrl, target, app.apkSize,
                        // Read live per chunk: changing the cap in
                        // settings applies to in-flight downloads too.
                        speedLimitBytesPerSecond = {
                            SettingsStore.downloadSpeedLimitKbpsSettingsStoreEntry(context) *
                                1024L
                        },
                        isCancelled = { isCancelled(app.id) },
                    ) { done, total, sessionBytes ->
                        if (sessionBytes > attemptSeenBytes) {
                            transferredBytes +=
                                sessionBytes - attemptSeenBytes
                            attemptSeenBytes = sessionBytes
                        }
                        if (isCancelled(app.id)) {
                            throw CancellationException(
                                "cancelled"
                            )
                        }
                        // Global pause gate, checked on every chunk:
                        // blocks this transfer thread until resumeAll
                        // (or cancel). Paused time is excluded below
                        // so the speed never craters after a resume.
                        pausedMillis += awaitResumeBlocking(app.id) {
                            emit(
                                downloadDownloadingEntry(
                                    percentOfDownloaderEntry(done, total), done, total,
                                    bytesPerSecond = 0L,
                                    attempt = attempt,
                                    note = if (isPausedAll) {
                                "已全部暂停，点继续恢复下载"
                            } else {
                                "已暂停这个下载，点继续恢复"
                            },
                                )
                            )
                        }
                        val percent = percentOfDownloaderEntry(done, total)
                        val nowMs =
                            nanoTimeEntry() / 1_000_000L
                        val finished =
                            total > 0 && done >= total
                        if (finished ||
                            percent != lastEmitPercent ||
                            pausedMillis !=
                            lastEmitPausedMillis ||
                            nowMs - lastEmitAtMs >= 250L
                        ) {
                            lastEmitPercent = percent
                            lastEmitAtMs = nowMs
                            lastEmitPausedMillis =
                                pausedMillis
                            val elapsed =
                                ((nanoTimeEntry() -
                                    startedAt) / 1_000_000L -
                                    pausedMillis)
                                    .coerceAtLeastEntry(1L)
                            // Speed counts only bytes
                            // fetched in this try, so
                            // resumed bytes never fake a
                            // huge instant speed.
                            val speed =
                                sessionBytes * 1000L / elapsed
                            emit(
                                downloadDownloadingEntry(
                                    percent, done, total,
                                    speed,
                                    attempt,
                                )
                            )
                        }
                    }
                    break
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // Retry count 0 in settings means this throw is
                    // immediate: no automatic retry at all, the
                    // .part file waits for a manual retry.
                    if (attempt >= maxAttempts() || !isTransient(e)) {
                        throw e
                    }
                    AppLog.logAppLogEntry(
                        context,
                        "下载第 $attempt 次失败，准备重试 ${app.name}：${e.messageEntry()}"
                    )
                    val keptNow = part.lengthEntry()
                    emit(
                        downloadDownloadingEntry(
                            percentOfDownloaderEntry(keptNow, app.apkSize), keptNow,
                            app.apkSize,
                            bytesPerSecond = 0L,
                            attempt = attempt + 1,
                            note = "网络中断，正在重试" +
                                "（第 ${attempt + 1}/${maxAttempts()} 次）…",
                        )
                    )
                    delayEntry(
                        downloadRetryBackoffMillis(
                            SettingsStore
                                .downloadRetryBackoffSeconds(context),
                            retryIndex = attempt,
                        )
                    )
                    if (isCancelled(app.id)) {
                        throw CancellationException(
                            "cancelled"
                        )
                    }
                    attempt++
                }
            }
            if (isCancelled(app.id)) {
                throw CancellationException("cancelled")
            }
            emit(SharedDownloadVerifying)
            val problem = verify(context, app, target)
            if (problem != null) {
                target.deleteEntry()
                return failDownloaderEntry(
                    context, app, problem, ::emit,
                    transferredBytes = transferredBytes
                )
            }
            AppLog.logAppLogEntry(context, "下载并校验通过：${app.name} ${app.version}")
            // Auto-clean switch: older packages of this app and
            // expired offline packages go now; the verified file
            // itself is kept for installing. No-op when off.
            StorageManager.autoCleanAfterDownloadStorageManagerEntry(
                context, appId = app.id, keep = target
            )
            DownloadRecords.addDownloadRecordsEntry(
                context,
                downloadRecordEntry(
                    app.id, app.name, app.version,
                    nowMillisEntry(), true, "已校验，待安装",
                )
            )
            DownloadTrafficStore.recordDownloadTrafficStoreEntry(
                context, app, transferredBytes, ok = true
            )
            if (settings.notifyDone) notifyDone(context, app, target)
            val ready = downloadReadyEntry(target)
            emit(ready)
            return ready
        } catch (e: CancellationException) {
            // Explicit cancel: the partial file goes away with it.
            part.deleteEntry()
            target.deleteEntry()
            AppLog.logAppLogEntry(context, "已取消下载：${app.name}")
            DownloadRecords.addDownloadRecordsEntry(
                context,
                downloadRecordEntry(
                    app.id, app.name, app.version,
                    nowMillisEntry(), false, "你取消了下载",
                )
            )
            DownloadTrafficStore.recordDownloadTrafficStoreEntry(
                context, app, transferredBytes, ok = false
            )
            emit(SharedDownloadIdle)
            return SharedDownloadIdle
        } catch (e: Exception) {
            // Network failure keeps the .part file on purpose: the next
            // manual retry resumes from it instead of starting over.
            AppLog.logAppLogEntry(context, "下载失败 ${app.name}：${e.messageEntry()}")
            val kept = part.lengthEntry()
            val reason = if (kept > 0) {
                "下载失败：${e.messageEntry() ?: "网络出错"}。" +
                    "已保留下载进度，检查网络后点重试可接着下。"
            } else {
                "下载失败：${e.messageEntry() ?: "网络出错"}。检查网络后点重试。"
            }
            return failDownloaderEntry(
                context, app, reason, ::emit,
                transferredBytes = transferredBytes
            )
        } finally {
            activeDownloads.decrementAndGet()
        }
    }

    private fun fail(
        context: Context,
        app: CatalogApp,
        reason: String,
        onState: (DownloadState) -> Unit,
        transferredBytes: Long = 0L,
    ): DownloadState {
        // Bytes that really crossed the network before failing;
        // zero for blocks that never connected (offline, Wi-Fi only).
        DownloadTrafficStore.recordDownloadTrafficStoreEntry(
            context, app, transferredBytes, ok = false
        )
        DownloadRecords.addDownloadRecordsEntry(
            context,
            downloadRecordEntry(
                app.id, app.name, app.version,
                nowMillisEntry(), false, reason,
            )
        )
        val state = downloadFailedEntry(reason)
        onState(state)
        return state
    }

    /** HTTP failure carrying its status code for the retry decision. */
    private class HttpStatusException(val code: Int) :
        IOException("服务器返回 $code")

    /** Start byte of a Content-Range header, or null when absent/odd. */
    private inline fun contentRangeStart(header: String?): Long? {
        if (header.isNullOrBlankEntry()) return null
        val range = header.trimEntry().removePrefixEntry("bytes").trimEntry()
            .substringBeforeEntry('/')
        return range.substringBeforeEntry('-').trimEntry().toLongOrNullEntry()
    }

    /** Total size of a Content-Range header; null for a star total. */
    private inline fun contentRangeTotal(header: String?): Long? {
        if (header.isNullOrBlankEntry()) return null
        return header.substringAfterEntry('/', "").trimEntry().toLongOrNullEntry()
    }

    /**
     * Fetch [url] into [target] through a .part sibling file.
     *
     * Resume contract: a leftover .part is kept and the next request
     * carries a Range header. A 206 whose Content-Range starts exactly
     * at the kept size appends; a 200 (server ignored Range), a 416
     * (range not satisfiable), or a mismatched 206 restarts cleanly
     * from byte zero within this same call. Redirects re-send the
     * Range header. [progress] receives done bytes including the
     * resumed prefix, the best-known total, and bytes fetched in this
     * call only (for an honest speed). IO failures leave the .part
     * file in place for the caller's retry; nothing here deletes it
     * except the clean-restart cases above.
     */
    private fun downloadTo(
        url: String,
        target: File,
        expectedTotal: Long,
        // Live speed cap in bytes/s (0 = unlimited), re-read per
        // chunk; pacing is global across downloads, see [pace].
        // New parameters sit before the trailing lambda on purpose.
        speedLimitBytesPerSecond: () -> Long = { 0L },
        isCancelled: () -> Boolean = { false },
        progress: (Long, Long, Long) -> Unit,
    ) {
        val tmp = fileEntry(target.parentFileEntry(), target.name + ".part")
        var current = url
        // Perf (v10.41.0): parsed URL carried
        // across hops/restarts; the guards still
        // judge the same current string per hop.
        var parsed: URL? = null
        var redirects = 0
        var restartClean = false
        while (true) {
            // Perf (v6.77.0): length() alone is 0 for a
            // missing .part; no separate exists() stat.
            val existing = if (restartClean) 0L else tmp.lengthEntry()
            if (expectedTotal > 0 && existing > expectedTotal) {
                // Kept bytes cannot belong to this APK; start over.
                tmp.deleteEntry()
                restartClean = true
                continue
            }
            // Fail-safe (v9.0.0): only https ever
            // downloads a package, checked on every
            // hop, so an http catalog link or an
            // https redirect downgrading to http is
            // blocked plainly instead of failing as
            // a cryptic cleartext error (or worse,
            // fetching a package over plain http).
            // A userinfo '@' disguising the real host
            // is blocked too. Every download URL in
            // the catalog is https, so normal
            // downloads are untouched. IllegalState
            // is not transient: no pointless retries.
            if (!current.startsWithEntry(
                    "https://", true
                )
            ) {
                throw illegalStateEntry(
                    "下载地址不是 https 安全链接，" +
                        "已拦下不下。去详情页的官方页面" +
                        "手动下载，或等目录更新链接。"
                )
            }
            // Host guard (v9.6.0, bypasses closed
            // v9.8.0): authority cut at /?#, numeric
            // IP forms, fake TLDs, junk ports and
            // disguised hosts are all checked by the
            // shared guard, on every hop like the
            // https test above.
            if (!isSafeHttpsAuthorityEntry(current)) {
                throw illegalStateEntry(
                    "下载地址的主机不是官方来源，" +
                        "已拦下不下。去详情页的官方页面" +
                        "手动下载。"
                )
            }
            // Parsed only after the guards above
            // pass, so a malformed link still gets
            // the plain guard verdict, not a parse
            // error (v10.41.0).
            if (parsed == null) parsed = urlEntry(current)
            val conn = (parsed!!.openConnectionEntry() as HttpURLConnection).applyEntry {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", USER_AGENT)
                if (existing > 0) {
                    setRequestProperty("Range", "bytes=$existing-")
                }
            }
            try {
                val code = conn.responseCodeEntry()
                if (code in 300..399) {
                    val location = conn
                        .getHeaderFieldEntry("Location")
                        ?.trimEntry()
                        ?.takeIfEntry {
                            it.isNotEmptyEntry()
                        }
                        ?: throw illegalStateEntry(
                            "下载地址跳转失败"
                        )
                    if (++redirects > 8) {
                        throw illegalStateEntry("下载地址跳转太多")
                    }
                    parsed = urlEntry(parsed, location)
                    current = parsed!!.toStringEntry()
                    continue
                }
                if (code == 416 && existing > 0) {
                    // Server cannot serve from our offset: clean restart.
                    tmp.deleteEntry()
                    restartClean = true
                    continue
                }
                if (code !in 200..299) throw HttpStatusException(code)
                // A web page is not a package (v2.3.0): some
                // official links rot into an HTML notice page.
                // Say so plainly and do not retry (not transient).
                // Perf (v10.41.0): ignore-case prefix
                // test on the raw header instead of
                // a lowercase copy of it.
                val contentType = conn.contentType
                    .orEmptyEntry()
                if (contentType.startsWithEntry(
                        "text/html", true
                    )
                ) {
                    throw illegalStateEntry(
                        "官方下载地址返回的是网页而不是安装包，" +
                            "链接可能已失效。稍后再试，或去" +
                            "详情页的官方页面手动下载。"
                    )
                }
                val rangeHeader = conn.getHeaderFieldEntry("Content-Range")
                if (code == 206) {
                    val start = contentRangeStart(rangeHeader)
                    // Fail-safe (v9.3.0): a 206 with no
                    // readable Content-Range start used
                    // to append blindly, splicing bytes
                    // at an unknown offset into a corrupt
                    // package that then resume-looped.
                    // Restart clean instead.
                    if (existing > 0 && start == null) {
                        if (restartClean) {
                            throw ioExceptionEntry(
                                "服务器续传响应异常"
                            )
                        }
                        tmp.deleteEntry()
                        restartClean = true
                        continue
                    }
                    if (start != null && start != existing) {
                        if (restartClean) {
                            throw ioExceptionEntry("服务器续传响应异常")
                        }
                        tmp.deleteEntry()
                        restartClean = true
                        continue
                    }
                }
                // Append only on a true 206 resume; a 200 means the
                // server ignored Range, so truncate and write from zero.
                val append = code == 206 && existing > 0
                val base = if (append) existing else 0L
                val length = conn.contentLengthLong
                val total = when {
                    code == 206 -> contentRangeTotal(rangeHeader)
                        ?: if (length >= 0) base + length else expectedTotal
                    length >= 0 -> length
                    else -> expectedTotal
                }
                var done = base
                var sessionBytes = 0L
                progress(done, total, sessionBytes)
                conn.inputStreamEntry().use { input ->
                    FileOutputStream(tmp, append).use { output ->
                        val buffer = ioBufferEntry()
                        // Perf (v10.2.0): the live cap was
                        // re-read from settings on every
                        // 64KB chunk. Reuse it for 250ms;
                        // a settings change still reaches
                        // in-flight downloads within a
                        // quarter second, pacing math and
                        // chunk sizes are unchanged.
                        var cachedLimit = speedLimitBytesPerSecond()
                        var cachedLimitAt =
                            nanoTimeEntry()
                        while (true) {
                            val limitNow =
                                nanoTimeEntry()
                            if (limitNow - cachedLimitAt >=
                                250_000_000L
                            ) {
                                cachedLimit =
                                    speedLimitBytesPerSecond()
                                cachedLimitAt = limitNow
                            }
                            val limit = cachedLimit
                            // Under a cap, read in smaller bites
                            // (~2 per second per download) so pacing
                            // is smooth instead of 64 KB bursts.
                            val want = if (limit > 0) {
                                (limit / (2L * maxEntry(
                                    1, activeDownloads.get(),
                                ))).coerceInEntry(4096L, buffer.sizeEntry().toLongEntry())
                                    .toIntEntry()
                            } else {
                                buffer.sizeEntry()
                            }
                            val read = input.read(buffer, 0, want)
                            if (read < 0) break
                            // Judge the caps before the
                            // disk write (v10.38.0): the
                            // over-cap chunk used to land
                            // in the .part first and only
                            // then get deleted with it.
                            // Same verdicts and wording
                            // below, one chunk less I/O.
                            val nextDone = done + read
                            if (nextDone >
                                8L * 1024 * 1024 * 1024
                            ) {
                                tmp.deleteEntry()
                                throw illegalStateEntry(
                                    "服务器发来的数据大得" +
                                        "不像安装包，已拦下" +
                                        "不下。稍后再试，或去" +
                                        "详情页的官方页面手动" +
                                        "下载。"
                                )
                            }
                            if (expectedTotal > 0 &&
                                nextDone > expectedTotal
                            ) {
                                tmp.deleteEntry()
                                throw illegalStateEntry(
                                    "服务器发来的数据比目录里" +
                                        "的安装包还大，已拦下" +
                                        "不下。稍后再试，或去" +
                                        "详情页的官方页面手动" +
                                        "下载。"
                                )
                            }
                            output.writeEntry(buffer, 0, read)
                            done = nextDone
                            sessionBytes += read
                            // Early abort (v9.3.0, judged
                            // before the write since
                            // v10.38.0): bytes beyond the
                            // catalog size can never be
                            // this package; the absolute
                            // 8GB cap (v9.6.0) covers the
                            // no-catalog-size entries.
                            progress(done, total, sessionBytes)
                            // After progress, so time spent paused
                            // inside it earns no pacing credit. The
                            // final chunk needs no pacing at all.
                            if (total <= 0 || done < total) {
                                pace(read, limit, isCancelled)
                            }
                        }
                    }
                }
                if (total > 0 && done < total) {
                    // Short read: keep the .part, caller retries/resumes.
                    throw ioExceptionEntry("下载中断，只收到 $done/$total 字节")
                }
                if (total > 0 && done > total) {
                    throw ioExceptionEntry("下载数据对不上，多收了字节")
                }
                target.deleteEntry()
                if (!tmp.renameToEntry(target)) {
                    tmp.copyToEntry(target, overwrite = true)
                    tmp.deleteEntry()
                }
                return
            } finally {
                conn.disconnectEntry()
            }
        }
    }

    /** Returns a plain-language problem, or null when the APK checks out. */
    fun verify(context: Context, app: CatalogApp, file: File): String? {
        if (file.lengthEntry() == 0L) return "这个文件是空的，先别装。"
        val pm = context.packageManager
        val flags = if (SharedSdkInt >= SharedVersionCodeP) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }
        val archive = pm.getPackageArchiveInfo(file.absolutePathEntry(), flags)
            ?: return "这个文件不是能安装的 APK，先别装。"
        if (archive.packageName != app.packageName) {
            return "包名对不上：目录里是 ${app.packageName}，下载下来的是 " +
                "${archive.packageName}。先别装，可能是来源换了包。"
        }
        // Digest fail-safe (v8.8.0): every spelling of
        // a sha256 digest is checked (sha256:/sha-256:/
        // sha_256:, any case, or bare 64-hex); a digest
        // that is present but unreadable, or names an
        // algorithm we cannot check, blocks the install
        // instead of being silently skipped like the
        // old exact-lowercase-prefix test did.
        val expected = app.digest?.trimEntry()
            ?.lowercaseEntry().orEmptyEntry()
        if (expected.isNotBlankEntry()) {
            var hex = expected
            for (prefix in arrayOfDirect(
                "sha256:", "sha-256:", "sha_256:",
            )) {
                if (hex.startsWithEntry(prefix)) {
                    hex = hex.removePrefixEntry(prefix)
                        .trimEntry()
                    break
                }
            }
            var hexOk = hex.lengthEntry() == 64
            if (hexOk) {
                for (ch in hex) {
                    if (ch !in '0'..'9' && ch !in 'a'..'f') {
                        hexOk = false
                        break
                    }
                }
            }
            if (!hexOk) {
                return "目录给的校验值格式看不懂，没法确认" +
                    "这个包没被换过。先别装。"
            }
            val actual = sha256(file)
            if (!actual.equalsIgnoreCaseEntry(
                    hex, ignoreCase = true
                )
            ) {
                return "文件校验值对不上，包可能损坏或被换过。先别装，删掉重新下载一份。"
            }
        }
        // If this app is already installed, the new APK must carry the
        // same signing certificate or Android will refuse the overwrite;
        // say so plainly instead of letting the system fail silently.
        val installed = InstalledApps.infoInstalledAppsEntry(context, app.packageName)
        // Downgrade (v9.3.0): Android refuses to
        // install an older versionCode over a newer
        // one and fails silently in the installer;
        // say so plainly here. Same version (a
        // reinstall) is untouched.
        val archiveCode =
            if (SharedSdkInt >=
                SharedVersionCodeP
            ) {
                archive.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                archive.versionCode.toLongEntry()
            }
        if (installed != null &&
            archiveCode < installed.versionCode
        ) {
            return "这个包比你手机里已装的版本还旧，" +
                "系统不让降级覆盖安装。" +
                "真要装旧版得先卸载现在的版本" +
                "（数据会清掉）。"
        }
        val newCert = InstalledApps.signingCertSha256InstalledAppsEntry(archive)
        if (installed?.certSha256 != null && newCert != null &&
            installed.certSha256 != newCert
        ) {
            return "签名和你手机里已装的版本不一样，没法直接覆盖安装。" +
                "想换这个来源的版本，需要先卸载旧的再装（数据会清掉）。"
        }
        return null
    }

    // Perf (v6.78.0): one SHA-256 per thread, reused by
    // file hashing and icon cache naming (digest()
    // resets it); hashes unchanged.
    private val SHA256 = threadLocalEntry {
        messageDigestEntry("SHA-256")
    }

    fun sha256(file: File): String {
        val digest = SHA256.get()
        // Buffered (v10.38.0): hashing a several
        // hundred MB package read the raw stream;
        // same bytes, same hash.
        file.inputStream().bufferedEntry(64 * 1024).use { input ->
            val buffer = ioBufferEntry()
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digestEntry().hexStringEntry()
    }

    internal fun installIntent(context: Context, file: File): Intent {
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        return intentEntry(SharedIntentActionView).applyEntry {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(SharedIntentFlagGrantRead)
            addFlags(SharedIntentFlagNewTask)
        }
    }

    internal fun canInstall(context: Context): Boolean =
        if (SharedSdkInt >= SharedVersionCodeO) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    // Perf (v10.26.0): same app-scoped service
    // object every download; remembered once.
    // The channel is still created per post.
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

    // download-progress-notification
    // (v10.531.0): an ongoing low-importance
    // notification per in-flight in-store
    // download, with pause/resume and cancel
    // actions, so leaving the store does not
    // hide progress. Gated by the same
    // notifyDone switch as the completion
    // notice, read live on every state: turning
    // it off mid-download clears the notice,
    // turning it on brings it back next emit.
    // Queued and pre-transfer failures never
    // post one; external entries never reach
    // this code because they never download
    // in-store.
    internal const val ACTION_DOWNLOAD_PAUSE =
        "com.tuxunopen.android.DOWNLOAD_PAUSE"
    internal const val ACTION_DOWNLOAD_RESUME =
        "com.tuxunopen.android.DOWNLOAD_RESUME"
    internal const val ACTION_DOWNLOAD_CANCEL =
        "com.tuxunopen.android.DOWNLOAD_CANCEL"
    internal const val EXTRA_DOWNLOAD_APP_ID =
        "tuxunopen.downloadAppId"

    private class ProgressNote(
        val appName: String,
        var percent: Int = 0,
        var doneBytes: Long = 0L,
        var totalBytes: Long = 0L,
        var bytesPerSecond: Long = 0L,
        var verifying: Boolean = false,
        var lastPostedPercent: Int = -1,
        var lastPostedPaused: Boolean = false,
        var lastPostedVerifying: Boolean = false,
    )

    private val progressNotes =
        Collections.synchronizedMap(
            java.util.HashMap<String, ProgressNote>()
        )

    private fun progressChannel(
        manager: NotificationManager,
    ): String {
        val channelId = "download-progress"
        if (SharedSdkInt >= SharedVersionCodeO) {
            manager.createNotificationChannel(
                NotificationChannel(
                    channelId, "下载进度",
                    NotificationManager.IMPORTANCE_LOW,
                )
            )
        }
        return channelId
    }

    private fun queuePendingIntent(
        context: Context,
        appId: String,
    ): PendingIntent? {
        val launch = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
            ?: return null
        // Same extra MainActivity.EXTRA_SHORTCUT
        // reads; the queue target lands on
        // 我的 -> 下载队列.
        launch.putExtra("tuxunopen.shortcut", "queue")
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launch.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            context, ("queue:" + appId).hashCode(), launch,
            SharedPendingFlagUpdateCurrent or
                SharedPendingFlagImmutable
        )
    }

    private fun progressActionPendingIntent(
        context: Context,
        action: String,
        appId: String,
    ): PendingIntent {
        val intent = Intent(action)
        intent.setClassName(
            context,
            "com.tuxunopen.android.DownloadActionReceiver",
        )
        intent.putExtra(EXTRA_DOWNLOAD_APP_ID, appId)
        return PendingIntent.getBroadcast(
            context, (action + ":" + appId).hashCode(), intent,
            SharedPendingFlagUpdateCurrent or
                SharedPendingFlagImmutable
        )
    }

    private fun progressBodyText(note: ProgressNote): String {
        if (note.verifying) {
            return "下载完了，正在校验安装包…"
        }
        val pausedAllNow = isPausedAll
        val sizeText = if (note.totalBytes > 0) {
            formatSizeEntry(note.doneBytes) + " / " +
                formatSizeEntry(note.totalBytes)
        } else {
            "已下载 " + formatSizeEntry(note.doneBytes)
        }
        if (pausedAllNow || note.lastPostedPaused) {
            val head = if (pausedAllNow) {
                "已全部暂停"
            } else {
                "已暂停"
            }
            return if (note.totalBytes > 0) {
                head + "，停在 " + note.percent + "% · " +
                    sizeText
            } else {
                head + " · " + sizeText
            }
        }
        val speedText = if (note.bytesPerSecond > 0) {
            " · " + formatSizeEntry(note.bytesPerSecond) + "/s"
        } else {
            ""
        }
        return if (note.totalBytes > 0) {
            note.percent.toString() + "% · " + sizeText +
                speedText
        } else {
            sizeText + speedText
        }
    }

    private fun postProgress(
        context: Context,
        appId: String,
        note: ProgressNote,
    ) {
        try {
            val manager = notificationManager(context)
            val channelId = progressChannel(manager)
            val pausedNow = isPausedFor(appId)
            note.lastPostedPercent = note.percent
            note.lastPostedPaused = pausedNow
            note.lastPostedVerifying = note.verifying
            val title = if (note.verifying) {
                note.appName.takeEntry(100) + " 正在校验"
            } else if (pausedNow) {
                note.appName.takeEntry(100) + " 已暂停下载"
            } else {
                "正在下载 " + note.appName.takeEntry(100)
            }
            val builder = NotificationCompat
                .Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(progressBodyText(note))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
            if (note.verifying || note.totalBytes <= 0) {
                builder.setProgress(0, 0, true)
            } else {
                builder.setProgress(100, note.percent, false)
            }
            val pending = queuePendingIntent(context, appId)
            if (pending != null) {
                builder.setContentIntent(pending)
            }
            if (!note.verifying) {
                if (pausedNow && !isPausedAll) {
                    builder.addAction(
                        0, "继续",
                        progressActionPendingIntent(
                            context,
                            ACTION_DOWNLOAD_RESUME, appId,
                        ),
                    )
                } else if (!pausedNow) {
                    builder.addAction(
                        0, "暂停",
                        progressActionPendingIntent(
                            context,
                            ACTION_DOWNLOAD_PAUSE, appId,
                        ),
                    )
                }
                builder.addAction(
                    0, "取消下载",
                    progressActionPendingIntent(
                        context,
                        ACTION_DOWNLOAD_CANCEL, appId,
                    ),
                )
            }
            manager.notify(appId, 9104, builder.build())
        } catch (e: Exception) {
            AppLog.logAppLogEntry(
                context,
                "下载进度通知发送失败：${e.messageEntry()}",
            )
        }
    }

    private fun clearProgress(
        context: Context,
        appId: String,
    ) {
        progressNotes.remove(appId)
        try {
            notificationManager(context).cancel(appId, 9104)
        } catch (_: Exception) {
        }
    }

    private fun notifyProgressState(
        context: Context,
        app: CatalogApp,
        state: DownloadState,
    ) {
        if (!SettingsStore.loadSettingsStoreEntry(context)
                .notifyDone
        ) {
            if (progressNotes.containsKey(app.id)) {
                clearProgress(context, app.id)
            }
            return
        }
        when (state) {
            is DownloadState.Downloading -> {
                var note = progressNotes[app.id]
                if (note == null) {
                    note = ProgressNote(app.name)
                    progressNotes[app.id] = note
                }
                note.percent = state.percent
                note.doneBytes = state.doneBytes
                note.totalBytes = state.totalBytes
                note.bytesPerSecond = state.bytesPerSecond
                note.verifying = false
                val pausedNow = isPausedFor(app.id)
                if (note.lastPostedPercent != state.percent ||
                    note.lastPostedPaused != pausedNow ||
                    note.lastPostedVerifying
                ) {
                    postProgress(context, app.id, note)
                }
            }
            DownloadState.Verifying -> {
                var note = progressNotes[app.id]
                if (note == null) {
                    note = ProgressNote(app.name)
                    progressNotes[app.id] = note
                }
                note.verifying = true
                postProgress(context, app.id, note)
            }
            is DownloadState.Failed -> {
                // Only a download that really
                // started (has a progress note)
                // swaps to a failure notice;
                // pre-transfer blocks stay in
                // the queue only.
                if (progressNotes.containsKey(app.id)) {
                    progressNotes.remove(app.id)
                    try {
                        val manager =
                            notificationManager(context)
                        val channelId =
                            progressChannel(manager)
                        val builder = NotificationCompat
                            .Builder(context, channelId)
                            .setSmallIcon(R.mipmap.ic_launcher)
                            .setContentTitle(
                                app.name.takeEntry(100) +
                                    " 没下载成"
                            )
                            .setContentText(
                                state.reason.takeEntry(200)
                            )
                            .setStyle(
                                NotificationCompat
                                    .BigTextStyle()
                                    .bigText(
                                        state.reason
                                            .takeEntry(1000) +
                                            "\n点开进下载队列重试。"
                                    )
                            )
                            .setAutoCancel(true)
                        val pending =
                            queuePendingIntent(context, app.id)
                        if (pending != null) {
                            builder.setContentIntent(pending)
                        }
                        manager.notify(
                            app.id, 9104, builder.build(),
                        )
                    } catch (e: Exception) {
                        AppLog.logAppLogEntry(
                            context,
                            "下载失败通知发送失败：" +
                                "${e.messageEntry()}",
                        )
                    }
                }
            }
            is DownloadState.ReadyToInstall,
            DownloadState.Idle -> {
                clearProgress(context, app.id)
            }
            DownloadState.Queued -> Unit
        }
    }

    /**
     * Repost one progress notice at once after a
     * notification action flipped its pause gate,
     * so the button label and body never lag the
     * real state. No note (already finished or
     * the switch is off) means nothing to show.
     */
    internal fun refreshProgressNotification(
        context: Context,
        appId: String,
    ) {
        if (!SettingsStore.loadSettingsStoreEntry(context)
                .notifyDone
        ) {
            clearProgress(context, appId)
            return
        }
        val note = progressNotes[appId] ?: return
        postProgress(context, appId, note)
    }

    private fun notifyDone(context: Context, app: CatalogApp, file: File) {
        try {
            val manager = notificationManager(context)
            val channelId = "downloads"
            if (SharedSdkInt >= SharedVersionCodeO) {
                manager.createNotificationChannel(
                    NotificationChannel(
                        channelId, "下载完成", SharedNotificationImportanceDefault,
                    )
                )
            }
            val pending = PendingIntent.getActivity(
                context, app.id.hashCode(), installIntent(context, file),
                SharedPendingFlagUpdateCurrent or SharedPendingFlagImmutable
            )
            val notification = NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(
                    app.name.takeEntry(100) + " 下载好了"
                )
                .setContentText(
                    "点这里安装 ${app.version.takeEntry(50)}"
                )
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()
            // Fail-safe (v10.9.0): the app id hash used
            // to be the notification id, so a download
            // could land on 9101/9102 and replace the
            // update/subscription reminder (or another
            // app's download notice). Tag by app id
            // with a fixed id of its own instead:
            // one notice per app, none replaces another.
            manager.notify(app.id, 9103, notification)
        } catch (e: Exception) {
            AppLog.logAppLogEntry(context, "下载完成提醒发送失败：${e.messageEntry()}")
        }
    }

private fun percentOfDownloaderEntry(done: Long, total: Long): Int =
percentOf(done, total)

private fun failDownloaderEntry(
        context: Context,
        app: CatalogApp,
        reason: String,
        onState: (DownloadState) -> Unit,
        transferredBytes: Long = 0L,
    ): DownloadState =
fail(context = context, app = app, reason = reason, onState = onState, transferredBytes = transferredBytes)
}

/**
 * One APK file sitting in the download cache. [appId] and [version]
 * are parsed from the file name ("<id>-<version>.apk"); either may be
 * null when the name does not follow that shape. [isPartial] marks a
 * ".part" file from an unfinished download: it can be deleted or
 * resumed by downloading again, but never installed as-is.
 */
@Immutable
data class CachedApk(
    val file: File,
    val appId: String?,
    val version: String?,
    val sizeBytes: Long,
    val modifiedMillis: Long,
    val isPartial: Boolean = false
)

/** Offline package management over the download cache directory. */
internal object OfflinePackages {
    private inline fun downloadDir(context: Context): File =
        fileEntry(context.cacheDir, "downloads")

    /**
     * Parse "<id>-<version>" out of a cache file name. A known catalog
     * id wins (longest prefix match, since ids and versions can both
     * contain hyphens); otherwise split at the last hyphen whose tail
     * looks like a version (starts with a digit, or v + digit).
     */
    private inline fun parseName(
        baseName: String,
        knownIds: Set<String>,
    ): Pair<String?, String?> {
        // Perf (v6.81.0): longest known-id prefix wins, as
        // before, but candidates are only the substrings
        // ending at a hyphen, looked up in the id set
        // instead of scanning the whole catalog per file.
        var known: String? = null
        for (i in baseName.indicesEntry()) {
            if (baseName[i] != '-' || i == 0) continue
            if (i <= (known?.lengthEntry() ?: 0)) continue
            val candidate = baseName.substringEntry(0, i)
            if (candidate in knownIds) known = candidate
        }
        if (known != null) {
            return known to baseName
                .substringEntry(known.lengthEntry() + 1)
                .ifBlankOrNullDirect()
        }
        val cut = baseName.lastIndexOfEntry('-')
        if (cut > 0) {
            val tail = baseName.substringEntry(cut + 1)
            val looksLikeVersion = tail.firstDirectOrNull()?.isDigitEntry() == true ||
                (tail.lengthEntry() > 1 &&
                    (tail[0] == 'v' || tail[0] == 'V') &&
                    tail[1].isDigitEntry())
            if (looksLikeVersion) {
                return baseName.substringEntry(0, cut) to tail
            }
        }
        return baseName.ifBlankOrNullDirect() to null
    }

    /**
     * Cached APKs, newest first, including unfinished ".part" files.
     * Pass the catalog so id/version parsing is exact; without it a
     * best-effort split of the file name is used.
     */
    fun list(
        context: Context,
        catalog: List<CatalogApp> = emptyListEntry(),
    ): List<CachedApk> {
        val files = downloadDir(context).listFilesEntry() ?: return emptyListEntry()
        // Perf (v10.29.0): no cached files means no
        // listing; skip building the whole-catalog
        // id set just to return empty.
        if (files.isEmptyEntry()) return emptyListEntry()
        // Perf (v6.44.0): known ids built once for the
        // whole listing; files collected in one pass and
        // sorted in place (stable, same order) instead
        // of two filters, a map and a sorting copy.
        // Perf (v6.65.0): mapNotNull copied the ids;
        // collect directly. Same ids, same order.
        // Perf (v6.81.0): id set for candidate lookup in
        // parseName instead of scanning every catalog id
        // per cache file (catalog is ~1000 apps now).
        val knownIds = hashSetEntry<String>(catalog.sizeEntry() * 2)
        for (app in catalog) {
            if (app.id.isNotBlankEntry()) knownIds.addEntry(app.id)
        }
        val out = arrayListEntry<CachedApk>(files.sizeEntry())
        for (file in files) {
            if (!file.isFileEntry()) continue
            val name = file.name
            if (!name.endsWithEntry(".apk") &&
                !name.endsWithEntry(".apk.part")
            ) {
                continue
            }
            val isPartial = name.endsWithEntry(".part")
            val baseName = name
                .removeSuffixEntry(".part").removeSuffixEntry(".apk")
            val (appId, version) = parseName(baseName, knownIds)
            out.addEntry(
                CachedApk(
                    file,
                    appId,
                    version,
                    sizeBytes = file.lengthEntry(),
                    modifiedMillis = file.lastModifiedEntry(),
                    isPartial = isPartial,
                )
            )
        }
        out.sortByLongDescendingEntry { it.modifiedMillis }
        return out
    }

    /** Total cache bytes; partial downloads count unless excluded. */
    fun totalBytes(
        context: Context,
        includePartial: Boolean = true,
    ): Long {
        // Perf (v6.44.0): this used to build and sort
        // every CachedApk just to add up sizes. Sum the
        // same files directly; partials are the ".part"
        // ones, exactly as list() marked them.
        val files = downloadDir(context).listFilesEntry() ?: return 0L
        var total = 0L
        for (file in files) {
            if (!file.isFileEntry()) continue
            val name = file.name
            val isPartial = name.endsWithEntry(".apk.part")
            if (!isPartial && !name.endsWithEntry(".apk")) continue
            if (isPartial && !includePartial) continue
            total += file.lengthEntry()
        }
        return total
    }

    /**
     * How many cached packages (complete + partial)
     * sit in the download dir (v10.10.0). The home
     * quick entry only shows the count, but list()
     * built a whole-catalog id set, parsed every
     * file name and sorted just to answer it. Same
     * file rule as list(): regular files ending in
     * .apk or .apk.part.
     */
    fun count(context: Context): Int {
        val files = downloadDir(context).listFilesEntry()
            ?: return 0
        var total = 0
        for (file in files) {
            if (!file.isFileEntry()) continue
            val name = file.name
            if (name.endsWithEntry(".apk") ||
                name.endsWithEntry(".apk.part")
            ) {
                total++
            }
        }
        return total
    }

    /**
     * [packageBytes, completeBytes, completeCount,
     * partialBytes, partialCount] in one directory
     * pass (v10.10.0). Storage usage only needs
     * these totals, but list() parsed names and
     * sorted every package to produce them. Same
     * file/partial rule as list(), same numbers.
     */
    internal fun packageTotals(context: Context): LongArray {
        val totals = longArrayEntry(5)
        val files = downloadDir(context).listFilesEntry()
            ?: return totals
        for (file in files) {
            if (!file.isFileEntry()) continue
            val name = file.name
            if (!name.endsWithEntry(".apk") &&
                !name.endsWithEntry(".apk.part")
            ) {
                continue
            }
            val size = file.lengthEntry()
            totals[0] += size
            if (name.endsWithEntry(".part")) {
                totals[3] += size
                totals[4]++
            } else {
                totals[1] += size
                totals[2]++
            }
        }
        return totals
    }

    /**
     * Delete one cached package. Refuses anything outside the download
     * cache directory, so a stray path can never delete other files.
     */
    internal fun delete(context: Context, file: File): Boolean {
        return try {
            val dir = downloadDir(context).canonicalFile
            val target = file.canonicalFile
            if (target.parentFileEntry() != dir) return false
            target.deleteEntry()
        } catch (_: Exception) {
            false
        }
    }

    internal fun delete(context: Context, cached: CachedApk): Boolean =
        delete(context, cached.file)

}

/**
 * Icon/screenshot preloading into the same disk cache the UI image loader uses:
 * cacheDir/icons/<lowercase sha256 hex of the URL, no extension>.
 * That naming is copied exactly from Components.loadImageCached, so
 * a preloaded icon is a cache hit there and vice versa. If that
 * naming ever changes, [cacheFile] must change with it.
 */
internal object IconPreloader {
    private const val MAX_ICON_BYTES = 512L * 1024

    // Perf (v6.78.0): per-thread digest reuse for cache
    // naming; hashes unchanged.
    private val SHA256 = threadLocalEntry {
        messageDigestEntry("SHA-256")
    }

    // One preload pass at a time; a second caller waits, then finds
    // everything already cached and returns quickly.
    private val preloadMutex = mutexEntry()

    // Perf (v6.16.0): dead icon URLs are remembered for
    // this process so automatic preload does not re-wait
    // their timeouts every refresh. Manual force retries.
    // Perf (v6.86.0): presized and capped below;
    // clearing only lets auto-preload retry a dead
    // URL once, cached icons unaffected.
    private val failedUrls = hashSetEntry<String>(256)

    // Perf (v10.26.0): the icons directory path
    // never moves within a process; the File was
    // rebuilt (cacheDir lookup + path join) on
    // every icon lookup/count. Remember the File
    // itself; existence is still checked where
    // it was checked before, so a cleaned-away
    // directory is recreated exactly as before.
    @Volatile
    private var cachedIconsDir: File? = null

    private fun iconsDir(context: Context): File {
        cachedIconsDir?.letEntry { return it }
        val dir = fileEntry(context.cacheDir, "icons")
        cachedIconsDir = dir
        return dir
    }

    internal fun cacheDir(context: Context): File =
        iconsDirIconPreloaderEntry(context).applyEntry {
            // mkdirs() stats every path segment; this is called
            // per icon lookup, so only pay it when missing.
            if (!exists()) mkdirs()
        }

    // url -> cache file name memo (v2.1.0): isCached/cacheFile
    // run per list row and per preload candidate, and SHA-256
    // + hex formatting per call added up on scroll/startup.
    // Bounded; a catalog's icon+screenshot URLs fit easily.
    // Perf (v10.29.0): the 1024 cap thrashed on a
    // 3001-app catalog - preload/count passes
    // re-hashed most names every pass. 8192 holds
    // the whole catalog's icons plus screenshots
    // (same bound as the UI disk-key cache);
    // names are identical either way.
    private val nameMemo = object : LinkedHashMap<String, String>(
        4096, 0.75f, true,
    ) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, String>?,
        ): Boolean = size > 8192
    }

    private inline fun cacheName(url: String): String =
        synchronizedEntry(nameMemo) {
            nameMemo.getOrPutEntry(url) {
                SHA256.get()
                    .digestEntry(url.toByteArrayEntry(SharedUtf8))
                    .hexStringEntry()
            }
        }

    /** Cache file for [url]; the one shared naming rule, see above. */
    internal fun cacheFile(context: Context, url: String): File =
        fileEntry(cacheDir(context), cacheNameIconPreloaderEntry(url))

    private fun isCached(context: Context, url: String): Boolean {
        // Perf (v6.77.0): this runs per list row / preload
        // candidate; do not stat-or-create the icons dir
        // (cacheFile does) just to answer a read question,
        // and length() alone covers missing-or-empty.
        val file = fileEntry(iconsDirIconPreloaderEntry(context), cacheNameIconPreloaderEntry(url))
        return file.lengthEntry() > 0
    }

    /**
     * How many of [apps] already have a non-empty cached
     * icon (v10.7.0). The settings/performance counters
     * used to stat once per catalog app (thousands of
     * stats, most of them misses); the icons directory
     * is listed once and only files that exist pay a
     * length check. Duplicate icon URLs still count
     * per app, exactly like the per-app isCached loop;
     * [countBlankUrls] keeps each caller's blank-URL
     * rule (settings counts them, performance skips).
     */
    // Perf (v10.18.0): counting cached icons
    // resolved every catalog app's cache file
    // name on every settings / performance entry,
    // and the name memo holds only 1024 entries,
    // so most of the ~3000 names were re-hashed
    // every count. One cache keyed by the catalog
    // list's identity keeps each app's cache name
    // (all non-null urls, plus the non-blank
    // subset each caller picks between); counting
    // then only walks those names against the
    // directory listing. Duplicate urls still
    // count per app and each caller's blank-url
    // rule is unchanged. The holder swaps as a
    // single volatile reference, so the settings
    // card (UI) and the performance page (IO) can
    // never see a mismatched pair.
    private class IconNameCache(
        val apps: List<CatalogApp>,
        val all: List<String>,
        val nonBlank: List<String>
    )

    @Volatile
    private var iconNameCache: IconNameCache? = null

    private fun iconCacheNames(
        apps: List<CatalogApp>,
    ): IconNameCache {
        val cached = iconNameCache
        if (cached != null && cached.apps === apps) {
            return cached
        }
        val all = arrayListEntry<String>(apps.sizeEntry())
        val nonBlank = arrayListEntry<String>(apps.sizeEntry())
        for (app in apps) {
            val url = app.iconUrl ?: continue
            val name = cacheName(url)
            all.addEntry(name)
            if (!url.isBlankEntry()) nonBlank.addEntry(name)
        }
        val built = IconNameCache(apps, all, nonBlank)
        iconNameCache = built
        return built
    }

    internal fun countCachedIcons(
        context: Context,
        apps: List<CatalogApp>,
        countBlankUrls: Boolean,
    ): Int {
        val files = iconsDirIconPreloaderEntry(context)
            .listFilesEntry() ?: return 0
        // Perf (v10.29.0): an empty icons dir used
        // to still build the whole catalog name
        // table just to count zero hits.
        if (files.isEmptyEntry()) return 0
        val names = hashSetEntry<String>(files.sizeEntry() * 2)
        for (file in files) {
            if (file.lengthEntry() > 0) names.addEntry(file.name)
        }
        val cacheNames = iconCacheNames(apps)
        val wanted = if (countBlankUrls) {
            cacheNames.all
        } else {
            cacheNames.nonBlank
        }
        var cached = 0
        for (name in wanted) {
            if (name in names) cached++
        }
        return cached
    }

    /**
     * May an automatic preload pass run right now? Offline mode
     * always blocks; then the user's [ImagePreloadPolicy]:
     * OFF never, WIFI_ONLY on Wi-Fi/ethernet, ALWAYS whenever
     * online. A zero per-pass count also blocks.
     */
    private fun shouldPreload(context: Context): Boolean {
        if (SettingsStore.offlineModeEnabledSettingsStoreEntry(context)) return false
        if (SettingsStore.imagePreloadCountSettingsStoreEntry(context) <= 0) {
            return false
        }
        return when (SettingsStore.imagePreloadPolicySettingsStoreEntry(context)) {
            ImagePreloadPolicy.OFF -> false
            ImagePreloadPolicy.WIFI_ONLY -> NetworkCheck.isWifiNetworkCheckEntry(context)
            ImagePreloadPolicy.ALWAYS -> NetworkCheck.isOnlineNetworkCheckEntry(context)
        }
    }

    /** One plain-language line for the settings page. */
    internal fun policySummary(context: Context): String =
        policySummary(
            SettingsStore.imagePreloadPolicySettingsStoreEntry(context),
            SettingsStore.imagePreloadCountSettingsStoreEntry(context),
            SettingsStore.preloadScreenshotsSettingsStoreEntry(context)
        )

    /**
     * Same summary from values the caller already
     * holds (v10.10.0): the settings card re-read
     * three prefs on every recomposition to rebuild
     * this one line. Wording unchanged.
     */
    internal fun policySummary(
        policy: ImagePreloadPolicy,
        count: Int,
        shots: Boolean,
    ): String {
        if (policy == SharedImagePreloadPolicyOff || count <= 0) {
            return "不预加载图片，滑到哪加载到哪。"
        }
        val what = if (shots) "图标和截图" else "图标"
        return "${policy.label}：每轮最多提前拉 $count 张$what。"
    }

    // Perf (v10.21.0): every preload pass sorted
    // the whole catalog by quality again. One
    // cache keyed by the catalog list's identity
    // keeps the quality order; a catalog refresh
    // swaps the list and it re-sorts once. Same
    // order, same preload list. The holder swaps
    // as a single volatile reference, so the
    // background pass and UI callers can never
    // see a mismatched pair.
    private class QualityOrderCache(
        val apps: List<CatalogApp>,
        val ordered: List<CatalogApp>
    )

    @Volatile
    private var qualityOrderCache: QualityOrderCache? = null

    private fun qualityOrder(
        apps: List<CatalogApp>,
    ): List<CatalogApp> {
        val cached = qualityOrderCache
        if (cached != null && cached.apps === apps) {
            return cached.ordered
        }
        val ordered = apps.sortedByQuality()
        qualityOrderCache = QualityOrderCache(apps, ordered)
        return ordered
    }

    /**
     * Image URLs one pass would warm for [apps], in priority
     * order: featured/quality first (the cards seen first),
     * icons before screenshots, duplicates and blanks dropped,
     * already-cached URLs skipped. Pure apart from cache checks.
     */
    internal fun preloadUrls(
        context: Context,
        apps: List<CatalogApp>,
        includeScreenshots: Boolean =
            SettingsStore.preloadScreenshotsSettingsStoreEntry(context),
        limit: Int = SettingsStore.imagePreloadCountSettingsStoreEntry(context),
    ): List<String> {
        if (limit <= 0) return emptyListEntry()
        val ordered = qualityOrder(apps)
        val urls = arrayListEntry<String>(limit)
        // Perf (v10.29.0): seen can grow past the
        // limit (cached/dup offers still enter it);
        // presize for a full pass, same offers.
        val seen = hashSetEntry<String>(limit * 2)
        // Stop as soon as the pass is full: every offer() is a
        // cache-file stat, and the old code stat'ed the whole
        // catalog (icons + every screenshot) only to take the
        // first [limit]. Order is unchanged (icons in quality
        // order, then screenshots), so the result is identical.
        fun offer(url: String?): Boolean {
            if (urls.sizeEntry() >= limit) return false
            val clean = url?.trimEntry().orEmptyEntry()
            if (clean.isEmptyEntry() || !seen.addEntry(clean)) return true
            if (!isCachedIconPreloaderEntry(context, clean)) urls.addEntry(clean)
            return urls.sizeEntry() < limit
        }
        for (app in ordered) {
            if (!offer(app.iconUrl)) break
        }
        if (includeScreenshots && urls.sizeEntry() < limit) {
            outer@ for (app in ordered) {
                for (shot in app.screenshots) {
                    if (!offer(shot)) break@outer
                }
            }
        }
        return urls
    }

    /** True for PNG/JPEG/GIF/WebP magic bytes; error pages are not icons. */
    private inline fun looksLikeImage(bytes: ByteArray): Boolean {
        if (bytes.sizeEntry() < 4) return false
        val png = bytes[0] == 0x89.toByteEntry() && bytes[1] == 0x50.toByteEntry()
        val jpeg = bytes[0] == 0xFF.toByteEntry() && bytes[1] == 0xD8.toByteEntry()
        val gif = bytes[0] == 'G'.code.toByteEntry() &&
            bytes[1] == 'I'.code.toByteEntry() && bytes[2] == 'F'.code.toByteEntry()
        val webp = bytes.sizeEntry() >= 12 &&
            bytes[0] == 'R'.code.toByteEntry() && bytes[1] == 'I'.code.toByteEntry() &&
            bytes[8] == 'W'.code.toByteEntry() && bytes[9] == 'E'.code.toByteEntry()
        return png || jpeg || gif || webp
    }

    private fun downloadOne(context: Context, url: String): Boolean {
        val target = cacheFile(context, url)
        if (target.lengthEntry() > 0) return false
        // Bad iconUrl (relative/data:/ftp:) must not crash
        // preload at startup (v2.7.1): scheme gate + conn
        // creation inside the try.
        // https-only + host guard (v9.3.0/v9.8.0):
        // every catalog icon is https; plain-http
        // icons never load. The shared guard
        // already judges the scheme, so the old
        // lowercase copy of the whole URL just to
        // pre-check https is gone (v10.41.0).
        // check at all; a catalog icon pointing at
        // the LAN must never be fetched.
        if (!isSafeHttpsAuthorityEntry(url)) return false
        var conn: HttpURLConnection? = null
        try {
            // Redirect guard (v10.4.0): same manual
            // following as the UI image loader - at
            // most 3 hops, every hop re-checked by
            // the https host guard, so a preloaded
            // icon can never 302 onto the LAN/http.
            var current = url
            // Perf (v10.41.0): parsed URL carried
            // across hops; status code reused.
            var parsed = urlEntry(current)
            var hops = 0
            var code = -1
            while (true) {
                conn = (parsed.openConnectionEntry()
                    as HttpURLConnection).applyEntry {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                    instanceFollowRedirects = false
                    setRequestProperty(
                        "User-Agent", USER_AGENT
                    )
                }
                code = conn.responseCodeEntry()
                if (code !in 300..399) break
                val location = conn
                    .getHeaderFieldEntry("Location")
                    ?.trimEntry()
                conn.disconnectEntry()
                if (location.isNullOrEmpty() ||
                    ++hops > 3
                ) {
                    return false
                }
                parsed = urlEntry(parsed, location)
                current = parsed.toStringEntry()
                if (!isSafeHttpsAuthorityEntry(current)) {
                    return false
                }
            }
            if (code !in 200..299) return false
            val bytes = conn.inputStreamEntry().use { input ->
                // Perf (v6.77.0): presize from the reported
                // length, clamped to the icon cap so a lying
                // header cannot force a huge allocation.
                val hint = conn.contentLengthLong
                    .coerceInEntry(16L * 1024, MAX_ICON_BYTES)
                    .toIntEntry()
                val out = ByteArrayOutputStream(hint)
                val buffer = ioBufferEntry()
                while (true) {
                    // Same 16KB bites as before.
                    val read = input.read(buffer, 0, 16 * 1024)
                    if (read < 0) break
                    // Early stop (v10.38.0): same
                    // cap, judged before the write.
                    if (out.sizeEntry() + read > MAX_ICON_BYTES) {
                        return false
                    }
                    out.writeEntry(buffer, 0, read)
                }
                out.toByteArrayEntry()
            }
            if (!looksLikeImage(bytes)) return false
            // Write beside then rename, so a killed preload never
            // leaves a truncated icon in the shared cache.
            // Race fix (v10.24.0): unique tmp name, so
            // preload and the UI image loader writing
            // the same icon at once cannot stomp each
            // other's tmp. Same target file.
            val tmp = fileEntry(
                target.parentFileEntry(),
                target.name + ".${nanoTimeEntry()}" + ".tmp"
            )
            // Cleanup (v10.38.0): same stranded-tmp
            // guard as the UI image loader.
            try {
                tmp.writeBytes(bytes)
                if (!tmp.renameToEntry(target)) {
                    tmp.copyToEntry(target, overwrite = true)
                }
            } finally {
                tmp.deleteEntry()
            }
            return true
        } catch (_: Exception) {
            return false
        } finally {
            conn?.disconnectEntry()
        }
    }

    /**
     * Download up to [maxCount] not-yet-cached icons from [urls],
     * skipping blanks, duplicates and anything already cached.
     * Sequential on purpose: preloading must not crowd out the
     * catalog fetch or a real download. Returns how many icons were
     * newly cached. Failures are silent; the UI loader retries on
     * demand and shows the placeholder meanwhile.
     */
    internal suspend fun preload(
        context: Context,
        urls: List<String>,
        maxCount: Int = 60,
        force: Boolean = false,
    ): Int = preloadMutex.withLock {
        // Automatic passes obey the user's preload policy;
        // force is for an explicit user tap, and even that
        // never overrides offline mode.
        if (SettingsStore.offlineModeEnabledSettingsStoreEntry(context)) {
            return@withLock 0
        }
        if (!force && !shouldPreloadIconPreloaderEntry(context)) {
            return@withLock 0
        }
        withIoEntry {
            var downloaded = 0
            val seen = hashSetEntry<String>(urls.sizeEntry() * 2)
            for (url in urls) {
                if (downloaded >= maxCount) break
                val clean = url.trimEntry()
                if (clean.isEmptyEntry() || !seen.addEntry(clean)) continue
                if (isCachedIconPreloaderEntry(context, clean)) continue
                if (!force && clean in failedUrls) continue
                if (downloadOne(context, clean)) {
                    downloaded++
                    failedUrls.removeEntry(clean)
                } else if (!isCachedIconPreloaderEntry(context, clean)) {
                    if (failedUrls.sizeEntry() > 4096) {
                        failedUrls.clearEntry()
                    }
                    failedUrls.addEntry(clean)
                }
            }
            downloaded
        }
    }

    /**
     * The automatic pass the settings describe: policy gate,
     * per-pass count, icons (+ screenshots when switched on),
     * quality order. Returns how many images were newly cached;
     * 0 also means "policy said not now", which is not an error.
     */
    internal suspend fun preloadCatalogImages(
        context: Context,
        apps: List<CatalogApp>,
    ): Int {
        if (!shouldPreloadIconPreloaderEntry(context)) return 0
        val urls = preloadUrls(context, apps)
        if (urls.isEmptyEntry()) return 0
        return preload(
            context,
            urls,
            maxCount = SettingsStore.imagePreloadCountSettingsStoreEntry(context)
        )
    }

private fun iconsDirIconPreloaderEntry(context: Context): File =
iconsDir(context)

private fun cacheNameIconPreloaderEntry(url: String): String =
cacheName(url)

private fun shouldPreloadIconPreloaderEntry(context: Context): Boolean =
shouldPreload(context)

private fun isCachedIconPreloaderEntry(context: Context, url: String): Boolean =
isCached(context, url)
}

/**
 * One aggregated look at the whole download queue, for queue headers,
 * batch progress cards, and badges. Built by [downloadQueueSnapshot]
 * from the id -> state map the UI already keeps; id lists keep that
 * map's iteration order.
 *
 * Byte math mirrors the batch card: [doneBytes] is bytes already
 * fetched by in-flight downloads, [totalBytes] adds their full sizes
 * plus queued apps' catalog sizes (when supplied), so
 * [percent]/[etaSeconds] cover the whole queue, not one download.
 * Verifying/ready/failed bytes are not counted: verifying is done
 * transferring, and the rest will not move without the user.
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class DownloadQueueSnapshot(
    val totalCount: Int,
    val idleCount: Int,
    val queuedIds: List<String>,
    val downloadingIds: List<String>,
    val verifyingIds: List<String>,
    val readyIds: List<String>,
    val failedIds: List<String>,
    val doneBytes: Long,
    val totalBytes: Long,
    val bytesPerSecond: Long,
    // In-flight downloads past their first try (auto-retry running).
    val retryingCount: Int,
    val firstFailureReason: String?,
    val pausedAll: Boolean,
) {
    val queuedCount get() = queuedIds.sizeEntry()
    val downloadingCount get() = downloadingIds.sizeEntry()
    val verifyingCount get() = verifyingIds.sizeEntry()
    val failedCount get() = failedIds.sizeEntry()

    /** Queued + downloading + verifying: work still in flight. */
    val activeCount
        get() = queuedCount + downloadingCount + verifyingCount
    val isEmpty get() = totalCount == 0
    val hasActive get() = activeCount > 0

    val remainingBytes
        get() = (totalBytes - doneBytes).coerceAtLeastEntry(0L)

    /** Whole-queue percent, 0..100; 0 when no sizes are known. */
    val percent
        get() = if (totalBytes > 0) {
            (doneBytes * 100 / totalBytes).toIntEntry().coerceInEntry(0, 100)
        } else {
            0
        }

    /**
     * Seconds until the queue drains at the current combined speed.
     * Null when nothing is active or no speed is known yet — the UI
     * should say so instead of showing a made-up number.
     */
    val etaSeconds: Long?
        get() = if (hasActive && bytesPerSecond > 0) {
            remainingBytes / bytesPerSecond
        } else {
            null
        }
}

/**
 * Aggregate [states] (app id -> live state) into a
 * [DownloadQueueSnapshot]. [queuedSizes] supplies catalog APK sizes
 * for queued apps, whose states carry no bytes yet; ids missing
 * from it simply add 0 to the total. [pausedAll] defaults to the
 * live [Downloader] gate; pass it explicitly in tests/previews.
 */
private fun downloadQueueSnapshot(
    states: Map<String, DownloadState>,
    queuedSizes: Map<String, Long> = emptyMapEntry(),
    pausedAll: Boolean = Downloader.isPausedAll,
): DownloadQueueSnapshot {
    var idle = 0
    var retrying = 0
    var doneBytes = 0L
    var totalBytes = 0L
    var speed = 0L
    var firstFailure: String? = null
    val queued = arrayListEntry<String>(states.sizeEntry())
    val downloading = arrayListEntry<String>(states.sizeEntry())
    val verifying = arrayListEntry<String>(states.sizeEntry())
    val ready = arrayListEntry<String>(states.sizeEntry())
    val failed = arrayListEntry<String>(states.sizeEntry())
    for ((id, state) in states) {
        when (state) {
            DownloadState.Idle -> idle++
            DownloadState.Queued -> {
                queued += id
                totalBytes += (queuedSizes[id] ?: 0L).coerceAtLeastEntry(0L)
            }
            is DownloadState.Downloading -> {
                downloading += id
                if (state.attempt > 1) retrying++
                doneBytes += state.doneBytes.coerceAtLeastEntry(0L)
                totalBytes += maxEntry(state.totalBytes, state.doneBytes)
                    .coerceAtLeastEntry(0L)
                speed += state.bytesPerSecond.coerceAtLeastEntry(0L)
            }
            DownloadState.Verifying -> verifying += id
            is DownloadState.ReadyToInstall -> ready += id
            is DownloadState.Failed -> {
                failed += id
                if (firstFailure == null) firstFailure = state.reason
            }
        }
    }
    return DownloadQueueSnapshot(
        totalCount = states.sizeEntry(),
        idleCount = idle,
        queuedIds = queued,
        downloadingIds = downloading,
        verifyingIds = verifying,
        readyIds = ready,
        failedIds = failed,
        doneBytes = doneBytes,
        totalBytes = totalBytes,
        bytesPerSecond = speed,
        retryingCount = retrying,
        firstFailureReason = firstFailure,
        pausedAll = pausedAll
    )
}

/** Snapshot with queued sizes taken from the catalog [apps]. */
private fun downloadQueueSnapshot(
    states: Map<String, DownloadState>,
    apps: List<CatalogApp>,
    pausedAll: Boolean = Downloader.isPausedAll,
): DownloadQueueSnapshot = downloadQueueSnapshot(
    states,
    // Perf (v10.21.0): only queued ids ever read
    // this size index, so only ids in [states]
    // are collected instead of the whole catalog
    // (later duplicate id still wins). Same
    // queued bytes, same snapshot numbers.
    runEntry {
        val sizes = linkedHashMapEntry<String, Long>(
            states.sizeEntry() * 2
        )
        for (app in apps) {
            if (app.id in states) {
                sizes[app.id] = app.apkSize
            }
        }
        sizes
    },
    pausedAll
)

// queue-eta (v10.341.0): plain (non-inline) entry
// so the queue screen can read the whole-queue
// snapshot; same numbers as the private builder,
// queued sizes supplied by the caller from the
// rows it already resolved.
internal fun downloadQueueSnapshotEntry(
    states: Map<String, DownloadState>,
    queuedSizes: Map<String, Long>,
    pausedAll: Boolean,
): DownloadQueueSnapshot = downloadQueueSnapshot(
    states, queuedSizes, pausedAll,
)

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal inline fun downloadRecordDirect(
    appId: String,
    appName: String,
    version: String,
    timeMillis: Long,
    ok: Boolean,
    note: String,
): DownloadRecord = DownloadRecord(appId, appName, version, timeMillis, ok, note)

private inline fun storageCleanResultDirect(
    iconBytesFreed: Long = 0L,
    offlineBytesFreed: Long = 0L,
    offlinePackagesDeleted: Int = 0,
    partialBytesFreed: Long = 0L,
    partialsDeleted: Int = 0,
    catalogBytesFreed: Long = 0L,
    logBytesFreed: Long = 0L,
    otherCacheBytesFreed: Long = 0L,
    downloadRecordsCleared: Int = 0,
): StorageCleanResult = StorageCleanResult(iconBytesFreed, offlineBytesFreed, offlinePackagesDeleted, partialBytesFreed, partialsDeleted, catalogBytesFreed, logBytesFreed, otherCacheBytesFreed, downloadRecordsCleared)

internal inline fun isSafeHttpsAuthorityDirect(url: String): Boolean =
    isSafeHttpsAuthority(url)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun DownloadRecords.countDownloadRecordsEntry(context: Context): Int =
    count(context)

internal inline fun DownloadRecords.listDownloadRecordsEntry(context: Context): List<DownloadRecord> =
    list(context = context)

internal inline fun DownloadRecords.clearDownloadRecordsEntry(context: Context) =
    clear(context = context)

internal inline fun DownloadRecords.replaceAllDownloadRecordsEntry(
        context: Context,
        records: List<DownloadRecord>,
    ): List<DownloadRecord> =
    replaceAll(context, records = records)

private inline fun DownloadRecords.addDownloadRecordsEntry(context: Context, record: DownloadRecord) =
    add(context = context, record = record)

internal inline fun DownloadRecords.deleteDownloadRecordsEntry(context: Context, record: DownloadRecord): Boolean =
    delete(context = context, record = record)

internal inline fun NetworkCheck.managerNetworkCheckEntry(
        context: Context,
    ): ConnectivityManager? =
    manager(context)

internal inline fun NetworkCheck.isOnlineNetworkCheckEntry(context: Context): Boolean =
    isOnline(context)

internal inline fun NetworkCheck.isWifiNetworkCheckEntry(context: Context): Boolean =
    isWifi(context)

internal inline fun NetworkCheck.snapshotNetworkCheckEntry(context: Context): Pair<Boolean, Boolean> =
    snapshot(context)

internal inline fun StorageManager.iconCacheBytesStorageManagerEntry(context: Context): Long =
    iconCacheBytes(context)

internal inline fun StorageManager.usageStorageManagerEntry(context: Context): StorageUsage =
    usage(context)

internal inline fun StorageManager.cleanIconsStorageManagerEntry(context: Context): StorageCleanResult =
    cleanIcons(context)

internal fun StorageManager.cleanPartialsStorageManagerEntry(context: Context): StorageCleanResult =
    cleanPartials(context)

internal inline fun StorageManager.cleanAllStorageManagerEntry(
        context: Context,
        includeCatalogCache: Boolean = false,
        includeRecords: Boolean = false,
        keepPackage: File? = null,
    ): StorageCleanResult =
    cleanAll(context, includeCatalogCache, includeRecords, keepPackage)

internal fun StorageManager.applyRetentionPolicyStorageManagerEntry(
        context: Context,
        keep: File? = null,
        nowMillis: Long = nowMillisEntry(),
    ): StorageCleanResult =
    applyRetentionPolicy(context, keep, nowMillis)

private inline fun StorageManager.autoCleanAfterDownloadStorageManagerEntry(
        context: Context,
        appId: String?,
        keep: File?,
        force: Boolean = false,
        nowMillis: Long = nowMillisEntry(),
    ): StorageCleanResult =
    autoCleanAfterDownload(context, appId = appId, keep = keep, force = force, nowMillis = nowMillis)

internal inline fun StorageCleaner.cleanIconsStorageCleanerEntry(context: Context): Long =
    cleanIcons(context)

internal inline fun Downloader.pauseAllDownloaderEntry() =
    pauseAll()

internal inline fun Downloader.resumeAllDownloaderEntry() =
    resumeAll()

internal inline fun Downloader.cancelDownloaderEntry(appId: String) =
    cancel(appId)

internal suspend fun Downloader.downloadAndVerifyDownloaderEntry(
        context: Context,
        app: CatalogApp,
        onState: (DownloadState) -> Unit,
    ): DownloadState =
    downloadAndVerify(context, app, onState)

internal fun Downloader.installIntentDownloaderEntry(context: Context, file: File): Intent =
    installIntent(context, file)

internal inline fun Downloader.canInstallDownloaderEntry(context: Context): Boolean =
    canInstall(context)

internal inline fun IconPreloader.countCachedIconsIconPreloaderEntry(
        context: Context,
        apps: List<CatalogApp>,
        countBlankUrls: Boolean,
    ): Int =
    countCachedIcons(context, apps, countBlankUrls)

internal inline fun IconPreloader.policySummaryIconPreloaderEntry(context: Context): String =
    policySummary(context = context)

internal inline fun IconPreloader.policySummaryIconPreloaderEntry(
        policy: ImagePreloadPolicy,
        count: Int,
        shots: Boolean,
    ): String =
    policySummary(policy = policy, count = count, shots = shots)

internal inline fun IconPreloader.preloadUrlsIconPreloaderEntry(
        context: Context,
        apps: List<CatalogApp>,
        includeScreenshots: Boolean =
            SettingsStore.preloadScreenshots(context),
        limit: Int = SettingsStore.imagePreloadCount(context),
    ): List<String> =
    preloadUrls(context, apps, includeScreenshots, limit)

internal suspend fun IconPreloader.preloadIconPreloaderEntry(
        context: Context,
        urls: List<String>,
        maxCount: Int = 60,
        force: Boolean = false,
    ): Int =
    preload(context, urls, maxCount, force)

internal suspend fun IconPreloader.preloadCatalogImagesIconPreloaderEntry(
        context: Context,
        apps: List<CatalogApp>,
    ): Int =
    preloadCatalogImages(context, apps)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun downloadRecordEntry(
    appId: String,
    appName: String,
    version: String,
    timeMillis: Long,
    ok: Boolean,
    note: String,
): DownloadRecord =
    downloadRecordDirect(appId, appName, version, timeMillis, ok, note)

internal inline fun isSafeHttpsAuthorityEntry(url: String): Boolean =
    isSafeHttpsAuthorityDirect(url)

private inline fun storageCleanResultEntry(
    iconBytesFreed: Long = 0L,
    offlineBytesFreed: Long = 0L,
    offlinePackagesDeleted: Int = 0,
    partialBytesFreed: Long = 0L,
    partialsDeleted: Int = 0,
    catalogBytesFreed: Long = 0L,
    logBytesFreed: Long = 0L,
    otherCacheBytesFreed: Long = 0L,
    downloadRecordsCleared: Int = 0,
): StorageCleanResult =
    storageCleanResultDirect(iconBytesFreed, offlineBytesFreed, offlinePackagesDeleted, partialBytesFreed, partialsDeleted, catalogBytesFreed, logBytesFreed, otherCacheBytesFreed, downloadRecordsCleared)

// v10.114.0: one shared explicit-stack file
// walk (was two identical private copies in
// StorageManager and StorageCleaner). Only
// files are reported; symlinked directories
// are not entered. Same files, same order.
private fun walkFilesEntry(
    root: File,
    action: (File) -> Unit,
) {
    val stack = arrayListEntry<File>(16)
    stack.addEntry(root)
    while (stack.isNotEmptyEntry()) {
        val dir = stack.removeAt(stack.sizeEntry() - 1)
        val children = dir.listFilesEntry() ?: continue
        for (child in children) {
            if (child.isDirectoryEntry()) {
                if (!Files.isSymbolicLink(
                        child.toPath()
                    )
                ) {
                    stack.addEntry(child)
                }
            } else if (child.isFileEntry()) {
                action(child)
            }
        }
    }
}
