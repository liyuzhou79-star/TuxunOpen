package com.tuxunopen.android.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * v2.0.0 data layer: the milestone audit data.
 *
 * Two derived, storage-free reports:
 * - [FeatureChecklist]: every user-facing feature shipped up to
 * and including v2.0.0, grouped, with the entry path a user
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
 * One shipped feature. [entry] is the tap path from the bottom
 * bar, e.g. "我的 → 下载队列", so the checklist can be used as a
 * "where is that thing" index, not just a trophy list.
 * [sinceVersion] is the version that introduced the feature
 * (checked against the release notes / design cards, not
 * guessed); [note] carries later expansions worth knowing.
 */
data class FeatureChecklistItem(
    val id: String,
    val group: FeatureGroup,
    val title: String,
    val description: String,
    val entry: String,
    val sinceVersion: String,
    val note: String = "",
) {
    /** "v0.6.0 起" for the row's version chip. */
    val sinceLabel: String get() = "v$sinceVersion 起"

    /** True when [query] hits title/description/entry/note. */
    fun matches(query: String): Boolean {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return true
        return title.lowercase(Locale.ROOT).contains(q) ||
        description.lowercase(Locale.ROOT).contains(q) ||
        entry.lowercase(Locale.ROOT).contains(q) ||
        note.lowercase(Locale.ROOT).contains(q) ||
        group.label.contains(q)
    }
}

object FeatureChecklist {

