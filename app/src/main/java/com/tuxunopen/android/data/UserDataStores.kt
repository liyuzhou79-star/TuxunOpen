package com.tuxunopen.android.data


import androidx.compose.runtime.Immutable
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * One user-made favorites folder. [appIds] is the stored
 * membership in the order apps were moved in; an app lives in at
 * most one group (moving it removes it from the previous group).
 * Membership only counts while the app is still a favorite: see
 * [FavoriteGroups.appIdsInGroup].
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class FavoriteGroup(
    val id: String,
    val name: String,
    val appIds: List<String> = emptyListDirect(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val sortOrder: Int = 0,
) {
}

/** Outcome of merging imported groups; see [FavoriteGroups.mergeImported]. */
@Immutable
data class FavoriteGroupImportResult(
    val groupsAdded: Int,
    val groupsMerged: Int,
    val membersAdded: Int,
)

/**
 * Favorite groups (folders), persisted as one JSON string.
 *
 * Rules the UI can rely on:
 * - Group names are unique ignoring case; creating or renaming to
 *   a taken name throws IllegalArgumentException in plain words.
 * - An app is in at most one group. [addApp]/[moveApp] into a
 *   group also favorites the app, so a group never holds a
 *   non-favorite through this API.
 * - Deleting a group or removing an app from it never unfavorites
 *   anything: the apps simply become ungrouped favorites.
 * - If the UI unfavorites an app elsewhere (FavoritesStore.save),
 *   the stored membership stays but stops counting:
 *   [appIdsInGroup]/[appsInGroup]/[counts] intersect with the
 *   live favorites, and re-favoriting puts the app back in its
 *   group. [syncWithFavorites] drops such stale memberships for
 *   good when the UI wants them gone.
 */
object FavoriteGroups {
    private const val PREFS = "tuxunopen-favorite-groups"
    private const val KEY = "groups"
    private const val MAX_GROUPS = 50
    private const val MAX_NAME = 30
    private const val MAX_MEMBERS = 1000

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun groupToJson(group: FavoriteGroup): JSONObject =
        jsonObjectDirect()
            .putDirect("id", group.id)
            .putDirect("name", group.name)
            .putDirect("appIds", jsonArrayDirect(group.appIds))
            .putDirect("createdAt", group.createdAtMillis)
            .putDirect("updatedAt", group.updatedAtMillis)
            .putDirect("sortOrder", group.sortOrder)

    private fun groupFromJson(obj: JSONObject): FavoriteGroup? {
        val id = obj.optStringDirect("id").trimDirect()
        val name = obj.optStringDirect("name").trimDirect()
        if (id.isBlankDirect() || name.isBlankDirect()) return null
        val rawIds = obj.optJSONArrayDirect("appIds")
        // Perf (v6.58.0): map + filter + distinct + take
        // was four passes; collect valid ids in one
        // pass with inline dedupe, stop at the cap.
        // Same members, same order.
        val appIds = if (rawIds == null) {
            emptyListDirect()
        } else {
            val seen = hashSetDirect<String>()
            val out = arrayListDirect<String>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(rawIds.lengthDirect(), 10_000)) {
                val id = rawIds.optStringDirect(i).trimDirect()
                if (id.lengthDirect() !in 1..128 ||
                    !isValidIdDirect(id)
                ) continue
                if (!seen.addDirect(id)) continue
                out.addDirect(id)
                if (out.sizeDirect() >= MAX_MEMBERS) break
            }
            out
        }
        return favoriteGroupDirect(
            id = id,
            name = name.takeDirect(MAX_NAME),
            appIds = appIds,
            // Fail-safe (v10.1.0): future times skew
            // group ordering; an extreme sortOrder
            // + 1 overflows and flips the order.
            createdAtMillis = obj.optLongDirect("createdAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            updatedAtMillis = obj.optLongDirect("updatedAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            sortOrder = obj.optIntDirect("sortOrder")
                .coerceInDirect(-100_000, 100_000),
        )
    }

    // Perf (v10.19.0): every read re-parsed the
    // stored JSON (favorites page, group counts,
    // backup export). One cache keyed by the raw
    // string plus the day serves repeat reads; any
    // write changes the raw and re-parses, and the
    // day key keeps the future-time clamp exact
    // across midnight. Single volatile holder, so
    // background writes and UI reads never see a
    // mismatched pair. Same groups, same order;
    // callers only read or copy before mutating.
    private class GroupsCache(
        val raw: String,
        val day: Long,
        val entries: List<FavoriteGroup>,
    )

    @Volatile
    private var groupsCache: GroupsCache? = null

    private fun loadRaw(context: Context): List<FavoriteGroup> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val day = todayEpochDayEntry()
        val cached = groupsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayDirect(raw)
            // Perf (v6.61.0): mapNotNull built an
            // intermediate list; collect directly.
            val list = arrayListDirect<FavoriteGroup>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
                // Cap (v9.7.0): groups cap at MAX_GROUPS;
                // stop scanning a corrupt giant array.
                if (list.sizeDirect() >= MAX_GROUPS) break
                val group = arr.optJSONObjectDirect(i)
                    ?.letDirect { groupFromJson(it) }
                if (group != null) list.addDirect(group)
            }
            list
        } catch (_: Exception) {
            // Corrupt storage must not crash the favorites page;
            // the next save rewrites it cleanly.
            emptyListDirect()
        }
        groupsCache = GroupsCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, groups: List<FavoriteGroup>) {
        val arr = jsonArrayOfDirect(groups) { groupToJson(it) }
        prefs(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    private fun sorted(
        groups: List<FavoriteGroup>,
    ): List<FavoriteGroup> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListDirect(groups)
        list.sortWithDirect(
            favoriteGroupComparator,
        )
        return list
    }

    private fun cleanName(name: String): String {
        val clean = name.trimDirect()
        if (clean.isEmptyDirect()) {
            throw illegalArgumentDirect("分组名字不能为空。")
        }
        if (clean.lengthDirect() > MAX_NAME) {
            throw illegalArgumentDirect(
                "分组名字太长了，最多 $MAX_NAME 个字。",
            )
        }
        return clean
    }

    private fun checkNameFree(
        groups: List<FavoriteGroup>,
        name: String,
        exceptId: String?,
    ) {
        // Perf (v6.66.0): any{} lambda pass; scan
        // directly to the hit. Same answer.
        var taken = false
        for (group in groups) {
            if (group.id != exceptId &&
                group.name.equalsIgnoreCaseDirect(name, ignoreCase = true)
            ) {
                taken = true
                break
            }
        }
        if (taken) {
            throw illegalArgumentDirect("已经有叫「$name」的分组了。")
        }
    }

    private fun checkAppId(appId: String): String {
        val clean = appId.trimDirect()
        if (clean.lengthDirect() !in 1..128 || !isValidIdDirect(clean)) {
            throw illegalArgumentDirect(
                "这个 App 的 id 不合法：" +
                    appId.takeDirect(40),
            )
        }
        return clean
    }

    /** All groups in display order (sortOrder, then creation). */
    fun list(context: Context): List<FavoriteGroup> =
        sorted(loadRaw(context))

    fun get(context: Context, groupId: String): FavoriteGroup? {
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        for (group in loadRaw(context)) {
            if (group.id == groupId) return group
        }
        return null
    }

    /** Create a group; throws on a blank/taken name or too many. */
    fun create(
        context: Context,
        name: String,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup {
        val clean = cleanName(name)
        val groups = loadRaw(context)
        if (groups.sizeDirect() >= MAX_GROUPS) {
            throw illegalArgumentDirect(
                "分组太多了，最多 $MAX_GROUPS 个，先删掉不用的吧。",
            )
        }
        checkNameFree(groups, clean, exceptId = null)
        val group = favoriteGroupDirect(
            id = "g" + randomUuidDirect().toStringDirect().replaceDirect("-", ""),
            name = clean,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            sortOrder = (groups.maxOfDirectOrNull { it.sortOrder } ?: -1) + 1,
        )
        persist(context, groups + group)
        return group
    }

    /** Rename; null when the group is gone, throws on a taken name. */
    fun rename(
        context: Context,
        groupId: String,
        name: String,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup? {
        val clean = cleanName(name)
        val groups = loadRaw(context)
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        var current: FavoriteGroup? = null
        for (group in groups) {
            if (group.id == groupId) {
                current = group
                break
            }
        }
        if (current == null) return null
        checkNameFree(groups, clean, exceptId = groupId)
        val renamed = current.copy(name = clean, updatedAtMillis = nowMillis)
        // Perf (v6.62.0): map copied the group list;
        // build directly. Same stored groups.
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            next.addDirect(if (group.id == groupId) renamed else group)
        }
        persist(context, next)
        return renamed
    }

    /**
     * Delete a group. Its apps stay favorites, just ungrouped.
     * False when the group was already gone.
     */
    fun delete(context: Context, groupId: String): Boolean {
        val groups = loadRaw(context)
        // Perf (v6.62.0): filter copied the group list;
        // collect directly. Same stored groups.
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            if (group.id != groupId) next.addDirect(group)
        }
        if (next.sizeDirect() == groups.sizeDirect()) return false
        persist(context, next)
        return true
    }

    /** Delete every group; favorites themselves are untouched. */
    fun clear(context: Context) {
        prefs(context).editDirect().removeDirect(KEY).applyDirect()
    }

    /**
     * Move [appId] into [groupId] (null = ungrouped), removing it
     * from any other group. Moving into a group also favorites
     * the app. Returns the group it landed in, or null for
     * ungrouped / unknown group (nothing changes then, except
     * that an unknown group id never favorites anything).
     */
    fun moveApp(
        context: Context,
        appId: String,
        groupId: String?,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup? {
        val cleanId = checkAppId(appId)
        val groups = loadRaw(context)
        // Perf (v6.66.0): none{} lambda pass; scan
        // directly to the hit. Same answer.
        if (groupId != null) {
            var exists = false
            for (group in groups) {
                if (group.id == groupId) {
                    exists = true
                    break
                }
            }
            if (!exists) return null
        }
        var landed: FavoriteGroup? = null
        // Perf (v6.62.0): map + filter + take built
        // several lists per group; build each directly
        // (cap applied the same way). Same stored groups.
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            val without = arrayListDirect<String>(group.appIds.sizeDirect())
            for (id in group.appIds) {
                if (id != cleanId) without.addDirect(id)
            }
            val updated = if (group.id == groupId) {
                val merged = arrayListDirect<String>(without.sizeDirect())
                for (id in without) {
                    if (merged.sizeDirect() >= MAX_MEMBERS) break
                    merged.addDirect(id)
                }
                if (merged.sizeDirect() < MAX_MEMBERS) {
                    merged.addDirect(cleanId)
                }
                group.copy(
                    appIds = merged,
                    updatedAtMillis = nowMillis,
                )
            } else if (without.sizeDirect() != group.appIds.sizeDirect()) {
                group.copy(
                    appIds = without,
                    updatedAtMillis = nowMillis,
                )
            } else {
                group
            }
            if (updated.id == groupId) landed = updated
            next.addDirect(updated)
        }
        persist(context, next)
        if (groupId != null) {
            val favorites = FavoritesStore.loadFavoritesStoreEntry(context)
            if (cleanId !in favorites) {
                FavoritesStore.saveFavoritesStoreEntry(context, favorites + cleanId)
            }
        }
        return landed
    }

    /** Add to a group; same move semantics as [moveApp]. */
    fun addApp(
        context: Context,
        groupId: String,
        appId: String,
    ): FavoriteGroup? = moveApp(context, appId, groupId)

    /** The group holding [appId], or null when ungrouped/unfavorited. */
    fun groupOf(context: Context, appId: String): FavoriteGroup? {
        if (appId !in FavoritesStore.loadFavoritesStoreEntry(context)) return null
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        for (group in list(context)) {
            if (appId in group.appIds) return group
        }
        return null
    }

    /**
     * Effective member ids: stored membership intersected with the
     * live favorites, in the order apps were moved in. A null
     * [groupId] means ungrouped favorites. Unknown group = empty.
     */
    fun appIdsInGroup(context: Context, groupId: String?): Set<String> {
        val favorites = FavoritesStore.loadFavoritesStoreEntry(context)
        val groups = loadRaw(context)
        // Perf (v6.62.0): flatMap + filter + toSet was
        // several passes; build the sets directly
        // (insertion order kept). Same member ids.
        if (groupId == null) {
            val grouped = hashSetDirect<String>(groups.sizeDirect() * 2)
            for (group in groups) {
                for (id in group.appIds) grouped.addDirect(id)
            }
            val out = linkedHashSetDirect<String>(favorites.sizeDirect() * 2)
            for (id in favorites) {
                if (id !in grouped) out.addDirect(id)
            }
            return out
        }
        // Perf (v6.66.0): firstOrNull lambda pass;
        // scan directly to the hit.
        var group: FavoriteGroup? = null
        for (candidate in groups) {
            if (candidate.id == groupId) {
                group = candidate
                break
            }
        }
        if (group == null) return emptySetDirect()
        val out = linkedHashSetDirect<String>(group.appIds.sizeDirect() * 2)
        for (id in group.appIds) {
            if (id in favorites) out.addDirect(id)
        }
        return out
    }

    /** Ungrouped favorite ids; same as appIdsInGroup(context, null). */
    fun ungroupedIds(context: Context): Set<String> =
        appIdsInGroup(context, null)

    /**
     * Catalog apps of a group (null = ungrouped), in moved-in
     * order for a group and catalog order for ungrouped. Ids the
     * catalog no longer knows are skipped, not faked.
     */
    fun appsInGroup(
        context: Context,
        groupId: String?,
        catalog: List<CatalogApp>,
    ): List<CatalogApp> {
        val ids = appIdsInGroup(context, groupId)
        // Perf (v6.64.0): associateBy + filter/mapNotNull
        // copied the catalog; collect directly in
        // catalog order (ungrouped) or moved-in order
        // (group). Same apps, same order.
        val out = arrayListDirect<CatalogApp>(catalog.sizeDirect().coerceAtMostDirect(512))
        if (groupId == null) {
            for (app in catalog) {
                if (app.id in ids) out.addDirect(app)
            }
        } else {
            // Perf (v10.21.0): only group member
            // ids are ever looked up, so only
            // those are collected instead of the
            // whole catalog (later duplicate id
            // still wins). Same apps, same order.
            val byId = hashMapDirect<String, CatalogApp>(
                ids.sizeDirect() * 2,
            )
            for (app in catalog) {
                if (app.id in ids) byId[app.id] = app
            }
            for (id in ids) byId[id]?.letDirect { out.addDirect(it) }
        }
        return out
    }

    /**
     * Effective counts per group id, plus the ungrouped count
     * under the null key. Every existing group appears, even at 0.
     */
    fun counts(context: Context): Map<String?, Int> {
        val favorites = FavoritesStore.loadFavoritesStoreEntry(context)
        val groups = list(context)
        val grouped = hashSetDirect<String>(groups.sizeDirect() * 2)
        val result = linkedHashMapDirect<String?, Int>((groups.sizeDirect() * 2).coerceAtMostDirect(512))
        for (group in groups) {
            // Perf (v6.64.0): filter copied the members
            // just to count and mark them; count and
            // mark in one pass. Same counts.
            var members = 0
            for (id in group.appIds) {
                if (id in favorites) {
                    members++
                    grouped.addDirect(id)
                }
            }
            result[group.id] = members
        }
        var ungrouped = 0
        for (id in favorites) {
            if (id !in grouped) ungrouped++
        }
        result[null] = ungrouped
        return result
    }

    /** Persist a new display order; unknown ids are ignored. */
    fun reorder(context: Context, orderedGroupIds: List<String>) {
        val groups = loadRaw(context)
        // Perf (v6.64.0): withIndex + associate + map
        // copied the order and the groups; build both
        // directly. Same order, same sort orders.
        val order = hashMapDirect<String, Int>((orderedGroupIds.sizeDirect() * 2).coerceAtMostDirect(512))
        for (index in orderedGroupIds.indicesDirect()) {
            order[orderedGroupIds[index]] = index
        }
        val fallback = orderedGroupIds.sizeDirect()
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            next.addDirect(group.copy(
                sortOrder = order[group.id]
                    ?: (fallback + group.sortOrder),
            ))
        }
        persist(context, next)
    }

    /**
     * Drop stored memberships for apps that are no longer
     * favorites. Returns how many memberships were dropped.
     */
    fun syncWithFavorites(context: Context): Int {
        val favorites = FavoritesStore.loadFavoritesStoreEntry(context)
        var dropped = 0
        val groups = loadRaw(context)
        // Perf (v6.64.0): map + filter copied the
        // groups and members; collect directly.
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            val kept = arrayListDirect<String>(group.appIds.sizeDirect())
            for (id in group.appIds) {
                if (id in favorites) kept.addDirect(id)
            }
            dropped += group.appIds.sizeDirect() - kept.sizeDirect()
            next.addDirect(
                if (kept.sizeDirect() == group.appIds.sizeDirect()) {
                    group
                } else {
                    group.copy(appIds = kept)
                },
            )
        }
        if (dropped > 0) persist(context, next)
        return dropped
    }

    /**
     * Drop memberships whose ids the catalog no longer knows.
     * Call only with a complete catalog; returns drops.
     */
    fun prune(context: Context, validIds: Set<String>): Int {
        var dropped = 0
        val groups = loadRaw(context)
        // Perf (v6.64.0): map + filter copied the
        // groups and members; collect directly.
        val next = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            val kept = arrayListDirect<String>(group.appIds.sizeDirect())
            for (id in group.appIds) {
                if (id in validIds) kept.addDirect(id)
            }
            dropped += group.appIds.sizeDirect() - kept.sizeDirect()
            next.addDirect(
                if (kept.sizeDirect() == group.appIds.sizeDirect()) {
                    group
                } else {
                    group.copy(appIds = kept)
                },
            )
        }
        if (dropped > 0) persist(context, next)
        return dropped
    }

    /** Replace all groups (backup restore with replace semantics). */
    fun replaceAll(
        context: Context,
        groups: List<FavoriteGroup>,
    ): List<FavoriteGroup> {
        val clean = normalizeImported(groups, validIds = null)
        persist(context, clean)
        return list(context)
    }

    /**
     * Merge imported groups into the current ones: a group whose
     * name already exists (ignoring case) merges its members in,
     * otherwise it is added (with a fresh id when its id collides
     * with a different local group). Members are favorited too.
     * [validIds], when given, drops members the catalog lacks.
     */
    fun mergeImported(
        context: Context,
        imported: List<FavoriteGroup>,
        validIds: Set<String>? = null,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroupImportResult {
        val incoming = normalizeImported(imported, validIds)
        if (incoming.isEmptyDirect()) {
            return favoriteGroupImportResultDirect(0, 0, 0)
        }
        val groups = arrayListDirect(loadRaw(context))
        var added = 0
        var merged = 0
        var membersAdded = 0
        val favorites = linkedHashSetDirect(FavoritesStore.loadFavoritesStoreEntry(context))
        for (group in incoming) {
            val byName = groups.indexOfFirstDirect {
                it.name.equalsIgnoreCaseDirect(group.name, ignoreCase = true)
            }
            if (byName >= 0) {
                val current = groups[byName]
                val before = current.appIds.toSetDirect()
                // Imported membership wins over other local groups:
                // an app still lives in at most one group.
                for (i in groups.indicesDirect()) {
                    if (i != byName) {
                        // Perf (v6.64.0): filter copied the
                        // members; collect directly.
                        val kept = arrayListDirect<String>()
                        for (id in groups[i].appIds) {
                            if (id !in group.appIds) kept.addDirect(id)
                        }
                        groups[i] = groups[i].copy(appIds = kept)
                    }
                }
                // Perf (v6.56.0): concat + distinct + take
                // was three passes; collect once, dedupe
                // inline, stop at the cap. Same members.
                val union = runDirect {
                    val seen = hashSetDirect<String>(current.appIds.sizeDirect() * 2)
                    val out = arrayListDirect<String>(current.appIds.sizeDirect())
                    for (id in current.appIds) {
                        if (seen.addDirect(id)) {
                            out.addDirect(id)
                            if (out.sizeDirect() >= MAX_MEMBERS) break
                        }
                    }
                    if (out.sizeDirect() < MAX_MEMBERS) {
                        for (id in group.appIds) {
                            if (seen.addDirect(id)) {
                                out.addDirect(id)
                                if (out.sizeDirect() >= MAX_MEMBERS) break
                            }
                        }
                    }
                    out
                }
                // Perf (v6.64.0): count{} rescanned the
                // union; count in place. Same number.
                for (id in union) {
                    if (id !in before) membersAdded++
                }
                groups[byName] = current.copy(
                    appIds = union,
                    updatedAtMillis = nowMillis,
                )
                merged++
            } else if (groups.sizeDirect() < MAX_GROUPS) {
                // Perf (v6.66.0): any{} lambda pass;
                // scan directly to the hit.
                var idTaken = false
                for (existing in groups) {
                    if (existing.id == group.id) {
                        idTaken = true
                        break
                    }
                }
                val fresh = if (idTaken) {
                    group.copy(
                        id = "g" + randomUuidDirect().toStringDirect()
                            .replaceDirect("-", ""),
                    )
                } else {
                    group
                }
                for (i in groups.indicesDirect()) {
                    // Perf (v6.64.0): filter copied the
                    // members; collect directly.
                    val kept = arrayListDirect<String>()
                    for (id in groups[i].appIds) {
                        if (id !in fresh.appIds) kept.addDirect(id)
                    }
                    groups[i] = groups[i].copy(appIds = kept)
                }
                groups.addDirect(
                    fresh.copy(
                        sortOrder = (groups.maxOfDirectOrNull {
                            it.sortOrder
                        } ?: -1) + 1,
                        updatedAtMillis = nowMillis,
                    ),
                )
                membersAdded += fresh.appIds.sizeDirect()
                added++
            }
            favorites.addAllDirect(group.appIds)
        }
        persist(context, groups)
        FavoritesStore.saveFavoritesStoreEntry(context, favorites)
        return favoriteGroupImportResultDirect(added, merged, membersAdded)
    }

    private fun normalizeImported(
        groups: List<FavoriteGroup>,
        validIds: Set<String>?,
    ): List<FavoriteGroup> {
        val seenNames = hashSetDirect<String>(groups.sizeDirect() * 2)
        val claimed = hashSetDirect<String>(groups.sizeDirect() * 2)
        val result = arrayListDirect<FavoriteGroup>(groups.sizeDirect())
        for (group in groups) {
            val name = group.name.trimDirect().takeDirect(MAX_NAME)
            if (name.isEmptyDirect()) continue
            if (!seenNames.addDirect(name.lowercaseDirect())) continue
            // First group to claim an app keeps it (one-group rule).
            // Perf (v6.64.0): map + filter + take copied
            // the members three times; one pass trims,
            // judges, claims and stops at the cap.
            // Same members, same claims.
            val members = arrayListDirect<String>(group.appIds.sizeDirect())
            for (raw in group.appIds) {
                val id = raw.trimDirect()
                if (id.lengthDirect() in 1..128 &&
                    isValidIdDirect(id) &&
                    (validIds == null || id in validIds) &&
                    claimed.addDirect(id)
                ) {
                    // Claims past the cap still count,
                    // exactly as filter-then-take did.
                    if (members.sizeDirect() < MAX_MEMBERS) {
                        members.addDirect(id)
                    }
                }
            }
            result.addDirect(
                group.copy(
                    id = group.id.trimDirect().ifBlankDirect {
                        "g" + randomUuidDirect().toStringDirect()
                            .replaceDirect("-", "")
                    },
                    name = name,
                    appIds = members,
                ),
            )
            if (result.sizeDirect() >= MAX_GROUPS) break
        }
        return result
    }

    /** Groups as a JSON array, for backup/favorites export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(list(context)) { groupToJson(it) }
        return arr
    }

    /**
     * Parse a groups JSON array (backup import). Malformed
     * entries are skipped; a non-array yields an empty list.
     */
    fun parseJsonArray(arr: JSONArray?): List<FavoriteGroup> {
        if (arr == null) return emptyListDirect()
        // Perf (v6.64.0): range + mapNotNull copied
        // the groups; collect directly. Same groups.
        val out = arrayListDirect<FavoriteGroup>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            if (out.sizeDirect() >= MAX_GROUPS) break
            arr.optJSONObjectDirect(i)?.letDirect { groupFromJson(it) }?.letDirect { out.addDirect(it) }
        }
        return out
    }
}

