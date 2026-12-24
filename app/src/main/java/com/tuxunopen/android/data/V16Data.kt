package com.tuxunopen.android.data

import java.util.Arrays

import androidx.compose.runtime.Immutable
import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

/**
 * v1.6.0 data layer: installed-app health check, local-only
 * recommendation engine, download traffic statistics/export and
 * per-category ranking boards.
 *
 * Everything here is computed on-device from the catalog plus the
 * user's own local signals (favorites, personal ratings, what is
 * installed). Nothing is uploaded and no signal leaves the phone;
 * the only new persisted state is the download traffic log, which
 * rides along in the whole-store backup (see SettingsBackup).
 * Health / recommendation / ranking results are derived data, so
 * they need no storage and no backup section of their own.
 */

/**
 * Whole days between the date head of [iso] (local midnight)
 * and [nowMillis], floored at 0; null when the date is not a
 * real calendar date. Parsing itself lives in CatalogDate.kt
 * ([parseCatalogDateMillis]) so every surface agrees on what
 * a valid catalog date is.
 */
private inline fun publishedAgeDays(
    iso: String?,
    nowMillis: Long = nowMillisEntry(),
): Long? {
    val localMidnight = parseCatalogDateMillisEntry(iso)
        ?: return null
    return ((nowMillis - localMidnight) / 86_400_000L)
        .coerceAtLeastEntry(0L)
}

/** Median of positive values, 0 when there is nothing to measure. */
private inline fun medianPositive(
    values: LongArray,
    count: Int,
): Long {
    // Perf (v10.45.0): sizes used to be boxed
    // into lists (overall plus one per
    // category) just to median them. Compact
    // the positives and sort in place in the
    // caller's array instead; the median is
    // identical. The array is scratch: its
    // first [count] slots are rearranged.
    var kept = 0
    for (i in 0 until count) {
        val value = values[i]
        if (value > 0) {
            values[kept] = value
            kept++
        }
    }
    if (kept == 0) return 0L
    Arrays.sort(values, 0, kept)
    val mid = kept / 2
    return if (kept % 2 == 1) {
        values[mid]
    } else {
        (values[mid - 1] + values[mid]) / 2
    }
}

// ---------------------------------------------------------------------
// 应用健康体检 (installed-app health check)
// ---------------------------------------------------------------------

/** How much an issue wants the user's attention, worst first. */
enum class AppHealthSeverity(val id: String, val label: String) {
    URGENT("urgent", "要处理"),
    ATTENTION("attention", "留意一下"),
    NOTICE("notice", "知道就行"),
}

/** The kinds of problem the health check can find. */
enum class AppHealthIssueKind(val id: String, val label: String) {
    UPDATE_OVERDUE("update-overdue", "有新版很久没更新"),
    UPDATE_AVAILABLE("update-available", "有新版可更新"),
    SOURCE_STALE("source-stale", "作者可能停更"),
    LONG_UNUPDATED("long-unupdated", "很久没发新版"),
    HIGH_RISK_PERMISSIONS("high-risk-permissions", "高风险权限"),
    MANY_PERMISSIONS("many-permissions", "权限偏多"),
    OVERSIZED("oversized", "体积异常大"),
    SIZE_MISMATCH("size-mismatch", "体积和目录对不上"),
    LOW_QUALITY("low-quality", "目录质量分偏低"),
}

/** One concrete finding, in plain language, with its next step. */
@Immutable
data class AppHealthIssue(
    val kind: AppHealthIssueKind,
    val severity: AppHealthSeverity,
    val title: String,
    val detail: String,
    val actionLabel: String
)

/**
 * Health of one installed catalog app. [score] is 0..100 (100 =
 * nothing found); it only ever drops for findings listed in
 * [issues], never for unknown facts — an app whose permissions or
 * size could not be read is not punished for our blindness.
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class AppHealthEntry(
    val app: CatalogApp,
    val installed: InstalledInfo,
    val score: Int,
    val issues: List<AppHealthIssue>,
    val highRiskPermissions: List<String>,
    val catalogAgeDays: Long?,
) {
    val isHealthy get() = issues.isEmptyEntry()
    val worstSeverity: AppHealthSeverity?
        get() = issues.minByDirectOrNull { it.severity.ordinalEntry() }?.severity
    val gradeLabel
        get() = when {
            score >= 90 -> "很健康"
            score >= 75 -> "基本健康"
            score >= 55 -> "有点问题"
            else -> "问题较多"
        }
}

/**
 * One-page report over every installed catalog app, worst first so
 * the UI can show problems before the healthy tail.
 */
@Immutable
data class AppHealthReport(
    val entries: List<AppHealthEntry>,
    val checkedAtMillis: Long,
) {
    val checkedCount get() = entries.sizeEntry()
    // Slim (v6.9.0): nine getters each rescanned the entries
    // (the verdict line alone read four of them); one lazy
    // pass now serves them all, numbers unchanged.
    private class Totals {
        var healthy = 0
        var issues = 0
        var urgent = 0
        var update = 0
        var stale = 0
        var permissionRisk = 0
        var oversized = 0
        var scoreSum = 0
        var installedBytes = 0L
    }
    private val totals: Totals by lazy {
        val out = Totals()
        for (entry in entries) {
            if (entry.isHealthy) out.healthy++
            out.issues += entry.issues.sizeEntry()
            if (entry.worstSeverity == SharedAppHealthSeverityUrgent) {
                out.urgent++
            }
            var hasUpdate = false
            var hasStale = false
            var hasOversized = false
            for (issue in entry.issues) {
                when (issue.kind) {
                    AppHealthIssueKind.UPDATE_AVAILABLE,
                    AppHealthIssueKind.UPDATE_OVERDUE -> hasUpdate = true
                    AppHealthIssueKind.SOURCE_STALE,
                    AppHealthIssueKind.LONG_UNUPDATED -> hasStale = true
                    AppHealthIssueKind.OVERSIZED -> hasOversized = true
                    else -> Unit
                }
            }
            if (hasUpdate) out.update++
            if (hasStale) out.stale++
            if (hasOversized) out.oversized++
            if (entry.highRiskPermissions.isNotEmptyEntry()) {
                out.permissionRisk++
            }
            out.scoreSum += entry.score
            out.installedBytes += entry.installed.apkBytes
        }
        out
    }
    val healthyCount get() = totals.healthy
    val problemCount get() = checkedCount - healthyCount
    val issueCount get() = totals.issues
    val urgentCount get() = totals.urgent
    val updateCount get() = totals.update
    val staleCount get() = totals.stale
    val permissionRiskCount get() = totals.permissionRisk
    val oversizedCount get() = totals.oversized
    val averageScore
        get() = if (entries.isEmptyEntry()) {
            100
        } else {
            totals.scoreSum / entries.sizeEntry()
        }
    val totalInstalledBytes get() = totals.installedBytes

    /** One plain-language verdict line for the report header. */
    val verdict
        get() = when {
            checkedCount == 0 ->
                "还没有装目录里的应用，没什么可体检的。"
            problemCount == 0 ->
                "装的 $checkedCount 个应用都挺健康，没发现问题。"
            urgentCount > 0 ->
                "$checkedCount 个应用里有 $urgentCount 个要处理，" +
                    "先看最上面几条。"
            else ->
                "$checkedCount 个应用里 $healthyCount 个很健康，" +
                    "$problemCount 个有点小问题，不急。"
        }

    /** Shareable plain-text report; derived data, safe to export. */
    fun toShareText(): String {
        val sb = StringBuilder()
        sb.appendLineEntry("TuxunOpen 应用健康体检")
        sb.appendLineEntry("体检时间：${formatDateTimeEntry(checkedAtMillis)}")
        sb.appendLineEntry(verdict)
        sb.appendLineEntry(
            "平均健康分 $averageScore，已装安装包合计 " +
                formatSizeEntry(totalInstalledBytes) + "。"
        )
        for (entry in entries) {
            sb.appendLineEntry()
            sb.appendLineEntry(
                "${entry.app.name} ${entry.installed.versionName ?: ""}" +
                    "（${entry.score} 分，${entry.gradeLabel}）"
            )
            if (entry.isHealthy) {
                sb.appendLineEntry("  没发现问题。")
            } else {
                for (issue in entry.issues) {
                    sb.appendLineEntry(
                        "  [${issue.severity.label}] ${issue.title}：" +
                            issue.detail
                    )
                }
            }
        }
        sb.appendLineEntry()
        sb.appendLineEntry("说明：体检只看目录信息和本机已装状态，不上传任何数据。")
        return sb.toStringEntry().trimEndEntry()
    }
}

/**
 * Permissions that can reach private data or control the phone.
 * Kept in the data layer (the detail page has its own richer
 * wording); short names without the android.permission. prefix,
 * same shape as [InstalledInfo.permissions].
 */
private val healthHighRiskPermissions: Set<String> = setOfEntry(
    "ACCESS_BACKGROUND_LOCATION",
    "ACCESS_FINE_LOCATION",
    "RECORD_AUDIO",
    "CAMERA",
    "READ_SMS",
    "SEND_SMS",
    "RECEIVE_SMS",
    "READ_CONTACTS",
    "WRITE_CONTACTS",
    "MANAGE_EXTERNAL_STORAGE",
    "REQUEST_INSTALL_PACKAGES",
    "SYSTEM_ALERT_WINDOW",
    "READ_CALL_LOG",
    "WRITE_CALL_LOG",
    "PROCESS_OUTGOING_CALLS",
    "BIND_ACCESSIBILITY_SERVICE",
    "BIND_DEVICE_ADMIN",
    "QUERY_ALL_PACKAGES"
)

/**
 * Permission-light (v2.8.0 权限克制): the catalog actually
 * recorded permissions, there are at most 12, and none is
 * high-risk. An empty list means "unknown", never light.
 */
internal fun isPermissionLight(app: CatalogApp): Boolean {
    // Perf (v6.66.0): none{} lambda pass; scan
    // directly to a high-risk permission.
    if (app.permissions.isEmptyEntry() ||
        app.permissions.sizeEntry() > 12
    ) {
        return false
    }
    for (permission in app.permissions) {
        if (permission in healthHighRiskPermissions) {
            return false
        }
    }
    return true
}

/**
 * Permissive license (v2.9.0 许可证宽松): MIT / Apache / BSD /
 * ISC / Zlib / Unlicense / CC0 family. An unrecorded or
 * NOASSERTION license never counts as permissive, and copyleft
 * (GPL/AGPL/MPL...) simply is not in this bucket — that says
 * nothing bad about it, it only means changes stay open.
 */