    /**
     * Every user-facing feature as of v2.0.0. Order inside a
     * group is roughly "most used first", not chronological.
     */
    val items: List<FeatureChecklistItem> = listOf(
        // ---- 找应用 ----
        FeatureChecklistItem(
            id = "home", group = FeatureGroup.DISCOVER,
            title = "首页推荐与分区",
            description = "精选、最近更新、大家都在用等分区，一页逛完目录",
            entry = "底部「首页」", sinceVersion = "0.1.0",
            note = "分区可在「首页区块」里自定义显隐和顺序",
        ),
        FeatureChecklistItem(
            id = "category", group = FeatureGroup.DISCOVER,
            title = "分类浏览",
            description = "按工具系统、浏览器隐私等分类看 App，精选排前面",
            entry = "底部「分类」", sinceVersion = "0.1.0",
        ),
        FeatureChecklistItem(
            id = "search", group = FeatureGroup.DISCOVER,
            title = "搜索",
            description = "按名称、作者、包名搜，热门词和结果数都看得见",
            entry = "首页顶部搜索入口", sinceVersion = "0.1.0",
        ),
        FeatureChecklistItem(
            id = "search-filters", group = FeatureGroup.DISCOVER,
            title = "搜索筛选与排序",
            description = "按来源、许可证、大小、质量等组合筛选和排序",
            entry = "搜索页筛选行", sinceVersion = "0.1.6",
            note = "v1.1.0 起可多条件组合",
        ),
        FeatureChecklistItem(
            id = "pinyin-search", group = FeatureGroup.DISCOVER,
            title = "拼音与模糊搜索",
            description = "打拼音首字母也能搜到，拼错一点也能纠回来",
            entry = "首页顶部搜索入口", sinceVersion = "1.5.0",
            note = "首字母搜索 v0.8.0 已有",
        ),
        FeatureChecklistItem(
            id = "search-history", group = FeatureGroup.DISCOVER,
            title = "搜索历史",
            description = "搜过的词记下来，可单删、可清空",
            entry = "搜索页", sinceVersion = "0.1.2",
        ),
        FeatureChecklistItem(
            id = "saved-search", group = FeatureGroup.DISCOVER,
            title = "保存的搜索条件",
            description = "常用筛选存下来置顶，下次一键套用",
            entry = "搜索页", sinceVersion = "1.3.0",
        ),
        FeatureChecklistItem(
            id = "recently-viewed", group = FeatureGroup.DISCOVER,
            title = "最近看过",
            description = "刚看过的 App 在首页留个入口，可清空",
            entry = "底部「首页」", sinceVersion = "0.1.7",
        ),
        FeatureChecklistItem(
            id = "random-pick", group = FeatureGroup.DISCOVER,
            title = "随便逛逛",
            description = "随机挑一个 App 打开，适合没目标时翻翻",
            entry = "底部「首页」", sinceVersion = "0.1.7",
        ),
        FeatureChecklistItem(
            id = "newly-added", group = FeatureGroup.DISCOVER,
            title = "新收录日志",
            description = "目录最近新进了哪些 App，一页看清",
            entry = "我的 → 新收录日志", sinceVersion = "0.7.0",
        ),
        FeatureChecklistItem(
            id = "smart-recommend", group = FeatureGroup.DISCOVER,
            title = "为你推荐",
            description = "按你的收藏、评分和已装分类在本地算推荐，并写明理由",
            entry = "我的 → 为你推荐", sinceVersion = "1.6.0",
            note = "只在本机算，不上传任何数据",
        ),
        FeatureChecklistItem(
            id = "category-depth", group = FeatureGroup.DISCOVER,
            title = "分类深度",
            description = "每个分类的趋势、活跃榜和质量榜",
            entry = "分类页 / 我的 → 分类深度", sinceVersion = "1.6.0",
        ),
        FeatureChecklistItem(
            id = "compare", group = FeatureGroup.DISCOVER,
            title = "应用对比",
            description = "选两个 App 并排比版本、大小、许可证等十几项",
            entry = "我的 → 应用对比", sinceVersion = "1.2.0",
            note = "v1.8.0 起可导出文本 / Markdown / JSON",
        ),
        // ---- 详情与信任 ----
        FeatureChecklistItem(
            id = "detail", group = FeatureGroup.DETAIL,
            title = "详情大白话",
            description = "作者、来源、许可证、版本大小和「来源靠谱吗」一次讲清",
            entry = "点任意 App 卡片", sinceVersion = "0.1.1",
        ),
        FeatureChecklistItem(
            id = "screenshots", group = FeatureGroup.DETAIL,
            title = "官方截图画廊",
            description = "作者官方截图横滑看，可全屏放大",
            entry = "App 详情页", sinceVersion = "0.8.0",
            note = "截图数据 v0.1.3 起收录，没有就不显示、不造假图",
        ),
        FeatureChecklistItem(
            id = "permissions", group = FeatureGroup.DETAIL,
            title = "权限大白话",
            description = "权限按用途分组解释，风险项单独标出来",
            entry = "App 详情页", sinceVersion = "0.2.2",
            note = "已装的读真实权限；未装的用目录数据，没有就明说",
        ),
        FeatureChecklistItem(
            id = "licenses", group = FeatureGroup.DETAIL,
            title = "许可证说明库",
            description = "GPL、Apache、MIT 等许可证到底啥意思，大白话版",
            entry = "我的 → 许可证说明", sinceVersion = "0.1.8",
        ),
        FeatureChecklistItem(
            id = "version-history", group = FeatureGroup.DETAIL,
            title = "版本历史",
            description = "这个 App 以前的版本和每次更新了什么",
            entry = "App 详情页", sinceVersion = "0.6.0",
        ),
        FeatureChecklistItem(
            id = "similar", group = FeatureGroup.DETAIL,
            title = "同类与同作者推荐",
            description = "详情页底部推同分类、同作者的 App，并说明理由",
            entry = "App 详情页底部", sinceVersion = "0.1.6",
        ),
        FeatureChecklistItem(
            id = "personal-rating", group = FeatureGroup.DETAIL,
            title = "个人评分与笔记",
            description = "给 App 打自己的分、记一句话，只存在本机",
            entry = "App 详情页 / 我的 → 我的评分",
            sinceVersion = "1.4.0",
        ),
        FeatureChecklistItem(
            id = "share-card", group = FeatureGroup.DETAIL,
            title = "分享与分享卡图片",
            description = "把 App 分享给朋友，可生成一张带图标的卡片图",
            entry = "App 详情页分享按钮", sinceVersion = "1.9.0",
            note = "文字分享 v0.1.3 已有；个人笔记默认不进分享卡",
        ),
        // ---- 下载与安装 ----
        FeatureChecklistItem(
            id = "in-store-download", group = FeatureGroup.DOWNLOAD,
            title = "商店内下载与校验安装",
            description = "在商店里直接下载，装之前核包名、校验值和签名",
            entry = "App 详情页安装按钮", sinceVersion = "0.1.0",
            note = "包只从作者官方源下，本站不存包、不做镜像",
        ),
        FeatureChecklistItem(
            id = "external-link", group = FeatureGroup.DOWNLOAD,
            title = "官方外链",
            description = "许可证不允许代下发的项目，跳官方页自己下载",
            entry = "App 详情页", sinceVersion = "0.1.1",
        ),
        FeatureChecklistItem(
            id = "download-queue", group = FeatureGroup.DOWNLOAD,
            title = "下载队列",
            description = "排队、进行、完成统一管理，并发数可调",
            entry = "我的 → 下载队列", sinceVersion = "0.1.4",
        ),
        FeatureChecklistItem(
            id = "resume-retry", group = FeatureGroup.DOWNLOAD,
            title = "断点续传与自动重试",
            description = "断网或失败后从已下的地方接着下，自动重试几次",
            entry = "下载时自动", sinceVersion = "0.6.0",
        ),
        FeatureChecklistItem(
            id = "pause-cancel", group = FeatureGroup.DOWNLOAD,
            title = "暂停 / 继续 / 取消下载",
            description = "单个和全部下载都能暂停、继续或取消",
            entry = "下载队列 / App 详情页", sinceVersion = "1.1.0",
            note = "取消下载 v0.5.0 已有，真暂停 v1.1.0 接线",
        ),
        FeatureChecklistItem(
            id = "speed-limit", group = FeatureGroup.DOWNLOAD,
            title = "下载限速",
            description = "给下载设个速度上限，不抢别的 App 的网",
            entry = "我的 → 设置", sinceVersion = "1.2.0",
        ),
        FeatureChecklistItem(
            id = "offline-packages", group = FeatureGroup.DOWNLOAD,
            title = "离线安装包",
            description = "下好的安装包留着，没网也能装，可清理",
            entry = "我的 → 离线安装包", sinceVersion = "0.7.0",
        ),
        FeatureChecklistItem(
            id = "download-records", group = FeatureGroup.DOWNLOAD,
            title = "下载记录",
            description = "下过哪些 App、成没成、下了多大，都能查",
            entry = "我的 → 下载记录", sinceVersion = "0.1.0",
        ),
        FeatureChecklistItem(
            id = "traffic-stats", group = FeatureGroup.DOWNLOAD,
            title = "流量统计",
            description = "下载用了多少流量，按网络类型估算并明说估算",
            entry = "我的 → 流量统计", sinceVersion = "1.6.0",
        ),
        FeatureChecklistItem(
            id = "monthly-report", group = FeatureGroup.DOWNLOAD,
            title = "存储与流量月报",
            description = "按月的流量和存储占用，可导出",
            entry = "我的 → 存储与流量月报", sinceVersion = "1.8.0",
        ),
        FeatureChecklistItem(
            id = "storage-manager", group = FeatureGroup.DOWNLOAD,
            title = "存储占用管理",
            description = "缓存、离线包、记录各占多少，一键清理",
            entry = "我的 → 存储占用管理", sinceVersion = "1.3.0",
        ),
        // ---- 更新与提醒 ----
        FeatureChecklistItem(
            id = "updates", group = FeatureGroup.UPDATES,
            title = "更新检测",
            description = "本机已装 App 和目录版本对比，有新版列出来",
            entry = "底部「更新」", sinceVersion = "0.1.0",
            note = "签名和目录不一致的单独标注，不强行覆盖",
        ),
        FeatureChecklistItem(
            id = "batch-update", group = FeatureGroup.UPDATES,
            title = "批量更新",
            description = "全部更新一次排队下完，总进度、速度、剩余都看得见",
            entry = "底部「更新」", sinceVersion = "0.7.0",
        ),
        FeatureChecklistItem(
            id = "ignore-updates", group = FeatureGroup.UPDATES,
            title = "忽略更新",
            description = "某个 App 的新版先不看，可批量忽略和恢复",
            entry = "底部「更新」", sinceVersion = "0.1.7",
        ),
        FeatureChecklistItem(
            id = "changelog-aggregate", group = FeatureGroup.UPDATES,
            title = "更新日志聚合",
            description = "所有可更新 App 的更新说明一页看完",
            entry = "我的 → 更新日志聚合", sinceVersion = "1.3.0",
        ),
        FeatureChecklistItem(
            id = "app-subscription", group = FeatureGroup.UPDATES,
            title = "单应用更新订阅",
            description = "盯住某个 App，它一更新就提醒你",
            entry = "App 详情页", sinceVersion = "1.2.0",
        ),
        FeatureChecklistItem(
            id = "catalog-subscription", group = FeatureGroup.UPDATES,
            title = "分类 / 作者订阅",
            description = "订阅一个分类或作者，有新 App 收录就提醒",
            entry = "我的 → 订阅管理", sinceVersion = "1.9.0",
        ),
        FeatureChecklistItem(
            id = "update-policy", group = FeatureGroup.UPDATES,
            title = "更新策略",
            description = "自动更新的时段、仅充电、仅 Wi-Fi 组合条件",
            entry = "我的 → 更新策略", sinceVersion = "1.7.0",
        ),
        FeatureChecklistItem(
            id = "inbox", group = FeatureGroup.UPDATES,
            title = "通知中心",
            description = "更新、下载完成、目录变更统一收件箱",
            entry = "我的 → 通知中心", sinceVersion = "1.5.0",
        ),
        FeatureChecklistItem(
            id = "self-update", group = FeatureGroup.UPDATES,
            title = "商店自查更新",
            description = "TuxunOpen 自己有新版时在商店里就能更新",
            entry = "我的 → 设置 / 关于", sinceVersion = "0.1.9",
        ),
        // ---- 我的与收藏 ----
        FeatureChecklistItem(
            id = "favorites", group = FeatureGroup.PERSONAL,
            title = "收藏与分组",
            description = "收藏 App、自建分组、按组批量下载",
            entry = "我的 → 我的收藏", sinceVersion = "0.1.2",
            note = "分组 v1.3.0 加入",
        ),
        FeatureChecklistItem(
            id = "favorites-share", group = FeatureGroup.PERSONAL,
            title = "收藏夹分享与导入",
            description = "收藏夹生成分享文本或短码，别人粘贴就能导入",
            entry = "我的 → 收藏夹分享", sinceVersion = "1.7.0",
            note = "导入前有预览，确认了才落盘",
        ),
        FeatureChecklistItem(
            id = "installed", group = FeatureGroup.PERSONAL,
            title = "已装清单",
            description = "目录里你装了哪些、占多大，可导出清单",
            entry = "我的 → 已装清单", sinceVersion = "0.1.0",
        ),
        FeatureChecklistItem(
            id = "batch-manage", group = FeatureGroup.PERSONAL,
            title = "批量管理",
            description = "已装 App 批量更新、卸载、导出",
            entry = "我的 → 批量管理", sinceVersion = "1.5.0",
        ),
        FeatureChecklistItem(
            id = "app-health", group = FeatureGroup.PERSONAL,
            title = "应用健康体检",
            description = "已装 App 的过期、停更、权限风险一页报告",
            entry = "我的 → 应用健康体检", sinceVersion = "1.6.0",
        ),
        FeatureChecklistItem(
            id = "share-my-list", group = FeatureGroup.PERSONAL,
            title = "分享我的清单",
            description = "收藏和已装的 App 一键分享成文本",
            entry = "我的 → 分享我的清单", sinceVersion = "0.1.9",
        ),
        // ---- 目录与统计 ----
        FeatureChecklistItem(
            id = "store-stats", group = FeatureGroup.CATALOG,
            title = "商店统计",
            description = "收录了多少、都从哪来、体积分布",
            entry = "我的 → 商店统计", sinceVersion = "0.1.3",
        ),
        FeatureChecklistItem(
            id = "catalog-health", group = FeatureGroup.CATALOG,
            title = "目录健康度",
            description = "图标、截图、权限清单的覆盖率和缺口名单",
            entry = "我的 → 目录健康度", sinceVersion = "0.8.0",
        ),
        FeatureChecklistItem(
            id = "catalog-distribution", group = FeatureGroup.CATALOG,
            title = "目录分布",
            description = "许可证、来源、体积等多个维度的分布图",
            entry = "我的 → 目录分布", sinceVersion = "1.7.0",
        ),
        FeatureChecklistItem(
            id = "catalog-changes", group = FeatureGroup.CATALOG,
            title = "目录变更中心",
            description = "目录每次刷新新增、移除、更新了什么",
            entry = "我的 → 目录变更中心", sinceVersion = "1.4.0",
        ),
        FeatureChecklistItem(
            id = "catalog-coverage", group = FeatureGroup.CATALOG,
            title = "目录覆盖报告",
            description = "目录规模和每项资料的覆盖率，缺口点名到 App",
            entry = "我的 → 目录覆盖报告", sinceVersion = "2.0.0",
            note = "本版新增",
        ),
        FeatureChecklistItem(
            id = "feature-checklist", group = FeatureGroup.CATALOG,
            title = "全功能清单",
            description = "商店全部功能一页核对，写明入口在哪",
            entry = "我的 → 全功能清单", sinceVersion = "2.0.0",
            note = "本版新增，也就是你正在看的这页",
        ),
        FeatureChecklistItem(
            id = "catalog-mirror", group = FeatureGroup.CATALOG,
            title = "目录镜像源",
            description = "官方源拉不到时自动换公共镜像，界面明说当前源",
            entry = "我的 → 设置", sinceVersion = "1.3.0",
            note = "镜像只供目录数据，安装包仍从官方源下",
        ),
        FeatureChecklistItem(
            id = "offline-catalog", group = FeatureGroup.CATALOG,
            title = "离线目录兜底",
            description = "没网也能逛缓存或包内目录，顶部如实标注离线",
            entry = "打开商店自动", sinceVersion = "0.1.0",
        ),
        // ---- 设置与系统 ----
        FeatureChecklistItem(
            id = "settings", group = FeatureGroup.SETTINGS,
            title = "设置",
            description = "目录刷新、仅 Wi-Fi 下载、提醒等开关",
            entry = "我的 → 设置", sinceVersion = "0.1.0",
        ),
        FeatureChecklistItem(
            id = "appearance", group = FeatureGroup.SETTINGS,
            title = "外观与字号",
            description = "深色、AMOLED 纯黑、动态颜色和多档字号",
            entry = "我的 → 设置", sinceVersion = "0.1.8",
            note = "AMOLED 档 v0.8.0 加入",
        ),
        FeatureChecklistItem(
            id = "home-layout", group = FeatureGroup.SETTINGS,
            title = "首页区块自定义",
            description = "首页各分区显隐和顺序自己排",
            entry = "我的 → 首页区块", sinceVersion = "1.4.0",
        ),
        FeatureChecklistItem(
            id = "backup", group = FeatureGroup.SETTINGS,
            title = "备份导出与导入",
            description = "收藏、设置、订阅等打包成文本，换机粘贴恢复",
            entry = "我的 → 设置", sinceVersion = "0.8.0",
        ),
        FeatureChecklistItem(
            id = "widget", group = FeatureGroup.SETTINGS,
            title = "桌面小部件",
            description = "桌面上直接看待更新数和推荐，点进去就是对应页",
            entry = "我的 → 桌面小部件", sinceVersion = "1.8.0",
        ),
        FeatureChecklistItem(
            id = "shortcuts", group = FeatureGroup.SETTINGS,
            title = "长按快捷方式",
            description = "长按商店图标直达更新、收藏、推荐等页",
            entry = "桌面长按 TuxunOpen 图标", sinceVersion = "1.7.0",
        ),
        FeatureChecklistItem(
            id = "onboarding", group = FeatureGroup.SETTINGS,
            title = "新手引导",
            description = "第一次打开三页讲清商店怎么用",
            entry = "首次启动自动", sinceVersion = "1.0.0",
        ),
        FeatureChecklistItem(
            id = "performance", group = FeatureGroup.SETTINGS,
            title = "性能与内存",
            description = "启动和目录加载耗时记录在本机，可自查",
            entry = "我的 → 性能与内存", sinceVersion = "1.9.0",
        ),
        FeatureChecklistItem(
            id = "about", group = FeatureGroup.SETTINGS,
            title = "关于与日志导出",
            description = "版本历程、源码、许可证和侦错日志导出",
            entry = "我的 → 关于", sinceVersion = "0.1.0",
        ),
    )