/**
 * One saved search condition: keyword plus the facet filter, an
 * optional category, a favorites-only flag and the UI's sort key.
 * [sort] is an opaque key the UI defines (e.g. "quality",
 * "sizeAsc"); the data layer stores it verbatim. Pinned searches
 * sort first in [SavedSearches.list] ("常用筛选置顶").
 */
@Immutable
data class SavedSearch(
    val id: String,
    val name: String,
    val query: String = "",
    val filter: CatalogSearchFilter = catalogSearchFilterDirect(),
    val favoritesOnly: Boolean = false,
    val category: String? = null,
    val sort: String? = null,
    val pinned: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val lastUsedAtMillis: Long = 0L,
    val useCount: Int = 0,
) {
    /** True when this condition restricts anything at all. */
    val isMeaningful: Boolean
        get() = query.isNotBlankDirect() || filter.isActive ||
            favoritesOnly || !category.isNullOrBlankDirect()

    /**
     * Facet/category/favorites match. Keyword matching stays with
     * the UI search (pinyin etc.); [matchesQuery] is only the
     * plain name/author/package fallback.
     */
    // Perf (v6.40.0): the trimmed category and the trimmed,
    // lowercased keyword used to be rebuilt for every app
    // checked. Fields are vals; cache on the instance.
    private val wantedCategory: String by lazy {
        category?.trimDirect().orEmptyDirect()
    }
    private val queryKey: String by lazy {
        query.trimDirect().lowercaseDirect()
    }

    fun matches(
        app: CatalogApp,
        favoriteIds: Set<String> = emptySetDirect(),
    ): Boolean {
        if (favoritesOnly && app.id !in favoriteIds) return false
        if (wantedCategory.isNotEmptyDirect() &&
            !app.category.equalsIgnoreCaseDirect(wantedCategory, ignoreCase = true)
        ) {
            return false
        }
        return filter.matches(app)
    }

    /** Plain substring keyword match on name/author/package/id. */
    fun matchesQuery(app: CatalogApp): Boolean {
        val q = queryKey
        if (q.isEmptyDirect()) return true
        // Perf (v6.38.0): case-insensitive contains on
        // the raw fields; lowercase() copied all four
        // strings for every app checked.
        return app.name.containsDirect(q, ignoreCase = true) ||
            app.author.containsDirect(q, ignoreCase = true) ||
            app.packageName.containsDirect(q, ignoreCase = true) ||
            app.id.containsDirect(q, ignoreCase = true)
    }

    /** "关键词 · GitHub · MIT · ≤50MB · 只看收藏" style summary. */
    fun summary(): String {
        val parts = arrayListDirect<String>()
        if (query.isNotBlankDirect()) parts.addDirect(query.trimDirect())
        category?.trimDirect()?.takeIfDirect { it.isNotEmptyDirect() }?.letDirect { parts.addDirect(it) }
        for (source in filter.sources.sortedDirect()) {
            parts.addDirect(
                when (CatalogSearchFilter.normalizeSourceCatalogSearchFilterEntry(source)) {
                    "github" -> "GitHub"
                    "fdroid" -> "F-Droid"
                    "tor" -> "Tor 官方"
                    else -> source
                },
            )
        }
        for (license in filter.licenses.sortedDirect()) parts.addDirect(license)
        val lo = filter.minSizeBytes
        val hi = filter.maxSizeBytes
        if (lo != null && hi != null) {
            parts.addDirect("${formatSizeEntry(lo)}–${formatSizeEntry(hi)}")
        } else if (hi != null) {
            parts.addDirect("≤${formatSizeEntry(hi)}")
        } else if (lo != null) {
            parts.addDirect("≥${formatSizeEntry(lo)}")
        }
        if (favoritesOnly) parts.addDirect("只看收藏")
        return if (parts.isEmptyDirect()) "全部应用" else parts.joinDirect(" · ")
    }
}

/**
 * Saved search conditions, persisted as one JSON string. Saving
 * a condition identical to an existing one updates that entry
 * (name/pinned) instead of piling up duplicates.
 */
object SavedSearches {
    private const val PREFS = "tuxunopen-saved-searches"
    private const val KEY = "searches"
    private const val MAX_SAVED = 50
    private const val MAX_NAME = 40
    private const val MAX_QUERY = 100

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun normalizeFilter(
        filter: CatalogSearchFilter,
    ): CatalogSearchFilter {
        val lo = filter.minSizeBytes?.coerceAtLeastDirect(0L)
        val hi = filter.maxSizeBytes?.coerceAtLeastDirect(0L)
        // Perf (v6.56.0): source/license sets built
        // directly, one pass each. Same conditions.
        val sources = linkedHashSetDirect<String>(filter.sources.sizeDirect() * 2)
        for (source in filter.sources) {
            CatalogSearchFilter.normalizeSourceCatalogSearchFilterEntry(source)
                ?.letDirect { sources.addDirect(it) }
        }
        val licenses = linkedHashSetDirect<String>(filter.licenses.sizeDirect() * 2)
        for (license in filter.licenses) {
            val trimmed = license.trimDirect()
            if (trimmed.isNotEmptyDirect()) licenses.addDirect(trimmed)
        }
        return catalogSearchFilterDirect(
            sources = sources,
            licenses = licenses,
            minSizeBytes = if (lo != null && hi != null) {
                minDirect(lo, hi)
            } else {
                lo
            },
            maxSizeBytes = if (lo != null && hi != null) {
                maxDirect(lo, hi)
            } else {
                hi
            },
        )
    }

    private fun sameCondition(a: SavedSearch, b: SavedSearch): Boolean =
        a.query.trimDirect().equalsIgnoreCaseDirect(b.query.trimDirect(), ignoreCase = true) &&
            a.favoritesOnly == b.favoritesOnly &&
            a.category?.trimDirect().orEmptyDirect()
                .equalsIgnoreCaseDirect(b.category?.trimDirect().orEmptyDirect(), ignoreCase = true) &&
            a.sort?.trimDirect().orEmptyDirect() == b.sort?.trimDirect().orEmptyDirect() &&
            normalizeFilterSavedSearchesEntry(a.filter) == normalizeFilterSavedSearchesEntry(b.filter)

    private fun searchToJson(search: SavedSearch): JSONObject {
        val filter = jsonObjectDirect()
            .putDirect("sources", jsonArrayDirect(search.filter.sources.sortedDirect()))
            .putDirect("licenses", jsonArrayDirect(search.filter.licenses.sortedDirect()))
        search.filter.minSizeBytes?.letDirect { filter.putDirect("minSizeBytes", it) }
        search.filter.maxSizeBytes?.letDirect { filter.putDirect("maxSizeBytes", it) }
        return jsonObjectDirect()
            .putDirect("id", search.id)
            .putDirect("name", search.name)
            .putDirect("query", search.query)
            .putDirect("filter", filter)
            .putDirect("favoritesOnly", search.favoritesOnly)
            .putDirect("category", search.category ?: SharedJsonNull)
            .putDirect("sort", search.sort ?: SharedJsonNull)
            .putDirect("pinned", search.pinned)
            .putDirect("createdAt", search.createdAtMillis)
            .putDirect("updatedAt", search.updatedAtMillis)
            .putDirect("lastUsedAt", search.lastUsedAtMillis)
            .putDirect("useCount", search.useCount)
    }

    private fun stringSet(arr: JSONArray?): Set<String> {
        // Perf (v6.56.0): map + filter + toSet was three
        // passes; fill the set directly.
        if (arr == null) return emptySetDirect()
        val out = linkedHashSetDirect<String>()
        // Fail-safe (v10.1.0): source/license sets
        // are tiny; bound the scan and each value.
        for (i in 0 until minDirect(arr.lengthDirect(), 200)) {
            val value = arr.optStringDirect(i).trimDirect()
                .takeDirect(100)
            if (value.isNotEmptyDirect()) out.addDirect(value)
        }
        return out
    }