internal inline fun isPermissiveLicense(app: CatalogApp): Boolean {
    // Perf (v6.36.0): no uppercase copy per app;
    // case-insensitive prefix checks, same verdict.
    val id = app.license.trimEntry()
    return id.startsWithEntry("MIT", true) ||
        id.startsWithEntry("APACHE", true) ||
        id.startsWithEntry("BSD", true) ||
        id.startsWithEntry("ISC", true) ||
        id.startsWithEntry("ZLIB", true) ||
        id.startsWithEntry("UNLICENSE", true) ||
        id.startsWithEntry("CC0", true)
}

/** Small-app ceiling (v3.0.0 小体积): under 10 MiB. */
const val SMALL_APP_MAX_BYTES = 10_485_760L

/**
 * Small app (v3.0.0 小体积): in-store download with a recorded
 * package under 10 MiB. An unknown size or an official-external
 * entry never counts as small — the store cannot promise a size
 * it does not know.
 */
internal inline fun isSmallApp(app: CatalogApp): Boolean =
    !app.isExternal && app.apkSize in 1 until SMALL_APP_MAX_BYTES

/** Popular-app floor (v3.1.0 人气高): at least 10k stars. */
const val POPULAR_MIN_STARS = 10_000

/**
 * Popular app (v3.1.0 人气高): the catalog recorded at least
 * 10,000 GitHub stars. An unrecorded star count (F-Droid-only
 * entries) never counts as popular, and popularity says nothing
 * about quality or safety — it only means many people starred it.
 */
internal inline fun isPopularApp(app: CatalogApp): Boolean =
    (app.stars ?: 0L) >= POPULAR_MIN_STARS

/** Screenshot-rich floor (v3.2.0 截图齐全): at least 3 shots. */
private const val SCREENSHOT_RICH_MIN = 3

/**
 * Screenshot-rich app (v3.2.0 截图齐全): the catalog recorded at
 * least three official screenshots, enough to see what the app
 * looks like before installing. Zero to two screenshots never
 * counts as rich — the store does not dress up a thin record.
 */
internal fun isScreenshotRich(app: CatalogApp): Boolean =
    app.screenshots.sizeEntry() >= SCREENSHOT_RICH_MIN

/** Description-rich floor (v3.3.0 介绍清楚): at least 60 chars. */
private const val DESCRIPTION_RICH_MIN_CHARS = 60

/**
 * Description-rich app (v3.3.0 介绍清楚): the catalog recorded a
 * description of at least 60 characters after trimming, enough
 * to know what the app does before installing. A short or empty
 * intro never counts as rich — the store does not dress up a
 * thin record, and a short intro says nothing about quality.
 */
internal fun isDescriptionRich(app: CatalogApp): Boolean {
    // Perf (v6.36.0): trim() copied the whole long
    // description just to measure it, per app on the
    // home pass. Scan the ends instead; same length.
    val text = app.description
    var start = 0
    var end = text.lengthEntry()
    while (start < end && text[start].isWhitespaceEntry()) {
        start++
    }
    while (end > start && text[end - 1].isWhitespaceEntry()) {
        end--
    }
    return end - start >= DESCRIPTION_RICH_MIN_CHARS
}

/**
 * Profile-complete app (v3.3.0 资料齐全): official icon, at
 * least one official screenshot, a known license and a
 * non-blank intro are all recorded. Missing any one of the
 * four never counts as complete — the store does not dress
 * up a thin record.
 */
internal fun isProfileComplete(app: CatalogApp): Boolean =
    !app.iconUrl.isNullOrBlankEntry() &&
        app.screenshots.isNotEmptyEntry() &&
        !licenseUnknown(app) &&
        app.description.isNotBlankEntry()

/** True when the catalog recorded no usable license id. */
private inline fun licenseUnknown(app: CatalogApp): Boolean {
    val id = app.license.trimEntry()
    return id.isEmptyEntry() ||
        id.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true)
}

/**
 * Package-name shape check (v2.9.0 external-jump audit):
 * catalog data must never reach an uninstall/settings intent
 * raw. Real package names are dot-separated identifiers.
 */
fun isValidPackageName(name: String): Boolean {
    // Perf (v6.66.0): split('.') ran twice and
    // all{} lambda passes copied; scan the name
    // once, part by part. Same verdict.
    if (name.lengthEntry() !in 3..255) return false
    var parts = 0
    var partStart = 0
    while (true) {
        val dot = name.indexOfEntry('.', partStart)
        val partEnd = if (dot < 0) name.lengthEntry() else dot
        if (partEnd == partStart) return false
        val first = name[partStart]
        if (!first.isLetter() && first != '_') return false
        for (i in partStart until partEnd) {
            val ch = name[i]
            if (!ch.isLetterOrDigitEntry() && ch != '_') {
                return false
            }
        }
        parts++
        if (dot < 0) break
        partStart = dot + 1
    }
    return parts >= 2
}

/** Days after which a pending update counts as long overdue. */
private const val HEALTH_UPDATE_OVERDUE_DAYS = 90L

/** Days without a release before "很久没发新版" is raised. */
private const val HEALTH_LONG_UNUPDATED_DAYS = 365L

/** Permission count at/above which an app is "权限偏多". */
private const val HEALTH_MANY_PERMISSIONS = 25

internal object AppHealthCheck {
    /**
     * Check every app in [apps] that is installed. [installed] is
     * keyed by catalog app id (see [installedById]); apps missing
     * from the map are simply not installed and are skipped, never
     * reported as problems. Pure given [nowMillis].
     */
    fun check(
        apps: List<CatalogApp>,
        installed: Map<String, InstalledInfo>,
        nowMillis: Long = nowMillisEntry(),
    ): AppHealthReport {
        // Perf (v6.42.0): one pass collects the positive
        // sizes overall and per category (the median only
        // ever looked at positive sizes); a category with
        // none still falls back to the overall median.
        // Perf (v10.45.0): one scratch LongArray
        // serves the overall median and then each
        // category's (a handful of categories, so
        // rescanning per category is trivial);
        // no boxed size lists, no map of lists.
        // Same medians, same fallback.
        val sizes = longArrayEntry(apps.sizeEntry())
        var sizeCount = 0
        val categories = arrayListEntry<String>(8)
        for (app in apps) {
            if (app.apkSize > 0) {
                sizes[sizeCount] = app.apkSize
                sizeCount++
                if (app.category !in categories) {
                    categories.addEntry(app.category)
                }
            }
        }
        val overallMedian =
            medianPositiveEntry(sizes, sizeCount)
        val categoryMedian =
            hashMapEntry<String, Long>(categories.sizeEntry() * 2)
        for (category in categories) {
            var count = 0
            for (app in apps) {
                if (app.category == category &&
                    app.apkSize > 0
                ) {
                    sizes[count] = app.apkSize
                    count++
                }
            }
            categoryMedian[category] =
                medianPositiveEntry(sizes, count)
        }
        // Perf (v6.61.0): mapNotNull + sortedWith
        // built two lists; collect once, sort in
        // place. Same report order.
        val entries = arrayListEntry<AppHealthEntry>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            val info = installed[app.id] ?: continue
            entries.addEntry(
                checkOne(
                    app,
                    info,
                    medianBytes = categoryMedian[app.category]
                        ?.takeIfEntry { it > 0 } ?: overallMedian,
                    nowMillis = nowMillis,
                )
            )
        }
        entries.sortWithEntry(
            healthEntryComparator
        )
        return AppHealthReport(entries, nowMillis)
    }

    /** Installed state for [apps], keyed by catalog app id. */
    internal fun installedById(
        context: Context,
        apps: List<CatalogApp>,
    ): Map<String, InstalledInfo> {
        val result = linkedHashMapEntry<String, InstalledInfo>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
        for (app in apps) {
            val info = InstalledApps.infoInstalledAppsEntry(context, app.packageName)
            if (info != null) result[app.id] = info
        }
        return result
    }

    private inline fun checkOne(
        app: CatalogApp,
        info: InstalledInfo,
        medianBytes: Long,
        nowMillis: Long,
    ): AppHealthEntry {
        val issues = arrayListEntry<AppHealthIssue>()
        var score = 100
        val ageDays = publishedAgeDaysEntry(app.publishedAt, nowMillis)

        // 过期: a newer catalog version exists.
        if (hasUpdateEntry(app, info)) {
            val overdue = ageDays != null &&
                ageDays >= HEALTH_UPDATE_OVERDUE_DAYS
            if (overdue) {
                score -= 25
                issues.addEntry(
                    appHealthIssueEntry(
                        kind = AppHealthIssueKind.UPDATE_OVERDUE,
                        severity = SharedAppHealthSeverityUrgent,
                        title = "有新版很久没更新",
                        detail = "目录里已经是 ${app.version}，" +
                            "发布于 ${formatDateEntry(app.publishedAt)}，" +
                            "你装的还是 ${info.versionName ?: "旧版"}。" +
                            "拖太久可能错过安全修复。",
                        actionLabel = "去更新",
                    )
                )
            } else {
                score -= 12
                issues.addEntry(
                    appHealthIssueEntry(
                        kind = AppHealthIssueKind.UPDATE_AVAILABLE,
                        severity = SharedAppHealthSeverityAttention,
                        title = "有新版可更新",
                        detail = "目录里是 ${app.version}，" +
                            "你装的是 ${info.versionName ?: "旧版"}。",
                        actionLabel = "去更新",
                    )
                )
            }
        }

        // 停更: crawler stale flag, or no release for a long time.
        if (app.stale) {
            score -= 18
            issues.addEntry(
                appHealthIssueEntry(
                    kind = AppHealthIssueKind.SOURCE_STALE,
                    severity = SharedAppHealthSeverityAttention,
                    title = "作者可能已经停更",
                    detail = "目录标记这个应用长期没有维护。" +
                        "还能用，但别指望它修问题或适配新系统。",
                    actionLabel = "看看替代品",
                )
            )
        } else if (ageDays != null &&
            ageDays >= HEALTH_LONG_UNUPDATED_DAYS
        ) {
            score -= 10
            issues.addEntry(
                appHealthIssueEntry(
                    kind = AppHealthIssueKind.LONG_UNUPDATED,
                    severity = SharedAppHealthSeverityNotice,
                    title = "很久没发新版",
                    detail = "上次发布是 ${formatDateEntry(app.publishedAt)}" +
                        "（${formatAgeEntry(app.publishedAt)}）。" +
                        "不一定是停更，也可能只是很稳定。",
                    actionLabel = "看看详情",
                )
            )
        }

        // 权限风险: real declared permissions of the installed app.
        // Perf (v6.60.0): filter + distinct + sorted
        // built three lists; collect deduped in one pass
        // and sort in place. Same permissions and score.
        val highRisk = arrayListEntry<String>(info.permissions.sizeEntry())
        val seenRisk = hashSetEntry<String>(info.permissions.sizeEntry() * 2)
        for (permission in info.permissions) {
            if (permission in healthHighRiskPermissions &&
                seenRisk.addEntry(permission)
            ) {
                highRisk.addEntry(permission)
            }
        }
        highRisk.sortEntry()
        if (highRisk.isNotEmptyEntry()) {
            score -= minEntry(24, 6 + highRisk.sizeEntry() * 4)
            issues.addEntry(
                appHealthIssueEntry(
                    kind = AppHealthIssueKind.HIGH_RISK_PERMISSIONS,
                    severity = if (highRisk.sizeEntry() >= 3) {
                        SharedAppHealthSeverityUrgent
                    } else {
                        SharedAppHealthSeverityAttention
                    },
                    title = "有 ${highRisk.sizeEntry()} 项高风险权限",
                    detail = "包括 ${highRisk.joinEntry("、")}。" +
                        "想想这个应用的功能到底需不需要这些权限，" +
                        "不需要的可以在系统设置里关掉。",
                    actionLabel = "看权限解读",
                )
            )
        }
        if (info.permissions.sizeEntry() >= HEALTH_MANY_PERMISSIONS) {
            score -= 6
            issues.addEntry(
                appHealthIssueEntry(
                    kind = AppHealthIssueKind.MANY_PERMISSIONS,
                    severity = SharedAppHealthSeverityNotice,
                    title = "权限偏多（${info.permissions.sizeEntry()} 项）",
                    detail = "声明的权限比一般应用多，" +
                        "可以在详情页逐项看都是干什么的。",
                    actionLabel = "看权限解读",
                )
            )
        }

        // 体积异常: against the category median and the catalog size.
        val installedBytes = info.apkBytes
        if (installedBytes > 0 && medianBytes > 0) {
            val ratio = installedBytes.toDoubleEntry() / medianBytes
            if (ratio >= 6.0 && installedBytes >= 50L * 1024 * 1024) {
                score -= 12
                issues.addEntry(
                    appHealthIssueEntry(
                        kind = AppHealthIssueKind.OVERSIZED,
                        severity = SharedAppHealthSeverityAttention,
                        title = "体积异常大",
                        detail = "安装包 ${formatSizeEntry(installedBytes)}，" +
                            "是「${app.category}」分类中位体积的" +
                            "约 ${formatFixedEntry(ratio, 1)} 倍。" +
                            "空间紧张时可以考虑同类小体积替代。",
                        actionLabel = "看看替代品",
                    )
                )
            } else if (ratio >= 3.0 &&
                installedBytes >= 50L * 1024 * 1024
            ) {
                score -= 6
                issues.addEntry(
                    appHealthIssueEntry(
                        kind = AppHealthIssueKind.OVERSIZED,
                        severity = SharedAppHealthSeverityNotice,
                        title = "体积偏大",
                        detail = "安装包 ${formatSizeEntry(installedBytes)}，" +
                            "是「${app.category}」分类中位体积的" +
                            "约 ${formatFixedEntry(ratio, 1)} 倍。",
                        actionLabel = "看看详情",
                    )
                )
            }
        }
        if (installedBytes > 0 && app.apkSize > 0) {
            val sizeRatio = installedBytes.toDoubleEntry() / app.apkSize
            if (sizeRatio >= 2.0 || sizeRatio <= 0.4) {
                score -= 4
                issues.addEntry(
                    appHealthIssueEntry(
                        kind = AppHealthIssueKind.SIZE_MISMATCH,
                        severity = SharedAppHealthSeverityNotice,
                        title = "体积和目录对不上",
                        detail = "本机安装包 ${formatSizeEntry(installedBytes)}，" +
                            "目录里最新版是 ${formatSizeEntry(app.apkSize)}。" +
                            "可能是版本不同或分包不同，更新后一般就对上了。",
                        actionLabel = "去更新",
                    )
                )
            }
        }

        // 目录质量分: only when the crawler actually scored it.
        if (app.quality in 0..39) {
            score -= 8
            issues.addEntry(
                appHealthIssueEntry(
                    kind = AppHealthIssueKind.LOW_QUALITY,
                    severity = SharedAppHealthSeverityNotice,
                    title = "目录质量分偏低（${app.quality} 分）",
                    detail = "介绍、截图、维护状态等方面有缺口，" +
                        "用之前多留意一点。",
                    actionLabel = "看看详情",
                )
            )
        }

        // Perf (v6.61.0): sort the issue list in
        // place instead of copying it.
        issues.sortWithEntry(
            healthIssueComparator
        )
        val sortedIssues = issues
        return AppHealthEntry(
            app,
            installed = info,
            score = score.coerceInEntry(0, 100),
            issues = sortedIssues,
            highRiskPermissions = highRisk,
            catalogAgeDays = ageDays
        )
    }
}

