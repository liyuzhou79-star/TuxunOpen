package com.tuxunopen.android.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One user-made favorites folder. [appIds] is the stored
 * membership in the order apps were moved in; an app lives in at
 * most one group (moving it removes it from the previous group).
 * Membership only counts while the app is still a favorite: see
 * [FavoriteGroups.appIdsInGroup].
 */
data class FavoriteGroup(
    val id: String,
    val name: String,
    val appIds: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val sortOrder: Int = 0,
) {
    /** Stored member count, before intersecting with favorites. */
    val storedCount: Int get() = appIds.size
}

/** Outcome of merging imported groups; see [FavoriteGroups.mergeImported]. */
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
    private val ID_PATTERN = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*$")

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun groupToJson(group: FavoriteGroup): JSONObject =
        JSONObject()
            .put("id", group.id)
            .put("name", group.name)
            .put("appIds", JSONArray(group.appIds))
            .put("createdAt", group.createdAtMillis)
            .put("updatedAt", group.updatedAtMillis)
            .put("sortOrder", group.sortOrder)

    private fun groupFromJson(obj: JSONObject): FavoriteGroup? {
        val id = obj.optString("id").trim()
        val name = obj.optString("name").trim()
        if (id.isBlank() || name.isBlank()) return null
        val rawIds = obj.optJSONArray("appIds")
        val appIds = if (rawIds == null) {
            emptyList()
        } else {
            (0 until rawIds.length())
                .map { rawIds.optString(it).trim() }
                .filter { it.length in 1..128 && ID_PATTERN.matches(it) }
                .distinct()
                .take(MAX_MEMBERS)
        }
        return FavoriteGroup(
            id = id,
            name = name.take(MAX_NAME),
            appIds = appIds,
            createdAtMillis = obj.optLong("createdAt"),
            updatedAtMillis = obj.optLong("updatedAt"),
            sortOrder = obj.optInt("sortOrder"),
        )
    }

    private fun loadRaw(context: Context): List<FavoriteGroup> {
        val raw = prefs(context).getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { groupFromJson(it) }
            }
        } catch (_: Exception) {
            // Corrupt storage must not crash the favorites page;
            // the next save rewrites it cleanly.
            emptyList()
        }
    }

    private fun persist(context: Context, groups: List<FavoriteGroup>) {
        val arr = JSONArray()
        for (group in groups) arr.put(groupToJson(group))
        prefs(context).edit().putString(KEY, arr.toString()).apply()
    }

    private fun sorted(groups: List<FavoriteGroup>): List<FavoriteGroup> =
        groups.sortedWith(
            compareBy<FavoriteGroup> { it.sortOrder }
                .thenBy { it.createdAtMillis }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
        )

    private fun cleanName(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty()) {
            throw IllegalArgumentException("分组名字不能为空。")
        }
        if (clean.length > MAX_NAME) {
            throw IllegalArgumentException(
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
        val taken = groups.any {
            it.id != exceptId && it.name.equals(name, ignoreCase = true)
        }
        if (taken) {
            throw IllegalArgumentException("已经有叫「$name」的分组了。")
        }
    }

    private fun checkAppId(appId: String): String {
        val clean = appId.trim()
        if (clean.length !in 1..128 || !ID_PATTERN.matches(clean)) {
            throw IllegalArgumentException("这个 App 的 id 不合法：$appId")
        }
        return clean
    }

    /** All groups in display order (sortOrder, then creation). */
    fun list(context: Context): List<FavoriteGroup> =
        sorted(loadRaw(context))

    fun get(context: Context, groupId: String): FavoriteGroup? =
        loadRaw(context).firstOrNull { it.id == groupId }

    /** Create a group; throws on a blank/taken name or too many. */
    fun create(
        context: Context,
        name: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): FavoriteGroup {
        val clean = cleanName(name)
        val groups = loadRaw(context)
        if (groups.size >= MAX_GROUPS) {
            throw IllegalArgumentException(
                "分组太多了，最多 $MAX_GROUPS 个，先删掉不用的吧。",
            )
        }
        checkNameFree(groups, clean, exceptId = null)
        val group = FavoriteGroup(
            id = "g" + UUID.randomUUID().toString().replace("-", ""),
            name = clean,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            sortOrder = (groups.maxOfOrNull { it.sortOrder } ?: -1) + 1,
        )
        persist(context, groups + group)
        return group
    }

    /** Rename; null when the group is gone, throws on a taken name. */
    fun rename(
        context: Context,
        groupId: String,
        name: String,
        nowMillis: Long = System.currentTimeMillis(),
    ): FavoriteGroup? {
        val clean = cleanName(name)
        val groups = loadRaw(context)
        val current = groups.firstOrNull { it.id == groupId }
            ?: return null
        checkNameFree(groups, clean, exceptId = groupId)
        val renamed = current.copy(name = clean, updatedAtMillis = nowMillis)
        persist(
            context,
            groups.map { if (it.id == groupId) renamed else it },
        )
        return renamed
    }

    /**
     * Delete a group. Its apps stay favorites, just ungrouped.
     * False when the group was already gone.
     */
    fun delete(context: Context, groupId: String): Boolean {
        val groups = loadRaw(context)
        val next = groups.filter { it.id != groupId }
        if (next.size == groups.size) return false
        persist(context, next)
        return true
    }

    /** Delete every group; favorites themselves are untouched. */
    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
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
        nowMillis: Long = System.currentTimeMillis(),
    ): FavoriteGroup? {
        val cleanId = checkAppId(appId)
        val groups = loadRaw(context)
        if (groupId != null && groups.none { it.id == groupId }) {
            return null
        }
        var landed: FavoriteGroup? = null
        val next = groups.map { group ->
            val without = group.appIds.filter { it != cleanId }
            val updated = if (group.id == groupId) {
                group.copy(
                    appIds = (without + cleanId).take(MAX_MEMBERS),
                    updatedAtMillis = nowMillis,
                )
            } else if (without.size != group.appIds.size) {
                group.copy(appIds = without, updatedAtMillis = nowMillis)
            } else {
                group
            }
            if (updated.id == groupId) landed = updated
            updated
        }
        persist(context, next)
        if (groupId != null) {
            val favorites = FavoritesStore.load(context)
            if (cleanId !in favorites) {
                FavoritesStore.save(context, favorites + cleanId)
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

    /** Take an app out of whichever group holds it; stays favorite. */
    fun removeApp(context: Context, appId: String): Boolean {
        val cleanId = appId.trim()
        val groups = loadRaw(context)
        if (groups.none { cleanId in it.appIds }) return false
        persist(
            context,
            groups.map { group ->
                if (cleanId in group.appIds) {
                    group.copy(
                        appIds = group.appIds.filter { it != cleanId },
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                } else {
                    group
                }
            },
        )
        return true
    }

    /** The group holding [appId], or null when ungrouped/unfavorited. */
    fun groupOf(context: Context, appId: String): FavoriteGroup? {
        if (appId !in FavoritesStore.load(context)) return null
        return list(context).firstOrNull { appId in it.appIds }
    }

    /**
     * Effective member ids: stored membership intersected with the
     * live favorites, in the order apps were moved in. A null
     * [groupId] means ungrouped favorites. Unknown group = empty.
     */
    fun appIdsInGroup(context: Context, groupId: String?): Set<String> {
        val favorites = FavoritesStore.load(context)
        val groups = loadRaw(context)
        if (groupId == null) {
            val grouped = groups.flatMap { it.appIds }.toSet()
            return favorites.filter { it !in grouped }.toSet()
        }
        val group = groups.firstOrNull { it.id == groupId }
            ?: return emptySet()
        return group.appIds.filter { it in favorites }.toSet()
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
        val byId = catalog.associateBy { it.id }
        val ids = appIdsInGroup(context, groupId)
        return if (groupId == null) {
            catalog.filter { it.id in ids }
        } else {
            ids.mapNotNull { byId[it] }
        }
    }

    /**
     * Effective counts per group id, plus the ungrouped count
     * under the null key. Every existing group appears, even at 0.
     */
    fun counts(context: Context): Map<String?, Int> {
        val favorites = FavoritesStore.load(context)
        val groups = list(context)
        val grouped = HashSet<String>()
        val result = LinkedHashMap<String?, Int>()
        for (group in groups) {
            val members = group.appIds.filter { it in favorites }
            grouped.addAll(members)
            result[group.id] = members.size
        }
        result[null] = favorites.count { it !in grouped }
        return result
    }

    /** Persist a new display order; unknown ids are ignored. */
    fun reorder(context: Context, orderedGroupIds: List<String>) {
        val groups = loadRaw(context)
        val order = orderedGroupIds.withIndex()
            .associate { it.value to it.index }
        val fallback = orderedGroupIds.size
        persist(
            context,
            groups.map { group ->
                group.copy(
                    sortOrder = order[group.id]
                        ?: (fallback + group.sortOrder),
                )
            },
        )
    }

    /**
     * Drop stored memberships for apps that are no longer
     * favorites. Returns how many memberships were dropped.
     */
    fun syncWithFavorites(context: Context): Int {
        val favorites = FavoritesStore.load(context)
        var dropped = 0
        val groups = loadRaw(context)
        val next = groups.map { group ->
            val kept = group.appIds.filter { it in favorites }
            dropped += group.appIds.size - kept.size
            if (kept.size == group.appIds.size) {
                group
            } else {
                group.copy(appIds = kept)
            }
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
        val next = groups.map { group ->
            val kept = group.appIds.filter { it in validIds }
            dropped += group.appIds.size - kept.size
            if (kept.size == group.appIds.size) {
                group
            } else {
                group.copy(appIds = kept)
            }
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
        nowMillis: Long = System.currentTimeMillis(),
    ): FavoriteGroupImportResult {
        val incoming = normalizeImported(imported, validIds)
        if (incoming.isEmpty()) {
            return FavoriteGroupImportResult(0, 0, 0)
        }
        val groups = loadRaw(context).toMutableList()
        var added = 0
        var merged = 0
        var membersAdded = 0
        val favorites = FavoritesStore.load(context).toMutableSet()
        for (group in incoming) {
            val byName = groups.indexOfFirst {
                it.name.equals(group.name, ignoreCase = true)
            }
            if (byName >= 0) {
                val current = groups[byName]
                val before = current.appIds.toSet()
                // Imported membership wins over other local groups:
                // an app still lives in at most one group.
                for (i in groups.indices) {
                    if (i != byName) {
                        groups[i] = groups[i].copy(
                            appIds = groups[i].appIds
                                .filter { it !in group.appIds },
                        )
                    }
                }
                val union = (current.appIds + group.appIds)
                    .distinct().take(MAX_MEMBERS)
                membersAdded += union.count { it !in before }
                groups[byName] = current.copy(
                    appIds = union,
                    updatedAtMillis = nowMillis,
                )
                merged++
            } else if (groups.size < MAX_GROUPS) {
                val idTaken = groups.any { it.id == group.id }
                val fresh = if (idTaken) {
                    group.copy(
                        id = "g" + UUID.randomUUID().toString()
                            .replace("-", ""),
                    )
                } else {
                    group
                }
                for (i in groups.indices) {
                    groups[i] = groups[i].copy(
                        appIds = groups[i].appIds
                            .filter { it !in fresh.appIds },
                    )
                }
                groups.add(
                    fresh.copy(
                        sortOrder = (groups.maxOfOrNull {
                            it.sortOrder
                        } ?: -1) + 1,
                        updatedAtMillis = nowMillis,
                    ),
                )
                membersAdded += fresh.appIds.size
                added++
            }
            favorites.addAll(group.appIds)
        }
        persist(context, groups)
        FavoritesStore.save(context, favorites)
        return FavoriteGroupImportResult(added, merged, membersAdded)
    }

    private fun normalizeImported(
        groups: List<FavoriteGroup>,
        validIds: Set<String>?,
    ): List<FavoriteGroup> {
        val seenNames = HashSet<String>()
        val claimed = HashSet<String>()
        val result = ArrayList<FavoriteGroup>()
        for (group in groups) {
            val name = group.name.trim().take(MAX_NAME)
            if (name.isEmpty()) continue
            if (!seenNames.add(name.lowercase())) continue
            // First group to claim an app keeps it (one-group rule).
            val members = group.appIds
                .map { it.trim() }
                .filter {
                    it.length in 1..128 && ID_PATTERN.matches(it) &&
                        (validIds == null || it in validIds) &&
                        claimed.add(it)
                }
                .take(MAX_MEMBERS)
            result.add(
                group.copy(
                    id = group.id.trim().ifBlank {
                        "g" + UUID.randomUUID().toString()
                            .replace("-", "")
                    },
                    name = name,
                    appIds = members,
                ),
            )
            if (result.size >= MAX_GROUPS) break
        }
        return result
    }

    /** Groups as a JSON array, for backup/favorites export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        for (group in list(context)) arr.put(groupToJson(group))
        return arr
    }

    /**
     * Parse a groups JSON array (backup import). Malformed
     * entries are skipped; a non-array yields an empty list.
     */
    fun parseJsonArray(arr: JSONArray?): List<FavoriteGroup> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { groupFromJson(it) }
        }
    }
}

/**
 * One saved search condition: keyword plus the facet filter, an
 * optional category, a favorites-only flag and the UI's sort key.
 * [sort] is an opaque key the UI defines (e.g. "quality",
 * "sizeAsc"); the data layer stores it verbatim. Pinned searches
 * sort first in [SavedSearches.list] ("常用筛选置顶").
 */
data class SavedSearch(
    val id: String,
    val name: String,
    val query: String = "",
    val filter: CatalogSearchFilter = CatalogSearchFilter(),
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
        get() = query.isNotBlank() || filter.isActive ||
            favoritesOnly || !category.isNullOrBlank()

    /**
     * Facet/category/favorites match. Keyword matching stays with
     * the UI search (pinyin etc.); [matchesQuery] is only the
     * plain name/author/package fallback.
     */
    fun matches(
        app: CatalogApp,
        favoriteIds: Set<String> = emptySet(),
    ): Boolean {
        if (favoritesOnly && app.id !in favoriteIds) return false
        val wantedCategory = category?.trim().orEmpty()
        if (wantedCategory.isNotEmpty() &&
            !app.category.equals(wantedCategory, ignoreCase = true)
        ) {
            return false
        }
        return filter.matches(app)
    }

    /** Plain substring keyword match on name/author/package/id. */
    fun matchesQuery(app: CatalogApp): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return app.name.lowercase().contains(q) ||
            app.author.lowercase().contains(q) ||
            app.packageName.lowercase().contains(q) ||
            app.id.lowercase().contains(q)
    }

    /** "关键词 · GitHub · MIT · ≤50MB · 只看收藏" style summary. */
    fun summary(): String {
        val parts = ArrayList<String>()
        if (query.isNotBlank()) parts.add(query.trim())
        category?.trim()?.takeIf { it.isNotEmpty() }?.let { parts.add(it) }
        for (source in filter.sources.sorted()) {
            parts.add(
                when (CatalogSearchFilter.normalizeSource(source)) {
                    "github" -> "GitHub"
                    "fdroid" -> "F-Droid"
                    "tor" -> "Tor 官方"
                    else -> source
                },
            )
        }
        for (license in filter.licenses.sorted()) parts.add(license)
        val lo = filter.minSizeBytes
        val hi = filter.maxSizeBytes
        if (lo != null && hi != null) {
            parts.add("${formatSize(lo)}–${formatSize(hi)}")
        } else if (hi != null) {
            parts.add("≤${formatSize(hi)}")
        } else if (lo != null) {
            parts.add("≥${formatSize(lo)}")
        }
        if (favoritesOnly) parts.add("只看收藏")
        return if (parts.isEmpty()) "全部应用" else parts.joinToString(" · ")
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
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun normalizeFilter(
        filter: CatalogSearchFilter,
    ): CatalogSearchFilter {
        val lo = filter.minSizeBytes?.coerceAtLeast(0L)
        val hi = filter.maxSizeBytes?.coerceAtLeast(0L)
        return CatalogSearchFilter(
            sources = filter.sources
                .mapNotNull { CatalogSearchFilter.normalizeSource(it) }
                .toSet(),
            licenses = filter.licenses.map { it.trim() }
                .filter { it.isNotEmpty() }.toSet(),
            minSizeBytes = if (lo != null && hi != null) {
                minOf(lo, hi)
            } else {
                lo
            },
            maxSizeBytes = if (lo != null && hi != null) {
                maxOf(lo, hi)
            } else {
                hi
            },
        )
    }

    private fun sameCondition(a: SavedSearch, b: SavedSearch): Boolean =
        a.query.trim().equals(b.query.trim(), ignoreCase = true) &&
            a.favoritesOnly == b.favoritesOnly &&
            a.category?.trim().orEmpty()
                .equals(b.category?.trim().orEmpty(), ignoreCase = true) &&
            a.sort?.trim().orEmpty() == b.sort?.trim().orEmpty() &&
            normalizeFilter(a.filter) == normalizeFilter(b.filter)

    private fun searchToJson(search: SavedSearch): JSONObject {
        val filter = JSONObject()
            .put("sources", JSONArray(search.filter.sources.sorted()))
            .put("licenses", JSONArray(search.filter.licenses.sorted()))
        search.filter.minSizeBytes?.let { filter.put("minSizeBytes", it) }
        search.filter.maxSizeBytes?.let { filter.put("maxSizeBytes", it) }
        return JSONObject()
            .put("id", search.id)
            .put("name", search.name)
            .put("query", search.query)
            .put("filter", filter)
            .put("favoritesOnly", search.favoritesOnly)
            .put("category", search.category ?: JSONObject.NULL)
            .put("sort", search.sort ?: JSONObject.NULL)
            .put("pinned", search.pinned)
            .put("createdAt", search.createdAtMillis)
            .put("updatedAt", search.updatedAtMillis)
            .put("lastUsedAt", search.lastUsedAtMillis)
            .put("useCount", search.useCount)
    }

    private fun stringSet(arr: JSONArray?): Set<String> =
        if (arr == null) {
            emptySet()
        } else {
            (0 until arr.length()).map { arr.optString(it).trim() }
                .filter { it.isNotEmpty() }.toSet()
        }

    private fun searchFromJson(obj: JSONObject): SavedSearch? {
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        val filterObj = obj.optJSONObject("filter")
        val filter = normalizeFilter(
            CatalogSearchFilter(
                sources = stringSet(filterObj?.optJSONArray("sources")),
                licenses = stringSet(filterObj?.optJSONArray("licenses")),
                minSizeBytes = if (filterObj != null &&
                    filterObj.has("minSizeBytes") &&
                    !filterObj.isNull("minSizeBytes")
                ) {
                    filterObj.optLong("minSizeBytes")
                } else {
                    null
                },
                maxSizeBytes = if (filterObj != null &&
                    filterObj.has("maxSizeBytes") &&
                    !filterObj.isNull("maxSizeBytes")
                ) {
                    filterObj.optLong("maxSizeBytes")
                } else {
                    null
                },
            ),
        )
        val search = SavedSearch(
            id = id,
            name = obj.optString("name").trim().take(MAX_NAME),
            query = obj.optString("query").trim().take(MAX_QUERY),
            filter = filter,
            favoritesOnly = obj.optBoolean("favoritesOnly"),
            category = obj.optString("category").trim()
                .takeIf { it.isNotEmpty() && it != "null" },
            sort = obj.optString("sort").trim()
                .takeIf { it.isNotEmpty() && it != "null" },
            pinned = obj.optBoolean("pinned"),
            createdAtMillis = obj.optLong("createdAt"),
            updatedAtMillis = obj.optLong("updatedAt"),
            lastUsedAtMillis = obj.optLong("lastUsedAt"),
            useCount = obj.optInt("useCount").coerceAtLeast(0),
        )
        return if (search.isMeaningful) {
            search.copy(
                name = search.name.ifBlank { search.summary() }
                    .take(MAX_NAME),
            )
        } else {
            null
        }
    }

    private fun loadRaw(context: Context): List<SavedSearch> {
        val raw = prefs(context).getString(KEY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { searchFromJson(it) }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persist(context: Context, searches: List<SavedSearch>) {
        val arr = JSONArray()
        for (search in searches) arr.put(searchToJson(search))
        prefs(context).edit().putString(KEY, arr.toString()).apply()
    }

    /**
     * Saved searches, pinned first, then most recently used,
     * then most used, then newest. This is the display order.
     */
    fun list(context: Context): List<SavedSearch> =
        loadRaw(context).sortedWith(
            compareByDescending<SavedSearch> { it.pinned }
                .thenByDescending { it.lastUsedAtMillis }
                .thenByDescending { it.useCount }
                .thenByDescending { it.createdAtMillis },
        )

    /** Pinned searches only, in [list] order. */
    fun pinned(context: Context): List<SavedSearch> =
        list(context).filter { it.pinned }

    fun get(context: Context, id: String): SavedSearch? =
        loadRaw(context).firstOrNull { it.id == id }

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
        filter: CatalogSearchFilter = CatalogSearchFilter(),
        favoritesOnly: Boolean = false,
        category: String? = null,
        sort: String? = null,
        pinned: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
    ): SavedSearch {
        val draft = SavedSearch(
            id = "",
            name = name.trim().take(MAX_NAME),
            query = query.trim().take(MAX_QUERY),
            filter = normalizeFilter(filter),
            favoritesOnly = favoritesOnly,
            category = category?.trim()?.takeIf { it.isNotEmpty() },
            sort = sort?.trim()?.takeIf { it.isNotEmpty() },
            pinned = pinned,
        )
        if (!draft.isMeaningful) {
            throw IllegalArgumentException(
                "现在没有任何搜索条件，没什么可保存的。" +
                    "先输入关键词或选几个筛选再保存。",
            )
        }
        val searches = loadRaw(context)
        val existing = searches.firstOrNull { sameCondition(it, draft) }
        if (existing != null) {
            val updated = existing.copy(
                name = draft.name.ifBlank { existing.name },
                pinned = existing.pinned || pinned,
                updatedAtMillis = nowMillis,
            )
            persist(
                context,
                searches.map {
                    if (it.id == existing.id) updated else it
                },
            )
            return updated
        }
        if (searches.size >= MAX_SAVED) {
            throw IllegalArgumentException(
                "保存的搜索太多了，最多 $MAX_SAVED 个，先删掉不用的吧。",
            )
        }
        val created = draft.copy(
            id = "s" + UUID.randomUUID().toString().replace("-", ""),
            name = draft.name.ifBlank { draft.summary() }.take(MAX_NAME),
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
        )
        persist(context, searches + created)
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
        nowMillis: Long = System.currentTimeMillis(),
    ): SavedSearch? {
        val searches = loadRaw(context)
        val current = searches.firstOrNull { it.id == id } ?: return null
        val updated = current.copy(
            name = name?.trim()?.take(MAX_NAME)
                ?.takeIf { it.isNotEmpty() } ?: current.name,
            query = query?.trim()?.take(MAX_QUERY) ?: current.query,
            filter = filter?.let { normalizeFilter(it) } ?: current.filter,
            favoritesOnly = favoritesOnly ?: current.favoritesOnly,
            category = when {
                clearCategory -> null
                category != null -> category.trim()
                    .takeIf { it.isNotEmpty() }
                else -> current.category
            },
            sort = when {
                clearSort -> null
                sort != null -> sort.trim().takeIf { it.isNotEmpty() }
                else -> current.sort
            },
            pinned = pinned ?: current.pinned,
            updatedAtMillis = nowMillis,
        )
        if (!updated.isMeaningful) {
            throw IllegalArgumentException(
                "改完就没有任何搜索条件了，这样没法保存。",
            )
        }
        persist(
            context,
            searches.map { if (it.id == id) updated else it },
        )
        return updated
    }

    fun rename(context: Context, id: String, name: String): SavedSearch? {
        if (name.isBlank()) {
            throw IllegalArgumentException("名字不能为空。")
        }
        return update(context, id, name = name)
    }

    fun setPinned(
        context: Context,
        id: String,
        pinned: Boolean,
    ): SavedSearch? = update(context, id, pinned = pinned)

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
        nowMillis: Long = System.currentTimeMillis(),
    ): SavedSearch? {
        val searches = loadRaw(context)
        val current = searches.firstOrNull { it.id == id } ?: return null
        val updated = current.copy(
            useCount = current.useCount + 1,
            lastUsedAtMillis = nowMillis,
        )
        persist(
            context,
            searches.map { if (it.id == id) updated else it },
        )
        return updated
    }

    fun delete(context: Context, id: String): Boolean {
        val searches = loadRaw(context)
        val next = searches.filter { it.id != id }
        if (next.size == searches.size) return false
        persist(context, next)
        return true
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    /** Replace all saved searches (backup restore). */
    fun replaceAll(
        context: Context,
        searches: List<SavedSearch>,
    ): List<SavedSearch> {
        val clean = normalizeImported(searches)
        persist(context, clean)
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
        val incoming = normalizeImported(imported)
        if (incoming.isEmpty()) return 0
        val searches = loadRaw(context).toMutableList()
        var added = 0
        for (search in incoming) {
            val index = searches.indexOfFirst {
                sameCondition(it, search)
            }
            if (index >= 0) {
                val current = searches[index]
                searches[index] = current.copy(
                    pinned = current.pinned || search.pinned,
                    useCount = current.useCount + search.useCount,
                    lastUsedAtMillis = maxOf(
                        current.lastUsedAtMillis,
                        search.lastUsedAtMillis,
                    ),
                )
            } else if (searches.size < MAX_SAVED) {
                val idTaken = searches.any { it.id == search.id }
                searches.add(
                    if (idTaken) {
                        search.copy(
                            id = "s" + UUID.randomUUID().toString()
                                .replace("-", ""),
                        )
                    } else {
                        search
                    },
                )
                added++
            }
        }
        persist(context, searches)
        return added
    }

    private fun normalizeImported(
        searches: List<SavedSearch>,
    ): List<SavedSearch> {
        val result = ArrayList<SavedSearch>()
        for (search in searches) {
            val clean = search.copy(
                id = search.id.trim().ifBlank {
                    "s" + UUID.randomUUID().toString().replace("-", "")
                },
                name = search.name.trim().take(MAX_NAME),
                query = search.query.trim().take(MAX_QUERY),
                filter = normalizeFilter(search.filter),
                category = search.category?.trim()
                    ?.takeIf { it.isNotEmpty() },
                sort = search.sort?.trim()?.takeIf { it.isNotEmpty() },
                useCount = search.useCount.coerceAtLeast(0),
            )
            if (!clean.isMeaningful) continue
            if (result.any { sameCondition(it, clean) }) continue
            result.add(
                clean.copy(
                    name = clean.name.ifBlank { clean.summary() }
                        .take(MAX_NAME),
                ),
            )
            if (result.size >= MAX_SAVED) break
        }
        return result
    }

    /** Saved searches as a JSON array, for backup export. */
    fun exportJsonArray(context: Context): JSONArray {
        val arr = JSONArray()
        for (search in list(context)) arr.put(searchToJson(search))
        return arr
    }

    /** Parse a saved-searches JSON array (backup import). */
    fun parseJsonArray(arr: JSONArray?): List<SavedSearch> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.let { searchFromJson(it) }
        }
    }
}