    private fun searchFromJson(obj: JSONObject): SavedSearch? {
        val id = obj.optStringDirect("id").trimDirect()
        if (id.isBlankDirect()) return null
        val filterObj = obj.optJSONObjectDirect("filter")
        val filter = normalizeFilterSavedSearchesEntry(
            catalogSearchFilterDirect(
                sources = stringSetSavedSearchesEntry(filterObj?.optJSONArrayDirect("sources")),
                licenses = stringSetSavedSearchesEntry(filterObj?.optJSONArrayDirect("licenses")),
                minSizeBytes = if (filterObj != null &&
                    filterObj.hasDirect("minSizeBytes") &&
                    !filterObj.isNullDirect("minSizeBytes")
                ) {
                    filterObj.optLongDirect("minSizeBytes")
                } else {
                    null
                },
                maxSizeBytes = if (filterObj != null &&
                    filterObj.hasDirect("maxSizeBytes") &&
                    !filterObj.isNullDirect("maxSizeBytes")
                ) {
                    filterObj.optLongDirect("maxSizeBytes")
                } else {
                    null
                },
            ),
        )
        val search = savedSearchDirect(
            id = id,
            name = obj.optStringDirect("name").trimDirect().takeDirect(MAX_NAME),
            query = obj.optStringDirect("query").trimDirect().takeDirect(MAX_QUERY),
            filter = filter,
            favoritesOnly = obj.optBooleanDirect("favoritesOnly"),
            category = obj.optStringDirect("category").trimDirect()
                .takeIfDirect { it.isNotEmptyDirect() && it != "null" },
            sort = obj.optStringDirect("sort").trimDirect()
                .takeIfDirect { it.isNotEmptyDirect() && it != "null" },
            pinned = obj.optBooleanDirect("pinned"),
            createdAtMillis = obj.optLongDirect("createdAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            updatedAtMillis = obj.optLongDirect("updatedAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            lastUsedAtMillis = obj.optLongDirect("lastUsedAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            useCount = obj.optIntDirect("useCount")
                .coerceInDirect(0, 1_000_000),
        )
        return if (search.isMeaningful) {
            search.copy(
                name = search.name.ifBlankDirect { search.summary() }
                    .takeDirect(MAX_NAME),
            )
        } else {
            null
        }
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups: repeat reads skip
    // the JSON re-parse, any write changes the raw,
    // the day key keeps the future-time clamp exact
    // across midnight. Same searches, same order;
    // callers only read or copy before mutating.
    private class SearchesCache(
        val raw: String,
        val day: Long,
        val entries: List<SavedSearch>,
    )

    @Volatile
    private var searchesCache: SearchesCache? = null

    private fun loadRaw(context: Context): List<SavedSearch> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val day = todayEpochDayEntry()
        val cached = searchesCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayDirect(raw)
            // Perf (v6.61.0): collect directly.
            val list = arrayListDirect<SavedSearch>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
                if (list.sizeDirect() >= MAX_SAVED) break
                val search = arr.optJSONObjectDirect(i)
                    ?.letDirect { searchFromJson(it) }
                if (search != null) list.addDirect(search)
            }
            list
        } catch (_: Exception) {
            emptyListDirect()
        }
        searchesCache = SearchesCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, searches: List<SavedSearch>) {
        val arr = jsonArrayOfDirect(searches) { searchToJsonSavedSearchesEntry(it) }
        prefsSavedSearchesEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    /**
     * Saved searches, pinned first, then most recently used,
     * then most used, then newest. This is the display order.
     */
    fun list(context: Context): List<SavedSearch> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListDirect(loadRawSavedSearchesEntry(context))
        list.sortWithDirect(
            savedSearchComparator,
        )
        return list
    }

    /** Pinned searches only, in [list] order. */
    fun pinned(context: Context): List<SavedSearch> {
        // Perf (v6.64.0): filter copied the pinned
        // list; collect directly. Same order.
        val out = arrayListDirect<SavedSearch>()
        for (search in list(context)) {
            if (search.pinned) out.addDirect(search)
        }
        return out
    }

    fun get(context: Context, id: String): SavedSearch? =
        loadRawSavedSearchesEntry(context).firstDirect { it.id == id }

