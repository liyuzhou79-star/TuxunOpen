package com.tuxunopen.android.data

import java.util.concurrent.ConcurrentHashMap

import androidx.compose.runtime.Immutable
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

/**
 * v1.9.0 data layer: catalog subscriptions (category / author
 * new-app alerts), performance-audit timing records (startup and
 * catalog load), and share-card data for the detail page's image
 * export.
 *
 * Persisted state added here:
 * - Category/author subscriptions ([CatalogSubscriptionStore]).
 *   These are a user choice, so they ride along in the whole-store
 *   backup (see SettingsBackup, "catalogSubscriptions" section).
 * - Performance samples ([PerfAuditStore]). These are facts about
 *   this phone, this network and this catalog size, so they are
 *   deliberately NOT in the backup: restoring another phone's
 *   timings would make the audit page lie. Same call as the v1.8.0
 *   widget snapshot.
 *
 * Share-card data ([AppShareCards]) is derived from the catalog
 * entry on the spot and needs no storage. A personal rating/note
 * is only folded in when the caller explicitly opts in; the
 * default card carries catalog facts only, so sharing a card can
 * never leak a private note by accident.
 */

// ---------------------------------------------------------------------
// 目录订阅：分类 / 作者新应用提醒
// (catalog subscriptions: category / author new-app alerts)
// ---------------------------------------------------------------------

/** What a catalog subscription watches. */
enum class CatalogSubscriptionKind(val id: String, val label: String) {
    CATEGORY("category", "分类"),
    AUTHOR("author", "作者");

    companion object {
        /** Unknown/blank ids (old backups, future kinds) = null. */
        internal fun fromId(id: String?): CatalogSubscriptionKind? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseEntry()
            return entries.firstEntry {
                it.id == wanted
            }
        }
    }
}

/**
 * One category/author subscription: "tell me when a new app shows
 * up in this category / from this author". [value] is the category
 * or author name exactly as the catalog spells it; matching is
 * trimmed and case-insensitive so a crawler re-casing a name does
 * not silently kill the subscription. [notifyUpdates] additionally
 * alerts when an already-known matching app releases a new
 * version; new-app alerts are always on (that is the point of
 * subscribing). [lastAlertAtMillis] is bookkeeping for the UI
 * ("上次提醒 …"), 0 = never alerted yet.
 */
@Immutable
data class CatalogSubscription(
    val kind: CatalogSubscriptionKind,
    val value: String,
    val createdAtMillis: Long = 0L,
    val notifyUpdates: Boolean = false,
    val lastAlertAtMillis: Long = 0L,
) {
    // Perf (v6.40.0): the normalized value used to be
    // rebuilt on every key read and every matches() call
    // (one per app scanned). Fields are vals; cache it.
    private val normalizedValue by lazy {
        normalizeSubscriptionValueEntry(value)
    }

    /** Stable identity, e.g. "category:工具系统". */
    val key get() = "${kind.id}:$normalizedValue"

    /** "分类「工具系统」" / "作者「someone」", for rows and alerts. */
    val displayLabel get() = "${kind.label}「$value」"

    /** True when [app] falls under this subscription. Pure. */
    fun matches(app: CatalogApp): Boolean {
        if (kind == SharedCatalogSubscriptionKindCategory) {
            // v6.19.0: 自动发现 is no longer a category; a
            // legacy subscription to it follows origin=auto.
            if (value == "自动发现") return app.origin == "auto"
            if (value == "全部") return true
        }
        val target = when (kind) {
            CatalogSubscriptionKind.CATEGORY -> app.category
            CatalogSubscriptionKind.AUTHOR -> app.author
        }
        return normalizeSubscriptionValueEntry(target) ==
            normalizedValue
    }
}

/** Trim + lowercase; the one normalization matching/backup share. */
private inline fun normalizeSubscriptionValue(value: String): String =
    value.trimEntry().lowercaseRootEntry()

/**
 * One subscription hit from one catalog refresh: the subscription,
 * the newly added apps under it, and (only when the subscription
 * opted in) the updated ones. [isEmpty] hits are never produced
 * by the detector; the type still says so honestly.
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class CatalogSubscriptionAlert(
    val subscription: CatalogSubscription,
    val newApps: List<CatalogApp> = emptyListEntry(),
    val updatedApps: List<CatalogApp> = emptyListEntry(),
) {
    val isEmpty get() = newApps.isEmptyEntry() && updatedApps.isEmptyEntry()
    val totalCount get() = newApps.sizeEntry() + updatedApps.sizeEntry()

    /** One plain-language line, e.g. "分类「游戏」新收录 2 个". */
    fun summary(): String {
        val parts = arrayListEntry<String>()
        if (newApps.isNotEmptyEntry()) parts.addEntry("新收录 ${newApps.sizeEntry()} 个")
        if (updatedApps.isNotEmptyEntry()) {
            parts.addEntry("更新 ${updatedApps.sizeEntry()} 个")
        }
        return if (parts.isEmptyEntry()) {
            "${subscription.displayLabel}没有变化"
        } else {
            "${subscription.displayLabel}${parts.joinEntry("，")}"
        }
    }

    /** App names for the inbox body, capped so it stays readable. */
    fun appNamesLine(limit: Int = 5): String {
        // Perf (v6.64.0): concat + map + take copied
        // the names three times; collect only the
        // shown names and count the rest. Same line.
        val cap = limit.coerceAtLeastEntry(1)
        val shown = arrayListEntry<String>(newApps.sizeEntry())
        var total = 0
        for (app in newApps) {
            total++
            if (shown.sizeEntry() < cap) shown.addEntry(app.name)
        }
        for (app in updatedApps) {
            total++
            if (shown.sizeEntry() < cap) shown.addEntry(app.name)
        }
        if (total == 0) return ""
        val rest = total - shown.sizeEntry()
        return shown.joinEntry("、") +
            if (rest > 0) " 等 $total 个" else ""
    }
}

/**
 * Pure alert detection, split from the store so it can be reasoned
 * about (and unit-tested) without Android storage.
 *
 * Rules the UI/notifier can rely on:
 * - The first snapshot alerts nothing: everything is new to this
 *   install, and claiming the whole catalog just arrived under
 *   every subscription would be a lie (same rule as CatalogDiff).
 * - Only ids the diff actually calls newly added count as new;
 *   an app that merely changed category/author into a subscribed
 *   bucket is not "newly added" and does not alert. That keeps
 *   crawler re-classification from spamming the inbox.
 * - Updated apps alert only for subscriptions with
 *   [CatalogSubscription.notifyUpdates] on.
 * - Result order follows subscription order; apps keep catalog
 *   order. An app matching two subscriptions appears in both
 *   alerts (the user asked for both), but [allAlertedApps]
 *   dedupes for badge counts.
 */
internal object CatalogSubscriptionAlerts {

