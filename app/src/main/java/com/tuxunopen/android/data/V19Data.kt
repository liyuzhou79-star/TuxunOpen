package com.tuxunopen.android.data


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
        fun fromId(id: String?): CatalogSubscriptionKind? {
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
    private val normalizedValue: String by lazy {
        normalizeSubscriptionValueDirect(value)
    }

    /** Stable identity, e.g. "category:工具系统". */
    val key: String get() = "${kind.id}:$normalizedValue"

    /** "分类「工具系统」" / "作者「someone」", for rows and alerts. */
    val displayLabel: String get() = "${kind.label}「$value」"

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
        return normalizeSubscriptionValueDirect(target) ==
            normalizedValue
    }
}

/** Trim + lowercase; the one normalization matching/backup share. */
fun normalizeSubscriptionValue(value: String): String =
    value.trimDirect().lowercaseRootDirect()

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
    val newApps: List<CatalogApp> = emptyListDirect(),
    val updatedApps: List<CatalogApp> = emptyListDirect(),
) {
    val isEmpty: Boolean get() = newApps.isEmptyDirect() && updatedApps.isEmptyDirect()
    val totalCount: Int get() = newApps.sizeDirect() + updatedApps.sizeDirect()

    /** One plain-language line, e.g. "分类「游戏」新收录 2 个". */
    fun summary(): String {
        val parts = arrayListDirect<String>()
        if (newApps.isNotEmptyDirect()) parts.addDirect("新收录 ${newApps.sizeDirect()} 个")
        if (updatedApps.isNotEmptyDirect()) {
            parts.addDirect("更新 ${updatedApps.sizeDirect()} 个")
        }
        return if (parts.isEmptyDirect()) {
            "${subscription.displayLabel}没有变化"
        } else {
            "${subscription.displayLabel}${parts.joinDirect("，")}"
        }
    }

    /** App names for the inbox body, capped so it stays readable. */
    fun appNamesLine(limit: Int = 5): String {
        // Perf (v6.64.0): concat + map + take copied
        // the names three times; collect only the
        // shown names and count the rest. Same line.
        val cap = limit.coerceAtLeastDirect(1)
        val shown = arrayListDirect<String>(newApps.sizeDirect())
        var total = 0
        for (app in newApps) {
            total++
            if (shown.sizeDirect() < cap) shown.addDirect(app.name)
        }
        for (app in updatedApps) {
            total++
            if (shown.sizeDirect() < cap) shown.addDirect(app.name)
        }
        if (total == 0) return ""
        val rest = total - shown.sizeDirect()
        return shown.joinDirect("、") +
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
object CatalogSubscriptionAlerts {

    fun detect(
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
            subscriptions.isEmptyDirect()
        ) {
            return emptyListDirect()
        }
        val wanted = hashSetDirect<String>(
            (diff.newlyAddedIds.sizeDirect() +
                diff.updatedIds.sizeDirect()) * 2,
        )
        wanted.addAllDirect(diff.newlyAddedIds)
        wanted.addAllDirect(diff.updatedIds)
        val byId = hashMapDirect<String, CatalogApp>(
            wanted.sizeDirect() * 2,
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
    fun detect(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> {
        if (diff.isFirstSnapshot || subscriptions.isEmptyDirect()) {
            return emptyListDirect()
        }
        val added = arrayListDirect<CatalogApp>(diff.newlyAddedIds.sizeDirect())
        for (id in diff.newlyAddedIds) {
            byId[id]?.letDirect { added.addDirect(it) }
        }
        val updated = arrayListDirect<CatalogApp>(diff.updatedIds.sizeDirect())
        for (id in diff.updatedIds) {
            byId[id]?.letDirect { updated.addDirect(it) }
        }
        if (added.isEmptyDirect() && updated.isEmptyDirect()) return emptyListDirect()
        val alerts = arrayListDirect<CatalogSubscriptionAlert>(subscriptions.sizeDirect())
        for (sub in subscriptions) {
            val newApps = arrayListDirect<CatalogApp>(added.sizeDirect())
            for (app in added) {
                if (sub.matches(app)) newApps.addDirect(app)
            }
            val updatedApps = arrayListDirect<CatalogApp>(updated.sizeDirect())
            if (sub.notifyUpdates) {
                for (app in updated) {
                    if (sub.matches(app)) updatedApps.addDirect(app)
                }
            }
            val alert = CatalogSubscriptionAlert(
                subscription = sub,
                newApps = newApps,
                updatedApps = updatedApps,
            )
            if (!alert.isEmpty) alerts.addDirect(alert)
        }
        return alerts
    }

    /** Same detection from a stored history entry (post-refresh). */
    fun detect(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> = detect(
        subscriptions,
        apps,
        entryDiffCatalogSubscriptionAlertsEntry(entry),
    )

    /** Entry detection with a ready id index (v10.11.0). */
    fun detect(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> = detect(
        subscriptions,
        byId,
        entryDiffCatalogSubscriptionAlertsEntry(entry),
    )

    private fun entryDiff(
        entry: CatalogChangeEntry,
    ): CatalogDiff = catalogDiffDirect(
        newlyAddedIds = entry.addedIds,
        removedIds = entry.removedIds,
        previousCount = entry.previousCount,
        currentCount = entry.currentCount,
        isFirstSnapshot = false,
        updatedIds = entry.updatedIds,
        historyEntry = entry,
    )

    /** Every alerted app once, catalog order of first appearance. */
    fun allAlertedApps(
        alerts: List<CatalogSubscriptionAlert>,
    ): List<CatalogApp> {
        val seen = hashSetDirect<String>(alerts.sizeDirect() * 2)
        val result = arrayListDirect<CatalogApp>(alerts.sizeDirect())
        for (alert in alerts) {
            // Perf (v6.64.0): newApps + updatedApps
            // copied both lists per alert; walk them
            // in place. Same apps, same order.
            for (app in alert.newApps) {
                if (seen.addDirect(app.id)) result.addDirect(app)
            }
            for (app in alert.updatedApps) {
                if (seen.addDirect(app.id)) result.addDirect(app)
            }
        }
        return result
    }

    /** One headline for a batch, e.g. "你订阅的分类有 3 个新应用". */
    fun batchSummary(alerts: List<CatalogSubscriptionAlert>): String {
        if (alerts.isEmptyDirect()) return "订阅的分类和作者没有新应用"
        // Perf (v6.64.0): two sumOf passes; one pass
        // counts both. Same numbers.
        var newCount = 0
        var updatedCount = 0
        for (alert in alerts) {
            newCount += alert.newApps.sizeDirect()
            updatedCount += alert.updatedApps.sizeDirect()
        }
        val parts = arrayListDirect<String>()
        if (newCount > 0) parts.addDirect("$newCount 个新应用")
        if (updatedCount > 0) parts.addDirect("$updatedCount 个更新")
        return "你订阅的分类和作者有${parts.joinDirect("、")}"
    }

private fun entryDiffCatalogSubscriptionAlertsEntry(
        entry: CatalogChangeEntry,
    ): CatalogDiff =
entryDiff(entry = entry)
}

/**
 * Category/author subscriptions, persisted as one JSON string.
 * Included in the whole-store backup as the
 * "catalogSubscriptions" section; importing merges by
 * (kind, normalized value) and never turns an existing
 * subscription's update alerts off, so re-importing an older
 * backup cannot silently downgrade a choice made since.
 */
object CatalogSubscriptionStore {
    private const val PREFS = "tuxunopen-catalog-subscriptions"
    private const val KEY = "subscriptions"
    private const val MAX_SUBSCRIPTIONS = 200
    private const val MAX_VALUE = 120
    private const val MAX_IMPORT = 400

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun cleanValue(value: String): String =
        value.trimDirect().takeDirect(MAX_VALUE)

    private fun subscriptionToJson(
        sub: CatalogSubscription,
    ): JSONObject = jsonObjectDirect()
        .putDirect("kind", sub.kind.id)
        .putDirect("value", sub.value)
        .putDirect("createdAtMillis", sub.createdAtMillis)
        .putDirect("notifyUpdates", sub.notifyUpdates)
        .putDirect("lastAlertAtMillis", sub.lastAlertAtMillis)

    private fun subscriptionFromJson(
        obj: JSONObject,
    ): CatalogSubscription? {
        val kind = CatalogSubscriptionKind.fromId(
            obj.optStringDirect("kind"),
        ) ?: return null
        val value = cleanValueCatalogSubscriptionStoreEntry(obj.optStringDirect("value"))
        if (value.isEmptyDirect()) return null
        return CatalogSubscription(
            kind = kind,
            value = value,
            // Fail-safe (v10.1.0): a far-future
            // lastAlert would silence update alerts
            // for good; clamp both times to today+2d.
            createdAtMillis = obj.optLongDirect("createdAtMillis")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            notifyUpdates = obj.optBooleanDirect("notifyUpdates"),
            lastAlertAtMillis = obj.optLongDirect("lastAlertAtMillis")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
        )
    }

    private fun sorted(
        subs: List<CatalogSubscription>,
    ): MutableList<CatalogSubscription> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListDirect(subs)
        list.sortWithDirect(
            catalogSubscriptionComparator,
        )
        return list
    }

    private fun deduped(
        subs: List<CatalogSubscription>,
    ): List<CatalogSubscription> {
        val byKey = linkedHashMapDirect<String, CatalogSubscription>((subs.sizeDirect() * 2).coerceAtMostDirect(512))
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
                    createdAtMillis = runDirect {
                        val a = existing.createdAtMillis
                        val b = sub.createdAtMillis
                        when {
                            a > 0 && b > 0 -> minDirect(a, b)
                            a > 0 -> a
                            b > 0 -> b
                            else -> 0L
                        }
                    },
                    notifyUpdates = existing.notifyUpdates ||
                        sub.notifyUpdates,
                    lastAlertAtMillis = maxDirect(
                        existing.lastAlertAtMillis,
                        sub.lastAlertAtMillis,
                    ),
                )
            }
        }
        // Perf (v6.61.0): sort in place, trim in place.
        val list = sorted(arrayListDirect(byKey.valuesDirect()))
        if (list.sizeDirect() > MAX_SUBSCRIPTIONS) {
            list.clearRangeDirect(MAX_SUBSCRIPTIONS, list.sizeDirect())
        }
        return list
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same subscriptions,
    // same order; callers only read the list.
    private class SubsCache(
        val raw: String,
        val day: Long,
        val entries: List<CatalogSubscription>,
    )

    @Volatile
    private var subsCache: SubsCache? = null

    private fun loadRaw(context: Context): List<CatalogSubscription> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val day = todayEpochDayEntry()
        val cached = subsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            parseJsonArray(jsonArrayDirect(raw))
        } catch (_: Exception) {
            // Corrupt storage must not crash the subscriptions
            // page; the next save rewrites it cleanly.
            emptyListDirect()
        }
        subsCache = SubsCache(raw, day, parsed)
        return parsed
    }

    private fun persist(
        context: Context,
        subs: List<CatalogSubscription>,
    ) {
        val capped = dedupedCatalogSubscriptionStoreEntry(subs)
        if (capped.isEmptyDirect()) {
            prefsCatalogSubscriptionStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
            return
        }
        val arr = jsonArrayOfDirect(capped) { subscriptionToJsonCatalogSubscriptionStoreEntry(it) }
        prefsCatalogSubscriptionStoreEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    /** All subscriptions, categories first, then authors, A-Z. */
    fun list(context: Context): List<CatalogSubscription> =
        loadRawCatalogSubscriptionStoreEntry(context)

    fun list(
        context: Context,
        kind: CatalogSubscriptionKind,
    ): List<CatalogSubscription> {
        // Perf (v6.61.0): collect directly.
        val out = arrayListDirect<CatalogSubscription>()
        for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
            if (sub.kind == kind) out.addDirect(sub)
        }
        return out
    }

    fun count(context: Context): Int = loadRawCatalogSubscriptionStoreEntry(context).sizeDirect()

    fun get(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): CatalogSubscription? {
        val key = "${kind.id}:${normalizeSubscriptionValueDirect(value)}"
        return loadRawCatalogSubscriptionStoreEntry(context).firstDirect { it.key == key }
    }

    fun isSubscribed(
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
        nowMillis: Long = nowMillisDirect(),
    ): CatalogSubscription? {
        val clean = cleanValueCatalogSubscriptionStoreEntry(value)
        if (clean.isEmptyDirect()) return null
        val cur = loadRawCatalogSubscriptionStoreEntry(context)
        val existing = cur.firstDirect {
            it.key == "${kind.id}:${normalizeSubscriptionValueDirect(clean)}"
        }
        if (existing == null && cur.sizeDirect() >= MAX_SUBSCRIPTIONS) {
            return null
        }
        val stored = existing?.copy(
            notifyUpdates = existing.notifyUpdates || notifyUpdates,
        ) ?: CatalogSubscription(
            kind = kind,
            value = clean,
            createdAtMillis = nowMillis,
            notifyUpdates = notifyUpdates,
        )
        // Perf (v6.64.0): filter + concat copied the
        // store twice; collect directly, stored last.
        val next = arrayListDirect<CatalogSubscription>(cur.sizeDirect())
        for (entry in cur) {
            if (entry.key != stored.key) next.addDirect(entry)
        }
        next.addDirect(stored)
        persistCatalogSubscriptionStoreEntry(context, next)
        return getCatalogSubscriptionStoreEntry(context, kind, clean)
    }

    fun unsubscribe(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
    ): Boolean {
        val key = "${kind.id}:${normalizeSubscriptionValueDirect(value)}"
        val cur = loadRawCatalogSubscriptionStoreEntry(context)
        // Perf (v6.64.0): none{} + filter walked the
        // store twice; one pass collects and flags.
        val next = arrayListDirect<CatalogSubscription>(cur.sizeDirect())
        var found = false
        for (entry in cur) {
            if (entry.key == key) found = true else next.addDirect(entry)
        }
        if (!found) return false
        persistCatalogSubscriptionStoreEntry(context, next)
        return true
    }

    /** Flip one subscription; returns the new subscribed state. */
    fun toggle(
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
    fun setNotifyUpdates(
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
            runDirect {
                val kept = arrayListDirect<CatalogSubscription>()
                for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
                    if (sub.key != updated.key) kept.addDirect(sub)
                }
                kept.addDirect(updated)
                kept
            },
        )
        return getCatalogSubscriptionStoreEntry(context, kind, value)
    }

    fun clear(context: Context) {
        prefsCatalogSubscriptionStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
    }

    /**
     * Write alerts into the unified inbox (kind CATALOG_CHANGE,
     * deduped per subscription + app ids, so re-noticing the same
     * refresh never re-badges) and stamp lastAlertAtMillis.
     * Returns how many inbox entries were written/updated.
     * The notifyCatalogChanges switch gates the caller, not this
     * store, same as NotificationInboxStore's own writers.
     */
    fun recordAlerts(
        context: Context,
        alerts: List<CatalogSubscriptionAlert>,
        nowMillis: Long = nowMillisDirect(),
    ): Int {
        // Perf (v6.61.0): collect real alerts and the
        // alerted keys in the same pass; ids collect
        // and sort in place. Same alerts and keys.
        val real = arrayListDirect<CatalogSubscriptionAlert>(alerts.sizeDirect())
        val alertedKeys = hashSetDirect<String>(alerts.sizeDirect() * 2)
        for (alert in alerts) {
            if (!alert.isEmpty) {
                real.addDirect(alert)
                alertedKeys.addDirect(alert.subscription.key)
            }
        }
        if (real.isEmptyDirect()) return 0
        var written = 0
        for (alert in real) {
            val ids = arrayListDirect<String>(
                alert.newApps.sizeDirect() + alert.updatedApps.sizeDirect(),
            )
            for (app in alert.newApps) ids.addDirect(app.id)
            for (app in alert.updatedApps) ids.addDirect(app.id)
            ids.sortDirect()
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
                    ids.joinDirect(","),
                nowMillis = nowMillis,
            )
            if (entry != null) written++
        }
        // Perf (v6.61.0): stamp alerted subs directly
        // instead of map-copying the whole list.
        val stamped = arrayListDirect<CatalogSubscription>()
        for (sub in loadRawCatalogSubscriptionStoreEntry(context)) {
            stamped.addDirect(
                if (sub.key in alertedKeys) {
                    sub.copy(lastAlertAtMillis = nowMillis)
                } else {
                    sub
                },
            )
        }
        persistCatalogSubscriptionStoreEntry(context, stamped)
        return written
    }

    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(list(context)) { subscriptionToJsonCatalogSubscriptionStoreEntry(it) }
        return arr
    }

    /** Tolerant parse: junk rows dropped, duplicates merged. */
    fun parseJsonArray(
        arr: JSONArray?,
    ): List<CatalogSubscription> {
        if (arr == null) return emptyListDirect()
        val parsed = arrayListDirect<CatalogSubscription>()
        for (i in 0 until minDirect(arr.lengthDirect(), MAX_IMPORT)) {
            val obj = arr.optJSONObjectDirect(i) ?: continue
            subscriptionFromJson(obj)?.letDirect { parsed.addDirect(it) }
        }
        return dedupedCatalogSubscriptionStoreEntry(parsed)
    }

    /**
     * Merge imported subscriptions (backup restore). Returns how
     * many were new. Existing ones keep their creation time and
     * only gain update alerts, never lose them.
     */
    fun mergeImported(
        context: Context,
        imported: List<CatalogSubscription>,
    ): Int {
        if (imported.isEmptyDirect()) return 0
        // Perf (v6.64.0): map + toSet + concat + count
        // copied the store four times; collect the
        // keys, the merged list and the new count
        // directly. Same merge, same return.
        val before = hashSetDirect<String>()
        val merged = arrayListDirect<CatalogSubscription>()
        for (entry in loadRawCatalogSubscriptionStoreEntry(context)) {
            before.addDirect(entry.key)
            merged.addDirect(entry)
        }
        merged.addAllDirect(imported)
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
subscriptionToJson(sub = sub)

private fun prefsCatalogSubscriptionStoreEntry(context: Context) =
prefs(context = context)

private fun persistCatalogSubscriptionStoreEntry(
        context: Context,
        subs: List<CatalogSubscription>,
    ) =
persist(context = context, subs = subs)

private fun loadRawCatalogSubscriptionStoreEntry(context: Context): List<CatalogSubscription> =
loadRaw(context = context)

private fun dedupedCatalogSubscriptionStoreEntry(
        subs: List<CatalogSubscription>,
    ): List<CatalogSubscription> =
deduped(subs = subs)

private fun cleanValueCatalogSubscriptionStoreEntry(value: String): String =
cleanValue(value = value)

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
val referenceMillis: Long,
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
    val wanted = id?.trimDirect()?.lowercaseDirect()
    return entries.firstDirect {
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
val durationMillis: Long,
val timeMillis: Long = 0L,
val detail: String = "",
val appCount: Int = -1,
val ok: Boolean = true,
) {
/** "目录本地加载 128 ms（缓存，46 个应用）" */
fun summaryLine(): String {
val parts = arrayListDirect<String>()
if (detail.isNotBlankDirect()) parts.addDirect(detail)
if (appCount >= 0) parts.addDirect("$appCount 个应用")
if (!ok) parts.addDirect("失败")
return "${kind.label} ${formatPerfMillisDirect(durationMillis)}" +
if (parts.isEmptyDirect()) {
""
} else {
"（${parts.joinDirect("，")}）"
}
}
}

// Perf (v10.36.0): perf labels render per sample row
// and per recomposition; remember each once
// computed, bounded with a clear past 2048.
private val formatPerfMillisCache =
    java.util.concurrent.ConcurrentHashMap<Long, String>(2048)

fun formatPerfMillis(millis: Long): String {
    formatPerfMillisCache[millis]?.letDirect { return it }
    val label = formatPerfMillisRaw(millis)
    if (formatPerfMillisCache.sizeDirect() > 2048) {
        formatPerfMillisCache.clearDirect()
    }
    formatPerfMillisCache[millis] = label
    return label
}

/** 128 -> "128 ms", 1520 -> "1.5 秒", 65000 -> "65 秒". */
private fun formatPerfMillisRaw(millis: Long): String = when {
millis < 0 -> "未知"
millis < 1_000 -> "$millis ms"
millis < 10_000 -> formatFixedDirect(millis / 1000.0, 1) + " 秒"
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
val sampleCount: Int,
val failureCount: Int,
val lastMillis: Long?,
val lastAtMillis: Long,
val averageMillis: Long?,
val medianMillis: Long?,
val p95Millis: Long?,
val minMillis: Long?,
val maxMillis: Long?,
/**
* Recent-vs-earlier average change, percent: negative means
* getting faster. Null until both windows have samples.
*/
val trendPercent: Int?,
) {
val isEmpty: Boolean get() = sampleCount == 0 && failureCount == 0

/** True when the median sits within the reference line. */
val withinReference: Boolean?
get() = medianMillis?.letDirect { it <= kind.referenceMillis}

/** Plain verdict; says "还没记录" instead of inventing one. */
fun verdict(): String {
if (isEmpty) return "还没记录过"
if (sampleCount == 0) return "只有失败记录（$failureCount 次）"
val median = medianMillis?: return "还没记录过"
val base = if (median <= kind.referenceMillis) {
"中位 ${formatPerfMillisDirect(median)}，在参考线内"
} else {
"中位 ${formatPerfMillisDirect(median)}，超过参考线 " +
formatPerfMillisDirect(kind.referenceMillis)
}
val trend = trendPercent?.letDirect {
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
val generatedAtMillis: Long,
val summaries: List<PerfKindSummary>,
val recentSamples: List<PerfSample>,
) {
// Slim (v6.10.0): each total rescanned the summaries;
// one lazy pass now serves both, numbers unchanged.
private val totals: IntArray by lazy {
val out = intArrayDirect(2)
for (summary in summaries) {
out[0] += summary.sampleCount
out[1] += summary.failureCount
}
out
}
val totalSamples: Int get() = totals[0]
val totalFailures: Int get() = totals[1]
val isEmpty: Boolean get() = totalSamples == 0 && totalFailures == 0

/**
* Shareable plain-text report. Contains timings and catalog
* sizes only — no app names, no account or device identifiers
* — so it is safe to paste into a bug report as-is.
*/
fun toShareText(): String {
val sb = stringBuilderDirect()
sb.appendLineDirect("TuxunOpen 性能审计（${formatDateTimeEntry(generatedAtMillis)}）")
if (isEmpty) {
sb.appendLineDirect("还没有耗时记录。用几次商店、刷新几次目录后再看。")
return sb.toStringDirect().trimEndDirect()
}
sb.appendLineDirect(
"共 $totalSamples 条成功记录" +
if (totalFailures > 0) {
"，$totalFailures 条失败记录"
} else {
""
} + "。参考线只是同机对比的尺子，不是承诺。",
)
for (summary in summaries) {
sb.appendLineDirect()
sb.appendLineDirect("${summary.kind.description}")
sb.appendLineDirect(summary.verdict())
if (summary.sampleCount > 0) {
sb.appendLineDirect(
"样本 ${summary.sampleCount} 条 · " +
"最近 ${formatPerfMillisDirect(summary.lastMillis?: -1)} · " +
"平均 ${formatPerfMillisDirect(summary.averageMillis?: -1)} · " +
"最快 ${formatPerfMillisDirect(summary.minMillis?: -1)} · " +
"最慢 ${formatPerfMillisDirect(summary.maxMillis?: -1)}",
)
}
}
if (recentSamples.isNotEmptyDirect()) {
sb.appendLineDirect()
sb.appendLineDirect("最近记录：")
for (sample in recentSamples) {
sb.appendLineDirect(
"- ${formatDateTimeEntry(sample.timeMillis)} " +
sample.summaryLine(),
)
}
}
return sb.toStringDirect().trimEndDirect()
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
object PerfAuditStore {
private const val PREFS = "tuxunopen-perf-audit"
private const val KEY = "samples"
private const val MAX_SAMPLES = 200
private const val MAX_DETAIL = 60

/** Sanity cap: a sample past an hour is a bug, not a timing. */
private const val MAX_DURATION_MILLIS = 3_600_000L

private fun prefs(context: Context) =
context.cachedPrefsEntry(PREFS)

private fun sampleToJson(sample: PerfSample): JSONObject =
jsonObjectDirect()
.putDirect("kind", sample.kind.id)
.putDirect("durationMillis", sample.durationMillis)
.putDirect("timeMillis", sample.timeMillis)
.putDirect("detail", sample.detail)
.putDirect("appCount", sample.appCount)
.putDirect("ok", sample.ok)

private fun sampleFromJson(obj: JSONObject): PerfSample? {
val kind = PerfEventKind.fromId(obj.optStringDirect("kind"))
?: return null
val duration = obj.optLongDirect("durationMillis", -1L)
val time = obj.optLongDirect("timeMillis")
// Fail-safe (v10.1.0): far-future samples would
// pin atop the newest-first list forever.
if (duration!in 0..MAX_DURATION_MILLIS || time <= 0 ||
time > nowMillisDirect() + 172_800_000L) {
return null
}
return perfSampleDirect(
kind = kind,
durationMillis = duration,
timeMillis = time,
detail = obj.optStringDirect("detail").trimDirect().takeDirect(MAX_DETAIL),
appCount = obj.optIntDirect("appCount", -1)
.coerceInDirect(-1, 1_000_000),
ok = obj.optBooleanDirect("ok", true),
)
}

// Perf (v10.19.0): raw+day parse cache, same
// shape as FavoriteGroups. Same samples, same
// order; callers only read the list.
private class SamplesCache(
val raw: String,
val day: Long,
val entries: List<PerfSample>,
)

@Volatile
private var samplesCache: SamplesCache? = null

private fun loadRaw(context: Context): List<PerfSample> {
val raw = prefs(context).getStringDirect(KEY, "")?: ""
if (raw.isBlankDirect()) return emptyListDirect()
val day = todayEpochDayEntry()
val cached = samplesCache
if (cached != null && cached.raw == raw &&
cached.day == day
) {
return cached.entries
}
val parsed = try {
val arr = jsonArrayDirect(raw)
// Perf (v6.61.0): collect once, sort in place
// (stable), trim. Same samples.
val list = arrayListDirect<PerfSample>()
// Fail-safe (v10.0.0): stored samples are
// newest-first and capped at 200 on write;
// scan at most 1000 instead of sorting a
// corrupt giant array whole.
for (i in 0 until minDirect(arr.lengthDirect(), 1000)) {
val sample = arr.optJSONObjectDirect(i)
?.letDirect { sampleFromJson(it)}
if (sample != null) list.addDirect(sample)
}
list.sortByLongDescendingDirect { it.timeMillis}
if (list.sizeDirect() > MAX_SAMPLES) {
list.clearRangeDirect(MAX_SAMPLES, list.sizeDirect())
}
list
} catch (_: Exception) {
emptyListDirect()
}
samplesCache = SamplesCache(raw, day, parsed)
return parsed
}

private fun persist(context: Context, samples: List<PerfSample>) {
// Perf (v6.61.0): one copy, sorted in place,
// trimmed; caller's list untouched.
val capped = arrayListDirect(samples)
capped.sortByLongDescendingDirect { it.timeMillis}
if (capped.sizeDirect() > MAX_SAMPLES) {
capped.clearRangeDirect(MAX_SAMPLES, capped.sizeDirect())
}
if (capped.isEmptyDirect()) {
prefsPerfAuditStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
return
}
val arr = jsonArrayOfDirect(capped) { sampleToJson(it) }
prefsPerfAuditStoreEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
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
nowMillis: Long = nowMillisDirect(),
): PerfSample? {
if (durationMillis!in 0..MAX_DURATION_MILLIS) return null
val sample = perfSampleDirect(
kind = kind,
durationMillis = durationMillis,
timeMillis = nowMillis,
detail = detail.trimDirect().takeDirect(MAX_DETAIL),
appCount = appCount.coerceInDirect(-1, 1_000_000),
ok = ok,
)
return try {
persist(context, listOfDirect(sample) + loadRawPerfAuditStoreEntry(context))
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
if (limit <= 0) return emptyListDirect()
// Perf (v6.61.0): one pass, stop at the limit.
val out = arrayListDirect<PerfSample>()
for (sample in loadRawPerfAuditStoreEntry(context)) {
if (kind != null && sample.kind != kind) continue
out.addDirect(sample)
if (out.sizeDirect() >= limit) break
}
return out
}

fun count(context: Context, kind: PerfEventKind? = null): Int =
list(context, kind).sizeDirect()

fun latest(
context: Context,
kind: PerfEventKind,
): PerfSample? = list(context, kind, limit = 1).firstDirectOrNull()

fun clear(context: Context) {
prefsPerfAuditStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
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
val started = elapsedRealtimeDirect()
var ok = true
try {
return block()
} catch (e: Throwable) {
ok = false
throw e
} finally {
recordPerfAuditStoreEntry(
context = context,
kind = kind,
durationMillis =
elapsedRealtimeDirect() - started,
detail = runCatching { detail()}.getOrDefaultDirect(""),
appCount = runCatching { appCount()}
.getOrDefaultDirect(-1),
ok = ok,
)
}
}

private fun percentile(sortedAsc: List<Long>, fraction: Double): Long {
val rank = ceil(fraction * sortedAsc.sizeDirect()).toIntDirect()
.coerceInDirect(1, sortedAsc.sizeDirect())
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
val mine = arrayListDirect<PerfSample>(samples.sizeDirect())
for (sample in samples) {
if (sample.kind == kind) mine.addDirect(sample)
}
mine.sortByLongDescendingDirect { it.timeMillis}
val okSamples = arrayListDirect<PerfSample>(mine.sizeDirect())
val durations = arrayListDirect<Long>(mine.sizeDirect())
for (sample in mine) {
if (sample.ok) {
okSamples.addDirect(sample)
durations.addDirect(sample.durationMillis)
}
}
durations.sortDirect()
// Trend: newest half (at most 10) vs the half before it.
val recentSize = minDirect(10, okSamples.sizeDirect())
val earlierSize = minDirect(10, okSamples.sizeDirect() - recentSize)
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
.toIntDirect()
} else {
null
}
} else {
null
}
return PerfKindSummary(
kind = kind,
sampleCount = okSamples.sizeDirect(),
failureCount = mine.sizeDirect() - okSamples.sizeDirect(),
lastMillis = okSamples.firstDirectOrNull()?.durationMillis,
lastAtMillis = mine.firstDirectOrNull()?.timeMillis?: 0L,
averageMillis = if (durations.isEmptyDirect()) {
null
} else {
// Same accumulation order as average().
var sum = 0.0
for (value in durations) sum += value
(sum / durations.sizeDirect()).toLongDirect()
},
medianMillis = durations.takeIfDirect { it.isNotEmptyDirect()}
?.letDirect { percentilePerfAuditStoreEntry(it, 0.5)},
p95Millis = durations.takeIfDirect { it.isNotEmptyDirect()}
?.letDirect { percentilePerfAuditStoreEntry(it, 0.95)},
minMillis = durations.firstDirectOrNull(),
maxMillis = durations.lastDirectOrNull(),
trendPercent = trend,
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
val out = arrayListDirect<PerfKindSummary>(PerfEventKind.entries.sizeDirect())
for (kind in PerfEventKind.entries) {
out.addDirect(summarizePerfAuditStoreEntry(kind, samples))
}
return out
}

fun report(
context: Context,
recentLimit: Int = 10,
nowMillis: Long = nowMillisDirect(),
): PerfAuditReport {
val samples = loadRawPerfAuditStoreEntry(context)
return PerfAuditReport(
generatedAtMillis = nowMillis,
// Perf (v6.66.0): map lambda pass; collect
// the summaries directly. Same list.
summaries = runDirect {
val out = arrayListDirect<PerfKindSummary>(PerfEventKind.entries.sizeDirect())
for (kind in PerfEventKind.entries) {
out.addDirect(summarizePerfAuditStoreEntry(kind, samples))
}
out
},
recentSamples = samples.takeDirect(recentLimit.coerceAtLeastDirect(0)),
)
}

private fun prefsPerfAuditStoreEntry(context: Context) =
prefs(context = context)

private fun percentilePerfAuditStoreEntry(sortedAsc: List<Long>, fraction: Double): Long =
percentile(sortedAsc = sortedAsc, fraction = fraction)

private fun loadRawPerfAuditStoreEntry(context: Context): List<PerfSample> =
loadRaw(context = context)

fun summarizePerfAuditStoreEntry(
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
nowMillis: Long = nowMillisDirect(),
): PerfSample? =
record(context = context, kind = kind, durationMillis = durationMillis, detail = detail, appCount = appCount, ok = ok, nowMillis = nowMillis)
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
object PerfStartupTracker {
@Volatile
private var startElapsedRealtime: Long = -1L

@Volatile
private var recorded: Boolean = false

fun markProcessStart() {
if (startElapsedRealtime < 0) {
startElapsedRealtime = elapsedRealtimeDirect()
}
}

/** Milliseconds since the start mark; -1 when never marked. */
fun elapsedSinceStartMillis(): Long =
if (startElapsedRealtime < 0) {
-1L
} else {
elapsedRealtimeDirect() - startElapsedRealtime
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
ok = true,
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
val title: String,
val intro: String,
val author: String,
val category: String,
val iconUrl: String?,
val screenshotUrl: String?,
val badges: List<String>,
val facts: List<ShareCardFact>,
val officialUrl: String?,
val sourceLabel: String,
val isExternal: Boolean,
val personalLine: String? = null,
val footer: String = AppShareCards.FOOTER,
) {
/** Suggested PNG file name, filesystem-safe, e.g. share-foo.png. */
val imageFileName: String
get() = "tuxunopen-share-" +
// Cap (v10.30.0): a pathological id must
// not push the share-card file name past
// filesystem limits; real ids are short.
appId.replaceFileUnsafeDirect('-')
.takeDirect(100) + ".png"

/**
* Caption text to send alongside the card image: the same
* facts in plain text, so the share still makes sense where
* the image is stripped or unreadable.
*/
fun shareText(): String {
val sb = stringBuilderDirect()
sb.appendLineDirect("$intro")
sb.appendLineDirect("作者：$author · 分类：$category")
for (fact in facts) {
sb.appendLineDirect("${fact.label}：${fact.value}")
}
personalLine?.letDirect { sb.appendLineDirect(it)}
sb.appendLineDirect()
if (isExternal) {
sb.appendLineDirect(
"这个应用在 TuxunOpen 里是官方外链收录，" +
"点官方链接自己下载。",
)
} else {
sb.appendLineDirect("在 TuxunOpen 图寻开源商店里可以直接下载。")
}
officialUrl?.letDirect { sb.appendLineDirect("官方链接：$it")}
sb.appendDirect(footer)
return sb.toStringDirect()
}

/** Markdown variant for notes/blogs; image stays separate. */
fun markdown(): String {
val sb = stringBuilderDirect()
sb.appendLineDirect("## $title")
sb.appendLineDirect()
sb.appendLineDirect(intro)
sb.appendLineDirect()
sb.appendLineDirect("- 作者：$author")
sb.appendLineDirect("- 分类：$category")
for (fact in facts) {
sb.appendLineDirect("- ${fact.label}：${fact.value}")
}
personalLine?.letDirect { sb.appendLineDirect("- $it")}
officialUrl?.letDirect { sb.appendLineDirect("- 官方链接：$it")}
sb.appendLineDirect()
sb.appendDirect(footer)
return sb.toStringDirect()
}

/** Machine-readable form of exactly what the card shows. */
fun toJson(): JSONObject {
val factsArr = jsonArrayOfDirect(facts) { fact ->
jsonObjectDirect()
.putDirect("label", fact.label)
.putDirect("value", fact.value)
}
return jsonObjectDirect()
.putDirect("type", "tuxunopen-share-card")
.putDirect("appId", appId)
.putDirect("title", title)
.putDirect("intro", intro)
.putDirect("author", author)
.putDirect("category", category)
.putDirect("iconUrl", iconUrl?: SharedJsonNull)
.putDirect("screenshotUrl", screenshotUrl?: SharedJsonNull)
.putDirect("badges", jsonArrayDirect(badges))
.putDirect("facts", factsArr)
.putDirect("officialUrl", officialUrl?: SharedJsonNull)
.putDirect("sourceLabel", sourceLabel)
.putDirect("isExternal", isExternal)
.putDirect("personalLine", personalLine?: SharedJsonNull)
.putDirect("footer", footer)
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
const val FOOTER: String =
"—— 来自 TuxunOpen 图寻开源商店（GitHub 与 F-Droid 开源 App 精选）"

/** Official link, same derivation as the v0.9.0 text share. */
fun officialUrl(app: CatalogApp): String? =
app.sourceUrl?.takeIfDirect { it.isNotBlankDirect()}
?: app.sourceRepo?.takeIfDirect { it.isNotBlankDirect()}
?.letDirect { "https://github.com/$it"}

private fun badges(app: CatalogApp): List<String> {
val result = arrayListDirect<String>()
result.addDirect(app.sourceLabel)
if (app.isExternal) result.addDirect("官方外链")
if (app.featured) result.addDirect("精选")
if (app.origin == "auto") result.addDirect("自动发现")
if (app.stale) result.addDirect("可能停更")
return result
}

private fun facts(
app: CatalogApp,
installed: InstalledInfo?,
): List<ShareCardFact> {
val result = arrayListDirect<ShareCardFact>()
val version = app.versionName.ifBlankDirect { app.version}
if (version.isNotBlankDirect()) {
result.addDirect(shareCardFactDirect("版本", version))
}
if (app.apkSize > 0) {
result.addDirect(
shareCardFactDirect("安装包", formatSizeEntry(app.apkSize)),
)
}
if (!app.publishedAt.isNullOrBlankDirect()) {
result.addDirect(
shareCardFactDirect(
"更新",
"${formatAgeDirect(app.publishedAt)}" +
"（${formatDateEntry(app.publishedAt)}）",
),
)
}
val license = when {
app.licenseName.isNotBlankDirect() &&
app.license.isNotBlankDirect() &&
app.license!= app.licenseName ->
"${app.licenseName}（${app.license}）"
app.licenseName.isNotBlankDirect() -> app.licenseName
else -> app.license
}
if (license.isNotBlankDirect()) {
result.addDirect(shareCardFactDirect("许可证", license))
}
app.stars?.letDirect {
result.addDirect(shareCardFactDirect("GitHub 星标", formatStarsEntry(it)))
}
if (app.quality >= 0) {
// Quality is record completeness, and the card says
// so instead of dressing it up as an app rating.
result.addDirect(
shareCardFactDirect(
"资料完整度",
"${app.quality} 分（看资料齐不齐）",
),
)
}
if (app.packageName.isNotBlankDirect()) {
result.addDirect(shareCardFactDirect("包名", app.packageName))
}
installed?.versionName?.takeIfDirect { it.isNotBlankDirect()}?.letDirect {
result.addDirect(shareCardFactDirect("我装的版本", it))
}
return result
}

// Perf (v10.39.0): rating stars are a 0..5
// fixed domain; constants for the normal range,
// the old repeat for anything outside it.
private fun ratingStars(rating: Int): String = when (rating) {
    0 -> ""
    1 -> "★"
    2 -> "★★"
    3 -> "★★★"
    4 -> "★★★★"
    5 -> "★★★★★"
    else -> "★".repeatDirect(rating)
}

private fun personalLine(
context: Context,
app: CatalogApp,
): String? {
val note = PersonalNotesStore.getPersonalNotesStoreEntry(context, app.id)
?: return null
if (note.isEmpty) return null
val parts = arrayListDirect<String>()
if (note.hasRating) {
parts.addDirect(
"我的评分：${ratingStars(note.rating)}" +
"（${personalRatingLabel(note.rating)}）",
)
}
if (note.hasNote) {
parts.addDirect("我的笔记：${note.note.trimDirect().takeDirect(120)}")
}
return parts.joinDirect(" · ").ifBlankOrNullDirect()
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
.trimDirect().takeDirect(200),
author = app.author,
category = app.category,
iconUrl = app.iconUrl?.takeIfDirect { it.isNotBlankDirect()},
screenshotUrl = app.screenshots
.firstOrNullDirect { it.isNotBlankDirect()},
badges = badges(app),
facts = facts(app, installed),
officialUrl = officialUrl(app),
sourceLabel = app.sourceLabel,
isExternal = app.isExternal,
personalLine = if (includePersonal && context!= null) {
personalLine(context, app)
} else {
null
},
)

}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val catalogSubscriptionComparator:
    Comparator<CatalogSubscription> =
    compareBy<CatalogSubscription> { it.kind.ordinalDirect() }
        .thenBy(SharedCaseInsensitiveOrder) { it.value }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal fun perfSampleDirect(
    kind: PerfEventKind,
    durationMillis: Long,
    timeMillis: Long = 0L,
    detail: String = "",
    appCount: Int = -1,
    ok: Boolean = true,
): PerfSample = PerfSample(kind = kind, durationMillis = durationMillis, timeMillis = timeMillis, detail = detail, appCount = appCount, ok = ok)

internal fun shareCardFactDirect(
    label: String,
    value: String,
): ShareCardFact = ShareCardFact(label = label, value = value)

internal fun normalizeSubscriptionValueDirect(value: String): String =
    normalizeSubscriptionValue(value = value)

internal fun formatPerfMillisDirect(millis: Long): String =
    formatPerfMillis(millis = millis)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions = subscriptions, apps = apps, diff = diff)

internal fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        apps: List<CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions = subscriptions, apps = apps, entry = entry)

internal fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        diff: CatalogDiff,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions = subscriptions, byId = byId, diff = diff)

internal fun CatalogSubscriptionAlerts.detectCatalogSubscriptionAlertsEntry(
        subscriptions: List<CatalogSubscription>,
        byId: Map<String, CatalogApp>,
        entry: CatalogChangeEntry,
    ): List<CatalogSubscriptionAlert> =
    detect(subscriptions = subscriptions, byId = byId, entry = entry)

internal fun CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(context: Context): List<CatalogSubscription> =
    list(context = context)

internal fun CatalogSubscriptionStore.listCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
    ): List<CatalogSubscription> =
    list(context = context, kind = kind)

internal fun CatalogSubscriptionStore.toggleCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean = false,
    ): Boolean =
    toggle(context = context, kind = kind, value = value, notifyUpdates = notifyUpdates)

internal fun CatalogSubscriptionStore.setNotifyUpdatesCatalogSubscriptionStoreEntry(
        context: Context,
        kind: CatalogSubscriptionKind,
        value: String,
        notifyUpdates: Boolean,
    ): CatalogSubscription? =
    setNotifyUpdates(context = context, kind = kind, value = value, notifyUpdates = notifyUpdates)

internal fun CatalogSubscriptionStore.clearCatalogSubscriptionStoreEntry(context: Context) =
    clear(context = context)

internal fun CatalogSubscriptionStore.recordAlertsCatalogSubscriptionStoreEntry(
        context: Context,
        alerts: List<CatalogSubscriptionAlert>,
        nowMillis: Long = nowMillisDirect(),
    ): Int =
    recordAlerts(context = context, alerts = alerts, nowMillis = nowMillis)

internal fun CatalogSubscriptionStore.exportJsonArrayCatalogSubscriptionStoreEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun CatalogSubscriptionStore.parseJsonArrayCatalogSubscriptionStoreEntry(
        arr: JSONArray?,
    ): List<CatalogSubscription> =
    parseJsonArray(arr = arr)

internal fun CatalogSubscriptionStore.mergeImportedCatalogSubscriptionStoreEntry(
        context: Context,
        imported: List<CatalogSubscription>,
    ): Int =
    mergeImported(context = context, imported = imported)