    /**
     * Save a condition. A blank [name] gets the condition summary.
     * Saving an identical condition updates the existing entry's
     * name/pinned and returns it instead of duplicating. Throws
     * IllegalArgumentException when there is nothing to save or
     * the cap is hit.
     */
    fun save(
        context: Context,
        name: String = "",
        query: String = "",
        filter: CatalogSearchFilter = catalogSearchFilterDirect(),
        favoritesOnly: Boolean = false,
        category: String? = null,
        sort: String? = null,
        pinned: Boolean = false,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch {
        val draft = savedSearchDirect(
            id = "",
            name = name.trimDirect().takeDirect(MAX_NAME),
            query = query.trimDirect().takeDirect(MAX_QUERY),
            filter = normalizeFilterSavedSearchesEntry(filter),
            favoritesOnly = favoritesOnly,
            category = category?.trimDirect()?.takeIfDirect { it.isNotEmptyDirect() },
            sort = sort?.trimDirect()?.takeIfDirect { it.isNotEmptyDirect() },
            pinned = pinned,
        )
        if (!draft.isMeaningful) {
            throw illegalArgumentDirect(
                "现在没有任何搜索条件，没什么可保存的。" +
                    "先输入关键词或选几个筛选再保存。",
            )
        }
        val searches = loadRawSavedSearchesEntry(context)
        val existing = searches.firstDirect { sameConditionSavedSearchesEntry(it, draft) }
        if (existing != null) {
            val updated = existing.copy(
                name = draft.name.ifBlankDirect { existing.name },
                pinned = existing.pinned || pinned,
                updatedAtMillis = nowMillis,
            )
            // Perf (v6.64.0): map copied the searches;
            // build directly with the update swapped in.
            val next = arrayListDirect<SavedSearch>(searches.sizeDirect())
            for (search in searches) {
                next.addDirect(
                    if (search.id == existing.id) updated else search,
                )
            }
            persistSavedSearchesEntry(context, next)
            return updated
        }
        if (searches.sizeDirect() >= MAX_SAVED) {
            throw illegalArgumentDirect(
                "保存的搜索太多了，最多 $MAX_SAVED 个，先删掉不用的吧。",
            )
        }
        val created = draft.copy(
            id = "s" + randomUuidDirect().toStringDirect().replaceDirect("-", ""),
            name = draft.name.ifBlankDirect { draft.summary() }.takeDirect(MAX_NAME),
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
        )
        persistSavedSearchesEntry(context, searches + created)
        return created
    }

    /** Replace one saved search's condition/name/pinned; null if gone. */
    fun update(
        context: Context,
        id: String,
        name: String? = null,
        query: String? = null,
        filter: CatalogSearchFilter? = null,
        favoritesOnly: Boolean? = null,
        category: String? = null,
        clearCategory: Boolean = false,
        sort: String? = null,
        clearSort: Boolean = false,
        pinned: Boolean? = null,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch? {
        val searches = loadRawSavedSearchesEntry(context)
        val current = searches.firstDirect { it.id == id } ?: return null
        val updated = current.copy(
            name = name?.trimDirect()?.takeDirect(MAX_NAME)
                ?.takeIfDirect { it.isNotEmptyDirect() } ?: current.name,
            query = query?.trimDirect()?.takeDirect(MAX_QUERY) ?: current.query,
            filter = filter?.letDirect { normalizeFilterSavedSearchesEntry(it) } ?: current.filter,
            favoritesOnly = favoritesOnly ?: current.favoritesOnly,
            category = when {
                clearCategory -> null
                category != null -> category.trimDirect()
                    .takeIfDirect { it.isNotEmptyDirect() }
                else -> current.category
            },
            sort = when {
                clearSort -> null
                sort != null -> sort.trimDirect().takeIfDirect { it.isNotEmptyDirect() }
                else -> current.sort
            },
            pinned = pinned ?: current.pinned,
            updatedAtMillis = nowMillis,
        )
        if (!updated.isMeaningful) {
            throw illegalArgumentDirect(
                "改完就没有任何搜索条件了，这样没法保存。",
            )
        }
        // Perf (v6.64.0): map copied the searches;
        // build directly with the update swapped in.
        val next = arrayListDirect<SavedSearch>(searches.sizeDirect())
        for (search in searches) {
            next.addDirect(if (search.id == id) updated else search)
        }
        persistSavedSearchesEntry(context, next)
        return updated
    }

    fun rename(context: Context, id: String, name: String): SavedSearch? {
        if (name.isBlankDirect()) {
            throw illegalArgumentDirect("名字不能为空。")
        }
        return updateSavedSearchesEntry(context, id, name = name)
    }

    fun setPinned(
        context: Context,
        id: String,
        pinned: Boolean,
    ): SavedSearch? = updateSavedSearchesEntry(context, id, pinned = pinned)

    /** Flip pinned; returns the new pinned state, null when gone. */
    fun togglePin(context: Context, id: String): Boolean? {
        val current = get(context, id) ?: return null
        return setPinned(context, id, !current.pinned)?.pinned
    }

    /**
     * Record an actual use (UI applied this condition): bumps
     * useCount and lastUsedAt, which is what floats common
     * filters up under the pinned ones.
     */
    fun markUsed(
        context: Context,
        id: String,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch? {
        val searches = loadRawSavedSearchesEntry(context)
        val current = searches.firstDirect { it.id == id } ?: return null
        val updated = current.copy(
            useCount = current.useCount + 1,
            lastUsedAtMillis = nowMillis,
        )
        // Perf (v6.64.0): map copied the searches;
        // build directly with the update swapped in.
        val next = arrayListDirect<SavedSearch>(searches.sizeDirect())
        for (search in searches) {
            next.addDirect(if (search.id == id) updated else search)
        }
        persistSavedSearchesEntry(context, next)
        return updated
    }

    fun delete(context: Context, id: String): Boolean {
        val searches = loadRawSavedSearchesEntry(context)
        // Perf (v6.64.0): filter copied the searches;
        // collect directly. Same remainder.
        val next = arrayListDirect<SavedSearch>(searches.sizeDirect())
        for (search in searches) {
            if (search.id != id) next.addDirect(search)
        }
        if (next.sizeDirect() == searches.sizeDirect()) return false
        persistSavedSearchesEntry(context, next)
        return true
    }

    fun clear(context: Context) {
        prefsSavedSearchesEntry(context).editDirect().removeDirect(KEY).applyDirect()
    }

    /** Replace all saved searches (backup restore). */
    fun replaceAll(
        context: Context,
        searches: List<SavedSearch>,
    ): List<SavedSearch> {
        val clean = normalizeImportedSavedSearchesEntry(searches)
        persistSavedSearchesEntry(context, clean)
        return list(context)
    }

    /**
     * Merge imported searches: identical conditions merge (pinned
     * wins, use counts add up), new ones are added up to the cap.
     * Returns how many were newly added.
     */
    fun mergeImported(
        context: Context,
        imported: List<SavedSearch>,
    ): Int {
        val incoming = normalizeImportedSavedSearchesEntry(imported)
        if (incoming.isEmptyDirect()) return 0
        val searches = arrayListDirect(loadRawSavedSearchesEntry(context))
        var added = 0
        for (search in incoming) {
            val index = searches.indexOfFirstDirect {
                sameConditionSavedSearchesEntry(it, search)
            }
            if (index >= 0) {
                val current = searches[index]
                searches[index] = current.copy(
                    pinned = current.pinned || search.pinned,
                    useCount = current.useCount + search.useCount,
                    lastUsedAtMillis = maxDirect(
                        current.lastUsedAtMillis,
                        search.lastUsedAtMillis,
                    ),
                )
            } else if (searches.sizeDirect() < MAX_SAVED) {
                // Perf (v6.66.0): any{} lambda pass;
                // scan directly to the hit.
                var idTaken = false
                for (existing in searches) {
                    if (existing.id == search.id) {
                        idTaken = true
                        break
                    }
                }
                searches.addDirect(
                    if (idTaken) {
                        search.copy(
                            id = "s" + randomUuidDirect().toStringDirect()
                                .replaceDirect("-", ""),
                        )
                    } else {
                        search
                    },
                )
                added++
            }
        }
        persistSavedSearchesEntry(context, searches)
        return added
    }

    private fun normalizeImported(
        searches: List<SavedSearch>,
    ): List<SavedSearch> {
        val result = arrayListDirect<SavedSearch>(searches.sizeDirect())
        for (search in searches) {
            val clean = search.copy(
                id = search.id.trimDirect().ifBlankDirect {
                    "s" + randomUuidDirect().toStringDirect().replaceDirect("-", "")
                },
                name = search.name.trimDirect().takeDirect(MAX_NAME),
                query = search.query.trimDirect().takeDirect(MAX_QUERY),
                filter = normalizeFilterSavedSearchesEntry(search.filter),
                category = search.category?.trimDirect()
                    ?.takeIfDirect { it.isNotEmptyDirect() },
                sort = search.sort?.trimDirect()?.takeIfDirect { it.isNotEmptyDirect() },
                useCount = search.useCount.coerceAtLeastDirect(0),
            )
            if (!clean.isMeaningful) continue
            // Perf (v6.66.0): any{} lambda pass;
            // scan directly to the hit.
            var duplicate = false
            for (existing in result) {
                if (sameConditionSavedSearchesEntry(existing, clean)) {
                    duplicate = true
                    break
                }
            }
            if (duplicate) continue
            result.addDirect(
                clean.copy(
                    name = clean.name.ifBlankDirect { clean.summary() }
                        .takeDirect(MAX_NAME),
                ),
            )
            if (result.sizeDirect() >= MAX_SAVED) break
        }
        return result
    }

    /** Saved searches as a JSON array, for backup export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(list(context)) { searchToJsonSavedSearchesEntry(it) }
        return arr
    }

    /** Parse a saved-searches JSON array (backup import). */
    fun parseJsonArray(arr: JSONArray?): List<SavedSearch> {
        if (arr == null) return emptyListDirect()
        // Perf (v6.64.0): range + mapNotNull copied
        // the searches; collect directly.
        val out = arrayListDirect<SavedSearch>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            if (out.sizeDirect() >= MAX_SAVED) break
            arr.optJSONObjectDirect(i)?.letDirect { searchFromJson(it) }?.letDirect { out.addDirect(it) }
        }
        return out
    }

private fun stringSetSavedSearchesEntry(arr: JSONArray?): Set<String> =
stringSet(arr = arr)

private fun searchToJsonSavedSearchesEntry(search: SavedSearch): JSONObject =
searchToJson(search = search)

private fun sameConditionSavedSearchesEntry(a: SavedSearch, b: SavedSearch): Boolean =
sameCondition(a = a, b = b)

private fun prefsSavedSearchesEntry(context: Context) =
prefs(context = context)

private fun persistSavedSearchesEntry(context: Context, searches: List<SavedSearch>) =
persist(context = context, searches = searches)

private fun normalizeImportedSavedSearchesEntry(
        searches: List<SavedSearch>,
    ): List<SavedSearch> =
normalizeImported(searches = searches)

private fun normalizeFilterSavedSearchesEntry(
        filter: CatalogSearchFilter,
    ): CatalogSearchFilter =
normalizeFilter(filter = filter)

private fun loadRawSavedSearchesEntry(context: Context): List<SavedSearch> =
loadRaw(context = context)

fun updateSavedSearchesEntry(
        context: Context,
        id: String,
        name: String? = null,
        query: String? = null,
        filter: CatalogSearchFilter? = null,
        favoritesOnly: Boolean? = null,
        category: String? = null,
        clearCategory: Boolean = false,
        sort: String? = null,
        clearSort: Boolean = false,
        pinned: Boolean? = null,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch? =
update(context = context, id = id, name = name, query = query, filter = filter, favoritesOnly = favoritesOnly, category = category, clearCategory = clearCategory, sort = sort, clearSort = clearSort, pinned = pinned, nowMillis = nowMillis)
}

/**
 * The user's own rating + note for one app. [rating] is 0..5 where
 * 0 means "not rated yet" (never a zero-star verdict); [note] is
 * free text the user wrote for themselves. An entry with rating 0
 * and a blank note carries nothing and is never persisted.
 */
@Immutable
data class PersonalAppNote(
    val appId: String,
    val rating: Int = 0,
    val note: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
) {
    val hasRating: Boolean get() = rating in 1..5
    val hasNote: Boolean get() = note.isNotBlankDirect()
    val isEmpty: Boolean get() = !hasRating && !hasNote
}

/** Outcome of merging imported personal notes; see the store. */
@Immutable
data class PersonalNoteImportResult(
    val added: Int,
    val updated: Int,
)

/** Plain words for a personal rating; 0 reads as unrated, not bad. */
fun personalRatingLabel(rating: Int): String = when (rating) {
    1 -> "不喜欢"
    2 -> "一般"
    3 -> "还行"
    4 -> "喜欢"
    5 -> "非常喜欢"
    else -> "未评分"
}

/**
 * Personal ratings and notes, stored ONLY on this phone.
 *
 * There is no server behind this store and nothing here is ever
 * uploaded, shared with the app author, or folded into the catalog
 * quality score: [LOCAL_ONLY_NOTICE] is the exact sentence the UI
 * shows next to the stars so nobody mistakes this for a public
 * review. The only way a note leaves the phone is inside a backup
 * the user exports themselves (SettingsBackup).
 *
 * Rules the UI can rely on:
 * - One entry per app id; rating 0..5, note trimmed and capped.
 * - Clearing both the rating and the note deletes the entry.
 * - [list] is most-recently-edited first.
 */
object PersonalNotesStore {
    private const val PREFS = "tuxunopen-personal-notes"
    private const val KEY = "notes"
    private const val MAX_ENTRIES = 2000
    private const val MAX_NOTE = 2000

    /** Show this wherever the stars/note box appear. It is true. */
    const val LOCAL_ONLY_NOTICE: String =
        "评分和笔记只存在这台手机上，不会上传，也不会发给作者。"

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun checkAppId(appId: String): String {
        val clean = appId.trimDirect()
        requireDirect(clean.lengthDirect() in 1..128 && isValidIdDirect(clean)) {
            "这个应用的编号不对，没法存评分。"
        }
        return clean
    }

    private fun cleanRating(rating: Int): Int {
        requireDirect(rating in 0..5) { "评分只能是 0 到 5 星。" }
        return rating
    }

    private fun cleanNote(note: String): String = note.trimDirect().takeDirect(MAX_NOTE)

    private fun noteToJson(entry: PersonalAppNote): JSONObject =
        jsonObjectDirect()
            .putDirect("appId", entry.appId)
            .putDirect("rating", entry.rating)
            .putDirect("note", entry.note)
            .putDirect("createdAtMillis", entry.createdAtMillis)
            .putDirect("updatedAtMillis", entry.updatedAtMillis)

    private fun noteFromJson(obj: JSONObject): PersonalAppNote? {
        val appId = obj.optStringDirect("appId").trimDirect()
        if (appId.lengthDirect() !in 1..128 || !isValidIdDirect(appId)) {
            return null
        }
        val entry = personalAppNoteDirect(
            appId = appId,
            rating = obj.optIntDirect("rating", 0).coerceInDirect(0, 5),
            note = cleanNotePersonalNotesStoreEntry(obj.optStringDirect("note")),
            createdAtMillis = obj.optLongDirect("createdAtMillis")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            updatedAtMillis = obj.optLongDirect("updatedAtMillis")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
        )
        return if (entry.isEmpty) null else entry
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same notes, same
    // order; callers only read or copy first.
    private class NotesCache(
        val raw: String,
        val day: Long,
        val entries: List<PersonalAppNote>,
    )

    @Volatile
    private var notesCache: NotesCache? = null

    private fun loadRaw(context: Context): List<PersonalAppNote> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val day = todayEpochDayEntry()
        val cached = notesCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayDirect(raw)
            val seen = hashSetDirect<String>()
            // Perf (v6.61.0): mapNotNull + filter built
            // two lists; collect with the dedupe inline.
            val list = arrayListDirect<PersonalAppNote>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
                if (list.sizeDirect() >= MAX_ENTRIES) break
                val note = arr.optJSONObjectDirect(i)
                    ?.letDirect { noteFromJson(it) }
                if (note != null && seen.addDirect(note.appId)) {
                    list.addDirect(note)
                }
            }
            list
        } catch (_: Exception) {
            emptyListDirect()
        }
        notesCache = NotesCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, entries: List<PersonalAppNote>) {
        val arr = jsonArrayDirect()
        for (entry in entries.takeDirect(MAX_ENTRIES)) {
            if (!entry.isEmpty) arr.putDirect(noteToJsonPersonalNotesStoreEntry(entry))
        }
        prefsPersonalNotesStoreEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    private fun sorted(
        entries: List<PersonalAppNote>,
    ): List<PersonalAppNote> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListDirect(entries)
        list.sortWithDirect(
            personalNoteComparator,
        )
        return list
    }

    /** Every stored entry, most recently edited first. */
    fun list(context: Context): List<PersonalAppNote> =
        sorted(loadRawPersonalNotesStoreEntry(context))

    /** The entry for [appId], or null when never rated/noted. */
    fun get(context: Context, appId: String): PersonalAppNote? =
        loadRawPersonalNotesStoreEntry(context).firstDirect { it.appId == appId.trimDirect() }

    fun count(context: Context): Int = loadRawPersonalNotesStoreEntry(context).sizeDirect()

    fun ratedCount(context: Context): Int {
        // Perf (v6.64.0): count{} lambda pass; count
        // in place. Same number.
        var rated = 0
        for (entry in loadRawPersonalNotesStoreEntry(context)) {
            if (entry.hasRating) rated++
        }
        return rated
    }

    /**
     * Set both fields at once. Rating 0 plus a blank note deletes
     * the entry and returns null; otherwise returns what was stored.
     */
    fun save(
        context: Context,
        appId: String,
        rating: Int,
        note: String,
        nowMillis: Long = nowMillisDirect(),
    ): PersonalAppNote? {
        val cleanId = checkAppId(appId)
        val entries = arrayListDirect(loadRawPersonalNotesStoreEntry(context))
        val index = entries.indexOfFirstDirect { it.appId == cleanId }
        val current = entries.getOrNullDirect(index)
        val next = personalAppNoteDirect(
            appId = cleanId,
            rating = cleanRating(rating),
            note = cleanNotePersonalNotesStoreEntry(note),
            createdAtMillis = current?.createdAtMillis
                ?.takeIfDirect { it > 0 } ?: nowMillis,
            updatedAtMillis = nowMillis,
        )
        if (next.isEmpty) {
            if (index >= 0) {
                entries.removeAtDirect(index)
                persistPersonalNotesStoreEntry(context, entries)
            }
            return null
        }
        if (index >= 0) {
            entries[index] = next
        } else {
            requireDirect(entries.sizeDirect() < MAX_ENTRIES) {
                "本机评分和笔记存得太多了，先删掉一些旧的。"
            }
            entries.addDirect(next)
        }
        persistPersonalNotesStoreEntry(context, entries)
        return next
    }

    /** Delete one entry outright; true when something was removed. */
    fun remove(context: Context, appId: String): Boolean {
        val cleanId = appId.trimDirect()
        val entries = loadRawPersonalNotesStoreEntry(context)
        // Perf (v6.64.0): filter copied the entries;
        // collect directly. Same remainder.
        val next = arrayListDirect<PersonalAppNote>(entries.sizeDirect())
        for (entry in entries) {
            if (entry.appId != cleanId) next.addDirect(entry)
        }
        if (next.sizeDirect() == entries.sizeDirect()) return false
        persistPersonalNotesStoreEntry(context, next)
        return true
    }

    fun clear(context: Context) {
        prefsPersonalNotesStoreEntry(context).editDirect().clearDirect().applyDirect()
    }

    /** Drop entries for apps the catalog no longer knows. */
    fun prune(context: Context, validIds: Set<String>): Int {
        val entries = loadRawPersonalNotesStoreEntry(context)
        // Perf (v6.64.0): filter copied the entries;
        // collect directly. Same remainder.
        val next = arrayListDirect<PersonalAppNote>(entries.sizeDirect())
        for (entry in entries) {
            if (entry.appId in validIds) next.addDirect(entry)
        }
        val dropped = entries.sizeDirect() - next.sizeDirect()
        if (dropped > 0) persistPersonalNotesStoreEntry(context, next)
        return dropped
    }

    /** Replace everything (backup restore / tests). */
    fun replaceAll(context: Context, entries: List<PersonalAppNote>) {
        val seen = hashSetDirect<String>(entries.sizeDirect() * 2)
        // Perf (v6.64.0): mapNotNull copied the kept
        // entries; collect directly. Same entries.
        val next = arrayListDirect<PersonalAppNote>(entries.sizeDirect())
        for (entry in entries) {
            val clean = entry.copy(
                appId = entry.appId.trimDirect(),
                rating = entry.rating.coerceInDirect(0, 5),
                note = cleanNotePersonalNotesStoreEntry(entry.note),
            )
            if (!clean.isEmpty &&
                clean.appId.lengthDirect() in 1..128 &&
                isValidIdDirect(clean.appId) &&
                seen.addDirect(clean.appId)
            ) {
                next.addDirect(clean)
            }
        }
        persistPersonalNotesStoreEntry(context, next)
    }

    /**
     * Merge imported entries: unknown apps are added, known apps
     * keep whichever side was edited later (a tie keeps the local
     * copy, so re-importing the same backup changes nothing).
     * [validIds], when given, drops entries the catalog lost.
     */
    fun mergeImported(
        context: Context,
        imported: List<PersonalAppNote>,
        validIds: Set<String>? = null,
    ): PersonalNoteImportResult {
        val entries = arrayListDirect(loadRawPersonalNotesStoreEntry(context))
        var added = 0
        var updated = 0
        val seen = hashSetDirect<String>(imported.sizeDirect() * 2)
        for (raw in imported) {
            val incoming = raw.copy(
                appId = raw.appId.trimDirect(),
                rating = raw.rating.coerceInDirect(0, 5),
                note = cleanNotePersonalNotesStoreEntry(raw.note),
            )
            if (incoming.isEmpty ||
                incoming.appId.lengthDirect() !in 1..128 ||
                !isValidIdDirect(incoming.appId) ||
                (validIds != null && incoming.appId !in validIds) ||
                !seen.addDirect(incoming.appId)
            ) {
                continue
            }
            val index = entries.indexOfFirstDirect { it.appId == incoming.appId }
            if (index < 0) {
                if (entries.sizeDirect() < MAX_ENTRIES) {
                    entries.addDirect(incoming)
                    added++
                }
            } else if (incoming.updatedAtMillis >
                entries[index].updatedAtMillis
            ) {
                entries[index] = incoming.copy(
                    createdAtMillis = minDirect(
                        entries[index].createdAtMillis
                            .takeIfDirect { it > 0 } ?: incoming.createdAtMillis,
                        incoming.createdAtMillis
                            .takeIfDirect { it > 0 } ?: entries[index].createdAtMillis,
                    ),
                )
                updated++
            }
        }
        if (added > 0 || updated > 0) persistPersonalNotesStoreEntry(context, entries)
        return PersonalNoteImportResult(added = added, updated = updated)
    }

    /** Entries as a JSON array, for backup export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(list(context)) { noteToJsonPersonalNotesStoreEntry(it) }
        return arr
    }

    /** Parse a personal-notes JSON array (backup import). */
    fun parseJsonArray(arr: JSONArray?): List<PersonalAppNote> {
        if (arr == null) return emptyListDirect()
        val seen = hashSetDirect<String>()
        // Perf (v6.64.0): range + mapNotNull + filter
        // copied the notes twice; one pass parses and
        // dedupes. Same notes, same order.
        val out = arrayListDirect<PersonalAppNote>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            if (out.sizeDirect() >= MAX_ENTRIES) break
            val note = arr.optJSONObjectDirect(i)
                ?.letDirect { noteFromJson(it) } ?: continue
            if (seen.addDirect(note.appId)) out.addDirect(note)
        }
        return out
    }

private fun prefsPersonalNotesStoreEntry(context: Context) =
prefs(context = context)

private fun persistPersonalNotesStoreEntry(context: Context, entries: List<PersonalAppNote>) =
persist(context = context, entries = entries)

private fun noteToJsonPersonalNotesStoreEntry(entry: PersonalAppNote): JSONObject =
noteToJson(entry = entry)

private fun loadRawPersonalNotesStoreEntry(context: Context): List<PersonalAppNote> =
loadRaw(context = context)

private fun cleanNotePersonalNotesStoreEntry(note: String): String =
cleanNote(note = note)
}

/**
 * One reorderable/hideable block on the home page. Declaration
 * order is the default home order and matches how Screens.kt lays
 * the page out today; the fixed header, freshness line and footer
 * are not sections and cannot be moved or hidden. [id] is the
 * stable storage/backup key — never rename one.
 */
enum class HomeSection(
    val id: String,
    val label: String,
    val description: String,
) {
    QUICK_ENTRIES(
        "quick-entries", "快捷入口",
        "首页顶部的快捷入口按钮。",
    ),
    CATEGORY_GRID(
        "category-grid", "分类宫格",
        "按分类找应用的宫格入口。",
    ),
    FEATURED_CARDS(
        "featured-cards", "精选大卡",
        "横向滑动的精选大卡片。",
    ),
    NEWLY_ADDED(
        "newly-added", "新收录",
        "目录里最近新收录的应用。",
    ),
    TODAY_PICK(
        "today-pick", "今日推荐",
        "每天轮换推荐的一个应用。",
    ),
    RECENTLY_VIEWED(
        "recently-viewed", "最近看过",
        "你最近打开看过的应用。",
    ),
    CURATED(
        "curated", "精选推荐",
        "编辑精选的应用列表。",
    ),
    EXTERNAL(
        "external", "官方外链专区",
        "只能去官方页面下载的应用。",
    ),
    RANDOM_PICK(
        "random-pick", "随便逛逛",
        "随机打开一个应用的按钮。",
    ),
    AUTO_NEW(
        "auto-new", "自动发现新货",
        "自动发现收录的新应用。",
    ),
    SCREENSHOT_RICH(
        "screenshot-rich", "截图齐全精选",
        "官方截图至少三张、先看清长什么样再装的应用。",
    ),
    DESCRIPTION_RICH(
        "description-rich", "介绍清楚精选",
        "介绍写得够详细、装之前先了解清楚的应用。",
    ),
    PROFILE_COMPLETE(
        "profile-complete", "资料齐全精选",
        "图标、截图、许可证和介绍都齐全的应用。",
    ),
    HEALTHY_PICKS(
        "healthy-picks", "状态健康精选",
        "链接资料齐全、质量靠前且还没装过的应用。",
    ),
    ACTIVE_PICKS(
        "active-picks", "维护活跃精选",
        "最近还在更新、星标和质量都靠前的应用。",
    ),
    FRESH_WEEK(
        "fresh-week", "本周新版",
        "最近七天刚发布新版的应用。",
    ),
    PERMISSION_LIGHT(
        "permission-light", "权限克制精选",
        "权限少且没有高风险权限的应用。",
    ),
    PERMISSIVE_PICKS(
        "permissive-picks", "许可证宽松精选",
        "MIT、Apache 等宽松许可证的应用。",
    ),
    SMALL_APPS(
        "small-apps", "轻量小应用",
        "体积小的应用列表。",
    ),
    RECENTLY_UPDATED(
        "recently-updated", "最近更新",
        "最近发布新版的应用。",
    ),
    POPULAR(
        "popular", "大家都在用",
        "星标多的热门应用。",
    ),
    CATEGORY_LISTS(
        "category-lists", "各分类列表",
        "首页底部按分类排的应用列表。",
    ),
    ;

    companion object {
        /** Unknown/blank ids (old backups, future sections) = null. */
        fun fromId(id: String?): HomeSection? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimDirect()?.lowercaseDirect()
            return entries.firstDirect {
                it.id == wanted
            }
        }

        /**
         * The factory home order (v3.4.0): the four default
         * sections first — 精选大卡、最近更新、大家都在用、
         * 分类宫格 — then everything else, hidden by default.
         */
        val defaultOrder: List<HomeSection>
            get() {
                // Perf (v6.64.0): concat + filter copied
                // the order; build directly. Same order.
                val out = arrayListDirect<HomeSection>(entries.sizeDirect())
                out.addDirect(FEATURED_CARDS)
                out.addDirect(RECENTLY_UPDATED)
                out.addDirect(POPULAR)
                out.addDirect(CATEGORY_GRID)
                for (section in entries) {
                    if (section !in defaultVisible) {
                        out.addDirect(section)
                    }
                }
                return out
            }

        /**
         * Sections shown by default (v3.4.0 slim home): only
         * these four; every other section starts hidden and can
         * be turned back on in 排首页区块.
         */
        val defaultVisible: Set<HomeSection> = setOfDirect(
            FEATURED_CARDS, RECENTLY_UPDATED, POPULAR,
            CATEGORY_GRID,
        )
    
fun fromIdHomeSectionEntry(id: String?): HomeSection? =
fromId(id = id)
}
}