    internal fun detect(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> {
        // Perf (v10.21.0): only the diff's added /
        // updated ids are ever looked up, so only
        // those are collected instead of the whole
        // catalog (later duplicate id still wins),
        // and a first snapshot / no subscriptions
        // returns before building anything. Same
        // alerts, same order.
        if (diff.isFirstSnapshot ||
            subscriptions.isEmptyEntry()
        ) {
            return emptyListEntry()
        }
        val wanted = hashSetEntry<String>(
            (diff.newlyAddedIds.sizeEntry() +
                diff.updatedIds.sizeEntry()) * 2
        )
        wanted.addAllEntry(diff.newlyAddedIds)
        wanted.addAllEntry(diff.updatedIds)
        val byId = hashMapEntry<String, CatalogApp>(
            wanted.sizeEntry() * 2
        )
        for (app in apps) {
            if (app.id in wanted) byId[app.id] = app
        }
        return detect(subscriptions, byId, diff)
    }

    /**
     * Same detection with a ready id index (v10.11.0):
     * the subscription page replays every stored
     * change entry, and each replay used to rebuild
     * the whole-catalog index. Later duplicate ids
     * win in both index builds, so alerts and order
     * are identical.
     */
    internal fun detect(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> {
        if (diff.isFirstSnapshot || subscriptions.isEmptyEntry()) {
            return emptyListEntry()
        }
        val added = arrayListEntry<CatalogApp>(diff.newlyAddedIds.sizeEntry())
        for (id in diff.newlyAddedIds) {
            byId[id]?.letEntry { added.addEntry(it) }
        }
        val updated = arrayListEntry<CatalogApp>(diff.updatedIds.sizeEntry())
        for (id in diff.updatedIds) {
            byId[id]?.letEntry { updated.addEntry(it) }
        }
        if (added.isEmptyEntry() && updated.isEmptyEntry()) return emptyListEntry()
        val alerts = arrayListEntry<CatalogSubscriptionAlert>(subscriptions.sizeEntry())
        for (sub in subscriptions) {
            val newApps = arrayListEntry<CatalogApp>(added.sizeEntry())
            for (app in added) {
                if (sub.matches(app)) newApps.addEntry(app)
            }
            val updatedApps = arrayListEntry<CatalogApp>(updated.sizeEntry())
            if (sub.notifyUpdates) {
                for (app in updated) {
                    if (sub.matches(app)) updatedApps.addEntry(app)
                }
            }
            val alert = CatalogSubscriptionAlert(
                subscription = sub,
                newApps = newApps,
                updatedApps = updatedApps
            )
            if (!alert.isEmpty) alerts.addEntry(alert)
        }
        return alerts
    }

    /** Same detection from a stored history entry (post-refresh). */
    internal fun detect(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> = detect(
        subscriptions,
        apps,
        entryDiffCatalogSubscriptionAlertsEntry(entry)
    )

    /** Entry detection with a ready id index (v10.11.0). */
    internal fun detect(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> = detect(
        subscriptions,
        byId,
        entryDiffCatalogSubscriptionAlertsEntry(entry)
    )

    private inline fun entryDiff(
        entry: CatalogChangeEntry,
    ): CatalogDiff = catalogDiffEntry(
        newlyAddedIds = entry.addedIds,
        removedIds = entry.removedIds,
        previousCount = entry.previousCount,
        currentCount = entry.currentCount,
        isFirstSnapshot = false,
        updatedIds = entry.updatedIds,
        historyEntry = entry
    )

    /** Every alerted app once, catalog order of first appearance. */
    internal fun allAlertedApps(
        alerts: List<CatalogSubscriptionAlert>,
    ): List<CatalogApp> {
        val seen = hashSetEntry<String>(alerts.sizeEntry() * 2)
        val result = arrayListEntry<CatalogApp>(alerts.sizeEntry())
        for (alert in alerts) {
            // Perf (v6.64.0): newApps + updatedApps
            // copied both lists per alert; walk them
            // in place. Same apps, same order.
            for (app in alert.newApps) {
                if (seen.addEntry(app.id)) result.addEntry(app)
            }
            for (app in alert.updatedApps) {
                if (seen.addEntry(app.id)) result.addEntry(app)
            }
        }
        return result
    }

    /** One headline for a batch, e.g. "你订阅的分类有 3 个新应用". */
    internal fun batchSummary(alerts: List<CatalogSubscriptionAlert>): String {
        if (alerts.isEmptyEntry()) return "订阅的分类和作者没有新应用"
        // Perf (v6.64.0): two sumOf passes; one pass
        // counts both. Same numbers.
        var newCount = 0
        var updatedCount = 0
        for (alert in alerts) {
            newCount += alert.newApps.sizeEntry()
            updatedCount += alert.updatedApps.sizeEntry()
        }
        val parts = arrayListEntry<String>()
        if (newCount > 0) parts.addEntry("$newCount 个新应用")
        if (updatedCount > 0) parts.addEntry("$updatedCount 个更新")
        return "你订阅的分类和作者有${parts.joinEntry("、")}"
    }

private fun entryDiffCatalogSubscriptionAlertsEntry(
        entry: CatalogChangeEntry,
    ): CatalogDiff =
entryDiff(entry)
}

/**
 * Category/author subscriptions, persisted as one JSON string.
 * Included in the whole-store backup as the
 * "catalogSubscriptions" section; importing merges by
 * (kind, normalized value) and never turns an existing
 * subscription's update alerts off, so re-importing an older
 * backup cannot silently downgrade a choice made since.
 */
internal object CatalogSubscriptionStore {
    private const val PREFS = "tuxunopen-catalog-subscriptions"
    private const val KEY = "subscriptions"
    // catalog-sub-cap-1000 (v10.507.0):
    // category+author subs capped at
    // 200 with the cap stated nowhere;
    // a full store made toggle return
    // false and every entry point
    // reported a fake unsubscribe.
    // Cap is 1000 now; MAX_IMPORT is
    // also the read-back parse cap, so
    // it rises to 2000 to never
    // truncate what was stored.
    private const val MAX_SUBSCRIPTIONS = 1000
    private const val MAX_VALUE = 120
    private const val MAX_IMPORT = 2000

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun cleanValue(value: String): String =
        value.trimEntry().takeEntry(MAX_VALUE)

    private inline fun subscriptionToJson(
        sub: CatalogSubscription,
    ): JSONObject = jsonObjectEntry()
        .putEntry("kind", sub.kind.id)
        .putEntry("value", sub.value)
        .putEntry("createdAtMillis", sub.createdAtMillis)
        .putEntry("notifyUpdates", sub.notifyUpdates)
        .putEntry("lastAlertAtMillis", sub.lastAlertAtMillis)

    private inline fun subscriptionFromJson(
        obj: JSONObject,
    ): CatalogSubscription? {
        val kind = CatalogSubscriptionKind.fromId(
            obj.optStringEntry("kind"),
        ) ?: return null
        val value = cleanValueCatalogSubscriptionStoreEntry(obj.optStringEntry("value"))
        if (value.isEmptyEntry()) return null
        return CatalogSubscription(
            kind,
            value,
            // Fail-safe (v10.1.0): a far-future
            // lastAlert would silence update alerts
            // for good; clamp both times to today+2d.
            createdAtMillis = obj.optLongEntry("createdAtMillis")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            notifyUpdates = obj.optBooleanEntry("notifyUpdates"),
            lastAlertAtMillis = obj.optLongEntry("lastAlertAtMillis")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L)
        )
    }

    private inline fun sorted(
        subs: List<CatalogSubscription>,
    ): MutableList<CatalogSubscription> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListEntry(subs)
        list.sortWithEntry(
            catalogSubscriptionComparator
        )
        return list
    }

    private inline fun deduped(
        subs: List<CatalogSubscription>,
    ): List<CatalogSubscription> {
        val byKey = linkedHashMapEntry<String, CatalogSubscription>((subs.sizeEntry() * 2).coerceAtMostEntry(512))
        for (sub in subs) {
            val existing = byKey[sub.key]
            byKey[sub.key] = if (existing == null) {
                sub
            } else {
                // Keep the earliest creation, the latest alert,
                // and update-alerts if either side asked for them.
                existing.copy(
                    // Perf (v6.66.0): listOf +
                    // filter + minOrNull built
                    // lists for two numbers; pick
                    // the earliest positive
                    // directly. Same time.
                    createdAtMillis = runEntry {
                        val a = existing.createdAtMillis
                        val b = sub.createdAtMillis
                        when {
                            a > 0 && b > 0 -> minEntry(a, b)
                            a > 0 -> a
                            b > 0 -> b
                            else -> 0L
                        }
                    },
                    notifyUpdates = existing.notifyUpdates ||
                        sub.notifyUpdates,
                    lastAlertAtMillis = maxEntry(
                        existing.lastAlertAtMillis,
                        sub.lastAlertAtMillis,
                    )
                )
            }
        }
        // Perf (v6.61.0): sort in place, trim in place.
        val list = sorted(arrayListEntry(byKey.valuesEntry()))
        if (list.sizeEntry() > MAX_SUBSCRIPTIONS) {
            list.clearRangeEntry(MAX_SUBSCRIPTIONS, list.sizeEntry())
        }
        return list
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same subscriptions,
    // same order; callers only read the list.
    private class SubsCache(
        val raw: String,
        val day: Long,
        val entries: List<CatalogSubscription>
    )

    @Volatile
    private var subsCache: SubsCache? = null

    private fun loadRaw(context: Context): List<CatalogSubscription> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = subsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            parseJsonArray(jsonArrayEntry(raw))
        } catch (_: Exception) {
            // Corrupt storage must not crash the subscriptions
            // page; the next save rewrites it cleanly.
            emptyListEntry()
        }
        subsCache = SubsCache(raw, day, parsed)
        return parsed
    }

    private inline fun persist(
        context: Context,
        subs: List<CatalogSubscription>,
    ) {
        val capped = dedupedCatalogSubscriptionStoreEntry(subs)
        if (capped.isEmptyEntry()) {
            prefsCatalogSubscriptionStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
            return
        }
        val arr = jsonArrayOfEntry(capped) { subscriptionToJsonCatalogSubscriptionStoreEntry(it) }
        prefsCatalogSubscriptionStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    /** All subscriptions, categories first, then authors, A-Z. */
    fun list(context: Context): List<CatalogSubscription> =
        loadRawCatalogSubscriptionStoreEntry(context)

    fun list(
        context: Context,
        kind: CatalogSubscriptionKind,
    ): List<CatalogSubscription> {
        // Perf (v6.61.0): collect directly.
        val out = arrayListEntry<CatalogSubscription>()
        for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
            if (sub.kind == kind) out.addEntry(sub)
        }
        return out
    }

    fun count(context: Context): Int = loadRawCatalogSubscriptionStoreEntry(context).sizeEntry()

    fun get(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): CatalogSubscription? {
        val key = "${kind.id}:${normalizeSubscriptionValueEntry(value)}"
        return loadRawCatalogSubscriptionStoreEntry(context).firstEntry { it.key == key }
    }

    inline fun isSubscribed(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean = getCatalogSubscriptionStoreEntry(context, kind, value) != null

    /**
     * Subscribe; re-subscribing keeps the original creation time
     * and only ever turns update alerts on, never off. Returns
     * what is stored, or null for a blank value / a full store.
     */
    fun subscribe(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean = false,
        nowMillis: Long = nowMillisEntry(),
    ): CatalogSubscription? {
        val clean = cleanValueCatalogSubscriptionStoreEntry(value)
        if (clean.isEmptyEntry()) return null
        val cur = loadRawCatalogSubscriptionStoreEntry(context)
        val existing = cur.firstEntry {
            it.key == "${kind.id}:${normalizeSubscriptionValueEntry(clean)}"
        }
        if (existing == null && cur.sizeEntry() >= MAX_SUBSCRIPTIONS) {
            return null
        }
        val stored = existing?.copy(
            notifyUpdates = existing.notifyUpdates || notifyUpdates,
        ) ?: CatalogSubscription(
            kind,
            value = clean,
            createdAtMillis = nowMillis,
            notifyUpdates = notifyUpdates
        )
        // Perf (v6.64.0): filter + concat copied the
        // store twice; collect directly, stored last.
        val next = arrayListEntry<CatalogSubscription>(cur.sizeEntry())
        for (entry in cur) {
            if (entry.key != stored.key) next.addEntry(entry)
        }
        next.addEntry(stored)
        persistCatalogSubscriptionStoreEntry(context, next)
        return getCatalogSubscriptionStoreEntry(context, kind, clean)
    }

    fun unsubscribe(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean {
        val key = "${kind.id}:${normalizeSubscriptionValueEntry(value)}"
        val cur = loadRawCatalogSubscriptionStoreEntry(context)
        // Perf (v6.64.0): none{} + filter walked the
        // store twice; one pass collects and flags.
        val next = arrayListEntry<CatalogSubscription>(cur.sizeEntry())
        var found = false
        for (entry in cur) {
            if (entry.key == key) found = true else next.addEntry(entry)
        }
        if (!found) return false
        persistCatalogSubscriptionStoreEntry(context, next)
        return true
    }

    /** Flip one subscription; returns the new subscribed state. */
    internal inline fun toggle(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean = false,
    ): Boolean = if (isSubscribed(context, kind, value)) {
        unsubscribe(context, kind, value)
        false
    } else {
        subscribe(context, kind, value, notifyUpdates) != null
    }

    /** Set the update-alert switch on an existing subscription. */
    internal fun setNotifyUpdates(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean,
    ): CatalogSubscription? {
        val existing = getCatalogSubscriptionStoreEntry(context, kind, value) ?: return null
        val updated = existing.copy(notifyUpdates = notifyUpdates)
        persistCatalogSubscriptionStoreEntry(
            context,
            // Perf (v6.61.0): collect + append directly
            // instead of filter + concat copies.
            runEntry {
                val kept = arrayListEntry<CatalogSubscription>()
                for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
                    if (sub.key != updated.key) kept.addEntry(sub)
                }
                kept.addEntry(updated)
                kept
            }
        )
        return getCatalogSubscriptionStoreEntry(context, kind, value)
    }

    fun clear(context: Context) {
        prefsCatalogSubscriptionStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    /**
     * Write alerts into the unified inbox (kind CATALOG_CHANGE,
     * deduped per subscription + app ids, so re-noticing the same
     * refresh never re-badges) and stamp lastAlertAtMillis.
     * Returns how many inbox entries were written/updated.
     * The notifyCatalogChanges switch gates the caller, not this
     * store, same as NotificationInboxStore's own writers.
     */
    internal fun recordAlerts(
        context: Context,
        alerts: List<CatalogSubscriptionAlert>,
        nowMillis: Long = nowMillisEntry(),
    ): Int {
        // Perf (v6.61.0): collect real alerts and the
        // alerted keys in the same pass; ids collect
        // and sort in place. Same alerts and keys.
        val real = arrayListEntry<CatalogSubscriptionAlert>(alerts.sizeEntry())
        val alertedKeys = hashSetEntry<String>(alerts.sizeEntry() * 2)
        for (alert in alerts) {
            if (!alert.isEmpty) {
                real.addEntry(alert)
                alertedKeys.addEntry(alert.subscription.key)
            }
        }
        if (real.isEmptyEntry()) return 0
        var written = 0
        for (alert in real) {
            val ids = arrayListEntry<String>(
                alert.newApps.sizeEntry() + alert.updatedApps.sizeEntry()
            )
            for (app in alert.newApps) ids.addEntry(app.id)
            for (app in alert.updatedApps) ids.addEntry(app.id)
            ids.sortEntry()
            val entry = NotificationInboxStore.addNotificationInboxStoreEntry(
                context = context,
                kind = SharedInboxKindCatalogChange,
                title = alert.summary(),
                body = alert.appNamesLine() +
                    "。点开可以看详情，再决定装不装。",
                appId = alert.newApps.firstDirectOrNull()?.id
                    ?: alert.updatedApps.firstDirectOrNull()?.id,
                dedupeKey = "subscription:" +
                    alert.subscription.key + ":" +
                    ids.joinEntry(","),
                nowMillis = nowMillis
            )
            if (entry != null) written++
        }
        // Perf (v6.61.0): stamp alerted subs directly
        // instead of map-copying the whole list.
        val stamped = arrayListEntry<CatalogSubscription>()
        for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
            stamped.addEntry(
                if (sub.key in alertedKeys) {
                    sub.copy(lastAlertAtMillis = nowMillis)
                } else {
                    sub
                }
            )
        }
        persistCatalogSubscriptionStoreEntry(context, stamped)
        return written
    }

    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { subscriptionToJsonCatalogSubscriptionStoreEntry(it) }
        return arr
    }

    /** Tolerant parse: junk rows dropped, duplicates merged. */
    internal fun parseJsonArray(
        arr: JSONArray?,
    ): List<CatalogSubscription> {
        if (arr == null) return emptyListEntry()
        val parsed = arrayListEntry<CatalogSubscription>()
        for (i in 0 until minEntry(arr.lengthEntry(), MAX_IMPORT)) {
            val obj = arr.optJSONObjectEntry(i) ?: continue
            subscriptionFromJson(obj)?.letEntry { parsed.addEntry(it) }
        }
        return dedupedCatalogSubscriptionStoreEntry(parsed)
    }

    /**
     * Merge imported subscriptions (backup restore). Returns how
     * many were new. Existing ones keep their creation time and
     * only gain update alerts, never lose them.
     */
    internal fun mergeImported(
        context: Context,
        imported: List<CatalogSubscription>,
    ): Int {
        if (imported.isEmptyEntry()) return 0
        // Perf (v6.64.0): map + toSet + concat + count
        // copied the store four times; collect the
        // keys, the merged list and the new count
        // directly. Same merge, same return.
        val before = hashSetEntry<String>()
        val merged = arrayListEntry<CatalogSubscription>()
        for (entry in loadRawCatalogSubscriptionStoreEntry(context)) {
            before.addEntry(entry.key)
            merged.addEntry(entry)
        }
        merged.addAllEntry(imported)
        persistCatalogSubscriptionStoreEntry(context, merged)
        var fresh = 0
        for (entry in loadRawCatalogSubscriptionStoreEntry(context)) {
            if (entry.key !in before) fresh++
        }
        return fresh
    }

private fun subscriptionToJsonCatalogSubscriptionStoreEntry(
        sub: CatalogSubscription,
    ): JSONObject =
subscriptionToJson(sub)

private fun prefsCatalogSubscriptionStoreEntry(context: Context) =
prefs(context)

private fun persistCatalogSubscriptionStoreEntry(
        context: Context,
        subs: List<CatalogSubscription>,
    ) =
persist(context = context, subs = subs)

private fun loadRawCatalogSubscriptionStoreEntry(context: Context): List<CatalogSubscription> =
loadRaw(context)

private fun dedupedCatalogSubscriptionStoreEntry(
        subs: List<CatalogSubscription>,
    ): List<CatalogSubscription> =
deduped(subs)

private fun cleanValueCatalogSubscriptionStoreEntry(value: String): String =
cleanValue(value)

fun getCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): CatalogSubscription? =
get(context = context, kind = kind, value = value)
}