    val totalCount: Int get() = items.size

    /** Items of one group, in checklist order. */
    fun byGroup(group: FeatureGroup): List<FeatureChecklistItem> =
        items.filter { it.group == group }

    /** Group -> items, every group present even if empty. */
    fun grouped(): Map<FeatureGroup, List<FeatureChecklistItem>> =
        FeatureGroup.entries.associateWith { byGroup(it)}

    /** Search across title/description/entry; blank = all. */
    fun search(query: String): List<FeatureChecklistItem> =
        items.filter { it.matches(query)}

    /** "共 64 项功能，分 7 组" headline. */
    fun summaryLine(): String =
        "共 $totalCount 项功能，分 ${FeatureGroup.entries.size} 组，" +
    "每项都写了入口在哪、哪个版本起有。"

    /** Plain-text export, grouped, safe to share. */
    fun toShareText(): String {
        val sb = StringBuilder()
        sb.appendLine("TuxunOpen 全功能清单（v2.0.0）")
        sb.appendLine(summaryLine())
        for (group in FeatureGroup.entries) {
            val groupItems = byGroup(group)
            if (groupItems.isEmpty()) continue
            sb.appendLine()
            sb.appendLine("「${group.label}」${group.description}")
            for (item in groupItems) {
                sb.appendLine(
                    "- ${item.title}（${item.sinceLabel}）" +
                    "：${item.description}。入口：${item.entry}",
                )
                if (item.note.isNotBlank()) {
                    sb.appendLine("  ${item.note}")
                }
            }
        }
        return sb.toString().trimEnd()
    }