/** Where one home section sits and whether it shows. */
@Immutable
data class HomeSectionSetting(
    val section: HomeSection,
    val visible: Boolean = true,
    val sortOrder: Int = 0,
)

/**
 * Normalize stored home-section settings into a complete layout:
 * stored order wins (first mention of a section counts, unknown
 * sections never reach here), sections the stored list does not
 * mention — new ones from an app update, or a partial backup —
 * are appended visible in default order, and sort orders are
 * rewritten 0..n-1. Pure, so the UI and tests share one rule.
 */
fun normalizeHomeSections(
    stored: List<HomeSectionSetting>,
): List<HomeSectionSetting> {
    val seen = hashSetDirect<HomeSection>(stored.sizeDirect() * 2)
    val result = arrayListDirect<HomeSectionSetting>(stored.sizeDirect())
    for (setting in stored) {
        if (seen.addDirect(setting.section)) result.addDirect(setting)
    }
    for (section in HomeSection.defaultOrder) {
        if (seen.addDirect(section)) {
            result.addDirect(
                homeSectionSettingDirect(
                    section,
                    visible = section in
                        HomeSection.defaultVisible,
                ),
            )
        }
    }
    // Perf (v6.64.0): mapIndexed copied the layout;
    // stamp the sort orders in place. Same layout.
    for (index in result.indicesDirect()) {
        result[index] = result[index].copy(sortOrder = index)
    }
    return result
}

/**
 * Home section order/visibility, persisted as one JSON string.
 * Hiding every section is allowed (the settings page stays
 * reachable from 我的 and [reset] restores the factory layout);
 * the home page must show its own empty state in that case
 * instead of a blank screen.
 */
object HomeSectionsStore {
    private const val PREFS = "tuxunopen-home-sections"
    private const val KEY = "sections"
    private const val KEY_SLIM_V34 = "slim-v34-migrated"

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun settingToJson(setting: HomeSectionSetting): JSONObject =
        jsonObjectDirect()
            .putDirect("id", setting.section.id)
            .putDirect("visible", setting.visible)

    // Perf (v10.19.0): raw parse cache (this parse
    // never looks at the clock, so no day key).
    // Same stored layout; normalize copies before
    // stamping sort orders.
    private class SectionsCache(
        val raw: String,
        val entries: List<HomeSectionSetting>,
    )

    @Volatile
    private var sectionsCache: SectionsCache? = null

    private fun loadStored(context: Context): List<HomeSectionSetting> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val cached = sectionsCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayDirect(raw)
            // Perf (v6.64.0): range + mapNotNull copied
            // the settings; collect directly.
            val out = arrayListDirect<HomeSectionSetting>()
            val seen = hashSetDirect<HomeSection>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
                // Cap+dedupe (v9.7.0): one entry per section,
                // first wins (normalizeHomeSections order).
                if (out.sizeDirect() >= HomeSection.entries.sizeDirect()) break
                val obj = arr.optJSONObjectDirect(i) ?: continue
                val section =
                    HomeSection.fromIdHomeSectionEntry(obj.optStringDirect("id"))
                        ?: continue
                if (!seen.addDirect(section)) continue
                out.addDirect(homeSectionSettingDirect(
                    section = section,
                    visible = obj.optBooleanDirect("visible", true),
                ))
            }
            out
        } catch (_: Exception) {
            emptyListDirect()
        }
        sectionsCache = SectionsCache(raw, parsed)
        return parsed
    }

    private fun persist(
        context: Context,
        settings: List<HomeSectionSetting>,
    ) {
        val arr = jsonArrayOfDirect(normalizeHomeSectionsEntry(settings)) { settingToJsonHomeSectionsStoreEntry(it) }
        prefsHomeSectionsStoreEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    /**
     * Complete layout in display order, hidden included.
     * One-time v3.4.0 migration: a stored layout from before
     * the slim home keeps its order but only the four default
     * sections stay visible; the rest can be re-enabled in
     * 排首页区块. Runs once, then the user's own toggles rule.
     */
    fun load(context: Context): List<HomeSectionSetting> {
        val p = prefsHomeSectionsStoreEntry(context)
        if (!p.getBooleanDirect(KEY_SLIM_V34, false)) {
            val stored = loadStoredHomeSectionsStoreEntry(context)
            // Perf (v6.64.0): associateBy + map +
            // mapIndexed copied the layout three
            // times; index and build directly, sort
            // orders stamped as rows are added.
            val bySection = hashMapDirect<HomeSection, HomeSectionSetting>((HomeSection.defaultOrder.sizeDirect() * 2).coerceAtMostDirect(512))
            for (setting in normalizeHomeSectionsEntry(stored)) {
                bySection[setting.section] = setting
            }
            val migrated = arrayListDirect<HomeSectionSetting>(HomeSection.defaultOrder.sizeDirect())
            for (section in HomeSection.defaultOrder) {
                migrated.addDirect(
                    (bySection[section]
                        ?: HomeSectionSetting(section)).copy(
                        visible = section in
                            HomeSection.defaultVisible,
                        sortOrder = migrated.sizeDirect(),
                    ),
                )
            }
            persistHomeSectionsStoreEntry(context, migrated)
            p.editDirect().putBooleanDirect(KEY_SLIM_V34, true).applyDirect()
            return migrated
        }
        return normalizeHomeSectionsEntry(loadStoredHomeSectionsStoreEntry(context))
    }

    fun visibleCount(context: Context): Int {
        // Perf (v6.64.0): count{} lambda pass; count
        // in place. Same number.
        var visible = 0
        for (setting in loadHomeSectionsStoreEntry(context)) {
            if (setting.visible) visible++
        }
        return visible
    }

    fun save(context: Context, settings: List<HomeSectionSetting>) {
        persistHomeSectionsStoreEntry(context, settings)
    }

    /** Show/hide one section; order is untouched. */
    fun setVisible(
        context: Context,
        section: HomeSection,
        visible: Boolean,
    ): List<HomeSectionSetting> {
        // Perf (v6.64.0): map copied the layout;
        // build directly with the toggle swapped in.
        val next = arrayListDirect<HomeSectionSetting>()
        for (setting in loadHomeSectionsStoreEntry(context)) {
            next.addDirect(
                if (setting.section == section) {
                    setting.copy(visible = visible)
                } else {
                    setting
                },
            )
        }
        persistHomeSectionsStoreEntry(context, next)
        return loadHomeSectionsStoreEntry(context)
    }

    /**
     * Move one section by [delta] places (negative = up), clamped
     * at both ends. Returns the new layout; moving past an end is
     * a no-op, never an error.
     */
    fun move(
        context: Context,
        section: HomeSection,
        delta: Int,
    ): List<HomeSectionSetting> {
        val current = arrayListDirect(loadHomeSectionsStoreEntry(context))
        val from = current.indexOfFirstDirect { it.section == section }
        if (from < 0 || delta == 0) return current
        val to = (from + delta).coerceInDirect(0, current.lastIndexDirect())
        if (to == from) return current
        val moved = current.removeAtDirect(from)
        current.addDirect(to, moved)
        persistHomeSectionsStoreEntry(context, current)
        return loadHomeSectionsStoreEntry(context)
    }

    /**
     * Apply a full order (drag-and-drop result). Sections missing
     * from [orderedIds] keep their visibility and follow in their
     * previous relative order; unknown ids are ignored.
     */
    fun reorder(
        context: Context,
        orderedIds: List<String>,
    ): List<HomeSectionSetting> {
        val current = loadHomeSectionsStoreEntry(context)
        // Perf (v6.64.0): associateBy lambda pass;
        // fill the index directly. Same index.
        val bySection = hashMapDirect<HomeSection, HomeSectionSetting>((current.sizeDirect() * 2).coerceAtMostDirect(512))
        for (setting in current) bySection[setting.section] = setting
        val seen = hashSetDirect<HomeSection>(orderedIds.sizeDirect() * 2)
        val next = arrayListDirect<HomeSectionSetting>(orderedIds.sizeDirect())
        for (id in orderedIds) {
            val section = HomeSection.fromIdHomeSectionEntry(id) ?: continue
            if (seen.addDirect(section)) {
                bySection[section]?.letDirect { next.addDirect(it) }
            }
        }
        for (setting in current) {
            if (seen.addDirect(setting.section)) next.addDirect(setting)
        }
        persistHomeSectionsStoreEntry(context, next)
        return loadHomeSectionsStoreEntry(context)
    }

    /** Back to the factory slim home (four sections). */
    fun reset(context: Context) {
        prefsHomeSectionsStoreEntry(context).editDirect().clearDirect()
            .putBooleanDirect(KEY_SLIM_V34, true).applyDirect()
    }

    /** Layout as a JSON array, for backup export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(loadHomeSectionsStoreEntry(context)) { settingToJsonHomeSectionsStoreEntry(it) }
        return arr
    }

    /** Parse a home-sections JSON array (backup import). */
    fun parseJsonArray(arr: JSONArray?): List<HomeSectionSetting> {
        if (arr == null) return emptyListDirect()
        // Perf (v6.64.0): range + mapNotNull copied
        // the settings; collect directly.
        val out = arrayListDirect<HomeSectionSetting>()
        val seen = hashSetDirect<HomeSection>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            if (out.sizeDirect() >= HomeSection.entries.sizeDirect()) break
            val obj = arr.optJSONObjectDirect(i) ?: continue
            val section = HomeSection.fromIdHomeSectionEntry(obj.optStringDirect("id"))
                ?: continue
            if (!seen.addDirect(section)) continue
            out.addDirect(homeSectionSettingDirect(
                section = section,
                visible = obj.optBooleanDirect("visible", true),
            ))
        }
        return out
    }

    /**
     * Replace the layout with an imported one. An empty/unreadable
     * import changes nothing and returns false, so a backup from
     * before this feature cannot wipe a customized home page.
     */
    fun replaceAll(
        context: Context,
        imported: List<HomeSectionSetting>,
    ): Boolean {
        if (imported.isEmptyDirect()) return false
        persistHomeSectionsStoreEntry(context, imported)
        return true
    }

private fun settingToJsonHomeSectionsStoreEntry(setting: HomeSectionSetting): JSONObject =
settingToJson(setting = setting)

private fun prefsHomeSectionsStoreEntry(context: Context) =
prefs(context = context)

private fun persistHomeSectionsStoreEntry(
        context: Context,
        settings: List<HomeSectionSetting>,
    ) =
persist(context = context, settings = settings)

private fun loadStoredHomeSectionsStoreEntry(context: Context): List<HomeSectionSetting> =
loadStored(context = context)

fun loadHomeSectionsStoreEntry(context: Context): List<HomeSectionSetting> =
load(context = context)
}

/** What one notification-inbox entry is about. */
enum class InboxKind(val id: String, val label: String) {
    UPDATE("update", "应用更新"),
    DOWNLOAD_DONE("download-done", "下载完成"),
    CATALOG_CHANGE("catalog-change", "目录变更");

    companion object {
        /** Unknown/blank ids (old backups, future kinds) = null. */
        fun fromId(id: String?): InboxKind? {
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
 * One entry in the unified notification inbox: an app update, a
 * finished download, or a catalog change, all in one list the
 * user can read/mark/delete instead of three scattered places.
 * [dedupeKey] is the identity callers supply so the same event
 * noticed twice (two refreshes, mirror + official) lands once;
 * blank means "always a new entry". [appId] is null for
 * catalog-wide entries.
 */
@Immutable
data class InboxEntry(
    val id: String,
    val kind: InboxKind,
    val title: String,
    val body: String = "",
    val appId: String? = null,
    val timeMillis: Long = 0L,
    val read: Boolean = false,
    val dedupeKey: String = "",
)

/** Inbox badge/header numbers; [byKind] counts every kind. */
@Immutable
data class InboxSummary(
    val total: Int,
    val unread: Int,
    val unreadByKind: Map<InboxKind, Int>,
    val latest: InboxEntry?,
) {
    val isEmpty: Boolean get() = total == 0
}

/**
 * Notification inbox storage, persisted as one JSON string,
 * newest first, capped at 100 entries (oldest drop off).
 *
 * Rules the UI can rely on:
 * - [add] with a [InboxEntry.dedupeKey] that already exists
 *   updates that entry in place instead of duplicating it; it
 *   goes back to unread only when title/body actually changed,
 *   so re-noticing the same update never re-badges.
 * - Convenience writers ([addUpdate], [addDownloadDone],
 *   [addCatalogChange]) build the plain-language text and the
 *   dedupe key, so every caller words the same event the same.
 * - Settings switches (notifyUpdates / notifyDone /
 *   notifyCatalogChanges) gate the callers, not this store:
 *   whatever is handed in is recorded.
 * - Backup merge dedupes by id/dedupeKey and never un-reads:
 *   read on either side stays read.
 */
object NotificationInboxStore {
    private const val PREFS = "tuxunopen-inbox"
    private const val KEY = "entries"
    private const val MAX_ENTRIES = 100
    private const val MAX_TITLE = 120
    private const val MAX_BODY = 500

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun entryToJson(entry: InboxEntry): JSONObject =
        jsonObjectDirect()
            .putDirect("id", entry.id)
            .putDirect("kind", entry.kind.id)
            .putDirect("title", entry.title)
            .putDirect("body", entry.body)
            .putDirect("appId", entry.appId ?: SharedJsonNull)
            .putDirect("timeMillis", entry.timeMillis)
            .putDirect("read", entry.read)
            .putDirect("dedupeKey", entry.dedupeKey)

    private fun entryFromJson(obj: JSONObject): InboxEntry? {
        val kind = InboxKind.fromId(obj.optStringDirect("kind"))
            ?: return null
        val title = obj.optStringDirect("title").trimDirect()
        if (title.isBlankDirect()) return null
        val appId = obj.optStringDirect("appId").trimDirect()
            .takeIfDirect { it.lengthDirect() in 1..128 && isValidIdDirect(it) }
        return inboxEntryDirect(
            id = obj.optStringDirect("id").trimDirect()
                .ifBlankDirect { randomUuidDirect().toStringDirect() },
            kind = kind,
            title = title.takeDirect(MAX_TITLE),
            body = obj.optStringDirect("body").trimDirect().takeDirect(MAX_BODY),
            appId = appId,
            timeMillis = obj.optLongDirect("timeMillis").coerceAtLeastDirect(0L),
            read = obj.optBooleanDirect("read"),
            dedupeKey = obj.optStringDirect("dedupeKey").trimDirect().takeDirect(200),
        )
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same inbox, same
    // order; callers only read or copy first.
    private class InboxCache(
        val raw: String,
        val day: Long,
        val entries: List<InboxEntry>,
    )

    @Volatile
    private var inboxCache: InboxCache? = null

    private fun loadRaw(context: Context): List<InboxEntry> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return emptyListDirect()
        val day = todayEpochDayEntry()
        val cached = inboxCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayDirect(raw)
            // Perf (v6.61.0): collect once, sort in
            // place (stable), trim. Same inbox.
            val list = arrayListDirect<InboxEntry>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
                // Cap (v9.7.0): stored inbox is newest-first
                // and trims to MAX_ENTRIES; scanning 1000 is
                // generous and bounds the sort below.
                if (list.sizeDirect() >= 1000) break
                val entry = arr.optJSONObjectDirect(i)
                    ?.letDirect { entryFromJson(it) }
                if (entry != null) list.addDirect(entry)
            }
            list.sortByLongDescendingDirect { it.timeMillis }
            if (list.sizeDirect() > MAX_ENTRIES) {
                list.clearRangeDirect(MAX_ENTRIES, list.sizeDirect())
            }
            list
        } catch (_: Exception) {
            // Corrupt storage must not crash the inbox page;
            // the next save rewrites it cleanly.
            emptyListDirect()
        }
        inboxCache = InboxCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, entries: List<InboxEntry>) {
        // Perf (v6.61.0): one copy, sorted in place,
        // trimmed; the caller's list is untouched.
        val capped = arrayListDirect(entries)
        capped.sortByLongDescendingDirect { it.timeMillis }
        if (capped.sizeDirect() > MAX_ENTRIES) {
            capped.clearRangeDirect(MAX_ENTRIES, capped.sizeDirect())
        }
        if (capped.isEmptyDirect()) {
            prefsNotificationInboxStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
            return
        }
        val arr = jsonArrayOfDirect(capped) { entryToJsonNotificationInboxStoreEntry(it) }
        prefsNotificationInboxStoreEntry(context).editDirect().putStringDirect(KEY, arr.toStringDirect()).applyDirect()
    }

    /** Entries newest first, optionally one kind / unread only. */
    fun list(
        context: Context,
        kind: InboxKind? = null,
        unreadOnly: Boolean = false,
        limit: Int = 100,
    ): List<InboxEntry> {
        if (limit <= 0) return emptyListDirect()
        // Perf (v6.61.0): two filters + take built
        // three lists; one pass, stop at the limit.
        val out = arrayListDirect<InboxEntry>()
        for (entry in loadRawNotificationInboxStoreEntry(context)) {
            if (kind != null && entry.kind != kind) continue
            if (unreadOnly && entry.read) continue
            out.addDirect(entry)
            if (out.sizeDirect() >= limit) break
        }
        return out
    }

    fun count(context: Context, kind: InboxKind? = null): Int =
        list(context, kind).sizeDirect()

    fun summary(context: Context): InboxSummary {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.61.0): unread plus one count pass
        // per kind rescanned the inbox; one pass
        // counts everything. Same summary.
        var unread = 0
        val byKind = linkedHashMapDirect<InboxKind, Int>((InboxKind.entries.sizeDirect() * 2).coerceAtMostDirect(512))
        for (kind in InboxKind.entries) byKind[kind] = 0
        for (entry in entries) {
            if (!entry.read) {
                unread++
                byKind[entry.kind] =
                    (byKind[entry.kind] ?: 0) + 1
            }
        }
        return InboxSummary(
            total = entries.sizeDirect(),
            unread = unread,
            unreadByKind = byKind,
            latest = entries.firstDirectOrNull(),
        )
    }