// ---------------------------------------------------------------------
// 性能审计：启动 / 目录加载耗时记录
// (performance audit: startup / catalog-load timing records)
// ---------------------------------------------------------------------

/** What one performance sample timed. */
enum class PerfEventKind(
val id: String,
val label: String,
/** Plain-language note on what the number covers. */
val description: String,
/**
* Reference line for the audit page's verdict, milliseconds.
* A yardstick for spotting regressions on the same phone, not
* a promise: a slow network legitimately blows past the
* network-fetch line, which is why [PerfSample.ok]/detail are
* recorded alongside instead of the verdict hiding them.
*/
internal val referenceMillis: Long,
) {
APP_START(
"app-start", "启动到首帧",
"从进程启动到第一帧画出来，含目录本地加载",
1_500L,
),
CATALOG_LOCAL_LOAD(
"catalog-local-load", "目录本地加载",
"读缓存或包内兜底目录并解析，不联网",
300L,
),
CATALOG_NETWORK_FETCH(
"catalog-network-fetch", "目录联网刷新",
"拉最新目录到解析完成，含网络等待",
5_000L,
),
CATALOG_PARSE(
"catalog-parse", "目录解析",
"只算把目录 JSON 解析成应用列表这一步",
200L,
);

companion object {
/** Unknown/blank ids (future kinds) = null. */
fun fromId(id: String?): PerfEventKind? {
    // Perf (v6.43.0): normalize once,
    // not once per enum entry.
    val wanted = id?.trimEntry()?.lowercaseEntry()
    return entries.firstEntry {
        it.id == wanted
    }
}
}
}