// ---------------------------------------------------------------------
// 本地智能推荐 (local recommendation engine)
// ---------------------------------------------------------------------

/**
 * The user's own on-device taste signals. All ids are catalog app
 * ids; [ratings] is the personal 1..5 score (0/absent = unrated).
 * Nothing here is ever sent anywhere — the engine is pure math
 * over these sets plus catalog facts.
 */
@Immutable
data class RecommendationSignals(
    val favoriteIds: Set<String> = emptySetEntry(),
    val ratings: Map<String, Int> = emptyMapEntry(),
    val installedIds: Set<String> = emptySetEntry(),
    val recentlyViewedIds: List<String> = emptyListEntry(),
    // recommend-hide (v10.372.0): apps the
    // user hid from recommendations; the
    // engine skips them as candidates and
    // the taste profile ignores them.
    val hiddenIds: Set<String> = emptySetEntry(),
) {
    val isColdStart: Boolean
        get() {
            // Perf (v6.66.0): none{} lambda pass;
            // scan directly to a rating.
            if (favoriteIds.isNotEmptyEntry() ||
                installedIds.isNotEmptyEntry()
            ) {
                return false
            }
            for (rating in ratings.valuesEntry()) {
                if (rating in 1..5) return false
            }
            return true
        }
}

/** Why an app was recommended; [text] is ready to show as-is. */
enum class RecommendationReasonKind(val id: String) {
    FAVORITE_CATEGORY("favorite-category"),
    INSTALLED_CATEGORY("installed-category"),
    HIGH_RATED_CATEGORY("high-rated-category"),
    SAME_AUTHOR("same-author"),
    SAME_LICENSE("same-license"),
    RECENTLY_VIEWED_CATEGORY("recently-viewed-category"),
    FEATURED("featured"),
    HIGH_QUALITY("high-quality"),
    ACTIVE("active"),
    POPULAR("popular"),
    COLD_START("cold-start"),
}

@Immutable
data class RecommendationReason(
    val kind: RecommendationReasonKind,
    val text: String,
    val weight: Int
)

/** One recommended app with its score and human-readable reasons. */
@Immutable
data class AppRecommendation(
    val app: CatalogApp,
    val score: Int,
    val reasons: List<RecommendationReason>,
) {
    val primaryReason
        get() = reasons.firstDirectOrNull()?.text ?: "目录里口碑不错的应用"
}

/** What the engine learned about the user's taste, for display. */
@Immutable
data class TasteProfile(
    val topCategories: List<Pair<String, Int>>,
    val topAuthors: List<Pair<String, Int>>,
    val favoriteCount: Int,
    val ratedCount: Int,
    val highRatedCount: Int,
    val installedCount: Int,
    val isColdStart: Boolean,
) {
    val summary
        get() = if (isColdStart) {
            "还不了解你的口味，先按质量和活跃度推荐。" +
                "收藏或给应用打分后，推荐会越来越对味。"
        } else {
            val cats = topCategories.takeEntry(3)
                .joinEntry("、") { it.firstEntry() }
            "根据你的 $favoriteCount 个收藏、$ratedCount 个评分" +
                "和 $installedCount 个已装应用推算，" +
                "你偏爱：$cats。全程在本机计算，不上传。"
        }
}

@Immutable
data class RecommendationResult(
    val items: List<AppRecommendation>,
    val profile: TasteProfile
)

object LocalRecommendationEngine {
    /**
     * Rank catalog apps the user does not have yet. Installed and
     * favorited apps are excluded (they are the signal, not the
     * answer), apps the user rated 1-2 stars are excluded outright,
     * and stale apps are demoted but never hidden. Category
     * affinity comes from favorites (strongest), 4-5 star ratings
     * and installed apps; author/license affinity breaks ties.
     * A per-category cap keeps one category from flooding the list,
     * then a fill pass uses any leftovers. Deterministic: equal
     * scores fall back to quality, stars, name, id. Pure given
     * [nowMillis].
     */
    // Perf (v10.21.0): recommend() and
    // tasteProfile() each built a whole-catalog
    // id index only to look up the signal ids
    // (favorites / ratings / installed / recent).
    // One helper collects just those ids (later
    // duplicate id still wins); rankings, reasons
    // and profile numbers are unchanged.
    private inline fun signalApps(
        apps: List<CatalogApp>,
        signals: RecommendationSignals,
    ): Map<String, CatalogApp> {
        val wanted = hashSetEntry<String>(
            (signals.favoriteIds.sizeEntry() +
                signals.ratings.sizeEntry() +
                signals.installedIds.sizeEntry() +
                signals.recentlyViewedIds.sizeEntry()) * 2
        )
        wanted.addAllEntry(signals.favoriteIds)
        wanted.addAllEntry(signals.ratings.keysEntry())
        wanted.addAllEntry(signals.installedIds)
        wanted.addAllEntry(signals.recentlyViewedIds)
        val byId = linkedHashMapEntry<String, CatalogApp>(
            wanted.sizeEntry() * 2
        )
        for (app in apps) {
            if (app.id in wanted) byId[app.id] = app
        }
        return byId
    }