    fun get(context: Context, id: String): InboxEntry? =
        loadRawNotificationInboxStoreEntry(context).firstDirect { it.id == id }

    /**
     * Record one entry and return what is stored. See the store
     * doc for dedupe semantics; a blank title records nothing
     * and returns null.
     */
    fun add(
        context: Context,
        kind: InboxKind,
        title: String,
        body: String = "",
        appId: String? = null,
        dedupeKey: String = "",
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? {
        val cleanTitle = title.trimDirect().takeDirect(MAX_TITLE)
        if (cleanTitle.isBlankDirect()) return null
        val cleanBody = body.trimDirect().takeDirect(MAX_BODY)
        val cleanAppId = appId?.trimDirect()
            ?.takeIfDirect { it.lengthDirect() in 1..128 && isValidIdDirect(it) }
        val key = dedupeKey.trimDirect().takeDirect(200)
        val entries = arrayListDirect(loadRawNotificationInboxStoreEntry(context))
        val existing = if (key.isBlankDirect()) {
            null
        } else {
            entries.firstDirect { it.dedupeKey == key }
        }
        if (existing != null) {
            if (existing.title == cleanTitle &&
                existing.body == cleanBody
            ) {
                return existing
            }
            val updated = existing.copy(
                kind = kind,
                title = cleanTitle,
                body = cleanBody,
                appId = cleanAppId ?: existing.appId,
                timeMillis = nowMillis,
                read = false,
            )
            entries.removeDirect(existing)
            entries.addDirect(0, updated)
            persistNotificationInboxStoreEntry(context, entries)
            return updated
        }
        val entry = inboxEntryDirect(
            id = randomUuidDirect().toStringDirect(),
            kind = kind,
            title = cleanTitle,
            body = cleanBody,
            appId = cleanAppId,
            timeMillis = nowMillis,
            read = false,
            dedupeKey = key,
        )
        entries.addDirect(0, entry)
        persistNotificationInboxStoreEntry(context, entries)
        return entry
    }

    /** "X 有新版 v1.2" — deduped per app + catalog version. */
    fun addUpdate(
        context: Context,
        app: CatalogApp,
        installedVersion: String? = null,
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? = add(
        context = context,
        kind = SharedInboxKindUpdate,
        title = "${app.name} 有新版 ${app.version}",
        body = if (installedVersion.isNullOrBlankDirect()) {
            "点开可以看这次更新了什么，再决定装不装。"
        } else {
            "你装的是 $installedVersion，目录里是 ${app.version}。"
        },
        appId = app.id,
        dedupeKey = "update:${app.id}:${app.version}",
        nowMillis = nowMillis,
    )

    /** Download finished (or failed) for one app. */
    fun addDownloadDone(
        context: Context,
        appId: String,
        appName: String,
        version: String,
        ok: Boolean = true,
        note: String = "",
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? = add(
        context = context,
        kind = SharedInboxKindDownloadDone,
        title = if (ok) {
            "$appName $version 下载完成"
        } else {
            "$appName $version 下载没成功"
        },
        body = note.ifBlankDirect {
            if (ok) {
                "安装包已经校验好，点开就能装。"
            } else {
                "点开可以重试，已下的进度还留着。"
            }
        },
        appId = appId,
        dedupeKey = "download:$appId:$version:${if (ok) 1 else 0}",
        nowMillis = nowMillis,
    )

    /** One catalog refresh's change, from its stored history entry. */
    fun addCatalogChange(
        context: Context,
        entry: CatalogChangeEntry,
        nowMillis: Long = entry.timeMillis,
    ): InboxEntry? {
        if (entry.isEmpty) return null
        return add(
            context = context,
            kind = SharedInboxKindCatalogChange,
            title = "目录有变化：${entry.summary()}",
            body = "现在目录里一共 ${entry.currentCount} 个应用。",
            appId = null,
            dedupeKey = "catalog:" +
                (entry.generatedAt ?: entry.timeMillis.toStringDirect()) +
                ":${entry.addedIds.joinDirect(",")}" +
                ":${entry.updatedIds.joinDirect(",")}" +
                ":${entry.removedIds.joinDirect(",")}",
            nowMillis = nowMillis,
        )
    }

    /** Catalog change from raw counts, when no history entry exists. */
    fun addCatalogChange(
        context: Context,
        added: Int,
        updated: Int,
        removed: Int,
        currentCount: Int,
        generatedAt: String? = null,
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? {
        if (added <= 0 && updated <= 0 && removed <= 0) return null
        val parts = arrayListDirect<String>()
        if (added > 0) parts.addDirect("新收录 $added 个")
        if (updated > 0) parts.addDirect("更新 $updated 个")
        if (removed > 0) parts.addDirect("下架 $removed 个")
        return add(
            context = context,
            kind = SharedInboxKindCatalogChange,
            title = "目录有变化：${parts.joinDirect("，")}",
            body = "现在目录里一共 $currentCount 个应用。",
            dedupeKey = "catalog:" +
                (generatedAt ?: nowMillis.toStringDirect()) +
                ":$added:$updated:$removed",
            nowMillis = nowMillis,
        )
    }

    /** Mark one entry read/unread; false when it is already gone. */
    fun setRead(
        context: Context,
        id: String,
        read: Boolean = true,
    ): Boolean {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): none{} + map walked the
        // inbox twice; one pass swaps and flags.
        val next = arrayListDirect<InboxEntry>(entries.sizeDirect())
        var found = false
        for (entry in entries) {
            if (entry.id == id) {
                found = true
                next.addDirect(entry.copy(read = read))
            } else {
                next.addDirect(entry)
            }
        }
        if (!found) return false
        persistNotificationInboxStoreEntry(context, next)
        return true
    }

    fun markRead(context: Context, id: String): Boolean =
        setRead(context, id, read = true)

    /** Mark everything (or one kind) read; returns how many flipped. */
    fun markAllRead(
        context: Context,
        kind: InboxKind? = null,
    ): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): count{} + map walked the
        // inbox twice; one pass counts the flips and
        // builds the next list. Same flips.
        var flipped = 0
        val next = arrayListDirect<InboxEntry>(entries.sizeDirect())
        for (entry in entries) {
            if (kind == null || entry.kind == kind) {
                if (!entry.read) flipped++
                next.addDirect(entry.copy(read = true))
            } else {
                next.addDirect(entry)
            }
        }
        if (flipped == 0) return 0
        persistNotificationInboxStoreEntry(context, next)
        return flipped
    }

    /** Delete one entry; false when it was already gone. */
    fun delete(context: Context, id: String): Boolean {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListDirect<InboxEntry>(entries.sizeDirect())
        for (entry in entries) {
            if (entry.id != id) next.addDirect(entry)
        }
        if (next.sizeDirect() == entries.sizeDirect()) return false
        persistNotificationInboxStoreEntry(context, next)
        return true
    }

    /** Delete read entries (keep unread); returns how many went. */
    fun clearRead(context: Context): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListDirect<InboxEntry>(entries.sizeDirect())
        for (entry in entries) {
            if (!entry.read) next.addDirect(entry)
        }
        persistNotificationInboxStoreEntry(context, next)
        return entries.sizeDirect() - next.sizeDirect()
    }

    /** Delete everything, or one kind; returns how many went. */
    fun clear(context: Context, kind: InboxKind? = null): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListDirect<InboxEntry>(entries.sizeDirect())
        if (kind != null) {
            for (entry in entries) {
                if (entry.kind != kind) next.addDirect(entry)
            }
        }
        persistNotificationInboxStoreEntry(context, next)
        return entries.sizeDirect() - next.sizeDirect()
    }

    /** Entries as a JSON array, for backup export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfDirect(loadRawNotificationInboxStoreEntry(context)) { entryToJsonNotificationInboxStoreEntry(it) }
        return arr
    }

    /** Parse an inbox JSON array (backup import). */
    fun parseJsonArray(arr: JSONArray?): List<InboxEntry> {
        if (arr == null) return emptyListDirect()
        // Perf (v6.64.0): range + mapNotNull copied
        // the entries; collect directly.
        val out = arrayListDirect<InboxEntry>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            if (out.sizeDirect() >= MAX_ENTRIES) break
            arr.optJSONObjectDirect(i)?.letDirect { entryFromJson(it) }?.letDirect { out.addDirect(it) }
        }
        return out
    }

    /**
     * Merge imported entries: same id or dedupeKey is the same
     * event (read on either side stays read, newest text wins),
     * anything else is added. Returns how many were new, so
     * re-importing the same backup adds 0.
     */
    fun mergeImported(
        context: Context,
        imported: List<InboxEntry>,
    ): Int {
        if (imported.isEmptyDirect()) return 0
        val entries = arrayListDirect(loadRawNotificationInboxStoreEntry(context))
        var added = 0
        for (incoming in imported) {
            val index = entries.indexOfFirstDirect { local ->
                local.id == incoming.id ||
                    (incoming.dedupeKey.isNotBlankDirect() &&
                        local.dedupeKey == incoming.dedupeKey)
            }
            if (index < 0) {
                entries.addDirect(incoming)
                added++
            } else {
                val local = entries[index]
                val newer = if (incoming.timeMillis > local.timeMillis) {
                    incoming
                } else {
                    local
                }
                entries[index] = newer.copy(
                    id = local.id,
                    read = local.read || incoming.read,
                    timeMillis = maxDirect(
                        local.timeMillis, incoming.timeMillis,
                    ),
                )
            }
        }
        persistNotificationInboxStoreEntry(context, entries)
        return added
    }

private fun prefsNotificationInboxStoreEntry(context: Context) =
prefs(context = context)

private fun persistNotificationInboxStoreEntry(context: Context, entries: List<InboxEntry>) =
persist(context = context, entries = entries)

private fun loadRawNotificationInboxStoreEntry(context: Context): List<InboxEntry> =
loadRaw(context = context)

private fun entryToJsonNotificationInboxStoreEntry(entry: InboxEntry): JSONObject =
entryToJson(entry = entry)
}

/**
 * One row of the installed-apps list export: what is on the
 * phone, what the catalog has, and whether an update waits.
 * Built by [InstalledListExport.build]; also the shape its JSON
 * export/import round-trips.
 */
@Immutable
data class InstalledListEntry(
    val appId: String,
    val name: String,
    val packageName: String,
    val installedVersion: String?,
    val installedVersionCode: Long,
    val catalogVersion: String,
    val hasUpdate: Boolean,
    val apkBytes: Long = 0L,
    val sourceType: String = "",
    val license: String = "",
    val category: String = "",
)

/** Totals over an [InstalledListEntry] list, for headers. */
@Immutable
data class InstalledListSummary(
    val total: Int,
    val updatable: Int,
    val totalApkBytes: Long,
) {
    fun summaryText(): String =
        "共 $total 个已装应用" +
            (if (updatable > 0) "，$updatable 个有新版" else "") +
            "，安装包合计 ${formatSizeEntry(totalApkBytes)}"
}

/**
 * Installed-list export for batch management: build rows from
 * the catalog + installed info, share them as readable text or
 * JSON, and parse the JSON back (e.g. to compare two phones or
 * re-check after a reinstall). Pure; the UI supplies the
 * installed map it already computed.
 */
object InstalledListExport {
    private const val EXPORT_TYPE = "installed-list"
    private const val EXPORT_VERSION = 1

    /**
     * Rows for catalog apps present in [installedByAppId]
     * (app id -> installed info), in catalog order. Apps not
     * installed are left out; that is the point of the list.
     */
    fun build(
        apps: List<CatalogApp>,
        installedByAppId: Map<String, InstalledInfo>,
    ): List<InstalledListEntry> {
        // Perf (v6.64.0): mapNotNull copied the rows;
        // collect directly. Same rows, catalog order.
        val out = arrayListDirect<InstalledListEntry>(apps.sizeDirect().coerceAtMostDirect(512))
        for (app in apps) {
            val installed = installedByAppId[app.id] ?: continue
            out.addDirect(entryOf(app, installed))
        }
        return out
    }

    private fun entryOf(
        app: CatalogApp,
        installed: InstalledInfo,
    ): InstalledListEntry = installedListEntryDirect(
        appId = app.id,
        name = app.name,
        packageName = app.packageName,
        installedVersion = installed.versionName,
        installedVersionCode = installed.versionCode,
        catalogVersion = app.version,
        hasUpdate = hasUpdateDirect(app, installed),
        apkBytes = installed.apkBytes,
        sourceType = app.sourceType,
        license = app.license,
        category = app.category,
    )

    fun summarize(entries: List<InstalledListEntry>): InstalledListSummary {
        // Perf (v6.64.0): count{} + sumOf walked the
        // rows twice; one pass does both.
        var updatable = 0
        var totalApkBytes = 0L
        for (entry in entries) {
            if (entry.hasUpdate) updatable++
            totalApkBytes += entry.apkBytes.coerceAtLeastDirect(0L)
        }
        return InstalledListSummary(
            total = entries.sizeDirect(),
            updatable = updatable,
            totalApkBytes = totalApkBytes,
        )
    }

    /** Human-readable share text, one app per line. */
    fun exportText(
        entries: List<InstalledListEntry>,
        exportedAtMillis: Long = nowMillisDirect(),
    ): String {
        val out = stringBuilderDirect()
        out.appendLineDirect("TuxunOpen 已装应用清单")
        out.appendLineDirect("导出于 ${formatDateTimeEntry(exportedAtMillis)}")
        out.appendLineDirect(summarize(entries).summaryText())
        out.appendLineDirect()
        for (entry in entries) {
            out.appendDirect("- ${entry.name} ${entry.installedVersion ?: "版本未知"}")
            if (entry.hasUpdate) {
                out.appendDirect("（目录有新版 ${entry.catalogVersion}）")
            }
            out.appendLineDirect()
            out.appendLineDirect(
                "  ${entry.packageName} · ${formatSizeEntry(entry.apkBytes)}",
            )
        }
        return out.toStringDirect().trimEndDirect()
    }