    /** Markdown export with the same content as [toShareText]. */
    fun toMarkdown(): String {
        val sb = StringBuilder()
        sb.appendLine("# TuxunOpen 全功能清单（v2.0.0）")
        sb.appendLine()
        sb.appendLine(summaryLine())
        for (group in FeatureGroup.entries) {
            val groupItems = byGroup(group)
            if (groupItems.isEmpty()) continue
            sb.appendLine()
            sb.appendLine("## ${group.label}")
            sb.appendLine()
            sb.appendLine(group.description)
            sb.appendLine()
            for (item in groupItems) {
                sb.appendLine(
                    "- **${item.title}**（${item.sinceLabel}）" +
                    "：${item.description}。入口：${item.entry}" +
                    if (item.note.isNotBlank()) {
                        "（${item.note}）"
                    } else {
                        ""
                    },
                )
            }
        }
        return sb.toString().trimEnd()
    }

    /** JSON export: groups with their items, ids included. */
    fun toJson(): JSONObject {
        val groupsArr = JSONArray()
        for (group in FeatureGroup.entries) {
            val itemsArr = JSONArray()
            for (item in byGroup(group)) {
                itemsArr.put(
                    JSONObject()
                        .put("id", item.id)
                        .put("title", item.title)
                        .put("description", item.description)
                        .put("entry", item.entry)
                        .put("sinceVersion", item.sinceVersion)
                        .put("note", item.note),
                )
            }
            groupsArr.put(
                JSONObject()
                    .put("id", group.id)
                    .put("label", group.label)
                    .put("description", group.description)
                    .put("items", itemsArr),
            )
        }
        return JSONObject()
            .put("kind", "tuxunopen-feature-checklist")
            .put("version", "2.0.0")
            .put("totalCount", totalCount)
            .put("groups", groupsArr)
    }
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
    val percent: Double
        get() = if (applicableCount <= 0) {
            -1.0
        } else {
            coveredCount * 100.0 / applicableCount
        }