    internal fun recommend(
        apps: List<CatalogApp>,
        signals: RecommendationSignals,
        limit: Int = 10,
        nowMillis: Long = nowMillisEntry(),
    ): RecommendationResult {
        val profile = tasteProfile(apps, signals)
        if (limit <= 0 || apps.isEmptyEntry()) {
            return recommendationResultEntry(emptyListEntry(), profile)
        }
        val byId = signalApps(apps, signals)

        // Affinity tallies, with the raw counts kept for reasons.
        val categoryWeight = hashMapEntry<String, Int>()
        val categoryFavorites = hashMapEntry<String, Int>()
        val categoryInstalled = hashMapEntry<String, Int>()
        val categoryHighRated = hashMapEntry<String, Int>()
        val authorWeight = hashMapEntry<String, Int>()
        val authorLiked = hashMapEntry<String, Int>()
        val licenseWeight = hashMapEntry<String, Int>((signals.favoriteIds.sizeEntry() * 2).coerceAtMostEntry(512))

        fun bump(map: HashMap<String, Int>, key: String, by: Int) {
            if (key.isNotBlankEntry()) map[key] = (map[key] ?: 0) + by
        }

        for (id in signals.favoriteIds) {
            val app = byId[id] ?: continue
            bump(categoryWeight, app.category, 30)
            bump(categoryFavorites, app.category, 1)
            bump(authorWeight, app.author, 18)
            bump(authorLiked, app.author, 1)
            bump(licenseWeight, app.license, 4)
        }
        for ((id, rating) in signals.ratings) {
            if (rating !in 1..5) continue
            val app = byId[id] ?: continue
            when {
                rating >= 4 -> {
                    bump(categoryWeight, app.category, (rating - 3) * 16)
                    bump(categoryHighRated, app.category, 1)
                    bump(authorWeight, app.author, (rating - 3) * 10)
                    bump(authorLiked, app.author, 1)
                    bump(licenseWeight, app.license, 3)
                }
                rating == 3 -> bump(categoryWeight, app.category, 4)
                else -> {
                    // Disliked: push its category/author down.
                    bump(categoryWeight, app.category, -18)
                    bump(authorWeight, app.author, -14)
                }
            }
        }
        for (id in signals.installedIds) {
            val app = byId[id] ?: continue
            bump(categoryWeight, app.category, 14)
            bump(categoryInstalled, app.category, 1)
            bump(authorWeight, app.author, 6)
        }
        // Perf (v6.65.0): mapNotNull + toSet copied
        // twice; fill the set directly.
        val recentCategories = linkedHashSetEntry<String>(signals.recentlyViewedIds.sizeEntry() * 2)
        for (id in signals.recentlyViewedIds) {
            val category = byId[id]?.category
            if (category != null) {
                recentCategories.addEntry(category)
            }
        }

        val scored = arrayListEntry<AppRecommendation>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            if (app.id in signals.installedIds) continue
            if (app.id in signals.favoriteIds) continue
            // recommend-hide (v10.372.0)
            if (app.id in signals.hiddenIds) continue
            val ownRating = signals.ratings[app.id] ?: 0
            if (ownRating in 1..2) continue

            var score = 0
            val reasons = arrayListEntry<RecommendationReason>()

            val catWeight = categoryWeight[app.category] ?: 0
            if (catWeight > 0) {
                score += catWeight
                val favs = categoryFavorites[app.category] ?: 0
                val inst = categoryInstalled[app.category] ?: 0
                val high = categoryHighRated[app.category] ?: 0
                val parts = arrayListEntry<String>()
                if (favs > 0) parts.addEntry("收藏了 $favs 个")
                if (high > 0) parts.addEntry("给 $high 个打了高分")
                if (inst > 0) parts.addEntry("装了 $inst 个")
                reasons.addEntry(
                    recommendationReasonEntry(
                        kind = when {
                            favs > 0 ->
                                RecommendationReasonKind.FAVORITE_CATEGORY
                            high > 0 ->
                                RecommendationReasonKind.HIGH_RATED_CATEGORY
                            else ->
                                RecommendationReasonKind.INSTALLED_CATEGORY
                        },
                        text = "你${parts.joinEntry("、")}" +
                            "「${app.category}」应用",
                        weight = catWeight,
                    )
                )
            } else if (catWeight < 0) {
                score += catWeight
            }

            val authWeight = authorWeight[app.author] ?: 0
            if (authWeight > 0) {
                score += authWeight
                reasons.addEntry(
                    recommendationReasonEntry(
                        kind = RecommendationReasonKind.SAME_AUTHOR,
                        text = "和你喜欢的应用是同一个作者" +
                            "（${app.author}）",
                        weight = authWeight,
                    )
                )
            } else if (authWeight < 0) {
                score += authWeight
            }

            val licWeight = licenseWeight[app.license] ?: 0
            if (licWeight > 0 && app.license.isNotBlankEntry()) {
                score += licWeight
                reasons.addEntry(
                    recommendationReasonEntry(
                        kind = RecommendationReasonKind.SAME_LICENSE,
                        text = "和你收藏的应用同为 ${app.license} 许可证",
                        weight = licWeight,
                    )
                )
            }

            if (app.category in recentCategories && catWeight == 0) {
                score += 5
                reasons.addEntry(
                    recommendationReasonEntry(
                        kind = RecommendationReasonKind
                            .RECENTLY_VIEWED_CATEGORY,
                        text = "你最近在看「${app.category}」应用",
                        weight = 5,
                    )
                )
            }

            // Catalog-quality signals, so cold start still ranks well
            // and taste ties break toward better-maintained apps.
            if (app.featured) {
                score += 12
                reasons.addEntry(
                    recommendationReasonEntry(
                        RecommendationReasonKind.FEATURED,
                        "商店精选推荐",
                        12,
                    )
                )
            }
            if (app.quality >= 80) {
                score += 10
                reasons.addEntry(
                    recommendationReasonEntry(
                        RecommendationReasonKind.HIGH_QUALITY,
                        "目录质量分 ${app.quality}，资料和维护都靠谱",
                        10,
                    )
                )
            } else if (app.quality in 60..79) {
                score += 5
            } else if (app.quality in 0..39) {
                score -= 8
            }
            val activity = catalogActivityScoreEntry(app, nowMillis)
            score += activity / 5
            if (activity >= 70) {
                reasons.addEntry(
                    recommendationReasonEntry(
                        RecommendationReasonKind.ACTIVE,
                        "更新活跃，最近还在发新版",
                        activity / 5,
                    )
                )
            }
            val stars = app.stars ?: 0L
            if (stars >= 10_000) {
                score += 6
                reasons.addEntry(
                    recommendationReasonEntry(
                        RecommendationReasonKind.POPULAR,
                        "在 GitHub 有 ${formatStarsEntry(stars)} 星，很多人用",
                        6,
                    )
                )
            } else if (stars >= 1_000) {
                score += 3
            }
            if (app.stale) score -= 20
            if (app.isExternal) score -= 4

            if (reasons.isEmptyEntry()) {
                reasons.addEntry(
                    recommendationReasonEntry(
                        RecommendationReasonKind.COLD_START,
                        if (profile.isColdStart) {
                            "先按质量和活跃度给你推的"
                        } else {
                            "目录里质量和活跃度都不错"
                        },
                        0,
                    )
                )
            }
            reasons.sortByIntDescendingEntry { it.weight }
            scored.addEntry(AppRecommendation(app, score, reasons))
        }

        // Perf (v6.61.0): scored is already our own
        // list; sort it in place. Same ranking.
        scored.sortWithEntry(
            recommendationComparator
        )
        val ranked = scored

        // Diversity cap, then fill from the leftovers in rank order.
        val perCategoryCap = maxEntry(2, (limit + 2) / 3)
        val picked = arrayListEntry<AppRecommendation>(ranked.sizeEntry())
        val perCategory = hashMapEntry<String, Int>((ranked.sizeEntry() * 2).coerceAtMostEntry(512))
        for (item in ranked) {
            if (picked.sizeEntry() >= limit) break
            val used = perCategory[item.app.category] ?: 0
            if (used >= perCategoryCap) continue
            perCategory[item.app.category] = used + 1
            picked.addEntry(item)
        }
        if (picked.sizeEntry() < limit) {
            // Perf (v6.61.0): build the id set
            // directly, no intermediate list.
            val pickedIds = hashSetEntry<String>(picked.sizeEntry())
            for (item in picked) pickedIds.addEntry(item.app.id)
            for (item in ranked) {
                if (picked.sizeEntry() >= limit) break
                if (item.app.id !in pickedIds) picked.addEntry(item)
            }
        }
        return recommendationResultEntry(picked, profile)
    }

    /** Taste summary from the same signals the engine ranks with. */
    private fun tasteProfile(
        apps: List<CatalogApp>,
        signals: RecommendationSignals,
    ): TasteProfile {
        val byId = signalApps(apps, signals)
        val categoryScore = hashMapEntry<String, Int>()
        val authorScore = hashMapEntry<String, Int>()
        fun bump(map: HashMap<String, Int>, key: String, by: Int) {
            if (key.isNotBlankEntry()) map[key] = (map[key] ?: 0) + by
        }
        // Perf (v6.49.0): favorite/installed counts
        // used to rescan both id lists after these
        // loops; they ride along now (duplicate ids
        // still count per occurrence, as before).
        var favoriteCount = 0
        for (id in signals.favoriteIds) {
            val app = byId[id] ?: continue
            favoriteCount++
            bump(categoryScore, app.category, 3)
            bump(authorScore, app.author, 2)
        }
        for ((id, rating) in signals.ratings) {
            if (rating !in 4..5) continue
            val app = byId[id] ?: continue
            bump(categoryScore, app.category, rating - 2)
            bump(authorScore, app.author, rating - 3)
        }
        var installedCount = 0
        for (id in signals.installedIds) {
            val app = byId[id] ?: continue
            installedCount++
            bump(categoryScore, app.category, 1)
        }
        // Perf (v6.49.0): rated and high-rated counts
        // each scanned the ratings table; one pass now.
        var ratedCount = 0
        var highRatedCount = 0
        for (rating in signals.ratings.valuesEntry()) {
            if (rating in 1..5) ratedCount++
            if (rating >= 4) highRatedCount++
        }
        val tail = countPairTailComparator
        // Perf (v6.61.0): map + sortedWith copied both
        // rankings; build pairs directly, sort in place.
        fun rankedPairs(
            scores: HashMap<String, Int>,
        ): List<Pair<String, Int>> {
            val pairs = arrayListEntry<Pair<String, Int>>(
                scores.sizeEntry()
            )
            for ((key, value) in scores) pairs.addEntry(key to value)
            pairs.sortWithEntry(tail)
            return pairs
        }
        return TasteProfile(
            topCategories = rankedPairs(categoryScore),
            topAuthors = rankedPairs(authorScore),
            favoriteCount = favoriteCount,
            ratedCount = ratedCount,
            highRatedCount = highRatedCount,
            installedCount = installedCount,
            isColdStart = signals.isColdStart
        )
    }

}

// ---------------------------------------------------------------------
// 下载流量统计与导出 (download traffic statistics & export)
// ---------------------------------------------------------------------