/**
* One timing record. [detail] is a short honest qualifier the
* caller supplies ("缓存", "包内兜底", "官方源", "jsDelivr 镜像",
* "冷启动"…) so samples from different paths are never averaged
* together blindly; [appCount] is the catalog size the timing was
* measured against (-1 = not applicable/unknown); [ok] is false
* when the timed work failed, and failed samples stay in the
* record (a fetch that times out at 15s is exactly what an audit
* should show), counted separately in summaries.
*/
@Immutable
data class PerfSample(
val kind: PerfEventKind,
internal val durationMillis: Long,
internal val timeMillis: Long = 0L,
val detail: String = "",
val appCount: Int = -1,
val ok: Boolean = true,
) {
/** "目录本地加载 128 ms（缓存，46 个应用）" */
fun summaryLine(): String {
val parts = arrayListEntry<String>()
if (detail.isNotBlankEntry()) parts.addEntry(detail)
if (appCount >= 0) parts.addEntry("$appCount 个应用")
if (!ok) parts.addEntry("失败")
return "${kind.label} ${formatPerfMillisEntry(durationMillis)}" +
if (parts.isEmptyEntry()) {
""
} else {
"（${parts.joinEntry("，")}）"
}
}
}

// Perf (v10.36.0): perf labels render per sample row
// and per recomposition; remember each once
// computed, bounded with a clear past 2048.
private val formatPerfMillisCache =
    ConcurrentHashMap<Long, String>(2048)

private inline fun formatPerfMillis(millis: Long): String {
    formatPerfMillisCache[millis]?.letEntry { return it }
    val label = formatPerfMillisRaw(millis)
    if (formatPerfMillisCache.sizeEntry() > 2048) {
        formatPerfMillisCache.clearEntry()
    }
    formatPerfMillisCache[millis] = label
    return label
}

/** 128 -> "128 ms", 1520 -> "1.5 秒", 65000 -> "65 秒". */
private fun formatPerfMillisRaw(millis: Long): String = when {
millis < 0 -> "未知"
millis < 1_000 -> "$millis ms"
millis < 10_000 -> formatFixedEntry(millis / 1000.0, 1) + " 秒"
else -> "${millis / 1000} 秒"
}