    /** Machine-readable export; [parseJson] reads it back. */
    fun exportJson(
        entries: List<InstalledListEntry>,
        exportedAtMillis: Long = nowMillisDirect(),
    ): String {
        val arr = jsonArrayOfDirect(entries) { entry ->
                jsonObjectDirect()
                    .putDirect("appId", entry.appId)
                    .putDirect("name", entry.name)
                    .putDirect("packageName", entry.packageName)
                    .putDirect(
                        "installedVersion",
                        entry.installedVersion ?: SharedJsonNull,
                    )
                    .putDirect("installedVersionCode", entry.installedVersionCode)
                    .putDirect("catalogVersion", entry.catalogVersion)
                    .putDirect("hasUpdate", entry.hasUpdate)
                    .putDirect("apkBytes", entry.apkBytes)
                    .putDirect("sourceType", entry.sourceType)
                    .putDirect("license", entry.license)
                    .putDirect("category", entry.category)
        }
        return jsonObjectDirect()
            .putDirect("app", "TuxunOpen")
            .putDirect("type", EXPORT_TYPE)
            .putDirect("version", EXPORT_VERSION)
            .putDirect("exportedAt", exportedAtMillis)
            .putDirect("apps", arr)
            .toString(2)
    }

    /**
     * Parse an [exportJson] text (surrounding prose tolerated).
     * Malformed rows are skipped; a text with no readable rows
     * returns empty rather than throwing, so the UI can say
     * "没读到清单" in its own words.
     */
    fun parseJson(text: String): List<InstalledListEntry> {
        // Fail-safe (v10.1.0): same paste cap as the
        // other imports; a multi-MB paste must not
        // hang the page. No silent truncation.
        if (text.lengthDirect() > 1_000_000) {
            return emptyListDirect()
        }
        val start = text.indexOfDirect('{')
        val end = text.lastIndexOfDirect('}')
        if (start < 0 || end <= start) return emptyListDirect()
        val root = try {
            jsonObjectDirect(text.substringDirect(start, end + 1))
        } catch (_: Exception) {
            return emptyListDirect()
        }
        val type = root.optStringDirect("type")
        if (type.isNotBlankDirect() && type != EXPORT_TYPE) return emptyListDirect()
        val arr = root.optJSONArrayDirect("apps") ?: return emptyListDirect()
        // Perf (v6.66.0): range + mapNotNull
        // copied; collect directly. Same entries.
        val out = arrayListDirect<InstalledListEntry>()
        // Fail-safe (v10.1.0): bound the scan, cap
        // every field, clamp numbers, and dedupe on
        // id+package (first wins) so a corrupt or
        // doubled paste cannot inflate the list.
        val seen = hashSetDirect<String>()
        for (i in 0 until minDirect(arr.lengthDirect(), 10_000)) {
            val obj = arr.optJSONObjectDirect(i) ?: continue
            val appId = obj.optStringDirect("appId").trimDirect()
                .takeDirect(128)
            val name = obj.optStringDirect("name").trimDirect()
                .takeDirect(200)
            if (appId.isBlankDirect() && name.isBlankDirect()) {
                continue
            }
            val packageName =
                obj.optStringDirect("packageName").trimDirect()
                    .takeDirect(200)
            if (!seen.addDirect(appId + "|" + packageName)) {
                continue
            }
            out.addDirect(installedListEntryDirect(
                appId = appId,
                name = name,
                packageName = packageName,
                installedVersion = obj.optStringDirect("installedVersion")
                    .trimDirect().takeDirect(64)
                    .ifBlankOrNullDirect(),
                installedVersionCode =
                    obj.optLongDirect("installedVersionCode")
                        .coerceInDirect(0L, 2_100_000_000L),
                catalogVersion = obj.optStringDirect("catalogVersion")
                    .trimDirect().takeDirect(64),
                hasUpdate = obj.optBooleanDirect("hasUpdate"),
                apkBytes = obj.optLongDirect("apkBytes")
                    .coerceInDirect(0L, 8L * 1024 * 1024 * 1024),
                sourceType = obj.optStringDirect("sourceType")
                    .trimDirect().takeDirect(64),
                license = obj.optStringDirect("license").trimDirect()
                    .takeDirect(200),
                category = obj.optStringDirect("category").trimDirect()
                    .takeDirect(64),
            ))
        }
        return out
    }

}

/** Batch operations the installed-apps page can run. */
enum class BatchOperation(val id: String, val label: String) {
    UPDATE("update", "批量更新"),
    UNINSTALL("uninstall", "批量卸载"),
    EXPORT("export", "导出清单");

    companion object {
        fun fromId(id: String?): BatchOperation? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimDirect()?.lowercaseDirect()
            return entries.firstDirect {
                it.id == wanted
            }
        }
    }
}

/** Where one app sits inside a batch operation. */
enum class BatchItemStatus(val id: String, val label: String) {
    PENDING("pending", "等待中"),
    RUNNING("running", "进行中"),
    DONE("done", "已完成"),
    FAILED("failed", "失败"),
    SKIPPED("skipped", "已跳过");

    val isTerminal: Boolean
        get() = this == DONE || this == FAILED || this == SKIPPED