/**
 * Network the download ran on, sampled when the transfer ended.
 * A download that switched networks mid-way is attributed to the
 * network it finished on, and protocol overhead is not counted,
 * so per-network totals are an estimate — say so in the UI
 * ([DownloadTrafficStore.ESTIMATE_NOTICE]).
 */
enum class TrafficNetworkKind(val id: String, val label: String) {
    WIFI("wifi", "Wi-Fi"),
    MOBILE("mobile", "移动数据"),
    ETHERNET("ethernet", "有线网络"),
    VPN("vpn", "VPN"),
    UNKNOWN("unknown", "未知网络"),
    ;

    companion object {
        internal fun fromId(id: String?): TrafficNetworkKind {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseEntry()
            return entries.firstEntry {
                it.id == wanted
            } ?: UNKNOWN
        }
    }
}

/**
 * One finished (or failed/cancelled) transfer's real payload
 * bytes: bytes actually fetched over the network in that session,
 * resumed bytes from an earlier session not double-counted.
 */
@Immutable
data class DownloadTrafficEntry(
    val appId: String,
    val appName: String,
    val version: String,
    val timeMillis: Long,
    val bytes: Long,
    val networkKind: TrafficNetworkKind,
    val ok: Boolean
)

/** One labelled slice of a traffic breakdown (app / day / network). */
@Immutable
data class TrafficBucket(
    val label: String,
    val bytes: Long,
    val count: Int
)

@Immutable
data class DownloadTrafficStats(
    val totalBytes: Long,
    val totalCount: Int,
    val successCount: Int,
    val successBytes: Long,
    val failedBytes: Long,
    val wifiBytes: Long,
    val mobileBytes: Long,
    val ethernetBytes: Long,
    val vpnBytes: Long,
    val unknownBytes: Long,
    val todayBytes: Long,
    val last7DaysBytes: Long,
    val last30DaysBytes: Long,
    val averageBytes: Long,
    val largest: DownloadTrafficEntry?,
    val byNetwork: List<TrafficBucket>,
    val byApp: List<TrafficBucket>,
    // traffic-top-rest (v10.491.0):
    // distinct app names behind byApp
    // before the top-10 trim, so the
    // board can state shown vs total
    // and the remainder aggregate.
    val byAppTotalCount: Int,
    val byDay: List<TrafficBucket>,
) {
    val isEmpty get() = totalCount == 0

    /** One plain-language summary line, estimate caveat included. */
    val summary
        get() = if (isEmpty) {
            "还没有下载流量记录，下载一次应用后这里就会有统计。"
        } else {
            trafficSummaryText(
                totalCount,
                formatTrafficSizeEntry(totalBytes),
                formatTrafficSizeEntry(wifiBytes),
                formatTrafficSizeEntry(mobileBytes),
            ) + DownloadTrafficStore.ESTIMATE_NOTICE
        }
}

/** Traffic sizes: 0 is a real measured zero, not "大小未知". */
internal fun formatTrafficSize(bytes: Long): String =
    if (bytes <= 0) "0 B" else formatSizeEntry(bytes)

/** Pure aggregation over traffic entries; [nowMillis] for windows. */
private fun downloadTrafficStats(
    entries: List<DownloadTrafficEntry>,
    nowMillis: Long = nowMillisEntry(),
    topApps: Int = 10,
    dayBuckets: Int = 14,
): DownloadTrafficStats {
    val today = formatCatalogDayEntry(nowMillis)
    val byDayMap = linkedHashMapEntry<String, TrafficBucket>()
    // Oldest first so a bar chart reads left-to-right in time.
    // Perf (v6.83.0): one Calendar reset per offset instead
    // of a fresh getInstance() per bucket; same labels.
    val cal = sharedCalendarEntry()
    for (offset in dayBuckets - 1 downTo 0) {
        cal.timeInMillis = nowMillis
        cal.addEntry(Calendar.DAY_OF_YEAR, -offset)
        val label = formatCatalogDayEntry(cal.timeInMillis)
        byDayMap[label] = trafficBucketEntry(label, 0L, 0)
    }
    // Slim (v6.3.0): totals, success/failure, per-network,
    // today/7d/30d windows and the largest entry used to be
    // a dozen filter+sumOf passes; one accumulating pass
    // now computes them all (values unchanged).
    var totalBytes = 0L
    var successCount = 0
    var successBytes = 0L
    var failedBytes = 0L
    var todayBytes = 0L
    var last7DaysBytes = 0L
    var last30DaysBytes = 0L
    var largest: DownloadTrafficEntry? = null
    val networkBytes =
        longArrayEntry(TrafficNetworkKind.entries.sizeEntry())
    val networkCounts =
        intArrayEntry(TrafficNetworkKind.entries.sizeEntry())
    // Perf (v6.42.0): byApp rides along in this pass
    // instead of a groupBy over every entry afterwards.
    val appBuckets = linkedHashMapEntry<String, TrafficBucket>((entries.sizeEntry() * 2).coerceAtMostEntry(512))
    for (entry in entries) {
        val appName = entry.appName.ifBlankDirect { entry.appId }
        val appBucket = appBuckets[appName]
        appBuckets[appName] = trafficBucketEntry(
            appName,
            (appBucket?.bytes ?: 0L) + entry.bytes,
            (appBucket?.count ?: 0) + 1
        )
        totalBytes += entry.bytes
        if (entry.ok) {
            successCount++
            successBytes += entry.bytes
        } else {
            failedBytes += entry.bytes
        }
        networkBytes[entry.networkKind.ordinalEntry()] += entry.bytes
        networkCounts[entry.networkKind.ordinalEntry()]++
        val label = formatCatalogDayEntry(entry.timeMillis)
        if (label == today) todayBytes += entry.bytes
        if (entry.timeMillis >=
            nowMillis - 7L * 86_400_000L
        ) {
            last7DaysBytes += entry.bytes
        }
        if (entry.timeMillis >=
            nowMillis - 30L * 86_400_000L
        ) {
            last30DaysBytes += entry.bytes
        }
        if (largest == null ||
            entry.bytes > largest.bytes
        ) {
            largest = entry
        }
        val bucket = byDayMap[label] ?: continue
        byDayMap[label] = bucket.copy(
            bytes = bucket.bytes + entry.bytes,
            count = bucket.count + 1
        )
    }
    // Perf (v6.61.0): collect, sort in place, trim.
    val byApp = arrayListEntry(appBuckets.valuesEntry())
    byApp.sortWithEntry(
        trafficBucketComparator
    )
    val byAppLimit = topApps.coerceAtLeastEntry(0)
    if (byApp.sizeEntry() > byAppLimit) {
        byApp.clearRangeEntry(byAppLimit, byApp.sizeEntry())
    }
    // Perf (v6.49.0): map built all five buckets,
    // filter and sorted copied again. Collect only
    // the used kinds and sort in place (stable).
    val byNetwork = arrayListEntry<TrafficBucket>(TrafficNetworkKind.entries.sizeEntry())
    for (kind in TrafficNetworkKind.entries) {
        val count = networkCounts[kind.ordinalEntry()]
        if (count > 0) {
            byNetwork.addEntry(
                trafficBucketEntry(
                    label = kind.label,
                    bytes = networkBytes[kind.ordinalEntry()],
                    count = count,
                )
            )
        }
    }
    byNetwork.sortByLongDescendingEntry { it.bytes }
    return DownloadTrafficStats(
        totalBytes,
        totalCount = entries.sizeEntry(),
        successCount = successCount,
        successBytes = successBytes,
        failedBytes = failedBytes,
        wifiBytes = networkBytes[
            SharedTrafficNetworkKindWifi.ordinalEntry()
        ],
        mobileBytes = networkBytes[
            SharedTrafficNetworkKindMobile.ordinalEntry()
        ],
        ethernetBytes = networkBytes[
            SharedTrafficNetworkKindEthernet.ordinalEntry()
        ],
        vpnBytes = networkBytes[
            SharedTrafficNetworkKindVpn.ordinalEntry()
        ],
        unknownBytes = networkBytes[
            SharedTrafficNetworkKindUnknown.ordinalEntry()
        ],
        todayBytes = todayBytes,
        last7DaysBytes = last7DaysBytes,
        last30DaysBytes = last30DaysBytes,
        averageBytes = if (entries.isEmptyEntry()) {
            0L
        } else {
            totalBytes / entries.sizeEntry()
        },
        largest = largest,
        byNetwork = byNetwork,
        byApp = byApp,
        byAppTotalCount = appBuckets.sizeEntry(),
        byDay = arrayListEntry(byDayMap.valuesEntry())
    )
}

/**
 * Persisted traffic log (newest first, capped). Written by the
 * downloader with the real bytes each session fetched; read by
 * the statistics page and the history export. Included in the
 * whole-store backup as the "downloadTraffic" section.
 */
internal object DownloadTrafficStore {
    private const val PREFS = "tuxunopen-download-traffic"
    private const val KEY = "entries"
    // traffic-cap-2000 (v10.504.0):
    // was 500 stored / 1000 scanned
    // on import, evicting silently
    // while the header claimed a
    // lifetime total. 2000 both.
    private const val MAX_ENTRIES = 2000
    private const val MAX_IMPORT = 2000

    /** Honest caveat the UI must show next to per-network totals. */
    internal const val ESTIMATE_NOTICE =
        "按网络类型分的是估算：中途切换网络的下载记在结束时的网络上，" +
            "协议开销也不算在内，和运营商账单可能对不上。"

    private inline fun prefs(context: Context) =
        context.cachedPrefsEntry(PREFS)

    // Perf (v10.13.0): every read re-parsed the whole
    // stored JSON (monthly report month switches,
    // traffic stats, export, backup). One cache keyed
    // by the raw string plus the day serves repeat
    // reads; any write (record / clear / import)
    // changes the raw and re-parses, and the day key
    // keeps the far-future-entry drop rule exact
    // across midnight. The holder swaps as a single
    // volatile reference, so background recording and
    // UI reads can never see a mismatched raw/list
    // pair. Same entries, same order; callers only
    // iterate the returned list.
    private class TrafficCache(
        val raw: String,
        val day: Long,
        val entries: List<DownloadTrafficEntry>
    )

    @Volatile
    private var trafficCache: TrafficCache? = null

    fun list(context: Context): List<DownloadTrafficEntry> {
        val raw = prefs(context).getStringEntry(KEY, "") ?: ""
        if (raw.isBlankEntry()) return emptyListEntry()
        val day = todayEpochDayEntry()
        val cached = trafficCache
        if (cached != null && cached.raw == raw &&
            cached.day == day
        ) {
            return cached.entries
        }
        val entries = try {
            parseJsonArray(jsonArrayEntry(raw))
        } catch (_: Exception) {
            emptyListEntry()
        }
        trafficCache = TrafficCache(raw, day, entries)
        return entries
    }