/**
* Aggregates for one kind, successful samples only (failures are
* [failureCount], never averaged in as if they were slow
* successes). Percentiles are nearest-rank over the stored
* samples; with a handful of samples they are indicative, and
* [sampleCount] is always shown next to them so nobody mistakes
* three samples for a benchmark.
*/
@Immutable
data class PerfKindSummary(
val kind: PerfEventKind,
internal val sampleCount: Int,
internal val failureCount: Int,
internal val lastMillis: Long?,
internal val lastAtMillis: Long,
internal val averageMillis: Long?,
internal val medianMillis: Long?,
internal val p95Millis: Long?,
internal val minMillis: Long?,
internal val maxMillis: Long?,
/**
* Recent-vs-earlier average change, percent: negative means
* getting faster. Null until both windows have samples.
*/
internal val trendPercent: Int?,
) {
val isEmpty get() = sampleCount == 0 && failureCount == 0

/** True when the median sits within the reference line. */
val withinReference: Boolean?
get() = medianMillis?.letEntry { it <= kind.referenceMillis}

/** Plain verdict; says "还没记录" instead of inventing one. */
fun verdict(): String {
if (isEmpty) return "还没记录过"
if (sampleCount == 0) return "只有失败记录（$failureCount 次）"
val median = medianMillis?: return "还没记录过"
val base = if (median <= kind.referenceMillis) {
"中位 ${formatPerfMillisEntry(median)}，在参考线内"
} else {
"中位 ${formatPerfMillisEntry(median)}，超过参考线 " +
formatPerfMillisEntry(kind.referenceMillis)
}
val trend = trendPercent?.letEntry {
when {
it <= -10 -> "，最近变快了"
it >= 10 -> "，最近变慢了"
else -> "，最近基本稳定"
}
}?: ""
val failures = if (failureCount > 0) {
"，失败 $failureCount 次"
} else {
""
}
return base + trend + failures
}
}

/** Whole-audit snapshot for the performance page / export text. */
@Immutable
data class PerfAuditReport(
internal val generatedAtMillis: Long,
val summaries: List<PerfKindSummary>,
internal val recentSamples: List<PerfSample>,
) {
// Slim (v6.10.0): each total rescanned the summaries;
// one lazy pass now serves both, numbers unchanged.
private val totals: IntArray by lazy {
val out = intArrayEntry(2)
for (summary in summaries) {
out[0] += summary.sampleCount
out[1] += summary.failureCount
}
out
}
val totalSamples get() = totals[0]
val totalFailures get() = totals[1]
val isEmpty get() = totalSamples == 0 && totalFailures == 0

/**
* Shareable plain-text report. Contains timings and catalog
* sizes only — no app names, no account or device identifiers
* — so it is safe to paste into a bug report as-is.
*/
fun toShareText(): String {
val sb = StringBuilder()
sb.appendLineEntry("TuxunOpen 性能审计（${formatDateTimeEntry(generatedAtMillis)}）")
if (isEmpty) {
sb.appendLineEntry("还没有耗时记录。用几次商店、刷新几次目录后再看。")
return sb.toStringEntry().trimEndEntry()
}
sb.appendLineEntry(
"共 $totalSamples 条成功记录" +
if (totalFailures > 0) {
"，$totalFailures 条失败记录"
} else {
""
} + "。参考线只是同机对比的尺子，不是承诺。"
)
for (summary in summaries) {
sb.appendLineEntry()
sb.appendLineEntry("${summary.kind.description}")
sb.appendLineEntry(summary.verdict())
if (summary.sampleCount > 0) {
sb.appendLineEntry(
"样本 ${summary.sampleCount} 条 · " +
"最近 ${formatPerfMillisEntry(summary.lastMillis?: -1)} · " +
"平均 ${formatPerfMillisEntry(summary.averageMillis?: -1)} · " +
"最快 ${formatPerfMillisEntry(summary.minMillis?: -1)} · " +
"最慢 ${formatPerfMillisEntry(summary.maxMillis?: -1)}"
)
}
}
if (recentSamples.isNotEmptyEntry()) {
sb.appendLineEntry()
sb.appendLineEntry("最近记录：")
for (sample in recentSamples) {
sb.appendLineEntry(
"- ${formatDateTimeEntry(sample.timeMillis)} " +
sample.summaryLine()
)
}
}
return sb.toStringEntry().trimEndEntry()
}
}