    /** "90.2%" / "不适用". */
    val percentLabel: String
        get() = if (percent < 0) {
            "不适用"
        } else {
            String.format(Locale.US, "%.1f%%", percent)
        }

    /** "46 / 51 个 · 90.2%" row line. */
    val countLabel: String
        get() = if (applicableCount <= 0) {
            "没有适用的 App"
        } else {
            "$coveredCount / $applicableCount 个 · $percentLabel"
        }

    val isComplete: Boolean
        get() = applicableCount > 0 && missingApps.isEmpty()
}

/** Apps sharing one id or package name: a catalog data fault. */
data class CatalogDuplicateGroup(
    /** "id" or "packageName". */
    val kind: String,
    val key: String,
    val apps: List<CatalogApp>,
) {
    val label: String
        get() = if (kind == "packageName") {
            "包名重复：$key（${apps.size} 个）"
        } else {
            "条目 id 重复：$key（${apps.size} 个）"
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
) {
    val isEmpty: Boolean get() = totalCount == 0

    /**
     * Mean coverage of the core display fields, 0..100, or -1
     * for an empty catalog. Data completeness only; it says
     * nothing about app quality.
     */
    val completenessScore: Int
        get() {
            val core = metrics.filter {
                it.isCore && it.applicableCount > 0
            }
            if (core.isEmpty()) return -1
            return core.map { it.percent }.average()
                .toInt().coerceIn(0, 100)
        }

    /** Core metrics with gaps, worst coverage first. */
    val weakestCoreMetrics: List<CoverageMetric>
        get() = metrics
            .filter { it.isCore && it.applicableCount > 0 }
            .sortedBy { it.percent }

    fun metric(id: String): CoverageMetric? =
        metrics.firstOrNull { it.id == id }

    /** One plain paragraph for the report header. */
    fun summaryLine(): String {
        if (isEmpty) return "目录是空的，还没有可报告的收录。"
        val sb = StringBuilder()
        sb.append(
            "目录共 $totalCount 个 App、$categoryCount 个分类、" +
            "$authorCount 位作者、$licenseCount 种许可证；" +
            "商店内可下 $inStoreCount 个，官方外链 $externalCount 个。",
        )
        if (completenessScore >= 0) {
            sb.append("核心资料齐全度 $completenessScore 分（满分 100）。")
        }
        val weakest = weakestCoreMetrics.firstOrNull {
            !it.isComplete
        }
        if (weakest != null) {
            sb.append(
                "最缺的是「${weakest.label}」" +
                "（${weakest.countLabel}）。",
            )
        }
        if (duplicateGroups.isNotEmpty()) {
            sb.append(
                "另有 ${duplicateGroups.size} 组重复条目要修。",
            )
        }
        return sb.toString()
    }

    /** Plain-text export: scale, every metric, named gaps capped. */
    fun toShareText(gapLimit: Int = 10): String {
        val sb = StringBuilder()
        sb.appendLine("TuxunOpen 目录覆盖报告")
        if (generatedAt.isNotBlank()) {
            sb.appendLine("目录生成于 $generatedAt")
        }
        sb.appendLine(summaryLine())
        sb.appendLine()
        sb.appendLine("「规模」")
        sb.appendLine(
            "精选收录 $curatedCount 个，自动发现 $autoCount 个；" +
            "精选推荐 $featuredCount 个，疑似停更 $staleCount 个。",
        )
        sb.appendLine(
            "官方截图共 $screenshotTotal 张，" +
            "版本历史共 $historyEntryTotal 条。",
        )
        for (slice in distribution.byCategory) {
            sb.appendLine("- 分类「${slice.label}」${slice.countLabel}")
        }
        for (slice in distribution.bySource) {
            sb.appendLine("- 来源「${slice.label}」${slice.countLabel}")
        }
        sb.appendLine()
        sb.appendLine("「资料覆盖」")
        for (metric in metrics) {
            sb.appendLine(
                "- ${metric.label}：${metric.countLabel}" +
                if (metric.isCore) "（核心）" else "",
            )
            if (metric.missingApps.isNotEmpty() && gapLimit > 0) {
                val names = metric.missingApps
                    .take(gapLimit).joinToString("、") { it.name }
                val more = metric.missingApps.size - gapLimit
                sb.appendLine(
                    "  缺：$names" +
                    if (more > 0) "，等 $more 个" else "",
                )
            }
        }
        if (duplicateGroups.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("「重复条目」")
            for (group in duplicateGroups) {
                sb.appendLine(
                    "- ${group.label}：" +
                    group.apps.joinToString("、") { it.name },
                )
            }
        }
        return sb.toString().trimEnd()
    }

    /** Markdown export with the same content as [toShareText]. */
    fun toMarkdown(gapLimit: Int = 10): String {
        val sb = StringBuilder()
        sb.appendLine("# TuxunOpen 目录覆盖报告")
        sb.appendLine()
        if (generatedAt.isNotBlank()) {
            sb.appendLine("目录生成于 $generatedAt")
            sb.appendLine()
        }
        sb.appendLine(summaryLine())
        sb.appendLine()
        sb.appendLine("## 规模")
        sb.appendLine()
        sb.appendLine(
            "- 共 $totalCount 个 App（精选 $curatedCount / " +
            "自动发现 $autoCount；商店内 $inStoreCount / " +
            "官方外链 $externalCount）",
        )
        sb.appendLine(
            "- $categoryCount 个分类、$authorCount 位作者、" +
            "$licenseCount 种许可证",
        )
        sb.appendLine(
            "- 官方截图 $screenshotTotal 张，" +
            "版本历史 $historyEntryTotal 条",
        )
        for (slice in distribution.byCategory) {
            sb.appendLine("- 分类「${slice.label}」${slice.countLabel}")
        }
        sb.appendLine()
        sb.appendLine("## 资料覆盖")
        sb.appendLine()
        sb.appendLine("| 资料 | 覆盖 | 说明 |")
        sb.appendLine("| --- | --- | --- |")
        for (metric in metrics) {
            sb.appendLine(
                "| ${metric.label} | ${metric.countLabel} | " +
                "${metric.note} |",
            )
        }
        val gaps = metrics.filter { it.missingApps.isNotEmpty()}
        if (gaps.isNotEmpty() && gapLimit > 0) {
            sb.appendLine()
            sb.appendLine("## 缺口名单")
            for (metric in gaps) {
                val names = metric.missingApps
                    .take(gapLimit).joinToString("、") { it.name }
                val more = metric.missingApps.size - gapLimit
                sb.appendLine(
                    "- ${metric.label}缺：$names" +
                    if (more > 0) "，等 $more 个" else "",
                )
            }
        }
        if (duplicateGroups.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("## 重复条目")
            for (group in duplicateGroups) {
                sb.appendLine(
                    "- ${group.label}：" +
                    group.apps.joinToString("、") { it.name },
                )
            }
        }
        return sb.toString().trimEnd()
    }

    /** JSON export: scale counts, metrics with gap ids, duplicates. */
    fun toJson(): JSONObject {
        val metricsArr = JSONArray()
        for (metric in metrics) {
            val missingArr = JSONArray()
            for (app in metric.missingApps) missingArr.put(app.id)
            metricsArr.put(
                JSONObject()
                    .put("id", metric.id)
                    .put("label", metric.label)
                    .put("covered", metric.coveredCount)
                    .put("applicable", metric.applicableCount)
                    .put(
                    "percent",
                    if (metric.percent < 0) {
                        JSONObject.NULL
                    } else {
                        metric.percent
                    },
                )
                    .put("core", metric.isCore)
                    .put("note", metric.note)
                    .put("missingAppIds", missingArr),
            )
        }
        val dupArr = JSONArray()
        for (group in duplicateGroups) {
            val idsArr = JSONArray()
            for (app in group.apps) idsArr.put(app.id)
            dupArr.put(
                JSONObject()
                    .put("kind", group.kind)
                    .put("key", group.key)
                    .put("appIds", idsArr),
            )
        }
        return JSONObject()
            .put("kind", "tuxunopen-catalog-coverage")
            .put("generatedAt", generatedAt)
            .put("totalCount", totalCount)
            .put("categoryCount", categoryCount)
            .put("authorCount", authorCount)
            .put("licenseCount", licenseCount)
            .put("inStoreCount", inStoreCount)
            .put("externalCount", externalCount)
            .put("curatedCount", curatedCount)
            .put("autoCount", autoCount)
            .put("featuredCount", featuredCount)
            .put("staleCount", staleCount)
            .put("screenshotTotal", screenshotTotal)
            .put("historyEntryTotal", historyEntryTotal)
            .put("completenessScore", completenessScore)
            .put("metrics", metricsArr)
            .put("duplicates", dupArr)
    }
}

object CatalogCoverageReports {

    /**
     * Build the report from the apps on screen. Pure; 51 apps
     * is nothing, no caching needed. [generatedAt] is shown
     * as-is, so pass the catalog's own timestamp.
     */
    fun build(
        apps: List<CatalogApp>,
        generatedAt: String = "",
    ): CatalogCoverageReport {
        val inStore = apps.filter {!it.isExternal }
        val github = apps.filter {
            it.sourceType.trim().lowercase(Locale.ROOT) == "github"
        }
        fun metric(
            id: String,
            label: String,
            applicable: List<CatalogApp>,
            note: String,
            isCore: Boolean = false,
            covered: (CatalogApp) -> Boolean,
        ): CoverageMetric {
            val missing = applicable.filter {!covered(it)}
                .sortedBy { it.name.lowercase(Locale.ROOT)}
            return CoverageMetric(
                id = id,
                label = label,
                coveredCount = applicable.size - missing.size,
                applicableCount = applicable.size,
                missingApps = missing,
                note = note,
                isCore = isCore,
            )
        }
        val metrics = listOf(
            metric(
                id = "icon", label = "官方图标",
                applicable = apps, isCore = true,
                note = "缺图标的卡片显示占位图，多半是官方没提供",
            ) {!it.iconUrl.isNullOrBlank()},
            metric(
                id = "screenshots", label = "官方截图",
                applicable = apps, isCore = true,
                note = "缺截图的详情页没有画廊，不生成假截图",
            ) { it.screenshots.isNotEmpty()},
            metric(
                id = "intro", label = "一句话介绍",
                applicable = apps, isCore = true,
                note = "卡片上那句介绍，缺了只能看名字猜",
            ) { it.intro.isNotBlank()},
            metric(
                id = "release-notes", label = "更新说明",
                applicable = apps, isCore = true,
                note = "这次更新了什么，缺了多半是作者没写",
            ) { it.releaseNotes.isNotBlank()},
            metric(
                id = "permissions", label = "权限清单",
                applicable = apps, isCore = true,
                note = "空清单是还没收集到，不代表不申请权限",
            ) { it.permissions.isNotEmpty()},
            metric(
                id = "history", label = "版本历史",
                applicable = apps, isCore = true,
                note = "以前的版本记录，缺了只能看当前版",
            ) { it.history.isNotEmpty()},
            metric(
                id = "license", label = "许可证标注",
                applicable = apps, isCore = true,
                note = "没标清许可证的装之前可去官方页确认",
            ) {
                val raw = it.license.trim()
                raw.isNotEmpty() &&
                !raw.equals("NOASSERTION", ignoreCase = true)
            },
            metric(
                id = "source-link", label = "官方来源链接",
                applicable = apps, isCore = true,
                note = "能跳回作者官方页自己核对的链接",
            ) {
                !it.sourceUrl.isNullOrBlank() ||
                !it.sourceRepo.isNullOrBlank()
            },
            metric(
                id = "download-url", label = "商店内下载直链",
                applicable = inStore,
                note = "只算商店内下载的；外链项目本就不在商店下",
            ) { it.downloadUrl.isNotBlank()},
            metric(
                id = "apk-size", label = "安装包大小",
                applicable = inStore,
                note = "只算商店内下载的；缺了下载前不知道多大",
            ) { it.apkSize > 0 },
            metric(
                id = "digest", label = "校验值",
                applicable = inStore,
                note = "官方给的 sha256，缺了靠包名和签名校验兜底",
            ) {!it.digest.isNullOrBlank()},
            metric(
                id = "published-at", label = "发布时间",
                applicable = apps,
                note = "缺了看不出这个版本新不新",
            ) {!it.publishedAt.isNullOrBlank()},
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
            ) { it.healthScore >= 0 },
        )
        fun duplicates(
            kind: String,
            keyOf: (CatalogApp) -> String,
        ): List<CatalogDuplicateGroup> =
        apps.groupBy { keyOf(it).trim()}
            .filter { (key, group) ->
            key.isNotEmpty() && group.size > 1
        }
            .map { (key, group) ->
            CatalogDuplicateGroup(kind, key, group)
        }
            .sortedBy { it.key }
        return CatalogCoverageReport(
            generatedAt = generatedAt,
            totalCount = apps.size,
            distribution = catalogDistributionStats(apps),
            metrics = metrics,
            categoryCount = apps
                .map { it.category.trim()}
                .filter { it.isNotEmpty()}.distinct().size,
            authorCount = apps
                .map { it.author.trim().lowercase(Locale.ROOT)}
                .filter { it.isNotEmpty()}.distinct().size,
            licenseCount = apps
                .map { it.license.trim()}
                .filter {
                it.isNotEmpty() &&
                !it.equals("NOASSERTION", ignoreCase = true)
            }
                .distinct().size,
            inStoreCount = inStore.size,
            externalCount = apps.size - inStore.size,
            // Blank origin = curated (the parser's default); an
            // unknown origin string counts as neither, honestly.
            curatedCount = apps.count {
                val origin = it.origin.trim().lowercase(Locale.ROOT)
                origin.isEmpty() || origin == "curated"
            },
            autoCount = apps.count {
                it.origin.trim().lowercase(Locale.ROOT) == "auto"
            },
            featuredCount = apps.count { it.featured },
            staleCount = apps.count { it.stale },
            screenshotTotal = apps.sumOf { it.screenshots.size },
            historyEntryTotal = apps.sumOf { it.history.size },
            duplicateGroups =
            duplicates("packageName") { it.packageName} +
            duplicates("id") { it.id},
        )
    }

    /** Build straight from a parsed [Catalog]. */
    fun build(catalog: Catalog): CatalogCoverageReport =
        build(catalog.apps, catalog.generatedAt)
}