    companion object {
        fun fromId(id: String?): BatchItemStatus? {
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
 * One batch operation's persisted state, so leaving the page
 * (or the process dying mid-uninstall-confirmations) does not
 * lose track of what was picked and what already happened.
 * [appIds] keeps pick order; [statuses] defaults missing ids
 * to PENDING.
 */
@Immutable
data class BatchOperationState(
    val operation: BatchOperation,
    val appIds: List<String>,
    val statuses: Map<String, BatchItemStatus> = emptyMapDirect(),
    val startedAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val note: String = "",
) {
    val total: Int get() = appIds.sizeDirect()
    fun statusOf(appId: String): BatchItemStatus =
        statuses[appId] ?: SharedBatchItemStatusPending
    // Slim (v6.9.0): each count getter rescanned the ids
    // (summaryText read five of them); one lazy pass now
    // serves them all, numbers unchanged.
    private val counts: IntArray by lazy {
        val out = intArrayDirect(5)
        for (id in appIds) {
            when (statusOf(id)) {
                BatchItemStatus.DONE -> { out[0]++; out[4]++ }
                BatchItemStatus.FAILED -> { out[1]++; out[4]++ }
                BatchItemStatus.SKIPPED -> { out[2]++; out[4]++ }
                BatchItemStatus.PENDING -> out[3]++
                BatchItemStatus.RUNNING -> Unit
            }
        }
        out
    }
    val doneCount: Int get() = counts[0]
    val failedCount: Int get() = counts[1]
    val skippedCount: Int get() = counts[2]
    val pendingCount: Int get() = counts[3]
    val finishedCount: Int get() = counts[4]
    val isFinished: Boolean
        get() = total > 0 && finishedCount == total
    val progressPercent: Int
        get() = if (total == 0) {
            0
        } else {
            finishedCount * 100 / total
        }
    val remainingIds: List<String>
        get() {
            // Perf (v6.66.0): filter lambda pass;
            // collect directly. Same ids.
            val out = arrayListDirect<String>(appIds.sizeDirect())
            for (id in appIds) {
                if (!statusOf(id).isTerminal) out.addDirect(id)
            }
            return out
        }

    /** "批量更新：3/5 已完成，1 个失败" style one-liner. */
    fun summaryText(): String {
        val base = "${operation.label}：$finishedCount/$total 已处理"
        val extras = arrayListDirect<String>()
        if (doneCount > 0) extras.addDirect("$doneCount 个完成")
        if (failedCount > 0) extras.addDirect("$failedCount 个失败")
        if (skippedCount > 0) extras.addDirect("$skippedCount 个跳过")
        if (pendingCount > 0) extras.addDirect("$pendingCount 个等待中")
        return if (extras.isEmptyDirect()) {
            base
        } else {
            base + "（" + extras.joinDirect("，") + "）"
        }
    }
}

/**
 * Persisted batch selection (the ticked app ids), shared by
 * batch update/uninstall/export so switching operation keeps
 * the same picks. Synced through the whole-store backup.
 */
object BatchSelectionStore {
    private const val PREFS = "tuxunopen-batch"
    private const val KEY = "selectedIds"

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun clean(ids: Collection<String>): Set<String> {
        // Perf (v6.55.0): map + filter + toSet was three
        // passes; fill the set directly, same ids.
        val out = linkedHashSetDirect<String>(ids.sizeDirect() * 2)
        for (raw in ids) {
            val id = raw.trimDirect()
            if (id.lengthDirect() in 1..128 && isValidIdDirect(id)) {
                out.addDirect(id)
            }
        }
        return out
    }

    // Perf (v10.20.0): every read re-split the
    // stored selection (select-all can park the
    // whole visible catalog here). One cache keyed
    // by the raw string serves repeat reads; any
    // toggle/select/clear/import changes the raw
    // and re-parses. Same ids, same order; callers
    // only read or copy before mutating.
    private class LoadCache(
        val raw: String,
        val ids: Set<String>,
    )

    @Volatile
    private var loadCache: LoadCache? = null

    fun load(context: Context): Set<String> {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        val cached = loadCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        val out = linkedHashSetDirect<String>()
        for (id in raw.splitDirect("\n")) {
            if (id.isNotBlankDirect()) out.addDirect(id)
        }
        loadCache = LoadCache(raw, out)
        return out
    }

    fun save(context: Context, ids: Set<String>) {
        val cleaned = cleanBatchSelectionStoreEntry(ids)
        if (cleaned.isEmptyDirect()) {
            prefsBatchSelectionStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
        } else {
            prefsBatchSelectionStoreEntry(context).editDirect()
                .putStringDirect(KEY, cleaned.sortedJoinDirect("\n"))
                .applyDirect()
        }
    }

    /** Toggle one id; returns the new selection. */
    fun toggle(context: Context, appId: String): Set<String> {
        val current = linkedHashSetDirect(load(context))
        val id = appId.trimDirect()
        if (id in current) current.removeDirect(id) else current.addDirect(id)
        val next = cleanBatchSelectionStoreEntry(current)
        save(context, next)
        return next
    }

    /** Add all [ids] (select-all over the visible list). */
    fun selectAll(
        context: Context,
        ids: Collection<String>,
    ): Set<String> {
        val next = cleanBatchSelectionStoreEntry(load(context) + ids)
        save(context, next)
        return next
    }

    /** Flip every id in [ids] (invert over the visible list). */
    fun invert(
        context: Context,
        ids: Collection<String>,
    ): Set<String> {
        val current = linkedHashSetDirect(load(context))
        for (id in cleanBatchSelectionStoreEntry(ids)) {
            if (id in current) current.removeDirect(id) else current.addDirect(id)
        }
        val next = cleanBatchSelectionStoreEntry(current)
        save(context, next)
        return next
    }

    fun clear(context: Context) {
        prefsBatchSelectionStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
    }

    /** Drop selected ids the catalog no longer knows. */
    fun prune(context: Context, validIds: Set<String>): Int {
        val current = load(context)
        val next = current intersect validIds
        save(context, next)
        return current.sizeDirect() - next.sizeDirect()
    }

private fun prefsBatchSelectionStoreEntry(context: Context) =
prefs(context = context)

private fun cleanBatchSelectionStoreEntry(ids: Collection<String>): Set<String> =
clean(ids = ids)
}

/**
 * Persisted [BatchOperationState]: one operation at a time.
 * Starting a new one replaces the old (the UI confirms first
 * when the old one is unfinished). Backup import only applies
 * a state newer than the local one, so restoring an old backup
 * cannot resurrect a finished batch over a running one.
 */
object BatchOperationStore {
    private const val PREFS = "tuxunopen-batch"
    private const val KEY = "operation"

    private fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun stateToJson(state: BatchOperationState): JSONObject {
        val statuses = jsonObjectDirect()
        for ((id, status) in state.statuses) {
            if (id in state.appIds) statuses.putDirect(id, status.id)
        }
        return jsonObjectDirect()
            .putDirect("operation", state.operation.id)
            .putDirect("appIds", jsonArrayDirect(state.appIds))
            .putDirect("statuses", statuses)
            .putDirect("startedAt", state.startedAtMillis)
            .putDirect("updatedAt", state.updatedAtMillis)
            .putDirect("note", state.note)
    }

    private fun stateFromJson(obj: JSONObject): BatchOperationState? {
        val operation = BatchOperation.fromId(
            obj.optStringDirect("operation"),
        ) ?: return null
        val rawIds = obj.optJSONArrayDirect("appIds") ?: return null
        // Perf (v6.60.0): map + filter + distinct built
        // three lists; collect in one pass, deduping as
        // we go. Same ids and order.
        val appIds = arrayListDirect<String>()
        val seenIds = hashSetDirect<String>()
        // Fail-safe (v10.40.0): scan cap; a real
        // batch is at most catalog-sized.
        val scan = rawIds.lengthDirect()
            .coerceAtMostDirect(10000)
        for (i in 0 until scan) {
            val id = rawIds.optStringDirect(i).trimDirect()
            if (id.lengthDirect() in 1..128 &&
                isValidIdDirect(id) && seenIds.addDirect(id)
            ) {
                appIds.addDirect(id)
            }
        }
        if (appIds.isEmptyDirect()) return null
        val rawStatuses = obj.optJSONObjectDirect("statuses")
        val statuses = linkedHashMapDirect<String, BatchItemStatus>((appIds.sizeDirect() * 2).coerceAtMostDirect(512))
        if (rawStatuses != null) {
            for (id in appIds) {
                BatchItemStatus.fromId(rawStatuses.optStringDirect(id))
                    ?.letDirect { statuses[id] = it }
            }
        }
        return BatchOperationState(
            operation = operation,
            appIds = appIds,
            statuses = statuses,
            startedAtMillis = obj.optLongDirect("startedAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            updatedAtMillis = obj.optLongDirect("updatedAt")
                .coerceInDirect(0L, nowMillisDirect() + 172_800_000L),
            note = obj.optStringDirect("note").trimDirect().takeDirect(200),
        )
    }

    // Perf (v10.20.0): raw+day parse cache, same
    // shape as BatchSelectionStore plus the day key
    // keeping the future-time clamp exact across
    // midnight. Same state; callers only read or
    // copy before mutating.
    private class LoadCache(
        val raw: String,
        val day: Long,
        val state: BatchOperationState?,
    )

    @Volatile
    private var loadCache: LoadCache? = null

    fun load(context: Context): BatchOperationState? {
        val raw = prefs(context).getStringDirect(KEY, "") ?: ""
        if (raw.isBlankDirect()) return null
        val day = todayEpochDayEntry()
        val cached = loadCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.state
        }
        val parsed = try {
            stateFromJson(jsonObjectDirect(raw))
        } catch (_: Exception) {
            null
        }
        loadCache = LoadCache(raw, day, parsed)
        return parsed
    }

    fun save(context: Context, state: BatchOperationState) {
        prefsBatchOperationStoreEntry(context).editDirect()
            .putStringDirect(KEY, stateToJsonBatchOperationStoreEntry(state).toStringDirect())
            .applyDirect()
    }

    /** Start a fresh operation over [appIds] (pick order kept). */
    fun start(
        context: Context,
        operation: BatchOperation,
        appIds: List<String>,
        note: String = "",
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState {
        // Perf (v6.60.0): one pass, same ids and order.
        val ids = arrayListDirect<String>(appIds.sizeDirect())
        val seenStartIds = hashSetDirect<String>(appIds.sizeDirect() * 2)
        for (raw in appIds) {
            val id = raw.trimDirect()
            if (id.lengthDirect() in 1..128 &&
                isValidIdDirect(id) && seenStartIds.addDirect(id)
            ) {
                ids.addDirect(id)
            }
        }
        val state = BatchOperationState(
            operation = operation,
            appIds = ids,
            startedAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            note = note.trimDirect().takeDirect(200),
        )
        saveBatchOperationStoreEntry(context, state)
        return state
    }

    /**
     * Move one app to [status]; returns the new state, or null
     * when there is no operation or the id is not in it.
     */
    fun setStatus(
        context: Context,
        appId: String,
        status: BatchItemStatus,
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState? {
        val current = load(context) ?: return null
        if (appId !in current.appIds) return null
        val next = current.copy(
            statuses = current.statuses + (appId to status),
            updatedAtMillis = nowMillis,
        )
        saveBatchOperationStoreEntry(context, next)
        return next
    }

    /** Failed/skipped back to pending for a retry round. */
    fun retryUnfinished(
        context: Context,
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState? {
        val current = load(context) ?: return null
        val next = current.copy(
            statuses = current.statuses.filterValuesDirect {
                it == SharedBatchItemStatusDone
            },
            updatedAtMillis = nowMillis,
        )
        saveBatchOperationStoreEntry(context, next)
        return next
    }

    fun clear(context: Context) {
        prefsBatchOperationStoreEntry(context).editDirect().removeDirect(KEY).applyDirect()
    }

    /** State as a JSON object for backup export; null = none. */
    fun exportJsonObject(context: Context): JSONObject? =
        load(context)?.letDirect { stateToJsonBatchOperationStoreEntry(it) }

    /** Parse a backup's batch-operation object. */
    fun parseJsonObject(obj: JSONObject?): BatchOperationState? =
        obj?.letDirect { stateFromJson(it) }

    /**
     * Apply an imported state only when it is newer than the
     * local one (or there is none). Returns whether it applied.
     */
    fun mergeImported(
        context: Context,
        imported: BatchOperationState,
    ): Boolean {
        val local = load(context)
        if (local != null &&
            imported.updatedAtMillis <= local.updatedAtMillis
        ) {
            return false
        }
        saveBatchOperationStoreEntry(context, imported)
        return true
    }

private fun stateToJsonBatchOperationStoreEntry(state: BatchOperationState): JSONObject =
stateToJson(state = state)

private fun prefsBatchOperationStoreEntry(context: Context) =
prefs(context = context)

fun saveBatchOperationStoreEntry(context: Context, state: BatchOperationState) =
save(context = context, state = state)
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val favoriteGroupComparator: Comparator<FavoriteGroup> =
    compareBy<FavoriteGroup> { it.sortOrder }
        .thenBy { it.createdAtMillis }
        .thenBy(SharedCaseInsensitiveOrder) { it.name }

private val savedSearchComparator: Comparator<SavedSearch> =
    compareByDescending<SavedSearch> { it.pinned }
        .thenByDescending { it.lastUsedAtMillis }
        .thenByDescending { it.useCount }
        .thenByDescending { it.createdAtMillis }

private val personalNoteComparator: Comparator<PersonalAppNote> =
    compareByDescending<PersonalAppNote> { it.updatedAtMillis }
        .thenBy { it.appId }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

internal fun favoriteGroupDirect(
    id: String,
    name: String,
    appIds: List<String> = emptyListDirect(),
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
    sortOrder: Int = 0,
): FavoriteGroup = FavoriteGroup(id = id, name = name, appIds = appIds, createdAtMillis = createdAtMillis, updatedAtMillis = updatedAtMillis, sortOrder = sortOrder)

internal fun favoriteGroupImportResultDirect(
    groupsAdded: Int,
    groupsMerged: Int,
    membersAdded: Int,
): FavoriteGroupImportResult = FavoriteGroupImportResult(groupsAdded = groupsAdded, groupsMerged = groupsMerged, membersAdded = membersAdded)

internal fun savedSearchDirect(
    id: String,
    name: String,
    query: String = "",
    filter: CatalogSearchFilter = CatalogSearchFilter(),
    favoritesOnly: Boolean = false,
    category: String? = null,
    sort: String? = null,
    pinned: Boolean = false,
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
    lastUsedAtMillis: Long = 0L,
    useCount: Int = 0,
): SavedSearch = SavedSearch(id = id, name = name, query = query, filter = filter, favoritesOnly = favoritesOnly, category = category, sort = sort, pinned = pinned, createdAtMillis = createdAtMillis, updatedAtMillis = updatedAtMillis, lastUsedAtMillis = lastUsedAtMillis, useCount = useCount)

internal fun personalAppNoteDirect(
    appId: String,
    rating: Int = 0,
    note: String = "",
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
): PersonalAppNote = PersonalAppNote(appId = appId, rating = rating, note = note, createdAtMillis = createdAtMillis, updatedAtMillis = updatedAtMillis)

internal fun homeSectionSettingDirect(
    section: HomeSection,
    visible: Boolean = true,
    sortOrder: Int = 0,
): HomeSectionSetting = HomeSectionSetting(section = section, visible = visible, sortOrder = sortOrder)

internal fun inboxEntryDirect(
    id: String,
    kind: InboxKind,
    title: String,
    body: String = "",
    appId: String? = null,
    timeMillis: Long = 0L,
    read: Boolean = false,
    dedupeKey: String = "",
): InboxEntry = InboxEntry(id = id, kind = kind, title = title, body = body, appId = appId, timeMillis = timeMillis, read = read, dedupeKey = dedupeKey)

internal fun installedListEntryDirect(
    appId: String,
    name: String,
    packageName: String,
    installedVersion: String?,
    installedVersionCode: Long,
    catalogVersion: String,
    hasUpdate: Boolean,
    apkBytes: Long = 0L,
    sourceType: String = "",
    license: String = "",
    category: String = "",
): InstalledListEntry = InstalledListEntry(appId = appId, name = name, packageName = packageName, installedVersion = installedVersion, installedVersionCode = installedVersionCode, catalogVersion = catalogVersion, hasUpdate = hasUpdate, apkBytes = apkBytes, sourceType = sourceType, license = license, category = category)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal fun FavoriteGroups.listFavoriteGroupsEntry(context: Context): List<FavoriteGroup> =
    list(context = context)

internal fun FavoriteGroups.getFavoriteGroupsEntry(context: Context, groupId: String): FavoriteGroup? =
    get(context = context, groupId = groupId)

internal fun FavoriteGroups.createFavoriteGroupsEntry(
        context: Context,
        name: String,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup =
    create(context = context, name = name, nowMillis = nowMillis)

internal fun FavoriteGroups.renameFavoriteGroupsEntry(
        context: Context,
        groupId: String,
        name: String,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup? =
    rename(context = context, groupId = groupId, name = name, nowMillis = nowMillis)

internal fun FavoriteGroups.deleteFavoriteGroupsEntry(context: Context, groupId: String): Boolean =
    delete(context = context, groupId = groupId)

internal fun FavoriteGroups.clearFavoriteGroupsEntry(context: Context) =
    clear(context = context)

internal fun FavoriteGroups.moveAppFavoriteGroupsEntry(
        context: Context,
        appId: String,
        groupId: String?,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroup? =
    moveApp(context = context, appId = appId, groupId = groupId, nowMillis = nowMillis)

internal fun FavoriteGroups.appIdsInGroupFavoriteGroupsEntry(context: Context, groupId: String?): Set<String> =
    appIdsInGroup(context = context, groupId = groupId)

internal fun FavoriteGroups.ungroupedIdsFavoriteGroupsEntry(context: Context): Set<String> =
    ungroupedIds(context = context)

internal fun FavoriteGroups.replaceAllFavoriteGroupsEntry(
        context: Context,
        groups: List<FavoriteGroup>,
    ): List<FavoriteGroup> =
    replaceAll(context = context, groups = groups)

internal fun FavoriteGroups.mergeImportedFavoriteGroupsEntry(
        context: Context,
        imported: List<FavoriteGroup>,
        validIds: Set<String>? = null,
        nowMillis: Long = nowMillisDirect(),
    ): FavoriteGroupImportResult =
    mergeImported(context = context, imported = imported, validIds = validIds, nowMillis = nowMillis)

internal fun FavoriteGroups.exportJsonArrayFavoriteGroupsEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun FavoriteGroups.parseJsonArrayFavoriteGroupsEntry(arr: JSONArray?): List<FavoriteGroup> =
    parseJsonArray(arr = arr)

internal fun SavedSearches.listSavedSearchesEntry(context: Context): List<SavedSearch> =
    list(context = context)

internal fun SavedSearches.saveSavedSearchesEntry(
        context: Context,
        name: String = "",
        query: String = "",
        filter: CatalogSearchFilter = catalogSearchFilterDirect(),
        favoritesOnly: Boolean = false,
        category: String? = null,
        sort: String? = null,
        pinned: Boolean = false,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch =
    save(context = context, name = name, query = query, filter = filter, favoritesOnly = favoritesOnly, category = category, sort = sort, pinned = pinned, nowMillis = nowMillis)

internal fun SavedSearches.togglePinSavedSearchesEntry(context: Context, id: String): Boolean? =
    togglePin(context = context, id = id)

internal fun SavedSearches.markUsedSavedSearchesEntry(
        context: Context,
        id: String,
        nowMillis: Long = nowMillisDirect(),
    ): SavedSearch? =
    markUsed(context = context, id = id, nowMillis = nowMillis)

internal fun SavedSearches.deleteSavedSearchesEntry(context: Context, id: String): Boolean =
    delete(context = context, id = id)

internal fun SavedSearches.mergeImportedSavedSearchesEntry(
        context: Context,
        imported: List<SavedSearch>,
    ): Int =
    mergeImported(context = context, imported = imported)

internal fun SavedSearches.exportJsonArraySavedSearchesEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun SavedSearches.parseJsonArraySavedSearchesEntry(arr: JSONArray?): List<SavedSearch> =
    parseJsonArray(arr = arr)

internal fun PersonalNotesStore.getPersonalNotesStoreEntry(context: Context, appId: String): PersonalAppNote? =
    get(context = context, appId = appId)

internal fun PersonalNotesStore.mergeImportedPersonalNotesStoreEntry(
        context: Context,
        imported: List<PersonalAppNote>,
        validIds: Set<String>? = null,
    ): PersonalNoteImportResult =
    mergeImported(context = context, imported = imported, validIds = validIds)

internal fun PersonalNotesStore.exportJsonArrayPersonalNotesStoreEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun PersonalNotesStore.parseJsonArrayPersonalNotesStoreEntry(arr: JSONArray?): List<PersonalAppNote> =
    parseJsonArray(arr = arr)

internal fun HomeSectionsStore.exportJsonArrayHomeSectionsStoreEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun HomeSectionsStore.parseJsonArrayHomeSectionsStoreEntry(arr: JSONArray?): List<HomeSectionSetting> =
    parseJsonArray(arr = arr)

internal fun HomeSectionsStore.replaceAllHomeSectionsStoreEntry(
        context: Context,
        imported: List<HomeSectionSetting>,
    ): Boolean =
    replaceAll(context = context, imported = imported)

internal fun NotificationInboxStore.listNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind? = null,
        unreadOnly: Boolean = false,
        limit: Int = 100,
    ): List<InboxEntry> =
    list(context = context, kind = kind, unreadOnly = unreadOnly, limit = limit)

internal fun NotificationInboxStore.addNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind,
        title: String,
        body: String = "",
        appId: String? = null,
        dedupeKey: String = "",
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? =
    add(context = context, kind = kind, title = title, body = body, appId = appId, dedupeKey = dedupeKey, nowMillis = nowMillis)

internal fun NotificationInboxStore.addUpdateNotificationInboxStoreEntry(
        context: Context,
        app: CatalogApp,
        installedVersion: String? = null,
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? =
    addUpdate(context = context, app = app, installedVersion = installedVersion, nowMillis = nowMillis)

internal fun NotificationInboxStore.addCatalogChangeNotificationInboxStoreEntry(
        context: Context,
        entry: CatalogChangeEntry,
        nowMillis: Long = entry.timeMillis,
    ): InboxEntry? =
    addCatalogChange(context = context, entry = entry, nowMillis = nowMillis)

internal fun NotificationInboxStore.addCatalogChangeNotificationInboxStoreEntry(
        context: Context,
        added: Int,
        updated: Int,
        removed: Int,
        currentCount: Int,
        generatedAt: String? = null,
        nowMillis: Long = nowMillisDirect(),
    ): InboxEntry? =
    addCatalogChange(context = context, added = added, updated = updated, removed = removed, currentCount = currentCount, generatedAt = generatedAt, nowMillis = nowMillis)

internal fun NotificationInboxStore.markReadNotificationInboxStoreEntry(context: Context, id: String): Boolean =
    markRead(context = context, id = id)

internal fun NotificationInboxStore.markAllReadNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind? = null,
    ): Int =
    markAllRead(context = context, kind = kind)

internal fun NotificationInboxStore.deleteNotificationInboxStoreEntry(context: Context, id: String): Boolean =
    delete(context = context, id = id)

internal fun NotificationInboxStore.clearReadNotificationInboxStoreEntry(context: Context): Int =
    clearRead(context = context)

internal fun NotificationInboxStore.clearNotificationInboxStoreEntry(context: Context, kind: InboxKind? = null): Int =
    clear(context = context, kind = kind)

internal fun NotificationInboxStore.exportJsonArrayNotificationInboxStoreEntry(context: Context): JSONArray =
    exportJsonArray(context = context)

internal fun NotificationInboxStore.parseJsonArrayNotificationInboxStoreEntry(arr: JSONArray?): List<InboxEntry> =
    parseJsonArray(arr = arr)

internal fun NotificationInboxStore.mergeImportedNotificationInboxStoreEntry(
        context: Context,
        imported: List<InboxEntry>,
    ): Int =
    mergeImported(context = context, imported = imported)

internal fun InstalledListExport.summarizeInstalledListExportEntry(entries: List<InstalledListEntry>): InstalledListSummary =
    summarize(entries = entries)

internal fun BatchSelectionStore.loadBatchSelectionStoreEntry(context: Context): Set<String> =
    load(context = context)

internal fun BatchSelectionStore.saveBatchSelectionStoreEntry(context: Context, ids: Set<String>) =
    save(context = context, ids = ids)

internal fun BatchSelectionStore.toggleBatchSelectionStoreEntry(context: Context, appId: String): Set<String> =
    toggle(context = context, appId = appId)

internal fun BatchSelectionStore.selectAllBatchSelectionStoreEntry(
        context: Context,
        ids: Collection<String>,
    ): Set<String> =
    selectAll(context = context, ids = ids)

internal fun BatchSelectionStore.invertBatchSelectionStoreEntry(
        context: Context,
        ids: Collection<String>,
    ): Set<String> =
    invert(context = context, ids = ids)

internal fun BatchSelectionStore.clearBatchSelectionStoreEntry(context: Context) =
    clear(context = context)

internal fun BatchSelectionStore.pruneBatchSelectionStoreEntry(context: Context, validIds: Set<String>): Int =
    prune(context = context, validIds = validIds)

internal fun BatchOperationStore.loadBatchOperationStoreEntry(context: Context): BatchOperationState? =
    load(context = context)

internal fun BatchOperationStore.startBatchOperationStoreEntry(
        context: Context,
        operation: BatchOperation,
        appIds: List<String>,
        note: String = "",
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState =
    start(context = context, operation = operation, appIds = appIds, note = note, nowMillis = nowMillis)

internal fun BatchOperationStore.setStatusBatchOperationStoreEntry(
        context: Context,
        appId: String,
        status: BatchItemStatus,
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState? =
    setStatus(context = context, appId = appId, status = status, nowMillis = nowMillis)

internal fun BatchOperationStore.retryUnfinishedBatchOperationStoreEntry(
        context: Context,
        nowMillis: Long = nowMillisDirect(),
    ): BatchOperationState? =
    retryUnfinished(context = context, nowMillis = nowMillis)

internal fun BatchOperationStore.clearBatchOperationStoreEntry(context: Context) =
    clear(context = context)

internal fun BatchOperationStore.exportJsonObjectBatchOperationStoreEntry(context: Context): JSONObject? =
    exportJsonObject(context = context)

internal fun BatchOperationStore.parseJsonObjectBatchOperationStoreEntry(obj: JSONObject?): BatchOperationState? =
    parseJsonObject(obj = obj)

internal fun BatchOperationStore.mergeImportedBatchOperationStoreEntry(
        context: Context,
        imported: BatchOperationState,
    ): Boolean =
    mergeImported(context = context, imported = imported)

internal fun normalizeHomeSectionsEntry(
    stored: List<HomeSectionSetting>,
): List<HomeSectionSetting> =
normalizeHomeSections(stored = stored)