    fun add(context: Context, entry: DownloadTrafficEntry) {
        if (entry.bytes <= 0) return
        // Perf (v6.67.0): listOf + plus + take copied
        // twice; collect capped directly. Same entries.
        val out = arrayListEntry<DownloadTrafficEntry>()
        out.addEntry(entry)
        for (old in list(context)) {
            if (out.sizeEntry() >= MAX_ENTRIES) break
            out.addEntry(old)
        }
        persistDownloadTrafficStoreEntry(context, out)
    }

    /**
     * Record one transfer, sampling the current network kind.
     * Zero-byte sessions (blocked before connecting) record nothing.
     */
    fun record(
        context: Context,
        app: CatalogApp,
        bytes: Long,
        ok: Boolean,
        nowMillis: Long = nowMillisEntry(),
    ) {
        if (bytes <= 0) return
        add(
            context,
            downloadTrafficEntryEntry(
                appId = app.id,
                appName = app.name,
                version = app.version,
                timeMillis = nowMillis,
                bytes = bytes,
                networkKind = currentNetworkKind(context),
                ok = ok,
            )
        )
    }

    fun clear(context: Context) {
        prefsDownloadTrafficStoreEntry(context).editEntry().removeEntry(KEY).applyEntry()
    }

    fun stats(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
    ): DownloadTrafficStats = downloadTrafficStats(list(context), nowMillis)

    /** Network kind right now; UNKNOWN when offline/unreadable. */
    internal fun currentNetworkKind(context: Context): TrafficNetworkKind {
        val cm = NetworkCheck.managerNetworkCheckEntry(context)
            ?: return SharedTrafficNetworkKindUnknown
        val network = cm.activeNetwork ?: return SharedTrafficNetworkKindUnknown
        val caps = cm.getNetworkCapabilities(network)
            ?: return SharedTrafficNetworkKindUnknown
        return when {
            caps.hasTransportEntry(SharedTransportWifi) ->
                SharedTrafficNetworkKindWifi
            caps.hasTransportEntry(SharedTransportEthernet) ->
                SharedTrafficNetworkKindEthernet
            caps.hasTransportEntry(SharedTransportCellular) ->
                SharedTrafficNetworkKindMobile
            caps.hasTransportEntry(SharedTransportVpn) ->
                SharedTrafficNetworkKindVpn
            else -> SharedTrafficNetworkKindUnknown
        }
    }

    private inline fun entryToJson(entry: DownloadTrafficEntry): JSONObject =
        jsonObjectEntry()
            .putEntry("appId", entry.appId)
            .putEntry("appName", entry.appName)
            .putEntry("version", entry.version)
            .putEntry("timeMillis", entry.timeMillis)
            .putEntry("bytes", entry.bytes)
            .putEntry("network", entry.networkKind.id)
            .putEntry("ok", entry.ok)

    private fun persist(
        context: Context,
        entries: List<DownloadTrafficEntry>,
    ) {
        if (entries.isEmptyEntry()) {
            clear(context)
            return
        }
        val arr = jsonArrayOfEntry(entries) { entryToJsonDownloadTrafficStoreEntry(it) }
        prefsDownloadTrafficStoreEntry(context).editEntry().putStringEntry(KEY, arr.toStringEntry()).applyEntry()
    }

    internal fun exportJsonArray(context: Context): JSONArray {
        val arr = jsonArrayOfEntry(list(context)) { entryToJsonDownloadTrafficStoreEntry(it) }
        return arr
    }

    /** Tolerant parse: junk rows dropped, sizes/times sanity-capped. */
    internal fun parseJsonArray(arr: JSONArray?): List<DownloadTrafficEntry> {
        if (arr == null) return emptyListEntry()
        val result = arrayListEntry<DownloadTrafficEntry>()
        // Fail-safe (v10.1.0): a far-future time
        // would pin the row atop the newest-first
        // list forever; drop it like the catalog
        // generated-at guard (today + 2 days).
        val maxTime = nowMillisEntry() + 172_800_000L
        for (i in 0 until minEntry(arr.lengthEntry(), MAX_IMPORT)) {
            val obj = arr.optJSONObjectEntry(i) ?: continue
            val appId = obj.optStringEntry("appId").trimEntry()
            val bytes = obj.optLongEntry("bytes")
            val time = obj.optLongEntry("timeMillis")
            if (appId.isBlankEntry() || bytes <= 0 ||
                time <= 0 || time > maxTime
            ) continue
            result.addEntry(
                downloadTrafficEntryEntry(
                    appId = appId.takeEntry(128),
                    appName = obj.optStringEntry("appName").takeEntry(200),
                    version = obj.optStringEntry("version").takeEntry(64),
                    timeMillis = time,
                    bytes = bytes.coerceAtMostEntry(64L * 1024 * 1024 * 1024),
                    networkKind = TrafficNetworkKind
                        .fromId(obj.optStringEntry("network")),
                    ok = obj.optBooleanEntry("ok"),
                )
            )
        }
        // Perf (v6.61.0): result is our own list;
        // sort it in place. Same order.
        result.sortByLongDescendingEntry { it.timeMillis }
        return result
    }

    /**
     * Merge imported entries (backup restore), de-duplicated on
     * app+time+bytes+outcome so re-importing a backup is a no-op.
     * Returns how many entries were actually added.
     */
    internal fun mergeImported(
        context: Context,
        imported: List<DownloadTrafficEntry>,
    ): Int {
        if (imported.isEmptyEntry()) return 0
        fun key(e: DownloadTrafficEntry): String =
            "${e.appId}|${e.timeMillis}|${e.bytes}|${e.ok}"
        val current = list(context)
        // Perf (v6.65.0): map + toMutableSet + filter
        // copied three times; fill the seen set and
        // collect the fresh entries directly.
        val seen = linkedHashSetEntry<String>(current.sizeEntry() * 2)
        for (entry in current) seen.addEntry(key(entry))
        val fresh = arrayListEntry<DownloadTrafficEntry>(imported.sizeEntry())
        for (entry in imported) {
            if (seen.addEntry(key(entry))) fresh.addEntry(entry)
        }
        if (fresh.isEmptyEntry()) return 0
        // Perf (v6.60.0): one collect + in-place stable
        // sort + trim, same merged traffic log.
        val merged = arrayListEntry<DownloadTrafficEntry>(
            fresh.sizeEntry() + current.sizeEntry()
        )
        merged.addAllEntry(fresh)
        merged.addAllEntry(current)
        merged.sortByLongDescendingEntry { it.timeMillis }
        if (merged.sizeEntry() > MAX_ENTRIES) {
            merged.clearRangeEntry(MAX_ENTRIES, merged.sizeEntry())
        }
        persistDownloadTrafficStoreEntry(context, merged)
        // traffic-cap-2000 (v10.504.0):
        // report entries actually kept
        // after the cap trim, not every
        // fresh row handed in.
        var kept = 0
        for (entry in fresh) {
            if (entry in merged) kept++
        }
        return kept
    }

private fun prefsDownloadTrafficStoreEntry(context: Context) =
prefs(context)

private fun persistDownloadTrafficStoreEntry(
        context: Context,
        entries: List<DownloadTrafficEntry>,
    ) =
persist(context = context, entries = entries)

private fun entryToJsonDownloadTrafficStoreEntry(entry: DownloadTrafficEntry): JSONObject =
entryToJson(entry)
}

/**
 * Download-history export: the human record list plus the traffic
 * log, as JSON (re-importable shape), CSV (spreadsheet) or plain
 * text (share sheet). Local data only; exporting is user-initiated.
 */
internal object DownloadHistoryExport {
    internal fun exportJson(
        context: Context,
        exportedAtMillis: Long = nowMillisEntry(),
    ): String {
        val records = jsonArrayOfEntry(DownloadRecords.listDownloadRecordsEntry(context)) { r ->
                jsonObjectEntry()
                    .putEntry("appId", r.appId)
                    .putEntry("appName", r.appName)
                    .putEntry("version", r.version)
                    .putEntry("timeMillis", r.timeMillis)
                    .putEntry("ok", r.ok)
                    .putEntry("note", r.note)
        }
        val stats = DownloadTrafficStore.statsDownloadTrafficStoreEntry(context, exportedAtMillis)
        return jsonObjectEntry()
            .putEntry("app", "TuxunOpen")
            .putEntry("type", "download-history")
            .putEntry("version", 1)
            .putEntry("exportedAt", exportedAtMillis)
            .putEntry("estimateNotice", DownloadTrafficStore.ESTIMATE_NOTICE)
            .putEntry("records", records)
            .putEntry("traffic", DownloadTrafficStore.exportJsonArrayDownloadTrafficStoreEntry(context))
            .putEntry(
                "trafficSummary",
                jsonObjectEntry()
                    .putEntry("totalBytes", stats.totalBytes)
                    .putEntry("totalCount", stats.totalCount)
                    .putEntry("wifiBytes", stats.wifiBytes)
                    .putEntry("mobileBytes", stats.mobileBytes)
                    .putEntry("last30DaysBytes", stats.last30DaysBytes)
            )
            .toString(2)
    }