/**
* Performance samples, persisted as one JSON string, newest
* first, capped. Deliberately NOT in the whole-store backup (see
* file header): timings describe this phone and network.
*
* Recording is cheap and failure-proof by contract: [record]
* swallows storage errors, because a timing hook must never break
* the startup or catalog load it is measuring.
*/
internal object PerfAuditStore {
private const val PREFS = "tuxunopen-perf-audit"
private const val KEY = "samples"
private const val MAX_SAMPLES = 200
private const val MAX_DETAIL = 60

/** Sanity cap: a sample past an hour is a bug, not a timing. */
private const val MAX_DURATION_MILLIS = 3_600_000L

private fun prefs(context: Context) =
context.cachedPrefsEntry(PREFS)

private fun sampleToJson(sample: PerfSample): JSONObject =
jsonObjectEntry()
.putEntry("kind", sample.kind.id)
.putEntry("durationMillis", sample.durationMillis)
.putEntry("timeMillis", sample.timeMillis)
.putEntry("detail", sample.detail)
.putEntry("appCount", sample.appCount)
.putEntry("ok", sample.ok)

private fun sampleFromJson(obj: JSONObject): PerfSample? {
val kind = PerfEventKind.fromId(obj.optStringEntry("kind"))
?: return null
val duration = obj.optLongEntry("durationMillis", -1L)
val time = obj.optLongEntry("timeMillis")
// Fail-safe (v10.1.0): far-future samples would
// pin atop the newest-first list forever.
if (duration!in 0..MAX_DURATION_MILLIS || time <= 0 ||
time > nowMillisEntry() + 172_800_000L) {
return null
}
return perfSampleEntry(
kind,
durationMillis = duration,
timeMillis = time,
detail = obj.optStringEntry("detail").trimEntry().takeEntry(MAX_DETAIL),
appCount = obj.optIntEntry("appCount", -1)
.coerceInEntry(-1, 1_000_000),
ok = obj.optBooleanEntry("ok", true)
)
}

// Perf (v10.19.0): raw+day parse cache, same
// shape as FavoriteGroups. Same samples, same
// order; callers only read the list.
private class SamplesCache(
val raw: String,
val day: Long,
val entries: List<PerfSample>
)

@Volatile
private var samplesCache: SamplesCache? = null

private fun loadRaw(context: Context): List<PerfSample> {
val raw = prefs(context).getStringEntry(KEY, "")?: ""
if (raw.isBlankEntry()) return emptyListEntry()
val day = todayEpochDayEntry()
val cached = samplesCache
if (cached != null && cached.raw == raw &&
cached.day == day
) {
return cached.entries
}
val parsed = try {
val arr = jsonArrayEntry(raw)
// Perf (v6.61.0): collect once, sort in place
// (stable), trim. Same samples.
val list = arrayListEntry<PerfSample>()
// Fail-safe (v10.0.0): stored samples are
// newest-first and capped at 200 on write;
// scan at most 1000 instead of sorting a
// corrupt giant array whole.
for (i in 0 until minEntry(arr.lengthEntry(), 1000)) {
val sample = arr.optJSONObjectEntry(i)
?.letEntry { sampleFromJson(it)}
if (sample != null) list.addEntry(sample)
}
list.sortByLongDescendingEntry { it.timeMillis}
if (list.sizeEntry() > MAX_SAMPLES) {
list.clearRangeEntry(MAX_SAMPLES, list.sizeEntry())
}
list
} catch (_: Exception) {
emptyListEntry()
}
samplesCache = SamplesCache(raw, day, parsed)
return parsed
}

private fun persist(context: Context, samples: List<PerfSample>) {
// Perf (v6.61.0): one copy, sorted in place,
// trimmed; caller's list untouched.
val capped = arrayListEntry(samples)
capped.sortByLongDescendingEntry { it.timeMillis}
if (capped.sizeEntry() > MAX_SAMPLES) {
capped.clearRangeEntry(MAX_SAMPLES, capped.sizeEntry())
}
if (capped.isEmptyEntry()) {
prefsPerfAuditStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
return
}
val arr = jsonArrayOfEntry(capped) { sampleToJson(it) }
prefsPerfAuditStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
}

/**
* Record one sample; returns what was stored, or null when
* the duration is implausible or storage failed. Never throws.
*/
fun record(
context: Context,
kind: PerfEventKind,
durationMillis: Long,
detail: String = "",
appCount: Int = -1,
ok: Boolean = true,
nowMillis: Long = nowMillisEntry(),
): PerfSample? {
if (durationMillis!in 0..MAX_DURATION_MILLIS) return null
val sample = perfSampleEntry(
kind,
durationMillis,
timeMillis = nowMillis,
detail = detail.trimEntry().takeEntry(MAX_DETAIL),
appCount = appCount.coerceInEntry(-1, 1_000_000),
ok = ok
)
return try {
persist(context, listOfEntry(sample) + loadRawPerfAuditStoreEntry(context))
sample
} catch (_: Exception) {
null
}
}

/** Samples newest first, optionally one kind. */
fun list(
context: Context,
kind: PerfEventKind? = null,
limit: Int = MAX_SAMPLES,
): List<PerfSample> {
if (limit <= 0) return emptyListEntry()
// Perf (v6.61.0): one pass, stop at the limit.
val out = arrayListEntry<PerfSample>()
for (sample in loadRawPerfAuditStoreEntry(context)) {
if (kind != null && sample.kind != kind) continue
out.addEntry(sample)
if (out.sizeEntry() >= limit) break
}
return out
}

fun count(context: Context, kind: PerfEventKind? = null): Int =
list(context, kind).sizeEntry()

fun latest(
context: Context,
kind: PerfEventKind,
): PerfSample? = list(context, kind, limit = 1).firstDirectOrNull()

fun clear(context: Context) {
prefsPerfAuditStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
}

/**
* Time [block] with a monotonic clock and record the sample,
* success or failure; the block's result/exception passes
* through untouched. [detail]/[appCount] are evaluated after
* the block so callers can report what actually happened
* (which source served, how many apps) instead of guessing
* before the work runs.
*/
inline fun <T> measure(
context: Context,
kind: PerfEventKind,
detail: () -> String = { ""},
appCount: () -> Int = { -1},
block: () -> T,
): T {
val started = elapsedRealtimeEntry()
var ok = true
try {
return block()
} catch (e: Throwable) {
ok = false
throw e
} finally {
recordPerfAuditStoreEntry(
context,
kind,
durationMillis =
elapsedRealtimeEntry() - started,
detail = runCatching { detail()}.getOrDefaultEntry(""),
appCount = runCatching { appCount()}
.getOrDefaultEntry(-1),
ok = ok
)
}
}

private fun percentile(sortedAsc: List<Long>, fraction: Double): Long {
val rank = ceil(fraction * sortedAsc.sizeEntry()).toIntEntry()
.coerceInEntry(1, sortedAsc.sizeEntry())
return sortedAsc[rank - 1]
}

/** Aggregate one kind from stored samples. Pure given samples. */
fun summarize(
kind: PerfEventKind,
samples: List<PerfSample>,
): PerfKindSummary {
// Perf (v6.61.0): filter + sort + filter + map +
// sorted + take/drop + map/average walked the
// samples many times; collect once, sort in
// place, derive ok/durations in one pass and
// average by index. Same summary numbers.
val mine = arrayListEntry<PerfSample>(samples.sizeEntry())
for (sample in samples) {
if (sample.kind == kind) mine.addEntry(sample)
}
mine.sortByLongDescendingEntry { it.timeMillis}
val okSamples = arrayListEntry<PerfSample>(mine.sizeEntry())
val durations = arrayListEntry<Long>(mine.sizeEntry())
for (sample in mine) {
if (sample.ok) {
okSamples.addEntry(sample)
durations.addEntry(sample.durationMillis)
}
}
durations.sortEntry()
// Trend: newest half (at most 10) vs the half before it.
val recentSize = minEntry(10, okSamples.sizeEntry())
val earlierSize = minEntry(10, okSamples.sizeEntry() - recentSize)
val trend = if (recentSize >= 3 && earlierSize >= 3) {
var recentSum = 0.0
for (i in 0 until recentSize) {
recentSum += okSamples[i].durationMillis
}
val recentAvg = recentSum / recentSize
var earlierSum = 0.0
for (i in recentSize until recentSize + earlierSize) {
earlierSum += okSamples[i].durationMillis
}
val earlierAvg = earlierSum / earlierSize
if (earlierAvg > 0) {
((recentAvg - earlierAvg) / earlierAvg * 100)
.toIntEntry()
} else {
null
}
} else {
null
}
return PerfKindSummary(
kind,
sampleCount = okSamples.sizeEntry(),
failureCount = mine.sizeEntry() - okSamples.sizeEntry(),
lastMillis = okSamples.firstDirectOrNull()?.durationMillis,
lastAtMillis = mine.firstDirectOrNull()?.timeMillis?: 0L,
averageMillis = if (durations.isEmptyEntry()) {
null
} else {
// Same accumulation order as average().
var sum = 0.0
for (value in durations) sum += value
(sum / durations.sizeEntry()).toLongEntry()
},
medianMillis = durations.takeIfEntry { it.isNotEmptyEntry()}
?.letEntry { percentilePerfAuditStoreEntry(it, 0.5)},
p95Millis = durations.takeIfEntry { it.isNotEmptyEntry()}
?.letEntry { percentilePerfAuditStoreEntry(it, 0.95)},
minMillis = durations.firstDirectOrNull(),
maxMillis = durations.lastDirectOrNull(),
trendPercent = trend
)
}

fun summary(
context: Context,
kind: PerfEventKind,
): PerfKindSummary = summarizePerfAuditStoreEntry(kind, loadRawPerfAuditStoreEntry(context))

/** Every kind's summary (empty kinds included, honestly). */
fun summaries(context: Context): List<PerfKindSummary> {
val samples = loadRawPerfAuditStoreEntry(context)
// Perf (v6.66.0): map lambda pass; collect
// the summaries directly. Same list.
val out = arrayListEntry<PerfKindSummary>(PerfEventKind.entries.sizeEntry())
for (kind in PerfEventKind.entries) {
out.addEntry(summarizePerfAuditStoreEntry(kind, samples))
}
return out
}

fun report(
context: Context,
recentLimit: Int = 10,
nowMillis: Long = nowMillisEntry(),
): PerfAuditReport {
val samples = loadRawPerfAuditStoreEntry(context)
return PerfAuditReport(
generatedAtMillis = nowMillis,
// Perf (v6.66.0): map lambda pass; collect
// the summaries directly. Same list.
summaries = runEntry {
val out = arrayListEntry<PerfKindSummary>(PerfEventKind.entries.sizeEntry())
for (kind in PerfEventKind.entries) {
out.addEntry(summarizePerfAuditStoreEntry(kind, samples))
}
out
},
recentSamples = samples.takeEntry(recentLimit.coerceAtLeastEntry(0))
)
}

private fun prefsPerfAuditStoreEntry(context: Context) =
prefs(context)

private fun percentilePerfAuditStoreEntry(sortedAsc: List<Long>, fraction: Double): Long =
percentile(sortedAsc, fraction)

private fun loadRawPerfAuditStoreEntry(context: Context): List<PerfSample> =
loadRaw(context)

private fun summarizePerfAuditStoreEntry(
kind: PerfEventKind,
samples: List<PerfSample>,
): PerfKindSummary =
summarize(kind = kind, samples = samples)

fun recordPerfAuditStoreEntry(
context: Context,
kind: PerfEventKind,
durationMillis: Long,
detail: String = "",
appCount: Int = -1,
ok: Boolean = true,
nowMillis: Long = nowMillisEntry(),
): PerfSample? =
record(context, kind = kind, durationMillis = durationMillis, detail = detail, appCount = appCount, ok = ok, nowMillis = nowMillis)
}

