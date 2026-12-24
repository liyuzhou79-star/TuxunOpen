package com.tuxunopen.android.data

import android.os.Build
import androidx.compose.runtime.Immutable
import org.json.JSONObject
import java.util.Calendar

/**
 * v2.0.0 data layer: the milestone audit data.
 * v2.1.0: this file is now the single source the UI reads for
 * both pages (the UI's private copies are gone): checklist
 * items carry an [FeatureAction] destination and an icon id so
 * rows stay tappable/iconed without the data layer importing
 * Compose, and the coverage report carries every figure the
 * page shows (size totals, score averages, freshness buckets)
 * so the UI does no counting of its own.
 *
 * Two derived, storage-free reports:
 * - [FeatureChecklist]: every user-facing feature shipped up to
 * and including v2.1.0, grouped, with the entry path a user
 * actually taps to reach it and the version that introduced it.
 * This is the data behind the "全功能清单" page and doubles as
 * the help-center index (search matches title, description and
 * entry path). It is a hand-maintained inventory: when a future
 * version adds or removes a feature, this list must change in
 * the same version, or the checklist starts lying.
 * - [CatalogCoverageReports]: catalog scale + field-coverage
 * report computed from the catalog currently on screen. Scale
 * slices reuse [catalogDistributionStats] (v1.7.0) instead of
 * recounting; coverage metrics say, per field, how many apps
 * carry it, out of how many it applies to, and exactly which
 * apps are missing it.
 *
 * Coverage honesty rules (same as the rest of the store):
 * - A field that only applies to some apps is scored only over
 * those apps (stars over GitHub-sourced apps, digest/size over
 * in-store downloads). Scoring F-Droid apps down for having no
 * GitHub stars would be a fake gap.
 * - "Unknown" is not "missing": quality/health scores of -1 mean
 * the crawler has not scored the app yet, an empty permission
 * list means "not collected", never "asks for nothing". The
 * metric notes say so in plain language.
 * - The completeness score is the mean coverage of the core
 * display fields only (see [CatalogCoverageReports]); it
 * measures how complete the catalog data is, never how good
 * the apps are.
 *
 * Neither report persists anything and neither contains personal
 * data: the checklist is static text, the coverage report is
 * catalog facts only, so both exports are safe to share as-is.
 */

// ---------------------------------------------------------------------
// 全功能清单 (feature checklist / help index)
// ---------------------------------------------------------------------

/** Checklist groups, in the order the page shows them. */
enum class FeatureGroup(
    val id: String,
    val label: String,
    val description: String,
) {
    DISCOVER("discover", "找应用", "首页、分类、搜索和推荐"),
    DETAIL("detail", "详情与信任", "装之前看清这个 App 是什么、靠不靠谱"),
    DOWNLOAD("download", "下载与安装", "下载、校验、安装和离线包"),
    UPDATES("updates", "更新与提醒", "新版检测、批量更新和订阅提醒"),
    PERSONAL("personal", "我的与收藏", "收藏、已装清单和批量管理"),
    CATALOG("catalog", "目录与统计", "目录本身的规模、健康和变化"),
    SETTINGS("settings", "设置与系统", "外观、备份、小部件和关于"),
}

/**
 * Where a checklist row can actually take the user. The data
 * layer names the destination; the UI maps each value to its
 * real navigation (bottom tab / 我的 sub-page / host callback).
 * Names deliberately match the UI's action enum one-to-one so
 * the mapping is a mechanical `when`, never a guess. A null
 * action on an item means "no page to jump to" (the feature
 * lives inside another page, e.g. search) and the row must
 * show its [FeatureChecklistItem.entry] text instead of an
 * arrow — never a dead tap target.
 */
enum class FeatureAction(val id: String) {
    TAB_HOME("tab-home"), TAB_CATEGORY("tab-category"),
    TAB_UPDATES("tab-updates"), TAB_MY("tab-my"),
    QUEUE("queue"), RECORDS("records"), INSTALLED("installed"),
    FAVORITES("favorites"), FAV_SHARE("fav-share"),
    OFFLINE("offline"), NEWLY("newly"), STATS("stats"),
    HEALTH("health"), LICENSES("licenses"), SETTINGS("settings"),
    ABOUT("about"), STORAGE("storage"), CHANGELOG("changelog"),
    RATINGS("ratings"), CHANGES("changes"),
    HOME_LAYOUT("home-layout"), BATCH("batch"), INBOX("inbox"),
    APP_HEALTH("app-health"), TRAFFIC("traffic"),
    RECOMMEND("recommend"), UPDATE_POLICY("update-policy"),
    CATALOG_VIZ("catalog-viz"), MONTHLY("monthly"),
    WIDGET("widget"), SUBSCRIPTIONS("subscriptions"),
    PERFORMANCE("performance"), HELP("help"),
    COVERAGE("coverage"), FEATURES("features"),
    COMPARE("compare"), CATEGORY_DEPTH("category-depth"),
    REOPEN_ONBOARDING("reopen-onboarding"),
    REFRESH_CATALOG("refresh-catalog"),
    ;

    companion object {
        internal fun fromId(id: String?): FeatureAction? {
            // Perf (v6.43.0): normalize once,
            // not once per enum entry.
            val wanted = id?.trimEntry()?.lowercaseRootEntry()
            return entries.firstEntry {
                it.id == wanted
            }
        }
    }
}

/**
 * One shipped feature. [entry] is the tap path from the bottom
 * bar, e.g. "我的 → 下载队列", so the checklist can be used as a
 * "where is that thing" index, not just a trophy list.
 * [sinceVersion] is the version that introduced the feature
 * (checked against the release notes / design cards, not
 * guessed); [note] carries later expansions worth knowing.
 * [iconId] is a stable kebab-case icon key the UI maps to a
 * Material icon (unknown keys fall back to a generic icon);
 * keeping it a string keeps Compose icon classes — and the
 * extended-icons payload — out of the data layer.
 * [action] is where tapping the row goes, or null when the
 * feature has no page of its own.
 */
@Immutable
data class FeatureChecklistItem(
    val id: String,
    val group: FeatureGroup,
    val title: String,
    val description: String,
    val entry: String,
    val sinceVersion: String,
    val note: String = "",
    val iconId: String = "checklist",
    val action: FeatureAction? = null,
) {
    /** "v0.6.0 起" for the row's version chip. */
    val sinceLabel get() = "v$sinceVersion 起"

    /** True when tapping the row navigates somewhere real. */
    val isNavigable get() = action != null

    // Lowercased once per item (first search), not once per
    // keystroke per field: the page re-filters on every input.
    private val searchHaystack by lazy {
        (title + '\n' + description + '\n' + entry + '\n' +
            note + '\n' + group.label + '\n' + id)
            .lowercaseRootEntry()
    }

    /** True when [query] hits title/description/entry/note. */
    fun matches(query: String): Boolean =
        matchesPrepared(
            query.trimEntry().lowercaseRootEntry()
        )

    /**
     * [matches] on an already trimmed, lowercased
     * query (v10.8.0): the checklist search used to
     * re-trim and re-lowercase the same query for
     * every item checked. Same verdicts.
     */
    fun matchesPrepared(preparedQuery: String): Boolean {
        if (preparedQuery.isEmptyEntry()) return true
        return searchHaystack.containsEntry(preparedQuery)
    }
}

internal object FeatureChecklist {

    /**
     * Every user-facing feature as of v2.3.0. Order inside a
     * group is roughly "most used first", not chronological.
     */
    val items: List<FeatureChecklistItem> = listOfEntry(
        // ---- 找应用 ----
        featureChecklistItemEntry(
            id = "home", group = SharedFeatureGroupDiscover,
            title = "首页推荐与分区",
            description = "精选、最近更新、大家都在用等分区，一页逛完目录",
            entry = "底部「首页」", sinceVersion = "0.1.0",
            iconId = "home", action = SharedFeatureActionTabHome,
            note = "分区可在「首页区块」里自定义显隐和顺序",
        ),
        featureChecklistItemEntry(
            id = "category", group = SharedFeatureGroupDiscover,
            title = "分类浏览",
            description = "按工具系统、浏览器隐私等分类看 App，精选排前面",
            entry = "底部「分类」", sinceVersion = "0.1.0",
            iconId = "category", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "search", group = SharedFeatureGroupDiscover,
            title = "搜索",
            description = "按名称、作者、包名搜，热门词和结果数都看得见",
            entry = "首页顶部搜索入口", sinceVersion = "0.1.0",
            iconId = "search", action = null,
        ),
        featureChecklistItemEntry(
            id = "search-filters", group = SharedFeatureGroupDiscover,
            title = "搜索加分类",
            description = "关键词加分类 chip 就能找，筛选条下滑自动隐藏",
            entry = "搜索页", sinceVersion = "0.1.6",
            iconId = "tune", action = null,
            note = "v6.19.0 起只留关键词加分类",
        ),
        featureChecklistItemEntry(
            id = "external-guide", group = SharedFeatureGroupDiscover,
            title = "官方外链三步引导",
            description = "许可证不允许店内下载的 App，详情页讲清为什么、怎么去官方页下、装好怎么回来",
            entry = "官方外链 App 详情页", sinceVersion = "2.3.0",
            iconId = "open-in-new", action = null,
        ),
        featureChecklistItemEntry(
            id = "safe-links", group = SharedFeatureGroupDiscover,
            title = "链接打不开不退出",
            description = "官方链接、分享、导出打不开时给大白话提示，不会闪退",
            entry = "全商店", sinceVersion = "2.3.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "category-filter", group = SharedFeatureGroupDiscover,
            title = "分类浏览",
            description = "分类 chip 点开直接看列表，「全部」是全目录",
            entry = "底部「分类」", sinceVersion = "2.4.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "search-rescue", group = SharedFeatureGroupDiscover,
            title = "搜不到也有路走",
            description = "没结果时有热门词和大家都在用，不再死胡同",
            entry = "搜索页", sinceVersion = "2.4.0",
            iconId = "search", action = null,
        ),
        featureChecklistItemEntry(
            id = "screenshot-gallery", group = SharedFeatureGroupDiscover,
            title = "截图完整显示与画廊",
            description = "横屏截图不再被裁，点开全屏可滑、可点圆点和箭头；没截图明说并给官方页",
            entry = "App 详情页", sinceVersion = "2.4.0",
            iconId = "explore", action = null,
        ),
        featureChecklistItemEntry(
            id = "screenshot-rich-home", group = SharedFeatureGroupDiscover,
            title = "截图齐全精选",
            description = "首页新区块：官方截图至少三张的 App，先看清长什么样再装",
            entry = "底部「首页」", sinceVersion = "2.4.0",
            iconId = "explore", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "healthy-picks-home", group = SharedFeatureGroupDiscover,
            title = "状态健康精选",
            description = "首页新区块：链接资料齐全、质量靠前且还没装过的 App",
            entry = "底部「首页」", sinceVersion = "2.5.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "not-installed-filter", group = SharedFeatureGroupDiscover,
            title = "已装标记",
            description = "已装的 App 卡片上有标记，首页精选区挑没装过的",
            entry = "各列表", sinceVersion = "2.5.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "favorite-updates", group = SharedFeatureGroupDiscover,
            title = "更新一页看完",
            description = "更新页只看可更新或全部，全部更新只算店内的",
            entry = "底部「更新」", sinceVersion = "2.5.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "pre-install-check", group = SharedFeatureGroupDetail,
            title = "详情信息行",
            description = "详情信息：版本、大小、更新、许可证、来源、星标一次看清，技术细节折叠",
            entry = "App 详情页", sinceVersion = "2.5.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "active-picks-home", group = SharedFeatureGroupDiscover,
            title = "维护活跃精选",
            description = "首页新区块：最近还在更新、星标质量靠前的 App，停更扣分",
            entry = "底部「首页」", sinceVersion = "2.6.0",
            iconId = "explore", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "category-favorites-filter", group = SharedFeatureGroupDiscover,
            title = "收藏分组标签",
            description = "收藏过的在收藏页按分组和标签看",
            entry = "我的 → 收藏", sinceVersion = "2.6.0",
            iconId = "favorite", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "search-shots-filter", group = SharedFeatureGroupDiscover,
            title = "截图齐全精选",
            description = "首页区块挑官方截图至少三张的 App",
            entry = "底部「首页」", sinceVersion = "2.6.0",
            iconId = "search", action = null,
        ),
        featureChecklistItemEntry(
            id = "wrap-rows-audit", group = SharedFeatureGroupDiscover,
            title = "按钮行全换行",
            description = "全 App 按钮行自动换行全可见，不再横滑藏字挤压",
            entry = "各页面", sinceVersion = "2.6.0",
            iconId = "tune", action = null,
        ),
        featureChecklistItemEntry(
            id = "fresh-week-home", group = SharedFeatureGroupDiscover,
            title = "本周新版",
            description = "首页新区块：最近七天刚发布新版的 App，没有时自动隐藏",
            entry = "底部「首页」", sinceVersion = "2.7.0",
            iconId = "explore", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "fresh-week-filters", group = SharedFeatureGroupDiscover,
            title = "本周新版",
            description = "首页区块看最近七天发布新版的 App",
            entry = "底部「首页」", sinceVersion = "2.7.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "fresh-week-updates", group = SharedFeatureGroupDiscover,
            title = "更新逐个点",
            description = "更新页直接列全部可更新的，逐个点先更想更的",
            entry = "底部「更新」", sinceVersion = "2.7.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "size-vs-category", group = SharedFeatureGroupDetail,
            title = "体积信息",
            description = "详情信息行写明安装包大小，外链明说去官方页面看",
            entry = "App 详情页", sinceVersion = "2.7.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "permission-light-home", group = SharedFeatureGroupDiscover,
            title = "权限克制精选",
            description = "首页新区块：权限不超过12项且无高风险权限的 App，权限未知不冒充",
            entry = "底部「首页」", sinceVersion = "2.8.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "permission-light-filters", group = SharedFeatureGroupDiscover,
            title = "权限克制精选",
            description = "首页区块挑权限不超过12项且无高风险权限的 App",
            entry = "底部「首页」", sinceVersion = "2.8.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "permission-light-updates", group = SharedFeatureGroupDiscover,
            title = "更新写清大小",
            description = "更新页每个 App 写明版本和大小，挑着逐个更",
            entry = "底部「更新」", sinceVersion = "2.8.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "permission-light-detail", group = SharedFeatureGroupDetail,
            title = "权限克制口径",
            description = "记录权限不超过十二项且无高风险权限才算克制，未记录不冒充",
            entry = "App 详情页", sinceVersion = "2.8.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "crash-record", group = SharedFeatureGroupSettings,
            title = "上次崩溃记录",
            description = "闪退原因自动记下来，关于页可看、可复制、可清除",
            entry = "我的 → 关于 → 侦错", sinceVersion = "2.8.1",
            iconId = "verified", action = SharedFeatureActionAbout,
        ),
        featureChecklistItemEntry(
            id = "parallel-crawler", group = SharedFeatureGroupDiscover,
            title = "多路并行收集新 App",
            description = "目录每小时多路并行扫 GitHub 与 F-Droid，限流预算全局共享不超速",
            entry = "目录自动更新", sinceVersion = "2.8.1",
            iconId = "search", action = null,
        ),
        featureChecklistItemEntry(
            id = "permissive-home", group = SharedFeatureGroupDiscover,
            title = "许可证宽松精选",
            description = "首页新区块：MIT、Apache、BSD 等宽松许可证的 App，未标注不冒充",
            entry = "底部「首页」", sinceVersion = "2.9.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "permissive-filters", group = SharedFeatureGroupDiscover,
            title = "许可证宽松精选",
            description = "首页区块挑 MIT、Apache、BSD 等宽松许可证的 App",
            entry = "底部「首页」", sinceVersion = "2.9.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "permissive-updates", group = SharedFeatureGroupDiscover,
            title = "外链不混批量",
            description = "官方外链单独标出，不混进全部更新",
            entry = "底部「更新」", sinceVersion = "2.9.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "permissive-detail", group = SharedFeatureGroupDetail,
            title = "许可证宽松口径",
            description = "MIT、Apache 等宽松许可证才算，未标注不冒充",
            entry = "App 详情页", sinceVersion = "2.9.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "small-home", group = SharedFeatureGroupDiscover,
            title = "轻量小应用",
            description = "首页区块：安装包不到 10 MB 的店内 App，体积未知和官方外链不冒充小体积",
            entry = "底部「首页」", sinceVersion = "3.0.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "small-filters", group = SharedFeatureGroupDiscover,
            title = "轻量小应用",
            description = "首页区块挑安装包不到 10 MB 的店内 App",
            entry = "底部「首页」", sinceVersion = "3.0.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "small-updates", group = SharedFeatureGroupDiscover,
            title = "小包先更",
            description = "更新页写明大小，流量不多时挑小的逐个更",
            entry = "底部「更新」", sinceVersion = "3.0.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "small-detail", group = SharedFeatureGroupDetail,
            title = "小体积口径",
            description = "店内安装包不到 10 MB 才算小体积，外链或未知不冒充",
            entry = "App 详情页", sinceVersion = "3.0.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "popular-home", group = SharedFeatureGroupDiscover,
            title = "大家都在用",
            description = "首页区块：星标过万的人气 App，没记录星标的不冒充人气高",
            entry = "底部「首页」", sinceVersion = "3.1.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "popular-filters", group = SharedFeatureGroupDiscover,
            title = "大家都在用",
            description = "首页区块挑星标过万的人气 App",
            entry = "底部「首页」", sinceVersion = "3.1.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "popular-updates", group = SharedFeatureGroupDiscover,
            title = "更新不排序",
            description = "更新页不按体积星标排序，直接列全部可更新的",
            entry = "底部「更新」", sinceVersion = "3.1.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "popular-detail", group = SharedFeatureGroupDetail,
            title = "人气高口径",
            description = "记录星标过万才算人气高，没记录不冒充",
            entry = "App 详情页", sinceVersion = "3.1.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "shotrich-home", group = SharedFeatureGroupDiscover,
            title = "截图齐全精选",
            description = "首页区块：官方截图至少三张的 App，装之前先看清长什么样",
            entry = "底部「首页」", sinceVersion = "3.2.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "shotrich-filters", group = SharedFeatureGroupDiscover,
            title = "截图齐全精选",
            description = "首页区块挑官方截图至少三张的 App",
            entry = "底部「首页」", sinceVersion = "3.2.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "shotrich-updates", group = SharedFeatureGroupDiscover,
            title = "更新看说明",
            description = "更新日志一页看完所有可更新 App 的说明",
            entry = "底部「更新」", sinceVersion = "3.2.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "shotrich-detail", group = SharedFeatureGroupDetail,
            title = "截图齐全口径",
            description = "官方截图至少三张才算截图齐全，详情页能全屏看",
            entry = "App 详情页", sinceVersion = "3.2.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "profile-home", group = SharedFeatureGroupDiscover,
            title = "资料齐全精选",
            description = "首页区块：图标、截图、许可证和介绍四项全齐的 App",
            entry = "底部「首页」", sinceVersion = "3.3.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "profile-filters", group = SharedFeatureGroupDiscover,
            title = "资料齐全精选",
            description = "首页区块挑图标、截图、许可证、介绍四项全齐的 App",
            entry = "底部「首页」", sinceVersion = "3.3.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "profile-updates", group = SharedFeatureGroupDiscover,
            title = "只看可更新",
            description = "更新页只留只看可更新和全部两个选择",
            entry = "底部「更新」", sinceVersion = "3.3.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "profile-detail", group = SharedFeatureGroupDetail,
            title = "资料齐全口径",
            description = "图标、截图、许可证、介绍四项全齐才算，缺一项不冒充",
            entry = "App 详情页", sinceVersion = "3.3.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "desrich-home", group = SharedFeatureGroupDiscover,
            title = "介绍清楚精选",
            description = "首页区块：介绍至少六十字的 App，装之前先了解清楚",
            entry = "底部「首页」", sinceVersion = "3.3.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "desrich-filters", group = SharedFeatureGroupDiscover,
            title = "介绍清楚精选",
            description = "首页区块挑介绍至少六十字的 App",
            entry = "底部「首页」", sinceVersion = "3.3.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "desrich-updates", group = SharedFeatureGroupDiscover,
            title = "更新占满屏",
            description = "更新页筛选条下滑自动隐藏，列表占满屏",
            entry = "底部「更新」", sinceVersion = "3.3.0",
            iconId = "favorite", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "desrich-detail", group = SharedFeatureGroupDetail,
            title = "介绍清楚口径",
            description = "介绍至少六十字才算，短介绍不冒充，短也不代表不好",
            entry = "App 详情页", sinceVersion = "3.3.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "slim-home", group = SharedFeatureGroupDiscover,
            title = "精简首页",
            description = "默认只剩精选大卡、最近更新、大家都在用、分类宫格四组，其余区块可在排首页区块打开",
            entry = "底部「首页」", sinceVersion = "3.4.0",
            iconId = "verified", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "slim-filters", group = SharedFeatureGroupDiscover,
            title = "筛选大删",
            description = "分类、搜索、更新、评分、推荐、通知只留必要筛选",
            entry = "各页面", sinceVersion = "3.4.0",
            iconId = "tune", action = SharedFeatureActionTabCategory,
        ),
        featureChecklistItemEntry(
            id = "slim-detail", group = SharedFeatureGroupDetail,
            title = "精简详情页",
            description = "介绍全文、安装按钮、截图、信息、权限、更新说明在前，旁白卡全删",
            entry = "App 详情页", sinceVersion = "3.4.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "slim-about", group = SharedFeatureGroupDiscover,
            title = "干净关于页",
            description = "关于页去掉紫色渐变，改干净的 tonal 表面和正常文字色",
            entry = "我的 → 关于", sinceVersion = "3.4.0",
            iconId = "verified", action = null,
        ),
        featureChecklistItemEntry(
            id = "pinyin-search", group = SharedFeatureGroupDiscover,
            title = "拼音与模糊搜索",
            description = "打拼音首字母也能搜到，拼错一点也能纠回来",
            entry = "首页顶部搜索入口", sinceVersion = "1.5.0",
            iconId = "search", action = null,
            note = "首字母搜索 v0.8.0 已有",
        ),
        featureChecklistItemEntry(
            id = "search-history", group = SharedFeatureGroupDiscover,
            title = "搜索历史",
            description = "搜过的词记下来，可单删、可清空",
            entry = "搜索页", sinceVersion = "0.1.2",
            iconId = "history", action = null,
        ),
        featureChecklistItemEntry(
            id = "saved-search", group = SharedFeatureGroupDiscover,
            title = "保存的搜索",
            description = "常用关键词和分类存下来，下次一键套用",
            entry = "搜索页", sinceVersion = "1.3.0",
            iconId = "bookmark", action = null,
        ),
        featureChecklistItemEntry(
            id = "recently-viewed", group = SharedFeatureGroupDiscover,
            title = "最近看过",
            description = "刚看过的 App 在首页留个入口，可清空",
            entry = "底部「首页」", sinceVersion = "0.1.7",
            iconId = "history", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "random-pick", group = SharedFeatureGroupDiscover,
            title = "随便逛逛",
            description = "随机挑一个 App 打开，适合没目标时翻翻",
            entry = "底部「首页」", sinceVersion = "0.1.7",
            iconId = "explore", action = SharedFeatureActionTabHome,
        ),
        featureChecklistItemEntry(
            id = "newly-added", group = SharedFeatureGroupDiscover,
            title = "新收录日志",
            description = "目录最近新进了哪些 App，一页看清",
            entry = "我的 → 新收录日志", sinceVersion = "0.7.0",
            iconId = "new-releases", action = SharedFeatureActionNewly,
        ),
        featureChecklistItemEntry(
            id = "smart-recommend", group = SharedFeatureGroupDiscover,
            title = "为你推荐",
            description = "按你的收藏、评分和已装分类在本地算推荐，并写明理由",
            entry = "我的 → 为你推荐", sinceVersion = "1.6.0",
            iconId = "auto-awesome", action = SharedFeatureActionRecommend,
            note = "只在本机算，不上传任何数据",
        ),
        featureChecklistItemEntry(
            id = "category-depth", group = SharedFeatureGroupDiscover,
            title = "分类深度",
            description = "每个分类的趋势、活跃榜和质量榜",
            entry = "分类页 / 我的 → 分类深度", sinceVersion = "1.6.0",
            iconId = "insights", action = SharedFeatureActionCategoryDepth,
        ),
        featureChecklistItemEntry(
            id = "compare", group = SharedFeatureGroupDiscover,
            title = "应用对比",
            description = "选两个 App 并排比版本、大小、许可证等十几项",
            entry = "我的 → 应用对比", sinceVersion = "1.2.0",
            iconId = "compare", action = SharedFeatureActionCompare,
            note = "v1.8.0 起可导出文本 / Markdown / JSON",
        ),
        // ---- 详情与信任 ----
        featureChecklistItemEntry(
            id = "detail", group = SharedFeatureGroupDetail,
            title = "详情大白话",
            description = "作者、来源、许可证、版本大小和「来源靠谱吗」一次讲清",
            entry = "点任意 App 卡片", sinceVersion = "0.1.1",
            iconId = "apps", action = null,
        ),
        featureChecklistItemEntry(
            id = "screenshots", group = SharedFeatureGroupDetail,
            title = "官方截图画廊",
            description = "作者官方截图横滑看，可全屏放大",
            entry = "App 详情页", sinceVersion = "0.8.0",
            iconId = "photo-library", action = null,
            note = "截图数据 v0.1.3 起收录，没有就不显示、不造假图",
        ),
        featureChecklistItemEntry(
            id = "permissions", group = SharedFeatureGroupDetail,
            title = "权限大白话",
            description = "权限按用途分组解释，风险项单独标出来",
            entry = "App 详情页", sinceVersion = "0.2.2",
            iconId = "shield", action = null,
            note = "已装的读真实权限；未装的用目录数据，没有就明说",
        ),
        featureChecklistItemEntry(
            id = "licenses", group = SharedFeatureGroupDetail,
            title = "许可证说明库",
            description = "GPL、Apache、MIT 等许可证到底啥意思，大白话版",
            entry = "我的 → 许可证说明", sinceVersion = "0.1.8",
            iconId = "gavel", action = SharedFeatureActionLicenses,
        ),
        featureChecklistItemEntry(
            id = "version-history", group = SharedFeatureGroupDetail,
            title = "版本历史",
            description = "这个 App 以前的版本和每次更新了什么",
            entry = "App 详情页", sinceVersion = "0.6.0",
            iconId = "history", action = null,
        ),
        featureChecklistItemEntry(
            id = "similar", group = SharedFeatureGroupDetail,
            title = "同类与同作者推荐",
            description = "详情页底部推同分类、同作者的 App，并说明理由",
            entry = "App 详情页底部", sinceVersion = "0.1.6",
            iconId = "recommend", action = null,
        ),
        featureChecklistItemEntry(
            id = "personal-rating", group = SharedFeatureGroupDetail,
            title = "个人评分与笔记",
            description = "给 App 打自己的分、记一句话，只存在本机",
            entry = "App 详情页 / 我的 → 我的评分",
            sinceVersion = "1.4.0",
            iconId = "star", action = SharedFeatureActionRatings,
        ),
        featureChecklistItemEntry(
            id = "share-card", group = SharedFeatureGroupDetail,
            title = "分享与分享卡图片",
            description = "把 App 分享给朋友，可生成一张带图标的卡片图",
            entry = "App 详情页分享按钮", sinceVersion = "1.9.0",
            iconId = "share", action = null,
            note = "文字分享 v0.1.3 已有；个人笔记默认不进分享卡",
        ),
        // ---- 下载与安装 ----
        featureChecklistItemEntry(
            id = "in-store-download", group = SharedFeatureGroupDownload,
            title = "商店内下载与校验安装",
            description = "在商店里直接下载，装之前核包名、校验值和签名",
            entry = "App 详情页安装按钮", sinceVersion = "0.1.0",
            iconId = "download", action = null,
            note = "包只从作者官方源下，本站不存包、不做镜像",
        ),
        featureChecklistItemEntry(
            id = "external-link", group = SharedFeatureGroupDownload,
            title = "官方外链",
            description = "许可证不允许代下发的项目，跳官方页自己下载",
            entry = "App 详情页", sinceVersion = "0.1.1",
            iconId = "open-in-new", action = null,
        ),
        featureChecklistItemEntry(
            id = "download-queue", group = SharedFeatureGroupDownload,
            title = "下载队列",
            description = "排队、进行、完成统一管理，并发数可调",
            entry = "我的 → 下载队列", sinceVersion = "0.1.4",
            iconId = "queue", action = SharedFeatureActionQueue,
        ),
        featureChecklistItemEntry(
            id = "resume-retry", group = SharedFeatureGroupDownload,
            title = "断点续传与自动重试",
            description = "断网或失败后从已下的地方接着下，自动重试几次",
            entry = "下载时自动", sinceVersion = "0.6.0",
            iconId = "refresh", action = null,
        ),
        featureChecklistItemEntry(
            id = "pause-cancel", group = SharedFeatureGroupDownload,
            title = "暂停 / 继续 / 取消下载",
            description = "单个和全部下载都能暂停、继续或取消",
            entry = "下载队列 / App 详情页", sinceVersion = "1.1.0",
            iconId = "pause", action = SharedFeatureActionQueue,
            note = "取消下载 v0.5.0 已有，真暂停 v1.1.0 接线",
        ),
        featureChecklistItemEntry(
            id = "speed-limit", group = SharedFeatureGroupDownload,
            title = "下载限速",
            description = "给下载设个速度上限，不抢别的 App 的网",
            entry = "我的 → 设置", sinceVersion = "1.2.0",
            iconId = "speed", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "offline-packages", group = SharedFeatureGroupDownload,
            title = "离线安装包",
            description = "下好的安装包留着，没网也能装，可清理",
            entry = "我的 → 离线安装包", sinceVersion = "0.7.0",
            iconId = "inventory", action = SharedFeatureActionOffline,
        ),
        featureChecklistItemEntry(
            id = "auto-install", group = SharedFeatureGroupDownload,
            title = "下载完成自动安装",
            description = "可选开关：校验通过后自动调起系统安装器，最后一步仍由你确认",
            entry = "我的 → 设置", sinceVersion = "0.8.0",
            iconId = "check-circle", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "offline-mode", group = SharedFeatureGroupDownload,
            title = "离线模式",
            description = "开着时不拉目录、不下新包、不拉新图，缓存和离线包照常可用",
            entry = "我的 → 设置", sinceVersion = "1.2.0",
            iconId = "cloud-off", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "download-records", group = SharedFeatureGroupDownload,
            title = "下载记录",
            description = "下过哪些 App、成没成、下了多大，都能查",
            entry = "我的 → 下载记录", sinceVersion = "0.1.0",
            iconId = "history", action = SharedFeatureActionRecords,
        ),
        featureChecklistItemEntry(
            id = "traffic-stats", group = SharedFeatureGroupDownload,
            title = "流量统计",
            description = "下载用了多少流量，按网络类型估算并明说估算",
            entry = "我的 → 流量统计", sinceVersion = "1.6.0",
            iconId = "bar-chart", action = SharedFeatureActionTraffic,
        ),
        featureChecklistItemEntry(
            id = "monthly-report", group = SharedFeatureGroupDownload,
            title = "存储与流量月报",
            description = "按月的流量和存储占用，可导出",
            entry = "我的 → 存储与流量月报", sinceVersion = "1.8.0",
            iconId = "assessment", action = SharedFeatureActionMonthly,
        ),
        featureChecklistItemEntry(
            id = "storage-manager", group = SharedFeatureGroupDownload,
            title = "存储占用管理",
            description = "缓存、离线包、记录各占多少，一键清理",
            entry = "我的 → 存储占用管理", sinceVersion = "1.3.0",
            iconId = "storage", action = SharedFeatureActionStorage,
        ),
        // ---- 更新与提醒 ----
        featureChecklistItemEntry(
            id = "updates", group = SharedFeatureGroupUpdates,
            title = "更新检测",
            description = "本机已装 App 和目录版本对比，有新版列出来",
            entry = "底部「更新」", sinceVersion = "0.1.0",
            iconId = "system-update", action = SharedFeatureActionTabUpdates,
            note = "签名和目录不一致的单独标注，不强行覆盖",
        ),
        featureChecklistItemEntry(
            id = "batch-update", group = SharedFeatureGroupUpdates,
            title = "批量更新",
            description = "全部更新一次排队下完，总进度、速度、剩余都看得见",
            entry = "底部「更新」", sinceVersion = "0.7.0",
            iconId = "system-update", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "ignore-updates", group = SharedFeatureGroupUpdates,
            title = "忽略更新",
            description = "某个 App 的新版先不看，可批量忽略和恢复",
            entry = "底部「更新」", sinceVersion = "0.1.7",
            iconId = "notifications-off", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "signature-mismatch", group = SharedFeatureGroupUpdates,
            title = "签名不一致标注",
            description = "已装版本与目录包不是同一作者签名时单独标注，不强行覆盖",
            entry = "底部「更新」", sinceVersion = "0.1.0",
            iconId = "verified", action = SharedFeatureActionTabUpdates,
        ),
        featureChecklistItemEntry(
            id = "update-notify", group = SharedFeatureGroupUpdates,
            title = "更新提醒通知",
            description = "目录刷新发现已装 App 有新版时发系统通知，可开关，忽略的不打扰",
            entry = "我的 → 设置", sinceVersion = "0.9.0",
            iconId = "notifications-active", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "changelog-aggregate", group = SharedFeatureGroupUpdates,
            title = "更新日志聚合",
            description = "所有可更新 App 的更新说明一页看完",
            entry = "我的 → 更新日志聚合", sinceVersion = "1.3.0",
            iconId = "menu-book", action = SharedFeatureActionChangelog,
        ),
        featureChecklistItemEntry(
            id = "app-subscription", group = SharedFeatureGroupUpdates,
            title = "单应用更新订阅",
            description = "盯住某个 App，它一更新就提醒你",
            entry = "App 详情页", sinceVersion = "1.2.0",
            iconId = "notifications-active", action = SharedFeatureActionSubscriptions,
        ),
        featureChecklistItemEntry(
            id = "catalog-subscription", group = SharedFeatureGroupUpdates,
            title = "分类 / 作者订阅",
            description = "订阅一个分类或作者，有新 App 收录就提醒",
            entry = "我的 → 订阅管理", sinceVersion = "1.9.0",
            iconId = "notifications-active", action = SharedFeatureActionSubscriptions,
        ),
        featureChecklistItemEntry(
            id = "update-policy", group = SharedFeatureGroupUpdates,
            title = "更新策略",
            description = "自动更新的时段、仅充电、仅 Wi-Fi 组合条件",
            entry = "我的 → 更新策略", sinceVersion = "1.7.0",
            iconId = "tune", action = SharedFeatureActionUpdatePolicy,
        ),
        featureChecklistItemEntry(
            id = "inbox", group = SharedFeatureGroupUpdates,
            title = "通知中心",
            description = "更新、下载完成、目录变更统一收件箱",
            entry = "我的 → 通知中心", sinceVersion = "1.5.0",
            iconId = "inbox", action = SharedFeatureActionInbox,
        ),
        featureChecklistItemEntry(
            id = "self-update", group = SharedFeatureGroupUpdates,
            title = "商店自查更新",
            description = "TuxunOpen 自己有新版时在商店里就能更新",
            entry = "我的 → 设置 / 关于", sinceVersion = "0.1.9",
            iconId = "system-update", action = SharedFeatureActionSettings,
        ),
        // ---- 我的与收藏 ----
        featureChecklistItemEntry(
            id = "favorites", group = SharedFeatureGroupPersonal,
            title = "收藏与分组",
            description = "收藏 App、自建分组、按组批量下载",
            entry = "我的 → 我的收藏", sinceVersion = "0.1.2",
            iconId = "favorite", action = SharedFeatureActionFavorites,
            note = "分组 v1.3.0 加入",
        ),
        featureChecklistItemEntry(
            id = "favorites-share", group = SharedFeatureGroupPersonal,
            title = "收藏夹分享与导入",
            description = "收藏夹生成分享文本或短码，别人粘贴就能导入",
            entry = "我的 → 收藏夹分享", sinceVersion = "1.7.0",
            iconId = "share", action = SharedFeatureActionFavShare,
            note = "导入前有预览，确认了才落盘",
        ),
        featureChecklistItemEntry(
            id = "installed", group = SharedFeatureGroupPersonal,
            title = "已装清单",
            description = "目录里你装了哪些、占多大，可导出清单",
            entry = "我的 → 已装清单", sinceVersion = "0.1.0",
            iconId = "apps", action = SharedFeatureActionInstalled,
        ),
        featureChecklistItemEntry(
            id = "batch-manage", group = SharedFeatureGroupPersonal,
            title = "批量管理",
            description = "已装 App 批量更新、卸载、导出",
            entry = "我的 → 批量管理", sinceVersion = "1.5.0",
            iconId = "checklist", action = SharedFeatureActionBatch,
        ),
        featureChecklistItemEntry(
            id = "app-health", group = SharedFeatureGroupPersonal,
            title = "应用健康体检",
            description = "已装 App 的过期、停更、权限风险一页报告",
            entry = "我的 → 应用健康体检", sinceVersion = "1.6.0",
            iconId = "health", action = SharedFeatureActionAppHealth,
        ),
        featureChecklistItemEntry(
            id = "share-my-list", group = SharedFeatureGroupPersonal,
            title = "分享我的清单",
            description = "收藏和已装的 App 一键分享成文本",
            entry = "我的 → 分享我的清单", sinceVersion = "0.1.9",
            iconId = "share", action = SharedFeatureActionTabMy,
        ),
        // ---- 目录与统计 ----
        featureChecklistItemEntry(
            id = "store-stats", group = SharedFeatureGroupCatalog,
            title = "商店统计",
            description = "收录了多少、都从哪来、体积分布",
            entry = "我的 → 商店统计", sinceVersion = "0.1.3",
            iconId = "bar-chart", action = SharedFeatureActionStats,
        ),
        featureChecklistItemEntry(
            id = "catalog-health", group = SharedFeatureGroupCatalog,
            title = "目录健康度",
            description = "图标、截图、权限清单的覆盖率和缺口名单",
            entry = "我的 → 目录健康度", sinceVersion = "0.8.0",
            iconId = "verified", action = SharedFeatureActionHealth,
        ),
        featureChecklistItemEntry(
            id = "catalog-distribution", group = SharedFeatureGroupCatalog,
            title = "目录分布",
            description = "许可证、来源、体积等多个维度的分布图",
            entry = "我的 → 目录分布", sinceVersion = "1.7.0",
            iconId = "pie-chart", action = SharedFeatureActionCatalogViz,
        ),
        featureChecklistItemEntry(
            id = "catalog-changes", group = SharedFeatureGroupCatalog,
            title = "目录变更中心",
            description = "目录每次刷新新增、移除、更新了什么",
            entry = "我的 → 目录变更中心", sinceVersion = "1.4.0",
            iconId = "history", action = SharedFeatureActionChanges,
        ),
        featureChecklistItemEntry(
            id = "catalog-coverage", group = SharedFeatureGroupCatalog,
            title = "目录覆盖报告",
            description = "目录规模和每项资料的覆盖率，缺口点名到 App",
            entry = "我的 → 目录覆盖报告", sinceVersion = "2.0.0",
            iconId = "dataset", action = SharedFeatureActionCoverage,
            note = "本版新增",
        ),
        featureChecklistItemEntry(
            id = "feature-checklist", group = SharedFeatureGroupCatalog,
            title = "全功能清单",
            description = "商店全部功能一页核对，写明入口在哪",
            entry = "我的 → 全功能清单", sinceVersion = "2.0.0",
            iconId = "checklist", action = SharedFeatureActionFeatures,
            note = "本版新增，也就是你正在看的这页",
        ),
        featureChecklistItemEntry(
            id = "catalog-mirror", group = SharedFeatureGroupCatalog,
            title = "目录镜像源",
            description = "官方源拉不到时自动换公共镜像，界面明说当前源",
            entry = "我的 → 设置", sinceVersion = "1.3.0",
            iconId = "cloud", action = SharedFeatureActionSettings,
            note = "镜像只供目录数据，安装包仍从官方源下",
        ),
        featureChecklistItemEntry(
            id = "offline-catalog", group = SharedFeatureGroupCatalog,
            title = "离线目录兜底",
            description = "没网也能逛缓存或包内目录，顶部如实标注离线",
            entry = "打开商店自动", sinceVersion = "0.1.0",
            iconId = "cloud-off", action = SharedFeatureActionRefreshCatalog,
        ),
        // ---- 设置与系统 ----
        featureChecklistItemEntry(
            id = "settings", group = SharedFeatureGroupSettings,
            title = "设置",
            description = "目录刷新、仅 Wi-Fi 下载、提醒等开关",
            entry = "我的 → 设置", sinceVersion = "0.1.0",
            iconId = "settings", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "appearance", group = SharedFeatureGroupSettings,
            title = "外观与字号",
            description = "深色、AMOLED 纯黑、动态颜色和多档字号",
            entry = "我的 → 设置", sinceVersion = "0.1.8",
            iconId = "palette", action = SharedFeatureActionSettings,
            note = "AMOLED 档 v0.8.0 加入，五档字号 v1.4.0",
        ),
        featureChecklistItemEntry(
            id = "haptics", group = SharedFeatureGroupSettings,
            title = "震动反馈",
            description = "点按、切换、成功、失败有不同震动，可总开关关闭",
            entry = "我的 → 设置", sinceVersion = "0.1.0",
            iconId = "vibration", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "landscape", group = SharedFeatureGroupSettings,
            title = "横屏与大屏适配",
            description = "详情页横屏双栏，列表和长文字在各种屏幕上都能滚到底",
            entry = "旋转屏幕自动生效", sinceVersion = "1.1.0",
            iconId = "screen-rotation", action = null,
        ),
        featureChecklistItemEntry(
            id = "home-layout", group = SharedFeatureGroupSettings,
            title = "首页区块自定义",
            description = "首页各分区显隐和顺序自己排",
            entry = "我的 → 首页区块", sinceVersion = "1.4.0",
            iconId = "tune", action = SharedFeatureActionHomeLayout,
        ),
        featureChecklistItemEntry(
            id = "backup", group = SharedFeatureGroupSettings,
            title = "备份导出与导入",
            description = "收藏、设置、订阅等打包成文本，换机粘贴恢复",
            entry = "我的 → 设置", sinceVersion = "0.8.0",
            iconId = "backup", action = SharedFeatureActionSettings,
        ),
        featureChecklistItemEntry(
            id = "widget", group = SharedFeatureGroupSettings,
            title = "桌面小部件",
            description = "桌面上直接看待更新数和推荐，点进去就是对应页",
            entry = "我的 → 桌面小部件", sinceVersion = "1.8.0",
            iconId = "widgets", action = SharedFeatureActionWidget,
        ),
        featureChecklistItemEntry(
            id = "shortcuts", group = SharedFeatureGroupSettings,
            title = "长按快捷方式",
            description = "长按商店图标直达更新、收藏、推荐等页",
            entry = "桌面长按 TuxunOpen 图标", sinceVersion = "1.7.0",
            iconId = "rocket", action = SharedFeatureActionTabMy,
        ),
        featureChecklistItemEntry(
            id = "onboarding", group = SharedFeatureGroupSettings,
            title = "新手引导",
            description = "第一次打开三页讲清商店怎么用",
            entry = "首次启动自动", sinceVersion = "1.0.0",
            iconId = "tips", action = SharedFeatureActionReopenOnboarding,
        ),
        featureChecklistItemEntry(
            id = "performance", group = SharedFeatureGroupSettings,
            title = "性能与内存",
            description = "启动和目录加载耗时记录在本机，可自查",
            entry = "我的 → 性能与内存", sinceVersion = "1.9.0",
            iconId = "speed", action = SharedFeatureActionPerformance,
        ),
        featureChecklistItemEntry(
            id = "help-center", group = SharedFeatureGroupSettings,
            title = "帮助中心",
            description = "常见问题分组可搜索，答案下直达对应页面",
            entry = "我的 → 帮助中心", sinceVersion = "2.0.0",
            iconId = "help", action = SharedFeatureActionHelp,
        ),
        featureChecklistItemEntry(
            id = "about", group = SharedFeatureGroupSettings,
            title = "关于与日志导出",
            description = "版本历程、源码、许可证和侦错日志导出",
            entry = "我的 → 关于", sinceVersion = "0.1.0",
            iconId = "info", action = SharedFeatureActionAbout,
        )
    )

    val totalCount get() = items.sizeEntry()

    /** Rows that navigate somewhere when tapped. */
    internal val navigableCount: Int by lazy {
        // Perf (v6.65.0): count{} lambda pass; count
        // directly. Same number.
        var count = 0
        for (item in items) {
            if (item.isNavigable) count++
        }
        count
    }

    // Built once: the page asks per recomposition / keystroke,
    // and re-filtering the whole list per group each time is
    // pure waste for a static inventory.
    private val groupedCache: Map<FeatureGroup, List<FeatureChecklistItem>>
        by lazy {
            // Perf (v6.65.0): groupBy copied through a
            // lambda pass; bucket directly (group order
            // and row order unchanged).
            val out = LinkedHashMap<
                FeatureGroup,
                ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>>()
            for (item in items) {
                out.getOrPutEntry(item.group) { arrayListEntry() }
                    .addEntry(item)
            }
            out
        }

    private val byIdCache: Map<String, FeatureChecklistItem>
        by lazy {
            // Perf (v6.65.0): associateBy lambda pass;
            // fill the index directly.
            val out =
                linkedHashMapEntry<String, FeatureChecklistItem>((items.sizeEntry() * 2).coerceAtMostEntry(512))
            for (item in items) out[item.id] = item
            out
        }

    /** Items of one group, in checklist order. */
    private fun byGroup(group: FeatureGroup): List<FeatureChecklistItem> =
        groupedCache[group] ?: emptyListEntry()

    /** Group -> items, every group present even if empty. */
    fun grouped(): Map<FeatureGroup, List<FeatureChecklistItem>> {
        // Perf (v6.65.0): associateWith lambda pass;
        // fill the map directly. Same groups/order.
        val out = LinkedHashMap<
            FeatureGroup, List<FeatureChecklistItem>>()
        for (group in FeatureGroup.entries) {
            out[group] = byGroupFeatureChecklistEntry(group)
        }
        return out
    }

    /** One item by its stable id, or null. */
    fun item(id: String): FeatureChecklistItem? = byIdCache[id]

    /** Search across title/description/entry; blank = all. */
    fun search(query: String): List<FeatureChecklistItem> =
        search(query, group = null)

    /**
     * Search within one group (null = every group): the exact
     * filter the checklist page applies, so the UI keeps no
     * filtering logic of its own.
     */
    // Perf (v10.22.0): the checklist is static
    // in-package data, yet every keystroke
    // re-scanned it and every share/export tap
    // rebuilt the whole text. One cache per
    // (query, group) and per version label
    // serves repeats; same hits, same export
    // text word for word. UI-thread callers.
    private var searchCacheQuery: String? = null
    private var searchCacheGroup: FeatureGroup? = null
    private var searchCacheHits:
        List<FeatureChecklistItem>? = null
    private var shareCacheLabel: String? = null
    private var shareCacheText: String? = null
    private var markdownCacheLabel: String? = null
    private var markdownCacheText: String? = null

    fun search(
        query: String,
        group: FeatureGroup?,
    ): List<FeatureChecklistItem> {
        val cachedHits = searchCacheHits
        if (cachedHits != null &&
            searchCacheQuery == query &&
            searchCacheGroup == group
        ) {
            return cachedHits
        }
        val built = searchUncached(query, group)
        searchCacheQuery = query
        searchCacheGroup = group
        searchCacheHits = built
        return built
    }

    private inline fun searchUncached(
        query: String,
        group: FeatureGroup?,
    ): List<FeatureChecklistItem> {
        val pool = if (group == null) items else byGroupFeatureChecklistEntry(group)
        // Perf (v10.8.0): trim+lowercase the query
        // once here instead of once per item inside
        // matches(). Blank still returns the pool.
        val q = query.trimEntry().lowercaseRootEntry()
        if (q.isEmptyEntry()) return pool
        // Perf (v6.65.0): filter copied the hits;
        // collect directly. Same items, same order.
        val out = ArrayList<
            com.tuxunopen.android.data
                .FeatureChecklistItem>()
        for (item in pool) {
            if (item.matchesPrepared(q)) out.addEntry(item)
        }
        return out
    }

    /** "共 71 项功能，分 7 组" headline. */
    internal fun summaryLine(): String =
        "共 $totalCount 项功能，分 ${FeatureGroup.entries.sizeEntry()} 组，" +
    "每项都写了入口在哪、哪个版本起有。"

    /**
     * Plain-text export, grouped, safe to share.
     * [versionLabel] is the running store version as the UI
     * spells it (e.g. "2.1.0"); blank omits it instead of
     * printing a stale hardcoded one.
     */
    internal fun toShareText(versionLabel: String = ""): String {
        val cached = shareCacheText
        if (cached != null &&
            shareCacheLabel == versionLabel
        ) {
            return cached
        }
        val built = buildShareText(versionLabel)
        shareCacheLabel = versionLabel
        shareCacheText = built
        return built
    }

    private fun buildShareText(versionLabel: String): String {
        val sb = StringBuilder()
        sb.appendLineEntry(
            "TuxunOpen 全功能清单" +
                if (versionLabel.isBlankEntry()) {
                    ""
                } else {
                    "（v$versionLabel）"
                }
        )
        sb.appendLineEntry(summaryLineFeatureChecklistEntry())
        for (group in FeatureGroup.entries) {
            val groupItems = byGroupFeatureChecklistEntry(group)
            if (groupItems.isEmptyEntry()) continue
            sb.appendLineEntry()
            sb.appendLineEntry("「${group.label}」${group.description}")
            for (item in groupItems) {
                sb.appendLineEntry(
                    "- ${item.title}（${item.sinceLabel}）" +
                    "：${item.description}。入口：${item.entry}"
                )
                if (item.note.isNotBlankEntry()) {
                    sb.appendLineEntry("  ${item.note}")
                }
            }
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** Markdown export with the same content as [toShareText]. */
    internal fun toMarkdown(versionLabel: String = ""): String {
        val cached = markdownCacheText
        if (cached != null &&
            markdownCacheLabel == versionLabel
        ) {
            return cached
        }
        val built = buildMarkdown(versionLabel)
        markdownCacheLabel = versionLabel
        markdownCacheText = built
        return built
    }

    private fun buildMarkdown(versionLabel: String): String {
        val sb = StringBuilder()
        sb.appendLineEntry(
            "# TuxunOpen 全功能清单" +
                if (versionLabel.isBlankEntry()) {
                    ""
                } else {
                    "（v$versionLabel）"
                }
        )
        sb.appendLineEntry()
        sb.appendLineEntry(summaryLineFeatureChecklistEntry())
        for (group in FeatureGroup.entries) {
            val groupItems = byGroupFeatureChecklistEntry(group)
            if (groupItems.isEmptyEntry()) continue
            sb.appendLineEntry()
            sb.appendLineEntry("## ${group.label}")
            sb.appendLineEntry()
            sb.appendLineEntry(group.description)
            sb.appendLineEntry()
            for (item in groupItems) {
                sb.appendLineEntry(
                    "- **${item.title}**（${item.sinceLabel}）" +
                    "：${item.description}。入口：${item.entry}" +
                    if (item.note.isNotBlankEntry()) {
                        "（${item.note}）"
                    } else {
                        ""
                    }
                )
            }
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** JSON export: groups with their items, ids included. */
    internal fun toJson(versionLabel: String = ""): JSONObject {
        val groupsArr = jsonArrayOfEntry(
            FeatureGroup.entries,
        ) { group ->
            val itemsArr = jsonArrayOfEntry(byGroupFeatureChecklistEntry(group)) { item ->
                    jsonObjectEntry()
                        .putEntry("id", item.id)
                        .putEntry("title", item.title)
                        .putEntry("description", item.description)
                        .putEntry("entry", item.entry)
                        .putEntry("sinceVersion", item.sinceVersion)
                        .putEntry("note", item.note)
                        .putEntry("iconId", item.iconId)
                        .putEntry(
                            "action",
                            item.action?.id ?: SharedJsonNull
                        )
            }
            jsonObjectEntry()
                .putEntry("id", group.id)
                .putEntry("label", group.label)
                .putEntry("description", group.description)
                .putEntry("items", itemsArr)
        }
        return jsonObjectEntry()
            .putEntry("kind", "tuxunopen-feature-checklist")
            .putEntry("version", versionLabel)
            .putEntry("totalCount", totalCount)
            .putEntry("groups", groupsArr)
    }

private fun summaryLineFeatureChecklistEntry(): String =
summaryLine()

private fun byGroupFeatureChecklistEntry(group: FeatureGroup): List<FeatureChecklistItem> =
byGroup(group)
}

// ---------------------------------------------------------------------
// 目录规模与覆盖报告 (catalog scale + field coverage)
// ---------------------------------------------------------------------

/**
 * Coverage of one catalog field. [coveredCount] of
 * [applicableCount] apps carry it; apps it does not apply to
 * (e.g. stars for F-Droid apps) are in neither number, and
 * [missingApps] names exactly the applicable apps without it,
 * sorted by name, so the report page can link straight to them.
 * [note] explains what a gap means in plain language, including
 * when "missing" really means "not collected yet".
 */
// Perf (v10.47.0): @Immutable - every field
// is a val and the collections are never
// mutated after construction (edits copy),
// so Compose can skip rows handed the same
// or an equal instance instead of treating
// List/Map/Set fields as unstable.
@Immutable
data class CoverageMetric(
    val id: String,
    val label: String,
    val coveredCount: Int,
    val applicableCount: Int,
    val missingApps: List<CatalogApp>,
    val note: String,
    /** Counts toward the completeness score (core display data). */
    val isCore: Boolean = false,
) {
    /** 0..100, or -1 when the field applies to no app at all. */
    val percent
        get() = if (applicableCount <= 0) {
            -1.0
        } else {
            coveredCount * 100.0 / applicableCount
        }

    /** "90.2%" / "不适用". */
    val percentLabel
        get() = if (percent < 0) {
            "不适用"
        } else {
            formatPercentLabelEntry(percent)
        }

    /** "46 / 51 个 · 90.2%" row line. */
    val countLabel
        get() = if (applicableCount <= 0) {
            "没有适用的 App"
        } else {
            "$coveredCount / $applicableCount 个 · $percentLabel"
        }

    val isComplete
        get() = applicableCount > 0 && missingApps.isEmptyEntry()

    /** 0f..1f for a progress bar; 0 when not applicable. */
    val fraction
        get() = if (applicableCount <= 0) {
            0f
        } else {
            (coveredCount.toFloatEntry() / applicableCount.toFloatEntry())
                .coerceInEntry(0f, 1f)
        }
}

/**
 * Release-freshness buckets over the whole catalog, by
 * [CatalogApp.publishedAt] age at report time. [unknownDate]
 * counts apps with no parseable date — they are in no other
 * bucket, so the five counts always sum to the catalog size.
 * Freshness describes the catalog, not app quality: an old
 * release can still be the right tool.
 */
@Immutable
data class CatalogFreshnessBuckets(
    val fresh30: Int,
    val days31To90: Int,
    val days91To365: Int,
    val olderThan365: Int,
    val unknownDate: Int,
) {
    val total
        get() = fresh30 + days31To90 + days91To365 +
            olderThan365 + unknownDate

    /** (label, count) rows in page order, for bar rendering. */
    fun rows(): List<Pair<String, Int>> = listOfDirect(
        "近 30 天有新版" to fresh30,
        "31–90 天前更新" to days31To90,
        "91–365 天前更新" to days91To365,
        "超过一年没更新" to olderThan365,
        "发布时间未知" to unknownDate
    )
}

/** Apps sharing one id or package name: a catalog data fault. */
@Immutable
data class CatalogDuplicateGroup(
    /** "id" or "packageName". */
    val kind: String,
    val key: String,
    val apps: List<CatalogApp>,
) {
    val label
        get() = if (kind == "packageName") {
            "包名重复：$key（${apps.sizeEntry()} 个）"
        } else {
            "条目 id 重复：$key（${apps.sizeEntry()} 个）"
        }
}

/**
 * The whole coverage report for one catalog snapshot.
 * [distribution] carries the scale slices (category / source /
 * origin / policy / license / size) computed by the v1.7.0
 * stats code; the counts here add what that page does not show
 * (authors, featured/stale, screenshot and history totals,
 * duplicates) and [metrics] adds per-field coverage with named
 * gaps.
 */
@Immutable
data class CatalogCoverageReport(
    /** Catalog generation time as the catalog spells it, "" = unknown. */
    val generatedAt: String,
    val totalCount: Int,
    val distribution: CatalogDistributionStats,
    val metrics: List<CoverageMetric>,
    val categoryCount: Int,
    val authorCount: Int,
    val licenseCount: Int,
    val inStoreCount: Int,
    val externalCount: Int,
    val curatedCount: Int,
    val autoCount: Int,
    val featuredCount: Int,
    val staleCount: Int,
    val screenshotTotal: Int,
    val historyEntryTotal: Int,
    val duplicateGroups: List<CatalogDuplicateGroup>,
    /** Apps the crawler has quality-scored (quality >= 0). */
    val qualityScoredCount: Int = 0,
    /** Mean quality over scored apps, -1 when none scored. */
    val qualityAverage: Int = -1,
    /** Apps the crawler has health-scored (healthScore >= 0). */
    val healthScoredCount: Int = 0,
    /** Mean health over scored apps, -1 when none scored. */
    val healthAverage: Int = -1,
    /** Release-age buckets; see [CatalogFreshnessBuckets]. */
    val freshness: CatalogFreshnessBuckets =
        catalogFreshnessBucketsEntry(0, 0, 0, 0, 0),
) {
    val isEmpty get() = totalCount == 0

    /** Sum of known APK sizes (delegates to [distribution]). */
    val apkTotalBytes get() = distribution.totalKnownBytes

    /** Apps with a known APK size. */
    val apkSizedCount get() = distribution.knownSizeCount

    /** Median known APK size, 0 when none known. */
    val apkMedianBytes get() = distribution.medianSizeBytes

    /**
     * Mean coverage across ALL metrics (each over its own
     * applicable set), 0..100, -1 when nothing applies. This
     * is the page's "资料平均覆盖约 X%" headline figure.
     */
    val averageCoveragePercent: Int
        get() {
            // Perf (v6.50.0): filter + map + average
            // was three passes; sum in one, in the
            // same order, so the mean is identical.
            var sum = 0.0
            var count = 0
            for (metric in metrics) {
                if (metric.applicableCount > 0) {
                    sum += metric.percent
                    count++
                }
            }
            if (count == 0) return -1
            return (sum / count).toIntEntry().coerceInEntry(0, 100)
        }

    /**
     * Mean coverage of the core display fields, 0..100, or -1
     * for an empty catalog. Data completeness only; it says
     * nothing about app quality.
     */
    val completenessScore: Int
        get() {
            // Perf (v6.50.0): one pass, as above.
            var sum = 0.0
            var count = 0
            for (metric in metrics) {
                if (metric.isCore &&
                    metric.applicableCount > 0
                ) {
                    sum += metric.percent
                    count++
                }
            }
            if (count == 0) return -1
            return (sum / count).toIntEntry().coerceInEntry(0, 100)
        }

    /** Core metrics with gaps, worst coverage first. */
    val weakestCoreMetrics: List<CoverageMetric>
        get() {
            // Perf (v6.50.0): collect in one pass and
            // sort in place (stable); same order.
            val core = arrayListEntry<CoverageMetric>(metrics.sizeEntry())
            for (metric in metrics) {
                if (metric.isCore &&
                    metric.applicableCount > 0
                ) {
                    core.addEntry(metric)
                }
            }
            core.sortByDoubleEntry { it.percent }
            return core
        }

    fun metric(id: String): CoverageMetric? =
        metrics.firstEntry { it.id == id }

    /** One plain paragraph for the report header. */
    fun summaryLine(): String {
        if (isEmpty) return "目录是空的，还没有可报告的收录。"
        val sb = StringBuilder()
        sb.appendEntry(
            "目录共 $totalCount 个 App、$categoryCount 个分类、" +
            "$authorCount 位作者、$licenseCount 种许可证；" +
            "商店内可下 $inStoreCount 个，官方外链 $externalCount 个。"
        )
        if (completenessScore >= 0) {
            sb.appendEntry("核心资料齐全度 $completenessScore 分（满分 100）。")
        }
        val weakest = weakestCoreMetrics.firstEntry {
            !it.isComplete
        }
        if (weakest != null) {
            sb.appendEntry(
                "最缺的是「${weakest.label}」" +
                "（${weakest.countLabel}）。"
            )
        }
        if (duplicateGroups.isNotEmptyEntry()) {
            sb.appendEntry(
                "另有 ${duplicateGroups.sizeEntry()} 组重复条目要修。"
            )
        }
        return sb.toStringEntry()
    }

    /**
     * Plain-text export: scale, every metric, named gaps capped.
     * The meta parameters are the facts only the UI/state knows
     * (running store version, which source served this catalog,
     * when it was fetched); blank/false values are omitted, so
     * the export never invents provenance.
     */
    fun toShareText(
        gapLimit: Int = 10,
        storeVersion: String = "",
        sourceLabel: String = "",
        fetchedAtLabel: String = "",
        sourceFellBack: Boolean = false,
        refreshError: String = "",
    ): String {
        val sb = StringBuilder()
        sb.appendLineEntry("TuxunOpen 目录覆盖报告")
        if (storeVersion.isNotBlankEntry()) {
            sb.appendLineEntry("商店版本 v$storeVersion，目录共 $totalCount 个 App")
        }
        if (generatedAt.isNotBlankEntry()) {
            sb.appendLineEntry("目录生成于 ${formatDateEntry(generatedAt)}")
        }
        if (sourceLabel.isNotBlankEntry()) {
            sb.appendLineEntry(
                "目录来源 $sourceLabel" +
                    if (fetchedAtLabel.isNotBlankEntry()) {
                        "，本机拉取于 $fetchedAtLabel"
                    } else {
                        ""
                    }
            )
        }
        if (sourceFellBack) {
            sb.appendLineEntry("镜像回退：所选镜像拉取失败，这份目录来自官方源")
        }
        if (refreshError.isNotBlankEntry()) {
            sb.appendLineEntry("最近刷新：$refreshError")
        }
        sb.appendLineEntry(summaryLine())
        sb.appendLineEntry()
        sb.appendLineEntry("「规模」")
        sb.appendLineEntry(
            "精选收录 $curatedCount 个，自动发现 $autoCount 个；" +
            "精选推荐 $featuredCount 个，疑似停更 $staleCount 个。"
        )
        sb.appendLineEntry(
            "官方截图共 $screenshotTotal 张，" +
            "版本历史共 $historyEntryTotal 条。"
        )
        if (apkSizedCount > 0) {
            sb.appendLineEntry(
                "安装包总体积 ${formatSizeEntry(apkTotalBytes)}" +
                    "（$apkSizedCount 个有体积数据），" +
                    "单个包中位体积 ${formatSizeEntry(apkMedianBytes)}。"
            )
        }
        if (qualityAverage >= 0 || healthAverage >= 0) {
            sb.appendLineEntry(
                "平均质量分 " +
                    if (qualityAverage >= 0) {
                        "$qualityAverage 分（$qualityScoredCount 个已打分）"
                    } else {
                        "还没打分"
                    } +
                    "，平均健康分 " +
                    if (healthAverage >= 0) {
                        "$healthAverage 分（$healthScoredCount 个已打分）"
                    } else {
                        "还没打分"
                    } + "。"
            )
        }
        sb.appendLineEntry(
            "更新新鲜度：" + freshness.rows()
                .joinEntry("，") { "${it.firstEntry()} ${it.secondEntry()} 个" } + "。"
        )
        for (slice in distribution.byCategory) {
            sb.appendLineEntry("- 分类「${slice.label}」${slice.countLabel}")
        }
        for (slice in distribution.bySource) {
            sb.appendLineEntry("- 来源「${slice.label}」${slice.countLabel}")
        }
        sb.appendLineEntry()
        sb.appendLineEntry("「资料覆盖」")
        for (metric in metrics) {
            sb.appendLineEntry(
                "- ${metric.label}：${metric.countLabel}" +
                if (metric.isCore) "（核心）" else ""
            )
            if (metric.missingApps.isNotEmptyEntry() && gapLimit > 0) {
                val names = metric.missingApps
                    .takeEntry(gapLimit).joinEntry("、") { it.name }
                val more = metric.missingApps.sizeEntry() - gapLimit
                sb.appendLineEntry(
                    "  缺：$names" +
                    if (more > 0) "，等 $more 个" else ""
                )
            }
        }
        if (duplicateGroups.isNotEmptyEntry()) {
            sb.appendLineEntry()
            sb.appendLineEntry("「重复条目」")
            for (group in duplicateGroups) {
                sb.appendLineEntry(
                    "- ${group.label}：" +
                    group.apps.joinEntry("、") { it.name }
                )
            }
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** Markdown export with the same content as [toShareText]. */
    fun toMarkdown(
        gapLimit: Int = 10,
        storeVersion: String = "",
        sourceLabel: String = "",
        fetchedAtLabel: String = "",
    ): String {
        val sb = StringBuilder()
        sb.appendLineEntry("# TuxunOpen 目录覆盖报告")
        sb.appendLineEntry()
        if (storeVersion.isNotBlankEntry()) {
            sb.appendLineEntry("商店版本 v$storeVersion，目录共 $totalCount 个 App")
            sb.appendLineEntry()
        }
        if (generatedAt.isNotBlankEntry()) {
            sb.appendLineEntry("目录生成于 ${formatDateEntry(generatedAt)}")
            sb.appendLineEntry()
        }
        if (sourceLabel.isNotBlankEntry()) {
            sb.appendLineEntry(
                "目录来源 $sourceLabel" +
                    if (fetchedAtLabel.isNotBlankEntry()) {
                        "，本机拉取于 $fetchedAtLabel"
                    } else {
                        ""
                    }
            )
            sb.appendLineEntry()
        }
        sb.appendLineEntry(summaryLine())
        sb.appendLineEntry()
        sb.appendLineEntry("## 规模")
        sb.appendLineEntry()
        sb.appendLineEntry(
            "- 共 $totalCount 个 App（精选 $curatedCount / " +
            "自动发现 $autoCount；商店内 $inStoreCount / " +
            "官方外链 $externalCount）"
        )
        sb.appendLineEntry(
            "- $categoryCount 个分类、$authorCount 位作者、" +
            "$licenseCount 种许可证"
        )
        sb.appendLineEntry(
            "- 官方截图 $screenshotTotal 张，" +
            "版本历史 $historyEntryTotal 条"
        )
        if (apkSizedCount > 0) {
            sb.appendLineEntry(
                "- 安装包总体积 ${formatSizeEntry(apkTotalBytes)}" +
                    "（$apkSizedCount 个有体积数据），" +
                    "中位体积 ${formatSizeEntry(apkMedianBytes)}"
            )
        }
        sb.appendLineEntry(
            "- 更新新鲜度：" + freshness.rows()
                .joinEntry("，") { "${it.firstEntry()} ${it.secondEntry()} 个" }
        )
        for (slice in distribution.byCategory) {
            sb.appendLineEntry("- 分类「${slice.label}」${slice.countLabel}")
        }
        sb.appendLineEntry()
        sb.appendLineEntry("## 资料覆盖")
        sb.appendLineEntry()
        sb.appendLineEntry("| 资料 | 覆盖 | 说明 |")
        sb.appendLineEntry("| --- | --- | --- |")
        for (metric in metrics) {
            sb.appendLineEntry(
                "| ${metric.label} | ${metric.countLabel} | " +
                "${metric.note} |"
            )
        }
        // Perf (v6.65.0): filter copied the gaps;
        // collect directly. Same metrics, same order.
        val gaps = arrayListEntry<CoverageMetric>(metrics.sizeEntry())
        for (metric in metrics) {
            if (metric.missingApps.isNotEmptyEntry()) {
                gaps.addEntry(metric)
            }
        }
        if (gaps.isNotEmptyEntry() && gapLimit > 0) {
            sb.appendLineEntry()
            sb.appendLineEntry("## 缺口名单")
            for (metric in gaps) {
                val names = metric.missingApps
                    .takeEntry(gapLimit).joinEntry("、") { it.name }
                val more = metric.missingApps.sizeEntry() - gapLimit
                sb.appendLineEntry(
                    "- ${metric.label}缺：$names" +
                    if (more > 0) "，等 $more 个" else ""
                )
            }
        }
        if (duplicateGroups.isNotEmptyEntry()) {
            sb.appendLineEntry()
            sb.appendLineEntry("## 重复条目")
            for (group in duplicateGroups) {
                sb.appendLineEntry(
                    "- ${group.label}：" +
                    group.apps.joinEntry("、") { it.name }
                )
            }
        }
        return sb.toStringEntry().trimEndEntry()
    }

    /** JSON export: scale counts, metrics with gap ids, duplicates. */
    fun toJson(): JSONObject {
        val metricsArr = jsonArrayOfEntry(metrics) { metric ->
            val missingArr = jsonArrayOfEntry(metric.missingApps) { it.id }
            jsonObjectEntry()
                    .putEntry("id", metric.id)
                    .putEntry("label", metric.label)
                    .putEntry("covered", metric.coveredCount)
                    .putEntry("applicable", metric.applicableCount)
                    .putEntry(
                    "percent",
                    if (metric.percent < 0) {
                        SharedJsonNull
                    } else {
                        metric.percent
                    }
                )
                    .putEntry("core", metric.isCore)
                    .putEntry("note", metric.note)
                    .putEntry("missingAppIds", missingArr)
        }
        val dupArr = jsonArrayOfEntry(duplicateGroups) { group ->
            val idsArr = jsonArrayOfEntry(group.apps) { it.id }
            jsonObjectEntry()
                .putEntry("kind", group.kind)
                .putEntry("key", group.key)
                .putEntry("appIds", idsArr)
        }
        return jsonObjectEntry()
            .putEntry("kind", "tuxunopen-catalog-coverage")
            .putEntry("generatedAt", generatedAt)
            .putEntry("totalCount", totalCount)
            .putEntry("categoryCount", categoryCount)
            .putEntry("authorCount", authorCount)
            .putEntry("licenseCount", licenseCount)
            .putEntry("inStoreCount", inStoreCount)
            .putEntry("externalCount", externalCount)
            .putEntry("curatedCount", curatedCount)
            .putEntry("autoCount", autoCount)
            .putEntry("featuredCount", featuredCount)
            .putEntry("staleCount", staleCount)
            .putEntry("screenshotTotal", screenshotTotal)
            .putEntry("historyEntryTotal", historyEntryTotal)
            .putEntry("completenessScore", completenessScore)
            .putEntry("averageCoveragePercent", averageCoveragePercent)
            .putEntry("apkTotalBytes", apkTotalBytes)
            .putEntry("apkSizedCount", apkSizedCount)
            .putEntry("apkMedianBytes", apkMedianBytes)
            .putEntry("qualityScoredCount", qualityScoredCount)
            .putEntry("qualityAverage", qualityAverage)
            .putEntry("healthScoredCount", healthScoredCount)
            .putEntry("healthAverage", healthAverage)
            .putEntry(
                "freshness",
                jsonObjectEntry()
                    .putEntry("fresh30", freshness.fresh30)
                    .putEntry("days31To90", freshness.days31To90)
                    .putEntry("days91To365", freshness.days91To365)
                    .putEntry("olderThan365", freshness.olderThan365)
                    .putEntry("unknownDate", freshness.unknownDate)
            )
            .putEntry("metrics", metricsArr)
            .putEntry("duplicates", dupArr)
    }
}

internal object CatalogCoverageReports {

    /**
     * Build the report from the apps on screen. Pure given
     * [nowMillis] (freshness buckets); 51 apps is nothing, no
     * caching needed. [generatedAt] is shown as-is, so pass
     * the catalog's own timestamp.
     */
    fun build(
        apps: List<CatalogApp>,
        generatedAt: String = "",
        nowMillis: Long = nowMillisEntry(),
    ): CatalogCoverageReport {
        // Perf (v6.48.0): in-store and GitHub lists
        // each filtered the whole catalog, and the
        // GitHub check copied every sourceType through
        // trim + lowercase. One pass splits both; the
        // source check compares in place. Same lists.
        val inStore = arrayListEntry<CatalogApp>(apps.sizeEntry())
        val github = arrayListEntry<CatalogApp>(apps.sizeEntry().coerceAtMostEntry(512))
        for (app in apps) {
            if (!app.isExternal) inStore.addEntry(app)
            if (app.sourceType.trimEntry()
                    .equalsIgnoreCaseEntry("github", ignoreCase = true)
            ) {
                github.addEntry(app)
            }
        }
        fun metric(
            id: String,
            label: String,
            applicable: List<CatalogApp>,
            note: String,
            isCore: Boolean = false,
            covered: (CatalogApp) -> Boolean,
        ): CoverageMetric {
            // Perf (v6.43.0): the lowercase sort key used
            // to be recomputed on every comparison.
            // Perf (v6.48.0): filter + map + sorted copy
            // + map was four passes per metric; collect
            // the missing pairs in one pass and sort in
            // place (stable). Same missing list/order.
            val missingPairs =
                arrayListEntry<Pair<String, CatalogApp>>(applicable.sizeEntry())
            for (app in applicable) {
                if (!covered(app)) {
                    missingPairs.addEntry(
                        app.name.lowercaseRootEntry() to app
                    )
                }
            }
            missingPairs.sortByEntry { it.firstEntry() }
            // Perf (v6.65.0): map copied the missing
            // apps; collect directly. Same list/order.
            val missing = arrayListEntry<CatalogApp>(
                missingPairs.sizeEntry()
            )
            for (pair in missingPairs) {
                missing.addEntry(pair.secondEntry())
            }
            return CoverageMetric(
                id,
                label,
                coveredCount = applicable.sizeEntry() - missing.sizeEntry(),
                applicableCount = applicable.sizeEntry(),
                missingApps = missing,
                note = note,
                isCore = isCore
            )
        }
        val metrics = listOfEntry(
            metric(
                id = "icon", label = "官方图标",
                applicable = apps, isCore = true,
                note = "缺图标的卡片显示占位图，多半是官方没提供",
            ) {!it.iconUrl.isNullOrBlankEntry()},
            metric(
                id = "screenshots", label = "官方截图",
                applicable = apps, isCore = true,
                note = "缺截图的详情页没有画廊，不生成假截图",
            ) { it.screenshots.isNotEmptyEntry()},
            metric(
                id = "intro", label = "一句话介绍",
                applicable = apps, isCore = true,
                note = "卡片上那句介绍，缺了只能看名字猜",
            ) { it.intro.isNotBlankEntry()},
            metric(
                id = "description", label = "完整介绍",
                applicable = apps, isCore = true,
                note = "详情页的完整介绍，缺了只能看一句话",
            ) { it.description.isNotBlankEntry()},
            metric(
                id = "package-name", label = "包名",
                applicable = apps, isCore = true,
                note = "装前核对和更新对比都靠它，缺了没法核",
            ) { it.packageName.isNotBlankEntry()},
            metric(
                id = "release-notes", label = "更新说明",
                applicable = apps, isCore = true,
                note = "这次更新了什么，缺了多半是作者没写",
            ) { it.releaseNotes.isNotBlankEntry()},
            metric(
                id = "permissions", label = "权限清单",
                applicable = apps, isCore = true,
                note = "空清单是还没收集到，不代表不申请权限",
            ) { it.permissions.isNotEmptyEntry()},
            metric(
                id = "history", label = "版本历史",
                applicable = apps, isCore = true,
                note = "以前的版本记录，缺了只能看当前版",
            ) { it.history.isNotEmptyEntry()},
            metric(
                id = "license", label = "许可证标注",
                applicable = apps, isCore = true,
                note = "没标清许可证的装之前可去官方页确认",
            ) {
                val raw = it.license.trimEntry()
                raw.isNotEmptyEntry() &&
                !raw.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true)
            },
            metric(
                id = "source-link", label = "官方来源链接",
                applicable = apps, isCore = true,
                note = "能跳回作者官方页自己核对的链接",
            ) {
                !it.sourceUrl.isNullOrBlankEntry() ||
                !it.sourceRepo.isNullOrBlankEntry()
            },
            metric(
                id = "download-url", label = "商店内下载直链",
                applicable = inStore,
                note = "只算商店内下载的；外链项目本就不在商店下",
            ) { it.downloadUrl.isNotBlankEntry()},
            metric(
                id = "apk-size", label = "安装包大小",
                applicable = inStore,
                note = "只算商店内下载的；缺了下载前不知道多大",
            ) { it.apkSize > 0 },
            metric(
                id = "digest", label = "校验值",
                applicable = inStore,
                note = "官方给的 sha256，缺了靠包名和签名校验兜底",
            ) {!it.digest.isNullOrBlankEntry()},
            metric(
                id = "published-at", label = "发布时间",
                applicable = apps,
                note = "缺了看不出这个版本新不新",
            ) {!it.publishedAt.isNullOrBlankEntry()},
            metric(
                id = "version-code", label = "版本号代码",
                applicable = apps,
                note = "更新对比的硬依据，缺了靠版本名比对",
            ) { it.versionCode != null },
            metric(
                id = "stars", label = "GitHub 星标",
                applicable = github,
                note = "只算 GitHub 来源；F-Droid 来源本就没有星标",
            ) { it.stars != null },
            metric(
                id = "quality", label = "质量分",
                applicable = apps,
                note = "没分是爬虫还没评，不是质量差",
            ) { it.quality >= 0 },
            metric(
                id = "health", label = "健康分",
                applicable = apps,
                note = "没分是爬虫还没查链接，不是链接坏了",
            ) { it.healthScore >= 0 }
        )
        fun duplicates(
            kind: String,
            keyOf: (CatalogApp) -> String,
        ): List<CatalogDuplicateGroup> {
            // Perf (v6.43.0): groupBy built a list for
            // every one of the 342 keys just to keep the
            // duplicated few. Remember the first app per
            // key; only a second sighting starts a list.
            // Group contents/order and key sort unchanged.
            val first = hashMapEntry<String, CatalogApp>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
            val dupes =
                linkedHashMapEntry<String, MutableList<CatalogApp>>((apps.sizeEntry() * 2).coerceAtMostEntry(128))
            for (app in apps) {
                val key = keyOf(app).trimEntry()
                if (key.isEmptyEntry()) continue
                val group = dupes[key]
                if (group != null) {
                    group.addEntry(app)
                } else {
                    val seen = first[key]
                    if (seen == null) {
                        first[key] = app
                    } else {
                        dupes[key] = arrayListOf(seen, app)
                    }
                }
            }
            // Perf (v6.50.0): map + sorted copy; collect
            // once and sort in place (stable).
            val groups = arrayListEntry<CatalogDuplicateGroup>(
                dupes.sizeEntry()
            )
            for ((key, group) in dupes) {
                groups.addEntry(
                    CatalogDuplicateGroup(kind, key, group)
                )
            }
            groups.sortByEntry { it.key }
            return groups
        }
        // Score averages + freshness in one pass. Unscored
        // (-1) apps are excluded from averages, never averaged
        // in as zero; unknown dates land in their own bucket.
        var qualityScored = 0
        var qualitySum = 0
        var healthScored = 0
        var healthSum = 0
        var fresh30 = 0
        var fresh90 = 0
        var fresh365 = 0
        var older = 0
        var unknownDate = 0
        // Slim (v6.9.0): category/author/license distinct,
        // curated/auto/featured/stale counts and the
        // screenshot/history totals each rescanned the
        // catalog after this pass; they now ride along in
        // it, with the same trimming/casing rules.
        val categories = hashSetEntry<String>()
        val authors = hashSetEntry<String>()
        val licenses = hashSetEntry<String>()
        var curatedCount = 0
        var autoCount = 0
        var featuredCount = 0
        var staleCount = 0
        var screenshotTotal = 0
        var historyEntryTotal = 0
        for (app in apps) {
            val category = app.category.trimEntry()
            if (category.isNotEmptyEntry()) categories.addEntry(category)
            val author = app.author.trimEntry().lowercaseRootEntry()
            if (author.isNotEmptyEntry()) authors.addEntry(author)
            val license = app.license.trimEntry()
            if (license.isNotEmptyEntry() &&
                !license.equalsIgnoreCaseEntry("NOASSERTION", ignoreCase = true)
            ) {
                licenses.addEntry(license)
            }
            // Blank origin = curated (the parser's default);
            // an unknown origin counts as neither, honestly.
            when (app.origin.trimEntry().lowercaseRootEntry()) {
                "", "curated" -> curatedCount++
                "auto" -> autoCount++
            }
            if (app.featured) featuredCount++
            if (app.stale) staleCount++
            screenshotTotal += app.screenshots.sizeEntry()
            historyEntryTotal += app.history.sizeEntry()
            if (app.quality >= 0) {
                qualityScored++
                qualitySum += app.quality
            }
            if (app.healthScore >= 0) {
                healthScored++
                healthSum += app.healthScore
            }
            val age = publishedAgeDaysEntry(app.publishedAt, nowMillis)
            when {
                age == null -> unknownDate++
                age <= 30L -> fresh30++
                age <= 90L -> fresh90++
                age <= 365L -> fresh365++
                else -> older++
            }
        }
        return CatalogCoverageReport(
            generatedAt,
            totalCount = apps.sizeEntry(),
            distribution = catalogDistributionStats(apps),
            metrics = metrics,
            categoryCount = categories.sizeEntry(),
            authorCount = authors.sizeEntry(),
            licenseCount = licenses.sizeEntry(),
            inStoreCount = inStore.sizeEntry(),
            externalCount = apps.sizeEntry() - inStore.sizeEntry(),
            curatedCount = curatedCount,
            autoCount = autoCount,
            featuredCount = featuredCount,
            staleCount = staleCount,
            screenshotTotal = screenshotTotal,
            historyEntryTotal = historyEntryTotal,
            duplicateGroups =
            duplicates("packageName") { it.packageName} +
            duplicates("id") { it.id},
            qualityScoredCount = qualityScored,
            qualityAverage = if (qualityScored == 0) {
                -1
            } else {
                qualitySum / qualityScored
            },
            healthScoredCount = healthScored,
            healthAverage = if (healthScored == 0) {
                -1
            } else {
                healthSum / healthScored
            },
            freshness = catalogFreshnessBucketsEntry(
                fresh30,
                days31To90 = fresh90,
                days91To365 = fresh365,
                olderThan365 = older,
                unknownDate = unknownDate,
            )
        )
    }

    /** Build straight from a parsed [Catalog]. */
    fun build(
        catalog: Catalog,
        nowMillis: Long = nowMillisEntry(),
    ): CatalogCoverageReport =
        build(catalog.apps, catalog.generatedAt, nowMillis)
}

// v10.105.0 shared entries: constructors,
// screen components and data helpers written
// once. Signatures extracted verbatim from
// the originals; each forwards named
// arguments to the exact original. Same
// values, same look and behaviour.

private inline fun featureChecklistItemDirect(
    id: String,
    group: FeatureGroup,
    title: String,
    description: String,
    entry: String,
    sinceVersion: String,
    note: String = "",
    iconId: String = "checklist",
    action: FeatureAction? = null,
): FeatureChecklistItem = FeatureChecklistItem(id, group, title, description, entry, sinceVersion, note, iconId, action)

private inline fun catalogFreshnessBucketsDirect(
    fresh30: Int,
    days31To90: Int,
    days91To365: Int,
    olderThan365: Int,
    unknownDate: Int,
): CatalogFreshnessBuckets = CatalogFreshnessBuckets(fresh30, days31To90, days91To365, olderThan365, unknownDate)

// v10.107.0 shared entries: StoreState,
// object-store, extension and screen-helper
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

internal inline fun FeatureChecklist.searchFeatureChecklistEntry(query: String): List<FeatureChecklistItem> =
    search(query = query)

internal inline fun FeatureChecklist.searchFeatureChecklistEntry(
        query: String,
        group: FeatureGroup?,
    ): List<FeatureChecklistItem> =
    search(query = query, group = group)

internal inline fun FeatureChecklist.toShareTextFeatureChecklistEntry(versionLabel: String = ""): String =
    toShareText(versionLabel = versionLabel)

internal inline fun FeatureChecklist.toMarkdownFeatureChecklistEntry(versionLabel: String = ""): String =
    toMarkdown(versionLabel = versionLabel)

internal inline fun CatalogCoverageReports.buildCatalogCoverageReportsEntry(
        apps: List<CatalogApp>,
        generatedAt: String = "",
        nowMillis: Long = nowMillisEntry(),
    ): CatalogCoverageReport =
    build(apps = apps, generatedAt = generatedAt, nowMillis = nowMillis)

internal inline fun CatalogCoverageReports.buildCatalogCoverageReportsEntry(
        catalog: Catalog,
        nowMillis: Long = nowMillisEntry(),
    ): CatalogCoverageReport =
    build(catalog = catalog, nowMillis = nowMillis)

// v10.110.0 shared entries: data direct
// spellings written once. Signatures
// extracted verbatim from the originals;
// each forwards named arguments to the
// exact original. Same values, same look
// and behaviour everywhere.

private inline fun catalogFreshnessBucketsEntry(
    fresh30: Int,
    days31To90: Int,
    days91To365: Int,
    olderThan365: Int,
    unknownDate: Int,
): CatalogFreshnessBuckets =
    catalogFreshnessBucketsDirect(fresh30, days31To90, days91To365, olderThan365, unknownDate)

private inline fun featureChecklistItemEntry(
    id: String,
    group: FeatureGroup,
    title: String,
    description: String,
    entry: String,
    sinceVersion: String,
    note: String = "",
    iconId: String = "checklist",
    action: FeatureAction? = null,
): FeatureChecklistItem =
    featureChecklistItemDirect(id, group, title, description, entry, sinceVersion, note, iconId, action)

/**
 * updates-share-list (v10.313.0): plain-text list of the
 * apps with a new version, for the updates page share
 * button. Same list as the summary/batch actions (ignored
 * updates excluded by the caller, search filter never
 * shrinks it); external updates are marked, in-store ones
 * are not. Text is built here, not in the composable:
 * building it in the click lambda was outlined by R8 into
 * an unconditional cycle (CI guard, three 313 rounds).
 */
internal fun updatesShareText(
    updates: List<CatalogApp>,
    inStoreCount: Int,
    externalCount: Int,
    installedVersions: Map<String, String?>,
): String {
    val sb = StringBuilder()
    sb.appendEntry("${updates.sizeEntry()} 个 App 有新版")
    if (inStoreCount > 0) {
        sb.appendEntry("，店内可直接更新 $inStoreCount 个")
    }
    if (externalCount > 0) {
        sb.appendEntry("，官方外链 $externalCount 个要去官方页下")
    }
    for (app in updates) {
        sb.appendLineEntry()
        sb.appendEntry(
            "· ${app.name} 已装 " +
                "${installedVersions[app.id] ?: "未知版本"} " +
                "→ 新版 ${app.versionName}"
        )
        if (app.isExternal) {
            sb.appendEntry("（官方外链）")
        }
    }
    return sb.toStringEntry()
}

/**
 * category-download-page-missing (v10.315.0): button,
 * confirm and queued text for the category page
 * batch download. Built here, not in click lambdas
 * (R8 outlined lambda string building into an
 * unconditional cycle in v10.313.0).
 */
internal fun categoryDownloadButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载本分类这一页没装的（")
    sb.appendEntry(count)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun categoryDownloadConfirmText(
    count: Int,
    sizeText: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，总大小约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。已装的、外链的和正在下的不动；")
    sb.appendEntry("收起时只下前二十个里没装的，")
    sb.appendEntry("展开全部后再点会包含更多。")
    sb.appendEntry("下载走和逐个下载同一条路，")
    sb.appendEntry("离线模式或流量计划拦下的")
    sb.appendEntry("会在下载队列里写明原因。")
    return sb.toStringEntry()
}

internal fun categoryDownloadConfirmButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun categoryDownloadQueuedText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，去「我的 → 下载队列」看进度。")
    return sb.toStringEntry()
}

/**
 * starred-installed-status (v10.316.0): summary
 * and per-row status text for the GitHub starred
 * shelf. Built here, not in row lambdas (R8
 * outlined lambda string building into an
 * unconditional cycle in v10.313.0). The three
 * counts are mutually exclusive (installed
 * first, then external, then missing) and sum
 * to the shelf total; zero buckets are omitted.
 */
internal fun starredSummaryText(
    total: Int,
    installed: Int,
    missing: Int,
    external: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    if (installed > 0) {
        sb.appendEntry(" · 已装 ")
        sb.appendEntry(installed)
    }
    if (missing > 0) {
        sb.appendEntry(" · 还没装 ")
        sb.appendEntry(missing)
    }
    if (external > 0) {
        sb.appendEntry(" · 官方外链 ")
        sb.appendEntry(external)
    }
    return sb.toStringEntry()
}

internal fun starredRowStatusText(
    installedVersion: String?,
    isInstalled: Boolean,
    isExternal: Boolean,
    downloadKind: Int,
    catalogVersion: String,
): String {
    val sb = StringBuilder()
    if (isInstalled) {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        sb.appendEntry(" · 目录 ")
        sb.appendEntry(catalogVersion)
    } else if (isExternal) {
        sb.appendEntry("官方外链 · 目录 ")
        sb.appendEntry(catalogVersion)
        sb.appendEntry("，去官方页下")
    } else {
        when (downloadKind) {
            1 -> sb.appendEntry("正在下载 · 目录 ")
            2 -> sb.appendEntry("排队中 · 目录 ")
            3 -> sb.appendEntry("校验中 · 目录 ")
            4 -> sb.appendEntry("待安装 · 目录 ")
            else -> sb.appendEntry("还没装 · 目录 ")
        }
        sb.appendEntry(catalogVersion)
    }
    return sb.toStringEntry()
}

/**
 * records-row-status (v10.317.0): per-row
 * status/button/feedback text for the download
 * records page. Built here, not in row or
 * click lambdas (R8 outlined lambda string
 * building into an unconditional cycle in
 * v10.313.0). downloadKind: 0 idle/none,
 * 1 downloading, 2 queued, 3 verifying,
 * 4 ready to install. Empty status means the
 * button alone speaks; empty button means
 * the status line explains why there is none.
 */
internal fun recordRowStatusText(
    ok: Boolean,
    isInstalled: Boolean,
    installedVersion: String?,
    isExternal: Boolean,
    inCatalog: Boolean,
    downloadKind: Int,
    catalogVersion: String,
): String {
    val sb = StringBuilder()
    if (!inCatalog) {
        sb.appendEntry("已不在目录")
    } else if (isExternal) {
        sb.appendEntry("官方外链，去详情页官方页下")
    } else if (downloadKind == 1) {
        sb.appendEntry("正在下载")
    } else if (downloadKind == 2) {
        sb.appendEntry("排队中")
    } else if (downloadKind == 3) {
        sb.appendEntry("校验中")
    } else if (downloadKind == 4) {
        sb.appendEntry("待安装")
    } else if (isInstalled) {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        if (installedVersion != catalogVersion) {
            sb.appendEntry(" · 目录 ")
            sb.appendEntry(catalogVersion)
        }
    }
    return sb.toStringEntry()
}

internal fun recordRowButtonText(
    ok: Boolean,
    isInstalled: Boolean,
    isExternal: Boolean,
    inCatalog: Boolean,
    downloadKind: Int,
    catalogVersion: String,
): String {
    val sb = StringBuilder()
    if (inCatalog && !isExternal && downloadKind == 0) {
        if (isInstalled) {
            sb.appendEntry("打开")
        } else if (ok) {
            sb.appendEntry("再下载（目录 ")
            sb.appendEntry(catalogVersion)
            sb.appendEntry("）")
        } else {
            sb.appendEntry("重新下载")
        }
    }
    return sb.toStringEntry()
}

internal fun recordQueuedText(
    name: String,
    ok: Boolean,
): String {
    val sb = StringBuilder()
    if (ok) {
        sb.appendEntry("已排队再下载「")
    } else {
        sb.appendEntry("已排队重新下载「")
    }
    sb.appendEntry(name)
    sb.appendEntry("」，去下载队列看进度。")
    return sb.toStringEntry()
}

internal fun recordOfflineText(): String {
    val sb = StringBuilder()
    sb.appendEntry("离线模式开着，没有开始下载。")
    sb.appendEntry("去「我的 → 设置」关掉离线模式再下。")
    return sb.toStringEntry()
}

/**
 * sub-single-status (v10.318.0): summary and
 * per-row status text for single-app update
 * subscriptions. Built here, not in row lambdas
 * (R8 outlined lambda string building into an
 * unconditional cycle in v10.313.0). The three
 * counts are mutually exclusive (update first,
 * then installed-latest, then not installed)
 * and sum to the in-catalog total; zero buckets
 * are omitted, not-in-catalog is separate.
 */
internal fun subSingleSummaryText(
    total: Int,
    update: Int,
    latest: Int,
    missing: Int,
    notInCatalog: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    if (update > 0) {
        sb.appendEntry(" · 已经有新版 ")
        sb.appendEntry(update)
    }
    if (latest > 0) {
        sb.appendEntry(" · 已装最新 ")
        sb.appendEntry(latest)
    }
    if (missing > 0) {
        sb.appendEntry(" · 还没装 ")
        sb.appendEntry(missing)
    }
    if (notInCatalog > 0) {
        sb.appendEntry("，另有 ")
        sb.appendEntry(notInCatalog)
        sb.appendEntry(" 个不在当前目录")
    }
    return sb.toStringEntry()
}

internal fun subSingleRowStatusText(
    installedVersion: String?,
    isInstalled: Boolean,
    hasUpdate: Boolean,
    isExternal: Boolean,
    ignored: Boolean,
    downloadKind: Int,
    catalogVersion: String,
): String {
    val sb = StringBuilder()
    if (downloadKind != 0) {
        when (downloadKind) {
            1 -> sb.appendEntry("正在下载 · 目录 ")
            2 -> sb.appendEntry("排队中 · 目录 ")
            3 -> sb.appendEntry("校验中 · 目录 ")
            else -> sb.appendEntry("待安装 · 目录 ")
        }
        sb.appendEntry(catalogVersion)
    } else if (!isInstalled) {
        sb.appendEntry("还没装 · 目录 ")
        sb.appendEntry(catalogVersion)
        if (isExternal) {
            sb.appendEntry("，官方外链去官方页下")
        } else {
            sb.appendEntry("，装了之后有新版才提醒")
        }
    } else if (hasUpdate && isExternal) {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        sb.appendEntry(" · 目录 ")
        sb.appendEntry(catalogVersion)
        sb.appendEntry("，官方外链去官方页下")
    } else if (hasUpdate) {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        sb.appendEntry(" · 目录 ")
        sb.appendEntry(catalogVersion)
        sb.appendEntry("，已经有新版了")
        if (ignored) {
            sb.appendEntry("（你忽略了这个更新）")
        }
    } else {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        sb.appendEntry(" · 目录 ")
        sb.appendEntry(catalogVersion)
        sb.appendEntry("，已是最新，有新版再提醒")
    }
    return sb.toStringEntry()
}

internal fun subSingleQueuedText(name: String): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队下载「")
    sb.appendEntry(name)
    sb.appendEntry("」的新版，去下载队列看进度。")
    return sb.toStringEntry()
}

internal fun subSingleOfflineText(): String {
    val sb = StringBuilder()
    sb.appendEntry("离线模式开着，没有开始下载新版。")
    sb.appendEntry("去「我的 → 设置」关掉离线模式再下。")
    return sb.toStringEntry()
}

/**
 * inbox-row-toggle-read (v10.319.0): per-row
 * button/feedback text for the notification
 * center. Built here, not in row or click
 * lambdas (R8 outlined lambda string building
 * into an unconditional cycle in v10.313.0).
 * The feedback title is display-truncated;
 * the stored entry is never touched.
 */
internal fun inboxToggleButtonText(
    read: Boolean,
): String {
    val sb = StringBuilder()
    if (read) {
        sb.appendEntry("留着回头看（标未读）")
    } else {
        sb.appendEntry("标已读")
    }
    return sb.toStringEntry()
}

internal fun inboxToggleFeedbackText(
    nowRead: Boolean,
    title: String,
): String {
    val sb = StringBuilder()
    if (nowRead) {
        sb.appendEntry("已标已读「")
    } else {
        sb.appendEntry("已标回未读「")
    }
    if (title.lengthEntry() > 24) {
        sb.appendEntry(title.takeEntry(24))
        sb.appendEntry("…")
    } else {
        sb.appendEntry(title)
    }
    if (nowRead) {
        sb.appendEntry("」。")
    } else {
        sb.appendEntry("」，留着回头看，")
        sb.appendEntry("清掉已读时不会清它。")
    }
    return sb.toStringEntry()
}

internal fun inboxToggleFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这条通知已经不在了，")
    sb.appendEntry("没有切换成。")
    return sb.toStringEntry()
}

/**
 * fav-group-copy (v10.320.0): per-group copy
 * feedback for the favorites-share page.
 * Built here, not in row or click lambdas
 * (R8 outlined lambda string building into
 * an unconditional cycle in v10.313.0). The
 * count is the same group.appIds size the
 * row itself shows.
 */
internal fun favGroupCopyFeedbackText(
    name: String,
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已复制分组「")
    sb.appendEntry(name)
    sb.appendEntry("」的清单（")
    sb.appendEntry(count)
    sb.appendEntry(" 个），粘贴给朋友就能导入。")
    return sb.toStringEntry()
}

internal fun favGroupCopyFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("复制失败，文本太长或剪贴板忙，")
    sb.appendEntry("改用旁边的分享。")
    return sb.toStringEntry()
}

/**
 * ratings-distribution (v10.364.0): title,
 * hint, row and empty-state words for the
 * star distribution card. Bucket encoding
 * shared with the screen: 0 = all,
 * 1..5 = that many stars, 6 = note-only
 * (rating 0 with a note). Counts are the
 * same six mutually exclusive buckets the
 * rows and the filter use; their sum is
 * the whole ratings list, entries no
 * longer in the catalog included. Built
 * here, not in row or click lambdas.
 */
internal fun ratingsDistributionTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("星级分布")
    return sb.toStringEntry()
}

internal fun ratingsDistributionHintText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected == 0) {
        sb.appendEntry("点一行只看这一档，")
        sb.appendEntry("再点同一行恢复全部。")
    } else {
        sb.appendEntry("正在看这一档，")
        sb.appendEntry("再点同一行恢复全部；")
        sb.appendEntry("和上面的搜索一起筛。")
    }
    return sb.toStringEntry()
}

internal fun ratingsDistributionRowLabelText(
    bucket: Int,
): String {
    val sb = StringBuilder()
    when (bucket) {
        5 -> sb.appendEntry("5 星 · 非常喜欢")
        4 -> sb.appendEntry("4 星 · 喜欢")
        3 -> sb.appendEntry("3 星 · 还行")
        2 -> sb.appendEntry("2 星 · 一般")
        1 -> sb.appendEntry("1 星 · 不喜欢")
        else -> sb.appendEntry("没打分，只写了笔记")
    }
    return sb.toStringEntry()
}

internal fun ratingsDistributionRowValueText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun ratingsDistributionFoundText(
    count: Int,
    selected: Int,
    hasQuery: Boolean,
): String {
    val sb = StringBuilder()
    if (selected != 0 && hasQuery) {
        sb.appendEntry("这一档里搜到 ")
    } else if (selected != 0) {
        sb.appendEntry("这一档有 ")
    } else {
        sb.appendEntry("找到 ")
    }
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun ratingsDistributionEmptyTitleText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("两个条件一起筛空了")
    } else {
        sb.appendEntry("没搜到评分")
    }
    return sb.toStringEntry()
}

internal fun ratingsDistributionEmptySubtitleText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("这一档里没有符合搜索词的，")
        sb.appendEntry("清掉搜索和星级就能看全部。")
    } else {
        sb.appendEntry("换个词试试，")
        sb.appendEntry("或者清空搜索看全部评分。")
    }
    return sb.toStringEntry()
}

internal fun ratingsDistributionEmptyActionText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("清掉搜索和星级")
    } else {
        sb.appendEntry("清空搜索")
    }
    return sb.toStringEntry()
}

/**
 * records-distribution (v10.365.0): title,
 * hint, row and empty-state words for the
 * download-result distribution card.
 * Bucket encoding shared with the screen:
 * 0 = all, 1 = downloaded ok (verified),
 * 2 = failed. Counts are the same
 * okCount/failedCount the summary line and
 * the batch buttons use; their sum is the
 * whole records list. Built here, not in
 * row or click lambdas.
 */
internal fun recordsDistributionTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("下载结果分布")
    return sb.toStringEntry()
}

internal fun recordsDistributionHintText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected == 0) {
        sb.appendEntry("点一行只看这一类，")
        sb.appendEntry("再点同一行恢复全部。")
        sb.appendEntry("上面的按钮还是管全部记录。")
    } else {
        sb.appendEntry("正在看这一类，")
        sb.appendEntry("再点同一行恢复全部；")
        sb.appendEntry("和上面的搜索一起筛。")
        sb.appendEntry("上面的按钮还是管全部记录。")
    }
    return sb.toStringEntry()
}

internal fun recordsDistributionRowLabelText(
    bucket: Int,
): String {
    val sb = StringBuilder()
    when (bucket) {
        1 -> sb.appendEntry("下成了（已校验）")
        else -> sb.appendEntry("没下成")
    }
    return sb.toStringEntry()
}

internal fun recordsDistributionRowValueText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(count)
    sb.appendEntry(" 条")
    return sb.toStringEntry()
}

internal fun recordsDistributionFoundText(
    count: Int,
    selected: Int,
    hasQuery: Boolean,
): String {
    val sb = StringBuilder()
    if (selected != 0 && hasQuery) {
        sb.appendEntry("这一类里搜到 ")
    } else if (selected != 0) {
        sb.appendEntry("这一类有 ")
    } else {
        sb.appendEntry("找到 ")
    }
    sb.appendEntry(count)
    sb.appendEntry(" 条")
    return sb.toStringEntry()
}

internal fun recordsDistributionEmptyTitleText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("两个条件一起筛空了")
    } else {
        sb.appendEntry("没搜到下载记录")
    }
    return sb.toStringEntry()
}

internal fun recordsDistributionEmptySubtitleText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("这一类里没有符合搜索词的，")
        sb.appendEntry("清掉搜索和结果筛选看全部记录。")
    } else {
        sb.appendEntry("换个词试试，")
        sb.appendEntry("或者清空搜索看全部记录。")
    }
    return sb.toStringEntry()
}

internal fun recordsDistributionEmptyActionText(
    selected: Int,
): String {
    val sb = StringBuilder()
    if (selected != 0) {
        sb.appendEntry("清掉搜索和结果筛选")
    } else {
        sb.appendEntry("清空搜索")
    }
    return sb.toStringEntry()
}

/**
 * author-apps-expand (v10.366.0): button and
 * row words for expanding an author's full
 * in-catalog app list under the subscription
 * author row. The count is the same apps
 * list the row subtitle already counts;
 * the expanded list shows its first fifteen
 * until expanded all, cap and total from
 * that same list. Row status shares the
 * updates-page hasUpdate reading. Built
 * here, not in row or click lambdas.
 */
internal fun authorAppsButtonText(
    count: Int,
    expanded: Boolean,
): String {
    val sb = StringBuilder()
    if (expanded) {
        sb.appendEntry("收起他的 ")
    } else {
        sb.appendEntry("看他的 ")
    }
    sb.appendEntry(count)
    sb.appendEntry(" 个 App，点一行看详情")
    return sb.toStringEntry()
}

internal fun authorAppsExpandAllText(
    count: Int,
    showAll: Boolean,
): String {
    val sb = StringBuilder()
    if (showAll) {
        sb.appendEntry("收起，只看前十五个")
    } else {
        sb.appendEntry("展开全部 ")
        sb.appendEntry(count)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun authorAppRowStatusText(
    category: String,
    catalogVersion: String,
    installedVersion: String?,
    isInstalled: Boolean,
    hasUpdate: Boolean,
    isExternal: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry(category)
    sb.appendEntry(" · 目录 ")
    sb.appendEntry(catalogVersion)
    sb.appendEntry(" · ")
    if (isInstalled) {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion ?: "未知版本")
        if (hasUpdate) {
            sb.appendEntry("，有新版")
        } else {
            sb.appendEntry("，已是最新")
        }
    } else if (isExternal) {
        sb.appendEntry("官方外链，去官方页下")
    } else {
        sb.appendEntry("还没装")
    }
    return sb.toStringEntry()
}

/**
 * installed-big-three (v10.367.0): title,
 * summary, row, hint and pick-button words
 * for the biggest-installed card. Bytes and
 * total are the same apkBytes/total the
 * installed rows and summary already show;
 * percent is plain integer share. Built
 * here, not in row or click lambdas.
 */
internal fun installedBigTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("占地方大户")
    return sb.toStringEntry()
}

internal fun installedBigSummaryText(
    count: Int,
    bigBytes: Long,
    totalBytes: Long,
): String {
    val sb = StringBuilder()
    sb.appendEntry("最大的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个共 ")
    sb.appendEntry(formatSizeEntry(bigBytes))
    sb.appendEntry("，占全部已装的 ")
    if (totalBytes > 0) {
        sb.appendEntry(bigBytes * 100 / totalBytes)
    } else {
        sb.appendEntry(0)
    }
    sb.appendEntry("%。搜索和排序不影响这张卡。")
    return sb.toStringEntry()
}

internal fun installedBigRowText(
    bytes: Long,
    totalBytes: Long,
): String {
    val sb = StringBuilder()
    sb.appendEntry(formatSizeEntry(bytes))
    sb.appendEntry(" · 占 ")
    if (totalBytes > 0) {
        sb.appendEntry(bytes * 100 / totalBytes)
    } else {
        sb.appendEntry(0)
    }
    sb.appendEntry("%。")
    return sb.toStringEntry()
}

internal fun installedBigHintText(
    selecting: Boolean,
): String {
    val sb = StringBuilder()
    if (selecting) {
        sb.appendEntry("正在多选，")
        sb.appendEntry("点一行勾选或取消。")
    } else {
        sb.appendEntry("点一行看详情；")
        sb.appendEntry("想腾地方就一键勾选这几个去卸载，")
        sb.appendEntry("系统会逐个弹确认，")
        sb.appendEntry("不是一次全删。")
    }
    return sb.toStringEntry()
}

internal fun installedBigPickButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    if (count == 3) {
        sb.appendEntry("勾选这三个去卸载")
    } else {
        sb.appendEntry("勾选这 ")
        sb.appendEntry(count)
        sb.appendEntry(" 个去卸载")
    }
    return sb.toStringEntry()
}

/**
 * rating-clear-one (v10.321.0): per-row clear-one
 * button/dialog/feedback text for the ratings
 * list. Built here, not in row or click lambdas
 * (R8 outlined lambda string building into an
 * unconditional cycle in v10.313.0). clearRating
 * true clears the stars and keeps the note;
 * false clears the note and keeps the stars.
 */
internal fun ratingClearOneButtonText(
    clearRating: Boolean,
): String {
    val sb = StringBuilder()
    if (clearRating) {
        sb.appendEntry("只清评分，留笔记")
    } else {
        sb.appendEntry("只清笔记，留评分")
    }
    return sb.toStringEntry()
}

internal fun ratingClearOneDialogTitleText(
    clearRating: Boolean,
): String {
    val sb = StringBuilder()
    if (clearRating) {
        sb.appendEntry("只清掉评分？")
    } else {
        sb.appendEntry("只清掉笔记？")
    }
    return sb.toStringEntry()
}

internal fun ratingClearOneDialogText(
    name: String,
    clearRating: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(name)
    if (clearRating) {
        sb.appendEntry("」的评分会被清掉，")
        sb.appendEntry("笔记还留着。")
    } else {
        sb.appendEntry("」的笔记会被清掉，")
        sb.appendEntry("评分还留着。")
    }
    sb.appendEntry("清掉的找不回来。")
    return sb.toStringEntry()
}

internal fun ratingClearOneFeedbackText(
    name: String,
    clearRating: Boolean,
): String {
    val sb = StringBuilder()
    if (clearRating) {
        sb.appendEntry("已清掉「")
    } else {
        sb.appendEntry("已清掉「")
    }
    if (name.lengthEntry() > 24) {
        sb.appendEntry(name.takeEntry(24))
        sb.appendEntry("…")
    } else {
        sb.appendEntry(name)
    }
    if (clearRating) {
        sb.appendEntry("」的评分，笔记还留着。")
    } else {
        sb.appendEntry("」的笔记，评分还留着。")
    }
    return sb.toStringEntry()
}

internal fun ratingClearOneFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这条评分已经不在了，")
    sb.appendEntry("或者要清的已经是空的，没有清成。")
    return sb.toStringEntry()
}

/**
 * inbox-download-now (v10.351.0):
 * button and feedback words for
 * acting straight from a download
 * notification row. Code 0 = retry
 * the download, 1 = already on its
 * way (button disabled, never
 * queued twice), 2 = downloaded and
 * ready to install, 3 = installed
 * and current, open it. Built here,
 * not in the click lambda (R8
 * outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0).
 */
internal fun inboxDownloadButtonText(
    code: Int,
): String {
    val sb = StringBuilder()
    if (code == 1) {
        sb.appendEntry("正在下载中")
    } else if (code == 2) {
        sb.appendEntry("去安装")
    } else if (code == 3) {
        sb.appendEntry("打开这个 App")
    } else {
        sb.appendEntry("重新下载")
    }
    return sb.toStringEntry()
}

internal fun inboxDownloadFeedbackText(
    code: Int,
    name: String,
): String {
    val sb = StringBuilder()
    if (code == 2) {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry(
            "」已经下好了，正在打开安装。"
        )
    } else if (code == 3) {
        sb.appendEntry("正在打开「")
        sb.appendEntry(name)
        sb.appendEntry("」。")
    } else {
        sb.appendEntry("已排队重新下载「")
        sb.appendEntry(name)
        sb.appendEntry(
            "」，去「我的 → 下载队列」看进度。"
        )
    }
    sb.appendEntry("这条通知已标已读。")
    return sb.toStringEntry()
}

/**
 * recent-favorite-missing
 * (v10.355.0): button, confirm and
 * feedback words for favoriting the
 * recently viewed apps that are not
 * favorited yet, all at once. Built
 * here, not in click lambdas.
 */
internal fun recentFavoriteButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("收藏最近看过还没收藏的（")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun recentFavoriteConfirmText(
    count: Int,
    already: Int,
    missingCatalog: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把最近看过里还没收藏的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个 App 一次收藏起来。")
    if (already > 0) {
        sb.appendEntry("已经收藏的 ")
        sb.appendEntry(already)
        sb.appendEntry(" 个不动；")
    }
    if (missingCatalog > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(missingCatalog)
        sb.appendEntry(" 个已不在目录里，")
        sb.appendEntry("没算进来；")
    }
    sb.appendEntry("只进收藏，不塞进分组、")
    sb.appendEntry("不打标签，想整理去收藏页。")
    sb.appendEntry("最近看过的名单和顺序不变。")
    return sb.toStringEntry()
}

internal fun recentFavoriteFeedbackText(
    added: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已收藏最近看过的 ")
    sb.appendEntry(added)
    sb.appendEntry(" 个 App，去「我的收藏」看。")
    return sb.toStringEntry()
}

/**
 * screenshot-save-gallery
 * (v10.356.0): gallery file name
 * for a saved screenshot. Built
 * here, not in a click lambda.
 * Path-hostile characters are
 * dropped, the app name part is
 * capped, empty falls back.
 */
internal fun screenshotSaveFileName(
    appName: String,
    index: Int,
    ext: String,
): String {
    val sb = StringBuilder()
    var kept = 0
    for (ch in appName) {
        if (kept >= 40) break
        if (ch == '/' || ch == '\\' ||
            ch == ':' || ch == '*' ||
            ch == '?' || ch == '"' ||
            ch == '<' || ch == '>' ||
            ch == '|' || ch < ' '
        ) {
            continue
        }
        sb.appendEntry(ch)
        kept++
    }
    var base = sb.toStringEntry().trimEntry()
    if (base.isEmpty()) base = "App"
    val out = StringBuilder()
    out.appendEntry(base)
    out.appendEntry("-截图")
    out.appendEntry(index)
    out.appendEntry(".")
    out.appendEntry(ext)
    return out.toStringEntry()
}

/**
 * same-author-download-missing
 * (v10.353.0): button, confirm and
 * feedback words for downloading the
 * same-author apps that are not
 * installed yet, all at once. Built
 * here, not in click lambdas (R8
 * outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). Counts come from one
 * pass over the same-author list:
 * missing (queued), installed,
 * external and already on its way
 * (all three left alone, said so).
 */
internal fun sameAuthorDownloadButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载同一作者还没装的（")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun sameAuthorDownloadConfirmText(
    author: String,
    count: Int,
    sizeText: String,
    installed: Int,
    external: Int,
    busy: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载作者「")
    sb.appendEntry(author)
    sb.appendEntry("」还没装的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个 App")
    if (sizeText != "") {
        sb.appendEntry("，总大小约 ")
        sb.appendEntry(sizeText)
    } else {
        sb.appendEntry("，大小目录里没记全")
    }
    sb.appendEntry("。")
    if (installed > 0) {
        sb.appendEntry("已经装好的 ")
        sb.appendEntry(installed)
        sb.appendEntry(" 个不动；")
    }
    if (external > 0) {
        sb.appendEntry("官方外链的 ")
        sb.appendEntry(external)
        sb.appendEntry(" 个要去官方页下、不算进来；")
    }
    if (busy > 0) {
        sb.appendEntry("正在下载或待安装的 ")
        sb.appendEntry(busy)
        sb.appendEntry(" 个不重复排；")
    }
    sb.appendEntry("下载走和逐个下载同一条路，")
    sb.appendEntry("离线模式或流量计划拦下的")
    sb.appendEntry("会在下载队列里写明原因。")
    return sb.toStringEntry()
}

internal fun sameAuthorDownloadFeedbackText(
    count: Int,
    author: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队下载作者「")
    sb.appendEntry(author)
    sb.appendEntry("」还没装的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个 App，去「我的 → 下载队列」看进度。")
    return sb.toStringEntry()
}

/**
 * starred-unmatched-list (v10.352.0):
 * header and note words for starred
 * repos that are not in this catalog.
 * Built here, not in the UI lambda
 * (R8 outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). The header total and
 * the shown count come from the same
 * unmatched list; capped lists say so.
 * These projects are not collected
 * here and cannot be downloaded
 * in-store; rows only open GitHub.
 */
internal fun starredUnmatchedHeadText(
    total: Int,
    shown: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("不在本店目录里的星标 · ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    if (shown < total) {
        sb.appendEntry("（先列前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

// starred-search (v10.516.0): the
// starred shelf was the last long
// list with no search box; every
// other list got one in the
// v267-v293 line. Found counts
// split in-store vs not-in-catalog
// from the same two filtered
// lists, and the batch buttons
// above still cover the whole
// shelf, said out loud here.
internal fun starredSearchFoundText(
    inStore: Int,
    unmatched: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("找到 ")
    sb.appendEntry(inStore + unmatched)
    sb.appendEntry(" 个（店里 ")
    sb.appendEntry(inStore)
    sb.appendEntry(" 个 · 店里没有 ")
    sb.appendEntry(unmatched)
    sb.appendEntry(" 个）。上面两个批量按钮仍管整份名单。")
    return sb.toStringEntry()
}

internal fun starredSearchEmptyText(): String {
    return "换个词试试，或者清空搜索看全部星标。"
}

internal fun starredUnmatchedNoteText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这些是你星标过、但本店还没收录的项目，")
    sb.appendEntry("店里下不了；点一行去 GitHub 看这个仓库。")
    return sb.toStringEntry()
}

/**
 * starred-unmatched-more (v10.493.0):
 * step-expand words for the unmatched
 * starred list, which used to stop at
 * the first twenty with no way to see
 * or unstar the rest. Built here, not
 * in the UI lambda. Shown, next and
 * total all come from the same
 * unmatched list.
 */
internal fun starredUnmatchedMoreButtonText(
    nextCount: Int,
    shownCount: Int,
    totalCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("再看 ")
    sb.appendEntry(nextCount)
    sb.appendEntry(" 个（已看 ")
    sb.appendEntry(shownCount)
    sb.appendEntry(" / 共 ")
    sb.appendEntry(totalCount)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun starredUnmatchedCollapseButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("收起，只看前 20 个")
    return sb.toStringEntry()
}

/**
 * compare-quick-pick (v10.350.0):
 * header and row-meta words for the
 * compare picker's favorites /
 * recently-viewed shortcut section.
 * Source code 0 = favorite, 1 =
 * recently viewed. Built here, not
 * in the UI lambda (R8 outlined
 * lambda string building into an
 * unconditional cycle in
 * v10.313.0). The header total and
 * the shown count come from the same
 * deduped list; capped lists say so.
 */
// compare-quick-expand (v10.502.0):
// the shortcut list stored and
// showed only the first ten, with
// no way to reach the rest except
// searching one by one, and apps
// no longer in the catalog were
// dropped without a word. The
// list expands to all of them now
// and the header states the
// missing count from the same
// deduped union.
internal fun compareQuickPickHeadText(
    total: Int,
    shown: Int,
    missing: Int,
): String {
    var text = "先从你收藏和最近看过的里选（共 " +
        total.toString() + " 个"
    if (shown < total) {
        text += "，先列前 " + shown.toString() + " 个"
    } else if (total > 10) {
        text += "，已全部列出"
    }
    if (missing > 0) {
        text += "；另有 " + missing.toString() +
            " 个已不在目录里，没列"
    }
    return text + "）"
}

internal fun compareQuickPickExpandText(
    total: Int,
    expanded: Boolean,
): String {
    return if (expanded) {
        "收起，只看前十个"
    } else {
        "展开全部 " + total.toString() + " 个"
    }
}

internal fun compareQuickPickMetaText(
    category: String,
    sizeText: String,
    starsText: String,
    sourceCode: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(category)
    sb.appendEntry(" · ")
    sb.appendEntry(sizeText)
    if (starsText.isNotBlankEntry()) {
        sb.appendEntry(" · ★ ")
        sb.appendEntry(starsText)
    }
    if (sourceCode == 0) {
        sb.appendEntry(" · 你收藏的")
    } else {
        sb.appendEntry(" · 最近看过")
    }
    return sb.toStringEntry()
}

/**
 * inbox-update-now (v10.349.0):
 * button and feedback words for
 * updating straight from an update
 * notification row. Code 0 = ready
 * to queue, 1 = already on its way
 * (button disabled, never queued
 * twice), 2 = downloaded and ready
 * to install. Built here, not in
 * the click lambda (R8 outlined
 * lambda string building into an
 * unconditional cycle in
 * v10.313.0).
 */
internal fun inboxUpdateButtonText(
    code: Int,
    version: String,
): String {
    val sb = StringBuilder()
    if (code == 1) {
        sb.appendEntry("正在更新中")
    } else if (code == 2) {
        sb.appendEntry("去安装新版")
    } else if (version.isNotBlankEntry()) {
        sb.appendEntry("直接更新到 ")
        sb.appendEntry(version)
    } else {
        sb.appendEntry("直接更新")
    }
    return sb.toStringEntry()
}

internal fun inboxUpdateFeedbackText(
    name: String,
    version: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队更新「")
    sb.appendEntry(name)
    sb.appendEntry("」")
    if (version.isNotBlankEntry()) {
        sb.appendEntry("到 ")
        sb.appendEntry(version)
    }
    sb.appendEntry(
        "，去「我的 → 下载队列」看进度。"
    )
    sb.appendEntry("这条通知已标已读。")
    return sb.toStringEntry()
}

internal fun inboxInstallFeedbackText(
    name: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(name)
    sb.appendEntry(
        "」的新版已经下好了，正在打开安装。"
    )
    sb.appendEntry("这条通知已标已读。")
    return sb.toStringEntry()
}

/**
 * detail-download-history (v10.348.0):
 * plain-words line for the detail info
 * card saying when this app was last
 * downloaded here, which version, and
 * whether it verified. Built here, not
 * in the UI lambda (R8 outlined lambda
 * string building into an unconditional
 * cycle in v10.313.0). Records are
 * newest first and capped at 50, so the
 * count is honestly scoped to the
 * records kept; no match returns null
 * and the row does not appear -- never
 * claim the app was never downloaded.
 */
internal fun detailDownloadHistoryText(
    records: List<DownloadRecord>,
    appId: String,
): String? {
    var count = 0
    var latest: DownloadRecord? = null
    for (record in records) {
        if (record.appId == appId) {
            count++
            if (latest == null) {
                latest = record
            }
        }
    }
    val last = latest ?: return null
    val sb = StringBuilder()
    if (last.timeMillis > 0L) {
        sb.appendEntry("最近一次 ")
        sb.appendEntry(
            formatDateTimeEntry(last.timeMillis)
        )
        sb.appendEntry(" 下的")
    } else {
        sb.appendEntry("最近一次下的时间没记清")
    }
    if (last.version.isNotBlankEntry()) {
        sb.appendEntry("，版本 ")
        sb.appendEntry(last.version)
    }
    if (last.ok) {
        sb.appendEntry("，已校验")
    } else {
        sb.appendEntry("，没下成")
    }
    sb.appendEntry("；下载记录里共 ")
    sb.appendEntry(count)
    sb.appendEntry(" 次")
    return sb.toStringEntry()
}

/**
 * favorites-update-all (v10.347.0):
 * summary/button/confirm/queued text
 * for updating every installed favorite
 * with an in-store update in one go.
 * Built here, not in click lambdas (R8
 * outlined lambda string building into
 * an unconditional cycle in v10.313.0).
 * target + active + ignored + external
 * = total favorites with an update
 * (mutually exclusive buckets from the
 * same favorites list); the button,
 * confirm and queue loop all use the
 * same target list.
 */
internal fun favScopeLabelText(
    groupScope: Int,
    groupName: String?,
    tagFilter: String?,
): String {
    val sb = StringBuilder()
    var wroteGroup = false
    if (groupScope == 1 && groupName != null) {
        sb.appendEntry("「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组")
        wroteGroup = true
    } else if (groupScope == 2) {
        sb.appendEntry("未分组")
        wroteGroup = true
    }
    if (tagFilter != null) {
        if (wroteGroup) {
            sb.appendEntry("＋")
        }
        if (tagFilter.isEmptyEntry()) {
            sb.appendEntry("未打标签")
        } else {
            sb.appendEntry("「")
            sb.appendEntry(tagFilter)
            sb.appendEntry("」标签")
        }
    }
    return sb.toStringEntry()
}

// favorites-random-pick (v10.433.0):
// summary line for the random-pick row
// on the favorites page; count is the
// same filtered list the pick draws
// from, so the number cannot promise
// a wider pool than the button uses.
internal fun favRandomSummaryText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("不知道先看哪个？从现在这批 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏里随机挑一个。")
    return sb.toStringEntry()
}

// compare-head-favorite (v10.434.0):
// label for the favorite toggle on a
// compare head card; words follow the
// real favorites set, so the button
// never claims a state it is not in.
internal fun compareFavoriteButtonText(
    favorited: Boolean,
): String {
    val sb = StringBuilder()
    if (favorited) {
        sb.appendEntry("已收藏，点按取消")
    } else {
        sb.appendEntry("收藏这个")
    }
    return sb.toStringEntry()
}

// feedback-info-copy (v10.435.0):
// one plain-text paragraph for bug
// reports: store version, catalog
// size and date, Android release and
// device model, all read from the
// same values the about page shows
// or the system Build fields. No
// account, favorites or installed
// list ever goes in; a catalog that
// has not loaded yet says so instead
// of reporting a fake zero.
internal fun feedbackInfoText(
    versionName: String,
    catalogCount: Int,
    catalogGeneratedAt: String?,
): String {
    val sb = StringBuilder()
    sb.appendEntry("TuxunOpen 反馈信息：商店版本 v")
    sb.appendEntry(versionName)
    if (catalogCount > 0) {
        sb.appendEntry("，目录共 ")
        sb.appendEntry(catalogCount)
        sb.appendEntry(" 个 App")
        if (catalogGeneratedAt != null &&
            catalogGeneratedAt.isNotBlankEntry()
        ) {
            sb.appendEntry("（生成于 ")
            sb.appendEntry(
                formatDate(catalogGeneratedAt)
            )
            sb.appendEntry("）")
        } else {
            sb.appendEntry("（生成时间没记到）")
        }
    } else {
        sb.appendEntry("，目录还没加载出来")
    }
    sb.appendEntry("。")
    val release = Build.VERSION.RELEASE
    if (release != null && release.isNotBlankEntry()) {
        sb.appendEntry("安卓 ")
        sb.appendEntry(release)
        sb.appendEntry("（SDK ")
        sb.appendEntry(Build.VERSION.SDK_INT)
        sb.appendEntry("）")
    } else {
        sb.appendEntry("安卓版本没记到（SDK ")
        sb.appendEntry(Build.VERSION.SDK_INT)
        sb.appendEntry("）")
    }
    val maker = Build.MANUFACTURER
    val model = Build.MODEL
    val hasMaker = maker != null &&
        maker.isNotBlankEntry()
    val hasModel = model != null &&
        model.isNotBlankEntry()
    if (hasMaker || hasModel) {
        sb.appendEntry("，机型 ")
        if (hasMaker && hasModel &&
            maker != model
        ) {
            sb.appendEntry(maker)
            sb.appendEntry(" ")
            sb.appendEntry(model)
        } else if (hasModel) {
            sb.appendEntry(model)
        } else {
            sb.appendEntry(maker)
        }
    }
    sb.appendEntry("。")
    return sb.toStringEntry()
}

internal fun feedbackInfoFeedbackText(
    copied: Boolean,
): String {
    val sb = StringBuilder()
    if (copied) {
        sb.appendEntry("反馈信息已复制，粘贴到反馈里就行。")
    } else {
        sb.appendEntry("复制失败，剪贴板忙，再点一次试试。")
    }
    return sb.toStringEntry()
}

internal fun favUpdateSummaryText(
    scopeLabel: String,
    total: Int,
    active: Int,
    ignored: Int,
    external: Int,
): String {
    val sb = StringBuilder()
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry(scopeLabel)
        sb.appendEntry("里 ")
    }
    sb.appendEntry(total)
    sb.appendEntry(" 个收藏有新版")
    var wrotePart = false
    if (active > 0 || ignored > 0 ||
        external > 0
    ) {
        sb.appendEntry("（其中 ")
        if (active > 0) {
            sb.appendEntry(active)
            sb.appendEntry(" 个已在路上")
            wrotePart = true
        }
        if (ignored > 0) {
            if (wrotePart) {
                sb.appendEntry("、")
            }
            sb.appendEntry(ignored)
            sb.appendEntry(" 个你先不更新")
            wrotePart = true
        }
        if (external > 0) {
            if (wrotePart) {
                sb.appendEntry("、")
            }
            sb.appendEntry(external)
            sb.appendEntry(
                " 个是官方外链，要去官方页"
            )
        }
        sb.appendEntry("）")
    }
    return sb.toStringEntry()
}

internal fun favUpdateButtonText(
    scopeLabel: String,
    target: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    if (target <= 0) {
        if (active > 0) {
            sb.appendEntry("都在更新中")
        } else {
            sb.appendEntry("没有能直接更新的")
        }
        return sb.toStringEntry()
    }
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("更新")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("收藏的新版（")
    } else {
        sb.appendEntry("更新收藏里的新版（")
    }
    sb.appendEntry(target)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun favUpdateConfirmText(
    scopeLabel: String,
    count: Int,
    sizeText: String,
    active: Int,
    ignored: Int,
    external: Int,
): String {
    val sb = StringBuilder()
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("范围只限")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("，其它收藏不动。")
    }
    sb.appendEntry("更新 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏到目录版，")
    sb.appendEntry("总大小约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。已忽略的更新")
    sb.appendEntry("和官方外链的不动；")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，")
        sb.appendEntry("不会重复排队；")
    }
    if (ignored > 0) {
        sb.appendEntry(ignored)
        sb.appendEntry(" 个你先不更新，")
        sb.appendEntry("没动它们；")
    }
    if (external > 0) {
        sb.appendEntry(external)
        sb.appendEntry(" 个是官方外链，")
        sb.appendEntry("要去官方页下；")
    }
    sb.appendEntry("更新走和逐个更新")
    sb.appendEntry("同一条路，")
    sb.appendEntry("离线模式或流量计划")
    sb.appendEntry("拦下的会在下载队列")
    sb.appendEntry("里写明原因。")
    return sb.toStringEntry()
}

internal fun favUpdateConfirmButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("更新 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun favUpdateQueuedText(
    scopeLabel: String,
    count: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队更新 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏")
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("（")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("）")
    }
    sb.appendEntry("，去")
    sb.appendEntry("「我的 → 下载队列」")
    sb.appendEntry("看进度。")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，")
        sb.appendEntry("没重复排。")
    }
    return sb.toStringEntry()
}

/**
 * detail-permission-diff (v10.346.0):
 * one line comparing the catalog
 * version's recorded permissions with
 * the installed version's, shown on
 * the detail page before updating.
 * Names arrive already in plain words
 * and deduped (same names as the
 * permission groups below); counts
 * come from those same lists. The
 * catalog record may be incomplete,
 * so the line says so and never
 * promises the final installed set.
 * Built here, not in the UI lambda
 * (R8 outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0).
 */
internal fun detailPermissionDiffText(
    addedNames: List<String>,
    removedNames: List<String>,
): String {
    val sb = StringBuilder()
    if (addedNames.isEmptyEntry() &&
        removedNames.isEmptyEntry()
    ) {
        sb.appendEntry(
            "更新到目录版，目录记的权限"
        )
        sb.appendEntry("和已装版一样。")
    } else {
        sb.appendEntry("更新到目录版，权限变化：")
        if (addedNames.isNotEmptyEntry()) {
            sb.appendEntry("多 ")
            sb.appendEntry(addedNames.sizeEntry())
            sb.appendEntry(" 项（")
            sb.appendEntry(
                addedNames.takeEntry(8)
                    .joinEntry("、")
            )
            if (addedNames.sizeEntry() > 8) {
                sb.appendEntry(" 等 ")
                sb.appendEntry(
                    addedNames.sizeEntry()
                )
                sb.appendEntry(" 项")
            }
            sb.appendEntry("）")
        }
        if (removedNames.isNotEmptyEntry()) {
            if (addedNames.isNotEmptyEntry()) {
                sb.appendEntry("；")
            }
            sb.appendEntry("少 ")
            sb.appendEntry(removedNames.sizeEntry())
            sb.appendEntry(" 项（")
            sb.appendEntry(
                removedNames.takeEntry(8)
                    .joinEntry("、")
            )
            if (removedNames.sizeEntry() > 8) {
                sb.appendEntry(" 等 ")
                sb.appendEntry(
                    removedNames.sizeEntry()
                )
                sb.appendEntry(" 项")
            }
            sb.appendEntry("）")
        }
        sb.appendEntry("。")
    }
    sb.appendEntry("目录记的权限可能不全，")
    sb.appendEntry("装的时候敏感权限系统")
    sb.appendEntry("还会再问。")
    return sb.toStringEntry()
}

/**
 * batch-ignore (v10.345.0): button /
 * dialog / feedback text for making
 * only the picked apps skip this
 * update in batch manage. Built here,
 * not in the button or click lambda
 * (R8 outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). Buckets from the same
 * selected lists the summary counts:
 * target (in-store update, not yet
 * ignored) + already ignored + no
 * in-store update = picked total.
 */
internal fun batchIgnoreButtonText(
    selectedCount: Int,
    targetCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("勾选的先不更新（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (targetCount <= 0) {
        sb.appendEntry("没有可忽略的）")
    } else {
        sb.appendEntry(targetCount)
        sb.appendEntry(" 个有新版）")
    }
    return sb.toStringEntry()
}

internal fun batchIgnoreDialogText(
    targetCount: Int,
    alreadyCount: Int,
    noUpdateCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("勾选里有 ")
    sb.appendEntry(targetCount)
    sb.appendEntry(" 个有店内新版，确认后")
    sb.appendEntry("这几个先不更新，更新页")
    sb.appendEntry("不再催它们")
    if (alreadyCount > 0) {
        sb.appendEntry("；本来就忽略了的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个不动")
    }
    if (noUpdateCount > 0) {
        sb.appendEntry("；没有店内新版的 ")
        sb.appendEntry(noUpdateCount)
        sb.appendEntry(" 个也不动")
    }
    sb.appendEntry("。没勾选的待更新一个")
    sb.appendEntry("不碰。想恢复，去更新页")
    sb.appendEntry("「已忽略」里恢复、全部")
    sb.appendEntry("恢复提醒，或者在批量")
    sb.appendEntry("管理勾选后点「勾选的")
    sb.appendEntry("恢复提醒」。")
    return sb.toStringEntry()
}

internal fun batchIgnoreFeedbackText(
    added: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    if (added <= 0) {
        sb.appendEntry("勾选的没有可忽略的")
        sb.appendEntry("新版，没有改动。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已让 ")
    sb.appendEntry(added)
    sb.appendEntry(" 个 App 先不更新，")
    sb.appendEntry("更新页不再催它们")
    if (alreadyCount > 0) {
        sb.appendEntry("；本来就忽略了的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个没动")
    }
    sb.appendEntry("。勾选还留着。")
    return sb.toStringEntry()
}

/**
 * batch-subscribe (v10.340.0): button /
 * feedback text for turning update
 * reminders on for every picked app in
 * batch manage. Built here, not in the
 * button or click lambda (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * newCount is the picked-but-not-
 * subscribed count from the same
 * selected list the summary counts, so
 * already-on + newCount = picked total.
 */
internal fun batchSubscribeButtonText(
    selectedCount: Int,
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("批量开更新提醒（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (newCount <= 0) {
        sb.appendEntry("都已开提醒）")
    } else {
        sb.appendEntry(newCount)
        sb.appendEntry(" 个还没开）")
    }
    return sb.toStringEntry()
}

internal fun batchSubscribeFeedbackText(
    added: Int,
    already: Int,
): String {
    val sb = StringBuilder()
    if (added <= 0) {
        sb.appendEntry("勾选的都已经开着更新提醒了，")
        sb.appendEntry("没有新增。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已给 ")
    sb.appendEntry(added)
    sb.appendEntry(" 个 App 开更新提醒，")
    sb.appendEntry("有新版就提醒你")
    if (already > 0) {
        sb.appendEntry("；原来就开着的 ")
        sb.appendEntry(already)
        sb.appendEntry(" 个没动")
    }
    sb.appendEntry("。勾选还留着。")
    return sb.toStringEntry()
}

/**
 * batch-favorite (v10.322.0): batch-favorite
 * button/feedback text for batch manage. Built
 * here, not in the button or click lambda (R8
 * outlined lambda string building into an
 * unconditional cycle in v10.313.0). newCount is
 * the picked-but-not-favorited count from the
 * same selected list the summary counts, so
 * already-favorited + newCount = picked total.
 */
internal fun batchFavoriteButtonText(
    selectedCount: Int,
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("批量收藏（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (newCount <= 0) {
        sb.appendEntry("都已收藏）")
    } else {
        sb.appendEntry(newCount)
        sb.appendEntry(" 个还没收藏）")
    }
    return sb.toStringEntry()
}

// ratings-update (v10.439.0): summary
// line for the ratings page head when
// some rated / noted apps can update
// in-store right from the list; zero
// = empty, the card reads as before.
// The count is the same eligible set
// that puts a button on each row.
internal fun ratingsUpdateSummaryText(
    count: Int,
): String {
    if (count <= 0) {
        return ""
    }
    return "全部评分里有 " + count.toStringEntry() +
        " 个有新版，能在店内直接更新，" +
        "名单里点「更新」就行；" +
        "官方外链和被你忽略的不算。"
}

// ratings-update (v10.439.0): one
// version line on a rated row that
// can update; unknown installed
// version and unknown size are said
// plainly / left out, never faked.
internal fun ratingsUpdateRowText(
    installedVersion: String,
    newVersion: String,
    sizeText: String,
): String {
    val sb = StringBuilder()
    if (installedVersion.isBlankEntry()) {
        sb.appendEntry("已装（版本没记下）")
    } else {
        sb.appendEntry("已装 ")
        sb.appendEntry(installedVersion)
    }
    sb.appendEntry(" → 新版 ")
    if (newVersion.isBlankEntry()) {
        sb.appendEntry("（版本没标）")
    } else {
        sb.appendEntry(newVersion)
    }
    if (sizeText.isNotBlankEntry()) {
        sb.appendEntry(" · 安装包约 ")
        sb.appendEntry(sizeText)
    }
    return sb.toStringEntry()
}

// ratings-update (v10.439.0): the
// row button; blank new version
// keeps the plain word.
internal fun ratingsUpdateButtonText(
    newVersion: String,
): String {
    if (newVersion.isBlankEntry()) {
        return "更新"
    }
    return "更新到 " + newVersion
}

// ratings-update (v10.439.0):
// feedback after queueing one rated
// app's update from the list.
internal fun ratingsUpdateFeedbackText(
    name: String,
    newVersion: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队更新「")
    sb.appendEntry(name)
    sb.appendEntry("」")
    if (newVersion.isNotBlankEntry()) {
        sb.appendEntry("到 ")
        sb.appendEntry(newVersion)
    }
    sb.appendEntry("，去下载队列看进度，下完点安装。")
    return sb.toStringEntry()
}

// changes-removed-mine (v10.438.0):
// mark for one removed entry that
// the user had favorited, subscribed
// to update reminders for, or rated
// / noted. No relation = empty, so
// the row stays exactly as before.
internal fun removedMineMarkText(
    favorite: Boolean,
    subscribed: Boolean,
    noted: Boolean,
): String {
    val sb = StringBuilder()
    if (favorite) {
        sb.appendEntry("你收藏过")
    }
    if (subscribed) {
        if (sb.isNotEmptyEntry()) {
            sb.appendEntry("、")
        }
        sb.appendEntry("订过更新提醒")
    }
    if (noted) {
        if (sb.isNotEmptyEntry()) {
            sb.appendEntry("、")
        }
        sb.appendEntry("打过分或写过笔记")
    }
    if (sb.isEmptyEntry()) {
        return ""
    }
    return "（" + sb.toStringEntry() + "）"
}

// changes-removed-mine (v10.438.0):
// one sentence appended to the
// removed-section explanation when
// some removed entries are the
// user's own; zero = empty, the
// card reads exactly as before.
internal fun removedMineSummaryText(
    mineCount: Int,
): String {
    if (mineCount <= 0) {
        return ""
    }
    return "其中 " + mineCount.toStringEntry() +
        " 个和你有关，下面标出来了，" +
        "你的收藏、更新提醒和评分笔记" +
        "都还留在这台手机上。"
}

// coverage-duplicate-rows (v10.437.0):
// subtitle for one duplicate entry
// row: category, author, version
// and source joined so same-name
// entries can be told apart. Blank
// fields are skipped, never filled
// with a made-up value; all blank
// says so plainly.
internal fun duplicateRowSubtitleText(
    category: String,
    author: String,
    versionName: String,
    sourceLabel: String,
): String {
    val sb = StringBuilder()
    if (category.isNotBlankEntry()) {
        sb.appendEntry(category)
    }
    if (author.isNotBlankEntry()) {
        if (sb.isNotEmptyEntry()) {
            sb.appendEntry(" · ")
        }
        sb.appendEntry(author)
    }
    if (versionName.isNotBlankEntry()) {
        if (sb.isNotEmptyEntry()) {
            sb.appendEntry(" · ")
        }
        sb.appendEntry(versionName)
    }
    if (sourceLabel.isNotBlankEntry()) {
        if (sb.isNotEmptyEntry()) {
            sb.appendEntry(" · ")
        }
        sb.appendEntry(sourceLabel)
    }
    if (sb.isEmptyEntry()) {
        return "目录里没记分类、作者和版本"
    }
    return sb.toStringEntry()
}

// batch-selected-size (v10.436.0):
// one line for the batch header and
// the batch-uninstall confirm: the
// picked apps' installed base APK
// sizes added up, from the same
// apkBytes each row shows. Picks
// with no recorded size are counted
// apart and never enter the total
// as a fake zero; data and split
// APKs are not counted, so the
// wording says about that much.
internal fun batchSelectedSizeText(
    knownBytes: Long,
    unknownCount: Int,
): String {
    val sb = StringBuilder()
    if (knownBytes <= 0L) {
        sb.appendEntry("勾选的都没记到安装包大小，")
        sb.appendEntry("算不出共占多大。")
        return sb.toStringEntry()
    }
    sb.appendEntry("勾选的安装包共 ")
    sb.appendEntry(formatSizeEntry(knownBytes))
    sb.appendEntry("，批量卸载完大约腾出这么多")
    sb.appendEntry("（只算安装包本身，不含数据和分包）。")
    if (unknownCount > 0) {
        sb.appendEntry("其中 ")
        sb.appendEntry(unknownCount)
        sb.appendEntry(" 个没记到大小，没算进去。")
    }
    return sb.toStringEntry()
}

internal fun batchFavoriteFeedbackText(
    added: Int,
    already: Int,
): String {
    val sb = StringBuilder()
    if (added <= 0) {
        sb.appendEntry("勾选的都已经收藏过了，")
        sb.appendEntry("没有新增。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已收藏 ")
    sb.appendEntry(added)
    sb.appendEntry(" 个")
    if (already > 0) {
        sb.appendEntry("，另有 ")
        sb.appendEntry(already)
        sb.appendEntry(" 个本来就收藏着，")
        sb.appendEntry("没动它们")
    }
    sb.appendEntry("。去「我的 → 我的收藏」")
    sb.appendEntry("就能看到。")
    return sb.toStringEntry()
}

/**
 * home-layout-reset-confirm (v10.330.0):
 * confirm / feedback text for resetting
 * the home section layout. Built here,
 * not in button or dialog lambdas (R8
 * outlined lambda string building into
 * an unconditional cycle in v10.313.0).
 * visible + hidden = section total
 * (mutually exclusive buckets from the
 * same layout the header counts).
 */
internal fun homeLayoutResetConfirmText(
    visibleCount: Int,
    totalCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("现在首页显示 ")
    sb.appendEntry(visibleCount)
    sb.appendEntry(" 个区块")
    val hiddenCount = totalCount - visibleCount
    if (hiddenCount > 0) {
        sb.appendEntry("，藏着 ")
        sb.appendEntry(hiddenCount)
        sb.appendEntry(" 个")
    } else {
        sb.appendEntry("，没有藏着的区块")
    }
    sb.appendEntry("。确认后顺序和显隐都")
    sb.appendEntry("变回默认，自己排的顺序会丢，")
    sb.appendEntry("藏着的也会重新显示。")
    sb.appendEntry("只想把藏着的显示回来、")
    sb.appendEntry("顺序别动，就点「先留着」，")
    sb.appendEntry("回去用「全部显示」。")
    return sb.toStringEntry()
}

internal fun homeLayoutResetFeedbackText(
    visibleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已恢复默认顺序和显示，")
    sb.appendEntry("首页现在显示 ")
    sb.appendEntry(visibleCount)
    sb.appendEntry(" 个区块。")
    return sb.toStringEntry()
}

/**
 * detail-favorite-group (v10.333.0):
 * button / dialog / row / feedback
 * text for putting one app into a
 * favorite group from its detail
 * page. Built here, not in button
 * or click lambdas (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * groupName null = ungrouped (or
 * not favorited yet when favorited
 * is false).
 */
internal fun detailGroupButtonText(
    favorited: Boolean,
    groupName: String?,
): String {
    val sb = StringBuilder()
    if (!favorited) {
        sb.appendEntry("放进收藏分组（还没收藏，")
        sb.appendEntry("放进去会自动收藏）")
    } else if (groupName == null) {
        sb.appendEntry("收藏分组：未分组，")
        sb.appendEntry("点这里选组")
    } else {
        sb.appendEntry("收藏分组：「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组，点这里换组")
    }
    return sb.toStringEntry()
}

internal fun detailGroupDialogText(
    appName: String,
    favorited: Boolean,
    groupName: String?,
    groupCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(appName)
    if (!favorited) {
        sb.appendEntry("」现在还没收藏，")
        sb.appendEntry("放进哪个组就会自动收藏。")
    } else if (groupName == null) {
        sb.appendEntry("」现在已收藏、")
        sb.appendEntry("还没进组。")
    } else {
        sb.appendEntry("」现在在「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组。")
    }
    sb.appendEntry("一个 App 只能在一个组里，")
    sb.appendEntry("在别的组会移过来。")
    if (groupCount <= 0) {
        sb.appendEntry("还没有收藏分组，")
        sb.appendEntry("在下面填个名字，")
        sb.appendEntry("建组并放进去；")
        sb.appendEntry("也可以选未分组只收藏。")
    } else {
        sb.appendEntry("点哪个组就放进哪组，")
        sb.appendEntry("也可以在下面新建一个组。")
    }
    return sb.toStringEntry()
}

internal fun detailGroupRowText(
    groupName: String,
    memberCount: Int,
    isCurrent: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry(groupName)
    sb.appendEntry("（现有 ")
    sb.appendEntry(memberCount)
    if (isCurrent) {
        sb.appendEntry(" 个 · 现在就在这个组）")
    } else {
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

internal fun detailGroupFeedbackText(
    appName: String,
    groupName: String?,
    wasFavorited: Boolean,
    alreadyThere: Boolean,
): String {
    val sb = StringBuilder()
    if (groupName == null) {
        if (wasFavorited) {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」已移到未分组，")
            sb.appendEntry("收藏留着。")
        } else {
            sb.appendEntry("已收藏「")
            sb.appendEntry(appName)
            sb.appendEntry("」，没有进组。")
        }
    } else if (alreadyThere) {
        sb.appendEntry("「")
        sb.appendEntry(appName)
        sb.appendEntry("」本来就在「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组里。")
    } else if (wasFavorited) {
        sb.appendEntry("「")
        sb.appendEntry(appName)
        sb.appendEntry("」已放进「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组。")
    } else {
        sb.appendEntry("已收藏「")
        sb.appendEntry(appName)
        sb.appendEntry("」，并放进「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组。")
    }
    return sb.toStringEntry()
}

/**
 * changes-favorite-new (v10.334.0):
 * button / feedback text for
 * favoriting every not-yet-favorited
 * app in the catalog change center's
 * added list. Built here, not in
 * button or click lambdas (R8
 * outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). new + already + missing
 * = distinct added total (mutually
 * exclusive buckets from the same
 * de-duplicated added list).
 */
internal fun changesFavoriteNewButtonText(
    newCount: Int,
    alreadyCount: Int,
    missingCount: Int,
): String {
    val sb = StringBuilder()
    if (newCount > 0) {
        sb.appendEntry("收藏这次新增还没收藏的（")
        sb.appendEntry(newCount)
        sb.appendEntry(" 个）")
    } else if (alreadyCount > 0) {
        sb.appendEntry("这次新增都收藏过了（")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个）")
    } else {
        sb.appendEntry("这次新增在目录里都找不到了（")
        sb.appendEntry(missingCount)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

internal fun changesFavoriteNewFeedbackText(
    addedCount: Int,
    alreadyCount: Int,
    missingCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已新收藏 ")
    sb.appendEntry(addedCount)
    sb.appendEntry(" 个，这次新增里原来就收藏了 ")
    sb.appendEntry(alreadyCount)
    sb.appendEntry(" 个")
    if (missingCount > 0) {
        sb.appendEntry("，目录里找不到 ")
        sb.appendEntry(missingCount)
        sb.appendEntry(" 个没动")
    }
    sb.appendEntry("。")
    return sb.toStringEntry()
}

/**
 * download-cache-clean-confirm
 * (v10.332.0): confirm text for
 * cleaning the download cache from
 * settings. Built here, not in row
 * or dialog lambdas (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * Total is the same cacheBytes the
 * row subtitle shows.
 */
internal fun downloadCacheCleanConfirmText(
    cacheBytes: Long,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已下载安装包和")
    sb.appendEntry("图标截图缓存共占 ")
    sb.appendEntry(formatSizeEntry(cacheBytes))
    sb.appendEntry("。确认后这些都会")
    sb.appendEntry("删掉，下好的安装包没了")
    sb.appendEntry("之后没网时装不了，")
    sb.appendEntry("需要时重新下载。")
    sb.appendEntry("已经装好的 App、")
    sb.appendEntry("收藏和下载记录都不动。")
    sb.appendEntry("只想清图标和截图、")
    sb.appendEntry("把安装包留着，")
    sb.appendEntry("就点「先留着」取消，")
    sb.appendEntry("回去用下面")
    sb.appendEntry("「清理图标缓存」。")
    return sb.toStringEntry()
}

/**
 * batch-tag (v10.335.0): button /
 * dialog / row / feedback text for
 * tagging every picked app with one
 * tag from batch manage. Built here,
 * not in button or click lambdas (R8
 * outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). added + already + full
 * = picked total (mutually exclusive
 * buckets from the same selected
 * list); newFavorite is the subset
 * of added + already that was not
 * favorited before the tap.
 */
internal fun batchTagButtonText(
    selectedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("给勾选的打标签（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else {
        sb.appendEntry(selectedCount)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

internal fun batchTagDialogText(
    selectedCount: Int,
    newFavoriteCount: Int,
    tagCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共勾选 ")
    sb.appendEntry(selectedCount)
    sb.appendEntry(" 个")
    if (newFavoriteCount > 0) {
        sb.appendEntry("，其中 ")
        sb.appendEntry(newFavoriteCount)
        sb.appendEntry(" 个还没收藏，")
        sb.appendEntry("打上标签会自动收藏")
        val favorited = selectedCount - newFavoriteCount
        if (favorited > 0) {
            sb.appendEntry("；其余 ")
            sb.appendEntry(favorited)
            sb.appendEntry(" 个已收藏")
        }
    } else {
        sb.appendEntry("，都已收藏")
    }
    sb.appendEntry("。一个 App 最多 12 个标签、")
    sb.appendEntry("每个最多 20 个字；")
    sb.appendEntry("已经有这个标签的不重复打，")
    sb.appendEntry("标签已满 12 个的跳过、")
    sb.appendEntry("不挤掉旧标签。")
    if (tagCount <= 0) {
        sb.appendEntry("还没有用过的标签，")
        sb.appendEntry("在下面填个新标签，")
        sb.appendEntry("整批打上去。")
    } else {
        sb.appendEntry("点哪个标签就整批打哪个，")
        sb.appendEntry("也可以在下面填新标签。")
    }
    return sb.toStringEntry()
}

internal fun batchTagRowText(
    tag: String,
    totalCount: Int,
    pickedAlready: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(tag)
    sb.appendEntry("（现有 ")
    sb.appendEntry(totalCount)
    sb.appendEntry(" 个 · 勾选里 ")
    sb.appendEntry(pickedAlready)
    sb.appendEntry(" 个已经有）")
    return sb.toStringEntry()
}

internal fun batchTagFeedbackText(
    tag: String,
    addedCount: Int,
    alreadyCount: Int,
    fullCount: Int,
    newFavoriteCount: Int,
): String {
    val sb = StringBuilder()
    if (addedCount > 0) {
        sb.appendEntry("已给 ")
        sb.appendEntry(addedCount)
        sb.appendEntry(" 个打上「")
        sb.appendEntry(tag)
        sb.appendEntry("」标签")
    } else {
        sb.appendEntry("没有新打上「")
        sb.appendEntry(tag)
        sb.appendEntry("」标签")
    }
    if (newFavoriteCount > 0) {
        sb.appendEntry("，其中新收藏 ")
        sb.appendEntry(newFavoriteCount)
        sb.appendEntry(" 个")
    }
    if (alreadyCount > 0) {
        sb.appendEntry("；")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个原来就有这个标签，")
        sb.appendEntry("没重复打")
    }
    if (fullCount > 0) {
        sb.appendEntry("；")
        sb.appendEntry(fullCount)
        sb.appendEntry(" 个标签已满 12 个，")
        sb.appendEntry("跳过没挤掉旧标签")
    }
    sb.appendEntry("。勾选还留着。")
    return sb.toStringEntry()
}

/**
 * saved-search-rename (v10.336.0):
 * dialog / feedback / duplicate text
 * for renaming one saved search from
 * the manager dialog. Built here, not
 * in dialog or click lambdas (R8
 * outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). The summary is the
 * store's own condition summary, the
 * feedback name is the persisted name
 * (40-char cap applied by the store).
 */
internal fun savedSearchRenameDialogText(
    oldName: String,
    summary: String,
    pinned: Boolean,
    useCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("现在叫「")
    sb.appendEntry(oldName)
    sb.appendEntry("」，条件是：")
    sb.appendEntry(summary)
    sb.appendEntry("。改名只换名字，")
    sb.appendEntry("关键词、分类、置顶和")
    sb.appendEntry("用过次数都不动。")
    if (pinned) {
        sb.appendEntry("这一条是置顶的，")
        sb.appendEntry("改完还排在前面。")
    }
    if (useCount > 0) {
        sb.appendEntry("已经用过 ")
        sb.appendEntry(useCount)
        sb.appendEntry(" 次，次数留着。")
    }
    return sb.toStringEntry()
}

internal fun savedSearchRenameFeedbackText(
    name: String,
    changed: Boolean,
): String {
    val sb = StringBuilder()
    if (changed) {
        sb.appendEntry("已改名为「")
        sb.appendEntry(name)
        sb.appendEntry("」，条件、置顶和")
        sb.appendEntry("用过次数都没动。")
    } else {
        sb.appendEntry("名字没变，还是「")
        sb.appendEntry(name)
        sb.appendEntry("」。")
    }
    return sb.toStringEntry()
}

internal fun savedSearchRenameDuplicateText(
    name: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已经有保存的搜索叫「")
    sb.appendEntry(name)
    sb.appendEntry("」了，换个名字。")
    return sb.toStringEntry()
}

/**
 * offline-clean-orphan (v10.337.0):
 * button / dialog / feedback text for
 * clearing complete offline packages
 * whose app is no longer in the
 * catalog. Built here, not in button,
 * dialog or click lambdas (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * Feedback counts only files whose
 * delete really returned true.
 */
internal fun offlineOrphanButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清理目录里找不到的（")
    sb.appendEntry(count)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun offlineOrphanDialogText(
    count: Int,
    bytes: Long,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会删掉 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个目录里已经找不到")
    sb.appendEntry("对应 App 的完整安装包，")
    sb.appendEntry("共占 ")
    sb.appendEntry(formatSizeEntry(bytes))
    sb.appendEntry("。这些包在商店里已经")
    sb.appendEntry("下不回来，删了就没了；")
    sb.appendEntry("目录里有的离线包、")
    sb.appendEntry("没下完的包、已经装好的 ")
    sb.appendEntry("App 都一个不动。")
    return sb.toStringEntry()
}

internal fun offlineOrphanFeedbackText(
    removed: Int,
    freedBytes: Long,
    failed: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已清理目录里找不到的 ")
    sb.appendEntry(removed)
    sb.appendEntry(" 个，腾出 ")
    sb.appendEntry(formatSizeEntry(freedBytes))
    sb.appendEntry("。")
    if (failed > 0) {
        sb.appendEntry("还有 ")
        sb.appendEntry(failed)
        sb.appendEntry(" 个没删掉，")
        sb.appendEntry("留在名单里。")
    }
    return sb.toStringEntry()
}

/**
 * favorite-tag-rename (v10.338.0):
 * row / dialog / feedback text for
 * renaming one favorite tag across
 * every favorite carrying it. Built
 * here, not in dialog or click
 * lambdas (R8 outlined lambda string
 * building into an unconditional
 * cycle in v10.313.0). Feedback
 * counts apps the store really
 * rewrote; the name is the persisted
 * one (12-char cap applied by the
 * tag store clean).
 */
internal fun tagRenameRowText(
    tag: String,
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(tag)
    sb.appendEntry("」（")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏）")
    return sb.toStringEntry()
}

internal fun tagRenameDialogText(
    oldTag: String,
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("现在叫「")
    sb.appendEntry(oldTag)
    sb.appendEntry("」，有 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏带着它。")
    sb.appendEntry("改名一次全改，")
    sb.appendEntry("收藏本身和分组都不动；")
    sb.appendEntry("如果新名字已经是")
    sb.appendEntry("另一个标签，两批会合并，")
    sb.appendEntry("同一个 App 不会出现")
    sb.appendEntry("两个一样的标签。")
    sb.appendEntry("标签名最多 20 个字。")
    return sb.toStringEntry()
}

internal fun tagRenameFeedbackText(
    oldTag: String,
    newTag: String,
    count: Int,
    merged: Boolean,
): String {
    val sb = StringBuilder()
    if (count <= 0) {
        sb.appendEntry("这个标签已经不在了，")
        sb.appendEntry("名字没改成。")
        return sb.toStringEntry()
    }
    if (oldTag == newTag) {
        sb.appendEntry("名字没变，还是「")
        sb.appendEntry(newTag)
        sb.appendEntry("」。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已把标签「")
    sb.appendEntry(oldTag)
    sb.appendEntry("」改成「")
    sb.appendEntry(newTag)
    sb.appendEntry("」，")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏一起改了。")
    if (merged) {
        sb.appendEntry("和原来的「")
        sb.appendEntry(newTag)
        sb.appendEntry("」合并了，同一个 App")
        sb.appendEntry("不会出现两个一样的标签。")
    }
    return sb.toStringEntry()
}

/**
 * orphan-subscriptions (v10.342.0):
 * button/dialog/feedback text for
 * pruning subscriptions the catalog no
 * longer knows. Built here, not in UI
 * lambdas (R8 outlined lambda string
 * building into an unconditional cycle
 * in v10.313.0). The two buckets are
 * mutually exclusive; zero buckets are
 * omitted from the dialog/feedback.
 */
internal fun orphanSubButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清理失效订阅（")
    sb.appendEntry(total)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun orphanSubDialogText(
    single: Int,
    author: Int,
): String {
    val sb = StringBuilder()
    if (single > 0) {
        sb.appendEntry("单应用订阅里有 ")
        sb.appendEntry(single)
        sb.appendEntry(" 个不在当前目录")
    }
    if (author > 0) {
        if (single > 0) sb.appendEntry("，")
        sb.appendEntry("作者订阅里有 ")
        sb.appendEntry(author)
        sb.appendEntry(" 位作者不在当前目录")
    }
    sb.appendEntry(
        "，这些订阅留着也不会再提醒。"
    )
    sb.appendEntry(
        "确认后只清掉这些，还在目录里的"
    )
    sb.appendEntry(
        "单应用和作者订阅、全部分类订阅"
    )
    sb.appendEntry("一个不动。以后这些 App 或")
    sb.appendEntry(
        "作者重新收录，想提醒要重新订阅。"
    )
    return sb.toStringEntry()
}

internal fun orphanSubFeedbackText(
    single: Int,
    author: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已清理失效订阅 ")
    sb.appendEntry(single + author)
    sb.appendEntry(" 个")
    if (single > 0 && author > 0) {
        sb.appendEntry("（单应用 ")
        sb.appendEntry(single)
        sb.appendEntry(" 个、作者 ")
        sb.appendEntry(author)
        sb.appendEntry(" 个）")
    } else if (single > 0) {
        sb.appendEntry("（都是单应用订阅）")
    } else if (author > 0) {
        sb.appendEntry("（都是作者订阅）")
    }
    sb.appendEntry("，还在目录里的订阅都没动。")
    return sb.toStringEntry()
}

/**
 * detail-link-health (v10.344.0):
 * plain-words line for the catalog
 * link-check flags on the detail info
 * card. Built here, not in the UI
 * lambda (R8 outlined lambda string
 * building into an unconditional cycle
 * in v10.313.0). Fixed order, deduped;
 * unknown flags never invent a fault.
 * Honest: last catalog check, may have
 * recovered since.
 */
internal fun detailLinkHealthHas(
    flags: List<String>,
    name: String,
): Boolean {
    for (flag in flags) {
        if (flag == name) return true
    }
    return false
}

internal fun detailLinkHealthText(
    flags: List<String>,
): String {
    val sb = StringBuilder()
    var shown = 0
    if (detailLinkHealthHas(
            flags, "missing-download-link"
        )
    ) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("下载链接没了")
        shown++
    }
    if (detailLinkHealthHas(
            flags, "dead-download-link"
        )
    ) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("下载链接已经打不开了")
        shown++
    }
    if (detailLinkHealthHas(
            flags, "missing-source-link"
        )
    ) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("官方页面链接没了")
        shown++
    }
    if (detailLinkHealthHas(
            flags, "dead-source-link"
        )
    ) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("官方页面链接已经打不开了")
        shown++
    }
    if (detailLinkHealthHas(flags, "dead-icon-link")) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("图标链接坏了")
        shown++
    }
    if (detailLinkHealthHas(
            flags, "dead-screenshot-link"
        )
    ) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("截图链接坏了")
        shown++
    }
    if (detailLinkHealthHas(flags, "bad-screenshot")) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("截图看着不对劲")
        shown++
    }
    if (detailLinkHealthHas(flags, "apk-size-zero")) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("安装包大小记的是 0")
        shown++
    }
    if (detailLinkHealthHas(flags, "apk-size-huge")) {
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry("安装包特别大，下载会比较久")
        shown++
    }
    if (shown == 0) {
        sb.appendEntry("目录检查发现链接问题，")
        sb.appendEntry("具体哪项没记清")
    }
    sb.appendEntry("（目录上次检查的结果，")
    sb.appendEntry("现在可能已经恢复）")
    return sb.toStringEntry()
}

/**
 * queue-eta (v10.341.0):
 * whole-queue progress line for the
 * download queue summary card. Built
 * here, not in the UI lambda (R8
 * outlined lambda string building into
 * an unconditional cycle in v10.313.0).
 * Honest states: paused, speed not
 * measured yet, nothing transferring
 * yet, and unknown total size never
 * show a made-up ETA. ETA rounds up.
 */
internal fun queueProgressText(
    doneBytes: Long,
    totalBytes: Long,
    percent: Int,
    remainingBytes: Long,
    etaSeconds: Long?,
    pausedAll: Boolean,
    downloadingCount: Int,
): String {
    val sb = StringBuilder()
    if (totalBytes <= 0L) {
        sb.appendEntry("整队大小还没测出来，先不估时间。")
        return sb.toStringEntry()
    }
    sb.appendEntry("整队已下 ")
    sb.appendEntry(formatSizeEntry(doneBytes))
    sb.appendEntry(" / 共 ")
    sb.appendEntry(formatSizeEntry(totalBytes))
    sb.appendEntry("（")
    sb.appendEntry(percent)
    sb.appendEntry("%），还剩 ")
    sb.appendEntry(formatSizeEntry(remainingBytes))
    sb.appendEntry("。")
    if (pausedAll) {
        sb.appendEntry("已暂停，继续后才估时间。")
    } else if (etaSeconds != null) {
        sb.appendEntry("按当前速度约还要 ")
        if (etaSeconds < 60L) {
            sb.appendEntry(etaSeconds)
            sb.appendEntry(" 秒。")
        } else if (etaSeconds < 3600L) {
            sb.appendEntry((etaSeconds + 59L) / 60L)
            sb.appendEntry(" 分钟。")
        } else {
            sb.appendEntry(etaSeconds / 3600L)
            sb.appendEntry(" 小时 ")
            sb.appendEntry(
                (etaSeconds % 3600L + 59L) / 60L
            )
            sb.appendEntry(" 分钟。")
        }
    } else if (downloadingCount > 0) {
        sb.appendEntry("速度还没测出来，先不估时间。")
    } else {
        sb.appendEntry("还没开始传，先不估时间。")
    }
    return sb.toStringEntry()
}

/**
 * queue-prioritize-next (v10.368.0):
 * position line and feedback for the
 * download queue. Position and total
 * come from the same gate waiter
 * snapshot the prioritize action
 * reorders, never from list order.
 * Built here, not in row or click
 * lambdas.
 */
internal fun queuePositionText(
    position: Int,
    total: Int,
    pausedAll: Boolean,
): String {
    val sb = StringBuilder()
    if (pausedAll) {
        sb.appendEntry("已暂停 · ")
    }
    if (position <= 1) {
        sb.appendEntry("排队中，下一个就下它")
        if (total > 1) {
            sb.appendEntry("（共 ")
            sb.appendEntry(total)
            sb.appendEntry(" 个在等）")
        } else {
            sb.appendEntry("（就它一个在等）")
        }
    } else {
        sb.appendEntry("排队中第 ")
        sb.appendEntry(position)
        sb.appendEntry(" 个（共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个在等），等前面的下完")
    }
    return sb.toStringEntry()
}

internal fun queuePrioritizeFeedbackText(
    appName: String,
    result: Int,
    pausedAll: Boolean,
): String {
    val sb = StringBuilder()
    when (result) {
        0 -> {
            sb.appendEntry("已把「")
            sb.appendEntry(appName)
            sb.appendEntry("」挪到队首，下一个就下它；")
            sb.appendEntry("正在下的不受影响。")
            if (pausedAll) {
                sb.appendEntry("现在全部暂停着，")
                sb.appendEntry("点继续全部后按这个顺序下。")
            }
        }
        1 -> {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」已经在队首了，下一个就下它。")
        }
        else -> {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」已经不在排队里了，")
            sb.appendEntry("可能刚开始下或已取消，顺序没动。")
        }
    }
    return sb.toStringEntry()
}

/**
 * category-subscribe-chip (v10.339.0):
 * chip / feedback text for subscribing
 * to the category being browsed, right
 * on its header card. Built here, not
 * in chip or click lambdas (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * Feedback wording matches the
 * subscription-manage category rows:
 * both entries flip the same store.
 */
internal fun categorySubscribeChipText(
    subscribed: Boolean,
): String {
    val sb = StringBuilder()
    if (subscribed) {
        sb.appendEntry("已订阅本分类")
    } else {
        sb.appendEntry("订阅本分类")
    }
    return sb.toStringEntry()
}

internal fun categorySubscribeFeedbackText(
    category: String,
    subscribed: Boolean,
    wasSubscribed: Boolean,
): String {
    // catalog-sub-cap-1000 (v10.507.0):
    // off->off means the store was
    // full, not an unsubscribe.
    if (!subscribed && !wasSubscribed) {
        return catalogSubFullText(
            "分类", category,
        )
    }
    val sb = StringBuilder()
    if (subscribed) {
        sb.appendEntry("已订阅分类「")
        sb.appendEntry(category)
        sb.appendEntry("」，有新收录就提醒你。")
    } else {
        sb.appendEntry("已取消订阅分类「")
        sb.appendEntry(category)
        sb.appendEntry("」。")
    }
    return sb.toStringEntry()
}

/**
 * batch-group-move (v10.331.0): button /
 * dialog / row / feedback text for
 * putting picked apps into one favorite
 * group from batch manage. Built here,
 * not in button or click lambdas (R8
 * outlined lambda string building into
 * an unconditional cycle in v10.313.0).
 * newFavorite + alreadyFavorited =
 * picked total (mutually exclusive
 * buckets from the same selected list).
 */
internal fun batchGroupButtonText(
    selectedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("放进收藏分组（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else {
        sb.appendEntry(selectedCount)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

internal fun batchGroupDialogText(
    selectedCount: Int,
    newFavoriteCount: Int,
    groupCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共勾选 ")
    sb.appendEntry(selectedCount)
    sb.appendEntry(" 个")
    if (newFavoriteCount > 0) {
        sb.appendEntry("，其中 ")
        sb.appendEntry(newFavoriteCount)
        sb.appendEntry(" 个还没收藏，")
        sb.appendEntry("放进组会自动收藏")
        val favorited = selectedCount - newFavoriteCount
        if (favorited > 0) {
            sb.appendEntry("；其余 ")
            sb.appendEntry(favorited)
            sb.appendEntry(" 个已收藏")
        }
    } else {
        sb.appendEntry("，都已收藏")
    }
    sb.appendEntry("。")
    if (groupCount <= 0) {
        sb.appendEntry("还没有收藏分组，")
        sb.appendEntry("在下面填个名字，")
        sb.appendEntry("建组并把勾选的整批放进去。")
    } else {
        sb.appendEntry("点哪个组就整批放进哪组：")
        sb.appendEntry("在别的组的会移过来，")
        sb.appendEntry("已在本组的留着，")
        sb.appendEntry("一个 App 只能在一个组里。")
        sb.appendEntry("也可以在下面新建一个组。")
    }
    return sb.toStringEntry()
}

internal fun batchGroupRowText(
    groupName: String,
    memberCount: Int,
    pickedInGroup: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(groupName)
    sb.appendEntry("（现有 ")
    sb.appendEntry(memberCount)
    sb.appendEntry(" 个 · 勾选里 ")
    sb.appendEntry(pickedInGroup)
    sb.appendEntry(" 个已在组里）")
    return sb.toStringEntry()
}

internal fun batchGroupFeedbackText(
    groupName: String,
    total: Int,
    landed: Int,
    newFavoriteCount: Int,
    alreadyInGroup: Int,
): String {
    // fav-group-cap-10000 (v10.509.0):
    // landed is how many really went in;
    // a full group used to be reported
    // as the whole pick landing while
    // the overflow silently lost its
    // old group. landed + left = total.
    if (landed <= 0) {
        return "「" + groupName +
            "」组已经装满了（一个组最多 " +
            "10000 个），勾选的 " +
            total.toString() +
            " 个一个都没放进去，还留在" +
            "原来的组或未分组，收藏也没" +
            "动。勾选还留着。"
    }
    var text = "已把 " + landed.toString() +
        " 个放进「" + groupName + "」组"
    if (landed < total) {
        text += "，组装满了，还剩 " +
            (total - landed).toString() +
            " 个没放进去、留在原来的组" +
            "或未分组"
    }
    if (newFavoriteCount > 0) {
        text += "，其中新收藏 " +
            newFavoriteCount.toString() + " 个"
    }
    if (alreadyInGroup > 0) {
        text += "；" + alreadyInGroup.toString() +
            " 个本来就在这个组里"
    }
    text += "。勾选还留着。"
    return text
}

// fav-group-cap-10000 (v10.509.0):
// single move into a full group now
// changes nothing and says so, at the
// favorites move dialog and the detail
// group dialog alike. Where the app
// stays follows its state before the
// tap: old group, ungrouped favorite,
// or not favorited at all.
internal fun groupMoveFullText(
    appName: String,
    groupName: String,
    currentGroupName: String?,
    wasFavorited: Boolean,
): String {
    var text = "「" + groupName +
        "」组已经装满了（一个组最多 " +
        "10000 个），「" + appName +
        "」这次没有放进去，"
    text += if (currentGroupName != null) {
        "还留在「" + currentGroupName +
            "」组，收藏也没动。"
    } else if (wasFavorited) {
        "还留在未分组，收藏也没动。"
    } else {
        "也没有收藏上。"
    }
    return text
}

/**
 * batch-unfavorite (v10.329.0): button /
 * confirm / feedback text for batch
 * un-favorite in batch manage. Built
 * here, not in button or click lambdas
 * (R8 outlined lambda string building
 * into an unconditional cycle in
 * v10.313.0). favorited + notFavorited
 * = picked total (mutually exclusive
 * buckets from the same selected list).
 */
internal fun batchUnfavoriteButtonText(
    selectedCount: Int,
    favoritedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("批量取消收藏（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (favoritedCount <= 0) {
        sb.appendEntry("都没收藏）")
    } else {
        sb.appendEntry(favoritedCount)
        sb.appendEntry(" 个已收藏）")
    }
    return sb.toStringEntry()
}

internal fun batchUnfavoriteConfirmTitleText(
    favoritedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("批量取消收藏 ")
    sb.appendEntry(favoritedCount)
    sb.appendEntry(" 个？")
    return sb.toStringEntry()
}

internal fun batchUnfavoriteConfirmText(
    selectedCount: Int,
    favoritedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共勾选 ")
    sb.appendEntry(selectedCount)
    sb.appendEntry(" 个，其中 ")
    sb.appendEntry(favoritedCount)
    sb.appendEntry(" 个已收藏，会把这 ")
    sb.appendEntry(favoritedCount)
    sb.appendEntry(" 个移出收藏")
    val notFavorited = selectedCount - favoritedCount
    if (notFavorited > 0) {
        sb.appendEntry("；其余 ")
        sb.appendEntry(notFavorited)
        sb.appendEntry(" 个本来就没收藏，不动")
    } else {
        sb.appendEntry("，勾选的都已收藏")
    }
    sb.appendEntry("。标签和分组都留着，")
    sb.appendEntry("以后重新收藏还在；")
    sb.appendEntry("不会卸载 App 本身。")
    sb.appendEntry("勾选会保留，还能接着")
    sb.appendEntry("批量更新或导出清单。")
    return sb.toStringEntry()
}

internal fun batchUnfavoriteConfirmButtonText(
    favoritedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("取消收藏 ")
    sb.appendEntry(favoritedCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun batchUnfavoriteFeedbackText(
    removed: Int,
    notFavorited: Int,
): String {
    val sb = StringBuilder()
    if (removed <= 0) {
        sb.appendEntry("勾选的都还没收藏，")
        sb.appendEntry("没有取消。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已取消收藏 ")
    sb.appendEntry(removed)
    sb.appendEntry(" 个，标签和分组都留着")
    if (notFavorited > 0) {
        sb.appendEntry("；另有 ")
        sb.appendEntry(notFavorited)
        sb.appendEntry(" 个本来就没收藏，")
        sb.appendEntry("没动它们")
    }
    sb.appendEntry("。勾选还留着。")
    return sb.toStringEntry()
}

/**
 * favorites-download-confirm (v10.323.0):
 * summary/button/confirm/queued text for the
 * favorites download-all-missing row. Built
 * here, not in click lambdas (R8 outlined
 * lambda string building into an unconditional
 * cycle in v10.313.0). downloadable + active
 * = missing total (mutually exclusive buckets
 * from the same notInstalled list).
 */
internal fun favDownloadSummaryText(
    scopeLabel: String,
    total: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry(scopeLabel)
        sb.appendEntry("里 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个还没装")
    } else {
        sb.appendEntry(total)
        sb.appendEntry(" 个收藏还没装")
    }
    if (active > 0) {
        sb.appendEntry("（其中 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上：")
        sb.appendEntry("正在下载、排队、")
        sb.appendEntry("校验或待安装）")
    }
    return sb.toStringEntry()
}

internal fun favDownloadButtonText(
    scopeLabel: String,
    downloadable: Int,
): String {
    val sb = StringBuilder()
    if (downloadable <= 0) {
        sb.appendEntry("都在下载中")
        return sb.toStringEntry()
    }
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("下载")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("还没装的（")
    } else {
        sb.appendEntry("下载还没装的（")
    }
    sb.appendEntry(downloadable)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun favDownloadConfirmText(
    scopeLabel: String,
    count: Int,
    sizeText: String,
    active: Int,
): String {
    val sb = StringBuilder()
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("范围只限")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("，其它收藏不动。")
    }
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，总大小约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。已装的和官方外链的不动；")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，")
        sb.appendEntry("不会重复排队；")
    }
    sb.appendEntry("下载走和逐个下载同一条路，")
    sb.appendEntry("离线模式或流量计划拦下的")
    sb.appendEntry("会在下载队列里写明原因。")
    return sb.toStringEntry()
}

internal fun favDownloadConfirmButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun favDownloadQueuedText(
    scopeLabel: String,
    count: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏")
    if (scopeLabel.isNotEmptyEntry()) {
        sb.appendEntry("（")
        sb.appendEntry(scopeLabel)
        sb.appendEntry("）")
    }
    sb.appendEntry("，去")
    sb.appendEntry("「我的 → 下载队列」看进度。")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，没重复排。")
    }
    return sb.toStringEntry()
}

/**
 * updates-ignore-confirm (v10.324.0):
 * button/confirm text for the updates page
 * bulk ignore-all / restore-all actions. Built
 * here, not in click lambdas (R8 outlined
 * lambda string building into an unconditional
 * cycle in v10.313.0). total is the unfiltered
 * list the action acts on; inStore + external
 * = total, and shown is the search-filtered
 * count, so shown < total means rows the
 * search hides are acted on too.
 */
internal fun ignoreAllUpdatesButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("这些都先不更新（")
    sb.appendEntry(total)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun ignoreAllUpdatesConfirmText(
    total: Int,
    inStore: Int,
    external: Int,
    shown: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个有新版的先不更新")
    sb.appendEntry("（店内 ")
    sb.appendEntry(inStore)
    sb.appendEntry(" 个、官方外链 ")
    sb.appendEntry(external)
    sb.appendEntry(" 个）。")
    if (shown in 1 until total) {
        sb.appendEntry("当前搜索只显示 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 个，没显示的也一起忽略。")
    }
    sb.appendEntry("之后在下面「已忽略的更新」")
    sb.appendEntry("里能逐个或全部恢复提醒；")
    sb.appendEntry("不下载、不卸载，")
    sb.appendEntry("已装的版本不动。")
    return sb.toStringEntry()
}

internal fun ignoreAllUpdatesConfirmButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("先不更新 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun restoreIgnoredButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("全部恢复提醒（")
    sb.appendEntry(total)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun restoreIgnoredConfirmText(
    total: Int,
    shown: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个已忽略的更新，")
    sb.appendEntry("全部恢复提醒。")
    if (shown in 1 until total) {
        sb.appendEntry("当前搜索只显示 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 个，没显示的也一起恢复。")
    }
    sb.appendEntry("恢复后它们回到待更新名单，")
    sb.appendEntry("忽略名单清空；")
    sb.appendEntry("不会自动下载，")
    sb.appendEntry("想更新再逐个或全部更新。")
    sb.appendEntry("只想恢复一个，取消后用")
    sb.appendEntry("那一行下面的「恢复提醒」。")
    return sb.toStringEntry()
}

internal fun restoreIgnoredConfirmButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("恢复 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

/**
 * queue-clear-finished-confirm (v10.325.0):
 * button/confirm text for the download queue
 * clear-finished action. Built here, not in
 * click lambdas (R8 outlined lambda string
 * building into an unconditional cycle in
 * v10.313.0). total = ready + failed, the same
 * finished list the action dismisses.
 */
internal fun clearFinishedButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清除已结束（")
    sb.appendEntry(total)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun clearFinishedConfirmText(
    total: Int,
    ready: Int,
    failed: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清除 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个已结束的下载")
    sb.appendEntry("（待安装 ")
    sb.appendEntry(ready)
    sb.appendEntry(" 个、没下成 ")
    sb.appendEntry(failed)
    sb.appendEntry(" 个）。")
    if (ready > 0) {
        sb.appendEntry("待安装的清掉后，")
        sb.appendEntry("这里不再显示安装按钮，")
        sb.appendEntry("已下好的包文件不删。")
    }
    if (failed > 0) {
        sb.appendEntry("没下成的清掉后，")
        sb.appendEntry("想下要重新排队。")
    }
    sb.appendEntry("下载中、排队中和校验中的不动。")
    sb.appendEntry("只想清一个，取消后用")
    sb.appendEntry("那一行下面的「先放着」")
    sb.appendEntry("或「清除」。")
    return sb.toStringEntry()
}

internal fun clearFinishedConfirmButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清除 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

/**
 * storage-copy-usage (v10.326.0): copyable
 * storage breakdown for the storage page.
 * Built here, not in click lambdas (R8
 * outlined lambda string building into an
 * unconditional cycle in v10.313.0). The
 * seven rows are mutually exclusive and sum
 * to totalBytes, same order and formatSize
 *口径 as the page; only sizes and counts,
 * no app names, paths or personal data.
 */
internal fun storageUsageCopyText(
    usage: StorageUsage,
): String {
    val sb = StringBuilder()
    sb.appendEntry("TuxunOpen 存储占用\n")
    sb.appendEntry("共占 ")
    sb.appendEntry(formatSizeEntry(usage.totalBytes))
    sb.appendEntry("，一键清理能释放约 ")
    sb.appendEntry(formatSizeEntry(usage.cleanableBytes))
    sb.appendEntry("\n图标与截图缓存 ")
    sb.appendEntry(formatSizeEntry(usage.iconCacheBytes))
    sb.appendEntry("（")
    sb.appendEntry(usage.iconCacheCount)
    sb.appendEntry(" 个文件）\n离线安装包 ")
    sb.appendEntry(formatSizeEntry(usage.offlinePackageBytes))
    sb.appendEntry("（")
    sb.appendEntry(usage.offlinePackageCount)
    sb.appendEntry(" 个）\n没下完的半成品 ")
    sb.appendEntry(formatSizeEntry(usage.partialBytes))
    sb.appendEntry("（")
    sb.appendEntry(usage.partialCount)
    sb.appendEntry(" 个）\n其他缓存 ")
    sb.appendEntry(formatSizeEntry(usage.otherCacheBytes))
    sb.appendEntry("\n目录缓存 ")
    sb.appendEntry(formatSizeEntry(usage.catalogCacheBytes))
    sb.appendEntry("\n调试日志 ")
    sb.appendEntry(formatSizeEntry(usage.logBytes))
    sb.appendEntry("\n本地记录 ")
    sb.appendEntry(formatSizeEntry(usage.recordsBytes))
    sb.appendEntry("（下载记录 ")
    sb.appendEntry(usage.downloadRecordCount)
    sb.appendEntry(" 条）")
    return sb.toStringEntry()
}

internal fun storageUsageCopyFeedbackText(): String {
    val sb = StringBuilder()
    sb.appendEntry("占用清单已复制，")
    sb.appendEntry("粘贴到聊天或反馈里就行。")
    return sb.toStringEntry()
}

internal fun storageUsageCopyFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("复制失败，剪贴板忙，")
    sb.appendEntry("再试一次。")
    return sb.toStringEntry()
}

/**
 * backup-import-preview (v10.328.0):
 * preview text for the settings-backup
 * import dialog, built here, not in
 * composable lambdas (R8 outlined lambda
 * string building into an unconditional
 * cycle in v10.313.0). Counts are what
 * the backup file itself records, not a
 * promise of newly added items: merges
 * dedupe existing entries and favorites
 * missing from the catalog do not come
 * in, and the text says so.
 */
// backup-download-records (v10.514.0):
// the preview also counts the download
// records the backup carries, and says
// importing replaces the current records
// with them (at most 200 kept); an old
// backup without that section leaves the
// current records alone.
internal fun backupImportPreviewText(
    settingsCount: Int,
    favorites: Int,
    taggedFavorites: Int,
    groups: Int,
    searches: Int,
    notes: Int,
    catalogSubs: Int,
    singleSubs: Int,
    ignored: Int,
    downloadRecords: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("这份备份里记了：设置 ")
    sb.appendEntry(settingsCount)
    sb.appendEntry(" 项、收藏 ")
    sb.appendEntry(favorites)
    sb.appendEntry(" 个、带标签的收藏 ")
    sb.appendEntry(taggedFavorites)
    sb.appendEntry(" 个、收藏分组 ")
    sb.appendEntry(groups)
    sb.appendEntry(" 个、保存的搜索 ")
    sb.appendEntry(searches)
    sb.appendEntry(" 个、评分笔记 ")
    sb.appendEntry(notes)
    sb.appendEntry(" 条、分类/作者订阅 ")
    sb.appendEntry(catalogSubs)
    sb.appendEntry(" 个、单应用订阅 ")
    sb.appendEntry(singleSubs)
    sb.appendEntry(" 个、忽略更新 ")
    sb.appendEntry(ignored)
    sb.appendEntry(" 个、下载记录 ")
    sb.appendEntry(downloadRecords)
    sb.appendEntry(" 条。点「导入」后设置按备份恢复，")
    sb.appendEntry("收藏这些是合并进来、")
    sb.appendEntry("已有的不会重复加、")
    sb.appendEntry("现有的收藏不会被删；")
    sb.appendEntry("目录里找不到的收藏不会进来。")
    if (downloadRecords > 0) {
        sb.appendEntry("下载记录会整份换成备份里的，")
        sb.appendEntry("最多留 200 条。")
    } else {
        sb.appendEntry("这份备份没有下载记录，")
        sb.appendEntry("现有的下载记录不动。")
    }
    return sb.toStringEntry()
}

internal fun backupImportPreviewInvalidText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这段还读不出备份内容，")
    sb.appendEntry("确认粘贴的是导出的那段文本再导入。")
    return sb.toStringEntry()
}

/**
 * changes-update-installed
 * (v10.359.0): button, confirm and
 * feedback words for updating, all
 * at once, the already-installed
 * apps in this changelog's updated
 * list that really have a new
 * version. Built here, not in
 * click lambdas.
 */
internal fun changesUpdateButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("更新这次更新里已装的（")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun changesUpdateConfirmText(
    count: Int,
    sizeText: String,
    active: Int,
    rest: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("这次更新里，你已经装了、")
    sb.appendEntry("又有新版的 App 有 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，安装包合计约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。确认后把它们排进下载队列，")
    sb.appendEntry("下完在下载队列或「更新」页")
    sb.appendEntry("自己点安装，不会自动装。")
    if (active > 0) {
        sb.appendEntry("已经在下载、排队、")
        sb.appendEntry("校验或待安装的 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个不动；")
    }
    if (rest > 0) {
        sb.appendEntry("其余 ")
        sb.appendEntry(rest)
        sb.appendEntry(" 个不动（没装、已最新、")
        sb.appendEntry("外链、被你忽略更新或")
        sb.appendEntry("目录里找不到）。")
    }
    sb.appendEntry("离线模式或下载计划拦下的，")
    sb.appendEntry("会在下载队列里写明原因。")
    return sb.toStringEntry()
}

internal fun changesUpdateFeedbackText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已把这次更新里已装的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个 App 排进下载队列，")
    sb.appendEntry("去下载队列看进度，")
    sb.appendEntry("下完点安装。")
    return sb.toStringEntry()
}

/**
 * health-issue-actions
 * (v10.360.0): feedback words after
 * tapping a health issue's next-step
 * button. Code: 0 queued, 1 already
 * in the queue, 2 not queued with
 * the queue's own reason, 3 opening
 * the installer, 4 opening system
 * app settings. Built here, not in
 * click lambdas.
 */
internal fun healthActionFeedbackText(
    code: Int,
    appName: String,
    reason: String,
): String {
    val sb = StringBuilder()
    when (code) {
        0 -> {
            sb.appendEntry("已把「")
            sb.appendEntry(appName)
            sb.appendEntry("」排进下载队列，")
            sb.appendEntry("去下载队列看进度，")
            sb.appendEntry("下完点安装。")
        }
        1 -> {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」已经在下载队列里了，")
            sb.appendEntry("不用重复排，")
            sb.appendEntry("去下载队列看进度。")
        }
        2 -> {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」这次没排上：")
            sb.appendEntry(reason)
        }
        3 -> {
            sb.appendEntry("「")
            sb.appendEntry(appName)
            sb.appendEntry("」已经下好了，")
            sb.appendEntry("正在打开安装，")
            sb.appendEntry("装不装你说了算；")
            sb.appendEntry("要是先跳到系统设置，")
            sb.appendEntry("允许安装后回来再点。")
        }
        else -> {
            sb.appendEntry("正在打开「")
            sb.appendEntry(appName)
            sb.appendEntry("」的系统应用设置，")
            sb.appendEntry("去系统设置里关")
            sb.appendEntry("不需要的权限；")
            sb.appendEntry("没打开的话去系统")
            sb.appendEntry("设置里手动找，")
            sb.appendEntry("关完回来重新检查。")
        }
    }
    return sb.toStringEntry()
}

/**
 * recommend-taste-profile
 * (v10.362.0): title, signal counts
 * and top-author words for the taste
 * card on the recommend page. Counts
 * are the profile's own: favorites
 * and installed only count apps still
 * in the catalog, ratings count every
 * 1-5 star score. Built here, not in
 * click lambdas.
 */
internal fun tasteProfileTitleText(
    isColdStart: Boolean,
): String {
    val sb = StringBuilder()
    if (isColdStart) {
        sb.appendEntry("还不了解你的口味")
    } else {
        sb.appendEntry("你的口味")
    }
    return sb.toStringEntry()
}

internal fun tasteSignalText(
    favoriteCount: Int,
    ratedCount: Int,
    highRatedCount: Int,
    installedCount: Int,
): String {
    val sb = StringBuilder()
    var wrote = false
    if (favoriteCount > 0) {
        sb.appendEntry("根据你的 ")
        sb.appendEntry(favoriteCount)
        sb.appendEntry(" 个收藏")
        wrote = true
    }
    if (ratedCount > 0) {
        if (wrote) {
            sb.appendEntry("、")
        } else {
            sb.appendEntry("根据你的 ")
        }
        sb.appendEntry(ratedCount)
        sb.appendEntry(" 个评分（其中 ")
        sb.appendEntry(highRatedCount)
        sb.appendEntry(" 个 4 星以上）")
        wrote = true
    }
    if (installedCount > 0) {
        if (wrote) {
            sb.appendEntry("和 ")
        } else {
            sb.appendEntry("根据你的 ")
        }
        sb.appendEntry(installedCount)
        sb.appendEntry(" 个已装应用")
        wrote = true
    }
    if (wrote) {
        sb.appendEntry("推算，")
    } else {
        sb.appendEntry(
            "收藏和评分里的 App 现在都"
        )
        sb.appendEntry(
            "不在目录里，先按质量和活跃度"
        )
        sb.appendEntry("推荐。")
    }
    sb.appendEntry("全程在本机计算，不上传。")
    return sb.toStringEntry()
}

internal fun tasteAuthorsText(
    authors: List<Pair<String, Int>>,
): String {
    val sb = StringBuilder()
    sb.appendEntry("常看作者：")
    var shown = 0
    for (author in authors) {
        if (shown >= 3) break
        if (shown > 0) {
            sb.appendEntry("、")
        }
        sb.appendEntry(author.firstEntry())
        shown++
    }
    return sb.toStringEntry()
}

/**
 * updates-all-confirm
 * (v10.363.0): button, confirm and
 * queued words for the updates tab
 * batch buttons. Count is the target
 * set only (in-store, not ignored,
 * idle/none/failed); active, external
 * and ignored are reported, never
 * queued. Built here, not in click
 * lambdas.
 */
internal fun updatesAllButtonText(
    count: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    if (count > 0) {
        sb.appendEntry("全部更新（店内 ")
        sb.appendEntry(count)
        sb.appendEntry(" 个）")
    } else {
        sb.appendEntry("全部更新（")
        sb.appendEntry(active)
        sb.appendEntry(" 个都在路上了）")
    }
    return sb.toStringEntry()
}

// updates-unknown-size (v10.520.0):
// unknownSize counts the target-set
// apps with no recorded apk size.
// Small-only leaves them out (never
// fake small); all-update queues them
// but the size total excludes them.
// Either way the confirm names them.
internal fun updatesAllConfirmText(
    smallOnly: Boolean,
    count: Int,
    sizeText: String,
    active: Int,
    external: Int,
    ignored: Int,
    unknownSize: Int,
): String {
    val sb = StringBuilder()
    if (smallOnly) {
        sb.appendEntry("只更新 50MB 以内的 ")
    } else {
        sb.appendEntry("更新店内的 ")
    }
    sb.appendEntry(count)
    sb.appendEntry(" 个 App，安装包合计约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。确认后把它们排进")
    sb.appendEntry("下载队列，下完自己点安装，")
    sb.appendEntry("不会自动装。")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已经在排队、")
        sb.appendEntry("下载、校验或待安装，")
        sb.appendEntry("不会重复排；")
    }
    if (external > 0) {
        sb.appendEntry(external)
        sb.appendEntry(" 个是官方外链，")
        sb.appendEntry("要去官方页下，不动；")
    }
    if (ignored > 0) {
        sb.appendEntry(ignored)
        sb.appendEntry(" 个被你忽略了更新，")
        sb.appendEntry("不动；")
    }
    if (unknownSize > 0) {
        if (smallOnly) {
            sb.appendEntry("另有 ")
            sb.appendEntry(unknownSize)
            sb.appendEntry(" 个没记大小，")
            sb.appendEntry("不算小包，这次不排；")
        } else {
            sb.appendEntry("这批里 ")
            sb.appendEntry(unknownSize)
            sb.appendEntry(" 个没记大小，")
            sb.appendEntry("合计没算它们，")
            sb.appendEntry("实际会更大；")
        }
    }
    sb.appendEntry("离线模式或流量计划")
    sb.appendEntry("拦下的会在下载队列")
    sb.appendEntry("里写明原因。")
    return sb.toStringEntry()
}

// updates-unknown-size (v10.520.0):
// hint under the small-only button;
// names the unknown-size updates the
// small batch now leaves behind.
internal fun updatesSmallHintText(
    unknownSize: Int,
): String {
    return if (unknownSize > 0) {
        "另有 " + unknownSize.toString() +
            " 个没记大小，不算小包；" +
            "大包和它们先留着，" +
            "连上 Wi-Fi 再点全部更新。"
    } else {
        "大包先留着，连上 Wi-Fi 再" +
            "点全部更新。"
    }
}

// updates-unknown-size (v10.520.0):
// suffix for update totals that sum
// recorded sizes only.
internal fun updatesUnknownSizeSuffixText(
    unknownSize: Int,
): String {
    return if (unknownSize > 0) {
        "（另有 " + unknownSize.toString() +
            " 个没记大小，合计没算它们）"
    } else {
        ""
    }
}

internal fun updatesAllConfirmButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("更新 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun updatesAllQueuedText(
    count: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队更新 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，去下载队列")
    sb.appendEntry("看进度，下完点安装。")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，")
        sb.appendEntry("没重复排。")
    }
    return sb.toStringEntry()
}

/**
 * monthly-top-app-rows
 * (v10.361.0): subtitle and largest-
 * download words for the monthly
 * report's tappable app rows. Built
 * here, not in click lambdas.
 */
internal fun monthlyTopAppSubtitleText(
    sizeText: String,
    count: Int,
    inCatalog: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(sizeText)
    sb.appendEntry(" · ")
    sb.appendEntry(count)
    if (inCatalog) {
        sb.appendEntry(" 次，点开看详情")
    } else {
        sb.appendEntry(" 次（已不在目录里）")
    }
    return sb.toStringEntry()
}

/**
 * traffic-top-rest (v10.491.0): the
 * traffic / monthly top-app boards
 * and the monthly busiest-days board
 * were silently truncated (top 10 /
 * top 5 / top 5) with bare titles;
 * these words state shown vs total
 * and the remainder aggregate. Plain
 * functions, StringBuilder assembly
 * as elsewhere in this file.
 */
/**
 * home-shelf-total (v10.492.0): home
 * shelves show the top five but their
 * titles read as if five were all that
 * qualified; this states shown vs the
 * qualifying pool behind the shelf.
 * Plain function, StringBuilder
 * assembly as elsewhere in this file.
 */
internal fun homeShelfTitleText(
    name: String,
    shown: Int,
    total: Int,
    totalSuffix: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry(name)
    if (shown < total) {
        sb.appendEntry(" · 前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 个（共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
        sb.appendEntry(totalSuffix)
        sb.appendEntry("）")
    } else {
        sb.appendEntry(" · 共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun trafficTopTitleText(
    shown: Int,
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("最费流量的 App")
    if (shown < total) {
        sb.appendEntry(" · 前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 名（共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个下过）")
    } else {
        sb.appendEntry(" · 共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun monthlyTopTitleText(
    shown: Int,
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("这个月最费流量的 App")
    if (shown < total) {
        sb.appendEntry(" · 前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 名（共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个下过）")
    } else {
        sb.appendEntry(" · 共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun monthlyDaysTitleText(
    shown: Int,
    totalDays: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下得最多的日子")
    if (shown < totalDays) {
        sb.appendEntry(" · 前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 天（共 ")
        sb.appendEntry(totalDays)
        sb.appendEntry(" 天有下载）")
    } else {
        sb.appendEntry(" · 共 ")
        sb.appendEntry(totalDays)
        sb.appendEntry(" 天有下载")
    }
    return sb.toStringEntry()
}

internal fun trafficRestText(
    restCount: Int,
    sizeText: String,
    restTimes: Int,
    percent: Int,
    scope: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("其余 ")
    sb.appendEntry(restCount)
    sb.appendEntry(" 个合计 ")
    sb.appendEntry(sizeText)
    sb.appendEntry(" · ")
    sb.appendEntry(restTimes)
    sb.appendEntry(" 次，占")
    sb.appendEntry(scope)
    sb.appendEntry("约 ")
    sb.appendEntry(percent)
    sb.appendEntry("%。")
    return sb.toStringEntry()
}

internal fun monthlyDaysRestText(
    restDays: Int,
    sizeText: String,
    restTimes: Int,
    percent: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("其余 ")
    sb.appendEntry(restDays)
    sb.appendEntry(" 天合计 ")
    sb.appendEntry(sizeText)
    sb.appendEntry(" · ")
    sb.appendEntry(restTimes)
    sb.appendEntry(" 次，占本月流量约 ")
    sb.appendEntry(percent)
    sb.appendEntry("%。")
    return sb.toStringEntry()
}

internal fun trafficExportTopTitleText(
    shown: Int,
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载最多的应用（")
    if (shown < total) {
        sb.appendEntry("前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 名，共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    } else {
        sb.appendEntry("共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    }
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun monthlyLargestDownloadText(
    name: String,
    sizeText: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("最大的一次：")
    sb.appendEntry(name)
    sb.appendEntry(" ")
    sb.appendEntry(sizeText)
    sb.appendEntry("，点开看详情")
    return sb.toStringEntry()
}

/**
 * newly-favorite-page-missing
 * (v10.357.0): button, confirm and
 * feedback words for favoriting this
 * page of the newly-added log that is
 * not favorited yet, all at once.
 * Built here, not in click lambdas.
 */
internal fun newlyFavoriteButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("收藏这一页还没收藏的（")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun newlyFavoriteConfirmText(
    count: Int,
    already: Int,
    missing: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把这一页新收录里还没收藏的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个 App 一次收藏起来。")
    if (already > 0) {
        sb.appendEntry("已经收藏的 ")
        sb.appendEntry(already)
        sb.appendEntry(" 个不动；")
    }
    if (missing > 0) {
        sb.appendEntry("目录里找不到的 ")
        sb.appendEntry(missing)
        sb.appendEntry(" 个不动；")
    }
    sb.appendEntry("只进收藏，不塞进分组、")
    sb.appendEntry("不打标签，也不会开始下载，")
    sb.appendEntry("想整理去收藏页。")
    sb.appendEntry("新收录名单和顺序不变。")
    return sb.toStringEntry()
}

internal fun newlyFavoriteFeedbackText(
    added: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已收藏这一页新收录的 ")
    sb.appendEntry(added)
    sb.appendEntry(" 个 App，去「我的收藏」看。")
    return sb.toStringEntry()
}

/**
 * newly-download-page-missing (v10.327.0):
 * summary/button/confirm/feedback text for
 * downloading this page of the newly-added
 * log that is not installed yet. Built
 * here, not in click lambdas (R8 outlined
 * lambda string building into an
 * unconditional cycle in v10.313.0).
 * total = downloadable + active, mutually
 * exclusive, deduped by app id.
 */
internal fun newlyDownloadSummaryText(
    total: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("这一页 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个还没装")
    if (active > 0) {
        sb.appendEntry("（其中 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上：")
        sb.appendEntry("正在下载、排队、")
        sb.appendEntry("校验或待安装）")
    }
    return sb.toStringEntry()
}

internal fun newlyDownloadButtonText(
    downloadable: Int,
): String {
    val sb = StringBuilder()
    if (downloadable <= 0) {
        sb.appendEntry("都在下载中")
        return sb.toStringEntry()
    }
    sb.appendEntry("下载这一页还没装的（")
    sb.appendEntry(downloadable)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun newlyDownloadConfirmText(
    count: Int,
    sizeText: String,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，总大小约 ")
    sb.appendEntry(sizeText)
    sb.appendEntry("。已装的和官方外链的不动；")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，")
        sb.appendEntry("不会重复排队；")
    }
    sb.appendEntry("下载走和逐个下载同一条路，")
    sb.appendEntry("离线模式或流量计划拦下的")
    sb.appendEntry("会在下载队列里写明原因。")
    return sb.toStringEntry()
}

internal fun newlyDownloadConfirmButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun newlyDownloadQueuedText(
    count: Int,
    active: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已排队下载 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个新收录，去")
    sb.appendEntry("「我的 → 下载队列」看进度。")
    if (active > 0) {
        sb.appendEntry("另有 ")
        sb.appendEntry(active)
        sb.appendEntry(" 个已在路上，没重复排。")
    }
    return sb.toStringEntry()
}

/**
 * offline-install-missing (v10.354.0):
 * button / confirm / feedback text for
 * installing complete, in-catalog, not
 * yet installed offline packages one by
 * one through the system installer.
 * Built here, not in button, dialog or
 * click lambdas. Feedback counts only
 * apps verified installed on return;
 * remaining counts the stopped queue.
 */
internal fun offlineInstallButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("逐个安装还没装的（")
    sb.appendEntry(count)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun offlineInstallConfirmText(
    count: Int,
    skipInstalled: Int,
    skipPartial: Int,
    skipOrphan: Int,
    skipActive: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会按名单顺序逐个安装 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个还没装的完整安装包，")
    sb.appendEntry("系统会逐个弹安装确认，")
    sb.appendEntry("装好一个自动弹下一个。")
    sb.appendEntry("在系统安装器里取消或")
    sb.appendEntry("没装成，就会停在这里，")
    sb.appendEntry("剩下的不动，之后想装")
    sb.appendEntry("再点一次就行。")
    if (skipInstalled > 0) {
        sb.appendEntry("已经装好的 ")
        sb.appendEntry(skipInstalled)
        sb.appendEntry(" 个不重复装；")
    }
    if (skipPartial > 0) {
        sb.appendEntry("没下完的 ")
        sb.appendEntry(skipPartial)
        sb.appendEntry(" 个不能装；")
    }
    if (skipOrphan > 0) {
        sb.appendEntry("目录里找不到的 ")
        sb.appendEntry(skipOrphan)
        sb.appendEntry(" 个判不了装没装，")
        sb.appendEntry("不进整批，逐行点")
        sb.appendEntry("「安装这个包」照旧；")
    }
    if (skipActive > 0) {
        sb.appendEntry("正在下载的 ")
        sb.appendEntry(skipActive)
        sb.appendEntry(" 个等下完再说；")
    }
    sb.appendEntry("搜索和排序不影响这一批，")
    sb.appendEntry("名单里全部还没装的都算。")
    return sb.toStringEntry()
}

internal fun offlineInstallFeedbackText(
    done: Int,
    remaining: Int,
): String {
    val sb = StringBuilder()
    if (remaining <= 0) {
        sb.appendEntry("逐个安装完了，")
        sb.appendEntry("这次装好了 ")
        sb.appendEntry(done)
        sb.appendEntry(" 个。")
    } else {
        sb.appendEntry("逐个安装停在这里：")
        sb.appendEntry("这次装好了 ")
        sb.appendEntry(done)
        sb.appendEntry(" 个，还有 ")
        sb.appendEntry(remaining)
        sb.appendEntry(" 个没装，留在名单里，")
        sb.appendEntry("想继续再点一次。")
    }
    return sb.toStringEntry()
}

/**
 * Widget preview row (v10.370.0): same words
 * the preview card used to join into one
 * block, one row at a time so each row can
 * tap through to its detail page.
 */
internal fun widgetPreviewLineText(
    isUpdate: Boolean,
    name: String,
    subLabel: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry(if (isUpdate) "↑ " else "★ ")
    sb.appendEntry(name)
    sb.appendEntry("  ")
    sb.appendEntry(subLabel)
    return sb.toStringEntry()
}

internal fun widgetPreviewHintText(
    tappableCount: Int,
): String {
    val sb = StringBuilder()
    if (tappableCount > 0) {
        sb.appendEntry("点一行看详情")
    }
    return sb.toStringEntry()
}

/**
 * Starred shelf collect-all (v10.371.0):
 * button, confirm and feedback words for
 * collecting every starred-but-not-yet-
 * favorited app into favorites at once.
 * Counts come from the same shelf split
 * the button shows, so they cannot drift.
 */
internal fun starredFavoriteButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个收进我的收藏")
    return sb.toStringEntry()
}

internal fun starredFavoriteConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("把星标的收进收藏？")
    return sb.toStringEntry()
}

internal fun starredFavoriteConfirmText(
    newCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把星标里还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个 App 收进「我的收藏」。")
    if (alreadyCount > 0) {
        sb.appendEntry("已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个不动，")
    }
    sb.appendEntry("只加不删，分组和标签都不动。")
    sb.appendEntry("还没收录进目录的星标不在这次里面。")
    return sb.toStringEntry()
}

internal fun starredFavoriteConfirmButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("收藏这 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun starredFavoriteFeedbackText(
    addedCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已收藏星标的 ")
    sb.appendEntry(addedCount)
    sb.appendEntry(" 个 App，去「我的收藏」就能看到。")
    if (alreadyCount > 0) {
        sb.appendEntry("之前已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个没动。")
    }
    return sb.toStringEntry()
}

/**
 * Recommend hide (v10.372.0): button,
 * feedback and hidden-count words for
 * hiding one recommended app for good,
 * plus the in-catalog hidden count the
 * page shows (stored ids the catalog no
 * longer carries are counted apart,
 * never mixed into the shown number).
 */
internal fun recommendHideButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("不感兴趣，不再推荐这个")
    return sb.toStringEntry()
}

internal fun recommendHiddenFeedbackText(
    appName: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已隐藏「")
    sb.appendEntry(appName)
    sb.appendEntry("」，以后首页和推荐页都不再推它。")
    return sb.toStringEntry()
}

internal fun recommendHiddenCountText(
    inCatalogCount: Int,
    totalCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("你已隐藏 ")
    sb.appendEntry(inCatalogCount)
    sb.appendEntry(" 个推荐")
    if (totalCount > inCatalogCount) {
        sb.appendEntry("（另有 ")
        sb.appendEntry(totalCount - inCatalogCount)
        sb.appendEntry(" 个已不在目录里）")
    }
    sb.appendEntry("。")
    return sb.toStringEntry()
}

internal fun recommendHiddenInCatalogCount(
    apps: List<CatalogApp>,
    hiddenIds: Set<String>,
): Int {
    if (hiddenIds.isEmptyEntry()) return 0
    var count = 0
    for (app in apps) {
        if (app.id in hiddenIds) count++
    }
    return count
}

/**
 * Recommend hidden list (v10.489.0):
 * toggle, per-row restore and feedback
 * words for seeing the hidden picks
 * one by one and restoring just one,
 * instead of restore-all-or-nothing.
 * Remaining counts come from the same
 * hidden total the count row shows.
 */
internal fun recommendHiddenToggleText(
    expanded: Boolean,
): String {
    val sb = StringBuilder()
    if (expanded) {
        sb.appendEntry("收起")
    } else {
        sb.appendEntry("逐个看")
    }
    return sb.toStringEntry()
}

internal fun recommendHiddenRestoreButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("恢复这个")
    return sb.toStringEntry()
}

internal fun recommendHiddenRestoredText(
    appName: String,
    remainingCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已恢复「")
    sb.appendEntry(appName)
    sb.appendEntry("」，以后可能再推给你")
    sb.appendEntry("（不保证马上出现）。")
    if (remainingCount > 0) {
        sb.appendEntry("还藏着 ")
        sb.appendEntry(remainingCount)
        sb.appendEntry(" 个。")
    } else {
        sb.appendEntry("藏起来的都恢复完了。")
    }
    return sb.toStringEntry()
}

internal fun recommendHiddenGoneRestoredText(
    appId: String,
    remainingCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已清掉「")
    sb.appendEntry(appId)
    sb.appendEntry("」这条隐藏记录")
    sb.appendEntry("（它已不在目录里）。")
    if (remainingCount > 0) {
        sb.appendEntry("还藏着 ")
        sb.appendEntry(remainingCount)
        sb.appendEntry(" 个。")
    } else {
        sb.appendEntry("藏起来的都恢复完了。")
    }
    return sb.toStringEntry()
}

internal fun recommendHiddenGoneRowText(): String {
    val sb = StringBuilder()
    sb.appendEntry("已不在目录里，恢复只是")
    sb.appendEntry("把这条隐藏记录清掉")
    return sb.toStringEntry()
}

/**
 * Installed collect-all (v10.373.0):
 * button, confirm and feedback words for
 * collecting every installed-but-not-yet-
 * favorited app into favorites at once.
 * Counts come from the same installed
 * split the button shows, so they cannot
 * drift.
 */
internal fun installedFavoriteButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个已装收进我的收藏")
    return sb.toStringEntry()
}

internal fun installedFavoriteConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("把已装的收进收藏？")
    return sb.toStringEntry()
}

internal fun installedFavoriteConfirmText(
    newCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把已装但还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个 App 收进「我的收藏」，")
    sb.appendEntry("收完去收藏里导出就是一份已装清单。")
    if (alreadyCount > 0) {
        sb.appendEntry("已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个不动，")
    }
    sb.appendEntry("只加不删，分组和标签都不动，")
    sb.appendEntry("也不会卸载任何 App。")
    sb.appendEntry("搜索和只看有新版不影响这次收藏，")
    sb.appendEntry("数的是全部已装。")
    return sb.toStringEntry()
}

internal fun installedFavoriteConfirmButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("收藏这 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun installedFavoriteFeedbackText(
    addedCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已收藏已装的 ")
    sb.appendEntry(addedCount)
    sb.appendEntry(" 个 App，去「我的收藏」导出就能带走。")
    if (alreadyCount > 0) {
        sb.appendEntry("之前已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个没动。")
    }
    return sb.toStringEntry()
}

// hits-favorite-all (v10.375.0)
internal fun hitsFavoriteButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个命中收进我的收藏")
    return sb.toStringEntry()
}

internal fun hitsFavoriteConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("把命中的收进收藏？")
    return sb.toStringEntry()
}

internal fun hitsFavoriteConfirmText(
    newCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把最近命中但还没收藏的 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个新应用收进「我的收藏」，")
    sb.appendEntry("收完去收藏里慢慢看。")
    if (alreadyCount > 0) {
        sb.appendEntry("已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个不动，")
    }
    sb.appendEntry("只加不删，分组和标签都不动，")
    sb.appendEntry("订阅和提醒也不受影响，")
    sb.appendEntry("不会下载或排队。")
    sb.appendEntry("收起只露前十个也不影响，")
    sb.appendEntry("数的是全部最近命中。")
    return sb.toStringEntry()
}

internal fun hitsFavoriteConfirmButtonText(
    newCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("收藏这 ")
    sb.appendEntry(newCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun hitsFavoriteFeedbackText(
    addedCount: Int,
    alreadyCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已收藏命中的 ")
    sb.appendEntry(addedCount)
    sb.appendEntry(" 个新应用，去「我的收藏」慢慢看。")
    if (alreadyCount > 0) {
        sb.appendEntry("之前已经收藏的 ")
        sb.appendEntry(alreadyCount)
        sb.appendEntry(" 个没动。")
    }
    return sb.toStringEntry()
}

// favorites-stale-cleanup (v10.376.0)
internal fun staleFavoriteTitleText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(staleCount)
    sb.appendEntry(" 个收藏不在当前目录里")
    return sb.toStringEntry()
}

internal fun staleFavoriteHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这些是以前收藏、现在目录里")
    sb.appendEntry("找不到的，所以收藏个数比")
    sb.appendEntry("下面的名单多。目录刷新后")
    sb.appendEntry("可能回来，不清也不影响使用；")
    sb.appendEntry("清掉只是移出收藏，")
    sb.appendEntry("不会卸载任何 App。")
    return sb.toStringEntry()
}

internal fun staleFavoriteListText(
    staleIds: List<String>,
): String {
    val sb = StringBuilder()
    var shown = 0
    for (id in staleIds) {
        if (shown >= 10) break
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry(id)
        shown++
    }
    if (staleIds.sizeEntry() > shown) {
        sb.appendEntry(" 等 ")
        sb.appendEntry(staleIds.sizeEntry())
        sb.appendEntry(" 个，只列前十个")
    }
    return sb.toStringEntry()
}

internal fun staleFavoriteButtonText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉这 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 个不在目录的收藏")
    return sb.toStringEntry()
}

internal fun staleFavoriteConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉不在目录的收藏？")
    return sb.toStringEntry()
}

internal fun staleFavoriteConfirmText(
    staleCount: Int,
    keptCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把不在当前目录里的 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 个收藏移出「我的收藏」，")
    sb.appendEntry("收藏个数就和名单对上了。")
    sb.appendEntry("在目录里的 ")
    sb.appendEntry(keptCount)
    sb.appendEntry(" 个收藏一个不动，")
    sb.appendEntry("标签和分组里的记录也留着，")
    sb.appendEntry("以后目录里回来、重新收藏还在。")
    sb.appendEntry("不会卸载任何 App。")
    return sb.toStringEntry()
}

internal fun staleFavoriteConfirmButtonText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉这 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun staleFavoriteFeedbackText(
    removedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已清掉 ")
    sb.appendEntry(removedCount)
    sb.appendEntry(" 个不在目录的收藏，")
    sb.appendEntry("收藏个数和名单对上了。")
    return sb.toStringEntry()
}

// ratings-stale-cleanup (v10.377.0)
internal fun staleRatingTitleText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(staleCount)
    sb.appendEntry(" 条评分不在当前目录里")
    return sb.toStringEntry()
}

internal fun staleRatingHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这些是以前评过、现在目录里")
    sb.appendEntry("找不到的，混在下面的名单里")
    sb.appendEntry("只能逐行删。目录刷新后")
    sb.appendEntry("可能回来，不清也不影响使用；")
    sb.appendEntry("清掉会把评分和笔记一起删，")
    sb.appendEntry("删了找不回来。")
    return sb.toStringEntry()
}

internal fun staleRatingListText(
    staleIds: List<String>,
): String {
    val sb = StringBuilder()
    var shown = 0
    for (id in staleIds) {
        if (shown >= 10) break
        if (shown > 0) sb.appendEntry("、")
        sb.appendEntry(id)
        shown++
    }
    if (staleIds.sizeEntry() > shown) {
        sb.appendEntry(" 等 ")
        sb.appendEntry(staleIds.sizeEntry())
        sb.appendEntry(" 个，只列前十个")
    }
    return sb.toStringEntry()
}

internal fun staleRatingButtonText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉这 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 条不在目录的评分")
    return sb.toStringEntry()
}

internal fun staleRatingConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉不在目录的评分？")
    return sb.toStringEntry()
}

internal fun staleRatingConfirmText(
    staleCount: Int,
    keptCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把不在当前目录里的 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 条评分和笔记一起删掉，")
    sb.appendEntry("删了找不回来。")
    sb.appendEntry("在目录里的 ")
    sb.appendEntry(keptCount)
    sb.appendEntry(" 条评分和笔记一条不动，")
    sb.appendEntry("收藏、标签和分组也不受影响。")
    sb.appendEntry("不会卸载任何 App。")
    return sb.toStringEntry()
}

internal fun staleRatingConfirmButtonText(
    staleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清掉这 ")
    sb.appendEntry(staleCount)
    sb.appendEntry(" 条")
    return sb.toStringEntry()
}

internal fun staleRatingFeedbackText(
    removedCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已清掉 ")
    sb.appendEntry(removedCount)
    sb.appendEntry(" 条不在目录的评分，")
    sb.appendEntry("名单里只剩目录里找得到的。")
    return sb.toStringEntry()
}

// non-catalog-installed (v10.378.0)
internal fun nonCatalogInstalledTitleText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("目录里没有的已装 App（")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这些是手机上装了、目录里")
    sb.appendEntry("找不到的，只列能在桌面打开的、")
    sb.appendEntry("非系统自带的。店里管不了")
    sb.appendEntry("它们的更新，点一行打开它，")
    sb.appendEntry("行尾三个按钮一个复制包名、")
    sb.appendEntry("一个进应用设置清缓存改权限、")
    sb.appendEntry("一个卸载。")
    sb.appendEntry("搜索和排序不影响这张卡。")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledRowText(
    packageName: String,
    versionName: String?,
    apkBytes: Long,
): String {
    val sb = StringBuilder()
    sb.appendEntry(packageName)
    sb.appendEntry(" · 版本 ")
    if (versionName.isNullOrBlankEntry()) {
        sb.appendEntry("没写明")
    } else {
        sb.appendEntry(versionName)
    }
    // non-catalog-installed-size
    // (v10.482.0): base APK only, so
    // the label says 安装包, never
    // total storage; unreadable says
    // so instead of showing 0.
    if (apkBytes > 0) {
        sb.appendEntry(" · 安装包 ")
        sb.appendEntry(formatSizeEntry(apkBytes))
    } else {
        sb.appendEntry(" · 安装包大小没读到")
    }
    return sb.toStringEntry()
}

// non-catalog-installed-size
// (v10.482.0): card-head total over
// the whole card, not just the
// fifteen shown; unknown sizes are
// counted out loud, never as 0.
internal fun nonCatalogInstalledTotalText(
    totalBytes: Long,
    knownCount: Int,
    unknownCount: Int,
): String {
    val sb = StringBuilder()
    if (knownCount <= 0) {
        sb.appendEntry("安装包大小都没读到，")
        sb.appendEntry("合计算不出来。")
        return sb.toStringEntry()
    }
    sb.appendEntry("全部安装包合计约 ")
    sb.appendEntry(formatSizeEntry(totalBytes))
    if (unknownCount > 0) {
        sb.appendEntry("（只算读得到的 ")
        sb.appendEntry(knownCount)
        sb.appendEntry(" 个，")
        sb.appendEntry(unknownCount)
        sb.appendEntry(" 个没读到大小；")
        sb.appendEntry("不含拆分包和应用数据）。")
    } else {
        sb.appendEntry("（不含拆分包和应用数据）。")
    }
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledMoreText(
    shown: Int,
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("只列前 ")
    sb.appendEntry(shown)
    sb.appendEntry(" 个，共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个。")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledExpandText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("看全部 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledCollapseText(): String {
    val sb = StringBuilder()
    sb.appendEntry("收起，只看前十五个")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledCopiedText(
    label: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已复制「")
    sb.appendEntry(label)
    sb.appendEntry("」的包名。")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledCopyFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("复制失败，剪贴板忙，")
    sb.appendEntry("再点一次试试。")
    return sb.toStringEntry()
}

internal fun nonCatalogInstalledOpenFailedText(
    label: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("没打开成「")
    sb.appendEntry(label)
    sb.appendEntry("」，它可能已被卸载或停用。")
    return sb.toStringEntry()
}

// favorite-tag-delete (v10.379.0)
internal fun tagDeleteManageHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("改名或删除都一次作用到")
    sb.appendEntry("全部带这个标签的收藏，")
    sb.appendEntry("不用逐个 App 改。")
    sb.appendEntry("删标签只摘标签，")
    sb.appendEntry("收藏本身不动。")
    return sb.toStringEntry()
}

internal fun tagDeleteConfirmTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("删掉这个标签？")
    return sb.toStringEntry()
}

internal fun tagDeleteConfirmText(
    tag: String,
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把标签「")
    sb.appendEntry(tag)
    sb.appendEntry("」从 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个收藏上摘掉，")
    sb.appendEntry("删了找不回来，")
    sb.appendEntry("想恢复只能重新打。")
    sb.appendEntry("收藏本身、分组和其它标签")
    sb.appendEntry("都不动，也不会卸载任何 App。")
    return sb.toStringEntry()
}

internal fun tagDeleteConfirmButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("删掉这个标签")
    return sb.toStringEntry()
}

internal fun tagDeleteFeedbackText(
    tag: String,
    removedCount: Int,
    filterCleared: Boolean,
): String {
    val sb = StringBuilder()
    if (removedCount <= 0) {
        sb.appendEntry("这个标签已经不在了，")
        sb.appendEntry("什么都没删。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已删掉标签「")
    sb.appendEntry(tag)
    sb.appendEntry("」，")
    sb.appendEntry(removedCount)
    sb.appendEntry(" 个收藏摘掉了它，")
    sb.appendEntry("收藏本身都在。")
    if (filterCleared) {
        sb.appendEntry("刚才正按这个标签筛，")
        sb.appendEntry("已回到全部收藏。")
    }
    return sb.toStringEntry()
}

// detail-installed-times (v10.380.0)
internal fun detailInstalledTimesText(
    firstInstallMillis: Long,
    lastUpdateMillis: Long,
): String? {
    val first = firstInstallMillis > 0L
    val last = lastUpdateMillis > 0L
    if (!first && !last) {
        return null
    }
    val sb = StringBuilder()
    if (first) {
        sb.appendEntry("首次安装 ")
        sb.appendEntry(
            formatDateTimeEntry(firstInstallMillis)
        )
    }
    if (last &&
        lastUpdateMillis != firstInstallMillis
    ) {
        if (first) {
            sb.appendEntry("，最近更新 ")
        } else {
            sb.appendEntry("最近更新 ")
        }
        sb.appendEntry(
            formatDateTimeEntry(lastUpdateMillis)
        )
    }
    return sb.toStringEntry()
}

internal fun detailInstalledTimesHelpText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这是这台手机的系统记的：")
    sb.appendEntry("这个 App 第一次装上这台手机、")
    sb.appendEntry("和最近一次更新的时间。")
    sb.appendEntry("卸载后重新装，会从重装那次")
    sb.appendEntry("重新算起；换过手机，旧手机")
    sb.appendEntry("上的时间也不会带过来。")
    sb.appendEntry("没装、或者系统没记下时间，")
    sb.appendEntry("这一行就不出现。")
    return sb.toStringEntry()
}

// favorites-ungrouped-move-all (v10.381.0)
internal fun ungroupedMoveSummaryText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("未分组的收藏共 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个，可以一次全放进")
    sb.appendEntry("一个组，不用逐个点移动分组。")
    return sb.toStringEntry()
}

internal fun ungroupedMoveButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("一次放进一个组")
    return sb.toStringEntry()
}

internal fun ungroupedMoveTitleText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把未分组的 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个放进哪个组？")
    return sb.toStringEntry()
}

internal fun ungroupedMoveHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("只移未分组的这些：")
    sb.appendEntry("已在别的组里的、标签和")
    sb.appendEntry("收藏本身都不动。")
    sb.appendEntry("一个组最多装 10000 个，")
    sb.appendEntry("装不下的会留在未分组，")
    sb.appendEntry("移完回音会写清。")
    return sb.toStringEntry()
}

internal fun ungroupedMoveGroupRowText(
    name: String,
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(name)
    sb.appendEntry("」组（现在 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun ungroupedMoveNoGroupText(): String {
    val sb = StringBuilder()
    sb.appendEntry("还没有分组。先建一个组，")
    sb.appendEntry("再回来把未分组的一次放进去。")
    return sb.toStringEntry()
}

internal fun ungroupedMoveFeedbackText(
    moved: Int,
    total: Int,
    groupName: String,
): String {
    val sb = StringBuilder()
    if (moved <= 0) {
        sb.appendEntry("「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组已经装满了，")
        sb.appendEntry("未分组的 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个一个都没进去，")
        sb.appendEntry("还留在未分组。")
        return sb.toStringEntry()
    }
    if (moved >= total) {
        sb.appendEntry("已把未分组的 ")
        sb.appendEntry(moved)
        sb.appendEntry(" 个全放进「")
        sb.appendEntry(groupName)
        sb.appendEntry("」组。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已放进「")
    sb.appendEntry(groupName)
    sb.appendEntry("」组 ")
    sb.appendEntry(moved)
    sb.appendEntry(" 个，组装满了，还剩 ")
    sb.appendEntry(total - moved)
    sb.appendEntry(" 个留在未分组。")
    return sb.toStringEntry()
}

// detail-category-chip (v10.382.0)
internal fun detailCategoryChipText(
    category: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("分类：")
    sb.appendEntry(category)
    sb.appendEntry(" ›")
    return sb.toStringEntry()
}

// list-sort-smallest (v10.519.0):
// sort key for the 包最小 list
// order. A recorded size sorts by
// itself; no size recorded
// (official-external apps and the
// unrecorded in-store few) sorts
// last, never as a fake zero.
internal fun appSizeSortKey(
    apkSize: Long,
): Long {
    return if (apkSize > 0L) {
        apkSize
    } else {
        Long.MAX_VALUE
    }
}

// detail-license-chip (v10.518.0)
internal fun detailLicenseChipText(
    license: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("许可证：")
    sb.appendEntry(license)
    sb.appendEntry(" ›")
    return sb.toStringEntry()
}

// detail-copy-digest-cert (v10.383.0)
internal fun detailCopyDigestText(): String {
    val sb = StringBuilder()
    sb.appendEntry("复制校验值")
    return sb.toStringEntry()
}
internal fun detailCopyCertText(): String {
    val sb = StringBuilder()
    sb.appendEntry("复制签名指纹")
    return sb.toStringEntry()
}
internal fun detailDigestCopiedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("校验值已复制")
    return sb.toStringEntry()
}
internal fun detailCertCopiedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("签名指纹已复制")
    return sb.toStringEntry()
}

// batch-unsubscribe (v10.384.0)
internal fun batchUnsubscribeButtonText(
    selectedCount: Int,
    onCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("批量关更新提醒（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (onCount <= 0) {
        sb.appendEntry("都没开提醒）")
    } else {
        sb.appendEntry(onCount)
        sb.appendEntry(" 个开着）")
    }
    return sb.toStringEntry()
}
internal fun batchUnsubscribeConfirmTitleText(
    onCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("关掉这 ")
    sb.appendEntry(onCount)
    sb.appendEntry(" 个的更新提醒？")
    return sb.toStringEntry()
}
internal fun batchUnsubscribeConfirmText(
    selectedCount: Int,
    onCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("勾选共 ")
    sb.appendEntry(selectedCount)
    sb.appendEntry(" 个，其中开着更新提醒的 ")
    sb.appendEntry(onCount)
    sb.appendEntry(" 个将一次全关")
    if (selectedCount - onCount > 0) {
        sb.appendEntry("；没开的 ")
        sb.appendEntry(selectedCount - onCount)
        sb.appendEntry(" 个不动")
    }
    sb.appendEntry("。关掉后不再单独提醒；")
    sb.appendEntry("全局更新提醒开着时，")
    sb.appendEntry("仍可能按全局提醒，")
    sb.appendEntry("想彻底先不更新，")
    sb.appendEntry("用旁边的「先不更新」。")
    sb.appendEntry("收藏、标签、分组和勾选都不动。")
    return sb.toStringEntry()
}
internal fun batchUnsubscribeConfirmButtonText(
    onCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("关掉这 ")
    sb.appendEntry(onCount)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}
internal fun batchUnsubscribeFeedbackText(
    removed: Int,
    notOn: Int,
): String {
    val sb = StringBuilder()
    if (removed <= 0) {
        sb.appendEntry("勾选的都没开着更新提醒，")
        sb.appendEntry("没有可关的。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已关掉 ")
    sb.appendEntry(removed)
    sb.appendEntry(" 个 App 的更新提醒，")
    sb.appendEntry("不再单独提醒")
    if (notOn > 0) {
        sb.appendEntry("；原来就没开的 ")
        sb.appendEntry(notOn)
        sb.appendEntry(" 个没动")
    }
    sb.appendEntry("。勾选还留着。")
    return sb.toStringEntry()
}

// home-section-edge (v10.385.0)
internal fun homeSectionEdgeTopText(): String {
    val sb = StringBuilder()
    sb.appendEntry("置顶")
    return sb.toStringEntry()
}
internal fun homeSectionEdgeBottomText(): String {
    val sb = StringBuilder()
    sb.appendEntry("置底")
    return sb.toStringEntry()
}
internal fun homeSectionEdgeFeedbackText(
    label: String,
    toTop: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(label)
    if (toTop) {
        sb.appendEntry("」已置顶，")
    } else {
        sb.appendEntry("」已置底，")
    }
    sb.appendEntry("回首页就是这个顺序。")
    sb.appendEntry("其它区块的相对顺序")
    sb.appendEntry("和显示、隐藏都没动。")
    return sb.toStringEntry()
}

// records-200 (v10.501.0): the store
// kept only the newest 50 records and
// the 51st silently evicted the
// oldest, while the records page
// header and the My-page row both
// claimed "downloaded N times in
// total". Cap is 200 now (matches
// DownloadRecords) and both lines
// say "keeping the newest N" plus
// the cap, from the same counts.
internal fun recordsHeaderText(
    total: Int,
    ok: Int,
): String {
    return "记着最近 " + total.toString() +
        " 条：成功 " + ok.toString() +
        " 条，没下成 " +
        (total - ok).toString() +
        " 条（最多记 200 条，满了最旧的" +
        "会被挤掉）"
}

internal fun recordsMenuSubtitleText(
    count: Int,
): String {
    return "记着最近 " + count.toString() +
        " 条下载记录，点开看成没成"
}

// records-clear-all-confirm (v10.386.0)
internal fun recordsClearAllButtonText(total: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("清空全部记录（"); sb.appendEntry(total); sb.appendEntry("）")
    return sb.toStringEntry()
}
internal fun recordsClearAllTitleText(): String {
    val sb = StringBuilder(); sb.appendEntry("清空全部下载记录？")
    return sb.toStringEntry()
}
internal fun recordsClearAllConfirmText(total: Int, ok: Int, failed: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("会清掉全部 "); sb.appendEntry(total)
    sb.appendEntry(" 条记录：成功 "); sb.appendEntry(ok)
    sb.appendEntry(" 条、没下成 "); sb.appendEntry(failed); sb.appendEntry(" 条。")
    sb.appendEntry("不管现在筛着看哪一类，"); sb.appendEntry("清的都是全部。")
    sb.appendEntry("清掉的记录不能恢复，"); sb.appendEntry("App 本身和离线安装包")
    sb.appendEntry("都不受影响。")
    return sb.toStringEntry()
}
internal fun recordsClearAllConfirmButtonText(): String {
    val sb = StringBuilder(); sb.appendEntry("全部清掉")
    return sb.toStringEntry()
}
internal fun recordsClearAllFeedbackText(total: Int, ok: Int, failed: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("已清空全部 "); sb.appendEntry(total)
    sb.appendEntry(" 条下载记录（成功 "); sb.appendEntry(ok)
    sb.appendEntry(" 条、没下成 "); sb.appendEntry(failed); sb.appendEntry(" 条）。")
    sb.appendEntry("App 本身和离线安装包"); sb.appendEntry("都没动。")
    return sb.toStringEntry()
}

// monthly-compare-prev (v10.387.0)
internal fun monthlyComparePrevText(
    prevLabel: String,
    curBytes: Long,
    prevBytes: Long,
    curCount: Int,
    prevCount: Int,
    isCurrentMonth: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("和上月（")
    sb.appendEntry(prevLabel)
    if (prevCount <= 0) {
        sb.appendEntry("）比：上月没有下载记录，没法比。")
        return sb.toStringEntry()
    }
    sb.appendEntry("）比：流量")
    val byteDiff = curBytes - prevBytes
    if (byteDiff > 0L) {
        sb.appendEntry("多 ")
        sb.appendEntry(formatTrafficSize(byteDiff))
    } else if (byteDiff < 0L) {
        sb.appendEntry("少 ")
        sb.appendEntry(formatTrafficSize(-byteDiff))
    } else {
        sb.appendEntry("和上月一样多")
    }
    sb.appendEntry("，下载次数")
    val countDiff = curCount - prevCount
    if (countDiff > 0) {
        sb.appendEntry("多 ")
        sb.appendEntry(countDiff)
        sb.appendEntry(" 次")
    } else if (countDiff < 0) {
        sb.appendEntry("少 ")
        sb.appendEntry(-countDiff)
        sb.appendEntry(" 次")
    } else {
        sb.appendEntry("一样多")
    }
    sb.appendEntry("。")
    if (isCurrentMonth) {
        sb.appendEntry("本月还没过完，和上月整月比只能参考。")
    }
    return sb.toStringEntry()
}

// log-clear-confirm (v10.388.0)
internal fun logClearSubtitleText(bytes: Long): String {
    val sb = StringBuilder()
    if (bytes <= 0L) {
        sb.appendEntry("现在没有已保存的日志")
    } else {
        sb.appendEntry("已保存日志共 ")
        sb.appendEntry(formatSize(bytes))
        sb.appendEntry("，点了先确认再清")
    }
    return sb.toStringEntry()
}
internal fun logClearConfirmText(bytes: Long): String {
    val sb = StringBuilder()
    sb.appendEntry("会清掉已保存的日志（共 ")
    sb.appendEntry(formatSize(bytes))
    sb.appendEntry("），清掉不能恢复。")
    sb.appendEntry("上次崩溃记录不在这次清的范围，不会动；")
    sb.appendEntry("想留一份的话，先点上面的「导出日志」。")
    return sb.toStringEntry()
}
internal fun logClearDoneText(bytes: Long): String {
    val sb = StringBuilder()
    sb.appendEntry("已清空日志，清了 ")
    sb.appendEntry(formatSize(bytes))
    sb.appendEntry("。上次崩溃记录没动。")
    return sb.toStringEntry()
}
internal fun logClearEmptyText(): String {
    val sb = StringBuilder()
    sb.appendEntry("现在没有已保存的日志，没什么可清。")
    return sb.toStringEntry()
}

// perf-preset-balanced (v10.389.0): code by
// what each preset actually writes; policies
// are mutually exclusive, custom = 0.
internal fun perfPresetCode(
    policy: ImagePreloadPolicy,
    count: Int,
    screenshots: Boolean,
): Int {
    if (policy == ImagePreloadPolicy.ALWAYS &&
        count == 120
    ) {
        return 1
    }
    if (policy == ImagePreloadPolicy.WIFI_ONLY &&
        count == 60 && !screenshots
    ) {
        return 2
    }
    if (policy == ImagePreloadPolicy.OFF &&
        !screenshots
    ) {
        return 3
    }
    return 0
}
internal fun perfPresetCurrentText(code: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("现在是：")
    if (code == 1) {
        sb.appendEntry("流畅优先")
    } else if (code == 2) {
        sb.appendEntry("均衡")
    } else if (code == 3) {
        sb.appendEntry("省流量")
    } else {
        sb.appendEntry("自定义（下面的设置和整档对不上）")
    }
    sb.appendEntry("。")
    return sb.toStringEntry()
}
internal fun perfPresetButtonText(
    code: Int,
    which: Int,
): String {
    val sb = StringBuilder()
    if (which == 1) {
        sb.appendEntry("流畅优先")
    } else if (which == 2) {
        sb.appendEntry("均衡")
    } else {
        sb.appendEntry("省流量")
    }
    if (code == which) {
        sb.appendEntry("（当前）")
    }
    return sb.toStringEntry()
}
internal fun perfPresetBalancedFeedbackText(): String {
    val sb = StringBuilder()
    sb.appendEntry("已切到均衡：仅 Wi-Fi 预加载，")
    sb.appendEntry("每次最多 60 张，不预加载截图。")
    return sb.toStringEntry()
}

// retry-wait-preview (v10.390.0)
internal fun retryWaitSeconds(
    baseSeconds: Int,
    index: Int,
): Int {
    return (downloadRetryBackoffMillis(
        baseSeconds, index
    ) / 1000L).toIntEntry()
}
internal fun retryWaitPreviewTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("重试等待预览")
    return sb.toStringEntry()
}
internal fun retryWaitRowLabelText(index: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("第 ")
    sb.appendEntry(index)
    sb.appendEntry(" 次重试前")
    return sb.toStringEntry()
}
internal fun retryWaitRowValueText(seconds: Int): String {
    val sb = StringBuilder()
    sb.appendEntry("等 ")
    sb.appendEntry(seconds)
    sb.appendEntry(" 秒")
    return sb.toStringEntry()
}
internal fun retryWaitTotalText(
    count: Int,
    baseSeconds: Int,
): String {
    var total = 0
    val clamped = count.coerceInEntry(0, 5)
    var index = 1
    while (index <= clamped) {
        total += retryWaitSeconds(baseSeconds, index)
        index++
    }
    val sb = StringBuilder()
    sb.appendEntry("全部失败时，光等待合计最多 ")
    sb.appendEntry(total)
    sb.appendEntry(" 秒")
    if (total >= 60) {
        sb.appendEntry("（约 ")
        sb.appendEntry(total / 60)
        sb.appendEntry(" 分 ")
        sb.appendEntry(total % 60)
        sb.appendEntry(" 秒）")
    }
    sb.appendEntry("，不含下载本身花的时间；")
    sb.appendEntry("中间成功一次就停，")
    sb.appendEntry("后面的等待不会走完。")
    sb.appendEntry("只有网络这类临时失败才自动重试，")
    sb.appendEntry("已下载的部分保留接着下。")
    return sb.toStringEntry()
}
internal fun retryWaitOffText(): String {
    val sb = StringBuilder()
    sb.appendEntry("现在选的是不自动重试：")
    sb.appendEntry("下载失败不会自动等，")
    sb.appendEntry("已下载的部分保留，")
    sb.appendEntry("等你手动点重试接着下。")
    return sb.toStringEntry()
}

// offline-verify-package (v10.391.0)
internal fun offlineVerifyButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("验一验这个包")
    return sb.toStringEntry()
}
internal fun offlineVerifyBusyText(): String {
    val sb = StringBuilder()
    sb.appendEntry("正在验…")
    return sb.toStringEntry()
}
internal fun offlineVerifyOkText(
    hasDigest: Boolean,
): String {
    val sb = StringBuilder()
    if (hasDigest) {
        sb.appendEntry("验过了：包名和目录对得上，")
        sb.appendEntry("校验值也和目录给的一样，")
        sb.appendEntry("这个包没被换过。")
    } else {
        sb.appendEntry("验过了：包名和目录对得上。")
        sb.appendEntry("目录没给这个包校验值，")
        sb.appendEntry("所以只核了包名，")
        sb.appendEntry("没法再核文件有没有被换过。")
    }
    return sb.toStringEntry()
}
internal fun offlineVerifyProblemText(
    problem: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("验出问题，先别装这个包：")
    sb.appendEntry(problem)
    sb.appendEntry("删掉重新下载一份更稳妥。")
    return sb.toStringEntry()
}
internal fun offlineVerifyErrorText(): String {
    val sb = StringBuilder()
    sb.appendEntry("没验成：文件可能刚被清掉，")
    sb.appendEntry("或者读不出来。")
    sb.appendEntry("这不代表包有问题，")
    sb.appendEntry("稍后再点一次验。")
    return sb.toStringEntry()
}

// detail-update-size (v10.392.0)
internal fun detailUpdateSizeText(
    installedBytes: Long,
    catalogBytes: Long,
): String? {
    if (installedBytes <= 0L ||
        catalogBytes <= 0L
    ) {
        return null
    }
    val sb = StringBuilder()
    sb.appendEntry("已装包 ")
    sb.appendEntry(
        formatSizeEntry(installedBytes)
    )
    sb.appendEntry("，新版安装包 ")
    sb.appendEntry(
        formatSizeEntry(catalogBytes)
    )
    val diff = catalogBytes - installedBytes
    if (diff == 0L) {
        sb.appendEntry("，和现在一样大。")
    } else if (diff > -1024L && diff < 1024L) {
        sb.appendEntry("，大小几乎一样")
        sb.appendEntry("（差不到 1 KB）。")
    } else if (diff > 0L) {
        sb.appendEntry("，比现在大 ")
        sb.appendEntry(formatSizeEntry(diff))
        sb.appendEntry("。")
    } else {
        sb.appendEntry("，比现在小 ")
        sb.appendEntry(formatSizeEntry(-diff))
        sb.appendEntry("。")
    }
    return sb.toStringEntry()
}

internal fun detailUpdateSizeHelpText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这是安装包大小的对比：")
    sb.appendEntry("你手机上已装版本的包，")
    sb.appendEntry("和目录里新版安装包，")
    sb.appendEntry("差多少一行写清。")
    sb.appendEntry("下载新版花的流量，")
    sb.appendEntry("大致按新版安装包大小走。")
    sb.appendEntry("装完实际占多少还含")
    sb.appendEntry("这个 App 的数据和缓存，")
    sb.appendEntry("由系统决定，")
    sb.appendEntry("可能和这个差不一样。")
    sb.appendEntry("官方外链、已忽略更新、")
    sb.appendEntry("已是最新版，")
    sb.appendEntry("或者任一大小没记录，")
    sb.appendEntry("这一行就不出现。")
    return sb.toStringEntry()
}

// backup-file (v10.393.0)
internal fun backupFileNameText(): String {
    val sb = StringBuilder()
    sb.appendEntry("TuxunOpen-")
    sb.appendEntry("设置备份.json")
    return sb.toStringEntry()
}

internal fun backupFileSaveButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("存成文件")
    return sb.toStringEntry()
}

internal fun backupFilePickButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("从文件选备份")
    return sb.toStringEntry()
}

internal fun backupFileSavedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("备份已存成文件，")
    sb.appendEntry("换机时在导入里")
    sb.appendEntry("从文件选它就能恢复。")
    return sb.toStringEntry()
}

internal fun backupFileNoPlaceText(): String {
    val sb = StringBuilder()
    sb.appendEntry("没选保存位置，")
    sb.appendEntry("备份文件没存。")
    return sb.toStringEntry()
}

internal fun backupFileSaveFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("存文件失败，")
    sb.appendEntry("换个位置再试，")
    sb.appendEntry("或先复制备份文本。")
    return sb.toStringEntry()
}

internal fun backupFileTooLongText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这个文件太长了，")
    sb.appendEntry("不像导出的备份文件，")
    sb.appendEntry("先确认选对了。")
    return sb.toStringEntry()
}

internal fun backupFileEmptyText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这个文件里没有文字，")
    sb.appendEntry("选之前导出的备份文件。")
    return sb.toStringEntry()
}

internal fun backupFileReadFailedText(): String {
    val sb = StringBuilder()
    sb.appendEntry("这个文件没读成，")
    sb.appendEntry("换个文件再试，")
    sb.appendEntry("或把备份文本粘贴进来。")
    return sb.toStringEntry()
}

// license-apps-more (v10.394.0)
internal fun licenseAppsHintText(
    total: Int,
    shown: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个，")
    if (total > 15) {
        sb.appendEntry("按星标从高到低，")
        sb.appendEntry("现在看到前 ")
        sb.appendEntry(shown)
        sb.appendEntry(" 个，")
    }
    sb.appendEntry("点任意一个看详情。")
    return sb.toStringEntry()
}

internal fun licenseAppsMoreButtonText(
    total: Int,
    shown: Int,
): String {
    val sb = StringBuilder()
    if (shown >= total) {
        sb.appendEntry("收起，只看星标最高的 15 个")
    } else {
        sb.appendEntry("再看 30 个（已看 ")
        sb.appendEntry(shown)
        sb.appendEntry(" / 共 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

// stats-two-dimensions (v10.486.0):
// origin (curated/auto/other) and
// download policy (in-store/external)
// are two dimensions; each sums to
// the total, never add across them.
// The old header counted curated
// external apps twice and understated
// auto by its external members.
internal fun statsOriginBreakdownText(
    curated: Int,
    auto: Int,
    other: Int,
): String {
    var text = "收录方式：人工精选 " +
        curated.toString() +
        " 个 · 自动发现 " + auto.toString() + " 个"
    if (other > 0) {
        text += " · 其他标注 " + other.toString() + " 个"
    }
    return text
}

internal fun statsDownloadBreakdownText(
    inStore: Int,
    external: Int,
): String {
    return "下载方式：店内直下 " +
        inStore.toString() +
        " 个 · 官方外链 " + external.toString() + " 个"
}

// stats-summary (v10.395.0)
// stats-basis (v10.499.0): the stats
// header averages/totals only cover
// apps the catalog recorded a size or
// star count for; say how many that
// is and how many were left out,
// instead of reading as all apps.
// Same numbers, basis stated.
internal fun statsStarsBasisText(
    totalStars: Long,
    starsKnown: Int,
    total: Int,
): String {
    if (starsKnown >= total) {
        return "这些项目在 GitHub 上一共被点了 " +
            formatStarsEntry(totalStars) + " 颗星"
    }
    return "记了星标的 " + starsKnown.toString() +
        " 个项目在 GitHub 上一共被点了 " +
        formatStarsEntry(totalStars) +
        " 颗星（另有 " + (total - starsKnown).toString() +
        " 个没记星标，没算进来）"
}

internal fun statsAvgSizeBasisText(
    avgSize: Long,
    sizedCount: Int,
    unknownSize: Int,
): String {
    if (unknownSize > 0) {
        return "平均安装包 " + formatSizeEntry(avgSize) +
            "（按记了大小的 " + sizedCount.toString() +
            " 个算，" + unknownSize.toString() +
            " 个没记大小没算进来）"
    }
    return "平均安装包 " + formatSizeEntry(avgSize) +
        "（按记了大小的 " + sizedCount.toString() + " 个算）"
}

internal fun statsSizeMedianBasisText(
    median: Long,
    sum: Long,
    sizedCount: Int,
    unknownSize: Int,
): String {
    var text = "记了大小的 " + sizedCount.toString() +
        " 个里，一半不超过 " + formatSizeEntry(median) +
        "，这 " + sizedCount.toString() + " 个加起来 " +
        formatSizeEntry(sum)
    if (unknownSize > 0) {
        text += "；另有 " + unknownSize.toString() +
            " 个没记大小，没算进合计"
    }
    return text + "。"
}

// Successful records whose app left
// the catalog or has no recorded size
// used to add 0 silently, and when
// none could be priced the whole line
// vanished. Count both sides of the
// same record list and say so.
internal fun statsEstimatedBytesBasisText(
    bytes: Long,
    priced: Int,
    unpriced: Int,
): String {
    if (priced == 0) {
        return "成功下载的 " + unpriced.toString() +
            " 次现在估不出安装包大小：" +
            "这些 App 已不在目录里，" +
            "或目录没记它们的大小。"
    }
    if (unpriced > 0) {
        return "成功下载的安装包按现在目录里的" +
            "大小估算，能估的 " + priced.toString() +
            " 次一共约 " + formatSizeEntry(bytes) +
            "；另有 " + unpriced.toString() +
            " 次的 App 已不在目录里或没记大小，" +
            "没算进来（当时下的版本大小可能不同，" +
            "这是估算）。"
    }
    return "成功下载的安装包按现在目录里的" +
        "大小估算，一共约 " + formatSizeEntry(bytes) +
        "（当时下的版本大小可能不同，这是估算）。"
}

internal fun statsSummaryText(
    total: Int,
    curated: Int,
    auto: Int,
    otherOrigin: Int,
    inStore: Int,
    external: Int,
    totalStars: Long,
    screenshot: Int,
    icon: Int,
    avgSize: Long,
    starsKnown: Int,
    sizedCount: Int,
    unknownSize: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("TuxunOpen 商店统计：共收录 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个开源 App。")
    sb.appendEntry(
        statsOriginBreakdownText(curated, auto, otherOrigin)
    )
    sb.appendEntry("；")
    sb.appendEntry(
        statsDownloadBreakdownText(inStore, external)
    )
    sb.appendEntry("。")
    if (totalStars > 0) {
        sb.appendEntry(
            statsStarsBasisText(totalStars, starsKnown, total)
        )
        sb.appendEntry("。")
    }
    sb.appendEntry("有官方截图的 ")
    sb.appendEntry(screenshot)
    sb.appendEntry(" 个，有官方图标的 ")
    sb.appendEntry(icon)
    sb.appendEntry(" 个。")
    if (avgSize > 0) {
        sb.appendEntry(
            statsAvgSizeBasisText(
                avgSize, sizedCount, unknownSize
            )
        )
        sb.appendEntry("。")
    }
    sb.appendEntry("商店不托管安装包，全部直连作者官方渠道。")
    return sb.toStringEntry()
}

internal fun statsSummaryFeedbackText(
    copied: Boolean,
): String {
    val sb = StringBuilder()
    if (copied) {
        sb.appendEntry("统计摘要已复制，粘贴到聊天里就能发。")
    } else {
        sb.appendEntry("复制失败，剪贴板忙，改用分享统计摘要。")
    }
    return sb.toStringEntry()
}

// traffic-day-detail (v10.397.0)
internal fun trafficDayHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry(
        "点任意一天，看那天下载了几次、" +
            "占近 14 天多少。"
    )
    return sb.toStringEntry()
}

internal fun trafficDayDetailText(
    label: String,
    daysAgo: Int,
    bytes: Long,
    count: Int,
    total14: Long,
    isPeak: Boolean,
): String {
    val sb = StringBuilder()
    if (daysAgo == 0) {
        sb.appendEntry("今天（")
        sb.appendEntry(label)
        sb.appendEntry("）：")
    } else if (daysAgo == 1) {
        sb.appendEntry("昨天（")
        sb.appendEntry(label)
        sb.appendEntry("）：")
    } else {
        sb.appendEntry(label)
        sb.appendEntry("（")
        sb.appendEntry(daysAgo)
        sb.appendEntry(" 天前）：")
    }
    if (count <= 0) {
        sb.appendEntry("这天没有下载流量记录。")
        return sb.toStringEntry()
    }
    sb.appendEntry("下载了 ")
    sb.appendEntry(count)
    sb.appendEntry(" 次，一共 ")
    sb.appendEntry(formatTrafficSize(bytes))
    if (total14 > 0 && bytes > 0) {
        val percent = bytes * 100 / total14
        sb.appendEntry("，占近 14 天的 ")
        if (percent <= 0) {
            sb.appendEntry("不到 1%")
        } else {
            sb.appendEntry(percent)
            sb.appendEntry("%")
        }
    }
    sb.appendEntry("。")
    if (isPeak && bytes > 0) {
        sb.appendEntry("是近 14 天里最多的一天。")
    }
    return sb.toStringEntry()
}

// viz-extreme-rows (v10.398.0)
internal fun vizExtremeTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry(
        "包最大和最小的（点一行看详情）"
    )
    return sb.toStringEntry()
}

internal fun vizExtremeTrailingText(
    isLargest: Boolean,
    sameApp: Boolean,
    sizeText: String,
): String {
    val sb = StringBuilder()
    if (sameApp) {
        sb.appendEntry("最大也是最小包")
    } else if (isLargest) {
        sb.appendEntry("最大包")
    } else {
        sb.appendEntry("最小包")
    }
    sb.appendEntry(" · ")
    sb.appendEntry(sizeText)
    return sb.toStringEntry()
}

// health-digest-size-gaps (v10.399.0)
internal fun healthDigestGapTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("缺校验值")
    return sb.toStringEntry()
}

internal fun healthDigestGapNoteText(): String {
    val sb = StringBuilder()
    sb.appendEntry(
        "只算店内直下的 App：官方没提供校验值，" +
            "下载后没法靠校验值核对文件有没有被换过，" +
            "安装前核对包名与签名。"
    )
    return sb.toStringEntry()
}

internal fun healthSizeGapTitleText(): String {
    val sb = StringBuilder()
    sb.appendEntry("缺体积信息")
    return sb.toStringEntry()
}

internal fun healthSizeGapNoteText(): String {
    val sb = StringBuilder()
    sb.appendEntry(
        "只算店内直下的 App：目录里没标安装包大小，" +
            "下载前看不到要多少流量，不代表包有问题。"
    )
    return sb.toStringEntry()
}

// detail-history-installed (v10.432.0): where the
// installed version sits in the detail version
// history. Same normalization as the older-history
// list itself (trim, drop one leading v/V), so the
// marker and the list cannot disagree. Returns -2
// when there is nothing to mark (not installed,
// blank version name, or already the catalog
// version), -1 when the installed version is not
// in the recorded history, else its index in the
// older-history list (newest first).
internal fun historyInstalledMatchIndex(
    installedVersion: String?,
    currentVersion: String,
    history: List<HistoryEntry>,
): Int {
    if (installedVersion == null) {
        return -2
    }
    val wanted = installedVersion.trimEntry()
        .removePrefixEntry('v').removePrefixEntry('V')
    if (wanted.isBlankEntry()) {
        return -2
    }
    val current = currentVersion.trimEntry()
        .removePrefixEntry('v').removePrefixEntry('V')
    if (wanted == current) {
        return -2
    }
    for (index in history.indicesEntry()) {
        val entryVersion = history[index].version
            .trimEntry()
            .removePrefixEntry('v')
            .removePrefixEntry('V')
        if (entryVersion == wanted) {
            return index
        }
    }
    return -1
}

// Summary line for the same card. Newer-record count
// is the matched row's position plus the catalog
// version itself, counted from the same list the
// rows below show; not found says so plainly and
// never invents a position. Collapsed lists only
// show three rows, so a match below them says to
// expand. Plain branches, no wrapper helpers.
internal fun historyInstalledText(
    installedVersion: String,
    matchIndex: Int,
    expanded: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("你装的是 ")
    sb.appendEntry(installedVersion)
    if (matchIndex < 0) {
        sb.appendEntry(
            " 版，这几条版本历史里没记到它，" +
                "标不出来（可能装得太久、离线目录" +
                "只留最近几条，或目录没收录那一版）。"
        )
        return sb.toStringEntry()
    }
    sb.appendEntry(" 版，下面标出来了；比它更新的记录有 ")
    sb.appendEntry(matchIndex + 1)
    sb.appendEntry(" 条（连目录最新版一起算）。")
    if (!expanded && matchIndex >= 3) {
        sb.appendEntry("展开全部就能看到标的那行。")
    }
    return sb.toStringEntry()
}

// detail-history-cadence (v10.400.0): one honest
// summary line for the detail version-history card.
// Dates are the current release plus every history
// entry, parsed with the same catalog date parser as
// the rows below; unparseable dates are left out and
// same-day releases count once. Fewer than two dated
// releases returns null and the row simply does not
// show, never a made-up rhythm.
internal fun historyCadenceText(
    currentPublishedAt: String?,
    history: List<HistoryEntry>,
    recentOnly: Boolean,
): String? {
    val days = arrayListEntry<Long>()
    val currentDay = catalogEpochDayEntry(currentPublishedAt)
    if (currentDay != null) {
        days.addEntry(currentDay)
    }
    for (entry in history) {
        val day = catalogEpochDayEntry(entry.publishedAt)
        if (day != null) {
            days.addEntry(day)
        }
    }
    if (days.sizeEntry() < 2) {
        return null
    }
    days.sortEntry()
    var distinct = 1
    var longest = 0L
    for (index in 1 until days.sizeEntry()) {
        val gap = days[index] - days[index - 1]
        if (gap > 0L) {
            distinct++
            if (gap > longest) {
                longest = gap
            }
        }
    }
    if (distinct < 2) {
        return null
    }
    val span = days[days.sizeEntry() - 1] - days[0]
    var average = (span + (distinct - 1) / 2) / (distinct - 1)
    if (average < 1L) {
        average = 1L
    }
    val sb = StringBuilder()
    sb.appendEntry("更新节奏：")
    if (recentOnly) {
        sb.appendEntry("按目录里最近几条算，")
    }
    sb.appendEntry("有日期的 ")
    sb.appendEntry(distinct)
    sb.appendEntry(" 次发布，平均约隔 ")
    sb.appendEntry(average)
    sb.appendEntry(" 天一次，最长一次隔了 ")
    sb.appendEntry(longest)
    sb.appendEntry(" 天。")
    return sb.toStringEntry()
}

// policy-pending-size-breakdown (v10.401.0): one
// honest line under the update-policy pending total.
// The total sums catalog apkSize with unknown sizes
// counting as zero, so this line says how many of
// the same pending list actually carry a size and
// how many do not; known + unknown = pending total,
// mutually exclusive. No pending updates returns
// null and the row simply does not show.
internal fun pendingSizeBreakdownText(
    pending: List<CatalogApp>,
): String? {
    if (pending.isEmptyEntry()) {
        return null
    }
    var known = 0
    for (app in pending) {
        if (app.apkSize > 0L) {
            known++
        }
    }
    val total = pending.sizeEntry()
    val unknown = total - known
    val sb = StringBuilder()
    if (unknown == 0) {
        sb.appendEntry("这 ")
        sb.appendEntry(total)
        sb.appendEntry(
            " 个目录里都标了大小，合计就是全部安装包加起来的。"
        )
    } else if (known == 0) {
        sb.appendEntry("这 ")
        sb.appendEntry(total)
        sb.appendEntry(
            " 个目录里都没标大小，上面的合计算不出来，" +
                "下之前看不到要多少流量。"
        )
    } else {
        sb.appendEntry("其中 ")
        sb.appendEntry(known)
        sb.appendEntry(
            " 个目录里标了大小，合计只算了这 "
        )
        sb.appendEntry(known)
        sb.appendEntry(" 个；还有 ")
        sb.appendEntry(unknown)
        sb.appendEntry(
            " 个没标大小，下之前看不到要多少流量，" +
                "实际合计会比上面大。"
        )
    }
    return sb.toStringEntry()
}

// policy-manual-update-honest
// (v10.487.0): the update-policy head
// count is in-store, not-ignored
// pending only; this line names the
// two excluded buckets from the same
// installed-with-update partition the
// updates tab uses (external there
// excludes ignored, ignored includes
// external-ignored, so the buckets
// never overlap). Both zero shows
// nothing.
internal fun policyPendingExcludedText(
    external: Int,
    ignored: Int,
): String? {
    if (external <= 0 && ignored <= 0) {
        return null
    }
    var text = "没算进上面待更新数的是："
    var first = true
    if (external > 0) {
        text += "官方外链 " + external.toString() +
            " 个，要去官方页更新，店里下不了"
        first = false
    }
    if (ignored > 0) {
        if (!first) {
            text += "；"
        }
        text += "被你忽略的 " + ignored.toString() +
            " 个，不取消忽略就不会提醒"
    }
    text += "。"
    return text
}

// policy-manual-update-honest
// (v10.487.0): confirm words for the
// policy page manual update-all. The
// count and size cover only the batch
// that will really be queued (not
// already queued / downloading /
// verifying / ready); active,
// external and ignored are named as
// untouched, same buckets as the
// updates tab confirm.
internal fun policyManualConfirmText(
    count: Int,
    sizeText: String,
    active: Int,
    external: Int,
    ignored: Int,
    unknownSize: Int,
): String {
    var text = "这次排队更新店内的 " +
        count.toString() +
        " 个 App，安装包合计约 " + sizeText +
        if (unknownSize > 0) {
            "（只算这批，其中 " +
                unknownSize.toString() +
                " 个没记大小，合计没算它们，实际会更大）。"
        } else {
            "（只算这批）。"
        } +
        "确认后把它们排进下载队列，" +
        "下完自己点安装，不会自动装。"
    if (active > 0) {
        text += "另有 " + active.toString() +
            " 个已经在排队、下载、校验或待安装，" +
            "不会重复排，待安装的也不会重下；"
    }
    if (external > 0) {
        text += external.toString() +
            " 个是官方外链，要去官方页更新，不动；"
    }
    if (ignored > 0) {
        text += ignored.toString() +
            " 个被你忽略了更新，不动；"
    }
    text += "下载计划拦下的会在下载队列里写明原因。"
    return text
}

// policy-manual-update-honest
// (v10.487.0): after-confirm words.
// Says handed to the queue, never
// claims every one is downloading:
// the download plan may still hold
// some back with its reason shown in
// the queue.
internal fun policyManualQueuedText(
    count: Int,
    active: Int,
): String {
    var text = "已把 " + count.toString() +
        " 个交给下载队列，去下载队列看进度，" +
        "下完点安装；被下载计划拦下的" +
        "会在队列里写明原因。"
    if (active > 0) {
        text += "另有 " + active.toString() +
            " 个已在路上，没重复排。"
    }
    return text
}

// policy-manual-update-honest
// (v10.487.0): pending-empty words
// when only excluded updates exist,
// naming just the buckets that are
// really there.
internal fun policyPendingEmptyText(
    external: Int,
    ignored: Int,
): String {
    var text = "店内直下的已装 App 没有等着更新的。"
    if (external > 0) {
        text += "官方外链有 " + external.toString() +
            " 个新版，要去官方页更新；"
    }
    if (ignored > 0) {
        text += "被你忽略的更新有 " +
            ignored.toString() +
            " 个，不取消忽略不会提醒；"
    }
    text += "上面头卡也写了这两个数。"
    return text
}

// detail-update-verdict (v10.402.0): why the store
// does or does not call this installed app updatable.
// hasUpdate compares versionCode first when the
// catalog carries one, version names otherwise; the
// verdict boolean arrives from that same road, this
// only words the basis. Installed-only row, the
// caller gates on installed != null.
internal fun detailUpdateVerdictText(
    catalogCode: Long?,
    installedCode: Long,
    catalogVersion: String,
    installedVersionName: String?,
    update: Boolean,
    ignored: Boolean,
): String {
    val sb = StringBuilder()
    if (catalogCode != null && catalogCode > 0L) {
        sb.appendEntry("目录版本代码 ")
        sb.appendEntry(catalogCode)
        sb.appendEntry("，你手机上 ")
        sb.appendEntry(installedCode)
        sb.appendEntry("。")
        if (catalogCode > installedCode) {
            sb.appendEntry(
                "代码大的算新版，所以判定有更新。"
            )
        } else if (catalogCode == installedCode) {
            sb.appendEntry(
                "两个代码一样，所以没判定有更新，" +
                    "版本名看着不一样也不算。"
            )
        } else {
            sb.appendEntry(
                "你手机上的代码比目录大，" +
                    "所以没判定有更新，目录这版代码更小。"
            )
        }
    } else {
        sb.appendEntry(
            "目录没给版本代码，这次按版本名比：目录 "
        )
        sb.appendEntry(catalogVersion)
        sb.appendEntry("，你手机上 ")
        if (installedVersionName.isNullOrBlankEntry()) {
            sb.appendEntry("版本名没记录到")
        } else {
            sb.appendEntry(installedVersionName)
        }
        sb.appendEntry("。")
        if (update) {
            sb.appendEntry("所以判定有更新。")
        } else {
            sb.appendEntry("所以没判定有更新。")
        }
    }
    if (update && ignored) {
        sb.appendEntry(
            "但你忽略了这个更新，所以不提醒。"
        )
    }
    return sb.toStringEntry()
}

internal fun detailUpdateVerdictHelpText(): String {
    return "商店判有没有更新，先比版本代码：" +
        "目录和你手机上两边都有代码时，代码大的算新版，" +
        "代码一样就不算有更新，哪怕版本名看着不一样。" +
        "目录没给版本代码时，才退回去比版本名。" +
        "这一行写的就是这次判定的依据，和「更新」页用的是同一套口径。" +
        "你忽略过的更新判定照样成立，只是不会再提醒你。"
}

// detail-permission-unknown (v10.403.0): catalog
// permissions empty means not collected yet, never
// "asks for nothing" (CatalogApp contract, and the
// health page counts these as missing lists). The
// detail page used to hide the whole section for a
// not-installed app in that state; now it says so.
internal fun detailPermissionTitleText(
    count: Int,
    unknown: Boolean,
): String {
    if (unknown) {
        return "权限 · 目录还没收集"
    }
    return "权限 · " + count + " 项"
}

internal fun detailPermissionUnknownText(): String {
    return "目录还没收集到这个 App 的权限清单，" +
        "所以这里列不出来。" +
        "这不代表它不要权限，" +
        "装的时候系统会把权限列给你确认。"
}

// compare-link-health (v10.404.0): the compare
// table never showed the catalog link-check
// result (healthScore + healthFlags), though
// the detail page and coverage report do.
// Same flags wording as the detail page via
// detailLinkHealthText; unscored (-1) is said
// plainly, never read as 0 or as all-clear.
internal fun compareLinkHealthText(
    score: Int,
    flags: List<String>,
): String {
    if (score < 0) {
        if (flags.sizeEntry() == 0) {
            return "还没打分"
        }
        return "还没打分，" +
            detailLinkHealthText(flags)
    }
    if (flags.sizeEntry() == 0) {
        if (score >= 100) {
            return "100 分，没发现链接问题"
        }
        return score.toStringEntry() + " 分"
    }
    return score.toStringEntry() + " 分，" +
        detailLinkHealthText(flags)
}

// detail-category-size (v10.405.0): the detail
// page showed the absolute package size but
// never where it stands among its category.
// Counts only same-category apps with a
// catalog size (apkSize > 0, self included);
// unsized peers are not counted as 0. External
// apps and unsized apps get no row (null).
internal fun detailCategorySizeText(
    app: CatalogApp,
    apps: List<CatalogApp>,
): String? {
    if (app.isExternal || app.apkSize <= 0L) {
        return null
    }
    var total = 0
    var greater = 0
    var smaller = 0
    for (other in apps) {
        if (other.category != app.category) {
            continue
        }
        if (other.apkSize <= 0L) {
            continue
        }
        total++
        if (other.apkSize > app.apkSize) {
            greater++
        }
        if (other.apkSize < app.apkSize) {
            smaller++
        }
    }
    if (total < 2) {
        return null
    }
    if (greater == 0) {
        return "在「" + app.category +
            "」里是最大的一档（共 " + total +
            " 个标了大小）"
    }
    if (smaller == 0) {
        return "在「" + app.category +
            "」里是最小的一档（共 " + total +
            " 个标了大小）"
    }
    val percent = smaller * 100 / total
    if (percent == 0) {
        return "在「" + app.category +
            "」里排第 " + (greater + 1) +
            " 大（共 " + total + " 个标了大小）"
    }
    return "在「" + app.category +
        "」里排第 " + (greater + 1) +
        " 大，比 " + percent +
        "% 的同类包大（共 " + total +
        " 个标了大小）"
}

internal fun detailCategorySizeHelpText(): String {
    return "这一行是拿这个包和同分类的包比大小：" +
        "只数同分类里目录标了大小的包，" +
        "没标大小的不算进来、也不按 0 算。" +
        "名次按目录标的安装包大小排，" +
        "一样大的算同一档。" +
        "官方外链的 App 不在店里下，" +
        "大小口径不一样，所以不摆这一行。" +
        "实际下载的大小可能和目录标的略有出入。"
}

// detail-completeness (v10.406.0): the catalog
// completeness score (icon, screenshots,
// permissions, history, digest, intro) showed
// in compare and category depth but never on
// the detail page. Score is the catalog value
// as-is; missing parts are checked against
// this record's own fields. Unscored (quality
// < 0) gets no row (null), never a made-up
// score. External listings never list the
// digest as missing (crawler counts it as
// satisfied by policy).
internal fun detailCompletenessText(
    app: CatalogApp,
): String? {
    if (app.quality < 0) {
        return null
    }
    var missing = ""
    var missingCount = 0
    if (app.iconUrl.isNullOrBlank()) {
        missing += "图标"
        missingCount++
    }
    if (app.screenshots.isEmpty()) {
        if (missingCount > 0) missing += "、"
        missing += "截图"
        missingCount++
    }
    if (app.permissions.isEmpty()) {
        if (missingCount > 0) missing += "、"
        missing += "权限还没收集"
        missingCount++
    }
    if (app.history.isEmpty()) {
        if (missingCount > 0) missing += "、"
        missing += "版本历史"
        missingCount++
    }
    if (!app.isExternal &&
        app.digest.isNullOrBlank()
    ) {
        if (missingCount > 0) missing += "、"
        missing += "校验值"
        missingCount++
    }
    if (app.intro.trim().length < 10) {
        if (missingCount > 0) missing += "、"
        missing += "像样的介绍"
        missingCount++
    }
    if (missingCount == 0) {
        return app.quality.toString() +
            " 分 · 图标、截图、权限、" +
            "版本历史、校验值、介绍" +
            "都收集到了"
    }
    return app.quality.toString() +
        " 分 · 还缺" + missing
}

internal fun detailCompletenessHelpText(): String {
    return "这一行说的是商店对这个 App 的资料" +
        "收集齐了没有，不是给 App 本身打分。" +
        "分数是目录收集时按图标、截图、权限、" +
        "版本历史、校验值、介绍六项打的，" +
        "满分 100；后面列的还缺什么，是按" +
        "现在这条记录逐项核的。" +
        "写「权限还没收集」是商店还没收集到，" +
        "不代表这个 App 不要权限，装之前" +
        "照旧看权限区和系统安装界面。" +
        "官方外链的 App 不在店里下、没有店内" +
        "校验值这一说，所以不算缺。" +
        "资料缺一点不拦下载，按钮照旧能点。"
}

// license-split (v10.407.0): each license card
// only said how many catalog apps carry it;
// whether those can download in-store or only
// jump to the official page was invisible until
// the list was opened. Split counts come from
// the same catalog list (inStore + external =
// card total, mutually exclusive). A zero side
// is not written as "0"; both zero gets null
// (no row), never a made-up split.
internal fun licenseSplitText(
    inStore: Int,
    external: Int,
): String? {
    if (inStore <= 0 && external <= 0) {
        return null
    }
    if (external <= 0) {
        return "这 " + inStore.toString() +
            " 个都能在店内直接下"
    }
    if (inStore <= 0) {
        return "这 " + external.toString() +
            " 个都只能去官方页下"
    }
    return "店内可下 " + inStore.toString() +
        " 个 · 官方外链 " +
        external.toString() + " 个"
}

// monthly-outcome (v10.408.0): the monthly
// report header only said how much traffic the
// month used in total; how much of it actually
// landed and how much was wasted on failed
// downloads was already split in the data layer
// (success/failed counts and bytes, one pass
// over the same traffic log) but never shown on
// the page. success + failed = total, mutually
// exclusive. No downloads that month gets null
// (no row), never a made-up split.
internal fun monthlyOutcomeText(
    trafficCount: Int,
    successCount: Int,
    successBytes: Long,
    failedBytes: Long,
): String? {
    if (trafficCount <= 0) {
        return null
    }
    val failedCount = trafficCount - successCount
    if (failedCount <= 0) {
        return "这个月下的都下成了：" +
            successCount.toString() + " 次共 " +
            formatTrafficSize(successBytes) +
            "，没有白花的流量。"
    }
    if (successCount <= 0) {
        return "这个月还没下成过：" +
            failedCount.toString() + " 次共花了 " +
            formatTrafficSize(failedBytes) +
            "，都没下成。"
    }
    if (failedBytes <= 0L) {
        return "下成了 " + successCount.toString() +
            " 次共 " + formatTrafficSize(successBytes) +
            "；没下成 " + failedCount.toString() +
            " 次，没花什么流量。"
    }
    return "下成了 " + successCount.toString() +
        " 次共 " + formatTrafficSize(successBytes) +
        "；没下成 " + failedCount.toString() +
        " 次，白花了 " +
        formatTrafficSize(failedBytes) + "。"
}

// widget-excluded-updates (v10.409.0): the
// widget snapshot already counts ignored
// updates and external-source updates
// separately from the headline update count
// (one pass over the same installed list,
// mutually exclusive), but the widget page
// never mentioned either, so a headline
// saying everything is current could hide
// both. Neither class is in the headline
// number; external apps still update on
// their official page, ignored updates stay
// quiet until un-ignored. Both zero gets
// null (no paragraph), never a made-up line.
internal fun widgetExcludedUpdatesText(
    ignoredCount: Int,
    externalCount: Int,
): String? {
    if (ignoredCount <= 0 && externalCount <= 0) {
        return null
    }
    if (ignoredCount > 0 && externalCount > 0) {
        return "上面的更新数没算两类：你忽略的更新 " +
            ignoredCount.toString() +
            " 个；外链 App 有新版 " +
            externalCount.toString() +
            " 个，要去官方页更新。"
    }
    if (ignoredCount > 0) {
        return "上面的更新数没算你忽略的更新：还有 " +
            ignoredCount.toString() +
            " 个被你忽略了，不取消忽略就不会提醒。"
    }
    return "上面的更新数没算外链 App：有 " +
        externalCount.toString() +
        " 个外链 App 出了新版，要去官方页更新，店里下不了。"
}

// widget-refresh-honest (v10.484.0):
// rebuildAndRefresh used to swallow
// its own rebuild failure, so the
// widget page always claimed the
// refresh worked and the desktop
// showed the newest numbers even
// when the old snapshot stayed.
// It now answers true only when a
// fresh snapshot was stored, and
// the page reports the real numbers
// from that stored snapshot, or
// says plainly the old one stayed.
// Plain branches, no wrappers.
internal fun widgetRefreshDoneText(
    updateCount: Int,
    recommendationCount: Int,
    catalogCount: Int,
    generatedAtText: String,
    placedCount: Int,
): String {
    if (catalogCount <= 0) {
        return "刷是刷了，但本机目录还是空的，" +
            "小部件先按空目录显示（生成于 " +
            generatedAtText +
            "）。先回首页等目录加载好，" +
            "或刷新一次目录，再回来点刷新。" +
            "这次只用本机目录，没联网。"
    }
    var text = "小部件已刷新：现在 " +
        updateCount.toString() +
        " 个待更新、" +
        recommendationCount.toString() +
        " 个推荐，目录共 " +
        catalogCount.toString() +
        " 个 App，生成于 " +
        generatedAtText + "。"
    text += if (placedCount > 0) {
        "桌面上的 " + placedCount.toString() +
            " 个小部件显示的就是这份。"
    } else {
        "桌面上还没放，上面预览就是" +
            "刷新后的样子，添加后显示这份。"
    }
    text += "这次只用本机目录，没联网。"
    return text
}

internal fun widgetRefreshFailedText(
    hasOldSnapshot: Boolean,
    oldGeneratedAtText: String,
): String {
    if (hasOldSnapshot) {
        return "刷新没成功，桌面上和上面预览" +
            "还是旧的那份（生成于 " +
            oldGeneratedAtText +
            "），没被改动。过会儿再点一次。"
    }
    return "刷新没成功，现在还没有可显示的" +
        "那份。过会儿再点一次，" +
        "或先回首页等目录加载好再回来刷。"
}

// perf-trend-exact (v10.410.0): the perf
// summary already computes an exact trend
// percent (average of the newest up-to-10
// successful samples vs the up-to-10 before
// them, at least 3 each side, truncated
// toward zero; failures never averaged in),
// but the card only said faster/slower/
// stable in words. Show the number itself;
// too few successful samples says so with
// the real count instead of hiding the row;
// no successful samples gets null (no row),
// never a made-up trend.
internal fun perfTrendText(
    trendPercent: Int?,
    sampleCount: Int,
): String? {
    if (sampleCount <= 0) {
        return null
    }
    if (trendPercent == null) {
        if (sampleCount < 6) {
            return "趋势还算不出来：最近和之前各要" +
                "至少 3 条成功记录，现在成功记录 " +
                sampleCount.toString() + " 条。"
        }
        return null
    }
    if (trendPercent < 0) {
        return "最近平均比之前快 " +
            (-trendPercent).toString() +
            "%，这是最近最多 10 条和再往前最多 " +
            "10 条成功记录的平均比出来的。"
    }
    if (trendPercent > 0) {
        return "最近平均比之前慢 " +
            trendPercent.toString() +
            "%，这是最近最多 10 条和再往前最多 " +
            "10 条成功记录的平均比出来的。"
    }
    return "最近平均和之前基本一样，差不到 1%" +
        "（最近最多 10 条对再往前最多 10 条）。"
}

// catalog-sub-cap-1000 (v10.507.0):
// category+author subscriptions
// share one store capped at 1000
// (was 200, stated nowhere). The
// manage-page summary states the
// cap; a full store gets its own
// honest feedback instead of a
// fake unsubscribe. Plain funs.
internal fun catalogSubCapText(): String {
    return "分类和作者订阅一共最多 1000 个，" +
        "满了再订新的会订不上、也不会挤掉旧的；" +
        "单应用更新订阅不在这个数里。"
}

internal fun catalogSubFullText(
    kindLabel: String,
    value: String,
): String {
    return "订阅已经满了（分类和作者一共" +
        "最多 1000 个），这次没有订上" +
        kindLabel + "「" + value + "」；" +
        "先去订阅管理取消几个不用的再订。"
}

// change-history-cap-200 (v10.506.0):
// catalog change history kept only
// the newest 50 entries, evicting
// the oldest silently while the
// header claimed a lifetime count.
// Cap is 200 now (matches
// CatalogSnapshotStore) and the
// section states it. Plain fun.
internal fun changeHistoryCapText(): String {
    return "最多记最近 200 次，满了最旧的一次会被挤掉。"
}

// inbox-mark-kind-read (v10.411.0): the
// inbox-cap-500 (v10.505.0): the inbox
// kept only the newest 100 entries,
// evicting oldest unread silently,
// with no cap stated on the page.
// Cap is 500 now (matches
// NotificationInboxStore) and the
// summary card states it. Plain fun.
internal fun inboxCapText(): String {
    return "最多记最近 500 条，满了最旧的会被挤掉，" +
        "未读的也一样，先看先清更稳妥。"
}

// ratings-cap-10000 (v10.510.0):
// personal ratings/notes capped at
// 2000 entries (one per app), stated
// nowhere. Cap is 10000 now (matches
// PersonalNotesStore) and the
// ratings summary card states it.
// Plain fun.
internal fun ratingsCapText(): String {
    return "评分和笔记一共最多存 10000 条" +
        "（一个 App 一条），满了再给新 App " +
        "存会存不上、也不会挤掉旧的；" +
        "改已有的一条不受影响。"
}

// fav-group-count-200 (v10.512.0):
// favorite groups capped at 50 while
// favorites hold 20000 and one group
// holds 10000, stated at none of the
// three create entries. Cap is 200
// now (matches FavoriteGroups) and
// every create entry states the
// current count plus the cap.
// Plain fun.
internal fun favoriteGroupCapText(
    count: Int,
): String {
    return "现在有 " + count.toString() +
        " 个分组，最多建 200 个，满了再建" +
        "会建不上、也不会挤掉旧的。"
}

// saved-search-cap-200 (v10.513.0):
// saved searches capped at 50 while
// subscriptions hold 1000 and groups
// hold 200, stated in neither the
// save dialog nor the manager. Cap
// is 200 now (matches SavedSearches)
// and both dialogs state the
// current count plus the cap.
// Plain fun.
internal fun savedSearchCapText(
    count: Int,
): String {
    return "现在存了 " + count.toString() +
        " 个保存的搜索，最多存 200 个，" +
        "满了再存新的会存不上、也不会" +
        "挤掉旧的。"
}

// inbox already counts unread per kind and
// can mark one kind read, but the center
// only showed the total and marked all.
// Split line + per-kind button/feedback
// text here, plain branches, no wrapper
// helpers; zero unread returns null.
internal fun inboxUnreadKindsText(
    updateCount: Int,
    downloadCount: Int,
    catalogCount: Int,
): String? {
    if (updateCount <= 0 && downloadCount <= 0 &&
        catalogCount <= 0
    ) {
        return null
    }
    var text = "未读里："
    var first = true
    if (updateCount > 0) {
        text += "应用更新 " + updateCount.toString() + " 条"
        first = false
    }
    if (downloadCount > 0) {
        if (!first) {
            text += " · "
        }
        text += "下载完成 " + downloadCount.toString() + " 条"
        first = false
    }
    if (catalogCount > 0) {
        if (!first) {
            text += " · "
        }
        text += "目录变更 " + catalogCount.toString() + " 条"
    }
    return text + "。"
}

internal fun inboxMarkKindReadButtonText(
    kindLabel: String,
    count: Int,
): String {
    return "只标" + kindLabel + "已读（" +
        count.toString() + "）"
}

internal fun inboxMarkKindReadFeedbackText(
    kindLabel: String,
    flipped: Int,
): String {
    if (flipped <= 0) {
        return "没有标成，" + kindLabel +
            "已经没有未读了。"
    }
    return "已把" + kindLabel + "标已读 " +
        flipped.toString() +
        " 条，其它类的未读没动。"
}

// changelog-notes-split (v10.412.0): the
// changelog page never said how many of
// the new versions actually carry release
// notes, so expand-all opened a pile of
// placeholder cards. Split line + the
// expand-only-noted button/feedback text
// here, plain branches, no wrappers.
internal fun changelogNotesSplitText(
    total: Int,
    withNotes: Int,
): String {
    val withoutNotes = total - withNotes
    if (withoutNotes <= 0) {
        return "这 " + total.toString() +
            " 个新版作者都写了更新说明，" +
            "全部展开就能一页看完。"
    }
    if (withNotes <= 0) {
        return "这 " + total.toString() +
            " 个新版作者都没写更新说明，" +
            "展开也只有一句提示，" +
            "进详情能看版本历史和官方发布页。"
    }
    return "这 " + total.toString() +
        " 个新版里，" + withNotes.toString() +
        " 个写了更新说明，" +
        withoutNotes.toString() +
        " 个作者没写，展开也只有一句提示。"
}

internal fun changelogExpandNotedButtonText(
    withNotes: Int,
): String {
    return "只展开有说明的（" +
        withNotes.toString() + "）"
}

internal fun changelogExpandNotedFeedbackText(
    withNotes: Int,
    withoutNotes: Int,
): String {
    return "已展开 " + withNotes.toString() +
        " 个有说明的，" +
        withoutNotes.toString() +
        " 个没写的没展开。"
}

// fav-ungrouped-share (v10.413.0): the
// favorites-share group card listed every
// real group with copy/share, but the
// ungrouped favorites had no row even
// though shareTextForGroup(null) already
// builds exactly that list. Copy feedback
// text here, plain concatenation.
internal fun favUngroupedCopyFeedbackText(
    count: Int,
): String {
    return "已复制未分组收藏的清单（" +
        count.toString() +
        " 个），粘贴给朋友就能导入。"
}

// detail-history-size-trend (v10.414.0): one
// honest size-trend line for the detail
// version-history card. The current size is
// the catalog apkSize; the baseline is the
// earliest history entry that carries both
// a size and a parseable date, named in the
// line so the comparison can be checked
// against the rows below. No current size
// or no such baseline returns null and the
// row simply does not show. Plain
// concatenation, no wrapper helpers.
internal fun historySizeTrendText(
    currentBytes: Long,
    history: List<HistoryEntry>,
    recentOnly: Boolean,
): String? {
    if (currentBytes <= 0L) {
        return null
    }
    var baseVersion: String? = null
    var baseBytes = 0L
    var baseDay = 0L
    for (entry in history) {
        if (entry.apkSize <= 0L) {
            continue
        }
        val day = catalogEpochDayEntry(entry.publishedAt)
        if (day == null) {
            continue
        }
        if (baseVersion == null || day < baseDay) {
            baseVersion = entry.version
            baseBytes = entry.apkSize
            baseDay = day
        }
    }
    val version = baseVersion
    if (version == null || baseBytes <= 0L) {
        return null
    }
    var text = "包体积："
    if (recentOnly) {
        text += "按目录里最近几条算，"
    }
    text += "现在 " + formatSizeEntry(currentBytes) +
        "，比最早一条有大小记录的 " + version +
        " 版（" + formatSizeEntry(baseBytes) + "）"
    if (currentBytes == baseBytes) {
        text += "一样大。"
        return text
    }
    val diff = if (currentBytes > baseBytes) {
        currentBytes - baseBytes
    } else {
        baseBytes - currentBytes
    }
    val percent = (diff * 100L + baseBytes / 2L) / baseBytes
    text += if (currentBytes > baseBytes) {
        "大了 "
    } else {
        "小了 "
    }
    text += formatSizeEntry(diff)
    if (percent >= 1L) {
        text += "（约 " + percent.toString() + "%）"
    }
    text += "。"
    return text
}

// compare-digest (v10.415.0): one honest
// digest line per side for the compare
// table. External entries never count as
// missing a digest (they are not
// downloaded in-store); an in-store app
// with no digest from the source says so
// plainly, never as a fault. Plain
// branches, no wrapper helpers.
internal fun compareDigestText(
    isExternal: Boolean,
    hasDigest: Boolean,
): String {
    if (isExternal) {
        return "官方外链，不在店内下"
    }
    if (hasDigest) {
        return "目录有记录，下完能核对"
    }
    return "官方没提供，装前核对包名与签名"
}

// compare-win-names (v10.431.0): the
// compare verdict only counted wins;
// name the winning rows per side, in
// table order, from the same rows the
// counts came from. A side with no
// wins says so; the rest count is
// total rows minus both win counts
// (tied, unknown, or not judged).
// Plain branches, no wrapper helpers.
internal fun compareWinNamesText(
    leftName: String,
    leftLabels: List<String>,
    rightName: String,
    rightLabels: List<String>,
    restCount: Int,
): String {
    val sb = StringBuilder()
    if (leftLabels.isEmptyEntry()) {
        sb.appendEntry(leftName)
        sb.appendEntry(" 没有占优项。")
    } else {
        sb.appendEntry(leftName)
        sb.appendEntry(" 占优的是：")
        for (i in leftLabels.indicesEntry()) {
            if (i > 0) {
                sb.appendEntry("、")
            }
            sb.appendEntry(leftLabels[i])
        }
        sb.appendEntry("。")
    }
    if (rightLabels.isEmptyEntry()) {
        sb.appendEntry(rightName)
        sb.appendEntry(" 没有占优项。")
    } else {
        sb.appendEntry(rightName)
        sb.appendEntry(" 占优的是：")
        for (i in rightLabels.indicesEntry()) {
            if (i > 0) {
                sb.appendEntry("、")
            }
            sb.appendEntry(rightLabels[i])
        }
        sb.appendEntry("。")
    }
    if (restCount > 0) {
        sb.appendEntry("其余 ")
        sb.appendEntry(restCount.toString())
        sb.appendEntry(
            " 项没分出高下（两边一样、" +
                "目录没数据，或本来就不判高下）。"
        )
    }
    return sb.toStringEntry()
}

// installed-update-split (v10.416.0):
// the installed page header used to say
// "no new versions" whenever the waiting
// count was zero, even when updates the
// user ignored were sitting there. Split
// the same installed list three ways:
// waiting, ignored, already latest. The
// three counts are mutually exclusive
// and sum to the installed total; a zero
// class is simply not mentioned. Plain
// branches, no wrapper helpers.
internal fun installedUpdateSplitText(
    total: Int,
    updateCount: Int,
    ignoredCount: Int,
): String {
    if (updateCount == 0 && ignoredCount == 0) {
        return "暂时都没有新版，" + total +
            " 个都是最新。"
    }
    var text = ""
    if (updateCount > 0) {
        text += "其中 " + updateCount +
            " 个有新版。"
    }
    if (ignoredCount > 0) {
        text += if (updateCount > 0) {
            "另有 "
        } else {
            "没有等着更新的，但有 "
        }
        text += ignoredCount.toString() +
            " 个有新版但你忽略了，" +
            "不取消忽略就不会提醒。"
    }
    val latest = total - updateCount - ignoredCount
    if (latest > 0) {
        text += "其余 " + latest +
            " 个已是最新。"
    }
    return text
}

// search-result-split (v10.417.0):
// the search page only said how many
// results were found, not how many are
// already installed, how many missing
// ones can download in-store, and how
// many missing ones are official-link
// only. The three counts are mutually
// exclusive and sum to the result
// total; a zero class is not mentioned,
// and when nothing is installed and
// nothing is external there is nothing
// to warn about, so return empty and
// the line is not shown. Plain
// branches, no wrapper helpers.
internal fun searchResultSplitText(
    installed: Int,
    inStoreMissing: Int,
    externalMissing: Int,
): String {
    if (installed == 0 && externalMissing == 0) {
        return ""
    }
    var text = "这批结果里 "
    var first = true
    if (installed > 0) {
        text += installed.toString() + " 个你已装"
        first = false
    }
    if (inStoreMissing > 0) {
        if (!first) {
            text += "，"
        }
        text += inStoreMissing.toString() +
            " 个没装、能在店内下"
        first = false
    }
    if (externalMissing > 0) {
        if (!first) {
            text += "，"
        }
        text += externalMissing.toString() +
            " 个没装是官方外链，要去官方页下"
    }
    text += "。"
    return text
}

// starred-download-confirm (v10.418.0):
// the starred shelf batch download was
// the only batch download that queued
// everything on one tap with no count
// or size shown first. The confirm
// words come from the same pass that
// builds the target list: target +
// already-downloading + installed +
// external sum to the shelf total, and
// apps with no catalog size are named
// as not counted in the size total,
// never priced as zero. Plain
// branches, no wrapper helpers.
internal fun starredDownloadConfirmText(
    count: Int,
    sizeText: String,
    unknownSize: Int,
    active: Int,
    installed: Int,
    external: Int,
): String {
    var text = "下载 " + count.toString() +
        " 个星标了还没装的，总大小约 " +
        sizeText + "。"
    if (unknownSize > 0) {
        text += "其中 " + unknownSize.toString() +
            " 个目录没标大小，没算进这个总数，实际会更大。"
    }
    if (installed > 0) {
        text += "已装的 " + installed.toString() +
            " 个不动；"
    }
    if (external > 0) {
        text += "官方外链 " + external.toString() +
            " 个不在店内下，要去官方页；"
    }
    if (active > 0) {
        text += "另有 " + active.toString() +
            " 个已在下载或排队，不会重复排；"
    }
    text += "下载走和逐个下载同一条路，" +
        "流量计划拦下的会在下载队列里写明原因。"
    return text
}

internal fun starredDownloadConfirmButtonText(
    count: Int,
): String {
    return "下载 " + count.toString() + " 个"
}

// recent-clear-confirm (v10.419.0):
// the home recently-viewed clear was
// one tap with no confirm and no
// feedback, and it clears the whole
// stored list while the home section
// shows only part of it. The confirm
// words name the stored count that
// will really be cleared and say the
// unshown remainder goes too.
// recent-viewed-50 (v10.500.0): the
// unshown part is split into not yet
// expanded vs no longer in the
// catalog, from the same three
// counts. Plain branches, no
// wrapper helpers.
internal fun recentClearConfirmText(
    stored: Int,
    shown: Int,
    resolved: Int,
): String {
    var text = "最近看过名单一共记了 " +
        stored.toString() +
        " 个，清掉之后找不回来。"
    if (resolved > shown) {
        text += "首页眼前摆了最近 " +
            shown.toString() +
            " 个，还没展开的 " +
            (resolved - shown).toString() +
            " 个也会一起清掉。"
    }
    if (stored > resolved) {
        text += "另有 " +
            (stored - resolved).toString() +
            " 个已不在目录里、没摆出来，" +
            "也会一起清掉。"
    }
    text += "收藏、已装的 App 和下载记录" +
        "都不动；之后再看 App，" +
        "会从头重新记。"
    return text
}

// recent-viewed-50 (v10.500.0): the
// home section used to resolve only
// the newest five and title itself
// with that five, while the store
// kept ten and evicted silently.
// Title, hint and expand words all
// read the same stored / resolved /
// expanded counts; the 50 cap here
// matches RecentlyViewedStore.
internal fun recentViewedTitleText(
    stored: Int,
    resolved: Int,
    expanded: Boolean,
): String {
    if (resolved > 5 && !expanded) {
        return "最近看过 · 前 5 个（共记 " +
            stored.toString() + " 个）"
    }
    return "最近看过 · 共记 " +
        stored.toString() + " 个"
}

internal fun recentViewedHintText(
    recordHistory: Boolean,
    missingCatalog: Int,
): String {
    var text = if (recordHistory) {
        "最多记 50 个，满了最旧的" +
            "会被挤掉。"
    } else {
        "已暂停记录：新看的 App 不再记，" +
            "下面是以前记的旧记录；" +
            "去设置里打开「记录搜索词和" +
            "最近看过」就恢复记。"
    }
    if (missingCatalog > 0) {
        text += "另有 " +
            missingCatalog.toString() +
            " 个已不在目录里，没摆出来。"
    }
    return text
}

internal fun recentViewedExpandText(
    resolved: Int,
    expanded: Boolean,
): String {
    if (expanded) {
        return "收起，只看最近 5 个"
    }
    return "展开全部 " + resolved.toString() + " 个"
}

internal fun recentClearConfirmButtonText(
    stored: Int,
): String {
    return "清空 " + stored.toString() + " 个"
}

internal fun recentClearFeedbackText(
    stored: Int,
): String {
    return "已清空最近看过的 " +
        stored.toString() + " 个。"
}

// search-history-guard (v10.483.0):
// the search page history chips were
// the last unguarded list of their
// family: clear was one tap with no
// confirm and no feedback, the
// 12-word cap that evicts the oldest
// was never stated, and pausing
// recording in settings (v10.467.0)
// left this page showing old words
// with no word that recording is
// paused. Plain branches, no
// wrapper helpers. The cap number
// matches SearchHistoryStore.
internal fun searchHistoryTitleText(
    count: Int,
): String {
    return "最近搜过 · " + count.toString() + " 个"
}

internal fun searchHistoryHintText(
    recordHistory: Boolean,
): String {
    if (recordHistory) {
        return "最多记 12 个，满了最旧的" +
            "会被挤掉；点词直接搜，" +
            "点叉删单个。"
    }
    return "已暂停记录：新搜的词不再记，" +
        "下面是以前记的旧词；去设置里" +
        "打开「记录搜索词和最近看过」" +
        "就恢复记，关着期间的不补记。"
}

internal fun searchHistoryPausedEmptyText(): String {
    return "已暂停记录，所以这里没有" +
        "最近搜过；去设置里打开" +
        "「记录搜索词和最近看过」" +
        "就恢复记，关着期间的不补记。"
}

internal fun searchHistoryClearConfirmText(
    count: Int,
    recordHistory: Boolean,
): String {
    var text = "最近搜过一共记了 " +
        count.toString() +
        " 个，清掉之后找不回来。" +
        "收藏、最近看过和下载记录" +
        "都不动；"
    text += if (recordHistory) {
        "之后再搜，会从头重新记。"
    } else {
        "现在暂停记录，清完也不会" +
            "记新的，要去设置里打开" +
            "「记录搜索词和最近看过」" +
            "才恢复记。"
    }
    return text
}

internal fun searchHistoryClearConfirmButtonText(
    count: Int,
): String {
    return "清空 " + count.toString() + " 个"
}

internal fun searchHistoryRemovedFeedbackText(
    word: String,
    remaining: Int,
): String {
    var text = "已删掉搜索记录「" + word + "」"
    text += if (remaining > 0) {
        "，还剩 " + remaining.toString() + " 个。"
    } else {
        "，最近搜过现在空了。"
    }
    return text
}

internal fun searchHistoryClearedFeedbackText(
    count: Int,
): String {
    return "已清空 " + count.toString() +
        " 个搜索记录，收藏、最近看过" +
        "和下载记录都没动。"
}

// health-issue-breakdown (v10.420.0):
// the health header split only four
// of the seven issue groups the
// checker can find (many-permissions,
// size-mismatch and low-quality were
// missing), and its wording put the
// issue-item total next to per-group
// app counts as if they added up.
// This words all seven groups, zero
// groups omitted, and says plainly
// one app can sit in several groups.
// Plain branches, no wrappers.
internal fun healthIssueBreakdownText(
    checked: Int,
    issueCount: Int,
    update: Int,
    stale: Int,
    highRisk: Int,
    manyPerm: Int,
    oversized: Int,
    sizeMismatch: Int,
    lowQuality: Int,
): String {
    if (issueCount <= 0) {
        return "体检了 " + checked.toString() +
            " 个已装 App，没发现问题项。"
    }
    var text = "体检了 " + checked.toString() +
        " 个已装 App，共发现 " +
        issueCount.toString() +
        " 项问题，按类看" +
        "（一个 App 可能占好几类）："
    var first = true
    if (update > 0) {
        text += "有新版 " + update.toString() + " 个"
        first = false
    }
    if (stale > 0) {
        if (!first) text += "、"
        text += "可能停更 " + stale.toString() + " 个"
        first = false
    }
    if (highRisk > 0) {
        if (!first) text += "、"
        text += "高风险权限 " +
            highRisk.toString() + " 个"
        first = false
    }
    if (manyPerm > 0) {
        if (!first) text += "、"
        text += "权限偏多 " +
            manyPerm.toString() + " 个"
        first = false
    }
    if (oversized > 0) {
        if (!first) text += "、"
        text += "体积异常 " +
            oversized.toString() + " 个"
        first = false
    }
    if (sizeMismatch > 0) {
        if (!first) text += "、"
        text += "体积和目录对不上 " +
            sizeMismatch.toString() + " 个"
        first = false
    }
    if (lowQuality > 0) {
        if (!first) text += "、"
        text += "目录质量分偏低 " +
            lowQuality.toString() + " 个"
    }
    text += "。"
    return text
}

// category-trend-180 (v10.421.0):
// CategoryTrend always counted six
// release-age buckets, but the depth
// page showed only five (the 180-day
// bucket was computed and never
// displayed), and the first buckets
// are cumulative (30 inside 90 inside
// 180 inside a year) while the old
// wording listed them side by side
// as if they added up. This words
// all six and says plainly which
// three add up to the category total.
// Plain branches, no wrappers.
internal fun categoryTrendCountsText(
    last30: Int,
    last90: Int,
    last180: Int,
    last365: Int,
    older: Int,
    unknown: Int,
): String {
    var text = "近 30 天发版 " + last30.toString() +
        " 个 · 近 90 天 " + last90.toString() +
        " 个 · 近 180 天 " + last180.toString() +
        " 个 · 近一年 " + last365.toString() +
        " 个 · 超过一年 " + older.toString() + " 个"
    if (unknown > 0) {
        text += " · 发布时间未知 " +
            unknown.toString() + " 个"
    }
    text += "。前四档是累计数，短的含在长的里，" +
        "不能加起来；"
    if (unknown > 0) {
        text += "近一年、超过一年、发布时间未知" +
            "三档加起来正好是这个分类的总数。"
    } else {
        text += "近一年和超过一年两档加起来" +
            "正好是这个分类的总数。"
    }
    return text
}

// storage-header-breakdown (v10.422.0):
// StorageUsage.totalBytes is cache +
// offline packages + partials +
// catalog cache + log + records, but
// the storage page header only named
// cache, offline and records, so the
// named parts never added up to the
// total (the catalog cache alone is
// usually megabytes). This words all
// six non-overlapping parts, omits
// zero parts (formatSize would call
// them unknown size), and says which
// parts the one-tap clean actually
// frees. Plain branches, no wrappers.
internal fun storageHeaderBreakdownText(
    cacheBytes: Long,
    offlinePackageBytes: Long,
    partialBytes: Long,
    catalogCacheBytes: Long,
    logBytes: Long,
    recordsBytes: Long,
    cleanableBytes: Long,
): String {
    var text = ""
    if (cacheBytes > 0) {
        text += "缓存（图标截图和其他缓存）" +
            formatSizeEntry(cacheBytes)
    }
    if (offlinePackageBytes > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "完整离线包 " +
            formatSizeEntry(offlinePackageBytes)
    }
    if (partialBytes > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "没下完的半成品 " +
            formatSizeEntry(partialBytes)
    }
    if (catalogCacheBytes > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "目录缓存 " +
            formatSizeEntry(catalogCacheBytes)
    }
    if (logBytes > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "调试日志 " + formatSizeEntry(logBytes)
    }
    if (recordsBytes > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "本地记录 " + formatSizeEntry(recordsBytes)
    }
    if (text.isEmpty()) {
        return "现在没测到商店占用，" +
            "也没有可一键清理的。"
    }
    text += "，这几项加起来就是上面的总数。"
    if (cleanableBytes > 0) {
        text += "一键清理能释放约 " +
            formatSizeEntry(cleanableBytes) +
            "（缓存、完整离线包、半成品和日志；" +
            "目录缓存和本地记录不动）。"
    } else {
        text += "一键清理现在没有可释放的" +
            "（目录缓存和本地记录不会被一键清理动）。"
    }
    return text
}

// offline-header-breakdown (v10.423.0):
// The offline packages header only said
// the total count and bytes, while the
// clean/install buttons below each carry
// their own overlapping count (clean
// partial and clean installed both skip
// active downloads), so the button
// numbers never added up to the total
// and nothing said which kind of package
// holds the space. The page already
// partitions every package into five
// mutually exclusive kinds for the
// install-missing batch (installable /
// already installed / partial / orphan /
// still downloading); this words that
// same partition with per-kind bytes in
// the header. Zero kinds are omitted.
// Plain branches, no wrappers.
internal fun offlineHeaderBreakdownText(
    installableCount: Int,
    installableBytes: Long,
    installedCount: Int,
    installedBytes: Long,
    partialCount: Int,
    partialBytes: Long,
    orphanCount: Int,
    orphanBytes: Long,
    activeCount: Int,
    activeBytes: Long,
): String {
    var text = ""
    if (installableCount > 0) {
        text += "还没装的完整包 " + installableCount +
            " 个（占 " + formatSizeEntry(installableBytes) +
            "，能逐个装）"
    }
    if (installedCount > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "已经装好的完整包 " + installedCount +
            " 个（占 " + formatSizeEntry(installedBytes) + "）"
    }
    if (partialCount > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "没下完的包 " + partialCount +
            " 个（占 " + formatSizeEntry(partialBytes) + "）"
    }
    if (orphanCount > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "目录里找不到的完整包 " + orphanCount +
            " 个（占 " + formatSizeEntry(orphanBytes) + "）"
    }
    if (activeCount > 0) {
        if (text.isNotEmpty()) text += " · "
        text += "正在下载流程里的完整包 " + activeCount +
            " 个（占 " + formatSizeEntry(activeBytes) + "）"
    }
    if (text.isEmpty()) {
        return "现在没有离线安装包。"
    }
    text += "，这几类加起来就是上面的总数和总占用。" +
        "下面按钮上的数各有各的口径（比如清理时" +
        "不碰正在下载的），和这里对不上是正常的。"
    return text
}

// records-clear-succeeded (v10.424.0):
// The records page could clear only the
// failures (v10.299.0) or everything, so
// keeping just the failures for retry
// meant deleting successes one by one.
// The mirror clear now exists in the data
// layer; both one-kind clears report the
// count the data layer really removed,
// not the pre-tap estimate, and say so
// plainly when nothing went. Plain
// branches, no wrappers.
internal fun recordsClearSucceededFeedbackText(
    removed: Int,
    keptFailed: Int,
): String {
    if (removed <= 0) {
        return "没有可清的下成记录，一条没删。"
    }
    return "已清掉下成的记录 " + removed +
        " 条，没下成的 " + keptFailed + " 条还留着。"
}

internal fun recordsClearFailedFeedbackText(
    removed: Int,
    keptOk: Int,
): String {
    if (removed <= 0) {
        return "没有可清的没下成记录，一条没删。"
    }
    return "已清掉没下成的记录 " + removed +
        " 条，成功的 " + keptOk + " 条还留着。"
}

// detail-recommend-hide (v10.425.0):
// Hiding a recommendation lived only on
// the recommend page cards (v10.372.0),
// so deciding in the detail page meant
// going back to find the card, and a
// hidden app opened from search showed
// no sign of being hidden. The detail
// hero now carries the same action on
// the same hiddenRecommendIds set:
// button words follow the one fact of
// membership, feedback says plainly
// what hiding does and does not touch,
// and restoring only promises the app
// may come back, never that it will.
// Plain branches, no wrappers.
internal fun detailRecommendHideButtonText(
    hidden: Boolean,
): String {
    if (hidden) {
        return "已隐藏推荐，恢复它"
    }
    return "不感兴趣，不再推荐这个"
}

internal fun detailRecommendHideFeedbackText(
    hiddenAfter: Boolean,
): String {
    if (hiddenAfter) {
        return "已隐藏推荐：首页推荐条和" +
            "为你推荐页都不会再推它，" +
            "收藏、评分和已装状态不动。" +
            "点上面的按钮能恢复。"
    }
    return "已恢复推荐：它可能重新出现" +
        "在首页推荐条和为你推荐页里。"
}

// home-hide-all (v10.426.0):
// Showing every hidden home section
// again has been one tap since
// v10.296.0, but hiding them all
// meant flipping twenty switches
// one by one. The header card now
// carries the mirror action with a
// confirm first: counts come from
// the same visible/total the header
// shows (visible + hidden = total),
// the arranged order is kept, fixed
// home items stay, and coming back
// is the existing show-all button.
// Plain branches, no wrappers.
internal fun homeHideAllButtonText(
    visibleCount: Int,
): String {
    return "全部隐藏（现在显示 " +
        visibleCount.toString() + " 个）"
}

internal fun homeHideAllConfirmText(
    visibleCount: Int,
    totalCount: Int,
): String {
    val hiddenCount = totalCount - visibleCount
    var text = "现在首页显示 " +
        visibleCount.toString() + " 个区块"
    if (hiddenCount > 0) {
        text += "，藏着 " +
            hiddenCount.toString() + " 个"
    } else {
        text += "，没有藏着的区块"
    }
    text += "。确认后显示的 " +
        visibleCount.toString() +
        " 个全部藏起来，首页只剩" +
        "目录状态等固定项；" +
        "自己排的顺序保留不动。" +
        "想回来点「全部显示」，" +
        "或者逐个打开开关就行。"
    return text
}

internal fun homeHideAllFeedbackText(
    hiddenNow: Int,
    stillVisible: Int,
): String {
    if (stillVisible > 0) {
        return "已隐藏 " +
            hiddenNow.toString() +
            " 个区块，还显示 " +
            stillVisible.toString() +
            " 个；顺序没动，" +
            "点「全部显示」能全回来。"
    }
    return "已全部隐藏 " +
        hiddenNow.toString() +
        " 个区块，首页只剩固定项；" +
        "顺序没动，点「全部显示」" +
        "能全回来。"
}

// detail-favorite-tag (v10.427.0):
// favorite tags could only be set
// from the favorites list row, so
// tagging the app you are looking
// at meant leaving the detail page
// and hunting the row down. The
// detail hero now carries the same
// tag editor the favorites page
// uses (same setFavoriteTags road,
// same clean caps: at most 6 tags,
// 12 chars each, deduped). Saving
// a non-empty tag set on an app
// that is not favorited yet also
// favorites it, like putting it in
// a group; clearing the tags keeps
// the favorite and the group. The
// feedback words the tags read
// back after saving, so what was
// trimmed by the caps is reported
// as it really landed. Plain
// branches, no wrappers.
internal fun detailTagButtonText(
    tags: List<String>,
): String {
    if (tags.isEmpty()) {
        return "给收藏打标签"
    }
    var text = "标签："
    var first = true
    for (tag in tags) {
        if (!first) {
            text += "、"
        }
        first = false
        text += tag
    }
    text += "（点开改）"
    return text
}

internal fun detailTagDialogText(
    wasFavorited: Boolean,
): String {
    var text = "用逗号或空格分开，最多 12 个，" +
        "每个最多 20 个字。" +
        "比如：常用、待试、影音。" +
        "清空保存就是去掉全部标签，"
    if (wasFavorited) {
        text += "收藏和分组不动。"
    } else {
        text += "打上标签会顺带把这个 App " +
            "收藏起来，收藏夹里就能按标签找它。"
    }
    return text
}

internal fun detailTagFeedbackText(
    tags: List<String>,
    autoFavorited: Boolean,
): String {
    if (tags.isEmpty()) {
        return "标签已去掉，收藏还留着。"
    }
    var text = "标签已保存："
    var first = true
    for (tag in tags) {
        if (!first) {
            text += "、"
        }
        first = false
        text += tag
    }
    text += "（共 " + tags.size.toString() +
        " 个），去「我的收藏」能按标签找。"
    if (autoFavorited) {
        text += "这个 App 也顺带收藏了。"
    }
    return text
}

// detail-ignore-update (v10.428.0):
// skipping an update lived only on
// the updates page rows, so deciding
// in the detail page meant going
// back to find the row, and an
// ignored app opened from search
// showed the fact but no way back.
// The detail hero now carries the
// same action on the same
// ignoredUpdates set, only while
// installed with a real update:
// button words follow the one fact
// of membership, feedback says
// plainly what ignoring does and
// does not touch, and restoring
// only returns it to the pending
// list, never auto-downloads.
// Plain branches, no wrappers.
internal fun detailIgnoreUpdateButtonText(
    ignored: Boolean,
): String {
    if (ignored) {
        return "已先不更新，恢复提醒"
    }
    return "这个新版先不更新"
}

internal fun detailIgnoreUpdateFeedbackText(
    ignoredAfter: Boolean,
): String {
    if (ignoredAfter) {
        return "已先不更新：更新页不再催" +
            "这个新版，收藏、评分和" +
            "已装状态不动。想更新时点" +
            "上面的按钮恢复提醒就行。"
    }
    return "已恢复提醒：它会回到更新页" +
        "的待更新名单里，不会自动下载。"
}

// ratings-restar (v10.442.0):
// changing stars lived only in the
// detail rating card, so re-scoring
// from the ratings list meant a
// detail round-trip. The list rows
// now carry the same five-star row;
// saving goes through the same
// saveRatingNote road with the note
// untouched. Plain branches, no
// wrappers.
internal fun ratingsRestarHintText(): String {
    return "点星直接改分，笔记不动"
}

internal fun ratingsRestarFeedbackText(
    name: String,
    oldStars: Int,
    newStars: Int,
): String {
    val sb = StringBuilder()
    if (oldStars <= 0) {
        sb.appendEntry("已给「")
    } else {
        sb.appendEntry("已把「")
    }
    sb.appendEntry(name)
    if (oldStars <= 0) {
        sb.appendEntry("」打 ")
    } else {
        sb.appendEntry("」改成 ")
    }
    sb.appendEntry(newStars)
    sb.appendEntry(" 星，笔记没动。")
    return sb.toStringEntry()
}

internal fun ratingsRestarFailedText(
    name: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(name)
    sb.appendEntry("」的星没存上，再试一次。")
    return sb.toStringEntry()
}

// non-catalog-uninstall (v10.443.0):
// apps the catalog does not carry
// could be opened, copied and sent
// to system settings from the
// installed list, but not uninstalled
// there, while catalog rows could.
// The row now carries the same
// uninstall road; the confirm words
// differ in one honest place: this
// app is not in the store, so it
// cannot be downloaded back here.
// Plain branches, no wrappers.
internal fun nonCatalogUninstallTitleText(
    label: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("卸载 ")
    sb.appendEntry(label)
    sb.appendEntry("？")
    return sb.toStringEntry()
}

internal fun nonCatalogUninstallConfirmText(
    label: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(label)
    sb.appendEntry("」不在商店目录里。点了「去卸载」")
    sb.appendEntry("会打开系统卸载界面，系统会再让你")
    sb.appendEntry("确认一次；确认后这个 App 和它的")
    sb.appendEntry("数据都会被删掉，商店里没有它，")
    sb.appendEntry("卸掉后不能在商店里下回来。")
    return sb.toStringEntry()
}

internal fun nonCatalogUninstallFailedText(
    label: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(label)
    sb.appendEntry("」没调起卸载，可以去系统设置里")
    sb.appendEntry("手动卸。")
    return sb.toStringEntry()
}

// detail-pin-shortcut (v10.444.0): the
// detail page can ask the launcher to
// pin this app to the home screen;
// tapping that icon lands back on this
// detail page. Code 0 = request sent
// (the launcher still asks the user,
// so never claim it is placed), 1 =
// launcher cannot pin, 2 = request
// failed. Plain branches, no wrappers.
internal fun detailPinShortcutFeedbackText(
    name: String,
    code: Int,
): String {
    val sb = StringBuilder()
    if (code == 0) {
        sb.appendEntry("已请启动器把「")
        sb.appendEntry(name)
        sb.appendEntry("」固定到桌面，按它弹的确认")
        sb.appendEntry("放好就行。以后点桌面上这个")
        sb.appendEntry("图标，直接进它的详情。")
    } else if (code == 1) {
        sb.appendEntry("这个启动器不支持一键固定。")
        sb.appendEntry("可以先收藏「")
        sb.appendEntry(name)
        sb.appendEntry("」，长按商店图标进「我的收藏」")
        sb.appendEntry("再点它。")
    } else {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry("」没固定成，再试一次。")
    }
    return sb.toStringEntry()
}

// storage-row-jump (v10.445.0): three
// storage rows have a management page
// of their own; the jump button says
// exactly where it lands. Partials are
// managed on the offline page, and the
// records row only promises the
// download-records page, never all
// local records. Rows without a page
// return null and show no button.
// Plain branches, no wrappers.
internal fun storageRowJumpButtonText(
    key: String,
): String? {
    if (key == "offline") {
        return "去离线安装包页细看"
    }
    if (key == "partials") {
        return "去离线安装包页看半成品"
    }
    if (key == "records") {
        return "去下载记录页细看"
    }
    return null
}

// inbox-changes-open (v10.446.0): the
// inbox row tail says where a tap
// lands before it is tapped. An app
// still in the catalog opens its
// detail; a whole-catalog change
// notice opens the changes center;
// an app no longer in the catalog
// says so up front instead of only
// in the after-tap feedback. Plain
// branches, no wrappers.
internal fun inboxRowOpenHintText(
    appName: String?,
    isCatalogChange: Boolean,
    appGone: Boolean,
): String {
    if (appName != null) {
        return " · 点开看 " + appName
    }
    if (appGone) {
        return " · 这个 App 已不在目录"
    }
    if (isCatalogChange) {
        return " · 点开看目录变更"
    }
    return ""
}

// depth-open-category (v10.447.0):
// the category-depth head card button
// names the exact category it opens,
// following the picked chip. Plain
// concatenation, no wrappers.
internal fun depthOpenCategoryButtonText(
    category: String,
): String {
    return "去逛" + category + "分类"
}

/**
 * Category depth boards (v10.490.0):
 * title, more-button, cap note and
 * collapse words for seeing past the
 * first eight ranks. Shown, next and
 * eligible counts all come from the
 * same board the rows come from.
 */
internal fun depthBoardTitleText(
    title: String,
    shownCount: Int,
    eligibleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry(title)
    if (eligibleCount > shownCount) {
        sb.appendEntry(" · 前 ")
        sb.appendEntry(shownCount)
        sb.appendEntry(" 名（共 ")
        sb.appendEntry(eligibleCount)
        sb.appendEntry(" 个可上榜）")
    } else {
        sb.appendEntry(" · 共 ")
        sb.appendEntry(eligibleCount)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun depthBoardMoreButtonText(
    nextCount: Int,
    shownCount: Int,
    eligibleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("再看 ")
    sb.appendEntry(nextCount)
    sb.appendEntry(" 名（已看 ")
    sb.appendEntry(shownCount)
    sb.appendEntry(" / 共 ")
    sb.appendEntry(eligibleCount)
    sb.appendEntry(" 个可上榜）")
    return sb.toStringEntry()
}

internal fun depthBoardCapNoteText(
    boardLimit: Int,
    eligibleCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("榜单只列前 ")
    sb.appendEntry(boardLimit)
    sb.appendEntry(" 名，这个分类共 ")
    sb.appendEntry(eligibleCount)
    sb.appendEntry(" 个可上榜，其余的去分类名单里逛。")
    return sb.toStringEntry()
}

internal fun depthBoardCollapseButtonText(): String {
    val sb = StringBuilder()
    sb.appendEntry("收起，只看前 8 名")
    return sb.toStringEntry()
}

// empty-go-home (v10.448.0): the
// download queue / offline packages /
// download records empty states all
// offer the same way out to the home
// tab. One plain function, three
// callers, no wrappers.
internal fun emptyGoHomeButtonText(): String {
    return "去首页逛逛"
}

// history-note-expand (v10.449.0):
// long version-history notes used to
// be cut at 300 chars with no way to
// read the rest in-store. One plain
// function for the expand/collapse
// button wording, no wrappers.
internal fun historyNoteExpandButtonText(
    expanded: Boolean,
): String {
    return if (expanded) {
        "收起这条说明"
    } else {
        "展开看完这条说明"
    }
}

// favorite-group-move (v10.450.0):
// favorite groups always carried a
// sortOrder the list sorts by, but the
// UI never offered a way to change it;
// groups stayed in creation order.
// Plain functions for the move buttons
// and the feedback line, no wrappers.
internal fun favoriteGroupMoveButtonText(
    forward: Boolean,
): String {
    return if (forward) {
        "往前挪"
    } else {
        "往后挪"
    }
}

internal fun favoriteGroupMoveFeedbackText(
    groupName: String,
    forward: Boolean,
    position: Int,
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(groupName)
    sb.appendEntry("」已")
    sb.appendEntry(
        if (forward) "往前" else "往后"
    )
    sb.appendEntry("挪，现在排第 ")
    sb.appendEntry(position)
    sb.appendEntry(" 个分组（一共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个）。")
    return sb.toStringEntry()
}

// batch-unignore (v10.451.0): batch
// manage could ignore a picked batch
// (v10.345.0) but restoring reminders
// was one-by-one or all on the updates
// tab. Plain functions for the restore
// button and feedback line, no wrappers.
// Counts come from the same selected
// list the button acts on: currently
// ignored picks + not-ignored picks =
// picked total.
internal fun batchUnignoreButtonText(
    selectedCount: Int,
    ignoredCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("勾选的恢复提醒（")
    if (selectedCount <= 0) {
        sb.appendEntry("先勾选）")
    } else if (ignoredCount <= 0) {
        sb.appendEntry("没有可恢复的）")
    } else {
        sb.appendEntry(ignoredCount)
        sb.appendEntry(" 个）")
    }
    return sb.toStringEntry()
}

internal fun batchUnignoreFeedbackText(
    restored: Int,
    notIgnoredCount: Int,
): String {
    val sb = StringBuilder()
    if (restored <= 0) {
        sb.appendEntry("勾选的没有被忽略的，")
        sb.appendEntry("没有改动。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已恢复 ")
    sb.appendEntry(restored)
    sb.appendEntry(" 个 App 的更新提醒，")
    sb.appendEntry("有新版时更新页会再催它们")
    if (notIgnoredCount > 0) {
        sb.appendEntry("；勾选里本来没被忽略的 ")
        sb.appendEntry(notIgnoredCount)
        sb.appendEntry(" 个没动")
    }
    sb.appendEntry("。没勾选的被忽略 App")
    sb.appendEntry("一个不碰，勾选还留着。")
    return sb.toStringEntry()
}

// single-sub-clear (v10.452.0):
// category/author subscriptions could
// be cleared in one tap, but single-app
// update subscriptions only had a
// per-row switch, and ones no longer in
// the catalog had no row at all. Plain
// functions for the clear button,
// confirm dialog and feedback line.
// Counts come from the same subscription
// set the button acts on: in-catalog +
// not-in-catalog = total, and the split
// is only claimed once the catalog has
// loaded.
internal fun singleSubClearButtonText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("清空单应用更新订阅（")
    sb.appendEntry(total)
    sb.appendEntry(" 个）")
    return sb.toStringEntry()
}

internal fun singleSubClearTitleText(): String {
    return "清空单应用更新订阅？"
}

internal fun singleSubClearDialogText(
    total: Int,
    inCatalog: Int,
    notInCatalog: Int,
    catalogLoaded: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("共 ")
    sb.appendEntry(total)
    sb.appendEntry(" 个单应用更新订阅会被取消")
    if (catalogLoaded && notInCatalog > 0) {
        sb.appendEntry("，其中目录里 ")
        sb.appendEntry(inCatalog)
        sb.appendEntry(" 个、目录里已经找不到的 ")
        sb.appendEntry(notInCatalog)
        sb.appendEntry(" 个")
    }
    sb.appendEntry("，之后这些 App 有新版不再")
    sb.appendEntry("单独提醒。分类与作者订阅、")
    sb.appendEntry("收藏、已装的 App 和忽略")
    sb.appendEntry("名单都不动。想恢复只能去")
    sb.appendEntry("每个 App 的详情页重新打开")
    sb.appendEntry("「更新提醒」。")
    return sb.toStringEntry()
}

internal fun singleSubClearFeedbackText(
    removed: Int,
): String {
    val sb = StringBuilder()
    if (removed <= 0) {
        sb.appendEntry("没有可取消的单应用")
        sb.appendEntry("更新订阅，没有改动。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已取消 ")
    sb.appendEntry(removed)
    sb.appendEntry(" 个单应用更新订阅，")
    sb.appendEntry("分类与作者订阅没动。")
    sb.appendEntry("想恢复去详情页逐个重新")
    sb.appendEntry("打开「更新提醒」。")
    return sb.toStringEntry()
}

// records-day-groups (v10.453.0):
// download records were one long
// newest-first list with a full date
// on every row; finding yesterday's
// download meant reading every date.
// Plain functions for the day bucket
// and the group header wording.
// Buckets are local calendar days:
// 0 today (future times from a fast
// clock count as today), 1 yesterday,
// 2 the rest of the last seven days,
// 3 earlier, 4 time not recorded
// (never dressed up as an old date).
internal fun recordsDayBucket(
    timeMillis: Long,
    nowMillis: Long,
): Int {
    if (timeMillis <= 0L) return 4
    val cal = Calendar.getInstance()
    cal.timeInMillis = nowMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val todayStart = cal.timeInMillis
    cal.timeInMillis = timeMillis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val dayStart = cal.timeInMillis
    val diffDays = Math.round(
        (todayStart - dayStart).toDouble() /
            86400000.0
    )
    return when {
        diffDays <= 0L -> 0
        diffDays == 1L -> 1
        diffDays <= 6L -> 2
        else -> 3
    }
}

internal fun recordsDayHeaderText(
    bucket: Int,
    count: Int,
    filtered: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry(
        when (bucket) {
            0 -> "今天"
            1 -> "昨天"
            2 -> "近一周"
            4 -> "时间没记清"
            else -> "更早"
        }
    )
    sb.appendEntry(" · ")
    if (filtered) {
        sb.appendEntry("筛出 ")
    } else {
        sb.appendEntry("共 ")
    }
    sb.appendEntry(count)
    sb.appendEntry(" 条")
    return sb.toStringEntry()
}

// ratings-unrated-installed
// (v10.454.0): the ratings page only
// listed apps already rated; apps
// installed on the phone but never
// rated had no list, so topping up
// ratings meant opening every detail
// page. Plain functions for the
// section wording. The total splits
// into no-record plus note-only,
// mutually exclusive, same list.
internal fun unratedInstalledTitleText(
    total: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已装还没评分 · ")
    sb.appendEntry(total)
    sb.appendEntry(" 个")
    return sb.toStringEntry()
}

internal fun unratedInstalledHintText(
    noRecord: Int,
    noteOnly: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("手机上装着、还没打星的都在这里：")
    sb.appendEntry(noRecord)
    sb.appendEntry(" 个完全没记录")
    if (noteOnly > 0) {
        sb.appendEntry("，")
        sb.appendEntry(noteOnly)
        sb.appendEntry(" 个只写了笔记还没打分")
    }
    sb.appendEntry(
        "。点星直接打分，点卡片进详情；" +
            "上面的搜索和星级筛选不管这一区。"
    )
    return sb.toStringEntry()
}

internal fun unratedInstalledRowSubText(
    category: String,
    installedVersion: String?,
    noteOnly: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry(category)
    if (installedVersion != null &&
        installedVersion.isNotBlankEntry()
    ) {
        sb.appendEntry(" · 已装 ")
        sb.appendEntry(installedVersion)
    }
    if (noteOnly) {
        sb.appendEntry(" · 只写了笔记，还没打分")
    }
    return sb.toStringEntry()
}

internal fun unratedInstalledMoreButtonText(
    total: Int,
    expanded: Boolean,
): String {
    val sb = StringBuilder()
    if (expanded) {
        sb.appendEntry("收起只看前 10 个")
    } else {
        sb.appendEntry("看全部 ")
        sb.appendEntry(total)
        sb.appendEntry(" 个")
    }
    return sb.toStringEntry()
}

internal fun unratedInstalledFeedbackText(
    name: String,
    stars: Int,
    remaining: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已给「")
    sb.appendEntry(name)
    sb.appendEntry("」打 ")
    sb.appendEntry(stars)
    sb.appendEntry(" 星")
    if (remaining > 0) {
        sb.appendEntry("，还剩 ")
        sb.appendEntry(remaining)
        sb.appendEntry(" 个已装还没评分。")
    } else {
        sb.appendEntry(
            "，已装的都打过分了。"
        )
    }
    return sb.toStringEntry()
}

internal fun unratedInstalledFailedText(
    name: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(name)
    sb.appendEntry("」的评分没存上，再试一次。")
    return sb.toStringEntry()
}

// changelog-row-ignore (v10.455.0):
// skipping one update on the
// aggregated changelog page meant
// expanding its notes first, then
// finding the button at the bottom
// of the expanded card. Plain
// functions for the row-level
// skip / restore button and its
// feedback. Ignoring only mutes
// the reminder; the row, its
// download button and its place
// in the list all stay.
internal fun changelogRowIgnoreButtonText(
    ignored: Boolean,
): String {
    return if (ignored) {
        "恢复提醒"
    } else {
        "这个先不更新"
    }
}

internal fun changelogRowIgnoreFeedbackText(
    name: String,
    nowIgnored: Boolean,
    activeRemaining: Int,
): String {
    val sb = StringBuilder()
    if (nowIgnored) {
        sb.appendEntry("已跳过「")
        sb.appendEntry(name)
        sb.appendEntry(
            "」的更新提醒，想更新时点行内" +
                "下载照样能手动更新。"
        )
    } else {
        sb.appendEntry("已恢复「")
        sb.appendEntry(name)
        sb.appendEntry("」的更新提醒。")
    }
    if (activeRemaining > 0) {
        sb.appendEntry("现在还有 ")
        sb.appendEntry(activeRemaining)
        sb.appendEntry(" 个没被忽略的待更新。")
    } else {
        sb.appendEntry(
            "现在没有没被忽略的待更新了。"
        )
    }
    return sb.toStringEntry()
}

// newly-log-cap-300 (v10.503.0): the
// newly-added log cap went 80 -> 300
// rows (one catalog batch often adds
// more than 80, and the tail of that
// batch used to vanish while the known
// baseline moved on). Plain function
// for the log page header: total rows
// remembered, the cap, and how many
// rows point at apps no longer in the
// catalog. An unloaded catalog never
// reports a gone count.
internal fun newlyLogHeaderText(
    total: Int,
    gone: Int,
    catalogLoaded: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("记着最近 ")
    sb.appendEntry(total)
    sb.appendEntry(
        " 条新收录（最多记 300 条，满了最旧的会被挤掉）"
    )
    if (catalogLoaded && gone > 0) {
        sb.appendEntry("，其中 ")
        sb.appendEntry(gone)
        sb.appendEntry(" 条已不在目录里")
    }
    sb.appendEntry("。")
    return sb.toStringEntry()
}

// traffic-cap-2000 (v10.504.0): the
// traffic log kept only the newest
// 500 entries and the stats header
// claimed a lifetime download
// count and total. Cap is 2000 now
// (matches DownloadTrafficStore)
// and the header says "keeping the
// newest N" plus the cap, from the
// same stored list. Plain functions.
internal fun trafficSummaryText(
    totalCount: Int,
    totalSize: String,
    wifiSize: String,
    mobileSize: String,
): String {
    return "记着最近 " + totalCount.toString() +
        " 次下载流量，一共 " + totalSize +
        "（最多记 2000 条，满了最旧的会被挤掉；" +
        "Wi-Fi " + wifiSize + "，移动数据 " +
        mobileSize + "）。"
}

internal fun trafficRecordsCountText(
    count: Int,
): String {
    return "记着最近 " + count.toString() +
        " 条流量记录。"
}

// newly-remove-one (v10.456.0): the
// newly-added log kept up to 80 rows
// with no way to drop one already
// seen; it only left when newer
// rows pushed it out. Plain
// functions for the row button and
// its feedback. Removing a row only
// deletes this local log line; the
// app, the catalog and the known-id
// baseline all stay, so it never
// counts as newly added again on
// the next refresh.
internal fun newlyRemoveButtonText(): String {
    return "看过了，移掉这条"
}

internal fun newlyRemoveFeedbackText(
    name: String,
    remaining: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已移掉「")
    sb.appendEntry(name)
    sb.appendEntry("」这条新收录记录。")
    if (remaining > 0) {
        sb.appendEntry("日志里还剩 ")
        sb.appendEntry(remaining)
        sb.appendEntry(" 条。")
    } else {
        sb.appendEntry(
            "日志已经空了，下次目录新增" +
                " App 时会再记在这里。"
        )
    }
    return sb.toStringEntry()
}

// starred-unstar-row (v10.457.0): the
// starred shelf only showed a star
// icon; unstarring meant opening
// the detail page, and repos with
// no catalog entry could only be
// unstarred on the GitHub website.
// Plain functions for the row
// button, its confirm dialog and
// the feedback. Unstarring only
// removes the GitHub star; the
// app, favorites, installed state
// and downloads all stay.
internal fun starredUnstarButtonText(
    busy: Boolean,
): String {
    return if (busy) {
        "正在取消…"
    } else {
        "取消星标"
    }
}

internal fun starredUnstarConfirmTitleText(
    name: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("取消「")
    sb.appendEntry(name)
    sb.appendEntry("」的星标？")
    return sb.toStringEntry()
}

internal fun starredUnstarConfirmText(
    repo: String,
    inCatalog: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会把 ")
    sb.appendEntry(repo)
    sb.appendEntry(
        " 从你的 GitHub 星标里拿掉。" +
            "只取消星标，收藏、已装和" +
            "下载都不动。"
    )
    if (inCatalog) {
        sb.appendEntry(
            "以后想再星标，去它的详情页" +
                "点「给它点星标」就行。"
        )
    } else {
        sb.appendEntry(
            "它不在店里目录中，以后想再" +
                "星标，要去 GitHub 网页点。"
        )
    }
    return sb.toStringEntry()
}

internal fun starredUnstarConfirmButtonText(): String {
    return "取消星标"
}

internal fun starredUnstarFeedbackText(
    name: String,
    remaining: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("已取消「")
    sb.appendEntry(name)
    sb.appendEntry("」的星标。")
    if (remaining > 0) {
        sb.appendEntry("货架上还剩 ")
        sb.appendEntry(remaining)
        sb.appendEntry(" 个星标。")
    } else {
        sb.appendEntry(
            "货架已经空了，去任意 App 的" +
                "详情页点「给它点星标」" +
                "就能再加。"
        )
    }
    return sb.toStringEntry()
}

internal fun starredUnstarOfflineText(): String {
    return "离线模式开着，没有取消星标。" +
        "去「我的 → 设置」关掉离线模式再取消。"
}

// queue-install-ready (v10.458.0):
// the download queue could only
// install ready rows one tap at a
// time; the offline packages page
// already installs one by one
// through the system installer.
// Plain functions for the queue
// button, its confirm dialog and
// the feedback. Only rows verified
// installed on return count as
// done; already-current rows never
// enter the batch because a cancel
// cannot be told from a reinstall.
internal fun queueInstallReadyButtonText(
    count: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("逐个安装待安装的（")
    sb.appendEntry(count)
    sb.appendEntry("）")
    return sb.toStringEntry()
}

internal fun queueInstallReadyConfirmText(
    count: Int,
    skipCurrent: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("会按队列顺序逐个安装 ")
    sb.appendEntry(count)
    sb.appendEntry(" 个待安装的 App，")
    sb.appendEntry("系统会逐个弹安装确认，")
    sb.appendEntry("装好一个自动弹下一个。")
    sb.appendEntry("在系统安装器里取消或")
    sb.appendEntry("没装成，就会停在这里，")
    sb.appendEntry("剩下的不动，之后想装")
    sb.appendEntry("再点一次就行。")
    sb.appendEntry("下载中、排队、校验中和")
    sb.appendEntry("没下成的都不动，")
    sb.appendEntry("新下完的也不进这一批。")
    if (skipCurrent > 0) {
        sb.appendEntry("已经是目录版本的 ")
        sb.appendEntry(skipCurrent)
        sb.appendEntry(" 个不进整批，")
        sb.appendEntry("想重装逐行点「安装」。")
    }
    return sb.toStringEntry()
}

internal fun queueInstallReadyFeedbackText(
    done: Int,
    remaining: Int,
): String {
    val sb = StringBuilder()
    if (remaining <= 0) {
        sb.appendEntry("逐个安装完了，")
        sb.appendEntry("这次装好了 ")
        sb.appendEntry(done)
        sb.appendEntry(" 个。")
    } else {
        sb.appendEntry("逐个安装停在这里：")
        sb.appendEntry("这次装好了 ")
        sb.appendEntry(done)
        sb.appendEntry(" 个，还有 ")
        sb.appendEntry(remaining)
        sb.appendEntry(" 个没装，留在队列里，")
        sb.appendEntry("想继续再点一次。")
    }
    return sb.toStringEntry()
}

internal fun queueInstallReadyNoPermissionText(
    opened: Boolean,
): String {
    return if (opened) {
        "还没允许 TuxunOpen 安装应用，" +
            "已打开系统设置，允许后回来" +
            "再点「逐个安装待安装的」。"
    } else {
        "还没允许 TuxunOpen 安装应用，" +
            "系统设置也没打开。请到系统" +
            "设置里允许 TuxunOpen 安装" +
            "应用，再回来装。"
    }
}

// ratings-note-edit-row (v10.459.0):
// the ratings page could re-star,
// clear one field or delete a row,
// but the note itself could only
// be edited on the detail page --
// and rows no longer in the catalog
// have no detail page at all.
// Plain functions for the row
// button, its dialog and the
// feedback. Saving keeps the stars
// exactly as stored; clearing the
// note of a note-only row removes
// the whole record, said up front.
internal fun ratingsNoteEditButtonText(
    hasNote: Boolean,
): String {
    return if (hasNote) "改笔记" else "写笔记"
}

internal fun ratingsNoteEditTitleText(
    hasNote: Boolean,
): String {
    return if (hasNote) "改笔记" else "写笔记"
}

internal fun ratingsNoteEditDialogText(
    name: String,
    rating: Int,
): String {
    val sb = StringBuilder()
    if (rating > 0) {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry("」的 ")
        sb.appendEntry(rating)
        sb.appendEntry(" 星评分不动，只改笔记。")
        sb.appendEntry("把笔记清空保存，")
        sb.appendEntry("这一行就只剩评分。")
    } else {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry("」还没打分，只写笔记。")
        sb.appendEntry("把笔记清空保存，")
        sb.appendEntry("整条记录会一起删掉。")
    }
    sb.appendEntry("最多 2000 字，")
    sb.appendEntry("只存在这台手机上。")
    return sb.toStringEntry()
}

internal fun ratingsNoteEditFeedbackText(
    name: String,
    result: Int,
): String {
    val sb = StringBuilder()
    when (result) {
        1 -> {
            sb.appendEntry("已保存「")
            sb.appendEntry(name)
            sb.appendEntry("」的笔记，评分没动。")
        }
        2 -> {
            sb.appendEntry("已清空「")
            sb.appendEntry(name)
            sb.appendEntry("」的笔记，它还没打分，")
            sb.appendEntry("整条记录一起没了。")
        }
        0 -> {
            sb.appendEntry("「")
            sb.appendEntry(name)
            sb.appendEntry("」这条评分已经不在了，")
            sb.appendEntry("笔记没存上。")
        }
        else -> {
            sb.appendEntry("笔记没存上，")
            sb.appendEntry("再点「改笔记」试一次，")
            sb.appendEntry("「")
            sb.appendEntry(name)
            sb.appendEntry("」原来的笔记还在。")
        }
    }
    return sb.toStringEntry()
}

// offline-delete-one-confirm
// (v10.460.0): every batch clean on
// the offline page asked first, but
// the per-row delete removed the
// file at once and reported success
// without looking at the result.
// Plain functions for its confirm
// dialog and the honest feedback:
// 1 really deleted, 0 already gone,
// -1 delete failed and the package
// is still there.
internal fun offlineDeleteOneTitleText(): String {
    return "删除这个安装包？"
}

internal fun offlineDeleteOneDialogText(
    name: String,
    versionLabel: String,
    sizeBytes: Long,
    partial: Boolean,
    inCatalog: Boolean,
): String {
    val sb = StringBuilder()
    sb.appendEntry("删掉「")
    sb.appendEntry(name)
    sb.appendEntry("」")
    if (versionLabel.isNotBlank()) {
        sb.appendEntry(" ")
        sb.appendEntry(versionLabel)
    }
    sb.appendEntry(" 的安装包（")
    sb.appendEntry(formatSize(sizeBytes))
    sb.appendEntry("）。")
    if (partial) {
        sb.appendEntry("这是没下完的那份，")
        sb.appendEntry("删了想装要重新下载。")
    } else if (!inCatalog) {
        sb.appendEntry("这个 App 已经不在目录里，")
        sb.appendEntry("删了以后店里也下不回来。")
    } else {
        sb.appendEntry("以后想装要重新下载。")
    }
    sb.appendEntry("只删缓存里的这个文件，")
    sb.appendEntry("已经装好的 App 本身和")
    sb.appendEntry("它的数据都不动，")
    sb.appendEntry("其它安装包也不动。")
    sb.appendEntry("删了找不回来。")
    return sb.toStringEntry()
}

internal fun offlineDeleteOneFeedbackText(
    name: String,
    result: Int,
    sizeBytes: Long,
): String {
    val sb = StringBuilder()
    when (result) {
        1 -> {
            sb.appendEntry("已删除「")
            sb.appendEntry(name)
            sb.appendEntry("」的安装包，腾出约 ")
            sb.appendEntry(formatSize(sizeBytes))
            sb.appendEntry("。")
        }
        0 -> {
            sb.appendEntry("「")
            sb.appendEntry(name)
            sb.appendEntry("」的安装包已经不在了，")
            sb.appendEntry("不用再删。")
        }
        else -> {
            sb.appendEntry("「")
            sb.appendEntry(name)
            sb.appendEntry("」的安装包没删掉，")
            sb.appendEntry("它还在名单里，")
            sb.appendEntry("可以再点一次删除。")
        }
    }
    return sb.toStringEntry()
}

// queue-pause-one (v10.461.0): the
// queue could only pause everything
// at once; pausing one big download
// meant stopping all of them or
// cancelling it and losing progress.
// Plain functions for the per-row
// pause/resume button and feedback.
internal fun queuePauseOneButtonText(
    paused: Boolean,
): String {
    return if (paused) {
        "继续这个"
    } else {
        "暂停这个"
    }
}

internal fun queuePauseOneFeedbackText(
    name: String,
    paused: Boolean,
    pausedAll: Boolean,
    ok: Boolean,
): String {
    val sb = StringBuilder()
    if (!ok) {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry("」已经不在下载中了，")
        sb.appendEntry("这次没有")
        if (paused) {
            sb.appendEntry("暂停")
        } else {
            sb.appendEntry("继续")
        }
        sb.appendEntry("它。")
        return sb.toStringEntry()
    }
    if (paused) {
        sb.appendEntry("已暂停「")
        sb.appendEntry(name)
        sb.appendEntry("」这一个，")
        sb.appendEntry("其它下载照常；")
        sb.appendEntry("已下好的部分留着，")
        sb.appendEntry("点「继续这个」")
        sb.appendEntry("从停下的地方接着下。")
        if (pausedAll) {
            sb.appendEntry("现在全部暂停也开着，")
            sb.appendEntry("点「继续全部」后")
            sb.appendEntry("这个仍单独暂停，")
            sb.appendEntry("要再点「继续这个」。")
        }
    } else {
        sb.appendEntry("「")
        sb.appendEntry(name)
        sb.appendEntry("」接着下载了。")
        if (pausedAll) {
            sb.appendEntry("不过全部暂停还开着，")
            sb.appendEntry("它要等点「继续全部」后")
            sb.appendEntry("才真正走。")
        }
    }
    return sb.toStringEntry()
}

// favorites-group-merge (v10.462.0):
// two favorite groups built for the
// same thing could only be merged by
// moving every app one by one and
// then deleting the empty group.
// Plain functions for the merge
// button, picker, confirm and
// feedback wording.
internal fun favoriteGroupMergeButtonText(): String {
    return "合并到…"
}

internal fun favoriteGroupMergePickTitleText(
    sourceName: String,
    sourceCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」组（")
    sb.appendEntry(sourceCount)
    sb.appendEntry(" 个）合并到哪个组？")
    return sb.toStringEntry()
}

internal fun favoriteGroupMergePickHintText(): String {
    val sb = StringBuilder()
    sb.appendEntry("点一个组先看确认：")
    sb.appendEntry("合并后这个组里的 App ")
    sb.appendEntry("全进那个组，这个组删掉；")
    sb.appendEntry("收藏本身和标签都不动。")
    return sb.toStringEntry()
}

internal fun favoriteGroupMergeConfirmTitleText(
    sourceName: String,
    targetName: String,
): String {
    val sb = StringBuilder()
    sb.appendEntry("把「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」合并到「")
    sb.appendEntry(targetName)
    sb.appendEntry("」？")
    return sb.toStringEntry()
}

internal fun favoriteGroupMergeConfirmText(
    sourceName: String,
    targetName: String,
    sourceCount: Int,
    targetCount: Int,
    afterCount: Int,
): String {
    val sb = StringBuilder()
    sb.appendEntry("「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」组共 ")
    sb.appendEntry(sourceCount)
    sb.appendEntry(" 个，「")
    sb.appendEntry(targetName)
    sb.appendEntry("」组现在 ")
    sb.appendEntry(targetCount)
    sb.appendEntry(" 个，合并后「")
    sb.appendEntry(targetName)
    sb.appendEntry("」组共 ")
    sb.appendEntry(afterCount)
    sb.appendEntry(" 个，「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」组删掉。")
    sb.appendEntry("收藏本身、标签和其它分组都不动，")
    sb.appendEntry("一个 App 还是只在一个组里。")
    sb.appendEntry("想拆回去只能逐个移动，")
    sb.appendEntry("或新建分组再搬。")
    return sb.toStringEntry()
}

internal fun favoriteGroupMergeConfirmButtonText(): String {
    return "合并"
}

internal fun favoriteGroupMergeFeedbackText(
    sourceName: String,
    targetName: String,
    afterCount: Int,
    code: Int,
): String {
    val sb = StringBuilder()
    if (code == -2) {
        sb.appendEntry("「")
        sb.appendEntry(targetName)
        sb.appendEntry("」组装不下这么多")
        sb.appendEntry("（一个组最多 10000 个），")
        sb.appendEntry("这次没有合并，")
        sb.appendEntry("两个组都没动。")
        sb.appendEntry("可以先清一清「")
        sb.appendEntry(targetName)
        sb.appendEntry("」组，或逐个移动。")
        return sb.toStringEntry()
    }
    if (code < 0) {
        sb.appendEntry("有一组已经不在了，")
        sb.appendEntry("这次没有合并，")
        sb.appendEntry("剩下的组都没动。")
        return sb.toStringEntry()
    }
    sb.appendEntry("已把「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」组合并到「")
    sb.appendEntry(targetName)
    sb.appendEntry("」组，现在「")
    sb.appendEntry(targetName)
    sb.appendEntry("」组共 ")
    sb.appendEntry(afterCount)
    sb.appendEntry(" 个，「")
    sb.appendEntry(sourceName)
    sb.appendEntry("」组已删掉；")
    sb.appendEntry("收藏和标签都没动。")
    return sb.toStringEntry()
}

// subscription-hit-remove (v10.463.0):
// recent subscription hits could not
// be dismissed one by one; seen and
// not interested rows stayed in the
// list and in the header count.
// Plain functions for the remove
// button and feedback wording.
internal fun subscriptionHitRemoveButtonText(): String {
    return "看过了，移掉这条"
}

internal fun subscriptionHitRemoveFeedbackText(
    name: String,
    remaining: Int,
): String {
    return "已移掉「" + name + "」，还剩 " +
        remaining + " 个最近命中。订阅还在，" +
        "以后同分类、同作者的新应用还会提醒；" +
        "这个 App 不会再出现在这份名单里。"
}

// favorites-pin-row (v10.464.0):
// favorites had no way to put one
// often-used app first; the default order
// is catalog order and the sorts are
// whole-list rules. Plain functions
// for the pin button and feedback.
internal fun favoritePinButtonText(
    pinned: Boolean,
): String {
    return if (pinned) "取消置顶" else "置顶"
}

internal fun favoritePinFeedbackText(
    name: String,
    pinned: Boolean,
    pinnedCount: Int,
    defaultSort: Boolean,
): String {
    if (!pinned) {
        return "已取消置顶「" + name +
            "」，它回到默认顺序原来的位置" +
            "（名单长时点「展开全部」能找到）。" +
            "现在共 " + pinnedCount + " 个置顶。"
    }
    if (defaultSort) {
        return "已把「" + name +
            "」置顶，默认顺序下排在最前面。" +
            "现在共 " + pinnedCount + " 个置顶。"
    }
    return "已把「" + name +
        "」置顶。现在按所选排序排，" +
        "切回「默认顺序」它就在最前面。" +
        "现在共 " + pinnedCount + " 个置顶。"
}

// compare-history (v10.465.0): saved
// compare pairs. The current picks
// only ever held one pair; clearing
// or picking another pair lost the
// last one. Plain functions for the
// save button, the saved list head,
// rows and feedback.
internal fun compareHistoryButtonText(
    saved: Boolean,
): String {
    return if (saved) {
        "这组已经记下了"
    } else {
        "记下这组对比"
    }
}

internal fun compareHistorySaveFeedbackText(
    nameA: String,
    nameB: String,
    droppedOldest: Boolean,
    count: Int,
): String {
    if (droppedOldest) {
        return "已记下「" + nameA + " 对 " +
            nameB + "」。只记最近 100 组，" +
            "最旧一组被挤掉了，现在共 " +
            count + " 组；点「清空重选」" +
            "后在选 App 的页面能一键再看。"
    }
    return "已记下「" + nameA + " 对 " +
        nameB + "」，现在共 " + count +
        " 组；点「清空重选」后在选 App " +
        "的页面能一键再看。"
}

internal fun compareHistoryHeadText(
    count: Int,
    pickedOne: Boolean,
): String {
    if (pickedOne) {
        return "记下的对比 · " + count +
            " 组（点一组直接看，" +
            "会换掉现在选的）"
    }
    return "记下的对比 · " + count +
        " 组（点一组直接看）"
}

// compare-history-cap (v10.515.0):
// saved pairs keep 100 since this
// version (was 20); the picker head
// never stated the cap, so the
// oldest pair vanished with only
// the save feedback naming why.
internal fun compareHistoryCapText(): String {
    return "最多记最近 100 组，" +
        "满了最旧一组会被挤掉。"
}

internal fun compareHistoryRowText(
    nameA: String,
    nameB: String,
): String {
    return nameA + " 对 " + nameB
}

internal fun compareHistoryMetaText(
    categoryA: String,
    categoryB: String,
    missingA: Boolean,
    missingB: Boolean,
): String {
    if (missingA && missingB) {
        return "两个都已经不在目录里了，" +
            "点移掉清掉这一组"
    }
    if (missingA || missingB) {
        return "有一个已经不在目录里了，" +
            "这一组看不了，点移掉清掉"
    }
    return categoryA + " · " + categoryB
}

internal fun compareHistoryRemoveButtonText(): String {
    return "移掉"
}

internal fun compareHistoryRemoveFeedbackText(
    nameA: String,
    nameB: String,
    remaining: Int,
): String {
    return "已移掉记下的「" + nameA +
        " 对 " + nameB + "」，还剩 " +
        remaining + " 组。当前选的和" +
        "收藏、下载都不动。"
}

internal fun compareHistoryMissingFeedbackText(
    nameA: String,
    nameB: String,
): String {
    return "「" + nameA + " 对 " + nameB +
        "」里有 App 已经不在目录里了，" +
        "这一组看不了；点行尾「移掉」" +
        "能清掉它。"
}

// traffic-budget (v10.466.0): a
// last-30-days download traffic
// limit the user sets on the
// traffic page. Plain functions
// for the card title, options,
// status, bar and feedback. The
// used figure is the same
// last30DaysBytes the page head
// reports; the limit is stored
// in MB (1 GB = 1024 MB) and
// formatted from the same bytes.
internal fun trafficBudgetTitleText(): String {
    return "近 30 天下载流量上限"
}

internal fun trafficBudgetOptionText(
    limitMb: Int,
): String {
    if (limitMb <= 0) {
        return "不提醒"
    }
    if (limitMb < 1024) {
        return limitMb.toString() + " MB"
    }
    return (limitMb / 1024).toString() + " GB"
}

internal fun trafficBudgetStatusText(
    usedBytes: Long,
    limitMb: Int,
): String {
    if (limitMb <= 0) {
        return "近 30 天已用 " +
            formatTrafficSize(usedBytes) +
            "，还没定上限。定一个，" +
            "超没超一眼看清。"
    }
    val limitBytes =
        limitMb.toLong() * 1024L * 1024L
    val percent = usedBytes * 100L / limitBytes
    if (usedBytes < limitBytes) {
        return "近 30 天已用 " +
            formatTrafficSize(usedBytes) +
            " / 上限 " +
            formatTrafficSize(limitBytes) +
            "，还剩 " +
            formatTrafficSize(
                limitBytes - usedBytes
            ) + "（" + percent + "%）。"
    }
    if (usedBytes == limitBytes) {
        return "近 30 天已用 " +
            formatTrafficSize(usedBytes) +
            " / 上限 " +
            formatTrafficSize(limitBytes) +
            "，刚好到上限（100%）。"
    }
    return "近 30 天已用 " +
        formatTrafficSize(usedBytes) +
        " / 上限 " +
        formatTrafficSize(limitBytes) +
        "，已超 " +
        formatTrafficSize(
            usedBytes - limitBytes
        ) + "（" + percent +
        "%）。超了也只是提醒，" +
        "下载照旧不拦。"
}

internal fun trafficBudgetBarLabelText(): String {
    return "近 30 天已用"
}

internal fun trafficBudgetBarValueText(
    usedBytes: Long,
    limitMb: Int,
): String {
    val limitBytes =
        limitMb.toLong() * 1024L * 1024L
    return formatTrafficSize(usedBytes) +
        " / " + formatTrafficSize(limitBytes)
}

internal fun trafficBudgetHintText(): String {
    return "只算商店记录的下载字节" +
        "（成功和没下成的都算，Wi-Fi " +
        "和移动数据都算），不算目录" +
        "刷新、图标加载和别的 App。" +
        "只是这页看的提醒：不发通知、" +
        "不拦下载。清掉流量记录后已用" +
        "从零算，上限保留。只存本机。"
}

internal fun trafficBudgetFeedbackText(
    limitMb: Int,
    already: Boolean,
): String {
    if (already) {
        return "已经是这个上限了，" +
            "不用再点。想取消点「不提醒」。"
    }
    if (limitMb <= 0) {
        return "已取消上限，不再提醒。" +
            "近 30 天已用照旧在上面报。"
    }
    return "已定上限 " +
        trafficBudgetOptionText(limitMb) +
        "。超了只在这页提醒，" +
        "不发通知、不拦下载。"
}

// record-history (v10.467.0): the
// settings switch that pauses
// recording search words and
// recently viewed apps. Plain
// functions for the row title and
// the subtitle that follows the
// switch state.
internal fun recordHistoryTitleText(): String {
    return "记录搜索词和最近看过"
}

internal fun recordHistorySubtitleText(
    enabled: Boolean,
): String {
    if (enabled) {
        return "搜过的词和看过的 App " +
            "会记在本机，方便下次找；" +
            "关掉就不再记新的。"
    }
    return "已暂停：新搜的词和新看的 " +
        "App 不再记；旧记录还在，" +
        "可在更多设置里清掉。" +
        "重新打开后从那时起恢复记，" +
        "关着期间的不补记。"
}

// start-tab (v10.468.0): which of
// the four bottom pages a plain
// launch lands on. Plain
// functions for the row title,
// the page label and the subtitle
// that follows the pick.
internal fun startTabTitleText(): String {
    return "打开商店先到哪一页"
}

internal fun startTabLabelText(key: String): String {
    if (key == "category") {
        return "分类"
    }
    if (key == "updates") {
        return "更新"
    }
    if (key == "my") {
        return "我的"
    }
    return "首页"
}

internal fun startTabSubtitleText(
    current: String,
): String {
    return "现在先到「" +
        startTabLabelText(current) +
        "」。改完下次打开生效，" +
        "这次不跳页；长按快捷方式" +
        "和固定到桌面的图标照旧" +
        "直达它们指的页。"
}

// keep-awake-while-downloading
// (v10.469.0): keep the screen
// on while a download runs, for
// watching a big package land.
// Plain functions for the row
// title and the subtitle that
// follows the switch.
internal fun keepAwakeTitleText(): String {
    return "下载时保持屏幕常亮"
}

internal fun keepAwakeSubtitleText(
    enabled: Boolean,
): String {
    if (enabled) {
        return "商店开着、且有下载在" +
            "排队、下载或校验时，屏幕" +
            "不自己熄；全部停下或暂停" +
            "就恢复按系统时间熄。" +
            "切到别的 App 不管，" +
            "常亮会多耗一点电。"
    }
    return "默认关：屏幕照系统时间" +
        "自己熄。打开后，盯着大包" +
        "下载时不用反复点亮屏幕。"
}

// github-offline-guard
// (v10.478.0): the GitHub
// account page auto-loaded
// the starred shelf and
// refreshed the account on
// entry, its retry/refresh/
// login buttons sent
// requests, and the About
// update check fetched and
// opened the releases page,
// all with offline mode on.
// Plain functions for the
// offline wording.
internal fun githubOfflinePageText(
    signedIn: Boolean,
): String {
    return if (signedIn) {
        "离线模式开着，星标名单没有拉，" +
            "也没有联网刷新账号。" +
            "去「我的 → 设置」关掉离线模式" +
            "再回来，会自动拉。"
    } else {
        "离线模式开着，先不能登录 GitHub。" +
            "去「我的 → 设置」关掉离线模式" +
            "再回来登录。"
    }
}

internal fun githubOfflineRefreshButtonText(
): String {
    return "离线模式开着，星标先不能刷新"
}

internal fun githubOfflineLoginButtonText(
): String {
    return "离线模式开着，先不能登录"
}

internal fun aboutUpdateOfflineText(
): String {
    return "离线模式开着，先不能查新版，" +
        "关掉离线模式再点"
}

// detail-compare-feedback
// (v10.477.0): the detail
// compare chip was the only
// chip in the row with no
// feedback line, and adding
// a third app silently
// evicted the earliest pick
// (compare holds at most
// two). Plain function for
// the feedback line.
internal fun detailCompareFeedbackText(
    appName: String,
    joined: Boolean,
    countAfter: Int,
    evictedName: String?,
): String {
    return if (!joined) {
        "已把「" + appName +
            "」移出对比，对比里现在空了。"
    } else if (evictedName != null) {
        if (evictedName.isEmpty()) {
            "对比最多放两个，已把「" +
                appName + "」加入，" +
                "最早选的那个已不在目录里，" +
                "被换下去了。"
        } else {
            "对比最多放两个，已把「" +
                appName + "」加入，" +
                "最早选的「" + evictedName +
                "」被换下去了。"
        }
    } else if (countAfter >= 2) {
        "已把「" + appName +
            "」加入对比，两个凑满了，" +
            "点「看对比」就能看。"
    } else {
        "已把「" + appName +
            "」加入对比，还差一个：" +
            "再去另一个 App 的详情点" +
            "「加入对比」，凑满两个就能看。"
    }
}

// detail-sub-feedback
// (v10.476.0): the detail
// update-reminder and
// follow-author chips were
// the only chips in the row
// with no feedback line;
// category subscribe and
// pin-to-desktop already
// report their result.
// Plain functions for the
// two feedback lines.
internal fun detailUpdateSubFeedbackText(
    appName: String,
    subscribed: Boolean,
): String {
    return if (subscribed) {
        "已打开「" + appName +
            "」的更新提醒，有新版就" +
            "提醒你；眼前这版不会再提醒。"
    } else {
        "已关掉「" + appName +
            "」的更新提醒，不再提醒" +
            "它的新版；收藏和下载不受影响。"
    }
}

internal fun detailAuthorSubFeedbackText(
    author: String,
    subscribed: Boolean,
    wasSubscribed: Boolean,
): String {
    // catalog-sub-cap-1000 (v10.507.0):
    // off->off with a real author
    // means the store was full.
    if (!subscribed && !wasSubscribed &&
        author.isNotBlank()
    ) {
        return catalogSubFullText(
            "作者", author,
        )
    }
    return if (author.isBlank()) {
        if (subscribed) {
            "这个 App 没写作者，这次" +
                "关注不会带来新收录提醒；" +
                "再点一次可取消。"
        } else {
            "已取消关注（这个 App 没写作者）。"
        }
    } else if (subscribed) {
        "已关注作者「" + author +
            "」，他有新收录就提醒你。"
    } else {
        "已取消关注作者「" + author + "」。"
    }
}

// detail-star-offline
// (v10.475.0): the detail
// star button was the one
// GitHub action with no
// offline guard; it checked
// star state on entry and
// sent star/unstar requests
// while offline mode was
// on. Plain functions for
// the disabled label and
// the note under it.
internal fun detailStarOfflineButtonText(
): String {
    return "离线模式开着，星标先不能点"
}

internal fun detailStarOfflineNoteText(
): String {
    return "关掉离线模式后，这里就能" +
        "点星标或取消星标，离线时" +
        "不会发网络请求。"
}

// save-all-shots (v10.474.0):
// the detail screenshot
// section button that saves
// every screenshot to the
// gallery in one tap. Plain
// functions for the button
// label, the in-progress
// label and the result line.
internal fun saveAllShotsButtonText(
    count: Int,
): String {
    return "保存全部截图到相册（" +
        count + " 张）"
}

internal fun saveAllShotsBusyText(
    done: Int,
    count: Int,
): String {
    return "正在保存截图…（已处理 " +
        done + "/" + count + " 张）"
}

internal fun saveAllShotsFeedbackText(
    saved: Int,
    count: Int,
    firstFailure: String?,
): String {
    if (saved == count) {
        return "" + count +
            " 张截图都存到相册 " +
            "Pictures/TuxunOpen 了。"
    }
    if (saved == 0) {
        return "一张截图也没存上。" +
            (firstFailure ?: "")
    }
    return "存上了 " + saved +
        " 张，还有 " +
        (count - saved) +
        " 张没存上。" +
        (firstFailure ?: "")
}

// row-stars (v10.473.0): the
// settings switch that hides
// the star count at the end
// of the standard list row's
// version line. Plain
// functions for the row title
// and the subtitle that
// follows the switch state.
internal fun rowStarsTitleText(): String {
    return "列表行显示星标数"
}

internal fun rowStarsSubtitleText(
    enabled: Boolean,
): String {
    if (enabled) {
        return "名单行版本后面带" +
            "星标数；关掉只藏" +
            "名单行这一处。"
    }
    return "已关：名单行不再显示" +
        "星标数；详情页、对比和" +
        "精选卡里的星标照常，" +
        "按星标排序也不受影响。"
}

// update-badge (v10.472.0): the
// settings switch that hides
// the number badge on the
// bottom-bar updates icon.
// Plain functions for the row
// title and the subtitle that
// follows the switch state.
internal fun updateBadgeTitleText(): String {
    return "底部栏显示更新数字"
}

internal fun updateBadgeSubtitleText(
    enabled: Boolean,
): String {
    if (enabled) {
        return "有新版时，底部栏「更新」" +
            "图标上显示可更新个数；" +
            "关掉只藏这个数字。"
    }
    return "已关：底部栏不再显示" +
        "更新数字；首页和更新页的" +
        "可更新个数、更新提醒" +
        "照常，不受影响。"
}

// external-open-installed
// (v10.470.0): an official-
// external app that is already
// installed can be opened
// right from its button row;
// the label follows the same
// has-update wording as the
// in-store button.
internal fun externalOpenButtonText(
    hasUpdate: Boolean,
): String {
    if (hasUpdate) {
        return "打开已装的"
    }
    return "打开"
}

// records-delete-feedback
// (v10.479.0): the records
// page single-row delete was
// the one action on the page
// with no feedback line, and
// a delete that found the row
// already gone was swallowed
// silently. Plain functions
// for the feedback line.
internal fun recordsDeleteFeedbackText(
    appName: String,
    version: String,
    remaining: Int,
    filteredRemaining: Int,
    filterActive: Boolean,
    twinsLeft: Int,
): String {
    var text = "已删掉「" + appName +
        " " + version +
        "」这条下载记录；" +
        "已装的应用和缓存的安装包" +
        "都不受影响。"
    if (twinsLeft > 0) {
        text += "还有 " + twinsLeft +
            " 条一模一样的记录留着。"
    }
    if (remaining <= 0) {
        text += "下载记录现在空了。"
    } else if (filterActive) {
        text += "当前筛选下还剩 " +
            filteredRemaining +
            " 条，一共还剩 " +
            remaining + " 条。"
    } else {
        text += "下载记录还剩 " +
            remaining + " 条。"
    }
    return text
}

internal fun recordsDeleteGoneText(
    appName: String,
    version: String,
): String {
    return "「" + appName + " " +
        version +
        "」这条记录已经不在" +
        "下载记录里了，" +
        "这次没有删掉什么。"
}

// queue-remove-feedback
// (v10.480.0): the queue page
// row removals (cancel, put
// aside, clear) and the two
// batch removals were the
// silent actions on the page,
// and each leaves something
// different behind: cancel
// drops the progress, put
// aside keeps the package,
// clear keeps the progress
// file. Plain functions for
// the feedback line. Kind:
// 1 cancel downloading,
// 2 cancel queued,
// 3 put ready aside,
// 4 clear failed.
internal fun queueSingleRemoveFeedbackText(
    appName: String,
    kind: Int,
    remaining: Int,
): String {
    var text = when (kind) {
        1 -> "已取消「" + appName +
            "」的下载，已下进度" +
            "不保留，想下要重新开始；" +
            "已装的应用不受影响。"
        2 -> "已取消「" + appName +
            "」的排队，它还没开始下。"
        3 -> "已把「" + appName +
            "」先放着，校验好的" +
            "安装包还留着，" +
            "去离线包页还能装。"
        else -> "已清掉「" + appName +
            "」这一行，已下到的" +
            "进度没删，下次点下载" +
            "会试着接着下。"
    }
    text += if (remaining <= 0) {
        "队列现在空了。"
    } else {
        "队列还剩 " + remaining + " 条。"
    }
    return text
}

// Kind: 1 cancel all,
// 2 clear finished.
internal fun queueBatchRemoveFeedbackText(
    kind: Int,
    count: Int,
    readyCount: Int,
    failedCount: Int,
    remaining: Int,
): String {
    var text = if (kind == 1) {
        "已全部取消 " + count +
            " 个下载，进度不保留；" +
            "校验中、待安装和" +
            "没下成的没动。"
    } else {
        "已清除 " + count +
            " 条已结束的：待安装 " +
            readyCount +
            " 个的安装包还留着，" +
            "没下成 " + failedCount +
            " 个的进度没删。"
    }
    text += if (remaining <= 0) {
        "队列现在空了。"
    } else {
        "队列还剩 " + remaining + " 条。"
    }
    return text
}

// fav-share-counts (v10.485.0): the
// favorites-share page header counted
// only favorites found in the catalog,
// while share/copy send every favorite
// id, the short code silently dropped
// the not-in-catalog ones, and an
// all-delisted favorites list showed a
// fake empty state with dead buttons.
// Counts here are the same variables
// the page and the share text use:
// total favorites, found in catalog,
// the rest. Plain branches only.
internal fun favShareBreakdownText(
    totalCount: Int,
    foundCount: Int,
    catalogLoaded: Boolean,
): String? {
    if (totalCount <= 0) return null
    if (!catalogLoaded) {
        return "目录还没加载出来，先按收藏名单" +
            "分享：共 " + totalCount.toString() +
            " 个，只写 id，名字等目录加载好" +
            "才补得上。下面名单也先空着。"
    }
    val missingCount = totalCount - foundCount
    if (missingCount <= 0) {
        return "目录里能找到这 " +
            foundCount.toString() +
            " 个，下面名单列的就是它们。"
    }
    if (foundCount <= 0) {
        return "这 " + totalCount.toString() +
            " 个收藏在目录里都找不到了" +
            "（可能已下架），分享和复制清单" +
            "照样会带上它们，只写 id 没名字，" +
            "短码也带上。"
    }
    return "目录里能找到 " + foundCount.toString() +
        " 个（下面名单列的），目录里没有 " +
        missingCount.toString() +
        " 个（可能已下架）；分享和复制清单" +
        "会把没有的也带上，只写 id 没名字，" +
        "短码也带上。两档加起来正好是" +
        "收藏总数。"
}

internal fun favShareMissingListText(
    totalCount: Int,
    catalogLoaded: Boolean,
): String {
    if (!catalogLoaded) {
        return "你有 " + totalCount.toString() +
            " 个收藏，目录还没加载出来，" +
            "这里先列不出名字。上面的分享、" +
            "复制清单和短码照样能用，" +
            "带的是收藏名单本身；回首页等" +
            "目录加载好再回来，名字就有了。"
    }
    return "你有 " + totalCount.toString() +
        " 个收藏，但目录里一个都找不到了" +
        "（可能都已下架），所以这里没有" +
        "可列的。收藏本身没丢：上面的分享、" +
        "复制清单和短码照样会带上它们，" +
        "只写 id 没名字。"
}

internal fun favShareFieldOverText(
    label: String,
    trimmedLength: Int,
    cap: Int,
): String? {
    if (trimmedLength <= cap) return null
    return label + "已超出 " +
        (trimmedLength - cap).toString() +
        " 字，分享时只带前 " + cap.toString() +
        " 字，超出的不会带上。"
}

internal fun favGroupStaleText(
    staleCount: Int,
): String? {
    if (staleCount <= 0) return null
    return "另有 " + staleCount.toString() +
        " 个已不在收藏里，不会带上"
}

internal fun favShareExpandText(
    foundCount: Int,
    missingCount: Int,
    showAll: Boolean,
): String {
    if (showAll) return "收起，只看前二十个"
    if (missingCount > 0) {
        return "展开目录里找到的全部 " +
            foundCount.toString() + " 个"
    }
    return "展开全部 " + foundCount.toString() + " 个"
}

// reset-settings-complete (v10.494.0):
// the reset row promised every switch
// back to factory, but the newer
// settings and the download plan /
// traffic budget were never reset.
internal fun resetSettingsRowSubtitleText(): String {
    return "所有开关回到出厂样子，下载计划和" +
        "流量上限也恢复，收藏和记录不动"
}

internal fun resetSettingsConfirmText(): String {
    return "设置页的开关和选项都会回到出厂" +
        "样子：自动更新策略、下载计划、" +
        "近 30 天流量上限、记录搜索词和" +
        "最近看过、打开商店先到哪一页、" +
        "下载时保持屏幕常亮、底部栏更新" +
        "数字、列表行星标数也一起恢复。" +
        "离线模式会关掉。收藏、标签和" +
        "分组、下载记录、搜索与浏览记录、" +
        "订阅、忽略的更新、首页区块的" +
        "顺序和显隐、已装的 App 都不动。"
}

internal fun resetSettingsDoneText(): String {
    return "设置已恢复默认，下载计划、流量" +
        "上限和新开关也都恢复了。"
}

// witnessed-newly-expand (v10.495.0):
// the witnessed-newly section on the
// catalog changes page hard-capped
// at ten rows with a bare title, so
// row eleven onward was unreachable
// while every sibling section on
// the same page could expand.
internal fun witnessedNewlyTitleText(
    total: Int,
    showAll: Boolean,
): String {
    if (total > 10 && !showAll) {
        return "这台手机见证的新收录 · 前 10 个" +
            "（共 " + total.toString() + " 个）"
    }
    return "这台手机见证的新收录 · 共 " +
        total.toString() + " 个"
}

internal fun witnessedNewlyGoneText(
    goneCount: Int,
): String {
    return "其中 " + goneCount.toString() +
        " 个已不在目录里，下面只写 id"
}

internal fun witnessedNewlyExpandText(
    total: Int,
    showAll: Boolean,
): String {
    if (showAll) return "收起，只看前十个"
    return "展开全部 " + total.toString() + " 个"
}

// related-pool-honest (v10.496.0):
// the detail related shelf kept only
// the top twelve scored apps but the
// expand button called that capped
// pool the total, while hundreds in
// the catalog actually match. The
// pool is now twenty-four and the
// matched total is counted in the
// same scan that builds the pool.
internal fun relatedTitleText(
    matched: Int,
): String {
    return "同类推荐 · 相符 " +
        matched.toString() + " 个"
}

internal fun relatedPoolNoteText(
    matched: Int,
    pool: Int,
    hasSameAuthor: Boolean,
): String {
    var note = ""
    if (matched > pool) {
        note = "这里只列评分最高的 " +
            pool.toString() + " 个，其余 " +
            (matched - pool).toString() +
            " 个没列进来。"
    }
    if (hasSameAuthor) {
        note += "同一作者的在上面单独列，" +
            "没算进相符数。"
    }
    return note
}

internal fun relatedExpandText(
    matched: Int,
    pool: Int,
    expanded: Boolean,
): String {
    if (expanded) return "收起，只看前四个"
    if (matched > pool) {
        return "展开评分最高的 " +
            pool.toString() + " 个"
    }
    return "展开全部 " + matched.toString() + " 个"
}

// viz-other-expand (v10.497.0): the
// distribution page folded the tail
// classes into one merged card whose
// expanded body pointed at a complete
// distribution that does not exist,
// so those classes and their apps
// were unreachable. The merged card
// now lists its classes and a button
// unfolds every class in place.
internal fun vizOtherTailHeadText(
    tailClasses: Int,
    tailCount: Int,
): String {
    return "这一组是后面 " +
        tailClasses.toString() +
        " 类合并的，一共 " +
        tailCount.toString() +
        " 个 App，逐类是："
}

internal fun vizOtherTailHintText(): String {
    return "点下面展开全部类的按钮，" +
        "就能逐类点开看里面的 App。"
}

internal fun vizEmptySliceText(): String {
    return "这一组现在没有 App。"
}

internal fun vizExpandAllSlicesText(
    totalClasses: Int,
    tailClasses: Int,
    expanded: Boolean,
): String {
    if (expanded) {
        return "收起，只看前 11 类和「其他」"
    }
    return "展开全部 " +
        totalClasses.toString() +
        " 类（其余 " +
        tailClasses.toString() +
        " 类现在合并成「其他」）"
}

// monthly-packages-by-size
// (v10.498.0): the monthly report's
// offline-package section took the
// first five of a newest-first list
// under a title about taking up
// space, so the biggest packages
// could be missing entirely and the
// rest had no way in. The section
// now sorts a copy by size, states
// the total and the complete /
// partial split, and expands.
internal fun monthlyPackagesTitleText(
    shown: Int,
    total: Int,
): String {
    if (shown < total) {
        return "占地方的离线包 · 前 " +
            shown.toString() +
            " 个（共 " +
            total.toString() + " 个）"
    }
    return "占地方的离线包 · 共 " +
        total.toString() + " 个"
}

internal fun monthlyPackagesSummaryText(
    total: Int,
    totalSize: String,
    completeCount: Int,
    completeSize: String,
    partialCount: Int,
    partialSize: String,
): String {
    var text = "共 " + total.toString() +
        " 个离线包，合计 " + totalSize + "。"
    if (completeCount > 0) {
        text += "可离线安装的 " +
            completeCount.toString() +
            " 个占 " + completeSize + "。"
    }
    if (partialCount > 0) {
        text += "还没下完的 " +
            partialCount.toString() +
            " 个占 " + partialSize + "。"
    }
    return text
}

internal fun monthlyPackagesRestText(
    restCount: Int,
    restSize: String,
): String {
    return "其余 " + restCount.toString() +
        " 个合计 " + restSize + "。"
}

internal fun monthlyPackagesExpandText(
    total: Int,
    expanded: Boolean,
): String {
    if (expanded) {
        return "收起，只看前 5 个"
    }
    return "展开全部 " + total.toString() + " 个"
}

// share-in (v10.521.0): text shared
// from another app (a GitHub or
// F-Droid link, a package name, or
// plain words) is parsed locally
// only. A unique exact repo or
// package match opens that detail
// page; anything else, including a
// repo or package the catalog
// carries more than once, falls
// back to search prefilled with the
// words below. Nothing is opened
// as a link and nothing is sent.
internal fun sharedTextRepo(
    text: String,
): String? {
    val lower = text.lowercaseEntry()
    val marker = "github.com/"
    val at = lower.indexOfEntry(marker)
    if (at < 0) return null
    val rest = text.substringEntry(
        at + marker.lengthEntry()
    )
    var owner = ""
    var repo = ""
    var part = 0
    var i = 0
    while (i < rest.lengthEntry()) {
        val ch = rest[i]
        val ok = ch in 'a'..'z' ||
            ch in 'A'..'Z' ||
            ch in '0'..'9' ||
            ch == '-' || ch == '_' ||
            ch == '.'
        if (ch == '/' && part == 0 &&
            owner.isNotEmptyEntry()
        ) {
            part = 1
            i++
            continue
        }
        if (!ok) break
        if (part == 0) {
            owner += ch
        } else {
            repo += ch
        }
        i++
    }
    while (repo.endsWithEntry(".")) {
        repo = repo.substringEntry(
            0, repo.lengthEntry() - 1
        )
    }
    if (repo.lowercaseEntry()
            .endsWithEntry(".git")
    ) {
        repo = repo.substringEntry(
            0, repo.lengthEntry() - 4
        )
    }
    if (owner.isEmptyEntry() ||
        repo.isEmptyEntry()
    ) {
        return null
    }
    val ownerLower = owner.lowercaseEntry()
    if (ownerLower == "orgs" ||
        ownerLower == "topics" ||
        ownerLower == "search" ||
        ownerLower == "settings" ||
        ownerLower == "marketplace" ||
        ownerLower == "explore" ||
        ownerLower == "features" ||
        ownerLower == "about" ||
        ownerLower == "login" ||
        ownerLower == "join" ||
        ownerLower == "sponsors" ||
        ownerLower == "trending" ||
        ownerLower == "collections" ||
        ownerLower == "events" ||
        ownerLower == "notifications" ||
        ownerLower == "issues" ||
        ownerLower == "pulls" ||
        ownerLower == "codespaces"
    ) {
        return null
    }
    return owner + "/" + repo
}

internal fun sharedTextPackage(
    text: String,
): String? {
    val lower = text.lowercaseEntry()
    val marker = "f-droid.org/packages/"
    val at = lower.indexOfEntry(marker)
    if (at >= 0) {
        val rest = text.substringEntry(
            at + marker.lengthEntry()
        )
        var pkg = ""
        var i = 0
        while (i < rest.lengthEntry()) {
            val ch = rest[i]
            val ok = ch in 'a'..'z' ||
                ch in 'A'..'Z' ||
                ch in '0'..'9' ||
                ch == '_' || ch == '.'
            if (!ok) break
            pkg += ch
            i++
        }
        while (pkg.endsWithEntry(".")) {
            pkg = pkg.substringEntry(
                0, pkg.lengthEntry() - 1
            )
        }
        if (isValidPackageName(pkg)) {
            return pkg
        }
        return null
    }
    val trimmed = text.trimEntry()
    if (trimmed.indexOfEntry(' ') < 0 &&
        trimmed.indexOfEntry('/') < 0 &&
        trimmed.indexOfEntry(':') < 0 &&
        trimmed.indexOfEntry('.') > 0 &&
        isValidPackageName(trimmed)
    ) {
        return trimmed
    }
    return null
}

internal fun sharedTextQuery(
    text: String,
): String {
    val repo = sharedTextRepo(text)
    if (repo != null) {
        val slash = repo.indexOfEntry('/')
        return repo.substringEntry(slash + 1)
            .takeEntry(100)
    }
    val pkg = sharedTextPackage(text)
    if (pkg != null) {
        return pkg.takeEntry(100)
    }
    var line = ""
    var i = 0
    while (i < text.lengthEntry()) {
        val ch = text[i]
        if (ch == '\n' || ch == '\r') {
            if (line.trimEntry()
                    .isNotEmptyEntry()
            ) {
                break
            }
            line = ""
        } else {
            line += ch
        }
        i++
    }
    line = line.trimEntry()
    val scheme = line.indexOfEntry("://")
    if (scheme >= 0) {
        val path = line.substringEntry(
            scheme + 3
        )
        val slash = path.lastIndexOfEntry('/')
        if (slash >= 0 &&
            slash + 1 < path.lengthEntry()
        ) {
            line = path.substringEntry(
                slash + 1
            )
        }
        var cleaned = ""
        var j = 0
        while (j < line.lengthEntry()) {
            val ch = line[j]
            if (ch == '?' || ch == '#') break
            if (ch == '-' || ch == '_') {
                cleaned += ' '
            } else {
                cleaned += ch
            }
            j++
        }
        line = cleaned.trimEntry()
    }
    return line.takeEntry(100)
}

internal fun sharedTextMatch(
    apps: List<CatalogApp>,
    text: String,
): CatalogApp? {
    val repo = sharedTextRepo(text)
    if (repo != null) {
        var found: CatalogApp? = null
        var count = 0
        for (app in apps) {
            val sourceRepo = app.sourceRepo
            if (sourceRepo != null &&
                sourceRepo.equalsIgnoreCaseEntry(
                    repo, ignoreCase = true
                )
            ) {
                found = app
                count++
            }
        }
        if (count == 1) return found
        return null
    }
    val pkg = sharedTextPackage(text)
    if (pkg != null) {
        var found: CatalogApp? = null
        var count = 0
        for (app in apps) {
            if (app.packageName
                    .equalsIgnoreCaseEntry(
                        pkg, ignoreCase = true
                    )
            ) {
                found = app
                count++
            }
        }
        if (count == 1) return found
        return null
    }
    return null
}

internal fun sharedSearchNoteText(
    query: String,
): String {
    return "从分享打开的：目录里没直接对上，" +
        "先按「" + query + "」帮你搜，" +
        "改词就能重搜。"
}

// installed-apk-share (v10.523.0): the detail page
// can share the installed copy's APK file, not only
// a package the store downloaded itself. Plain text
// functions; sizes and split counts come from the
// real installed record, blank size stays honest.
internal fun installedApkShareButtonText(
    busy: Boolean,
): String {
    return if (busy) {
        "正在复制安装包…"
    } else {
        "分享已装的安装包"
    }
}

internal fun installedApkShareConfirmText(
    appName: String,
    versionName: String?,
    sizeText: String,
    splitCount: Int,
): String {
    var text = "分享的是手机上装好的「" + appName +
        "」" + (versionName ?: "（版本号没读到）")
    text += if (sizeText.isBlankEntry()) {
        "，安装包大小没读到。"
    } else {
        "，安装包 " + sizeText + "。"
    }
    text += "会先复制一份到商店缓存，再打开" +
        "系统分享，你选个应用发出去就行。" +
        "原 App 和它的数据都不动；上一份" +
        "分享副本会被清掉，只留最新一份，" +
        "清缓存也能清掉它。"
    if (splitCount > 0) {
        text += "注意：这个 App 是拆分安装的，" +
            "另外还有 " + splitCount +
            " 个拆分包，这里只能分享主包，" +
            "对方单独装主包可能装不上或缺功能。"
    }
    return text
}

internal fun installedApkShareDoneText(
    appName: String,
): String {
    return "「" + appName +
        "」的安装包复制好了，在分享面板里" +
        "选个应用发出去就行。"
}

internal fun installedApkShareFailedText(
    reason: String,
): String {
    return "没分享成。" + reason
}

// widget-line-tap (v10.524.0): one desktop-widget
// line lands on that app's detail page through the
// same app:<id> target a pinned home-screen icon
// uses. The id must fit the exact charset the
// landing side trusts; anything else falls back to
// the page the whole block used to open, never a
// dead line.
internal fun widgetLineTargetText(
    appId: String,
    fallback: String,
): String {
    if (appId.isEmpty() || appId.length > 160) {
        return fallback
    }
    for (ch in appId) {
        val ok = ch in 'a'..'z' || ch in 'A'..'Z' ||
            ch in '0'..'9' || ch == '-' ||
            ch == '_' || ch == '.'
        if (!ok) return fallback
    }
    return "app:" + appId
}

// qs-tile (v10.525.0): the quick-settings tile
// reads the same persisted widget snapshot the
// desktop widget renders, so its number is the
// same updateCount (in-store updates only;
// ignored and external-source updates stay out,
// exactly like the widget headline). No
// snapshot yet never claims everything is
// current.
internal fun tileSubtitleText(
    updateCount: Int,
    installedCount: Int,
    catalogCount: Int,
): String {
    if (updateCount > 0) {
        return updateCount.toString() +
            " 个应用有新版"
    }
    if (catalogCount <= 0) {
        return "点开查看更新"
    }
    if (installedCount > 0) {
        return "都最新"
    }
    return "点开查看更新"
}

// qs-tile (v10.525.0): the add-tile request
// result, mapped by the caller from the
// StatusBarManager constants (2 = added,
// 1 = already there, anything else = not
// added). The not-added line always carries
// the manual way in, never a dead end.
internal fun tileAddResultText(kind: Int): String {
    if (kind == 2) {
        return "加好了。下拉打开快捷设置，" +
            "就能看见「TuxunOpen 更新」磁贴，" +
            "点它直达更新页。"
    }
    if (kind == 1) {
        return "这个磁贴本来就在下拉栏里了，" +
            "下拉打开快捷设置就能看见，" +
            "点它直达更新页。"
    }
    return "这次没加成。" + tileAddManualText()
}

internal fun tileAddManualText(): String {
    return "手动加也行：从屏幕顶部下拉两次" +
        "打开快捷设置，点「编辑」，" +
        "找到「TuxunOpen 更新」拖到上面就行。"
}

// read-aloud (v10.527.0): the detail page
// reads its intro and release notes with
// the system text-to-speech engine. Kind
// 0 is the intro, kind 1 the release
// notes. Button phase 0 idle, 1 preparing,
// 2 speaking; feedback events 0 preparing,
// 1 speaking, 2 done, 3 stopped by hand,
// 4 no engine on this phone, 5 no Chinese
// voice, 6 the system refused, 7 nothing
// readable in the text. Failures always
// name the way to the system setting,
// never a fake success.
internal fun readAloudButtonText(
    kind: Int,
    phase: Int,
): String {
    if (phase == 2) return "停止朗读"
    if (phase == 1) return "正在准备…"
    if (kind == 1) return "朗读更新说明"
    return "朗读介绍"
}

internal fun readAloudFeedbackText(
    kind: Int,
    event: Int,
): String {
    val what = if (kind == 1) "更新说明" else "介绍"
    if (event == 0) {
        return "正在准备朗读，稍等一下。"
    }
    if (event == 1) {
        return "正在朗读" + what +
            "全文，点「停止朗读」可停下。"
    }
    if (event == 2) {
        return what + "读完了。"
    }
    if (event == 3) {
        return "已停止朗读。"
    }
    if (event == 4) {
        return "这台手机上没有可用的文字转语音" +
            "引擎，没读成。可以去系统设置里" +
            "检查「文字转语音」有没有装引擎。"
    }
    if (event == 5) {
        return "系统语音里没有中文语音，没读成。" +
            "可以去系统设置里的「文字转语音」" +
            "装中文语音包再回来试。"
    }
    if (event == 7) {
        return "这段没有能读出来的文字。"
    }
    return "这次没读成，系统把朗读拒了。" +
        "可以再点一次试试，还不行就去" +
        "系统设置里检查「文字转语音」。"
}

// read-aloud (v10.527.0): clean the text
// for the ear (markdown marks, link
// syntax and bullet heads are not read
// out) and cut it into chunks of at most
// about 350 chars at sentence ends, well
// inside the system per-utterance limit.
// The whole text is queued, folded or not.
internal fun readAloudChunks(
    text: String,
): List<String> {
    var cleaned = ""
    for (rawLine in text.lines()) {
        var line = rawLine.trim()
        while (line.startsWith("#")) {
            line = line.substring(1).trim()
        }
        if (line.startsWith("- ") ||
            line.startsWith("* ") ||
            line.startsWith("• ")
        ) {
            line = line.substring(2).trim()
        }
        line = line.replace("**", "")
            .replace("`", "")
        var plain = ""
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '[') {
                val close = line.indexOf("](", i)
                val end = if (close >= 0) {
                    line.indexOf(')', close + 2)
                } else {
                    -1
                }
                if (close > i && end > close) {
                    plain += line.substring(i + 1, close)
                    i = end + 1
                    continue
                }
            }
            plain += ch
            i++
        }
        if (plain.isBlank()) continue
        if (cleaned.isNotEmpty()) cleaned += "\n"
        cleaned += plain
    }
    val chunks = ArrayList<String>()
    var rest = cleaned
    while (rest.length > 350) {
        var cut = -1
        var j = 349
        while (j >= 120) {
            val ch = rest[j]
            if (ch == '。' || ch == '！' ||
                ch == '？' || ch == '；' ||
                ch == '.' || ch == '!' ||
                ch == '?' || ch == ';' ||
                ch == '\n'
            ) {
                cut = j + 1
                break
            }
            j--
        }
        if (cut < 0) cut = 350
        val piece = rest.substring(0, cut).trim()
        if (piece.isNotEmpty()) chunks.add(piece)
        rest = rest.substring(cut).trim()
    }
    if (rest.isNotBlank()) chunks.add(rest)
    return chunks
}

// detail-print (v10.528.0): the detail page
// prints its catalog sheet through the
// system print preview (printer or save as
// PDF there). Chip text and feedback events
// 0 preparing, 1 preview opened, 2 could
// not open. The sheet carries catalog facts
// only: no screenshots, no personal rating
// or note, no download direct link; an
// external app sheet gives the official
// link and says the download lives there.
internal fun detailPrintChipText(
    busy: Boolean,
): String {
    return if (busy) {
        "正在准备打印…"
    } else {
        "打印这一页"
    }
}

internal fun detailPrintFeedbackText(
    event: Int,
): String {
    if (event == 0) {
        return "正在准备打印，马上打开" +
            "系统打印预览…"
    }
    if (event == 1) {
        return "已打开系统打印预览：" +
            "在里面选打印机真打，或选" +
            "「另存为 PDF」存成文件。" +
            "还没打出来之前，关掉预览" +
            "就什么都不会发生。"
    }
    return "这次没打开打印预览，手机" +
        "可能没有可用的打印服务。" +
        "可以先用「分享卡片」，或长按" +
        "介绍选字复制留底。"
}

internal fun detailPrintJobName(
    appName: String,
): String {
    val name = appName.trim()
    if (name.isEmpty()) {
        return "TuxunOpen App 资料"
    }
    return name + " · TuxunOpen 资料"
}

// detail-print (v10.528.0): escape catalog
// text before it goes into the sheet, so
// angle brackets in a description stay
// words on paper, never layout commands.
internal fun detailPrintEscape(
    text: String,
): String {
    var out = ""
    for (ch in text) {
        out += when (ch) {
            '&' -> "&amp;"
            '<' -> "&lt;"
            '>' -> "&gt;"
            '"' -> "&quot;"
            '\'' -> "&#39;"
            else -> ch.toString()
        }
    }
    return out
}

// detail-print (v10.528.0): markdown marks
// are not printed; heading hashes and
// bullet heads become plain lines, link
// syntax keeps its words. Paragraph breaks
// stay, so the sheet reads like the page.
internal fun detailPrintPlainText(
    text: String,
): String {
    var out = ""
    var first = true
    for (rawLine in text.lines()) {
        var line = rawLine.trim()
        while (line.startsWith("#")) {
            line = line.substring(1).trim()
        }
        if (line.startsWith("- ") ||
            line.startsWith("* ")
        ) {
            line = "• " + line.substring(2).trim()
        }
        line = line.replace("**", "")
            .replace("`", "")
        var plain = ""
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            if (ch == '[') {
                val close = line.indexOf("](", i)
                val end = if (close >= 0) {
                    line.indexOf(')', close + 2)
                } else {
                    -1
                }
                if (close > i && end > close) {
                    plain += line.substring(i + 1, close)
                    i = end + 1
                    continue
                }
            }
            plain += ch
            i++
        }
        if (!first) out += "\n"
        first = false
        out += plain
    }
    return out.trim()
}

internal fun detailPrintRow(
    label: String,
    value: String,
): String {
    return "<tr><th>" + detailPrintEscape(label) +
        "</th><td>" + detailPrintEscape(value) +
        "</td></tr>"
}

internal fun detailPrintSection(
    title: String,
    body: String,
): String {
    if (body.isBlank()) return ""
    return "<h2>" + detailPrintEscape(title) +
        "</h2><div class=\"body\">" +
        detailPrintEscape(body) + "</div>"
}

// detail-print (v10.528.0): the whole sheet.
// Unknown stays unknown: no recorded size
// says so, an uncollected permission list
// says that is not "asks for nothing", a
// missing intro or notes section is simply
// absent. Same facts the detail page and
// the share card already show.
internal fun detailPrintHtml(
    app: CatalogApp,
): String {
    val version = if (app.versionName.isNotBlank()) {
        app.versionName
    } else if (app.version.isNotBlank()) {
        app.version
    } else {
        "未记录"
    }
    val author = if (app.author.isNotBlank()) {
        app.author
    } else {
        "未记录"
    }
    val category = if (app.category.isNotBlank()) {
        app.category
    } else {
        "未记录"
    }
    val license = if (app.license.isNotBlank() &&
        app.license != app.licenseName
    ) {
        app.licenseName + "（" + app.license + "）"
    } else {
        app.licenseName
    }
    var link = ""
    val sourceUrl = app.sourceUrl
    val sourceRepo = app.sourceRepo
    if (sourceUrl != null && sourceUrl.isNotBlank()) {
        link = sourceUrl
    } else if (sourceRepo != null &&
        sourceRepo.isNotBlank()
    ) {
        link = "https://github.com/" + sourceRepo
    }
    var html = "<!DOCTYPE html><html><head>" +
        "<meta charset=\"utf-8\">" +
        "<meta name=\"viewport\" " +
        "content=\"width=device-width\">" +
        "<style>" +
        "body{font-family:sans-serif;color:#111;" +
        "margin:36px;line-height:1.65;" +
        "font-size:15px}" +
        "h1{font-size:26px;margin:0 0 6px;" +
        "line-height:1.3;word-break:break-word}" +
        "h2{font-size:18px;margin:26px 0 8px}" +
        ".intro{color:#444;font-size:16px;" +
        "margin:0 0 18px;white-space:pre-wrap;" +
        "word-break:break-word}" +
        "table{border-collapse:collapse;width:100%}" +
        "th{text-align:left;color:#555;" +
        "font-weight:normal;width:96px;" +
        "padding:5px 12px 5px 0;" +
        "vertical-align:top;white-space:nowrap}" +
        "td{padding:5px 0;word-break:break-all}" +
        ".body{white-space:pre-wrap;" +
        "word-break:break-word}" +
        ".foot{margin-top:32px;color:#666;" +
        "font-size:13px;border-top:1px solid #ccc;" +
        "padding-top:10px}" +
        "</style></head><body>"
    html += "<h1>" + detailPrintEscape(app.name) +
        "</h1>"
    if (app.intro.isNotBlank()) {
        html += "<p class=\"intro\">" +
            detailPrintEscape(
                detailPrintPlainText(app.intro)
            ) + "</p>"
    }
    html += "<table>"
    html += detailPrintRow("作者", author)
    html += detailPrintRow("分类", category)
    html += detailPrintRow("版本", version)
    html += detailPrintRow(
        "发布日期",
        formatDate(app.publishedAt),
    )
    if (app.isExternal) {
        html += detailPrintRow(
            "下载方式",
            "官方外链：许可证不允许商店内" +
                "下载，去作者官方页面获取",
        )
    } else {
        html += detailPrintRow(
            "安装包大小",
            formatSize(app.apkSize),
        )
        html += detailPrintRow(
            "下载方式",
            "在 TuxunOpen 里下载，安装包" +
                "直连作者官方渠道",
        )
    }
    html += detailPrintRow("许可证", license)
    html += detailPrintRow("官方来源", app.sourceLabel)
    if (link.isNotBlank()) {
        html += detailPrintRow("官方链接", link)
    }
    if (app.packageName.isNotBlank()) {
        html += detailPrintRow("包名", app.packageName)
    }
    html += "</table>"
    val description = detailPrintPlainText(
        app.description
    )
    val introPlain = detailPrintPlainText(app.intro)
    if (description.isNotBlank() &&
        description != introPlain
    ) {
        html += detailPrintSection("介绍", description)
    }
    html += detailPrintSection(
        "更新说明",
        detailPrintPlainText(app.releaseNotes),
    )
    if (app.permissions.isEmpty()) {
        html += detailPrintSection(
            "权限清单",
            "目录还没收集到这个 App 的权限" +
                "清单，这不代表它不申请权限；" +
                "安装时系统弹的权限说明为准。",
        )
    } else {
        var perms = ""
        var firstPerm = true
        for (perm in app.permissions) {
            if (!firstPerm) perms += "、"
            firstPerm = false
            perms += perm
        }
        html += detailPrintSection(
            "权限清单（" + app.permissions.size +
                " 项）",
            perms,
        )
    }
    html += "<div class=\"foot\">" +
        "来自 TuxunOpen · GitHub 与 F-Droid " +
        "开源 App 精选。打印的是目录资料，" +
        "版本和链接以官方页面为准。" +
        "</div></body></html>"
    return html
}

// qr-code (v10.529.0): the store encodes
// two things it already hands out as
// text -- the detail official link (same
// derivation as the share card) and the
// favorites short code (same sorted ids,
// same compact code as copy). Captions
// say what a scan really opens; a code
// over QR capacity is refused in words,
// never shown as an unscannable blur.
internal fun qrCodeDetailCaption(
    appName: String,
    external: Boolean,
): String {
    val name = appName.trim()
    val shown = if (name.isEmpty()) {
        "这个 App"
    } else {
        name
    }
    return if (external) {
        "朋友扫一下就打开 " + shown +
            " 的作者官方页，下载在官方页" +
            "办，商店不经手它的安装包。"
    } else {
        "朋友扫一下就打开 " + shown +
            " 的官方链接，能看源码和" +
            "发布页；想在店里装，回到" +
            "详情页点下载就行。"
    }
}

internal fun qrCodeNoLinkText(
    appName: String,
): String {
    val name = appName.trim()
    val shown = if (name.isEmpty()) {
        "这个 App"
    } else {
        name
    }
    return "目录里没记 " + shown +
        " 的官方链接，二维码生成不了。" +
        "可以用「分享卡片」把介绍发给朋友。"
}

internal fun qrCodeFavCaption(
    count: Int,
): String {
    return "共 " + count.toString() +
        " 个收藏。朋友扫到的是收藏" +
        "短码，粘贴到「收藏夹分享」页" +
        "就能导入这份名单，不含安装包。"
}

internal fun qrCodeFavTooLongText(
    count: Int,
    length: Int,
): String {
    return "共 " + count.toString() +
        " 个收藏，短码有 " +
        length.toString() +
        " 个字，超过二维码能装的容量，" +
        "生成不了，也不摆糊成一团的" +
        "假码。改用「复制收藏短码」或" +
        "「分享收藏夹」发给朋友，" +
        "名单一条不少。"
}

internal fun qrCodeSaveFeedbackText(
    ok: Boolean,
): String {
    return if (ok) {
        "已保存到相册的 TuxunOpen 文件夹。"
    } else {
        "保存到相册失败，换复制下面的" +
            "文字发给朋友试试。"
    }
}

internal fun qrCodeCopyFeedbackText(
    ok: Boolean,
    isLink: Boolean,
): String {
    if (ok) {
        return if (isLink) {
            "官方链接已复制。"
        } else {
            "收藏短码已复制。"
        }
    }
    return "复制失败，文本太长或剪贴板忙，" +
        "改用保存到相册再发。"
}

// qr-scan-image (v10.535.0): the other
// half of the favorites QR code. A
// friend sends the QR image into a
// chat; picking that image here
// decodes it on-device and fills the
// import box with the short code, so
// nobody has to scan it with another
// tool, copy, and paste back. Only a
// favorites short code fills the box;
// a link code or other text is named
// as what it is and changes nothing.
internal fun qrScanFilledText(): String {
    return "已从图片识别出收藏短码，" +
        "填进上面的导入框了。点「预览" +
        "导入内容」先看清有几个，再决定" +
        "导不导；你现在的收藏还没动。"
}

internal fun qrScanLinkText(): String {
    return "这张二维码里是链接，不是" +
        "收藏短码，导入框没有动。详情" +
        "页的二维码是给朋友扫开官方页" +
        "的；导收藏要用收藏夹分享页" +
        "生成的收藏二维码。"
}

internal fun qrScanOtherText(): String {
    return "这张二维码里是别的文字，" +
        "不是收藏短码，导入框没有动。" +
        "导收藏要用收藏夹分享页生成的" +
        "收藏二维码。"
}

internal fun qrScanNotFoundText(): String {
    return "这张图里没认出二维码。" +
        "换一张二维码占画面大些、清楚" +
        "些的图试试，或者改用复制短码" +
        "粘贴进来。"
}

internal fun qrScanUnreadableText(): String {
    return "这张图读不出来，可能是" +
        "文件损坏或来源失效了。换一张" +
        "图试试，或者改用复制短码粘贴" +
        "进来。"
}

// apk-open (v10.530.0): a package handed
// in from a file manager or a chat
// download is shown before it is
// installed: what it is, how it
// compares with the installed version
// and with the catalog, and every
// refusal the system would give,
// said here first in plain words.
internal fun apkOpenLoadingText(): String {
    return "正在复制并看这个安装包，" +
        "大包要等一会儿。复制只进商店" +
        "自己的缓存，不联网、不上传。"
}

internal fun apkOpenErrorText(
    kind: Int,
): String {
    return when (kind) {
        0 -> "这个文件是空的，不是能装的" +
            "安装包。确认发你的人发的是" +
            "完整的 .apk 文件再打开。"
        1 -> "这个文件不是能安装的 APK，" +
            "商店看不出它是什么。确认" +
            "后缀是 .apk、文件没下坏，" +
            "再重新打开。"
        else -> "没复制成，来源文件可能" +
            "已经被删或移走，也可能是" +
            "手机存储不够。回到文件原来" +
            "的位置再打开一次。"
    }
}

internal fun apkOpenVersionText(
    versionName: String,
    versionCode: Long,
): String {
    val name = versionName.trim()
    val shown = if (name.isEmpty()) {
        "没写版本号"
    } else {
        name
    }
    return "版本 " + shown + "（内部号 " +
        versionCode.toString() + "）"
}

internal fun apkOpenSdkText(
    minSdk: Int,
    targetSdk: Int,
): String {
    if (minSdk <= 0 && targetSdk <= 0) {
        return "最低安卓版本没读到。"
    }
    var text = ""
    if (minSdk > 0) {
        text += "最低要安卓 API " +
            minSdk.toString() + " 才能装"
    }
    if (targetSdk > 0) {
        if (text.isNotEmpty()) {
            text += "，"
        }
        text += "按 API " +
            targetSdk.toString() + " 打包"
    }
    return text + "。"
}

internal fun apkOpenInstalledText(
    installedName: String,
    installedCode: Long,
    archiveCode: Long,
): String {
    if (installedCode <= 0L) {
        return "手机里还没装这个 App，" +
            "装上就是全新安装。"
    }
    val name = installedName.trim()
    val shown = if (name.isEmpty()) {
        "没写版本号"
    } else {
        name
    }
    val head = "手机里已装 " + shown +
        "（内部号 " +
        installedCode.toString() + "）"
    return when {
        archiveCode > installedCode ->
            head + "，这个包比已装的新，" +
                "装上就是升级，数据保留。"
        archiveCode == installedCode ->
            head + "，这个包和已装的是" +
                "同一版，装上是重装一遍，" +
                "数据保留。"
        else -> head + "，这个包比已装的" +
            "旧，系统不让降级覆盖安装，" +
            "点了安装也会被系统拒掉。" +
            "真要装旧版得先卸载现在的" +
            "版本，数据会清掉。"
    }
}

internal fun apkOpenCertMismatchText(
): String {
    return "这个包的签名和手机里已装" +
        "版本的不一样，没法直接覆盖" +
        "安装，点了安装也会被系统" +
        "拒掉。想换这个来源的版本，" +
        "需要先卸载旧的再装，数据" +
        "会清掉。"
}

internal fun apkOpenCatalogText(
    catalogLoaded: Boolean,
    matchName: String,
    matchVersionName: String,
    matchVersionCode: Long,
    archiveCode: Long,
    matchCount: Int,
    external: Boolean,
): String {
    if (!catalogLoaded) {
        return "目录还没加载完，暂时" +
            "对不上这个包在不在目录里；" +
            "等一会儿这行会自己更新。"
    }
    if (matchCount <= 0) {
        return "目录里没有这个包名，" +
            "商店不认识它，装不装你" +
            "自己判断，来源不明就别装。"
    }
    val name = matchName.trim()
    val shown = if (name.isEmpty()) {
        "这个 App"
    } else {
        name
    }
    var text = "目录里有 " + shown
    if (matchCount > 1) {
        text += "（同包名共 " +
            matchCount.toString() +
            " 条，下面打开的是第一条）"
    }
    val version = matchVersionName.trim()
    if (version.isNotEmpty()) {
        text += "，目录记的版本是 " +
            version
    }
    if (matchVersionCode > 0L) {
        text += when {
            archiveCode > matchVersionCode ->
                "，这个文件比目录记的还新。"
            archiveCode == matchVersionCode ->
                "，和这个文件是同一版。"
            else -> "，这个文件比目录" +
                "记的旧，详情页能下更新的。"
        }
    } else {
        text += "。"
    }
    if (external) {
        text += "它在目录里标的是官方" +
            "外链，店内不提供它的下载；" +
            "这个文件是你自己打开的，" +
            "商店不经手分发。"
    }
    return text
}

internal fun apkOpenPermissionsText(
    count: Int,
    names: String,
): String {
    if (count <= 0) {
        return "这个包没有声明要申请" +
            "的权限。"
    }
    return "申请 " + count.toString() +
        " 项权限：" + names + "。"
}

internal fun apkOpenInstallFeedbackText(
    code: Int,
): String {
    return when (code) {
        0 -> "已打开系统安装，装不装" +
            "在系统弹窗里确认；装完" +
            "回来这一页还在。"
        1 -> "还没允许 TuxunOpen 安装" +
            "应用，已打开系统设置，" +
            "允许后回来再点「安装" +
            "这个包」。"
        else -> "系统安装没打开。" +
            "可以再点一次，还不行就" +
            "回文件管理器用系统安装器" +
            "打开这个文件。"
    }
}

// widget-configure (v10.536.0): each
// placed home-screen widget picks what
// it shows when it is placed (and, on
// launchers that support it, by
// long-pressing it later): updates
// first (the old look), updates only,
// or recommendations only. The mode is
// stored per widget id on this phone
// only; every mode reads the same
// local snapshot, so the update count
// never changes with the mode.
internal fun widgetModeTitleText(
    mode: String,
): String {
    return when (mode) {
        "updates_only" -> "只看更新"
        "recommend_only" -> "只看推荐"
        else -> "更新优先"
    }
}

internal fun widgetModeDescText(
    mode: String,
): String {
    return when (mode) {
        "updates_only" ->
            "只列等着更新的应用，" +
                "都最新时就明说都最新。"
        "recommend_only" ->
            "只列给你推荐的应用，" +
                "不被待更新数占住。"
        else ->
            "有待更新先列待更新，" +
                "没有再列推荐，就是" +
                "小部件一直以来的样子。"
    }
}

internal fun widgetModeHeadlineText(
    mode: String,
    snapshotHeadline: String,
): String {
    if (mode == "recommend_only") {
        return "为你推荐"
    }
    return snapshotHeadline
}

internal fun widgetModeSubText(
    mode: String,
    snapshotSubHeadline: String,
    recommendationCount: Int,
): String {
    if (mode != "recommend_only") {
        return snapshotSubHeadline
    }
    if (recommendationCount > 0) {
        return "给你推荐了 " +
            recommendationCount.toString() +
            " 个应用，点一行看详情"
    }
    return "打开商店看看开源应用"
}

internal fun widgetModeEmptyLineText(
    mode: String,
): String {
    if (mode == "updates_only") {
        return "都最新，没有等着更新的应用"
    }
    return "打开 TuxunOpen 看看开源应用"
}

internal fun widgetModeRootTargetText(
    mode: String,
): String {
    if (mode == "recommend_only") {
        return "recommend"
    }
    return "updates"
}

// voice-search (v10.537.0): search box
// microphone wording. Plain funs,
// ordinary concatenation only.
internal fun voiceSearchPromptText(): String {
    return "说出应用名、作者或包名"
}

internal fun voiceSearchFilledText(
    word: String,
): String {
    return "已按你说的填好「" + word +
        "」，识别不对可以直接改，" +
        "或清空重新说。"
}

internal fun voiceSearchFeedbackText(
    kind: Int,
): String {
    return when (kind) {
        1 -> "离线模式开着，没法语音搜索：" +
            "识别多半要联网，商店不会" +
            "偷偷打开。关掉离线模式再点" +
            "麦克风，或直接打字。"
        2 -> "这台手机没有可用的语音" +
            "识别服务，语音搜索用不了，" +
            "直接打字吧。"
        else -> "这次没听清，搜索框里" +
            "原来的字没动。再点麦克风" +
            "说一次，或直接打字。"
    }
}

// process-text (v10.538.0): note under
// the search box when the words came
// from text selected in another app,
// kept apart from the share-in note
// so the origin is never misstated.
// Plain fun, ordinary concatenation.
internal fun selectedSearchNoteText(
    query: String,
): String {
    return "从选中的文字打开的：目录里" +
        "没直接对上，先按「" + query +
        "」帮你搜，改词就能重搜。"
}

// market-link (v10.539.0): note under
// the search box when the words came
// from another app's store link,
// kept apart from the share-in and
// selected-text notes so the origin
// is never misstated. Plain fun,
// ordinary concatenation.
internal fun marketSearchNoteText(
    query: String,
): String {
    return "从商店链接打开的：目录里" +
        "没直接对上，先按「" + query +
        "」帮你搜，改词就能重搜。"
}

// drag-drop (v10.545.0): note under
// the search box when the words were
// dragged into the store from
// another window, kept apart from
// the share-in, selected-text and
// store-link notes so the origin is
// never misstated. Plain fun,
// ordinary concatenation.
internal fun droppedSearchNoteText(
    query: String,
): String {
    return "拖进商店打开的：目录里" +
        "没直接对上，先按「" + query +
        "」帮你搜，改词就能重搜。"
}