    /** CSV of traffic entries, newest first, RFC-4180 quoting. */
    internal fun exportCsv(context: Context): String {
        fun cell(value: String): String =
            "\"${value.replaceEntry("\"", "\"\"")}" + "\""
        val sb = StringBuilder()
        sb.appendLineEntry(
            "time,appId,appName,version,bytes,size,network,ok"
        )
        for (e in DownloadTrafficStore.listDownloadTrafficStoreEntry(context)) {
            sb.appendLineEntry(
                listOfEntry(
                    cell(formatDateTimeEntry(e.timeMillis)),
                    cell(e.appId),
                    cell(e.appName),
                    cell(e.version),
                    e.bytes.toStringEntry(),
                    cell(formatTrafficSizeEntry(e.bytes)),
                    cell(e.networkKind.label),
                    if (e.ok) "1" else "0",
                ).joinEntry(",")
            )
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** Plain-text history + traffic summary for the share sheet. */
    internal inline fun exportText(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
    ): String {
        val records = DownloadRecords.listDownloadRecordsEntry(context)
        val stats = DownloadTrafficStore.statsDownloadTrafficStoreEntry(context, nowMillis)
        val sb = StringBuilder()
        sb.appendLineEntry("TuxunOpen 下载历史")
        sb.appendLineEntry("导出时间：${formatDateTimeEntry(nowMillis)}")
        sb.appendLineEntry(stats.summary)
        sb.appendLineEntry()
        sb.appendLineEntry("流量统计（估算，见上）")
        sb.appendLineEntry("  今天：${formatTrafficSizeEntry(stats.todayBytes)}")
        sb.appendLineEntry("  最近 7 天：${formatTrafficSizeEntry(stats.last7DaysBytes)}")
        sb.appendLineEntry("  最近 30 天：${formatTrafficSizeEntry(stats.last30DaysBytes)}")
        for (bucket in stats.byNetwork) {
            sb.appendLineEntry(
                "  ${bucket.label}：${formatTrafficSizeEntry(bucket.bytes)}" +
                    "（${bucket.count} 次）"
            )
        }
        if (stats.byApp.isNotEmptyEntry()) {
            sb.appendLineEntry()
            // traffic-top-rest (v10.491.0):
            // the export lists the same
            // top 10 as the page; say so
            // and aggregate the rest.
            sb.appendLineEntry(
                trafficExportTopTitleText(
                    stats.byApp.sizeEntry(),
                    stats.byAppTotalCount,
                )
            )
            var shownBytes = 0L
            var shownTimes = 0
            for (bucket in stats.byApp) {
                shownBytes += bucket.bytes
                shownTimes += bucket.count
                sb.appendLineEntry(
                    "  ${bucket.label}：${formatTrafficSizeEntry(bucket.bytes)}" +
                        "（${bucket.count} 次）"
                )
            }
            if (stats.byAppTotalCount >
                stats.byApp.sizeEntry() &&
                stats.totalBytes > 0L
            ) {
                val restBytes =
                    stats.totalBytes - shownBytes
                sb.appendLineEntry(
                    "  " + trafficRestText(
                        stats.byAppTotalCount -
                            stats.byApp.sizeEntry(),
                        formatTrafficSizeEntry(restBytes),
                        stats.totalCount - shownTimes,
                        ((restBytes * 100L +
                            stats.totalBytes / 2L) /
                            stats.totalBytes).toInt(),
                        "全部流量",
                    )
                )
            }
        }
        sb.appendLineEntry()
        sb.appendLineEntry("下载记录（${records.sizeEntry()} 条）")
        if (records.isEmptyEntry()) {
            sb.appendLineEntry("  还没有下载记录。")
        }
        for (r in records) {
            sb.appendLineEntry(
                "  ${formatDateTimeEntry(r.timeMillis)} ${r.appName} " +
                    "${r.version} ${if (r.ok) "成功" else "失败"}：" +
                    r.note
            )
        }
        return sb.toStringEntry().trimEndEntry()
    }
}

// ---------------------------------------------------------------------
// 分类深度页数据 (category boards: trend / activity / quality)
// ---------------------------------------------------------------------

/** One ranked row; [metricLabel] is the number behind the rank. */
@Immutable
data class CategoryRankingEntry(
    val rank: Int,
    val app: CatalogApp,
    val score: Int,
    val metricLabel: String
)

/**
 * Release-recency shape of a category, from catalog publish dates
 * plus per-app version history. This is what the catalog knows,
 * not download popularity — the store has no server-side counts
 * and must not invent them.
 */
@Immutable
data class CategoryTrend(
    val releasedLast30Days: Int,
    val releasedLast90Days: Int,
    val releasedLast180Days: Int,
    val releasedLast365Days: Int,
    val olderThanYear: Int,
    val unknownDate: Int,
    /** Releases per calendar month, oldest first, "yyyy-MM" labels. */
    val releasesPerMonth: List<TrafficBucket>,
) {
    val summary
        get() = when {
            releasedLast90Days > 0 ->
                "最近 90 天有 $releasedLast90Days 个应用发了新版，" +
                    "这个分类还挺活跃。"
            releasedLast365Days > 0 ->
                "最近一年有 $releasedLast365Days 个应用发过新版。"
            olderThanYear > 0 ->
                "这个分类的应用大多一年多没发新版了，" +
                    "装之前多看一眼维护状态。"
            else -> "目录里还没有这个分类的发布时间数据。"
        }
}

/** Everything a category depth page needs, computed in one pass. */
@Immutable
data class CategoryBoard(
    val category: String,
    val appCount: Int,
    val totalBytes: Long,
    val medianBytes: Long,
    val averageQuality: Int?,
    val scoredCount: Int,
    // depth-board-more (v10.490.0):
    // how many apps can enter the
    // stars / smallest boards at all,
    // counted with the exact entry
    // test each board uses, so the
    // title can state shown vs total.
    val starsCount: Int,
    val sizedCount: Int,
    val staleCount: Int,
    val featuredCount: Int,
    val externalCount: Int,
    val newestPublishedAt: String?,
    val trend: CategoryTrend,
    val activityBoard: List<CategoryRankingEntry>,
    val qualityBoard: List<CategoryRankingEntry>,
    val starsBoard: List<CategoryRankingEntry>,
    val smallestBoard: List<CategoryRankingEntry>,
) {
    val summary: String
        get() {
            val qualityPart = averageQuality?.letEntry {
                "，平均质量分 $it"
            } ?: ""
            val stalePart = if (staleCount > 0) {
                "，$staleCount 个可能停更"
            } else {
                ""
            }
            return "「$category」共 $appCount 个应用" +
                qualityPart + stalePart + "。${trend.summary}"
        }
}

private fun rankingEntries(
    apps: List<CatalogApp>,
    scoreOf: (CatalogApp) -> Int,
    labelOf: (CatalogApp) -> String,
): List<CategoryRankingEntry> {
    // Perf (v6.61.0): build rows directly instead
    // of mapIndexed copying. Same ranks and labels.
    val rows = arrayListEntry<CategoryRankingEntry>(apps.sizeEntry())
    for (index in apps.indicesEntry()) {
        val app = apps[index]
        rows.addEntry(
            CategoryRankingEntry(
                rank = index + 1,
                app = app,
                score = scoreOf(app),
                metricLabel = labelOf(app),
            )
        )
    }
    return rows
}

private inline fun categoryTrend(
    apps: List<CatalogApp>,
    nowMillis: Long,
    months: Int,
): CategoryTrend {
    var last30 = 0
    var last90 = 0
    var last180 = 0
    var last365 = 0
    var older = 0
    var unknown = 0
    for (app in apps) {
        val age = publishedAgeDaysEntry(app.publishedAt, nowMillis)
        when {
            age == null -> unknown++
            age <= 30 -> {
                last30++; last90++; last180++; last365++
            }
            age <= 90 -> {
                last90++; last180++; last365++
            }
            age <= 180 -> {
                last180++; last365++
            }
            age <= 365 -> last365++
            else -> older++
        }
    }
    // Monthly release counts from version history (latest release
    // included via publishedAt when history is absent), oldest first.
    val buckets = linkedHashMapEntry<String, Int>()
    // Perf (v6.83.0): one Calendar reset per offset, as above.
    val cal = sharedCalendarEntry()
    for (offset in months - 1 downTo 0) {
        cal.timeInMillis = nowMillis
        cal.addEntry(SharedCalendarMonth, -offset)
        buckets[formatCatalogMonthEntry(cal.timeInMillis)] = 0
    }
    for (app in apps) {
        // Perf (v6.61.0): mapNotNull + ifEmpty built a
        // date list per app; walk history directly and
        // fall back to publishedAt only when it has no
        // dates. Same monthly counts.
        var sawDate = false
        for (entry in app.history) {
            val iso = entry.publishedAt ?: continue
            sawDate = true
            val month = catalogMonthKey(iso) ?: continue
            val count = buckets[month] ?: continue
            buckets[month] = count + 1
        }
        if (!sawDate) {
            val iso = app.publishedAt
            if (iso != null) {
                val month = catalogMonthKey(iso)
                if (month != null) {
                    val count = buckets[month]
                    if (count != null) {
                        buckets[month] = count + 1
                    }
                }
            }
        }
    }
    return CategoryTrend(
        releasedLast30Days = last30,
        releasedLast90Days = last90,
        releasedLast180Days = last180,
        releasedLast365Days = last365,
        olderThanYear = older,
        unknownDate = unknown,
        // Perf (v6.61.0): build the month buckets
        // directly instead of map-copying.
        releasesPerMonth = runEntry {
            val months = arrayListEntry<TrafficBucket>(
                buckets.sizeEntry()
            )
            for ((month, count) in buckets) {
                months.addEntry(
                    trafficBucketEntry(month, count.toLongEntry(), count)
                )
            }
            months
        }
    )
}

/**
 * Board for one [category]; null when the catalog has no such
 * category. Boards hold at most [limitPerBoard] rows each; the
 * quality board only ranks apps the crawler actually scored, so
 * an unscored catalog yields an honest empty board, not fake ranks.
 */