/**
* Startup stopwatch. [markProcessStart] is called as early as the
* UI layer can (Application/Activity creation); [recordFirstFrame]
* when the first frame is on screen. The gap is an honest
* "from where we could first observe to first frame" — it does
* not claim to include process fork / class loading before the
* mark, and the detail string says so. One sample per process:
* re-marking after a record is ignored so configuration changes
* do not mint extra "startups".
*/
internal object PerfStartupTracker {
@Volatile
private var startElapsedRealtime = -1L

@Volatile
private var recorded = false

fun markProcessStart() {
if (startElapsedRealtime < 0) {
startElapsedRealtime = elapsedRealtimeEntry()
}
}

/** Milliseconds since the start mark; -1 when never marked. */
private fun elapsedSinceStartMillis(): Long =
if (startElapsedRealtime < 0) {
-1L
} else {
elapsedRealtimeEntry() - startElapsedRealtime
}

/**
* Record the startup sample once. Returns the sample, or
* null when unmarked / already recorded / storage failed.
*/
fun recordFirstFrame(
context: Context,
appCount: Int = -1,
detail: String = "冷启动（进程标记到首帧）",
): PerfSample? {
val elapsed = elapsedSinceStartMillis()
if (elapsed < 0 || recorded) return null
recorded = true
return PerfAuditStore.recordPerfAuditStoreEntry(
context = context,
kind = SharedPerfEventKindAppStart,
durationMillis = elapsed,
detail = detail,
appCount = appCount,
ok = true
)
}
}

// ---------------------------------------------------------------------
// 分享卡数据 (share-card data for detail image export)
// ---------------------------------------------------------------------

/** One label/value row on the card, display-ready. */
@Immutable
data class ShareCardFact(val label: String, val value: String)

/**
* Everything the detail page needs to render one app's share-card
* image, pre-digested from the catalog so the renderer only draws:
* title/intro/author, fact rows, badges, icon + screenshot URLs,
* and the official link. Only facts the catalog actually carries
* appear; unknown size/stars/quality produce no row and no badge,
* never a guessed zero. [personalLine] is non-null only when the
* caller explicitly opted to include the user's own rating/note.
*/
@Immutable
data class AppShareCard(
val appId: String,
internal val title: String,
val intro: String,
val author: String,
val category: String,
val iconUrl: String?,
internal val screenshotUrl: String?,
val badges: List<String>,
internal val facts: List<ShareCardFact>,
internal val officialUrl: String?,
internal val sourceLabel: String,
val isExternal: Boolean,
internal val personalLine: String? = null,
internal val footer: String = AppShareCards.FOOTER,
) {
/** Suggested PNG file name, filesystem-safe, e.g. share-foo.png. */
val imageFileName
get() = "tuxunopen-share-" +
// Cap (v10.30.0): a pathological id must
// not push the share-card file name past
// filesystem limits; real ids are short.
appId.replaceFileUnsafeEntry('-')
.takeEntry(100) + ".png"

/**
* Caption text to send alongside the card image: the same
* facts in plain text, so the share still makes sense where
* the image is stripped or unreadable.
*/
fun shareText(): String {
val sb = StringBuilder()
sb.appendLineEntry("$intro")
sb.appendLineEntry("作者：$author · 分类：$category")
for (fact in facts) {
sb.appendLineEntry("${fact.label}：${fact.value}")
}
personalLine?.letEntry { sb.appendLineEntry(it)}
sb.appendLineEntry()
if (isExternal) {
sb.appendLineEntry(
"这个应用在 TuxunOpen 里是官方外链收录，" +
"点官方链接自己下载。"
)
} else {
sb.appendLineEntry("在 TuxunOpen 图寻开源商店里可以直接下载。")
}
officialUrl?.letEntry { sb.appendLineEntry("官方链接：$it")}
sb.appendEntry(footer)
return sb.toStringEntry()
}

/** Markdown variant for notes/blogs; image stays separate. */
fun markdown(): String {
val sb = StringBuilder()
sb.appendLineEntry("## $title")
sb.appendLineEntry()
sb.appendLineEntry(intro)
sb.appendLineEntry()
sb.appendLineEntry("- 作者：$author")
sb.appendLineEntry("- 分类：$category")
for (fact in facts) {
sb.appendLineEntry("- ${fact.label}：${fact.value}")
}
personalLine?.letEntry { sb.appendLineEntry("- $it")}
officialUrl?.letEntry { sb.appendLineEntry("- 官方链接：$it")}
sb.appendLineEntry()
sb.appendEntry(footer)
return sb.toStringEntry()
}

/** Machine-readable form of exactly what the card shows. */
fun toJson(): JSONObject {
val factsArr = jsonArrayOfEntry(facts) { fact ->
jsonObjectEntry()
.putEntry("label", fact.label)
.putEntry("value", fact.value)
}
return jsonObjectEntry()
.putEntry("type", "tuxunopen-share-card")
.putEntry("appId", appId)
.putEntry("title", title)
.putEntry("intro", intro)
.putEntry("author", author)
.putEntry("category", category)
.putEntry("iconUrl", iconUrl?: SharedJsonNull)
.putEntry("screenshotUrl", screenshotUrl?: SharedJsonNull)
.putEntry("badges", jsonArrayEntry(badges))
.putEntry("facts", factsArr)
.putEntry("officialUrl", officialUrl?: SharedJsonNull)
.putEntry("sourceLabel", sourceLabel)
.putEntry("isExternal", isExternal)
.putEntry("personalLine", personalLine?: SharedJsonNull)
.putEntry("footer", footer)
}
}

