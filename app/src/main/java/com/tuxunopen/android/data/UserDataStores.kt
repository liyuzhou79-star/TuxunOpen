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
    val appIds: List<String> = emptyListEntry(),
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
    val membersAdded: Int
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
internal object FavoriteGroups {
    private const val PREFS = "tuxunopen-favorite-groups"
    private const val KEY = "groups"
    // fav-group-count-200 (v10.512.0):
    // only 50 groups could exist while
    // favorites hold 20000 and one
    // group holds 10000; importing a
    // backup with more groups silently
    // dropped the rest. Cap is 200 now;
    // read-back, create, import merge
    // and parse all eat this constant.
    private const val MAX_GROUPS = 200
    private const val MAX_NAME = 30
    // fav-group-cap-10000 (v10.509.0):
    // one group held 1000 while
    // favorites hold 20000 and import
    // takes 10000, so a big imported
    // list could not land in one
    // group. Cap is 10000 now, same
    // as the import cap; read-back,
    // import merge, ungrouped move
    // and group merge all eat this
    // one constant.
    private const val MAX_MEMBERS = 10_000

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun groupFromJson(obj: JSONObject): FavoriteGroup? {
        val id = obj.optStringEntry("id").trimEntry()
        val name = obj.optStringEntry("name").trimEntry()
        if (id.isBlankEntry() || name.isBlankEntry()) return null
        val rawIds = obj.optJSONArrayEntry("appIds")
        // Perf (v6.58.0): map + filter + distinct + take
        // was four passes; collect valid ids in one
        // pass with inline dedupe, stop at the cap.
        // Same members, same order.
        val appIds = if (rawIds == null) {
            emptyListEntry()
        } else {
            val seen = hashSetEntry<String>()
            val out = arrayListEntry<String>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(rawIds.lengthEntry(), 10_000)) {
                val id = rawIds.optStringEntry(i).trimEntry()
                if (id.lengthEntry() !in 1..128 ||
                    !isValidIdEntry(id)
                ) continue
                if (!seen.addEntry(id)) continue
                out.addEntry(id)
                if (out.sizeEntry() >= MAX_MEMBERS) break
            }
            out
        }
        return favoriteGroupEntry(
            id,
            name = name.takeEntry(MAX_NAME),
            appIds = appIds,
            // Fail-safe (v10.1.0): future times skew
            // group ordering; an extreme sortOrder
            // + 1 overflows and flips the order.
            createdAtMillis = obj.optLongEntry("createdAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            updatedAtMillis = obj.optLongEntry("updatedAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            sortOrder = obj.optIntEntry("sortOrder")
                .coerceInEntry(-100_000, 100_000)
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
        val entries: List<FavoriteGroup>
    )

    @Volatile
    private var groupsCache: GroupsCache? = null

    private fun loadRaw(context: Context): List<FavoriteGroup> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = groupsCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            // Perf (v6.61.0): mapNotNull built an
            // intermediate list; collect directly.
            val list = arrayListEntry<FavoriteGroup>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
                // Cap (v9.7.0): groups cap at MAX_GROUPS;
                // stop scanning a corrupt giant array.
                if (list.sizeEntry() >= MAX_GROUPS) break
                val group = arr.optJSONObjectEntry(i)
                    ?.letEntry { groupFromJson(it) }
                if (group != null) list.addEntry(group)
            }
            list
        } catch (_: Exception) {
            // Corrupt storage must not crash the favorites page;
            // the next save rewrites it cleanly.
            emptyListEntry()
        }
        groupsCache = GroupsCache(raw, day, parsed)
        return parsed
    }

    private inline fun persist(context: Context, groups: List<FavoriteGroup>) {
        val arr = jsonArrayOfEntry(groups) { FavoritesShare.groupToJsonEntry(it) }
        prefs(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    private inline fun sorted(
        groups: List<FavoriteGroup>,
    ): List<FavoriteGroup> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListEntry(groups)
        list.sortWithEntry(
            favoriteGroupComparator
        )
        return list
    }

    private inline fun cleanName(name: String): String {
        val clean = name.trimEntry()
        if (clean.isEmptyEntry()) {
            throw illegalArgumentEntry("分组名字不能为空。")
        }
        if (clean.lengthEntry() > MAX_NAME) {
            throw illegalArgumentEntry(
                "分组名字太长了，最多 $MAX_NAME 个字。"
            )
        }
        return clean
    }

    private inline fun checkNameFree(
        groups: List<FavoriteGroup>,
        name: String,
        exceptId: String?,
    ) {
        // Perf (v6.66.0): any{} lambda pass; scan
        // directly to the hit. Same answer.
        var taken = false
        for (group in groups) {
            if (group.id != exceptId &&
                group.name.equalsIgnoreCaseEntry(name, ignoreCase = true)
            ) {
                taken = true
                break
            }
        }
        if (taken) {
            throw illegalArgumentEntry("已经有叫「$name」的分组了。")
        }
    }

    private inline fun checkAppId(appId: String): String {
        val clean = appId.trimEntry()
        if (clean.lengthEntry() !in 1..128 || !isValidIdEntry(clean)) {
            throw illegalArgumentEntry(
                "这个 App 的 id 不合法：" +
                    appId.takeEntry(40)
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
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroup {
        val clean = cleanName(name)
        val groups = loadRaw(context)
        if (groups.sizeEntry() >= MAX_GROUPS) {
            throw illegalArgumentEntry(
                "分组太多了，最多 $MAX_GROUPS 个，先删掉不用的吧。"
            )
        }
        checkNameFree(groups, clean, exceptId = null)
        val group = favoriteGroupEntry(
            id = "g${randomUuidEntry().toStringEntry().replaceEntry("-", "")}",
            name = clean,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            sortOrder = (groups.maxOfDirectOrNull { it.sortOrder } ?: -1) + 1
        )
        persist(context, groups + group)
        return group
    }

    /** Rename; null when the group is gone, throws on a taken name. */
    fun rename(
        context: Context,
        groupId: String,
        name: String,
        nowMillis: Long = nowMillisEntry(),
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
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            next.addEntry(if (group.id == groupId) renamed else group)
        }
        persist(context, next)
        return renamed
    }

    /**
     * Move a group one step in display order
     * (favorite-group-move, v10.450.0): swap
     * with the neighbour and renumber
     * sortOrder 0..n-1, which also repairs
     * duplicate orders in old data. Members,
     * names and times are untouched. False
     * when already at that end, the group is
     * gone, or delta is not one step.
     */
    internal fun moveGroup(
        context: Context,
        groupId: String,
        delta: Int,
    ): Boolean {
        if (delta != -1 && delta != 1) return false
        val groups = sorted(loadRaw(context))
        var index = -1
        for (i in groups.indicesEntry()) {
            if (groups[i].id == groupId) {
                index = i
                break
            }
        }
        if (index < 0) return false
        val target = index + delta
        if (target < 0 ||
            target >= groups.sizeEntry()
        ) {
            return false
        }
        val next =
            arrayListEntry<FavoriteGroup>(
                groups.sizeEntry()
            )
        for (i in groups.indicesEntry()) {
            val group = when (i) {
                index -> groups[target]
                target -> groups[index]
                else -> groups[i]
            }
            next.addEntry(
                group.copy(sortOrder = i)
            )
        }
        persist(context, next)
        return true
    }

    /**
     * Delete a group. Its apps stay favorites, just ungrouped.
     * False when the group was already gone.
     */
    internal fun delete(context: Context, groupId: String): Boolean {
        val groups = loadRaw(context)
        // Perf (v6.62.0): filter copied the group list;
        // collect directly. Same stored groups.
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            if (group.id != groupId) next.addEntry(group)
        }
        if (next.sizeEntry() == groups.sizeEntry()) return false
        persist(context, next)
        return true
    }

    /** Delete every group; favorites themselves are untouched. */
    fun clear(context: Context) {
        prefs(context).editEntry().removeEntry(KEY).applyEntry()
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
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroup? {
        val cleanId = checkAppId(appId)
        val groups = loadRaw(context)
        // Perf (v6.66.0): none{} lambda pass; scan
        // directly to the hit. Same answer.
        if (groupId != null) {
            var target: FavoriteGroup? = null
            for (group in groups) {
                if (group.id == groupId) {
                    target = group
                    break
                }
            }
            val landing = target ?: return null
            // fav-group-cap-10000 (v10.509.0):
            // a full target used to strip the
            // app from its old group, fail to
            // add it, auto-favorite it and
            // still return the target, so the
            // UI reported a move that never
            // landed. Full and not already
            // there now changes nothing.
            if (landing.appIds.sizeEntry() >=
                MAX_MEMBERS &&
                cleanId !in landing.appIds
            ) {
                return null
            }
        }
        var landed: FavoriteGroup? = null
        // Perf (v6.62.0): map + filter + take built
        // several lists per group; build each directly
        // (cap applied the same way). Same stored groups.
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            val without = arrayListEntry<String>(group.appIds.sizeEntry())
            for (id in group.appIds) {
                if (id != cleanId) without.addEntry(id)
            }
            val updated = if (group.id == groupId) {
                val merged = arrayListEntry<String>(without.sizeEntry())
                for (id in without) {
                    if (merged.sizeEntry() >= MAX_MEMBERS) break
                    merged.addEntry(id)
                }
                if (merged.sizeEntry() < MAX_MEMBERS) {
                    merged.addEntry(cleanId)
                }
                group.copy(
                    appIds = merged,
                    updatedAtMillis = nowMillis
                )
            } else if (without.sizeEntry() != group.appIds.sizeEntry()) {
                group.copy(
                    appIds = without,
                    updatedAtMillis = nowMillis
                )
            } else {
                group
            }
            if (updated.id == groupId) landed = updated
            next.addEntry(updated)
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

    // favorites-ungrouped-move-all (v10.381.0):
    // move every id in [ids] that is still a
    // favorite and in no group into [groupId],
    // one persist. Already-grouped, unfavorited
    // and duplicate ids are skipped; the member
    // cap stops the fill and the rest stay
    // ungrouped. Unknown group moves nothing.
    // Returns how many really landed.
    internal fun moveUngrouped(
        context: Context,
        ids: List<String>,
        groupId: String,
        nowMillis: Long = nowMillisEntry(),
    ): Int {
        val groups = loadRaw(context)
        var target: FavoriteGroup? = null
        val grouped = hashSetEntry<String>()
        for (group in groups) {
            if (group.id == groupId) {
                target = group
            }
            for (id in group.appIds) {
                grouped.addEntry(id)
            }
        }
        val landing = target ?: return 0
        val favorites =
            FavoritesStore.loadFavoritesStoreEntry(context)
        val room =
            MAX_MEMBERS - landing.appIds.sizeEntry()
        if (room <= 0) return 0
        val moved = arrayListEntry<String>()
        val seen = hashSetEntry<String>()
        for (raw in ids) {
            if (moved.sizeEntry() >= room) break
            val id = raw.trimEntry()
            if (id.isEmptyEntry()) continue
            if (!seen.addEntry(id)) continue
            if (id !in favorites) continue
            if (id in grouped) continue
            moved.addEntry(id)
        }
        if (moved.isEmptyEntry()) return 0
        val next =
            arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            if (group.id == groupId) {
                val merged = arrayListEntry<String>(
                    group.appIds.sizeEntry() +
                        moved.sizeEntry()
                )
                for (id in group.appIds) {
                    merged.addEntry(id)
                }
                for (id in moved) {
                    merged.addEntry(id)
                }
                next.addEntry(
                    group.copy(
                        appIds = merged,
                        updatedAtMillis = nowMillis
                    )
                )
            } else {
                next.addEntry(group)
            }
        }
        persist(context, next)
        return moved.sizeEntry()
    }

    /**
     * Merge [sourceId] into [targetId]
     * (favorites-group-merge, v10.462.0):
     * target members keep their order,
     * source members follow in source
     * order, ids already in the target
     * are not added twice, and the
     * source group is deleted. Favorites
     * and tags are untouched. Returns
     * how many stored ids were added,
     * -1 when either group is gone or
     * both are the same group, -2 when
     * the target would pass the member
     * cap (then nothing changes).
     */
    internal fun mergeGroup(
        context: Context,
        sourceId: String,
        targetId: String,
        nowMillis: Long = nowMillisEntry(),
    ): Int {
        if (sourceId == targetId) return -1
        val groups = loadRaw(context)
        var source: FavoriteGroup? = null
        var target: FavoriteGroup? = null
        for (group in groups) {
            if (group.id == sourceId) source = group
            if (group.id == targetId) target = group
        }
        val from = source ?: return -1
        val into = target ?: return -1
        val merged = arrayListEntry<String>(
            into.appIds.sizeEntry() +
                from.appIds.sizeEntry()
        )
        val seen = hashSetEntry<String>()
        for (id in into.appIds) {
            if (seen.addEntry(id)) {
                merged.addEntry(id)
            }
        }
        var added = 0
        for (id in from.appIds) {
            if (seen.addEntry(id)) {
                merged.addEntry(id)
                added++
            }
        }
        if (merged.sizeEntry() > MAX_MEMBERS) {
            return -2
        }
        val next =
            arrayListEntry<FavoriteGroup>(
                groups.sizeEntry()
            )
        for (group in groups) {
            if (group.id == sourceId) continue
            if (group.id == targetId) {
                next.addEntry(
                    group.copy(
                        appIds = merged,
                        updatedAtMillis = nowMillis
                    )
                )
            } else {
                next.addEntry(group)
            }
        }
        persist(context, next)
        return added
    }

    /** Add to a group; same move semantics as [moveApp]. */
    internal inline fun addApp(
        context: Context,
        groupId: String,
        appId: String,
    ): FavoriteGroup? = moveApp(context, appId, groupId)

    /** The group holding [appId], or null when ungrouped/unfavorited. */
    internal fun groupOf(context: Context, appId: String): FavoriteGroup? {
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
            val grouped = hashSetEntry<String>(groups.sizeEntry() * 2)
            for (group in groups) {
                for (id in group.appIds) grouped.addEntry(id)
            }
            val out = linkedHashSetEntry<String>(favorites.sizeEntry() * 2)
            for (id in favorites) {
                if (id !in grouped) out.addEntry(id)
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
        if (group == null) return emptySetEntry()
        val out = linkedHashSetEntry<String>(group.appIds.sizeEntry() * 2)
        for (id in group.appIds) {
            if (id in favorites) out.addEntry(id)
        }
        return out
    }

    /** Ungrouped favorite ids; same as appIdsInGroup(context, null). */
    internal inline fun ungroupedIds(context: Context): Set<String> =
        appIdsInGroup(context, null)

    /**
     * Catalog apps of a group (null = ungrouped), in moved-in
     * order for a group and catalog order for ungrouped. Ids the
     * catalog no longer knows are skipped, not faked.
     */
    internal fun appsInGroup(
        context: Context,
        groupId: String?,
        catalog: List<CatalogApp>,
    ): List<CatalogApp> {
        val ids = appIdsInGroup(context, groupId)
        // Perf (v6.64.0): associateBy + filter/mapNotNull
        // copied the catalog; collect directly in
        // catalog order (ungrouped) or moved-in order
        // (group). Same apps, same order.
        val out = arrayListEntry<CatalogApp>(catalog.sizeEntry().coerceAtMostEntry(512))
        if (groupId == null) {
            for (app in catalog) {
                if (app.id in ids) out.addEntry(app)
            }
        } else {
            // Perf (v10.21.0): only group member
            // ids are ever looked up, so only
            // those are collected instead of the
            // whole catalog (later duplicate id
            // still wins). Same apps, same order.
            val byId = hashMapEntry<String, CatalogApp>(
                ids.sizeEntry() * 2
            )
            for (app in catalog) {
                if (app.id in ids) byId[app.id] = app
            }
            for (id in ids) byId[id]?.letEntry { out.addEntry(it) }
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
        val grouped = hashSetEntry<String>(groups.sizeEntry() * 2)
        val result = linkedHashMapEntry<String?, Int>((groups.sizeEntry() * 2).coerceAtMostEntry(512))
        for (group in groups) {
            // Perf (v6.64.0): filter copied the members
            // just to count and mark them; count and
            // mark in one pass. Same counts.
            var members = 0
            for (id in group.appIds) {
                if (id in favorites) {
                    members++
                    grouped.addEntry(id)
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
    internal fun reorder(context: Context, orderedGroupIds: List<String>) {
        val groups = loadRaw(context)
        // Perf (v6.64.0): withIndex + associate + map
        // copied the order and the groups; build both
        // directly. Same order, same sort orders.
        val order = hashMapEntry<String, Int>((orderedGroupIds.sizeEntry() * 2).coerceAtMostEntry(512))
        for (index in orderedGroupIds.indicesEntry()) {
            order[orderedGroupIds[index]] = index
        }
        val fallback = orderedGroupIds.sizeEntry()
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            next.addEntry(group.copy(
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
    internal fun syncWithFavorites(context: Context): Int {
        val favorites = FavoritesStore.loadFavoritesStoreEntry(context)
        var dropped = 0
        val groups = loadRaw(context)
        // Perf (v6.64.0): map + filter copied the
        // groups and members; collect directly.
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            val kept = arrayListEntry<String>(group.appIds.sizeEntry())
            for (id in group.appIds) {
                if (id in favorites) kept.addEntry(id)
            }
            dropped += group.appIds.sizeEntry() - kept.sizeEntry()
            next.addEntry(
                if (kept.sizeEntry() == group.appIds.sizeEntry()) {
                    group
                } else {
                    group.copy(appIds = kept)
                }
            )
        }
        if (dropped > 0) persist(context, next)
        return dropped
    }

    /**
     * Drop memberships whose ids the catalog no longer knows.
     * Call only with a complete catalog; returns drops.
     */
    internal fun prune(context: Context, validIds: Set<String>): Int {
        var dropped = 0
        val groups = loadRaw(context)
        // Perf (v6.64.0): map + filter copied the
        // groups and members; collect directly.
        val next = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            val kept = arrayListEntry<String>(group.appIds.sizeEntry())
            for (id in group.appIds) {
                if (id in validIds) kept.addEntry(id)
            }
            dropped += group.appIds.sizeEntry() - kept.sizeEntry()
            next.addEntry(
                if (kept.sizeEntry() == group.appIds.sizeEntry()) {
                    group
                } else {
                    group.copy(appIds = kept)
                }
            )
        }
        if (dropped > 0) persist(context, next)
        return dropped
    }

    /** Replace all groups (backup restore with replace semantics). */
    internal fun replaceAll(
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
    internal fun mergeImported(
        context: Context,
        imported: List<FavoriteGroup>,
        validIds: Set<String>? = null,
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroupImportResult {
        val incoming = normalizeImported(imported, validIds)
        if (incoming.isEmptyEntry()) {
            return favoriteGroupImportResultEntry(0, 0, 0)
        }
        val groups = arrayListEntry(loadRaw(context))
        var added = 0
        var merged = 0
        var membersAdded = 0
        val favorites = linkedHashSetEntry(FavoritesStore.loadFavoritesStoreEntry(context))
        for (group in incoming) {
            val byName = groups.indexOfFirstEntry {
                it.name.equalsIgnoreCaseEntry(group.name, ignoreCase = true)
            }
            if (byName >= 0) {
                val current = groups[byName]
                val before = current.appIds.toSetEntry()
                // Imported membership wins over other local groups:
                // an app still lives in at most one group.
                for (i in groups.indicesEntry()) {
                    if (i != byName) {
                        // Perf (v6.64.0): filter copied the
                        // members; collect directly.
                        val kept = arrayListEntry<String>()
                        for (id in groups[i].appIds) {
                            if (id !in group.appIds) kept.addEntry(id)
                        }
                        groups[i] = groups[i].copy(appIds = kept)
                    }
                }
                // Perf (v6.56.0): concat + distinct + take
                // was three passes; collect once, dedupe
                // inline, stop at the cap. Same members.
                val union = runEntry {
                    val seen = hashSetEntry<String>(current.appIds.sizeEntry() * 2)
                    val out = arrayListEntry<String>(current.appIds.sizeEntry())
                    for (id in current.appIds) {
                        if (seen.addEntry(id)) {
                            out.addEntry(id)
                            if (out.sizeEntry() >= MAX_MEMBERS) break
                        }
                    }
                    if (out.sizeEntry() < MAX_MEMBERS) {
                        for (id in group.appIds) {
                            if (seen.addEntry(id)) {
                                out.addEntry(id)
                                if (out.sizeEntry() >= MAX_MEMBERS) break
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
                    updatedAtMillis = nowMillis
                )
                merged++
            } else if (groups.sizeEntry() < MAX_GROUPS) {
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
                        id = "g${randomUuidEntry().toStringEntry()}"
                            .replaceEntry("-", "")
                    )
                } else {
                    group
                }
                for (i in groups.indicesEntry()) {
                    // Perf (v6.64.0): filter copied the
                    // members; collect directly.
                    val kept = arrayListEntry<String>()
                    for (id in groups[i].appIds) {
                        if (id !in fresh.appIds) kept.addEntry(id)
                    }
                    groups[i] = groups[i].copy(appIds = kept)
                }
                groups.addEntry(
                    fresh.copy(
                        sortOrder = (groups.maxOfDirectOrNull {
                            it.sortOrder
                        } ?: -1) + 1,
                        updatedAtMillis = nowMillis,
                    )
                )
                membersAdded += fresh.appIds.sizeEntry()
                added++
            }
            favorites.addAllEntry(group.appIds)
        }
        persist(context, groups)
        FavoritesStore.saveFavoritesStoreEntry(context, favorites)
        return favoriteGroupImportResultEntry(added, merged, membersAdded)
    }

    private inline fun normalizeImported(
        groups: List<FavoriteGroup>,
        validIds: Set<String>?,
    ): List<FavoriteGroup> {
        val seenNames = hashSetEntry<String>(groups.sizeEntry() * 2)
        val claimed = hashSetEntry<String>(groups.sizeEntry() * 2)
        val result = arrayListEntry<FavoriteGroup>(groups.sizeEntry())
        for (group in groups) {
            val name = group.name.trimEntry().takeEntry(MAX_NAME)
            if (name.isEmptyEntry()) continue
            if (!seenNames.addEntry(name.lowercaseEntry())) continue
            // First group to claim an app keeps it (one-group rule).
            // Perf (v6.64.0): map + filter + take copied
            // the members three times; one pass trims,
            // judges, claims and stops at the cap.
            // Same members, same claims.
            val members = arrayListEntry<String>(group.appIds.sizeEntry())
            for (raw in group.appIds) {
                val id = raw.trimEntry()
                if (id.lengthEntry() in 1..128 &&
                    isValidIdEntry(id) &&
                    (validIds == null || id in validIds) &&
                    claimed.addEntry(id)
                ) {
                    // Claims past the cap still count,
                    // exactly as filter-then-take did.
                    if (members.sizeEntry() < MAX_MEMBERS) {
                        members.addEntry(id)
                    }
                }
            }
            result.addEntry(
                group.copy(
                    id = group.id.trimEntry().ifBlankDirect {
                        "g${randomUuidEntry().toStringEntry()}"
                            .replaceEntry("-", "")
                    },
                    name = name,
                    appIds = members,
                )
            )
            if (result.sizeEntry() >= MAX_GROUPS) break
        }
        return result
    }

    /** Groups as a JSON array, for backup/favorites export. */
    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { FavoritesShare.groupToJsonEntry(it) }
        return arr
    }

    /**
     * Parse a groups JSON array (backup import). Malformed
     * entries are skipped; a non-array yields an empty list.
     */
    internal fun parseJsonArray(arr: JSONArray?): List<FavoriteGroup> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.64.0): range + mapNotNull copied
        // the groups; collect directly. Same groups.
        val out = arrayListEntry<FavoriteGroup>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            if (out.sizeEntry() >= MAX_GROUPS) break
            arr.optJSONObjectEntry(i)?.letEntry { groupFromJson(it) }?.letEntry { out.addEntry(it) }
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
    val filter: CatalogSearchFilter = catalogSearchFilterEntry(),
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
    val isMeaningful
        get() = query.isNotBlankEntry() || filter.isActive ||
            favoritesOnly || !category.isNullOrBlankEntry()

    /**
     * Facet/category/favorites match. Keyword matching stays with
     * the UI search (pinyin etc.); [matchesQuery] is only the
     * plain name/author/package fallback.
     */
    // Perf (v6.40.0): the trimmed category and the trimmed,
    // lowercased keyword used to be rebuilt for every app
    // checked. Fields are vals; cache on the instance.
    private val wantedCategory by lazy {
        category?.trimEntry().orEmptyEntry()
    }
    private val queryKey by lazy {
        query.trimEntry().lowercaseEntry()
    }

    fun matches(
        app: CatalogApp,
        favoriteIds: Set<String> = emptySetEntry(),
    ): Boolean {
        if (favoritesOnly && app.id !in favoriteIds) return false
        if (wantedCategory.isNotEmptyEntry() &&
            !app.category.equalsIgnoreCaseEntry(wantedCategory, ignoreCase = true)
        ) {
            return false
        }
        return filter.matches(app)
    }

    /** Plain substring keyword match on name/author/package/id. */
    fun matchesQuery(app: CatalogApp): Boolean {
        val q = queryKey
        if (q.isEmptyEntry()) return true
        // Perf (v6.38.0): case-insensitive contains on
        // the raw fields; lowercase() copied all four
        // strings for every app checked.
        return app.name.containsEntry(q, ignoreCase = true) ||
            app.author.containsEntry(q, ignoreCase = true) ||
            app.packageName.containsEntry(q, ignoreCase = true) ||
            app.id.containsEntry(q, ignoreCase = true)
    }

    /** "关键词 · GitHub · MIT · ≤50MB · 只看收藏" style summary. */
    fun summary(): String {
        val parts = arrayListEntry<String>()
        if (query.isNotBlankEntry()) parts.addEntry(query.trimEntry())
        category?.trimEntry()?.takeIfEntry { it.isNotEmptyEntry() }?.letEntry { parts.addEntry(it) }
        for (source in filter.sources.sortedEntry()) {
            parts.addEntry(
                when (CatalogSearchFilter.normalizeSourceCatalogSearchFilterEntry(source)) {
                    "github" -> "GitHub"
                    "fdroid" -> "F-Droid"
                    "tor" -> "Tor 官方"
                    else -> source
                }
            )
        }
        for (license in filter.licenses.sortedEntry()) parts.addEntry(license)
        val lo = filter.minSizeBytes
        val hi = filter.maxSizeBytes
        if (lo != null && hi != null) {
            parts.addEntry("${formatSizeEntry(lo)}–${formatSizeEntry(hi)}")
        } else if (hi != null) {
            parts.addEntry("≤${formatSizeEntry(hi)}")
        } else if (lo != null) {
            parts.addEntry("≥${formatSizeEntry(lo)}")
        }
        if (favoritesOnly) parts.addEntry("只看收藏")
        return if (parts.isEmptyEntry()) "全部应用" else parts.joinEntry(" · ")
    }
}

/**
 * Saved search conditions, persisted as one JSON string. Saving
 * a condition identical to an existing one updates that entry
 * (name/pinned) instead of piling up duplicates.
 */
internal object SavedSearches {
    private const val PREFS = "tuxunopen-saved-searches"
    private const val KEY = "searches"
    // saved-search-cap-200 (v10.513.0):
    // only 50 saved searches could
    // exist while subscriptions hold
    // 1000 and groups hold 200;
    // importing a backup with more
    // silently dropped the rest.
    // Cap is 200 now; read-back,
    // save, import merge and parse
    // all eat this constant.
    private const val MAX_SAVED = 200
    private const val MAX_NAME = 40
    private const val MAX_QUERY = 100

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private fun normalizeFilter(
        filter: CatalogSearchFilter,
    ): CatalogSearchFilter {
        val lo = filter.minSizeBytes?.coerceAtLeastEntry(0L)
        val hi = filter.maxSizeBytes?.coerceAtLeastEntry(0L)
        // Perf (v6.56.0): source/license sets built
        // directly, one pass each. Same conditions.
        val sources = linkedHashSetEntry<String>(filter.sources.sizeEntry() * 2)
        for (source in filter.sources) {
            CatalogSearchFilter.normalizeSourceCatalogSearchFilterEntry(source)
                ?.letEntry { sources.addEntry(it) }
        }
        val licenses = linkedHashSetEntry<String>(filter.licenses.sizeEntry() * 2)
        for (license in filter.licenses) {
            val trimmed = license.trimEntry()
            if (trimmed.isNotEmptyEntry()) licenses.addEntry(trimmed)
        }
        return catalogSearchFilterEntry(
            sources,
            licenses,
            minSizeBytes = if (lo != null && hi != null) {
                minEntry(lo, hi)
            } else {
                lo
            },
            maxSizeBytes = if (lo != null && hi != null) {
                maxEntry(lo, hi)
            } else {
                hi
            }
        )
    }

    private inline fun sameCondition(a: SavedSearch, b: SavedSearch): Boolean =
        a.query.trimEntry().equalsIgnoreCaseEntry(b.query.trimEntry(), ignoreCase = true) &&
            a.favoritesOnly == b.favoritesOnly &&
            a.category?.trimEntry().orEmptyEntry()
                .equalsIgnoreCaseEntry(b.category?.trimEntry().orEmptyEntry(), ignoreCase = true) &&
            a.sort?.trimEntry().orEmptyEntry() == b.sort?.trimEntry().orEmptyEntry() &&
            normalizeFilterSavedSearchesEntry(a.filter) == normalizeFilterSavedSearchesEntry(b.filter)

    private inline fun searchToJson(search: SavedSearch): JSONObject {
        val filter = jsonObjectEntry()
            .putEntry("sources", jsonArrayEntry(search.filter.sources.sortedEntry()))
            .putEntry("licenses", jsonArrayEntry(search.filter.licenses.sortedEntry()))
        search.filter.minSizeBytes?.letEntry { filter.putEntry("minSizeBytes", it) }
        search.filter.maxSizeBytes?.letEntry { filter.putEntry("maxSizeBytes", it) }
        return jsonObjectEntry()
            .putEntry("id", search.id)
            .putEntry("name", search.name)
            .putEntry("query", search.query)
            .putEntry("filter", filter)
            .putEntry("favoritesOnly", search.favoritesOnly)
            .putEntry("category", search.category ?: SharedJsonNull)
            .putEntry("sort", search.sort ?: SharedJsonNull)
            .putEntry("pinned", search.pinned)
            .putEntry("createdAt", search.createdAtMillis)
            .putEntry("updatedAt", search.updatedAtMillis)
            .putEntry("lastUsedAt", search.lastUsedAtMillis)
            .putEntry("useCount", search.useCount)
    }

    private inline fun stringSet(arr: JSONArray?): Set<String> {
        // Perf (v6.56.0): map + filter + toSet was three
        // passes; fill the set directly.
        if (arr == null) return emptySetEntry()
        val out = linkedHashSetEntry<String>()
        // Fail-safe (v10.1.0): source/license sets
        // are tiny; bound the scan and each value.
        for (i in 0 until minEntry(arr.lengthEntry(), 200)) {
            val value = arr.optStringEntry(i).trimEntry()
                .takeEntry(100)
            if (value.isNotEmptyEntry()) out.addEntry(value)
        }
        return out
    }

    private inline fun searchFromJson(obj: JSONObject): SavedSearch? {
        val id = obj.optStringEntry("id").trimEntry()
        if (id.isBlankEntry()) return null
        val filterObj = obj.optJSONObjectEntry("filter")
        val filter = normalizeFilterSavedSearchesEntry(
            catalogSearchFilterEntry(
                sources = stringSetSavedSearchesEntry(filterObj?.optJSONArrayEntry("sources")),
                licenses = stringSetSavedSearchesEntry(filterObj?.optJSONArrayEntry("licenses")),
                minSizeBytes = if (filterObj != null &&
                    filterObj.hasEntry("minSizeBytes") &&
                    !filterObj.isNullEntry("minSizeBytes")
                ) {
                    filterObj.optLongEntry("minSizeBytes")
                } else {
                    null
                },
                maxSizeBytes = if (filterObj != null &&
                    filterObj.hasEntry("maxSizeBytes") &&
                    !filterObj.isNullEntry("maxSizeBytes")
                ) {
                    filterObj.optLongEntry("maxSizeBytes")
                } else {
                    null
                },
            )
        )
        val search = savedSearchEntry(
            id,
            name = obj.optStringEntry("name").trimEntry().takeEntry(MAX_NAME),
            query = obj.optStringEntry("query").trimEntry().takeEntry(MAX_QUERY),
            filter = filter,
            favoritesOnly = obj.optBooleanEntry("favoritesOnly"),
            category = obj.optStringEntry("category").trimEntry()
                .takeIfEntry { it.isNotEmptyEntry() && it != "null" },
            sort = obj.optStringEntry("sort").trimEntry()
                .takeIfEntry { it.isNotEmptyEntry() && it != "null" },
            pinned = obj.optBooleanEntry("pinned"),
            createdAtMillis = obj.optLongEntry("createdAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            updatedAtMillis = obj.optLongEntry("updatedAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            lastUsedAtMillis = obj.optLongEntry("lastUsedAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            useCount = obj.optIntEntry("useCount")
                .coerceInEntry(0, 1_000_000)
        )
        return if (search.isMeaningful) {
            search.copy(
                name = search.name.ifBlankDirect { search.summary() }
                    .takeEntry(MAX_NAME)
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
        val entries: List<SavedSearch>
    )

    @Volatile
    private var searchesCache: SearchesCache? = null

    private fun loadRaw(context: Context): List<SavedSearch> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = searchesCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            // Perf (v6.61.0): collect directly.
            val list = arrayListEntry<SavedSearch>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
                if (list.sizeEntry() >= MAX_SAVED) break
                val search = arr.optJSONObjectEntry(i)
                    ?.letEntry { searchFromJson(it) }
                if (search != null) list.addEntry(search)
            }
            list
        } catch (_: Exception) {
            emptyListEntry()
        }
        searchesCache = SearchesCache(raw, day, parsed)
        return parsed
    }

    private inline fun persist(context: Context, searches: List<SavedSearch>) {
        val arr = jsonArrayOfEntry(searches) { searchToJsonSavedSearchesEntry(it) }
        prefsSavedSearchesEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    /**
     * Saved searches, pinned first, then most recently used,
     * then most used, then newest. This is the display order.
     */
    fun list(context: Context): List<SavedSearch> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListEntry(loadRawSavedSearchesEntry(context))
        list.sortWithEntry(
            savedSearchComparator
        )
        return list
    }

    /** Pinned searches only, in [list] order. */
    fun pinned(context: Context): List<SavedSearch> {
        // Perf (v6.64.0): filter copied the pinned
        // list; collect directly. Same order.
        val out = arrayListEntry<SavedSearch>()
        for (search in list(context)) {
            if (search.pinned) out.addEntry(search)
        }
        return out
    }

    fun get(context: Context, id: String): SavedSearch? =
        loadRawSavedSearchesEntry(context).firstEntry { it.id == id }

    /**
     * Save a condition. A blank [name] gets the condition summary.
     * Saving an identical condition updates the existing entry's
     * name/pinned and returns it instead of duplicating. Throws
     * IllegalArgumentException when there is nothing to save or
     * the cap is hit.
     */
    internal fun save(
        context: Context,
        name: String = "",
        query: String = "",
        filter: CatalogSearchFilter = catalogSearchFilterEntry(),
        favoritesOnly: Boolean = false,
        category: String? = null,
        sort: String? = null,
        pinned: Boolean = false,
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch {
        val draft = savedSearchEntry(
            id = "",
            name = name.trimEntry().takeEntry(MAX_NAME),
            query = query.trimEntry().takeEntry(MAX_QUERY),
            filter = normalizeFilterSavedSearchesEntry(filter),
            favoritesOnly = favoritesOnly,
            category = category?.trimEntry()?.takeIfEntry { it.isNotEmptyEntry() },
            sort = sort?.trimEntry()?.takeIfEntry { it.isNotEmptyEntry() },
            pinned = pinned
        )
        if (!draft.isMeaningful) {
            throw illegalArgumentEntry(
                "现在没有任何搜索条件，没什么可保存的。" +
                    "先输入关键词或选几个筛选再保存。"
            )
        }
        val searches = loadRawSavedSearchesEntry(context)
        val existing = searches.firstEntry { sameConditionSavedSearchesEntry(it, draft) }
        if (existing != null) {
            val updated = existing.copy(
                name = draft.name.ifBlankDirect { existing.name },
                pinned = existing.pinned || pinned,
                updatedAtMillis = nowMillis
            )
            // Perf (v6.64.0): map copied the searches;
            // build directly with the update swapped in.
            val next = arrayListEntry<SavedSearch>(searches.sizeEntry())
            for (search in searches) {
                next.addEntry(
                    if (search.id == existing.id) updated else search
                )
            }
            persistSavedSearchesEntry(context, next)
            return updated
        }
        if (searches.sizeEntry() >= MAX_SAVED) {
            throw illegalArgumentEntry(
                "保存的搜索太多了，最多 $MAX_SAVED 个，先删掉不用的吧。"
            )
        }
        val created = draft.copy(
            id = "s${randomUuidEntry().toStringEntry().replaceEntry("-", "")}",
            name = draft.name.ifBlankDirect { draft.summary() }.takeEntry(MAX_NAME),
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis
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
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch? {
        val searches = loadRawSavedSearchesEntry(context)
        val current = searches.firstEntry { it.id == id } ?: return null
        val updated = current.copy(
            name = name?.trimEntry()?.takeEntry(MAX_NAME)
                ?.takeIfEntry { it.isNotEmptyEntry() } ?: current.name,
            query = query?.trimEntry()?.takeEntry(MAX_QUERY) ?: current.query,
            filter = filter?.letEntry { normalizeFilterSavedSearchesEntry(it) } ?: current.filter,
            favoritesOnly = favoritesOnly ?: current.favoritesOnly,
            category = when {
                clearCategory -> null
                category != null -> category.trimEntry()
                    .takeIfEntry { it.isNotEmptyEntry() }
                else -> current.category
            },
            sort = when {
                clearSort -> null
                sort != null -> sort.trimEntry().takeIfEntry { it.isNotEmptyEntry() }
                else -> current.sort
            },
            pinned = pinned ?: current.pinned,
            updatedAtMillis = nowMillis
        )
        if (!updated.isMeaningful) {
            throw illegalArgumentEntry(
                "改完就没有任何搜索条件了，这样没法保存。"
            )
        }
        // Perf (v6.64.0): map copied the searches;
        // build directly with the update swapped in.
        val next = arrayListEntry<SavedSearch>(searches.sizeEntry())
        for (search in searches) {
            next.addEntry(if (search.id == id) updated else search)
        }
        persistSavedSearchesEntry(context, next)
        return updated
    }

    fun rename(context: Context, id: String, name: String): SavedSearch? {
        if (name.isBlankEntry()) {
            throw illegalArgumentEntry("名字不能为空。")
        }
        return updateSavedSearchesEntry(context, id, name)
    }

    inline fun setPinned(
        context: Context,
        id: String,
        pinned: Boolean,
    ): SavedSearch? = updateSavedSearchesEntry(context, id, pinned = pinned)

    /** Flip pinned; returns the new pinned state, null when gone. */
    internal inline fun togglePin(context: Context, id: String): Boolean? {
        val current = get(context, id) ?: return null
        return setPinned(context, id, !current.pinned)?.pinned
    }

    /**
     * Record an actual use (UI applied this condition): bumps
     * useCount and lastUsedAt, which is what floats common
     * filters up under the pinned ones.
     */
    internal fun markUsed(
        context: Context,
        id: String,
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch? {
        val searches = loadRawSavedSearchesEntry(context)
        val current = searches.firstEntry { it.id == id } ?: return null
        val updated = current.copy(
            useCount = current.useCount + 1,
            lastUsedAtMillis = nowMillis
        )
        // Perf (v6.64.0): map copied the searches;
        // build directly with the update swapped in.
        val next = arrayListEntry<SavedSearch>(searches.sizeEntry())
        for (search in searches) {
            next.addEntry(if (search.id == id) updated else search)
        }
        persistSavedSearchesEntry(context, next)
        return updated
    }

    internal fun delete(context: Context, id: String): Boolean {
        val searches = loadRawSavedSearchesEntry(context)
        // Perf (v6.64.0): filter copied the searches;
        // collect directly. Same remainder.
        val next = arrayListEntry<SavedSearch>(searches.sizeEntry())
        for (search in searches) {
            if (search.id != id) next.addEntry(search)
        }
        if (next.sizeEntry() == searches.sizeEntry()) return false
        persistSavedSearchesEntry(context, next)
        return true
    }

    fun clear(context: Context) {
        prefsSavedSearchesEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    /** Replace all saved searches (backup restore). */
    internal fun replaceAll(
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
    internal fun mergeImported(
        context: Context,
        imported: List<SavedSearch>,
    ): Int {
        val incoming = normalizeImportedSavedSearchesEntry(imported)
        if (incoming.isEmptyEntry()) return 0
        val searches = arrayListEntry(loadRawSavedSearchesEntry(context))
        var added = 0
        for (search in incoming) {
            val index = searches.indexOfFirstEntry {
                sameConditionSavedSearchesEntry(it, search)
            }
            if (index >= 0) {
                val current = searches[index]
                searches[index] = current.copy(
                    pinned = current.pinned || search.pinned,
                    useCount = current.useCount + search.useCount,
                    lastUsedAtMillis = maxEntry(
                        current.lastUsedAtMillis,
                        search.lastUsedAtMillis,
                    )
                )
            } else if (searches.sizeEntry() < MAX_SAVED) {
                // Perf (v6.66.0): any{} lambda pass;
                // scan directly to the hit.
                var idTaken = false
                for (existing in searches) {
                    if (existing.id == search.id) {
                        idTaken = true
                        break
                    }
                }
                searches.addEntry(
                    if (idTaken) {
                        search.copy(
                            id = "s${randomUuidEntry().toStringEntry()}"
                                .replaceEntry("-", "")
                        )
                    } else {
                        search
                    }
                )
                added++
            }
        }
        persistSavedSearchesEntry(context, searches)
        return added
    }

    private inline fun normalizeImported(
        searches: List<SavedSearch>,
    ): List<SavedSearch> {
        val result = arrayListEntry<SavedSearch>(searches.sizeEntry())
        for (search in searches) {
            val clean = search.copy(
                id = search.id.trimEntry().ifBlankDirect {
                    "s${randomUuidEntry().toStringEntry().replaceEntry("-", "")}"
                },
                name = search.name.trimEntry().takeEntry(MAX_NAME),
                query = search.query.trimEntry().takeEntry(MAX_QUERY),
                filter = normalizeFilterSavedSearchesEntry(search.filter),
                category = search.category?.trimEntry()
                    ?.takeIfEntry { it.isNotEmptyEntry() },
                sort = search.sort?.trimEntry()?.takeIfEntry { it.isNotEmptyEntry() },
                useCount = search.useCount.coerceAtLeastEntry(0)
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
            result.addEntry(
                clean.copy(
                    name = clean.name.ifBlankDirect { clean.summary() }
                        .takeEntry(MAX_NAME),
                )
            )
            if (result.sizeEntry() >= MAX_SAVED) break
        }
        return result
    }

    /** Saved searches as a JSON array, for backup export. */
    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { searchToJsonSavedSearchesEntry(it) }
        return arr
    }

    /** Parse a saved-searches JSON array (backup import). */
    internal fun parseJsonArray(arr: JSONArray?): List<SavedSearch> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.64.0): range + mapNotNull copied
        // the searches; collect directly.
        val out = arrayListEntry<SavedSearch>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            if (out.sizeEntry() >= MAX_SAVED) break
            arr.optJSONObjectEntry(i)?.letEntry { searchFromJson(it) }?.letEntry { out.addEntry(it) }
        }
        return out
    }

private fun stringSetSavedSearchesEntry(arr: JSONArray?): Set<String> =
stringSet(arr)

private fun searchToJsonSavedSearchesEntry(search: SavedSearch): JSONObject =
searchToJson(search)

private fun sameConditionSavedSearchesEntry(a: SavedSearch, b: SavedSearch): Boolean =
sameCondition(a, b)

private fun prefsSavedSearchesEntry(context: Context) =
prefs(context)

private fun persistSavedSearchesEntry(context: Context, searches: List<SavedSearch>) =
persist(context = context, searches = searches)

private fun normalizeImportedSavedSearchesEntry(
        searches: List<SavedSearch>,
    ): List<SavedSearch> =
normalizeImported(searches = searches)

private fun normalizeFilterSavedSearchesEntry(
        filter: CatalogSearchFilter,
    ): CatalogSearchFilter =
normalizeFilter(filter)

private fun loadRawSavedSearchesEntry(context: Context): List<SavedSearch> =
loadRaw(context)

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
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch? =
update(context, id, name, query, filter, favoritesOnly, category, clearCategory, sort, clearSort, pinned, nowMillis)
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
    val hasRating get() = rating in 1..5
    val hasNote get() = note.isNotBlankEntry()
    val isEmpty get() = !hasRating && !hasNote
}

/** Outcome of merging imported personal notes; see the store. */
@Immutable
data class PersonalNoteImportResult(
    val added: Int,
    val updated: Int
)

/** Plain words for a personal rating; 0 reads as unrated, not bad. */
internal inline fun personalRatingLabel(rating: Int): String = when (rating) {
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
internal object PersonalNotesStore {
    private const val PREFS = "tuxunopen-personal-notes"
    private const val KEY = "notes"
    // ratings-cap-10000 (v10.510.0): was
    // 2000 entries, stated nowhere, so
    // rating a 2001st app failed with a
    // numberless error and backup import
    // silently skipped the rest. One
    // entry per app; MAX_NOTE (chars per
    // note) is a different cap, unchanged.
    private const val MAX_ENTRIES = 10_000
    private const val MAX_NOTE = 2000

    /** Show this wherever the stars/note box appear. It is true. */
    const val LOCAL_ONLY_NOTICE =
        "评分和笔记只存在这台手机上，不会上传，也不会发给作者。"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun checkAppId(appId: String): String {
        val clean = appId.trimEntry()
        requireEntry(clean.lengthEntry() in 1..128 && isValidIdEntry(clean)) {
            "这个应用的编号不对，没法存评分。"
        }
        return clean
    }

    private inline fun cleanRating(rating: Int): Int {
        requireEntry(rating in 0..5) { "评分只能是 0 到 5 星。" }
        return rating
    }

    private inline fun cleanNote(note: String): String = note.trimDirect().takeDirect(MAX_NOTE)

    private inline fun noteToJson(entry: PersonalAppNote): JSONObject =
        jsonObjectEntry()
            .putEntry("appId", entry.appId)
            .putEntry("rating", entry.rating)
            .putEntry("note", entry.note)
            .putEntry("createdAtMillis", entry.createdAtMillis)
            .putEntry("updatedAtMillis", entry.updatedAtMillis)

    private inline fun noteFromJson(obj: JSONObject): PersonalAppNote? {
        val appId = obj.optStringEntry("appId").trimEntry()
        if (appId.lengthEntry() !in 1..128 || !isValidIdEntry(appId)) {
            return null
        }
        val entry = personalAppNoteEntry(
            appId,
            rating = obj.optIntEntry("rating").coerceInEntry(0, 5),
            note = cleanNotePersonalNotesStoreEntry(obj.optStringEntry("note")),
            createdAtMillis = obj.optLongEntry("createdAtMillis")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            updatedAtMillis = obj.optLongEntry("updatedAtMillis")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L)
        )
        return if (entry.isEmpty) null else entry
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same notes, same
    // order; callers only read or copy first.
    private class NotesCache(
        val raw: String,
        val day: Long,
        val entries: List<PersonalAppNote>
    )

    @Volatile
    private var notesCache: NotesCache? = null

    private fun loadRaw(context: Context): List<PersonalAppNote> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = notesCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            val seen = hashSetEntry<String>()
            // Perf (v6.61.0): mapNotNull + filter built
            // two lists; collect with the dedupe inline.
            val list = arrayListEntry<PersonalAppNote>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 20_000)) {
                if (list.sizeEntry() >= MAX_ENTRIES) break
                val note = arr.optJSONObjectEntry(i)
                    ?.letEntry { noteFromJson(it) }
                if (note != null && seen.addEntry(note.appId)) {
                    list.addEntry(note)
                }
            }
            list
        } catch (_: Exception) {
            emptyListEntry()
        }
        notesCache = NotesCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, entries: List<PersonalAppNote>) {
        val arr = jsonArrayEntry()
        for (entry in entries.takeEntry(MAX_ENTRIES)) {
            if (!entry.isEmpty) arr.putEntry(noteToJsonPersonalNotesStoreEntry(entry))
        }
        prefsPersonalNotesStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    private fun sorted(
        entries: List<PersonalAppNote>,
    ): List<PersonalAppNote> {
        // Perf (v6.61.0): one copy, sorted in place.
        val list = arrayListEntry(entries)
        list.sortWithEntry(
            personalNoteComparator
        )
        return list
    }

    /** Every stored entry, most recently edited first. */
    fun list(context: Context): List<PersonalAppNote> =
        sorted(loadRawPersonalNotesStoreEntry(context))

    /** The entry for [appId], or null when never rated/noted. */
    fun get(context: Context, appId: String): PersonalAppNote? =
        loadRawPersonalNotesStoreEntry(context).firstEntry { it.appId == appId.trimEntry() }

    fun count(context: Context): Int = loadRawPersonalNotesStoreEntry(context).sizeEntry()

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
    internal fun save(
        context: Context,
        appId: String,
        rating: Int,
        note: String,
        nowMillis: Long = nowMillisEntry(),
    ): PersonalAppNote? {
        val cleanId = checkAppId(appId)
        val entries = arrayListEntry(loadRawPersonalNotesStoreEntry(context))
        val index = entries.indexOfFirstEntry { it.appId == cleanId }
        val current = entries.getOrNullEntry(index)
        val next = personalAppNoteEntry(
            appId = cleanId,
            rating = cleanRating(rating),
            note = cleanNotePersonalNotesStoreEntry(note),
            createdAtMillis = current?.createdAtMillis
                ?.takeIfEntry { it > 0 } ?: nowMillis,
            updatedAtMillis = nowMillis
        )
        if (next.isEmpty) {
            if (index >= 0) {
                entries.removeAtEntry(index)
                persistPersonalNotesStoreEntry(context, entries)
            }
            return null
        }
        if (index >= 0) {
            entries[index] = next
        } else {
            requireEntry(entries.sizeEntry() < MAX_ENTRIES) {
                "本机评分和笔记最多存 $MAX_ENTRIES 条，" +
                    "已经满了，这次没有存上；" +
                    "先删掉一些旧的再存新的，" +
                    "改已有的一条不受影响。"
            }
            entries.addEntry(next)
        }
        persistPersonalNotesStoreEntry(context, entries)
        return next
    }

    /** Delete one entry outright; true when something was removed. */
    fun remove(context: Context, appId: String): Boolean {
        val cleanId = appId.trimEntry()
        val entries = loadRawPersonalNotesStoreEntry(context)
        // Perf (v6.64.0): filter copied the entries;
        // collect directly. Same remainder.
        val next = arrayListEntry<PersonalAppNote>(entries.sizeEntry())
        for (entry in entries) {
            if (entry.appId != cleanId) next.addEntry(entry)
        }
        if (next.sizeEntry() == entries.sizeEntry()) return false
        persistPersonalNotesStoreEntry(context, next)
        return true
    }

    fun clear(context: Context) {
        prefsPersonalNotesStoreEntry(context).editEntry().clearEntry().applyEntry()
    }

    /** Drop entries for apps the catalog no longer knows. */
    internal fun prune(context: Context, validIds: Set<String>): Int {
        val entries = loadRawPersonalNotesStoreEntry(context)
        // Perf (v6.64.0): filter copied the entries;
        // collect directly. Same remainder.
        val next = arrayListEntry<PersonalAppNote>(entries.sizeEntry())
        for (entry in entries) {
            if (entry.appId in validIds) next.addEntry(entry)
        }
        val dropped = entries.sizeEntry() - next.sizeEntry()
        if (dropped > 0) persistPersonalNotesStoreEntry(context, next)
        return dropped
    }

    /** Replace everything (backup restore / tests). */
    internal fun replaceAll(context: Context, entries: List<PersonalAppNote>) {
        val seen = hashSetEntry<String>(entries.sizeEntry() * 2)
        // Perf (v6.64.0): mapNotNull copied the kept
        // entries; collect directly. Same entries.
        val next = arrayListEntry<PersonalAppNote>(entries.sizeEntry())
        for (entry in entries) {
            val clean = entry.copy(
                appId = entry.appId.trimEntry(),
                rating = entry.rating.coerceInEntry(0, 5),
                note = cleanNotePersonalNotesStoreEntry(entry.note)
            )
            if (!clean.isEmpty &&
                clean.appId.lengthEntry() in 1..128 &&
                isValidIdEntry(clean.appId) &&
                seen.addEntry(clean.appId)
            ) {
                next.addEntry(clean)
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
    internal fun mergeImported(
        context: Context,
        imported: List<PersonalAppNote>,
        validIds: Set<String>? = null,
    ): PersonalNoteImportResult {
        val entries = arrayListEntry(loadRawPersonalNotesStoreEntry(context))
        var added = 0
        var updated = 0
        val seen = hashSetEntry<String>(imported.sizeEntry() * 2)
        for (raw in imported) {
            val incoming = raw.copy(
                appId = raw.appId.trimEntry(),
                rating = raw.rating.coerceInEntry(0, 5),
                note = cleanNotePersonalNotesStoreEntry(raw.note)
            )
            if (incoming.isEmpty ||
                incoming.appId.lengthEntry() !in 1..128 ||
                !isValidIdEntry(incoming.appId) ||
                (validIds != null && incoming.appId !in validIds) ||
                !seen.addEntry(incoming.appId)
            ) {
                continue
            }
            val index = entries.indexOfFirstEntry { it.appId == incoming.appId }
            if (index < 0) {
                if (entries.sizeEntry() < MAX_ENTRIES) {
                    entries.addEntry(incoming)
                    added++
                }
            } else if (incoming.updatedAtMillis >
                entries[index].updatedAtMillis
            ) {
                entries[index] = incoming.copy(
                    createdAtMillis = minEntry(
                        entries[index].createdAtMillis
                            .takeIfEntry { it > 0 } ?: incoming.createdAtMillis,
                        incoming.createdAtMillis
                            .takeIfEntry { it > 0 } ?: entries[index].createdAtMillis,
                    )
                )
                updated++
            }
        }
        if (added > 0 || updated > 0) persistPersonalNotesStoreEntry(context, entries)
        return PersonalNoteImportResult(added, updated)
    }

    /** Entries as a JSON array, for backup export. */
    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { noteToJsonPersonalNotesStoreEntry(it) }
        return arr
    }

    /** Parse a personal-notes JSON array (backup import). */
    internal fun parseJsonArray(arr: JSONArray?): List<PersonalAppNote> {
        if (arr == null) return emptyListEntry()
        val seen = hashSetEntry<String>()
        // Perf (v6.64.0): range + mapNotNull + filter
        // copied the notes twice; one pass parses and
        // dedupes. Same notes, same order.
        val out = arrayListEntry<PersonalAppNote>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 20_000)) {
            if (out.sizeEntry() >= MAX_ENTRIES) break
            val note = arr.optJSONObjectEntry(i)
                ?.letEntry { noteFromJson(it) } ?: continue
            if (seen.addEntry(note.appId)) out.addEntry(note)
        }
        return out
    }

private fun prefsPersonalNotesStoreEntry(context: Context) =
prefs(context)

private fun persistPersonalNotesStoreEntry(context: Context, entries: List<PersonalAppNote>) =
persist(context = context, entries = entries)

private fun noteToJsonPersonalNotesStoreEntry(entry: PersonalAppNote): JSONObject =
noteToJson(entry)

private fun loadRawPersonalNotesStoreEntry(context: Context): List<PersonalAppNote> =
loadRaw(context)

private fun cleanNotePersonalNotesStoreEntry(note: String): String =
cleanNote(note)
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
            val wanted = id?.trimEntry()?.lowercaseEntry()
            return entries.firstEntry {
                it.id == wanted
            }
        }

        /**
         * The factory home order: the default sections first
         * — 精选大卡、新收录、最近更新、大家都在用、分类宫格
         * (新收录 joined the defaults in v10.253.0 so catalog
         * growth is visible on the home page) — then
         * everything else, hidden by default.
         */
        val defaultOrder: List<HomeSection>
            get() {
                // Perf (v6.64.0): concat + filter copied
                // the order; build directly. Same order.
                val out = arrayListEntry<HomeSection>(entries.sizeEntry())
                out.addEntry(FEATURED_CARDS)
                out.addEntry(NEWLY_ADDED)
                out.addEntry(RECENTLY_UPDATED)
                out.addEntry(POPULAR)
                out.addEntry(CATEGORY_GRID)
                for (section in entries) {
                    if (section !in defaultVisible) {
                        out.addEntry(section)
                    }
                }
                return out
            }

        /**
         * Sections shown by default: these five (新收录 added
         * in v10.253.0); every other section starts hidden and
         * can be turned back on in 排首页区块.
         */
        val defaultVisible: Set<HomeSection> = setOfEntry(
            FEATURED_CARDS, NEWLY_ADDED, RECENTLY_UPDATED,
            POPULAR, CATEGORY_GRID
        )

fun fromIdHomeSectionEntry(id: String?): HomeSection? =
fromId(id)
}
}

/** Where one home section sits and whether it shows. */
@Immutable
data class HomeSectionSetting(
    val section: HomeSection,
    val visible: Boolean = true,
    val sortOrder: Int = 0
)

/**
 * Normalize stored home-section settings into a complete layout:
 * stored order wins (first mention of a section counts, unknown
 * sections never reach here), sections the stored list does not
 * mention — new ones from an app update, or a partial backup —
 * are appended visible in default order, and sort orders are
 * rewritten 0..n-1. Pure, so the UI and tests share one rule.
 */
private inline fun normalizeHomeSections(
    stored: List<HomeSectionSetting>,
): List<HomeSectionSetting> {
    val seen = hashSetEntry<HomeSection>(stored.sizeEntry() * 2)
    val result = arrayListEntry<HomeSectionSetting>(stored.sizeEntry())
    for (setting in stored) {
        if (seen.addEntry(setting.section)) result.addEntry(setting)
    }
    for (section in HomeSection.defaultOrder) {
        if (seen.addEntry(section)) {
            result.addEntry(
                homeSectionSettingEntry(
                    section,
                    visible = section in
                        HomeSection.defaultVisible,
                )
            )
        }
    }
    // Perf (v6.64.0): mapIndexed copied the layout;
    // stamp the sort orders in place. Same layout.
    for (index in result.indicesEntry()) {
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
internal object HomeSectionsStore {
    private const val PREFS = "tuxunopen-home-sections"
    private const val KEY = "sections"
    private const val KEY_SLIM_V34 = "slim-v34-migrated"
    private const val KEY_NEWLY_V10253 = "newly-v10253-migrated"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun settingToJson(setting: HomeSectionSetting): JSONObject =
        jsonObjectEntry()
            .putEntry("id", setting.section.id)
            .putEntry("visible", setting.visible)

    // Perf (v10.19.0): raw parse cache (this parse
    // never looks at the clock, so no day key).
    // Same stored layout; normalize copies before
    // stamping sort orders.
    private class SectionsCache(
        val raw: String,
        val entries: List<HomeSectionSetting>
    )

    @Volatile
    private var sectionsCache: SectionsCache? = null

    private fun loadStored(context: Context): List<HomeSectionSetting> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val cached = sectionsCache
        if (cached != null && cached.raw == raw) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            // Perf (v6.64.0): range + mapNotNull copied
            // the settings; collect directly.
            val out = arrayListEntry<HomeSectionSetting>()
            val seen = hashSetEntry<HomeSection>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
                // Cap+dedupe (v9.7.0): one entry per section,
                // first wins (normalizeHomeSections order).
                if (out.sizeEntry() >= HomeSection.entries.sizeEntry()) break
                val obj = arr.optJSONObjectEntry(i) ?: continue
                val section =
                    HomeSection.fromIdHomeSectionEntry(obj.optStringEntry("id"))
                        ?: continue
                if (!seen.addEntry(section)) continue
                out.addEntry(homeSectionSettingEntry(
                    section,
                    visible = obj.optBooleanEntry("visible", true),
                ))
            }
            out
        } catch (_: Exception) {
            emptyListEntry()
        }
        sectionsCache = SectionsCache(raw, parsed)
        return parsed
    }

    private inline fun persist(
        context: Context,
        settings: List<HomeSectionSetting>,
    ) {
        val arr = jsonArrayOfEntry(normalizeHomeSectionsEntry(settings)) { settingToJsonHomeSectionsStoreEntry(it) }
        prefsHomeSectionsStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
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
        if (!p.getBooleanEntry(KEY_SLIM_V34, false)) {
            val stored = loadStoredHomeSectionsStoreEntry(context)
            // Perf (v6.64.0): associateBy + map +
            // mapIndexed copied the layout three
            // times; index and build directly, sort
            // orders stamped as rows are added.
            val bySection = hashMapEntry<HomeSection, HomeSectionSetting>((HomeSection.defaultOrder.sizeEntry() * 2).coerceAtMostEntry(512))
            for (setting in normalizeHomeSectionsEntry(stored)) {
                bySection[setting.section] = setting
            }
            val migrated = arrayListEntry<HomeSectionSetting>(HomeSection.defaultOrder.sizeEntry())
            for (section in HomeSection.defaultOrder) {
                migrated.addEntry(
                    (bySection[section]
                        ?: HomeSectionSetting(section)).copy(
                        visible = section in
                            HomeSection.defaultVisible,
                        sortOrder = migrated.sizeEntry(),
                    )
                )
            }
            persistHomeSectionsStoreEntry(context, migrated)
            p.editEntry().putBooleanEntry(KEY_SLIM_V34, true).applyEntry()
            p.editEntry().putBooleanEntry(KEY_NEWLY_V10253, true).applyEntry()
            return migrated
        }
        val current = normalizeHomeSectionsEntry(loadStoredHomeSectionsStoreEntry(context))
        if (p.getBooleanEntry(KEY_NEWLY_V10253, false)) {
            return current
        }
        // One-time v10.253.0 migration: 新收录 joins the
        // default home, so a stored layout gets it switched
        // on and moved right after 精选大卡. Runs once;
        // hiding or moving it afterwards is the user's call
        // and is never overridden again.
        val rest = arrayListEntry<HomeSectionSetting>(current.sizeEntry())
        var newly: HomeSectionSetting? = null
        for (setting in current) {
            if (setting.section == HomeSection.NEWLY_ADDED) {
                newly = setting.copy(visible = true)
            } else {
                rest.addEntry(setting)
            }
        }
        val migrated = arrayListEntry<HomeSectionSetting>(current.sizeEntry())
        val newlySetting = newly
        var inserted = false
        for (setting in rest) {
            migrated.addEntry(setting)
            if (!inserted &&
                setting.section == HomeSection.FEATURED_CARDS &&
                newlySetting != null
            ) {
                migrated.addEntry(newlySetting)
                inserted = true
            }
        }
        if (!inserted && newlySetting != null) {
            migrated.addEntry(newlySetting)
        }
        for (index in migrated.indicesEntry()) {
            migrated[index] =
                migrated[index].copy(sortOrder = index)
        }
        persistHomeSectionsStoreEntry(context, migrated)
        p.editEntry().putBooleanEntry(KEY_NEWLY_V10253, true).applyEntry()
        return migrated
    }

    internal inline fun visibleCount(context: Context): Int {
        // Perf (v6.64.0): count{} lambda pass; count
        // in place. Same number.
        var visible = 0
        for (setting in loadHomeSectionsStoreEntry(context)) {
            if (setting.visible) visible++
        }
        return visible
    }

    internal fun save(context: Context, settings: List<HomeSectionSetting>) {
        persistHomeSectionsStoreEntry(context, settings)
    }

    /** Show/hide one section; order is untouched. */
    internal fun setVisible(
        context: Context,
        section: HomeSection,
        visible: Boolean,
    ): List<HomeSectionSetting> {
        // Perf (v6.64.0): map copied the layout;
        // build directly with the toggle swapped in.
        val next = arrayListEntry<HomeSectionSetting>()
        for (setting in loadHomeSectionsStoreEntry(context)) {
            next.addEntry(
                if (setting.section == section) {
                    setting.copy(visible = visible)
                } else {
                    setting
                }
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
        val current = arrayListEntry(loadHomeSectionsStoreEntry(context))
        val from = current.indexOfFirstEntry { it.section == section }
        if (from < 0 || delta == 0) return current
        val to = (from + delta).coerceInEntry(0, current.lastIndexEntry())
        if (to == from) return current
        val moved = current.removeAtEntry(from)
        current.addEntry(to, moved)
        persistHomeSectionsStoreEntry(context, current)
        return loadHomeSectionsStoreEntry(context)
    }

    /**
     * Apply a full order (drag-and-drop result). Sections missing
     * from [orderedIds] keep their visibility and follow in their
     * previous relative order; unknown ids are ignored.
     */
    internal fun reorder(
        context: Context,
        orderedIds: List<String>,
    ): List<HomeSectionSetting> {
        val current = loadHomeSectionsStoreEntry(context)
        // Perf (v6.64.0): associateBy lambda pass;
        // fill the index directly. Same index.
        val bySection = hashMapEntry<HomeSection, HomeSectionSetting>((current.sizeEntry() * 2).coerceAtMostEntry(512))
        for (setting in current) bySection[setting.section] = setting
        val seen = hashSetEntry<HomeSection>(orderedIds.sizeEntry() * 2)
        val next = arrayListEntry<HomeSectionSetting>(orderedIds.sizeEntry())
        for (id in orderedIds) {
            val section = HomeSection.fromIdHomeSectionEntry(id) ?: continue
            if (seen.addEntry(section)) {
                bySection[section]?.letEntry { next.addEntry(it) }
            }
        }
        for (setting in current) {
            if (seen.addEntry(setting.section)) next.addEntry(setting)
        }
        persistHomeSectionsStoreEntry(context, next)
        return loadHomeSectionsStoreEntry(context)
    }

    /** Back to the factory home (default sections). */
    internal fun reset(context: Context) {
        prefsHomeSectionsStoreEntry(context).editEntry().clearEntry()
            .putBooleanEntry(KEY_SLIM_V34, true).applyEntry()
    }

    /** Layout as a JSON array, for backup export. */
    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(loadHomeSectionsStoreEntry(context)) { settingToJsonHomeSectionsStoreEntry(it) }
        return arr
    }

    /** Parse a home-sections JSON array (backup import). */
    internal fun parseJsonArray(arr: JSONArray?): List<HomeSectionSetting> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.64.0): range + mapNotNull copied
        // the settings; collect directly.
        val out = arrayListEntry<HomeSectionSetting>()
        val seen = hashSetEntry<HomeSection>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            if (out.sizeEntry() >= HomeSection.entries.sizeEntry()) break
            val obj = arr.optJSONObjectEntry(i) ?: continue
            val section = HomeSection.fromIdHomeSectionEntry(obj.optStringEntry("id"))
                ?: continue
            if (!seen.addEntry(section)) continue
            out.addEntry(homeSectionSettingEntry(
                section,
                visible = obj.optBooleanEntry("visible", true),
            ))
        }
        return out
    }

    /**
     * Replace the layout with an imported one. An empty/unreadable
     * import changes nothing and returns false, so a backup from
     * before this feature cannot wipe a customized home page.
     */
    internal fun replaceAll(
        context: Context,
        imported: List<HomeSectionSetting>,
    ): Boolean {
        if (imported.isEmptyEntry()) return false
        persistHomeSectionsStoreEntry(context, imported)
        return true
    }

private fun settingToJsonHomeSectionsStoreEntry(setting: HomeSectionSetting): JSONObject =
settingToJson(setting)

private fun prefsHomeSectionsStoreEntry(context: Context) =
prefs(context)

private fun persistHomeSectionsStoreEntry(
        context: Context,
        settings: List<HomeSectionSetting>,
    ) =
persist(context = context, settings = settings)

private fun loadStoredHomeSectionsStoreEntry(context: Context): List<HomeSectionSetting> =
loadStored(context)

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
        internal fun fromId(id: String?): InboxKind? {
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
    val dedupeKey: String = ""
)

/** Inbox badge/header numbers; [byKind] counts every kind. */
@Immutable
data class InboxSummary(
    val total: Int,
    val unread: Int,
    val unreadByKind: Map<InboxKind, Int>,
    val latest: InboxEntry?,
) {
    val isEmpty get() = total == 0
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
internal object NotificationInboxStore {
    private const val PREFS = "tuxunopen-inbox"
    private const val KEY = "entries"
    // inbox-cap-500 (v10.505.0): was 100,
    // evicting oldest unread silently
    // with no cap stated anywhere.
    private const val MAX_ENTRIES = 500
    private const val MAX_TITLE = 120
    private const val MAX_BODY = 500

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun entryToJson(entry: InboxEntry): JSONObject =
        jsonObjectEntry()
            .putEntry("id", entry.id)
            .putEntry("kind", entry.kind.id)
            .putEntry("title", entry.title)
            .putEntry("body", entry.body)
            .putEntry("appId", entry.appId ?: SharedJsonNull)
            .putEntry("timeMillis", entry.timeMillis)
            .putEntry("read", entry.read)
            .putEntry("dedupeKey", entry.dedupeKey)

    private inline fun entryFromJson(obj: JSONObject): InboxEntry? {
        val kind = InboxKind.fromId(obj.optStringEntry("kind"))
            ?: return null
        val title = obj.optStringEntry("title").trimEntry()
        if (title.isBlankEntry()) return null
        val appId = obj.optStringEntry("appId").trimEntry()
            .takeIfEntry { it.lengthEntry() in 1..128 && isValidIdEntry(it) }
        return inboxEntryEntry(
            id = obj.optStringEntry("id").trimEntry()
                .ifBlankDirect { randomUuidEntry().toStringEntry() },
            kind = kind,
            title = title.takeEntry(MAX_TITLE),
            body = obj.optStringEntry("body").trimEntry().takeEntry(MAX_BODY),
            appId = appId,
            timeMillis = obj.optLongEntry("timeMillis").coerceAtLeastEntry(0L),
            read = obj.optBooleanEntry("read"),
            dedupeKey = obj.optStringEntry("dedupeKey").trimEntry().takeEntry(200)
        )
    }

    // Perf (v10.19.0): raw+day parse cache, same
    // shape as FavoriteGroups. Same inbox, same
    // order; callers only read or copy first.
    private class InboxCache(
        val raw: String,
        val day: Long,
        val entries: List<InboxEntry>
    )

    @Volatile
    private var inboxCache: InboxCache? = null

    private fun loadRaw(context: Context): List<InboxEntry> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = inboxCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val parsed = try {
            val arr = jsonArrayEntry(raw)
            // Perf (v6.61.0): collect once, sort in
            // place (stable), trim. Same inbox.
            val list = arrayListEntry<InboxEntry>()
// Fail-safe (v10.43.0): scan cap; invalid
            // entries no longer make a corrupt giant
            // array scan to the end. Normal lists
            // are far under the cap, unchanged.
            for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
                // Cap (v9.7.0): stored inbox is newest-first
                // and trims to MAX_ENTRIES; scanning 1000 is
                // generous and bounds the sort below.
                if (list.sizeEntry() >= 1000) break
                val entry = arr.optJSONObjectEntry(i)
                    ?.letEntry { entryFromJson(it) }
                if (entry != null) list.addEntry(entry)
            }
            list.sortByLongDescendingEntry { it.timeMillis }
            if (list.sizeEntry() > MAX_ENTRIES) {
                list.clearRangeEntry(MAX_ENTRIES, list.sizeEntry())
            }
            list
        } catch (_: Exception) {
            // Corrupt storage must not crash the inbox page;
            // the next save rewrites it cleanly.
            emptyListEntry()
        }
        inboxCache = InboxCache(raw, day, parsed)
        return parsed
    }

    private fun persist(context: Context, entries: List<InboxEntry>) {
        // Perf (v6.61.0): one copy, sorted in place,
        // trimmed; the caller's list is untouched.
        val capped = arrayListEntry(entries)
        capped.sortByLongDescendingEntry { it.timeMillis }
        if (capped.sizeEntry() > MAX_ENTRIES) {
            capped.clearRangeEntry(MAX_ENTRIES, capped.sizeEntry())
        }
        if (capped.isEmptyEntry()) {
            prefsNotificationInboxStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
            return
        }
        val arr = jsonArrayOfEntry(capped) { entryToJsonNotificationInboxStoreEntry(it) }
        prefsNotificationInboxStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    /** Entries newest first, optionally one kind / unread only. */
    fun list(
        context: Context,
        kind: InboxKind? = null,
        unreadOnly: Boolean = false,
        // inbox-cap-500 (v10.505.0): default
        // limit follows the stored cap,
        // else the page truncates at 100.
        limit: Int = 500,
    ): List<InboxEntry> {
        if (limit <= 0) return emptyListEntry()
        // Perf (v6.61.0): two filters + take built
        // three lists; one pass, stop at the limit.
        val out = arrayListEntry<InboxEntry>()
        for (entry in loadRawNotificationInboxStoreEntry(context)) {
            if (kind != null && entry.kind != kind) continue
            if (unreadOnly && entry.read) continue
            out.addEntry(entry)
            if (out.sizeEntry() >= limit) break
        }
        return out
    }

    fun count(context: Context, kind: InboxKind? = null): Int =
        list(context, kind).sizeEntry()

    fun summary(context: Context): InboxSummary {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.61.0): unread plus one count pass
        // per kind rescanned the inbox; one pass
        // counts everything. Same summary.
        var unread = 0
        val byKind = linkedHashMapEntry<InboxKind, Int>((InboxKind.entries.sizeEntry() * 2).coerceAtMostEntry(512))
        for (kind in InboxKind.entries) byKind[kind] = 0
        for (entry in entries) {
            if (!entry.read) {
                unread++
                byKind[entry.kind] =
                    (byKind[entry.kind] ?: 0) + 1
            }
        }
        return InboxSummary(
            total = entries.sizeEntry(),
            unread = unread,
            unreadByKind = byKind,
            latest = entries.firstDirectOrNull()
        )
    }

    fun get(context: Context, id: String): InboxEntry? =
        loadRawNotificationInboxStoreEntry(context).firstEntry { it.id == id }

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
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? {
        val cleanTitle = title.trimEntry().takeEntry(MAX_TITLE)
        if (cleanTitle.isBlankEntry()) return null
        val cleanBody = body.trimEntry().takeEntry(MAX_BODY)
        val cleanAppId = appId?.trimEntry()
            ?.takeIfEntry { it.lengthEntry() in 1..128 && isValidIdEntry(it) }
        val key = dedupeKey.trimEntry().takeEntry(200)
        val entries = arrayListEntry(loadRawNotificationInboxStoreEntry(context))
        val existing = if (key.isBlankEntry()) {
            null
        } else {
            entries.firstEntry { it.dedupeKey == key }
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
                read = false
            )
            entries.removeEntry(existing)
            entries.addEntry(0, updated)
            persistNotificationInboxStoreEntry(context, entries)
            return updated
        }
        val entry = inboxEntryEntry(
            id = randomUuidEntry().toStringEntry(),
            kind = kind,
            title = cleanTitle,
            body = cleanBody,
            appId = cleanAppId,
            timeMillis = nowMillis,
            read = false,
            dedupeKey = key
        )
        entries.addEntry(0, entry)
        persistNotificationInboxStoreEntry(context, entries)
        return entry
    }

    /** "X 有新版 v1.2" — deduped per app + catalog version. */
    internal fun addUpdate(
        context: Context,
        app: CatalogApp,
        installedVersion: String? = null,
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? = add(
        context = context,
        kind = SharedInboxKindUpdate,
        title = "${app.name} 有新版 ${app.version}",
        body = if (installedVersion.isNullOrBlankEntry()) {
            "点开可以看这次更新了什么，再决定装不装。"
        } else {
            "你装的是 $installedVersion，目录里是 ${app.version}。"
        },
        appId = app.id,
        dedupeKey = "update:${app.id}:${app.version}",
        nowMillis = nowMillis
    )

    /** Download finished (or failed) for one app. */
    internal fun addDownloadDone(
        context: Context,
        appId: String,
        appName: String,
        version: String,
        ok: Boolean = true,
        note: String = "",
        nowMillis: Long = nowMillisEntry(),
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
        nowMillis = nowMillis
    )

    /** One catalog refresh's change, from its stored history entry. */
    internal fun addCatalogChange(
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
                (entry.generatedAt ?: entry.timeMillis.toStringEntry()) +
                ":${entry.addedIds.joinEntry(",")}" +
                ":${entry.updatedIds.joinEntry(",")}" +
                ":${entry.removedIds.joinEntry(",")}",
            nowMillis = nowMillis
        )
    }

    /** Catalog change from raw counts, when no history entry exists. */
    internal fun addCatalogChange(
        context: Context,
        added: Int,
        updated: Int,
        removed: Int,
        currentCount: Int,
        generatedAt: String? = null,
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? {
        if (added <= 0 && updated <= 0 && removed <= 0) return null
        val parts = arrayListEntry<String>()
        if (added > 0) parts.addEntry("新收录 $added 个")
        if (updated > 0) parts.addEntry("更新 $updated 个")
        if (removed > 0) parts.addEntry("下架 $removed 个")
        return add(
            context = context,
            kind = SharedInboxKindCatalogChange,
            title = "目录有变化：${parts.joinEntry("，")}",
            body = "现在目录里一共 $currentCount 个应用。",
            dedupeKey = "catalog:" +
                (generatedAt ?: nowMillis.toStringEntry()) +
                ":$added:$updated:$removed",
            nowMillis = nowMillis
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
        val next = arrayListEntry<InboxEntry>(entries.sizeEntry())
        var found = false
        for (entry in entries) {
            if (entry.id == id) {
                found = true
                next.addEntry(entry.copy(read = read))
            } else {
                next.addEntry(entry)
            }
        }
        if (!found) return false
        persistNotificationInboxStoreEntry(context, next)
        return true
    }

    internal inline fun markRead(context: Context, id: String): Boolean =
        setRead(context, id, read = true)

    /** Mark everything (or one kind) read; returns how many flipped. */
    internal fun markAllRead(
        context: Context,
        kind: InboxKind? = null,
    ): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): count{} + map walked the
        // inbox twice; one pass counts the flips and
        // builds the next list. Same flips.
        var flipped = 0
        val next = arrayListEntry<InboxEntry>(entries.sizeEntry())
        for (entry in entries) {
            if (kind == null || entry.kind == kind) {
                if (!entry.read) flipped++
                next.addEntry(entry.copy(read = true))
            } else {
                next.addEntry(entry)
            }
        }
        if (flipped == 0) return 0
        persistNotificationInboxStoreEntry(context, next)
        return flipped
    }

    /** Delete one entry; false when it was already gone. */
    internal fun delete(context: Context, id: String): Boolean {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListEntry<InboxEntry>(entries.sizeEntry())
        for (entry in entries) {
            if (entry.id != id) next.addEntry(entry)
        }
        if (next.sizeEntry() == entries.sizeEntry()) return false
        persistNotificationInboxStoreEntry(context, next)
        return true
    }

    /** Delete read entries (keep unread); returns how many went. */
    internal fun clearRead(context: Context): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListEntry<InboxEntry>(entries.sizeEntry())
        for (entry in entries) {
            if (!entry.read) next.addEntry(entry)
        }
        persistNotificationInboxStoreEntry(context, next)
        return entries.sizeEntry() - next.sizeEntry()
    }

    /** Delete everything, or one kind; returns how many went. */
    fun clear(context: Context, kind: InboxKind? = null): Int {
        val entries = loadRawNotificationInboxStoreEntry(context)
        // Perf (v6.64.0): filter copied the inbox;
        // collect directly. Same remainder.
        val next = arrayListEntry<InboxEntry>(entries.sizeEntry())
        if (kind != null) {
            for (entry in entries) {
                if (entry.kind != kind) next.addEntry(entry)
            }
        }
        persistNotificationInboxStoreEntry(context, next)
        return entries.sizeEntry() - next.sizeEntry()
    }

    /** Entries as a JSON array, for backup export. */
    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(loadRawNotificationInboxStoreEntry(context)) { entryToJsonNotificationInboxStoreEntry(it) }
        return arr
    }

    /** Parse an inbox JSON array (backup import). */
    internal fun parseJsonArray(arr: JSONArray?): List<InboxEntry> {
        if (arr == null) return emptyListEntry()
        // Perf (v6.64.0): range + mapNotNull copied
        // the entries; collect directly.
        val out = arrayListEntry<InboxEntry>()
// Fail-safe (v10.43.0): scan cap; invalid
        // entries no longer make a corrupt giant
        // array scan to the end. Normal lists
        // are far under the cap, unchanged.
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            if (out.sizeEntry() >= MAX_ENTRIES) break
            arr.optJSONObjectEntry(i)?.letEntry { entryFromJson(it) }?.letEntry { out.addEntry(it) }
        }
        return out
    }

    /**
     * Merge imported entries: same id or dedupeKey is the same
     * event (read on either side stays read, newest text wins),
     * anything else is added. Returns how many were new, so
     * re-importing the same backup adds 0.
     */
    internal fun mergeImported(
        context: Context,
        imported: List<InboxEntry>,
    ): Int {
        if (imported.isEmptyEntry()) return 0
        val entries = arrayListEntry(loadRawNotificationInboxStoreEntry(context))
        // inbox-cap-500 (v10.505.0): track new
        // ids so the result counts entries
        // actually kept after the cap trim.
        val newIds = arrayListEntry<String>()
        for (incoming in imported) {
            val index = entries.indexOfFirstEntry { local ->
                local.id == incoming.id ||
                    (incoming.dedupeKey.isNotBlankEntry() &&
                        local.dedupeKey == incoming.dedupeKey)
            }
            if (index < 0) {
                entries.addEntry(incoming)
                newIds.addEntry(incoming.id)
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
                    timeMillis = maxEntry(
                        local.timeMillis, incoming.timeMillis,
                    )
                )
            }
        }
        persistNotificationInboxStoreEntry(context, entries)
        if (newIds.isEmptyEntry()) return 0
        var kept = 0
        for (entry in loadRawNotificationInboxStoreEntry(context)) {
            if (entry.id in newIds) kept++
        }
        return kept
    }

private fun prefsNotificationInboxStoreEntry(context: Context) =
prefs(context)

private fun persistNotificationInboxStoreEntry(context: Context, entries: List<InboxEntry>) =
persist(context = context, entries = entries)

private fun loadRawNotificationInboxStoreEntry(context: Context): List<InboxEntry> =
loadRaw(context)

private fun entryToJsonNotificationInboxStoreEntry(entry: InboxEntry): JSONObject =
entryToJson(entry)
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
    val category: String = ""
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
internal object InstalledListExport {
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
        val out = arrayListEntry<InstalledListEntry>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            val installed = installedByAppId[app.id] ?: continue
            out.addEntry(entryOf(app, installed))
        }
        return out
    }

    private inline fun entryOf(
        app: CatalogApp,
        installed: InstalledInfo,
    ): InstalledListEntry = installedListEntryEntry(
        appId = app.id,
        name = app.name,
        packageName = app.packageName,
        installedVersion = installed.versionName,
        installedVersionCode = installed.versionCode,
        catalogVersion = app.version,
        hasUpdate = hasUpdateEntry(app, installed),
        apkBytes = installed.apkBytes,
        sourceType = app.sourceType,
        license = app.license,
        category = app.category
    )

    internal fun summarize(entries: List<InstalledListEntry>): InstalledListSummary {
        // Perf (v6.64.0): count{} + sumOf walked the
        // rows twice; one pass does both.
        var updatable = 0
        var totalApkBytes = 0L
        for (entry in entries) {
            if (entry.hasUpdate) updatable++
            totalApkBytes += entry.apkBytes.coerceAtLeastEntry(0L)
        }
        return InstalledListSummary(
            total = entries.sizeEntry(),
            updatable = updatable,
            totalApkBytes = totalApkBytes
        )
    }

    /** Human-readable share text, one app per line. */
    internal fun exportText(
        entries: List<InstalledListEntry>,
        exportedAtMillis: Long = nowMillisEntry(),
    ): String {
        val out = StringBuilder()
        out.appendLineEntry("TuxunOpen 已装应用清单")
        out.appendLineEntry("导出于 ${formatDateTimeEntry(exportedAtMillis)}")
        out.appendLineEntry(summarize(entries).summaryText())
        out.appendLineEntry()
        for (entry in entries) {
            out.appendEntry("- ${entry.name} ${entry.installedVersion ?: "版本未知"}")
            if (entry.hasUpdate) {
                out.appendEntry("（目录有新版 ${entry.catalogVersion}）")
            }
            out.appendLineEntry()
            out.appendLineEntry(
                "  ${entry.packageName} · ${formatSizeEntry(entry.apkBytes)}"
            )
        }
        return out.toStringEntry().trimEndEntry()
    }

    /** Machine-readable export; [parseJson] reads it back. */
    internal fun exportJson(
        entries: List<InstalledListEntry>,
        exportedAtMillis: Long = nowMillisEntry(),
    ): String {
        val arr = jsonArrayOfEntry(entries) { entry ->
                jsonObjectEntry()
                    .putEntry("appId", entry.appId)
                    .putEntry("name", entry.name)
                    .putEntry("packageName", entry.packageName)
                    .putEntry(
                        "installedVersion",
                        entry.installedVersion ?: SharedJsonNull
                    )
                    .putEntry("installedVersionCode", entry.installedVersionCode)
                    .putEntry("catalogVersion", entry.catalogVersion)
                    .putEntry("hasUpdate", entry.hasUpdate)
                    .putEntry("apkBytes", entry.apkBytes)
                    .putEntry("sourceType", entry.sourceType)
                    .putEntry("license", entry.license)
                    .putEntry("category", entry.category)
        }
        return jsonObjectEntry()
            .putEntry("app", "TuxunOpen")
            .putEntry("type", EXPORT_TYPE)
            .putEntry("version", EXPORT_VERSION)
            .putEntry("exportedAt", exportedAtMillis)
            .putEntry("apps", arr)
            .toString(2)
    }

    /**
     * Parse an [exportJson] text (surrounding prose tolerated).
     * Malformed rows are skipped; a text with no readable rows
     * returns empty rather than throwing, so the UI can say
     * "没读到清单" in its own words.
     */
    internal fun parseJson(text: String): List<InstalledListEntry> {
        // Fail-safe (v10.1.0): same paste cap as the
        // other imports; a multi-MB paste must not
        // hang the page. No silent truncation.
        if (text.lengthEntry() > 1_000_000) {
            return emptyListEntry()
        }
        val start = text.indexOfEntry('{')
        val end = text.lastIndexOfEntry('}')
        if (start < 0 || end <= start) return emptyListEntry()
        val root = try {
            jsonObjectEntry(text.substringEntry(start, end + 1))
        } catch (_: Exception) {
            return emptyListEntry()
        }
        val type = root.optStringEntry("type")
        if (type.isNotBlankEntry() && type != EXPORT_TYPE) return emptyListEntry()
        val arr = root.optJSONArrayEntry("apps") ?: return emptyListEntry()
        // Perf (v6.66.0): range + mapNotNull
        // copied; collect directly. Same entries.
        val out = arrayListEntry<InstalledListEntry>()
        // Fail-safe (v10.1.0): bound the scan, cap
        // every field, clamp numbers, and dedupe on
        // id+package (first wins) so a corrupt or
        // doubled paste cannot inflate the list.
        val seen = hashSetEntry<String>()
        for (i in 0 until minEntry(arr.lengthEntry(), 10_000)) {
            val obj = arr.optJSONObjectEntry(i) ?: continue
            val appId = obj.optStringEntry("appId").trimEntry()
                .takeEntry(128)
            val name = obj.optStringEntry("name").trimEntry()
                .takeEntry(200)
            if (appId.isBlankEntry() && name.isBlankEntry()) {
                continue
            }
            val packageName =
                obj.optStringEntry("packageName").trimEntry()
                    .takeEntry(200)
            if (!seen.addEntry(appId + "|$packageName")) {
                continue
            }
            out.addEntry(installedListEntryEntry(
                appId,
                name,
                packageName,
                installedVersion = obj.optStringEntry("installedVersion")
                    .trimEntry().takeEntry(64)
                    .ifBlankOrNullDirect(),
                installedVersionCode =
                    obj.optLongEntry("installedVersionCode")
                        .coerceInEntry(0L, 2_100_000_000L),
                catalogVersion = obj.optStringEntry("catalogVersion")
                    .trimEntry().takeEntry(64),
                hasUpdate = obj.optBooleanEntry("hasUpdate"),
                apkBytes = obj.optLongEntry("apkBytes")
                    .coerceInEntry(0L, 8L * 1024 * 1024 * 1024),
                sourceType = obj.optStringEntry("sourceType")
                    .trimEntry().takeEntry(64),
                license = obj.optStringEntry("license").trimEntry()
                    .takeEntry(200),
                category = obj.optStringEntry("category").trimEntry()
                    .takeEntry(64),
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
        internal fun fromId(id: String?): BatchOperation? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseEntry()
            return entries.firstEntry {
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

    val isTerminal
        get() = this == DONE || this == FAILED || this == SKIPPED

    companion object {
        internal fun fromId(id: String?): BatchItemStatus? {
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
    val statuses: Map<String, BatchItemStatus> = emptyMapEntry(),
    val startedAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val note: String = "",
) {
    val total get() = appIds.sizeEntry()
    fun statusOf(appId: String): BatchItemStatus =
        statuses[appId] ?: SharedBatchItemStatusPending
    // Slim (v6.9.0): each count getter rescanned the ids
    // (summaryText read five of them); one lazy pass now
    // serves them all, numbers unchanged.
    private val counts: IntArray by lazy {
        val out = intArrayEntry(5)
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
    val doneCount get() = counts[0]
    val failedCount get() = counts[1]
    val skippedCount get() = counts[2]
    val pendingCount get() = counts[3]
    val finishedCount get() = counts[4]
    val isFinished
        get() = total > 0 && finishedCount == total
    val progressPercent
        get() = if (total == 0) {
            0
        } else {
            finishedCount * 100 / total
        }
    val remainingIds: List<String>
        get() {
            // Perf (v6.66.0): filter lambda pass;
            // collect directly. Same ids.
            val out = arrayListEntry<String>(appIds.sizeEntry())
            for (id in appIds) {
                if (!statusOf(id).isTerminal) out.addEntry(id)
            }
            return out
        }

    /** "批量更新：3/5 已完成，1 个失败" style one-liner. */
    fun summaryText(): String {
        val base = "${operation.label}：$finishedCount/$total 已处理"
        val extras = arrayListEntry<String>()
        if (doneCount > 0) extras.addEntry("$doneCount 个完成")
        if (failedCount > 0) extras.addEntry("$failedCount 个失败")
        if (skippedCount > 0) extras.addEntry("$skippedCount 个跳过")
        if (pendingCount > 0) extras.addEntry("$pendingCount 个等待中")
        return if (extras.isEmptyEntry()) {
            base
        } else {
            base + "（${extras.joinEntry("，")}" + "）"
        }
    }
}

/**
 * Persisted batch selection (the ticked app ids), shared by
 * batch update/uninstall/export so switching operation keeps
 * the same picks. Synced through the whole-store backup.
 */
internal object BatchSelectionStore {
    private const val PREFS = "tuxunopen-batch"
    private const val KEY = "selectedIds"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun clean(ids: Collection<String>): Set<String> {
        // Perf (v6.55.0): map + filter + toSet was three
        // passes; fill the set directly, same ids.
        val out = linkedHashSetEntry<String>(ids.sizeEntry() * 2)
        for (raw in ids) {
            val id = raw.trimEntry()
            if (id.lengthEntry() in 1..128 && isValidIdEntry(id)) {
                out.addEntry(id)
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
        val ids: Set<String>
    )

    @Volatile
    private var loadCache: LoadCache? = null

    fun load(context: Context): Set<String> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        val cached = loadCache
        if (cached != null && cached.raw == raw) {
            return cached.ids
        }
        val out = linkedHashSetEntry<String>()
        for (id in raw.splitEntry('\n')) {
            if (id.isNotBlankEntry()) out.addEntry(id)
        }
        loadCache = LoadCache(raw, out)
        return out
    }

    internal fun save(context: Context, ids: Set<String>) {
        val cleaned = cleanBatchSelectionStoreEntry(ids)
        if (cleaned.isEmptyEntry()) {
            prefsBatchSelectionStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
        } else {
            prefsBatchSelectionStoreEntry(context).editEntry()
                .putStringEntry(KEY, cleaned.sortedJoinEntry("\n"))
                .applyEntry()
        }
    }

    /** Toggle one id; returns the new selection. */
    internal fun toggle(context: Context, appId: String): Set<String> {
        val current = linkedHashSetEntry(load(context))
        val id = appId.trimEntry()
        if (id in current) current.removeEntry(id) else current.addEntry(id)
        val next = cleanBatchSelectionStoreEntry(current)
        save(context, next)
        return next
    }

    /** Add all [ids] (select-all over the visible list). */
    internal fun selectAll(
        context: Context,
        ids: Collection<String>,
    ): Set<String> {
        val next = cleanBatchSelectionStoreEntry(load(context) + ids)
        save(context, next)
        return next
    }

    /** Flip every id in [ids] (invert over the visible list). */
    internal fun invert(
        context: Context,
        ids: Collection<String>,
    ): Set<String> {
        val current = linkedHashSetEntry(load(context))
        for (id in cleanBatchSelectionStoreEntry(ids)) {
            if (id in current) current.removeEntry(id) else current.addEntry(id)
        }
        val next = cleanBatchSelectionStoreEntry(current)
        save(context, next)
        return next
    }

    fun clear(context: Context) {
        prefsBatchSelectionStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    /** Drop selected ids the catalog no longer knows. */
    internal inline fun prune(context: Context, validIds: Set<String>): Int {
        val current = load(context)
        val next = current intersect validIds
        save(context, next)
        return current.sizeEntry() - next.sizeEntry()
    }

private fun prefsBatchSelectionStoreEntry(context: Context) =
prefs(context)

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
internal object BatchOperationStore {
    private const val PREFS = "tuxunopen-batch"
    private const val KEY = "operation"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    private inline fun stateToJson(state: BatchOperationState): JSONObject {
        val statuses = jsonObjectEntry()
        for ((id, status) in state.statuses) {
            if (id in state.appIds) statuses.putEntry(id, status.id)
        }
        return jsonObjectEntry()
            .putEntry("operation", state.operation.id)
            .putEntry("appIds", jsonArrayEntry(state.appIds))
            .putEntry("statuses", statuses)
            .putEntry("startedAt", state.startedAtMillis)
            .putEntry("updatedAt", state.updatedAtMillis)
            .putEntry("note", state.note)
    }

    private inline fun stateFromJson(obj: JSONObject): BatchOperationState? {
        val operation = BatchOperation.fromId(
            obj.optStringEntry("operation"),
        ) ?: return null
        val rawIds = obj.optJSONArrayEntry("appIds") ?: return null
        // Perf (v6.60.0): map + filter + distinct built
        // three lists; collect in one pass, deduping as
        // we go. Same ids and order.
        val appIds = arrayListEntry<String>()
        val seenIds = hashSetEntry<String>()
        // Fail-safe (v10.40.0): scan cap; a real
        // batch is at most catalog-sized.
        val scan = rawIds.lengthEntry()
            .coerceAtMostEntry(10000)
        for (i in 0 until scan) {
            val id = rawIds.optStringEntry(i).trimEntry()
            if (id.lengthEntry() in 1..128 &&
                isValidIdEntry(id) && seenIds.addEntry(id)
            ) {
                appIds.addEntry(id)
            }
        }
        if (appIds.isEmptyEntry()) return null
        val rawStatuses = obj.optJSONObjectEntry("statuses")
        val statuses = linkedHashMapEntry<String, BatchItemStatus>((appIds.sizeEntry() * 2).coerceAtMostEntry(512))
        if (rawStatuses != null) {
            for (id in appIds) {
                BatchItemStatus.fromId(rawStatuses.optStringEntry(id))
                    ?.letEntry { statuses[id] = it }
            }
        }
        return BatchOperationState(
            operation,
            appIds,
            statuses,
            startedAtMillis = obj.optLongEntry("startedAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            updatedAtMillis = obj.optLongEntry("updatedAt")
                .coerceInEntry(0L, nowMillisEntry() + 172_800_000L),
            note = obj.optStringEntry("note").trimEntry().takeEntry(200)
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
        val state: BatchOperationState?
    )

    @Volatile
    private var loadCache: LoadCache? = null

    fun load(context: Context): BatchOperationState? {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return null
        val day = todayEpochDayEntry()
        val cached = loadCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.state
        }
        val parsed = try {
            stateFromJson(jsonObjectEntry(raw))
        } catch (_: Exception) {
            null
        }
        loadCache = LoadCache(raw, day, parsed)
        return parsed
    }

    internal fun save(context: Context, state: BatchOperationState) {
        prefsBatchOperationStoreEntry(context).editEntry()
            .putStringEntry(KEY, stateToJsonBatchOperationStoreEntry(state).toStringEntry())
            .applyEntry()
    }

    /** Start a fresh operation over [appIds] (pick order kept). */
    fun start(
        context: Context,
        operation: BatchOperation,
        appIds: List<String>,
        note: String = "",
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState {
        // Perf (v6.60.0): one pass, same ids and order.
        val ids = arrayListEntry<String>(appIds.sizeEntry())
        val seenStartIds = hashSetEntry<String>(appIds.sizeEntry() * 2)
        for (raw in appIds) {
            val id = raw.trimEntry()
            if (id.lengthEntry() in 1..128 &&
                isValidIdEntry(id) && seenStartIds.addEntry(id)
            ) {
                ids.addEntry(id)
            }
        }
        val state = BatchOperationState(
            operation,
            appIds = ids,
            startedAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            note = note.trimEntry().takeEntry(200)
        )
        saveBatchOperationStoreEntry(context, state)
        return state
    }

    /**
     * Move one app to [status]; returns the new state, or null
     * when there is no operation or the id is not in it.
     */
    internal fun setStatus(
        context: Context,
        appId: String,
        status: BatchItemStatus,
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState? {
        val current = load(context) ?: return null
        if (appId !in current.appIds) return null
        val next = current.copy(
            statuses = current.statuses + (appId to status),
            updatedAtMillis = nowMillis
        )
        saveBatchOperationStoreEntry(context, next)
        return next
    }

    /** Failed/skipped back to pending for a retry round. */
    internal fun retryUnfinished(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState? {
        val current = load(context) ?: return null
        val next = current.copy(
            statuses = current.statuses.filterValuesEntry {
                it == SharedBatchItemStatusDone
            },
            updatedAtMillis = nowMillis
        )
        saveBatchOperationStoreEntry(context, next)
        return next
    }

    fun clear(context: Context) {
        prefsBatchOperationStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    /** State as a JSON object for backup export; null = none. */
    internal fun exportJsonObject(context: Context): JSONObject? =
        load(context)?.letEntry { stateToJsonBatchOperationStoreEntry(it) }

    /** Parse a backup's batch-operation object. */
    internal fun parseJsonObject(obj: JSONObject?): BatchOperationState? =
        obj?.letEntry { stateFromJson(it) }

    /**
     * Apply an imported state only when it is newer than the
     * local one (or there is none). Returns whether it applied.
     */
    internal inline fun mergeImported(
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
stateToJson(state)

private fun prefsBatchOperationStoreEntry(context: Context) =
prefs(context)

fun saveBatchOperationStoreEntry(context: Context, state: BatchOperationState) =
save(context = context, state = state)
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val favoriteGroupComparator =
    compareBy<FavoriteGroup> { it.sortOrder }
        .thenBy { it.createdAtMillis }
        .thenBy(SharedCaseInsensitiveOrder) { it.name }

private val savedSearchComparator =
    compareByDescending<SavedSearch> { it.pinned }
        .thenByDescending { it.lastUsedAtMillis }
        .thenByDescending { it.useCount }
        .thenByDescending { it.createdAtMillis }

private val personalNoteComparator =
    compareByDescending<PersonalAppNote> { it.updatedAtMillis }
        .thenBy { it.appId }

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun favoriteGroupDirect(
    id: String,
    name: String,
    appIds: List<String> = emptyListEntry(),
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
    sortOrder: Int = 0,
): FavoriteGroup = FavoriteGroup(id, name, appIds, createdAtMillis, updatedAtMillis, sortOrder)

private inline fun favoriteGroupImportResultDirect(
    groupsAdded: Int,
    groupsMerged: Int,
    membersAdded: Int,
): FavoriteGroupImportResult = FavoriteGroupImportResult(groupsAdded, groupsMerged, membersAdded)

private fun savedSearchDirect(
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
): SavedSearch = SavedSearch(id, name, query, filter, favoritesOnly, category, sort, pinned, createdAtMillis, updatedAtMillis, lastUsedAtMillis, useCount)

private inline fun personalAppNoteDirect(
    appId: String,
    rating: Int = 0,
    note: String = "",
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
): PersonalAppNote = PersonalAppNote(appId, rating, note, createdAtMillis, updatedAtMillis)

private inline fun homeSectionSettingDirect(
    section: HomeSection,
    visible: Boolean = true,
    sortOrder: Int = 0,
): HomeSectionSetting = HomeSectionSetting(section, visible, sortOrder)

private inline fun inboxEntryDirect(
    id: String,
    kind: InboxKind,
    title: String,
    body: String = "",
    appId: String? = null,
    timeMillis: Long = 0L,
    read: Boolean = false,
    dedupeKey: String = "",
): InboxEntry = InboxEntry(id, kind, title, body, appId, timeMillis, read, dedupeKey)

private fun installedListEntryDirect(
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
): InstalledListEntry = InstalledListEntry(appId, name, packageName, installedVersion, installedVersionCode, catalogVersion, hasUpdate, apkBytes, sourceType, license, category)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun FavoriteGroups.listFavoriteGroupsEntry(context: Context): List<FavoriteGroup> =
    list(context = context)

internal inline fun FavoriteGroups.getFavoriteGroupsEntry(context: Context, groupId: String): FavoriteGroup? =
    get(context = context, groupId = groupId)

internal inline fun FavoriteGroups.createFavoriteGroupsEntry(
        context: Context,
        name: String,
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroup =
    create(context, name, nowMillis)

internal inline fun FavoriteGroups.renameFavoriteGroupsEntry(
        context: Context,
        groupId: String,
        name: String,
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroup? =
    rename(context, groupId = groupId, name = name, nowMillis = nowMillis)

internal inline fun FavoriteGroups.deleteFavoriteGroupsEntry(context: Context, groupId: String): Boolean =
    delete(context = context, groupId = groupId)

internal inline fun FavoriteGroups.clearFavoriteGroupsEntry(context: Context) =
    clear(context = context)

internal inline fun FavoriteGroups.moveAppFavoriteGroupsEntry(
        context: Context,
        appId: String,
        groupId: String?,
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroup? =
    moveApp(context, appId, groupId, nowMillis)

internal inline fun FavoriteGroups.appIdsInGroupFavoriteGroupsEntry(context: Context, groupId: String?): Set<String> =
    appIdsInGroup(context, groupId)

internal inline fun FavoriteGroups.ungroupedIdsFavoriteGroupsEntry(context: Context): Set<String> =
    ungroupedIds(context)

internal inline fun FavoriteGroups.replaceAllFavoriteGroupsEntry(
        context: Context,
        groups: List<FavoriteGroup>,
    ): List<FavoriteGroup> =
    replaceAll(context, groups = groups)

internal inline fun FavoriteGroups.mergeImportedFavoriteGroupsEntry(
        context: Context,
        imported: List<FavoriteGroup>,
        validIds: Set<String>? = null,
        nowMillis: Long = nowMillisEntry(),
    ): FavoriteGroupImportResult =
    mergeImported(context, imported, validIds = validIds, nowMillis = nowMillis)

internal inline fun FavoriteGroups.exportJsonArrayFavoriteGroupsEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun FavoriteGroups.parseJsonArrayFavoriteGroupsEntry(arr: JSONArray?): List<FavoriteGroup> =
    parseJsonArray(arr)

internal inline fun SavedSearches.listSavedSearchesEntry(context: Context): List<SavedSearch> =
    list(context = context)

internal inline fun SavedSearches.saveSavedSearchesEntry(
        context: Context,
        name: String = "",
        query: String = "",
        filter: CatalogSearchFilter = catalogSearchFilterEntry(),
        favoritesOnly: Boolean = false,
        category: String? = null,
        sort: String? = null,
        pinned: Boolean = false,
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch =
    save(context = context, name = name, query = query, filter = filter, favoritesOnly = favoritesOnly, category = category, sort = sort, pinned = pinned, nowMillis = nowMillis)

internal inline fun SavedSearches.togglePinSavedSearchesEntry(context: Context, id: String): Boolean? =
    togglePin(context, id)

internal inline fun SavedSearches.markUsedSavedSearchesEntry(
        context: Context,
        id: String,
        nowMillis: Long = nowMillisEntry(),
    ): SavedSearch? =
    markUsed(context, id, nowMillis)

internal inline fun SavedSearches.deleteSavedSearchesEntry(context: Context, id: String): Boolean =
    delete(context = context, id = id)

// saved-search-rename (v10.336.0): plain
// (non-inline) entry, zero new inline.
internal fun SavedSearches.renameSavedSearchesEntry(
    context: Context,
    id: String,
    name: String,
): SavedSearch? = rename(context, id, name)

internal inline fun SavedSearches.mergeImportedSavedSearchesEntry(
        context: Context,
        imported: List<SavedSearch>,
    ): Int =
    mergeImported(context, imported)

internal inline fun SavedSearches.exportJsonArraySavedSearchesEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun SavedSearches.parseJsonArraySavedSearchesEntry(arr: JSONArray?): List<SavedSearch> =
    parseJsonArray(arr)

internal inline fun PersonalNotesStore.getPersonalNotesStoreEntry(context: Context, appId: String): PersonalAppNote? =
    get(context = context, appId = appId)

internal inline fun PersonalNotesStore.mergeImportedPersonalNotesStoreEntry(
        context: Context,
        imported: List<PersonalAppNote>,
        validIds: Set<String>? = null,
    ): PersonalNoteImportResult =
    mergeImported(context, imported, validIds = validIds)

internal inline fun PersonalNotesStore.exportJsonArrayPersonalNotesStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun PersonalNotesStore.parseJsonArrayPersonalNotesStoreEntry(arr: JSONArray?): List<PersonalAppNote> =
    parseJsonArray(arr)

internal inline fun HomeSectionsStore.exportJsonArrayHomeSectionsStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun HomeSectionsStore.parseJsonArrayHomeSectionsStoreEntry(arr: JSONArray?): List<HomeSectionSetting> =
    parseJsonArray(arr)

internal inline fun HomeSectionsStore.replaceAllHomeSectionsStoreEntry(
        context: Context,
        imported: List<HomeSectionSetting>,
    ): Boolean =
    replaceAll(context, imported = imported)

internal inline fun NotificationInboxStore.listNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind? = null,
        unreadOnly: Boolean = false,
        limit: Int = 500,
    ): List<InboxEntry> =
    list(context = context, kind = kind, unreadOnly = unreadOnly, limit = limit)

internal inline fun NotificationInboxStore.addNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind,
        title: String,
        body: String = "",
        appId: String? = null,
        dedupeKey: String = "",
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? =
    add(context = context, kind = kind, title = title, body = body, appId = appId, dedupeKey = dedupeKey, nowMillis = nowMillis)

internal fun NotificationInboxStore.addUpdateNotificationInboxStoreEntry(
        context: Context,
        app: CatalogApp,
        installedVersion: String? = null,
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? =
    addUpdate(context, app, installedVersion, nowMillis)

internal inline fun NotificationInboxStore.addCatalogChangeNotificationInboxStoreEntry(
        context: Context,
        entry: CatalogChangeEntry,
        nowMillis: Long = entry.timeMillis,
    ): InboxEntry? =
    addCatalogChange(context, entry = entry, nowMillis = nowMillis)

internal inline fun NotificationInboxStore.addCatalogChangeNotificationInboxStoreEntry(
        context: Context,
        added: Int,
        updated: Int,
        removed: Int,
        currentCount: Int,
        generatedAt: String? = null,
        nowMillis: Long = nowMillisEntry(),
    ): InboxEntry? =
    addCatalogChange(context, added = added, updated = updated, removed = removed, currentCount = currentCount, generatedAt = generatedAt, nowMillis = nowMillis)

internal inline fun NotificationInboxStore.markReadNotificationInboxStoreEntry(context: Context, id: String): Boolean =
    markRead(context, id)

// inbox-row-toggle-read (v10.319.0): plain
// (non-inline) wrapper so a row can also go
// back to unread; setRead already supported
// read=false, storage format unchanged.
internal fun NotificationInboxStore.setReadNotificationInboxStoreEntry(
    context: Context,
    id: String,
    read: Boolean,
): Boolean = setRead(context, id, read)

internal inline fun NotificationInboxStore.markAllReadNotificationInboxStoreEntry(
        context: Context,
        kind: InboxKind? = null,
    ): Int =
    markAllRead(context, kind)

internal inline fun NotificationInboxStore.deleteNotificationInboxStoreEntry(context: Context, id: String): Boolean =
    delete(context = context, id = id)

internal inline fun NotificationInboxStore.clearReadNotificationInboxStoreEntry(context: Context): Int =
    clearRead(context)

internal inline fun NotificationInboxStore.clearNotificationInboxStoreEntry(context: Context, kind: InboxKind? = null): Int =
    clear(context = context, kind = kind)

internal inline fun NotificationInboxStore.exportJsonArrayNotificationInboxStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun NotificationInboxStore.parseJsonArrayNotificationInboxStoreEntry(arr: JSONArray?): List<InboxEntry> =
    parseJsonArray(arr)

internal inline fun NotificationInboxStore.mergeImportedNotificationInboxStoreEntry(
        context: Context,
        imported: List<InboxEntry>,
    ): Int =
    mergeImported(context, imported)

internal fun InstalledListExport.summarizeInstalledListExportEntry(entries: List<InstalledListEntry>): InstalledListSummary =
    summarize(entries = entries)

internal inline fun BatchSelectionStore.loadBatchSelectionStoreEntry(context: Context): Set<String> =
    load(context = context)

internal inline fun BatchSelectionStore.saveBatchSelectionStoreEntry(context: Context, ids: Set<String>) =
    save(context = context, ids = ids)

internal inline fun BatchSelectionStore.toggleBatchSelectionStoreEntry(context: Context, appId: String): Set<String> =
    toggle(context, appId = appId)

internal inline fun BatchSelectionStore.selectAllBatchSelectionStoreEntry(
        context: Context,
        ids: Collection<String>,
    ): Set<String> =
    selectAll(context, ids)

internal inline fun BatchSelectionStore.invertBatchSelectionStoreEntry(
        context: Context,
        ids: Collection<String>,
    ): Set<String> =
    invert(context, ids)

internal inline fun BatchSelectionStore.clearBatchSelectionStoreEntry(context: Context) =
    clear(context = context)

internal inline fun BatchSelectionStore.pruneBatchSelectionStoreEntry(context: Context, validIds: Set<String>): Int =
    prune(context, validIds)

internal inline fun BatchOperationStore.loadBatchOperationStoreEntry(context: Context): BatchOperationState? =
    load(context = context)

internal inline fun BatchOperationStore.startBatchOperationStoreEntry(
        context: Context,
        operation: BatchOperation,
        appIds: List<String>,
        note: String = "",
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState =
    start(context, operation, appIds, note, nowMillis)

internal inline fun BatchOperationStore.setStatusBatchOperationStoreEntry(
        context: Context,
        appId: String,
        status: BatchItemStatus,
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState? =
    setStatus(context, appId, status, nowMillis)

internal inline fun BatchOperationStore.retryUnfinishedBatchOperationStoreEntry(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
    ): BatchOperationState? =
    retryUnfinished(context, nowMillis)

internal inline fun BatchOperationStore.clearBatchOperationStoreEntry(context: Context) =
    clear(context = context)

internal inline fun BatchOperationStore.exportJsonObjectBatchOperationStoreEntry(context: Context): JSONObject? =
    exportJsonObject(context)

internal inline fun BatchOperationStore.parseJsonObjectBatchOperationStoreEntry(obj: JSONObject?): BatchOperationState? =
    parseJsonObject(obj)

internal inline fun BatchOperationStore.mergeImportedBatchOperationStoreEntry(
        context: Context,
        imported: BatchOperationState,
    ): Boolean =
    mergeImported(context, imported)

private inline fun normalizeHomeSectionsEntry(
    stored: List<HomeSectionSetting>,
): List<HomeSectionSetting> =
normalizeHomeSections(stored)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun favoriteGroupEntry(
    id: String,
    name: String,
    appIds: List<String> = emptyListEntry(),
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
    sortOrder: Int = 0,
): FavoriteGroup =
    favoriteGroupDirect(id, name, appIds, createdAtMillis, updatedAtMillis, sortOrder)

private inline fun favoriteGroupImportResultEntry(
    groupsAdded: Int,
    groupsMerged: Int,
    membersAdded: Int,
): FavoriteGroupImportResult =
    favoriteGroupImportResultDirect(groupsAdded, groupsMerged, membersAdded)

private inline fun homeSectionSettingEntry(
    section: HomeSection,
    visible: Boolean = true,
    sortOrder: Int = 0,
): HomeSectionSetting =
    homeSectionSettingDirect(section, visible, sortOrder)

private inline fun inboxEntryEntry(
    id: String,
    kind: InboxKind,
    title: String,
    body: String = "",
    appId: String? = null,
    timeMillis: Long = 0L,
    read: Boolean = false,
    dedupeKey: String = "",
): InboxEntry =
    inboxEntryDirect(id, kind, title, body, appId, timeMillis, read, dedupeKey)

private fun installedListEntryEntry(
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
): InstalledListEntry =
    installedListEntryDirect(appId, name, packageName, installedVersion, installedVersionCode, catalogVersion, hasUpdate, apkBytes, sourceType, license, category)

private inline fun personalAppNoteEntry(
    appId: String,
    rating: Int = 0,
    note: String = "",
    createdAtMillis: Long = 0L,
    updatedAtMillis: Long = 0L,
): PersonalAppNote =
    personalAppNoteDirect(appId, rating, note, createdAtMillis, updatedAtMillis)

private fun savedSearchEntry(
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
): SavedSearch =
    savedSearchDirect(id, name, query, filter, favoritesOnly, category, sort, pinned, createdAtMillis, updatedAtMillis, lastUsedAtMillis, useCount)