internal fun categoryBoard(
    apps: List<CatalogApp>,
    category: String,
    limitPerBoard: Int = 5,
    nowMillis: Long = nowMillisEntry(),
    trendMonths: Int = 6,
): CategoryBoard? {
    val group = if (category == "全部") {
        apps
    } else {
        // Perf (v6.65.0): filter copied the group;
        // collect directly. Same apps, same order.
        val out = arrayListEntry<CatalogApp>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            if (app.category == category) out.addEntry(app)
        }
        out
    }
    if (group.isEmptyEntry()) return null
    val limit = limitPerBoard.coerceAtLeastEntry(0)
    // Slim (v6.9.0): the scored filter, total bytes, the
    // stale/featured/external counts and the newest date
    // each rescanned the group; one pass now, same numbers.
    val scored = arrayListEntry<CatalogApp>(group.sizeEntry())
    var starsCount = 0
    var sizedCount = 0
    var totalBytes = 0L
    var staleCount = 0
    var featuredCount = 0
    var externalCount = 0
    var newestPublishedAt: String? = null
    for (app in group) {
        if (app.quality >= 0) scored.addEntry(app)
        if ((app.stars ?: 0L) > 0) starsCount++
        if (app.apkSize > 0) sizedCount++
        totalBytes += app.apkSize.coerceAtLeastEntry(0L)
        if (app.stale) staleCount++
        if (app.featured) featuredCount++
        if (app.isExternal) externalCount++
        val published = app.publishedAt
        if (published != null &&
            (newestPublishedAt == null || published > newestPublishedAt)
        ) {
            newestPublishedAt = published
        }
    }
    val tail = catalogNameTailComparator
    return CategoryBoard(
        category,
        appCount = group.sizeEntry(),
        totalBytes = totalBytes,
        // Perf (v6.61.0): collect sizes directly.
        // Perf (v10.45.0): into a LongArray, not
        // a boxed list; same median.
        medianBytes = medianPositiveEntry(
            runEntry {
                val sizes = longArrayEntry(group.sizeEntry())
                var index = 0
                for (app in group) {
                    sizes[index] = app.apkSize
                    index++
                }
                sizes
            },
            group.sizeEntry(),
        ),
        averageQuality = if (scored.isEmptyEntry()) {
            null
        } else {
            // Perf (v6.65.0): sumOf lambda pass; add
            // directly. Same average.
            var total = 0
            for (app in scored) total += app.quality
            total / scored.sizeEntry()
        },
        scoredCount = scored.sizeEntry(),
        starsCount = starsCount,
        sizedCount = sizedCount,
        staleCount = staleCount,
        featuredCount = featuredCount,
        externalCount = externalCount,
        newestPublishedAt = newestPublishedAt,
        trend = categoryTrend(group, nowMillis, trendMonths),
        activityBoard = rankingEntriesEntry(
            // Perf (v6.61.0): boards copy once, sort
            // in place, trim; group itself untouched.
            runEntry {
                val board = arrayListEntry(group)
                board.sortWithEntry(
                    compareByDescending<CatalogApp> {
                        catalogActivityScoreEntry(it, nowMillis)
                    }.thenByDescending { it.quality }
                        .thenByDescending { it.stars ?: -1L }
                        .thenEntry(tail)
                )
                if (board.sizeEntry() > limit) {
                    board.clearRangeEntry(limit, board.sizeEntry())
                }
                board
            },
            scoreOf = { catalogActivityScoreEntry(it, nowMillis) },
            labelOf = {
                "活跃度 ${catalogActivityScoreEntry(it, nowMillis)} · " +
                    formatAgeEntry(it.publishedAt)
            },
        ),
        qualityBoard = rankingEntriesEntry(
            runEntry {
                val board = arrayListEntry(scored)
                board.sortWithEntry(catalogQualityComparator)
                if (board.sizeEntry() > limit) {
                    board.clearRangeEntry(limit, board.sizeEntry())
                }
                board
            },
            scoreOf = { it.quality },
            labelOf = { "质量分 ${it.quality}" },
        ),
        starsBoard = rankingEntriesEntry(
            runEntry {
                val board = arrayListEntry<CatalogApp>(group.sizeEntry())
                for (app in group) {
                    if ((app.stars ?: 0L) > 0) board.addEntry(app)
                }
                board.sortWithEntry(
                    starsBoardComparator
                )
                if (board.sizeEntry() > limit) {
                    board.clearRangeEntry(limit, board.sizeEntry())
                }
                board
            },
            scoreOf = { (it.stars ?: 0L).coerceAtMostEntry(SharedIntMaxValue.toLongEntry()).toIntEntry() },
            labelOf = { "${formatStarsEntry(it.stars ?: 0L)} 星" },
        ),
        smallestBoard = rankingEntriesEntry(
            runEntry {
                val board = arrayListEntry<CatalogApp>(group.sizeEntry())
                for (app in group) {
                    if (app.apkSize > 0) board.addEntry(app)
                }
                board.sortWithEntry(
                    smallestBoardComparator
                )
                if (board.sizeEntry() > limit) {
                    board.clearRangeEntry(limit, board.sizeEntry())
                }
                board
            },
            scoreOf = {
                (it.apkSize / 1024L).coerceAtMostEntry(SharedIntMaxValue.toLongEntry())
                    .toIntEntry()
            },
            labelOf = { formatSizeEntry(it.apkSize) },
        )
    )
}

// Perf (v10.46.0): static comparator built
// once; the compareBy/thenBy chain used to
// be rebuilt on every call. Same keys, same
// order.
private val healthEntryComparator =
    compareBy<AppHealthEntry> { it.score }
        .thenBy(SharedCaseInsensitiveOrder) { it.app.name }
        .thenBy { it.app.id }

private val healthIssueComparator =
    compareBy<AppHealthIssue> { it.severity.ordinalEntry() }
        .thenBy { it.kind.ordinalEntry() }

private val recommendationComparator:
    Comparator<AppRecommendation> =
    compareByDescending<AppRecommendation> { it.score }
        .thenByDescending { it.app.quality }
        .thenByDescending { it.app.stars ?: -1L }
        .thenBy(SharedCaseInsensitiveOrder) { it.app.name }
        .thenBy { it.app.id }

private val countPairTailComparator:
    Comparator<Pair<String, Int>> =
    compareByDescending<Pair<String, Int>> { it.secondEntry() }
        .thenBy { it.firstEntry() }

private val trafficBucketComparator =
    compareByDescending<TrafficBucket> { it.bytes }
        .thenBy { it.label }

private val catalogNameTailComparator =
    compareBy<CatalogApp, String>(
        SharedCaseInsensitiveOrder,
    ) { it.name }.thenBy { it.id }

private val starsBoardComparator =
    compareByDescending<CatalogApp> { it.stars ?: -1L }
        .thenByDescending { it.quality }
        .thenEntry(catalogNameTailComparator)

private val smallestBoardComparator =
    compareBy<CatalogApp> { it.apkSize }
        .thenEntry(catalogNameTailComparator)

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun appHealthIssueDirect(
    kind: AppHealthIssueKind,
    severity: AppHealthSeverity,
    title: String,
    detail: String,
    actionLabel: String,
): AppHealthIssue = AppHealthIssue(kind, severity, title, detail, actionLabel)

private inline fun recommendationReasonDirect(
    kind: RecommendationReasonKind,
    text: String,
    weight: Int,
): RecommendationReason = RecommendationReason(kind, text, weight)

private inline fun recommendationResultDirect(
    items: List<AppRecommendation>,
    profile: TasteProfile,
): RecommendationResult = RecommendationResult(items, profile)

private inline fun downloadTrafficEntryDirect(
    appId: String,
    appName: String,
    version: String,
    timeMillis: Long,
    bytes: Long,
    networkKind: TrafficNetworkKind,
    ok: Boolean,
): DownloadTrafficEntry = DownloadTrafficEntry(appId, appName, version, timeMillis, bytes, networkKind, ok)

internal inline fun trafficBucketDirect(
    label: String,
    bytes: Long,
    count: Int,
): TrafficBucket = TrafficBucket(label, bytes, count)

internal inline fun publishedAgeDaysDirect(
    iso: String?,
    nowMillis: Long = nowMillisEntry(),
): Long? =
    publishedAgeDays(iso, nowMillis)

private fun rankingEntriesDirect(
    apps: List<CatalogApp>,
    scoreOf: (CatalogApp) -> Int,
    labelOf: (CatalogApp) -> String,
): List<CategoryRankingEntry> =
    rankingEntries(apps, scoreOf, labelOf = labelOf)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun AppHealthCheck.installedByIdAppHealthCheckEntry(
        context: Context,
        apps: List<CatalogApp>,
    ): Map<String, InstalledInfo> =
    installedById(context, apps)

internal inline fun LocalRecommendationEngine.recommendLocalRecommendationEngineEntry(
        apps: List<CatalogApp>,
        signals: RecommendationSignals,
        limit: Int = 10,
        nowMillis: Long = nowMillisEntry(),
    ): RecommendationResult =
    recommend(apps, signals, limit, nowMillis)

internal inline fun DownloadTrafficStore.listDownloadTrafficStoreEntry(context: Context): List<DownloadTrafficEntry> =
    list(context = context)

internal inline fun DownloadTrafficStore.recordDownloadTrafficStoreEntry(
        context: Context,
        app: CatalogApp,
        bytes: Long,
        ok: Boolean,
        nowMillis: Long = nowMillisEntry(),
    ) =
    record(context, app = app, bytes = bytes, ok = ok, nowMillis = nowMillis)

internal inline fun DownloadTrafficStore.clearDownloadTrafficStoreEntry(context: Context) =
    clear(context = context)

internal inline fun DownloadTrafficStore.statsDownloadTrafficStoreEntry(
        context: Context,
        nowMillis: Long = nowMillisEntry(),
    ): DownloadTrafficStats =
    stats(context, nowMillis)

internal inline fun DownloadTrafficStore.currentNetworkKindDownloadTrafficStoreEntry(context: Context): TrafficNetworkKind =
    currentNetworkKind(context)

internal inline fun DownloadTrafficStore.exportJsonArrayDownloadTrafficStoreEntry(context: Context): JSONArray =
    exportJsonArray(context)

internal inline fun DownloadTrafficStore.parseJsonArrayDownloadTrafficStoreEntry(arr: JSONArray?): List<DownloadTrafficEntry> =
    parseJsonArray(arr)

internal inline fun DownloadTrafficStore.mergeImportedDownloadTrafficStoreEntry(
        context: Context,
        imported: List<DownloadTrafficEntry>,
    ): Int =
    mergeImported(context, imported)

private fun medianPositiveEntry(
    values: LongArray,
    count: Int,
): Long =
medianPositive(values, count)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun appHealthIssueEntry(
    kind: AppHealthIssueKind,
    severity: AppHealthSeverity,
    title: String,
    detail: String,
    actionLabel: String,
): AppHealthIssue =
    appHealthIssueDirect(kind, severity, title, detail, actionLabel)

private inline fun downloadTrafficEntryEntry(
    appId: String,
    appName: String,
    version: String,
    timeMillis: Long,
    bytes: Long,
    networkKind: TrafficNetworkKind,
    ok: Boolean,
): DownloadTrafficEntry =
    downloadTrafficEntryDirect(appId, appName, version, timeMillis, bytes, networkKind, ok)

internal inline fun publishedAgeDaysEntry(
    iso: String?,
    nowMillis: Long = nowMillisEntry(),
): Long? =
    publishedAgeDaysDirect(iso, nowMillis)

private fun rankingEntriesEntry(
    apps: List<CatalogApp>,
    scoreOf: (CatalogApp) -> Int,
    labelOf: (CatalogApp) -> String,
): List<CategoryRankingEntry> =
    rankingEntriesDirect(apps, scoreOf, labelOf = labelOf)

private inline fun recommendationReasonEntry(
    kind: RecommendationReasonKind,
    text: String,
    weight: Int,
): RecommendationReason =
    recommendationReasonDirect(kind, text, weight)

private inline fun recommendationResultEntry(
    items: List<AppRecommendation>,
    profile: TasteProfile,
): RecommendationResult =
    recommendationResultDirect(items, profile)

internal inline fun trafficBucketEntry(
    label: String,
    bytes: Long,
    count: Int,
): TrafficBucket =
    trafficBucketDirect(label, bytes, count)