/**
* Builds [AppShareCard]s from catalog entries. Privacy rule, same
* as the personal-notes store: the user's rating/note is local
* only and enters a card solely via [includePersonal] = true,
* which the UI must tie to an explicit user choice on the share
* sheet — never a default.
*/
object AppShareCards {
const val FOOTER =
"—— 来自 TuxunOpen 图寻开源商店（GitHub 与 F-Droid 开源 App 精选）"

/** Official link, same derivation as the v0.9.0 text share. */
fun officialUrl(app: CatalogApp): String? =
app.sourceUrl?.takeIfEntry { it.isNotBlankEntry()}
?: app.sourceRepo?.takeIfEntry { it.isNotBlankEntry()}
?.letEntry { "https://github.com/$it"}

private fun badges(app: CatalogApp): List<String> {
val result = arrayListEntry<String>()
result.addEntry(app.sourceLabel)
if (app.isExternal) result.addEntry("官方外链")
if (app.featured) result.addEntry("精选")
if (app.origin == "auto") result.addEntry("自动发现")
if (app.stale) result.addEntry("可能停更")
return result
}

private fun facts(
app: CatalogApp,
installed: InstalledInfo?,
): List<ShareCardFact> {
val result = arrayListEntry<ShareCardFact>()
val version = app.versionName.ifBlankDirect { app.version}
if (version.isNotBlankEntry()) {
result.addEntry(shareCardFactEntry("版本", version))
}
if (app.apkSize > 0) {
result.addEntry(
shareCardFactEntry("安装包", formatSizeEntry(app.apkSize))
)
}
if (!app.publishedAt.isNullOrBlankEntry()) {
result.addEntry(
shareCardFactEntry(
"更新",
"${formatAgeEntry(app.publishedAt)}" +
"（${formatDateEntry(app.publishedAt)}）",
)
)
}
val license = when {
app.licenseName.isNotBlankEntry() &&
app.license.isNotBlankEntry() &&
app.license!= app.licenseName ->
"${app.licenseName}（${app.license}）"
app.licenseName.isNotBlankEntry() -> app.licenseName
else -> app.license
}
if (license.isNotBlankEntry()) {
result.addEntry(shareCardFactEntry("许可证", license))
}
app.stars?.letEntry {
result.addEntry(shareCardFactEntry("GitHub 星标", formatStarsEntry(it)))
}
if (app.quality >= 0) {
// Quality is record completeness, and the card says
// so instead of dressing it up as an app rating.
result.addEntry(
shareCardFactEntry(
"资料完整度",
"${app.quality} 分（看资料齐不齐）",
)
)
}
if (app.packageName.isNotBlankEntry()) {
result.addEntry(shareCardFactEntry("包名", app.packageName))
}
installed?.versionName?.takeIfEntry { it.isNotBlankEntry()}?.letEntry {
result.addEntry(shareCardFactEntry("我装的版本", it))
}
return result
}

// Perf (v10.39.0): rating stars are a 0..5
// fixed domain; constants for the normal range,
// the old repeat for anything outside it.
private inline fun ratingStars(rating: Int): String = when (rating) {
    0 -> ""
    1 -> "★"
    2 -> "★★"
    3 -> "★★★"
    4 -> "★★★★"
    5 -> "★★★★★"
    else -> "★".repeatEntry(rating)
}

private fun personalLine(
context: Context,
app: CatalogApp,
): String? {
val note = PersonalNotesStore.getPersonalNotesStoreEntry(context, app.id)
?: return null
if (note.isEmpty) return null
val parts = arrayListEntry<String>()
if (note.hasRating) {
parts.addEntry(
"我的评分：${ratingStars(note.rating)}" +
"（${personalRatingLabel(note.rating)}）"
)
}
if (note.hasNote) {
parts.addEntry("我的笔记：${note.note.trimEntry().takeEntry(120)}")
}
return parts.joinEntry(" · ").ifBlankOrNullDirect()
}

/**
* Card for [app]. [installed] adds an "我装的版本" row when
* given; [includePersonal] folds in the user's rating/note
* and therefore needs [context] — without one it is ignored
* rather than guessed.
*/
fun build(
app: CatalogApp,
context: Context? = null,
installed: InstalledInfo? = null,
includePersonal: Boolean = false,
): AppShareCard = AppShareCard(
appId = app.id,
title = app.name,
intro = app.intro.ifBlankDirect { app.description}
.trimEntry().takeEntry(200),
author = app.author,
category = app.category,
iconUrl = app.iconUrl?.takeIfEntry { it.isNotBlankEntry()},
screenshotUrl = app.screenshots
.firstOrNullEntry { it.isNotBlankEntry()},
badges = badges(app),
facts = facts(app, installed),
officialUrl = officialUrl(app),
sourceLabel = app.sourceLabel,
isExternal = app.isExternal,
personalLine = if (includePersonal && context!= null) {
personalLine(context, app)
} else {
null
}
)

}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val catalogSubscriptionComparator:
    Comparator<CatalogSubscription> =
    compareBy<CatalogSubscription> { it.kind.ordinalEntry() }
        .thenBy(SharedCaseInsensitiveOrder) { it.value }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun perfSampleDirect(
    kind: PerfEventKind,
    durationMillis: Long,
    timeMillis: Long = 0L,
    detail: String = "",
    appCount: Int = -1,
    ok: Boolean = true,
): PerfSample = PerfSample(kind, durationMillis, timeMillis, detail, appCount, ok)

private inline fun shareCardFactDirect(
    label: String,
    value: String,
): ShareCardFact = ShareCardFact(label, value)

private inline fun normalizeSubscriptionValueDirect(value: String): String =
    normalizeSubscriptionValue(value)

internal inline fun formatPerfMillisDirect(millis: Long): String =
    formatPerfMillis(millis)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions, apps = apps, diff = diff)

internal inline fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions, apps = apps, entry = entry)

internal inline fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions, byId = byId, diff = diff)

internal inline fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions, byId = byId, entry = entry)

internal inline fun CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context: Context): List<CatalogSubscription> =
    list(context = context)

internal inline fun CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
    ): List<CatalogSubscription> =
    list(context = context, kind = kind)

internal inline fun CatalogSubscriptionStore.toggleCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean = false,
    ): Boolean =
    toggle(context, kind = kind, value = value, notifyUpdates = notifyUpdates)

internal inline fun CatalogSubscriptionStore.setNotifyUpdatesCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean,
    ): CatalogSubscription? =
    setNotifyUpdates(context, kind, value, notifyUpdates)

internal inline fun CatalogSubscriptionStore.clearCatalogSubscriptionStoreEntry(context: Context) =
    clear(context = context)

// orphan-subscriptions (v10.342.0): plain
// (non-inline) entry so subscription
// management can drop one author sub whose
// author left the catalog.
internal fun CatalogSubscriptionStore.unsubscribeCatalogSubscriptionStoreEntry(
    context: Context,
    kind: CatalogSubscriptionKind,
    value: String,
): Boolean = unsubscribe(context, kind, value)

internal inline fun CatalogSubscriptionStore.recordAlertsCatalogSubscriptionStoreEntry(
        context: Context,
        alerts: List<CatalogSubscriptionAlert>,
        nowMillis: Long = nowMillisEntry(),
    ): Int =
    recordAlerts(context, alerts, nowMillis)

internal inline fun CatalogSubscriptionStore.exportJsonArrayCatalogSubscriptionStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun CatalogSubscriptionStore.parseJsonArrayCatalogSubscriptionStoreEntry(
        arr: JSONArray?,
    ): List<CatalogSubscription> =
    parseJsonArray(arr)

internal inline fun CatalogSubscriptionStore.mergeImportedCatalogSubscriptionStoreEntry(
        context: Context,
        imported: List<CatalogSubscription>,
    ): Int =
    mergeImported(context, imported)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun formatPerfMillisEntry(millis: Long): String =
    formatPerfMillisDirect(millis)

private inline fun normalizeSubscriptionValueEntry(value: String): String =
    normalizeSubscriptionValueDirect(value)

private inline fun perfSampleEntry(
    kind: PerfEventKind,
    durationMillis: Long,
    timeMillis: Long = 0L,
    detail: String = "",
    appCount: Int = -1,
    ok: Boolean = true,
): PerfSample =
    perfSampleDirect(kind, durationMillis, timeMillis, detail, appCount, ok)

private inline fun shareCardFactEntry(
    label: String,
    value: String,
): ShareCardFact =
    shareCardFactDirect(label, value)
